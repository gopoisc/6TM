package sixtm;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.prefs.Preferences;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

/**
 * Outils d'IA : niveau (économe / qualité maximale), compteur de requêtes, messages de quota,
 * relecture automatique d'un modèle généré, et actions au clic droit sur un élément
 * (reformuler, dériver, décomposer, trouver la traçabilité).
 */
final class AiTools {
    private AiTools() {}

    static final Preferences P = Preferences.userNodeForPackage(App.class);

    // ------------------------------------------------------------------ niveau et compteur

    static boolean maxQuality() { return P.getBoolean("aiQuality", false); }

    static void setMaxQuality(boolean b) { P.putBoolean("aiQuality", b); }

    /** Une requête envoyée à un service d'IA (compteur du jour, sur ce PC). */
    static synchronized void count() {
        String d = LocalDate.now().toString();
        if (!d.equals(P.get("aiDay", ""))) {
            P.put("aiDay", d);
            P.putInt("aiCount", 0);
        }
        P.putInt("aiCount", P.getInt("aiCount", 0) + 1);
    }

    static int today() {
        return LocalDate.now().toString().equals(P.get("aiDay", "")) ? P.getInt("aiCount", 0) : 0;
    }

    /** Heure locale à laquelle le quota quotidien de Gemini repart (minuit, heure du Pacifique). */
    static String geminiReset() {
        ZonedDateTime next = ZonedDateTime.now(ZoneId.of("America/Los_Angeles")).toLocalDate().plusDays(1).atStartOfDay(ZoneId.of("America/Los_Angeles"));
        return next.withZoneSameInstant(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH'h'mm"));
    }

    /** Message clair pour une erreur 429 de Gemini (quota par minute ou par jour). */
    static String geminiQuota(String body, String model) {
        boolean perDay = body.contains("PerDay") || body.toLowerCase().contains("per day");
        Matcher m = Pattern.compile("\"retryDelay\"\\s*:\\s*\"(\\d+)(?:\\.\\d+)?s\"").matcher(body);
        String wait = m.find() ? m.group(1) : null;
        if (perDay)
            return "Quota gratuit Gemini du jour épuisé" + (model == null ? "" : " (" + model + ")") + ". Il se recharge chaque jour vers " + geminiReset()
                + ". En attendant : passe en mode « Économe » (Outils > Paramètres de l'IA), ou utilise une clé payante (Claude, ChatGPT ou Gemini payant).";
        return "Trop de requêtes Gemini en une minute" + (model == null ? "" : " (" + model + ")") + (wait != null ? " : réessaie dans " + wait + " secondes." : " : réessaie dans une minute.");
    }

    // ------------------------------------------------------------------ appels

    /** Petite requête : consigne et format de réponse propres ; le cahier des charges du projet est joint s'il y en a un. Gemini : Flash-Lite d'abord. */
    static Map<String, Object> ask(Ai.Provider p, String key, String prompt, Map<String, Object> schema, Gemini.Progress pr) throws Exception {
        return ask(p, key, prompt, schema, pr, currentDoc);
    }

    static volatile Path currentDoc;

    static Map<String, Object> ask(Ai.Provider p, String key, String prompt, Map<String, Object> schema, Gemini.Progress pr, Path doc) throws Exception {
        return ask(p, key, prompt, schema, pr, doc, true);
    }

    static Map<String, Object> ask(Ai.Provider p, String key, String prompt, Map<String, Object> schema, Gemini.Progress pr, Path doc, boolean note) throws Exception {
        synchronized (AiTools.class) {
            Gemini.customPrompt = prompt + (!note ? "" : doc != null ? "\nLe CAHIER DES CHARGES du projet est joint : c'est la référence principale." : "\nAucun cahier des charges n'est joint : appuie-toi uniquement sur le projet.");
            Gemini.customSchema = schema;
            Gemini.preferLite = true;
            try {
                return Ai.analyse(p, key, doc, "", pr);
            } finally {
                Gemini.customPrompt = null;
                Gemini.customSchema = null;
                Gemini.preferLite = false;
            }
        }
    }

    // ------------------------------------------------------------------ cahier des charges rattaché

    static String docKeyPath(Path p) { return "refdoc|" + Integer.toHexString(p.toAbsolutePath().toString().hashCode()); }

    static String docKeyName(String n) { return "refdoc|n|" + Integer.toHexString(n.hashCode()); }

    /** Cahier des charges du projet ouvert (ou null). */
    static Path refDoc(App app) {
        Project pr = app.project;
        if (pr == null) return null;
        if (pr.refDoc != null && java.nio.file.Files.isRegularFile(pr.refDoc)) return pr.refDoc;
        String s = pr.path != null ? P.get(docKeyPath(pr.path), "") : "";
        if (s.isEmpty()) s = P.get(docKeyName(pr.fileName), "");
        if (!s.isEmpty() && java.nio.file.Files.isRegularFile(java.nio.file.Paths.get(s))) {
            pr.refDoc = java.nio.file.Paths.get(s);
            return pr.refDoc;
        }
        return null;
    }

    static void setRefDoc(App app, Path doc) {
        if (app.project == null) return;
        app.project.refDoc = doc;
        if (doc == null) {
            if (app.project.path != null) P.remove(docKeyPath(app.project.path));
            P.remove(docKeyName(app.project.fileName));
            return;
        }
        if (app.project.path != null) P.put(docKeyPath(app.project.path), doc.toAbsolutePath().toString());
        P.put(docKeyName(app.project.fileName), doc.toAbsolutePath().toString());
    }

    /** Après « Enregistrer sous » : le cahier des charges suit le nouveau fichier. */
    static void rememberRefDoc(Project pr, Path saved) {
        if (pr.refDoc == null) return;
        P.put(docKeyPath(saved), pr.refDoc.toAbsolutePath().toString());
        P.put(docKeyName(saved.getFileName().toString()), pr.refDoc.toAbsolutePath().toString());
    }

    static void chooseRefDoc(App app) {
        if (app.project == null) { app.flash("Ouvre d'abord un projet.", true); return; }
        Path cur = refDoc(app);
        Object[] opts = cur == null ? new Object[]{"Choisir le document…", "Annuler"} : new Object[]{"Choisir un autre document…", "Ne plus en utiliser", "Annuler"};
        int r = JOptionPane.showOptionDialog(app, "<html><body style='width:420px'><b>Cahier des charges du projet</b><br><br>"
            + "Ce document est envoyé à l'IA avec chaque demande (clic droit, « Demander à l'IA », scénario…) : elle s'appuie dessus au lieu d'inventer, "
            + "et cite la phrase d'où vient chaque proposition.<br><br>" + (cur == null ? "Aucun document rattaché pour l'instant." : "Document actuel : <b>" + Util.xesc(cur.getFileName().toString()) + "</b>")
            + "</body></html>", "Cahier des charges", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, opts, opts[0]);
        if (cur != null && r == 1) { setRefDoc(app, null); app.flash("Plus de cahier des charges rattaché à ce projet.", false); return; }
        if (r != 0) return;
        javax.swing.JFileChooser fc = new NativeChooser(cur != null && cur.getParent() != null ? cur.getParent().toString() : P.get("cdcDir", System.getProperty("user.home")));
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Cahier des charges (*.pdf, *.docx, *.odt, *.txt, *.md)", "pdf", "docx", "docm", "odt", "txt", "md"));
        if (fc.showOpenDialog(app) != javax.swing.JFileChooser.APPROVE_OPTION) return;
        setRefDoc(app, fc.getSelectedFile().toPath());
        app.flash("Cahier des charges rattaché : " + fc.getSelectedFile().getName() + ". L'IA s'en servira pour toutes les demandes sur ce projet.", false);
    }

    static final String REVIEW = "\n\nRELECTURE CRITIQUE. Un premier modèle a été produit à partir de ce cahier des charges (JSON ci-dessous). "
        + "Relis-le comme un ingénieur système exigeant et renvoie le modèle COMPLET corrigé, au même format. Vérifie et corrige :\n"
        + "- chaque besoin est couvert par au moins une exigence (trace_besoins) ; chaque exigence (hors finalité) a un parent dans derive_de ;\n"
        + "- textes d'exigences vérifiables, une seule exigence par phrase, forme « Le <système> doit … », pas de valeur inventée (« [à préciser] ») ;\n"
        + "- les noms sont identiques partout : acteurs des cas d'utilisation et des scénarios, composants des fonctions et des liaisons, ports des liaisons ;\n"
        + "- chaque partie prenante et chaque système externe intervient quelque part ; aucun doublon ;\n"
        + "- chaque composant satisfait au moins une exigence et est relié à un autre composant ou à l'environnement ; chaque action est allouée à un composant existant ;\n"
        + "- chaque exigence fonctionnelle de service a son cas d'utilisation, son scénario et sa fonction ;\n"
        + "- les transitions relient des états qui existent ; l'état initial existe ;\n"
        + "- ajoute ce qui manque d'après le cahier des charges ; ne retire rien de juste ; ne réduis pas le modèle.\n\nMODÈLE À RELIRE :\n";

    /** Qualité maximale : deuxième passe où l'IA relit et corrige le modèle qu'elle vient de produire. */
    static Map<String, Object> review(Ai.Provider p, String key, Path doc, String hint, Map<String, Object> spec, String base, Gemini.Progress pr) {
        synchronized (AiTools.class) {
            Gemini.customPrompt = base + REVIEW + Json.write(spec) + "\n";
            Gemini.customSchema = null;
            try {
                Map<String, Object> r = Ai.analyse(p, key, doc, hint, s -> pr.step(s.replaceAll("Analyse du cahier des charges", "Relecture et correction du modèle")));
                // garde-fou : une relecture qui « perd » une bonne partie du modèle est ignorée
                if (size(r) < size(spec) * 0.8) return spec;
                return r;
            } catch (Exception e) {
                pr.step("Relecture impossible (" + e.getMessage().split("\n")[0] + ") : on garde le premier modèle.");
                return spec;
            } finally {
                Gemini.customPrompt = null;
            }
        }
    }

    static int size(Map<String, Object> s) {
        int n = 0;
        for (String k : new String[]{"besoins", "exigences", "cas_utilisation", "scenarios", "parties_prenantes", "systemes_externes", "fonctions"})
            n += Json.list(s, k).size();
        n += Json.list(Json.map(s, "architecture"), "composants").size();
        n += Json.list(Json.map(s, "etats_systeme"), "etats").size();
        return n;
    }

    /** Lance une requête en tâche de fond avec une petite fenêtre d'attente. */
    static void run(App app, String title, Callable<Map<String, Object>> job, Consumer<Map<String, Object>> done) {
        final JDialog dlg = new JDialog(app, title, true);
        final JLabel step = new JLabel("Envoi de la demande…");
        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);
        JPanel p = new JPanel(new BorderLayout(8, 8));
        p.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        p.add(step, "North");
        p.add(bar, "Center");
        p.add(new JLabel("<html><small>En général 5 à 30 secondes.</small></html>"), "South");
        dlg.setContentPane(p);
        dlg.pack();
        dlg.setSize(Math.max(440, dlg.getWidth()), dlg.getHeight());
        dlg.setLocationRelativeTo(app);
        dlg.setDefaultCloseOperation(0);
        progress = s -> javax.swing.SwingUtilities.invokeLater(() -> step.setText(s));
        currentDoc = refDoc(app);
        if (currentDoc != null) step.setText("Envoi de la demande (avec « " + currentDoc.getFileName() + " »)…");
        new SwingWorker<Map<String, Object>, Void>() {
            protected Map<String, Object> doInBackground() throws Exception { return job.call(); }

            protected void done() {
                dlg.dispose();
                try {
                    done.accept(this.get());
                } catch (Exception ex) {
                    Throwable t = ex instanceof ExecutionException && ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(app, "<html><body style='width:420px'>" + Util.xesc(String.valueOf(t.getMessage())).replace("\n", "<br>") + "</body></html>", title, JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
        dlg.setVisible(true);
    }

    static volatile Gemini.Progress progress = s -> {};

    // ------------------------------------------------------------------ contexte du projet

    static String context(Model m, int maxReqs) {
        Reverse rv = new Reverse(m);
        Map<String, Object> s = rv.spec();
        StringBuilder b = new StringBuilder();
        b.append("Système : ").append(Json.str(Json.map(s, "systeme"), "nom")).append(" — ").append(Json.str(Json.map(s, "systeme"), "description")).append('\n');
        int n = 0;
        b.append("Exigences et besoins existants :\n");
        for (Model.Req r : m.reqs) {
            if (n++ >= maxReqs) { b.append("…\n"); break; }
            b.append("- ").append(r.rid == null ? "" : r.rid).append(" ").append(m.byId.get(r.id).name).append(" : ").append(r.text == null ? "" : r.text.replace('\n', ' ')).append('\n');
        }
        b.append("Blocs existants : ");
        List<String> bl = new ArrayList<>();
        for (Model.El e : m.byId.values()) if (isBlock(m, e)) bl.add(e.name);
        b.append(String.join(", ", bl.subList(0, Math.min(80, bl.size())))).append('\n');
        return b.toString();
    }

    static boolean isBlock(Model m, Model.El e) {
        return e != null && e.type.equals("uml:Class") && !e.name.isEmpty() && !m.reqById.containsKey(e.id) && m.hasSt(e.id, "Block");
    }

    static final String ROLE = "Tu es un ingénieur système expert en SysML et en ingénierie des exigences. Réponds en français, au format JSON demandé.\n"
        + "RÈGLES : appuie-toi sur le cahier des charges joint (s'il y en a un) et sur le projet. N'invente aucun fonctionnement, valeur, acteur ou composant qui n'y figure pas : "
        + "si une information manque, écris « [à préciser] ». Quand un champ source existe, mets-y la courte citation EXACTE du cahier des charges qui justifie la proposition, "
        + "ou « projet » si elle vient du modèle, ou « déduction : … » (en quelques mots) si c'est une déduction raisonnable. "
        + "La source n'est jamais ta propre formulation ni le texte d'une exigence : c'est une phrase recopiée du document d'origine.\n";

    // ------------------------------------------------------------------ menu contextuel

    static void addMenu(JPopupMenu menu, App app, String ref) {
        if (app.project == null || !app.project.isZip || ref == null) return;
        Model m = app.model;
        Model.El e = m.byId.get(ref);
        if (e == null) return;
        JMenu ia = new JMenu("IA");
        ia.setIcon(Icons.badge("IA", new java.awt.Color(0x6D, 0x4A, 0xC8), java.awt.Color.WHITE));
        if (m.reqById.containsKey(ref)) {
            ia.add(DiagramCanvas.item("Reformuler l'exigence…", () -> reformulate(app, ref)));
            ia.add(DiagramCanvas.item("Dériver en sous-exigences…", () -> derive(app, ref)));
            ia.add(DiagramCanvas.item("Trouver les blocs qui la satisfont…", () -> satisfiersOf(app, ref)));
        } else if (isBlock(m, e)) {
            ia.add(DiagramCanvas.item("Proposer une décomposition (sous-blocs)…", () -> decompose(app, ref)));
            ia.add(DiagramCanvas.item("Trouver les exigences qu'il satisfait…", () -> reqsOf(app, ref)));
        } else if (e.type.equals("uml:UseCase")) {
            ia.add(DiagramCanvas.item("Proposer le scénario (diagramme de séquence)…", () -> scenario(app, ref)));
        } else return;
        menu.addSeparator();
        menu.add(ia);
    }

    static Object[] cfg(App app) { return app.aiSettings(false); }

    static String after(App app) { return "  ·  requêtes IA aujourd'hui : " + today(); }

    // ------------------------------------------------------------------ exigences

    static void reformulate(App app, String id) {
        Object[] c = cfg(app);
        if (c == null) return;
        Model m = app.model;
        Model.Req q = m.reqById.get(id);
        String name = m.byId.get(id).name, text = q.text == null ? "" : q.text;
        String prompt = ROLE + "Reformule l'exigence ci-dessous pour qu'elle soit claire, atomique (une seule exigence), vérifiable, sans ambiguïté ni mot vague (« rapide », « facile », « etc. »), "
            + "de la forme « Le <système> doit … ». Garde le sens. N'invente pas de valeur chiffrée : écris « [à préciser] ». Le nom commence par un verbe à l'infinitif (2 à 6 mots). "
            + "Dans justification, explique en une ou deux phrases ce que tu as amélioré.\n\n" + context(m, 60) + "\nEXIGENCE À REFORMULER : " + (q.rid == null ? "" : q.rid) + " — " + name + " : " + text + "\n";
        Map<String, Object> schema = Gemini.O(List.of("nom", "texte", "justification"), "nom", Gemini.S(), "texte", Gemini.S(), "justification", Gemini.S());
        run(app, "Reformuler l'exigence", () -> ask((Ai.Provider) c[0], (String) c[1], prompt, schema, progress), r -> {
            JTextField nf = new JTextField(Json.str(r, "nom"), 40);
            JTextArea tf = new JTextArea(Json.str(r, "texte"), 4, 40);
            tf.setLineWrap(true);
            tf.setWrapStyleWord(true);
            JPanel p = new JPanel(new BorderLayout(6, 6));
            p.add(new JLabel("<html><body style='width:440px'><b>Avant</b><br>" + Util.xesc(name) + "<br><i>" + Util.xesc(text) + "</i><br><br><b>Proposition</b> (modifiable)</body></html>"), "North");
            JPanel f = new JPanel(new BorderLayout(4, 4));
            f.add(nf, "North");
            f.add(new JScrollPane(tf), "Center");
            p.add(f, "Center");
            p.add(new JLabel("<html><body style='width:440px'><small>" + Util.xesc(Json.str(r, "justification")) + "</small></body></html>"), "South");
            if (JOptionPane.showConfirmDialog(app, p, "Reformuler " + (q.rid == null ? "" : q.rid), JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != 0) return;
            String nn = nf.getText().strip(), nt = tf.getText().strip();
            if (app.apply(t -> Edits.setReq(t, id, nn.isEmpty() ? null : nn, q.rid == null ? "" : q.rid, nt, null), "Exigence " + (q.rid == null ? "" : q.rid) + " reformulée par l'IA"))
                app.flash("Exigence reformulée. Ctrl+Z pour revenir." + after(app), false);
        });
    }

    static void derive(App app, String id) {
        Object[] c = cfg(app);
        if (c == null) return;
        Model m = app.model;
        Model.Req q = m.reqById.get(id);
        String prompt = ROLE + "Dérive l'exigence ci-dessous en 2 à 6 sous-exigences plus détaillées, chacune atomique et vérifiable (« Le <système> doit … »), sans recopier des exigences qui existent déjà. "
            + "N'invente pas de valeur chiffrée : « [à préciser] ». categorie parmi Fonctionnelle, Performance, Interface, Opérationnelle, Contrainte.\n\n" + context(m, 120)
            + "\nEXIGENCE PARENTE : " + (q.rid == null ? "" : q.rid) + " — " + m.byId.get(id).name + " : " + (q.text == null ? "" : q.text) + "\n";
        Map<String, Object> schema = Gemini.O(List.of("exigences"), "exigences", Gemini.A(Gemini.O(List.of("nom", "texte", "source"), "nom", Gemini.S(), "texte", Gemini.S(), "categorie", Gemini.S(), "source", Gemini.S())));
        run(app, "Dériver l'exigence", () -> ask((Ai.Provider) c[0], (String) c[1], prompt, schema, progress), r -> {
            List<Object> ex = Json.list(r, "exigences");
            if (ex.isEmpty()) { app.flash("L'IA n'a rien proposé.", true); return; }
            Model mm = app.model;
            String base = q.rid == null || q.rid.isEmpty() ? "REQ" : q.rid;
            List<String[]> rows = new ArrayList<>();
            int k = nextChild(mm, base);
            for (Object o : ex) rows.add(new String[]{base + "." + String.format("%02d", k++), Json.str(o, "nom"), Json.str(o, "texte"), Json.str(o, "source")});
            List<String[]> pick = pick(app, "Sous-exigences de " + base, "Coche les sous-exigences à créer (liées par « deriveReqt » à " + base + ") :", new String[]{"Id", "Nom", "Texte", "Source"}, rows);
            if (pick.isEmpty()) return;
            String owner = mm.ownerPackageId(id);
            List<String> created = new ArrayList<>();
            if (app.apply(t -> {
                for (String[] row : pick) {
                    t = Edits.addReq(t, owner, row[0], row[1], row[2], null);
                    String nid = Edits.lastNew;
                    if (row.length > 3) t = Sources.put(t, nid, row[3]);
                    t = Edits.setReq(t, nid, row[1], row[0], row[2], null);
                    created.add(nid);
                    t = link(t, owner, "DeriveReqt", nid, id);
                }
                return t;
            }, pick.size() + " sous-exigence(s) de " + base + " créée(s) par l'IA")) {
                showOnDiagram(app, id, "Exigences");
                app.flash(pick.size() + " sous-exigence(s) créée(s)." + after(app), false);
            }
        });
    }

    static int nextChild(Model m, String base) {
        int max = 0;
        for (Model.Req r : m.reqs) {
            if (r.rid == null || !r.rid.startsWith(base + ".")) continue;
            String rest = r.rid.substring(base.length() + 1);
            if (rest.matches("\\d+")) max = Math.max(max, Integer.parseInt(rest));
        }
        return max + 1;
    }

    static void satisfiersOf(App app, String id) {
        Object[] c = cfg(app);
        if (c == null) return;
        Model m = app.model;
        Model.Req q = m.reqById.get(id);
        Map<String, String> blocks = new LinkedHashMap<>();
        for (Model.El e : m.byId.values()) if (isBlock(m, e)) blocks.put(e.name, e.id);
        if (blocks.isEmpty()) { app.flash("Aucun bloc dans le projet.", true); return; }
        Set<String> already = new HashSet<>();
        for (Model.Rel r : m.rels) if (r.kind.equals("Satisfy") && r.to.contains(id)) already.addAll(r.from);
        String prompt = ROLE + "Parmi les blocs ci-dessous, indique ceux qui doivent satisfaire (« satisfy ») l'exigence donnée, avec une justification courte. Utilise exactement les noms de la liste. "
            + "N'en mets que s'ils sont pertinents.\n\nBLOCS : " + String.join(" | ", blocks.keySet()) + "\n\nEXIGENCE : " + (q.rid == null ? "" : q.rid) + " — " + m.byId.get(id).name + " : " + (q.text == null ? "" : q.text) + "\n";
        Map<String, Object> schema = Gemini.O(List.of("liens"), "liens", Gemini.A(Gemini.O(List.of("bloc", "justification"), "bloc", Gemini.S(), "justification", Gemini.S())));
        run(app, "Trouver les blocs", () -> ask((Ai.Provider) c[0], (String) c[1], prompt, schema, progress), r -> {
            List<String[]> rows = new ArrayList<>();
            for (Object o : Json.list(r, "liens")) {
                String bid = blocks.get(Json.str(o, "bloc"));
                if (bid != null && !already.contains(bid)) rows.add(new String[]{Json.str(o, "bloc"), Json.str(o, "justification"), bid});
            }
            if (rows.isEmpty()) { app.flash("Aucun nouveau bloc proposé." + after(app), false); return; }
            List<String[]> pick = pick(app, "Blocs qui satisfont " + (q.rid == null ? "" : q.rid), "Coche les liens « satisfy » à créer :", new String[]{"Bloc", "Justification"}, rows);
            addSatisfy(app, pick, row -> new String[]{row[2], id}, id, "Blocs et classes");
        });
    }

    // ------------------------------------------------------------------ blocs

    static void reqsOf(App app, String bid) {
        Object[] c = cfg(app);
        if (c == null) return;
        Model m = app.model;
        if (m.reqs.isEmpty()) { app.flash("Aucune exigence dans le projet.", true); return; }
        Set<String> already = new HashSet<>();
        for (Model.Rel r : m.rels) if (r.kind.equals("Satisfy") && r.from.contains(bid)) already.addAll(r.to);
        Map<String, String> byRid = new LinkedHashMap<>();
        for (Model.Req q : m.reqs) if (q.rid != null && !q.rid.isEmpty()) byRid.put(q.rid, q.id);
        String prompt = ROLE + "Indique les exigences (par leur identifiant exact) que le bloc donné doit satisfaire, avec une justification courte. Ne retiens que les exigences vraiment portées par ce bloc.\n\n"
            + context(m, 200) + "\nBLOC : " + m.byId.get(bid).name + docOf(m, bid) + "\n";
        Map<String, Object> schema = Gemini.O(List.of("liens"), "liens", Gemini.A(Gemini.O(List.of("exigence_id", "justification"), "exigence_id", Gemini.S(), "justification", Gemini.S())));
        run(app, "Trouver les exigences", () -> ask((Ai.Provider) c[0], (String) c[1], prompt, schema, progress), r -> {
            List<String[]> rows = new ArrayList<>();
            for (Object o : Json.list(r, "liens")) {
                String rid = Json.str(o, "exigence_id").trim();
                String qid = byRid.get(rid);
                if (qid != null && !already.contains(qid)) rows.add(new String[]{rid, app.model.byId.get(qid).name, Json.str(o, "justification"), qid});
            }
            if (rows.isEmpty()) { app.flash("Aucune nouvelle exigence proposée." + after(app), false); return; }
            List<String[]> pick = pick(app, "Exigences satisfaites par " + app.model.byId.get(bid).name, "Coche les liens « satisfy » à créer :", new String[]{"Id", "Exigence", "Justification"}, rows);
            addSatisfy(app, pick, row -> new String[]{bid, row[3]}, bid, "Exigences");
        });
    }

    static String docOf(Model m, String id) {
        String d = new Reverse(m).doc(m.byId.get(id));
        return d.isEmpty() ? "" : " — " + d;
    }

    static void addSatisfy(App app, List<String[]> pick, java.util.function.Function<String[], String[]> ends, String anchor, String group) {
        if (pick.isEmpty()) return;
        Model m = app.model;
        if (app.apply(t -> {
            for (String[] row : pick) {
                String[] e = ends.apply(row);
                t = link(t, m.ownerPackageId(e[0]), "Satisfy", e[0], e[1]);
            }
            return t;
        }, pick.size() + " lien(s) « satisfy » ajouté(s) par l'IA")) {
            showOnDiagram(app, anchor, group);
            app.flash(pick.size() + " lien(s) « satisfy » ajouté(s)." + after(app), false);
        }
    }

    static void decompose(App app, String bid) {
        Object[] c = cfg(app);
        if (c == null) return;
        Model m = app.model;
        String name = m.byId.get(bid).name;
        Set<String> existing = new HashSet<>();
        for (Model.El e : m.byId.values()) if (isBlock(m, e)) existing.add(e.name);
        String prompt = ROLE + "Propose la décomposition du bloc donné en 2 à 7 sous-blocs (composants physiques ou logiques) cohérents avec les exigences du projet. "
            + "Pour chacun : nom court, description en une phrase, multiplicité (nombre d'exemplaires, « 1 » par défaut). Ne propose pas un bloc qui existe déjà sous le même nom.\n\n"
            + context(m, 150) + "\nBLOC À DÉCOMPOSER : " + name + docOf(m, bid) + "\n";
        Map<String, Object> schema = Gemini.O(List.of("composants"), "composants", Gemini.A(Gemini.O(List.of("nom", "description", "source"), "nom", Gemini.S(), "description", Gemini.S(), "multiplicite", Gemini.S(), "source", Gemini.S())));
        run(app, "Décomposer " + name, () -> ask((Ai.Provider) c[0], (String) c[1], prompt, schema, progress), r -> {
            List<String[]> rows = new ArrayList<>();
            for (Object o : Json.list(r, "composants")) {
                String n = Json.str(o, "nom").strip();
                if (n.isEmpty() || existing.contains(n)) continue;
                String mu = Json.str(o, "multiplicite").strip();
                rows.add(new String[]{n, mu.isEmpty() ? "1" : mu, Json.str(o, "description"), Json.str(o, "source")});
            }
            if (rows.isEmpty()) { app.flash("L'IA n'a rien proposé de nouveau." + after(app), false); return; }
            List<String[]> pick = pick(app, "Décomposition de " + name, "Coche les sous-blocs à créer (reliés à « " + name + " » par une composition) :", new String[]{"Bloc", "Multiplicité", "Description", "Source"}, rows);
            if (pick.isEmpty()) return;
            String pkg = app.model.ownerPackageId(bid);
            if (app.apply(t -> {
                for (String[] row : pick) {
                    t = Edits.addElement(t, pkg, "Block", row[0]);
                    String nid = Edits.lastNew;
                    if (row.length > 3) t = Sources.put(t, nid, row[3]);
                    if (!row[2].isBlank()) t = Edits4.setDoc(t, nid, row[2]);
                    t = composition(t, pkg, bid, nid, row[1]);
                }
                return t;
            }, pick.size() + " sous-bloc(s) de « " + name + " » créé(s) par l'IA")) {
                showOnDiagram(app, bid, "Blocs et classes");
                app.flash(pick.size() + " sous-bloc(s) créé(s)." + after(app), false);
            }
        });
    }

    // ------------------------------------------------------------------ écritures

    /** Lien stéréotypé SysML (Satisfy, DeriveReqt, Refine, Trace…) rangé dans le paquet donné. */
    static String link(String t, String pkg, String kind, String client, String supplier) {
        String pre = Edits.sysml(t);
        String id = Edits.newId(t + client + supplier);
        t = Edits.insertInto(t, pkg, "<packagedElement xmi:type='uml:Abstraction' xmi:id='" + id + "'><client xmi:idref='" + client + "'/><supplier xmi:idref='" + supplier + "'/></packagedElement>");
        return Edits.addRoot(t, "<" + pre + ":" + kind + " xmi:id='" + Edits.newId(t + id) + "' base_Abstraction='" + id + "'/>");
    }

    static String lastPartProp;

    /** Composition tout → partie, avec la multiplicité côté partie. */
    static String composition(String t, String pkg, String whole, String part, String mult) {
        String as = Edits.newId(t + whole + part), pe = Edits.newId(t + as), oe = Edits.newId(t + pe);
        String lo = "1", up = "1";
        Matcher mm = Pattern.compile("^\\s*(\\d+|\\*)\\s*(?:\\.\\.\\s*(\\d+|\\*))?\\s*$").matcher(mult == null ? "" : mult);
        if (mm.find()) {
            lo = mm.group(1).equals("*") ? "0" : mm.group(1);
            up = mm.group(2) != null ? mm.group(2) : mm.group(1);
        }
        String upv = up.equals("*") ? "-1" : up;
        String mv = "<lowerValue xmi:type='uml:LiteralInteger' xmi:id='" + Edits.newId(t + "lo" + pe) + "' value='" + lo + "'/>"
            + "<upperValue xmi:type='uml:LiteralUnlimitedNatural' xmi:id='" + Edits.newId(t + "up" + pe) + "' value='" + upv + "'/>";
        t = Edits.insertInto(t, whole, "<ownedAttribute xmi:type='uml:Property' xmi:id='" + pe + "' visibility='public' aggregation='composite' type='" + part + "' association='" + as + "'>" + mv + "</ownedAttribute>");
        lastPartProp = pe;
        return Edits.insertInto(t, pkg, "<packagedElement xmi:type='uml:Association' xmi:id='" + as + "'><memberEnd xmi:idref='" + pe + "'/><memberEnd xmi:idref='" + oe
            + "'/><ownedEnd xmi:type='uml:Property' xmi:id='" + oe + "' visibility='public' type='" + whole + "' association='" + as + "'/></packagedElement>");
    }

    /** Si l'élément est sur le diagramme ouvert, on y affiche aussi ce qui vient d'être créé. */
    static void showOnDiagram(App app, String anchor, String group) {
        if (app.curData == null || app.curDia == null || !Edits4.copyable(app.curDia) || !app.curData.views.containsKey(anchor)) return;
        List<Edits4.Related> rel = new ArrayList<>();
        for (Edits4.Related r : Edits4.related(app.model, app.curData, anchor)) if (group == null || r.group.equals(group)) rel.add(r);
        if (rel.isEmpty()) return;
        if (!app.editMode) app.setEditMode(true);
        Model.Dia d = app.curDia;
        DiagramData dd = app.curData;
        app.applyDia(st -> Edits4.showRelated(st, app.model, d, dd, anchor, rel), rel.size() + " élément(s) ajouté(s) au diagramme");
    }

    // ------------------------------------------------------------------ choix

    /** Tableau à cocher (tout coché par défaut). Les colonnes supplémentaires des lignes ne sont pas affichées. */
    static List<String[]> pick(App app, String title, String intro, String[] cols, List<String[]> rows) {
        Object[] head = new Object[cols.length + 1];
        head[0] = "";
        System.arraycopy(cols, 0, head, 1, cols.length);
        DefaultTableModel tm = new DefaultTableModel(head, 0) {
            @Override public Class<?> getColumnClass(int c) { return c == 0 ? Boolean.class : String.class; }
            @Override public boolean isCellEditable(int r, int c) { return true; }
        };
        for (String[] r : rows) {
            Object[] v = new Object[cols.length + 1];
            v[0] = Boolean.TRUE;
            for (int i = 0; i < cols.length; i++) v[i + 1] = r[i];
            tm.addRow(v);
        }
        JTable t = new JTable(tm);
        t.setRowHeight(24);
        t.getColumnModel().getColumn(0).setMaxWidth(30);
        JScrollPane sp = new JScrollPane(t);
        sp.setPreferredSize(new Dimension(760, Math.min(420, 60 + rows.size() * 26)));
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.add(new JLabel("<html><body style='width:700px'>" + Util.xesc(intro) + "<br><small>Tu peux modifier le texte des cellules avant de valider.</small></body></html>"), "North");
        p.add(sp, "Center");
        if (JOptionPane.showConfirmDialog(app, p, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != 0) return List.of();
        if (t.isEditing()) t.getCellEditor().stopCellEditing();
        List<String[]> out = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            if (!Boolean.TRUE.equals(tm.getValueAt(i, 0))) continue;
            String[] r = rows.get(i).clone();
            for (int k = 0; k < cols.length; k++) r[k] = String.valueOf(tm.getValueAt(i, k + 1)).strip();
            out.add(r);
        }
        return out;
    }

    // ------------------------------------------------------------------ scénario

    /** Clic droit sur un cas d'utilisation : l'IA propose le scénario nominal, 6TM dessine le diagramme de séquence. */
    static void scenario(App app, String ucId) {
        Object[] c = cfg(app);
        if (c == null) return;
        Model m = app.model;
        Model.El uc = m.byId.get(ucId);
        Map<String, Object> spec = new Reverse(m).spec();
        String sys = Json.str(Json.map(spec, "systeme"), "nom");
        if (sys.isEmpty()) { app.flash("Système du projet introuvable : le scénario a besoin d'un bloc « Système ».", true); return; }
        Set<String> allowed = new java.util.LinkedHashSet<>();
        allowed.add(sys);
        List<String> linked = new ArrayList<>(), refined = new ArrayList<>(), incl = new ArrayList<>();
        for (Model.El e : m.byId.values()) {
            if (e.name.isEmpty()) continue;
            if (e.type.equals("uml:Actor")) allowed.add(e.name);
        }
        for (Object x : Json.list(spec, "systemes_externes")) allowed.add(Json.str(x, "nom"));
        for (Object x : Json.list(spec, "parties_prenantes")) allowed.add(Json.str(x, "nom"));
        for (Model.Rel r : m.rels) {
            if (r.kind.equals("Association")) {
                String o = r.from.contains(ucId) ? r.t() : r.to.contains(ucId) ? r.f() : null;
                if (o != null && m.byId.containsKey(o) && !m.label(o).isEmpty()) linked.add(m.label(o));
            } else if (r.kind.equals("Refine") && r.from.contains(ucId) && r.t() != null) {
                Model.Req q = m.reqById.get(r.t());
                if (q != null) refined.add((q.rid == null ? "" : q.rid + " ") + m.byId.get(q.id).name + " : " + (q.text == null ? "" : q.text));
            } else if (r.kind.equals("Include") && r.from.contains(ucId) && r.t() != null) incl.add(m.label(r.t()));
        }
        String prompt = ROLE + "Produis le scénario nominal (diagramme de séquence) du cas d'utilisation ci-dessous : 3 à 10 messages ordonnés entre le système et les acteurs ou systèmes externes. "
            + "participants : noms EXACTS pris dans la liste autorisée (le système « " + sys + " » en fait partie). Chaque message : de, vers (noms exacts), message (action courte à l'infinitif, ex. « Demander une mesure »), source.\n"
            + "Participants autorisés : " + String.join(" | ", allowed) + "\n\n" + context(m, 120)
            + "\nCAS D'UTILISATION : " + uc.name + (linked.isEmpty() ? "" : "\nRelié à : " + String.join(", ", linked))
            + (refined.isEmpty() ? "" : "\nExigence(s) raffinée(s) : " + String.join(" ; ", refined))
            + (incl.isEmpty() ? "" : "\nInclut : " + String.join(", ", incl)) + "\n";
        Map<String, Object> schema = Gemini.O(List.of("participants", "messages"), "participants", Gemini.A(Gemini.S()),
            "messages", Gemini.A(Gemini.O(List.of("de", "vers", "message", "source"), "de", Gemini.S(), "vers", Gemini.S(), "message", Gemini.S(), "source", Gemini.S())));
        run(app, "Scénario de « " + uc.name + " »", () -> ask((Ai.Provider) c[0], (String) c[1], prompt, schema, progress), r -> {
            List<String[]> rows = new ArrayList<>();
            int bad = 0;
            for (Object o : Json.list(r, "messages")) {
                String de = Json.str(o, "de").strip(), vers = Json.str(o, "vers").strip();
                if (!allowed.contains(de) || !allowed.contains(vers)) { bad++; continue; }
                rows.add(new String[]{de, vers, Json.str(o, "message").strip(), Json.str(o, "source")});
            }
            if (rows.isEmpty()) { app.flash("L'IA n'a pas proposé de scénario exploitable." + after(app), true); return; }
            List<String[]> pick = pick(app, "Scénario de « " + uc.name + " »", "Messages proposés, dans l'ordre" + (bad > 0 ? " (" + bad + " message(s) entre des participants inconnus ont été écartés)" : "")
                + ". Décoche ou modifie avant de créer le diagramme :", new String[]{"De", "Vers", "Message", "Source"}, rows);
            if (pick.isEmpty()) return;
            buildScenario(app, ucId, uc.name, sys, pick);
        });
    }

    /** Construit le diagramme de séquence avec le générateur de 6TM, puis l'ajoute au projet en une étape annulable. */
    static void buildScenario(App app, String ucId, String ucName, String sys, List<String[]> msgs) {
        Model m = app.model;
        Map<String, Object> spec = new Reverse(m).spec();
        Set<String> parts = new java.util.LinkedHashSet<>();
        parts.add(sys);
        List<Object> ml = new ArrayList<>();
        for (String[] r : msgs) {
            parts.add(r[0]);
            parts.add(r[1]);
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("de", r[0]);
            x.put("vers", r[1]);
            x.put("message", r[2]);
            ml.add(x);
        }
        Map<String, Object> sc = new LinkedHashMap<>();
        sc.put("exigence", "");
        sc.put("participants", new ArrayList<>(parts));
        sc.put("messages", ml);
        spec.put("scenarios", List.of(sc));
        Set<String> before = new HashSet<>();
        for (Model.Dia d : m.diagrams) before.add(d.id);
        Project.State next;
        try {
            Path tmp = java.nio.file.Files.createTempFile("6tm_scenario", ".mdzip");
            app.project.save(tmp);
            byte[] bytes = java.nio.file.Files.readAllBytes(tmp);
            java.nio.file.Files.deleteIfExists(tmp);
            Object[] res;
            synchronized (CdcGen.class) {
                CdcGen.skipArch = true;
                CdcGen.sdName = "DS " + ucName;
                CdcGen.sdOwner = ucId;
                try {
                    res = CdcGen.improve(spec, bytes, m);
                } finally {
                    CdcGen.skipArch = false;
                    CdcGen.sdName = null;
                    CdcGen.sdOwner = null;
                }
            }
            next = Project.load((byte[]) res[0], app.project.fileName, null).state;
            Model nm = new Model(next);
            List<Model.El> newMsgs = new ArrayList<>();
            for (Model.El e : nm.byId.values()) if (e.type.equals("uml:Message") && !m.byId.containsKey(e.id)) newMsgs.add(e);
            Map<String, String[]> add = new LinkedHashMap<>();
            for (String[] r : msgs) {
                String[] k = r.length > 3 ? Sources.parse(r[3]) : null;
                if (k == null) continue;
                for (Model.El e : newMsgs) if (e.name.strip().equals(r[2].strip()) && !add.containsKey(e.id)) { add.put(e.id, k); break; }
            }
            if (!add.isEmpty()) next = next.with(Sources.putAll(next.text, add));
        } catch (Exception e) {
            JOptionPane.showMessageDialog(app, "Création du scénario impossible :\n" + e.getMessage(), "Scénario", JOptionPane.WARNING_MESSAGE);
            return;
        }
        final Project.State ns = next;
        if (app.applyAll(st -> ns, "Scénario « " + ucName + " » proposé par l'IA")) {
            for (Model.Dia d : app.model.diagrams) {
                if (!before.contains(d.id) && d.kind != null && d.kind.contains("Sequence")) {
                    app.openDiagram(d.id, false);
                    app.showDiagramTab();
                    break;
                }
            }
            app.flash("Scénario créé (" + msgs.size() + " messages). Ctrl+Z pour l'annuler." + after(app), false);
        }
    }
}
