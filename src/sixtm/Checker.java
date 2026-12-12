package sixtm;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * « Vérifier avec l'IA » : l'IA relit le projet ouvert, liste les problèmes
 * (exigences mal formulées, traçabilité manquante, incohérences…) et propose
 * des corrections que l'utilisateur coche puis applique en une fois (annulable).
 */
final class Checker {
    private Checker() {}

    static final String PROMPT = "Tu es un ingénieur système expert en SysML, en ingénierie des exigences (INCOSE, ISO/IEC 29110) et en relecture de modèles.\n"
        + "On te fournit un projet SysML (JSON) et éventuellement son cahier des charges. Relis-le comme un relecteur exigeant et liste les problèmes, du plus grave au moins grave, en français.\n\n"
        + "À vérifier :\n"
        + "- Exigences : une seule exigence par phrase, forme « Le <système> doit … », vérifiable (pas de termes vagues : rapide, facile, optimal, suffisant…), valeurs chiffrées et unités présentes quand c'est nécessaire, pas de solution technique imposée sans raison, pas de doublon ni de contradiction, identifiant présent et cohérent avec la catégorie.\n"
        + "- Traçabilité : exigence sans lien vers un besoin (trace) ni exigence parente (deriveReqt) ; besoin couvert par aucune exigence ; exigence fonctionnelle sans cas d'utilisation qui la raffine ; exigence non satisfaite par un bloc ; fonction non allouée à un sous-système ; sous-système sans exigence.\n"
        + "- Cohérence : acteur ou système externe relié à aucun cas d'utilisation ; cas d'utilisation sans acteur ; noms de cas d'utilisation et de fonctions qui ne commencent pas par un verbe à l'infinitif ; états sans transition entrante ou sortante ; incohérences avec le cahier des charges s'il est fourni.\n\n"
        + "Pour chaque constat : gravite (erreur, avertissement, suggestion), categorie (Exigences, Traçabilité, Cohérence, Nommage, Architecture…), element = identifiant exact de l'exigence ou du besoin (ex. EF01.02) ou nom exact de l'élément concerné, probleme = explication courte et précise.\n"
        + "Propose une correction quand c'est possible :\n"
        + "- correction_type = reformuler : nouveau_texte = nouvelle formulation complète du texte de l'exigence ou du besoin ;\n"
        + "- correction_type = renommer : nouveau_nom = nouveau nom de l'élément ;\n"
        + "- correction_type = lien : lien_type (DeriveReqt, Trace, Satisfy, Refine, Verify, Allocate), lien_de et lien_vers = identifiants ou noms exacts d'éléments EXISTANTS (DeriveReqt : exigence fille → mère ; Trace : exigence → besoin ; Satisfy : bloc → exigence ; Refine : cas d'utilisation → exigence ; Allocate : fonction → sous-système) ;\n"
        + "- sinon correction_type = aucune.\n"
        + "Entre 8 et 40 constats, sans répéter deux fois le même. synthese : 2 ou 3 phrases d'appréciation générale du projet.\n";

    static Map<String, Object> schema() {
        return Gemini.O(List.of("synthese", "constats"),
            "synthese", Gemini.S(),
            "constats", Gemini.A(Gemini.O(List.of("gravite", "categorie", "element", "probleme", "correction_type"),
                "gravite", Gemini.S("erreur", "avertissement", "suggestion"),
                "categorie", Gemini.S(),
                "element", Gemini.S(),
                "probleme", Gemini.S(),
                "correction_type", Gemini.S("reformuler", "renommer", "lien", "aucune"),
                "nouveau_texte", Gemini.S(),
                "nouveau_nom", Gemini.S(),
                "lien_type", Gemini.S("DeriveReqt", "Trace", "Satisfy", "Refine", "Verify", "Allocate"),
                "lien_de", Gemini.S(),
                "lien_vers", Gemini.S())));
    }

    /** Projet décrit pour la relecture : la spécification habituelle + les allocations. */
    static String describe(Model m) {
        Map<String, Object> s = new Reverse(m).spec();
        List<Object> al = new ArrayList<>();
        for (Model.Rel r : m.rels)
            if (r.kind.equals("Allocate") && r.f() != null && r.t() != null) al.add(Map.of("fonction", m.label(r.f()), "composant", m.label(r.t())));
        s.put("allocations", al);
        return Json.write(s);
    }

    // ------------------------------------------------------------ résolution et application

    static final class Finding {
        String grav, cat, elem, prob, type, txt, name, lk, from, to;
        String elemId, fromId, toId;
        boolean on;

        boolean fixable() {
            switch (type) {
                case "reformuler": return elemId != null && !txt.isBlank();
                case "renommer": return elemId != null && !name.isBlank();
                case "lien": return fromId != null && toId != null && !fromId.equals(toId) && Model.KNOWN.contains(lk);
                default: return false;
            }
        }

        String fixText() {
            switch (type) {
                case "reformuler": return "Texte → « " + txt + " »";
                case "renommer": return "Renommer en « " + name + " »";
                case "lien": return "Ajouter «" + Model.stereoTxt(lk) + "» " + from + " → " + to;
                default: return "";
            }
        }
    }

    static String norm(String s) { return ReportGen.norm(s); }

    /** Élément par identifiant d'exigence ou par nom exact (insensible aux accents et à la casse). */
    static String resolve(Model m, String key) {
        if (key == null || key.isBlank()) return null;
        String k = key.strip();
        String up = k.toUpperCase(Locale.ROOT).replace(" ", "");
        for (Model.Req r : m.reqs) if (r.rid != null && r.rid.replace(" ", "").equalsIgnoreCase(up)) return r.id;
        // « EF01.02 - Nom » ou « EF01.02 Nom »
        java.util.regex.Matcher mm = java.util.regex.Pattern.compile("^([A-Za-z]+\\d+(?:\\.\\d+)*)\\b").matcher(k);
        if (mm.find()) for (Model.Req r : m.reqs) if (r.rid != null && r.rid.equalsIgnoreCase(mm.group(1))) return r.id;
        String n = norm(k);
        String best = null;
        for (Model.El e : m.byId.values()) {
            if (e.name.isEmpty() || !norm(e.name).equals(n)) continue;
            if (e.type.equals("uml:Property") || e.type.equals("uml:Port") || e.type.contains("Pin")) { if (best == null) best = e.id; continue; }
            return e.id;
        }
        return best;
    }

    static List<Finding> parse(Model m, Map<String, Object> res) {
        List<Finding> out = new ArrayList<>();
        for (Object o : Json.list(res, "constats")) {
            Finding f = new Finding();
            f.grav = Json.str(o, "gravite");
            f.cat = Json.str(o, "categorie");
            f.elem = Json.str(o, "element");
            f.prob = Json.str(o, "probleme");
            f.type = Json.str(o, "correction_type");
            f.txt = Json.str(o, "nouveau_texte");
            f.name = Json.str(o, "nouveau_nom");
            f.lk = Json.str(o, "lien_type");
            f.from = Json.str(o, "lien_de");
            f.to = Json.str(o, "lien_vers");
            if (f.prob.isBlank()) continue;
            f.elemId = resolve(m, f.elem);
            if (f.type.equals("reformuler") && f.elemId != null && !m.reqById.containsKey(f.elemId)) f.elemId = null;
            f.fromId = resolve(m, f.from);
            f.toId = resolve(m, f.to);
            if (f.type.equals("lien") && f.fromId != null && f.toId != null) {
                for (Model.Rel r : m.rels) if (r.kind.equals(f.lk) && r.from.contains(f.fromId) && r.to.contains(f.toId)) f.fromId = null;
            }
            f.on = false;
            out.add(f);
        }
        out.sort((a, b) -> rank(a.grav) - rank(b.grav));
        return out;
    }

    static int rank(String g) {
        return g.startsWith("err") ? 0 : g.startsWith("av") ? 1 : 2;
    }

    /** Applique les corrections cochées au texte du modèle ; renvoie {texte, nombre appliqué}. */
    static Object[] applyAll(String text, Model m, List<Finding> fs) {
        int n = 0;
        for (Finding f : fs) {
            if (!f.on || !f.fixable()) continue;
            try {
                switch (f.type) {
                    case "reformuler": {
                        Model.Req r = m.reqById.get(f.elemId);
                        text = Edits.setReq(text, f.elemId, null, r.rid == null ? "" : r.rid, f.txt.strip(), null);
                        break;
                    }
                    case "renommer":
                        text = Edits.rename(text, f.elemId, f.name.strip());
                        break;
                    default:
                        text = Edits.addLink(text, m, f.lk, f.fromId, f.toId);
                }
                n++;
            } catch (RuntimeException ex) {
                // correction impossible (lien déjà présent…) : on passe à la suivante
            }
        }
        return new Object[]{text, n};
    }

    // ------------------------------------------------------------ interface

    static void run(App app) {
        if (app.project == null || app.model == null) {
            app.flash("Ouvre d'abord un projet à vérifier.", true);
            return;
        }
        Object[] cfg = app.aiSettings(false);
        if (cfg == null) return;
        final Ai.Provider prov = (Ai.Provider) cfg[0];
        final String key = (String) cfg[1];
        final Model model = app.model;
        final String desc = describe(model);
        final JDialog dlg = new JDialog(app, "Vérification en cours", true);
        final JLabel step = new JLabel("Lecture du projet…");
        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        p.add(step, "North");
        p.add(bar, "Center");
        p.add(new JLabel("<html><small>" + prov.label + " relit le projet : en général 30 secondes à 2 minutes.</small></html>"), "South");
        dlg.setContentPane(p);
        dlg.pack();
        dlg.setSize(Math.max(460, dlg.getWidth()), dlg.getHeight());
        dlg.setLocationRelativeTo(app);
        dlg.setDefaultCloseOperation(0);
        SwingWorker<Map<String, Object>, String> w = new SwingWorker<>() {
            protected Map<String, Object> doInBackground() throws Exception {
                Gemini.customPrompt = PROMPT + "\nPROJET À VÉRIFIER :\n" + desc + "\n";
                Gemini.customSchema = schema();
                try {
                    return Ai.analyse(prov, key, null, "", s -> this.publish(s.replace("Analyse du cahier des charges", "Relecture du projet")));
                } finally {
                    Gemini.customPrompt = null;
                    Gemini.customSchema = null;
                }
            }

            protected void process(List<String> c) {
                step.setText(c.get(c.size() - 1));
            }

            protected void done() {
                dlg.dispose();
                try {
                    Map<String, Object> res = this.get();
                    show(app, model, res);
                } catch (Exception ex) {
                    Throwable t = ex instanceof ExecutionException && ex.getCause() != null ? ex.getCause() : ex;
                    t.printStackTrace();
                    JOptionPane.showMessageDialog(app, "Vérification impossible :\n" + t.getMessage(), App.NAME, 0);
                }
            }
        };
        w.execute();
        dlg.setVisible(true);
    }

    static void show(App app, Model model, Map<String, Object> res) {
        final List<Finding> fs = parse(model, res);
        int ne = 0, na = 0, nsu = 0, nfix = 0;
        for (Finding f : fs) {
            int r = rank(f.grav);
            if (r == 0) ne++; else if (r == 1) na++; else nsu++;
            if (f.fixable()) nfix++;
        }
        JDialog d = new JDialog(app, "Vérification du projet par l'IA", false);
        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JTextArea syn = new JTextArea(Json.str(res, "synthese"));
        syn.setLineWrap(true);
        syn.setWrapStyleWord(true);
        syn.setEditable(false);
        syn.setOpaque(false);
        syn.setRows(3);
        JPanel head = new JPanel(new BorderLayout(4, 4));
        head.add(new JLabel("<html><b>" + fs.size() + " constats</b> : " + ne + " erreur(s), " + na + " avertissement(s), " + nsu
            + " suggestion(s) — " + nfix + " correction(s) applicable(s) automatiquement.</html>"), "North");
        head.add(syn, "Center");
        root.add(head, "North");
        String[] colsN = {"Appliquer", "Gravité", "Catégorie", "Élément", "Problème", "Correction proposée"};
        AbstractTableModel tm = new AbstractTableModel() {
            public int getRowCount() { return fs.size(); }
            public int getColumnCount() { return colsN.length; }
            public String getColumnName(int c) { return colsN[c]; }
            public Class<?> getColumnClass(int c) { return c == 0 ? Boolean.class : String.class; }
            public boolean isCellEditable(int r, int c) { return c == 0 && fs.get(r).fixable(); }
            public Object getValueAt(int r, int c) {
                Finding f = fs.get(r);
                switch (c) {
                    case 0: return f.fixable() && f.on;
                    case 1: return f.grav.isEmpty() ? "" : Character.toUpperCase(f.grav.charAt(0)) + f.grav.substring(1);
                    case 2: return f.cat;
                    case 3: return f.elem;
                    case 4: return f.prob;
                    default: return f.fixable() ? f.fixText() : (f.type.equals("aucune") || f.type.isEmpty() ? "—" : f.fixText() + " (élément introuvable ou déjà fait)");
                }
            }
            public void setValueAt(Object v, int r, int c) { fs.get(r).on = Boolean.TRUE.equals(v); fireTableCellUpdated(r, c); }
        };
        JTable t = new JTable(tm);
        t.setRowHeight(24);
        t.setAutoCreateRowSorter(false);
        int[] widths = {70, 100, 110, 160, 430, 380};
        for (int i = 0; i < widths.length; i++) t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        DefaultTableCellRenderer rend = new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                Component comp = super.getTableCellRendererComponent(tb, v, sel, foc, r, c);
                if (comp instanceof JLabel) ((JLabel) comp).setToolTipText(v == null ? null : "<html><div style='width:420px'>" + ReqPanel.esc(String.valueOf(v)) + "</div></html>");
                if (c == 1 && !sel) {
                    int k = rank(fs.get(r).grav);
                    comp.setForeground(k == 0 ? new Color(0xC0, 0x2B, 0x2B) : k == 1 ? new Color(0xB3, 0x6B, 0x00) : new Color(0x2F, 0x6D, 0xB5));
                } else if (!sel) comp.setForeground(tb.getForeground());
                return comp;
            }
        };
        for (int i = 1; i < colsN.length; i++) t.getColumnModel().getColumn(i).setCellRenderer(rend);
        t.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int r = t.rowAtPoint(e.getPoint());
                if (r < 0 || e.getClickCount() != 2) return;
                Finding f = fs.get(r);
                String id = f.elemId != null ? f.elemId : f.fromId;
                if (id != null && app.model.byId.containsKey(id)) app.select(id);
            }
        });
        JScrollPane sp = new JScrollPane(t);
        sp.setPreferredSize(new Dimension(1180, 460));
        root.add(sp, "Center");
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton all = new JButton("Tout cocher");
        JButton copy = new JButton("Copier le rapport");
        JButton ap = new JButton("Appliquer les corrections cochées");
        JButton close = new JButton("Fermer");
        all.addActionListener(e -> { for (Finding f : fs) f.on = f.fixable(); tm.fireTableDataChanged(); });
        copy.addActionListener(e -> {
            StringBuilder b = new StringBuilder("Synthèse : " + Json.str(res, "synthese") + "\n\nGravité\tCatégorie\tÉlément\tProblème\tCorrection proposée\n");
            for (Finding f : fs) b.append(f.grav).append('\t').append(f.cat).append('\t').append(f.elem).append('\t').append(f.prob).append('\t').append(f.fixText()).append('\n');
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(b.toString()), null);
            app.flash("Rapport de vérification copié (collable dans Word ou Excel).", false);
        });
        ap.addActionListener(e -> {
            int cnt = 0;
            for (Finding f : fs) if (f.on && f.fixable()) cnt++;
            if (cnt == 0) {
                app.flash("Coche d'abord les corrections à appliquer.", true);
                return;
            }
            final int[] done = {0};
            final Model cur = app.model;
            boolean ok = app.apply(text -> {
                Object[] r = applyAll(text, cur, fs);
                done[0] = (Integer) r[1];
                return (String) r[0];
            }, "Vérification IA : corrections appliquées");
            if (ok) {
                app.flash(done[0] + " correction(s) appliquée(s) — Ctrl+Z pour annuler.", false);
                for (Finding f : fs) if (f.on) { f.on = false; f.type = "aucune"; f.prob = "✔ corrigé — " + f.prob; }
                tm.fireTableDataChanged();
            }
        });
        close.addActionListener(e -> d.dispose());
        btns.add(all);
        btns.add(copy);
        btns.add(ap);
        btns.add(close);
        JPanel south = new JPanel(new BorderLayout());
        south.add(new JLabel("<html><small>Double-clic sur une ligne : sélectionner l'élément. Les corrections s'annulent avec Ctrl+Z.</small></html>"), "West");
        south.add(btns, "East");
        root.add(south, "South");
        d.setContentPane(root);
        d.pack();
        d.setLocationRelativeTo(app);
        d.setVisible(true);
    }
}
