package sixtm;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Sources des éléments proposés par l'IA : la phrase du cahier des charges qui justifie chaque élément.
 * Stockées dans le projet sous forme de commentaires UML (paquetage « Sources IA (6TM) »), donc lisibles
 * aussi dans Cameo. 6TM vérifie lui-même que chaque citation figure bien dans le cahier des charges.
 */
final class Sources {
    static final String PKG = "Sources IA (6TM)";
    static final String TAG = "[Source IA · ";
    private static final Pattern BODY = Pattern.compile("^\\[Source IA · ([^\\]]+)\\]\\s*(.*)$", Pattern.DOTALL);

    private Sources() {
    }

    // ------------------------------------------------------------------ lecture / écriture dans le modèle

    record Src(String commentId, String target, String kind, String quote) {
    }

    static String label(String kind) {
        return switch (kind) {
            case "deduction" -> "déduction";
            case "projet" -> "projet";
            case "aucune" -> "non justifié";
            default -> "cahier des charges";
        };
    }

    static String kindOfLabel(String l) {
        return switch (l.strip()) {
            case "déduction" -> "deduction";
            case "projet" -> "projet";
            case "non justifié" -> "aucune";
            default -> "cdc";
        };
    }

    /** Interprète le champ « source » rendu par l'IA : {sorte, texte}, ou null s'il est vide. */
    static String[] parse(String s) {
        if (s == null) return null;
        s = s.strip();
        if (s.isEmpty()) return null;
        String l = fold(s);
        if (l.startsWith("deduction") || l.startsWith("deduit")) {
            int c = s.indexOf(':');
            return new String[]{"deduction", c >= 0 ? s.substring(c + 1).strip() : s};
        }
        if (l.equals("projet") || l.startsWith("projet ") || l.startsWith("projet:") || l.startsWith("projet (") || l.startsWith("modele")) {
            int c = s.indexOf(':');
            return new String[]{"projet", c >= 0 ? s.substring(c + 1).strip() : ""};
        }
        if (l.equals("aucune") || l.equals("aucun") || l.equals("none") || l.startsWith("aucune source") || l.startsWith("[a preciser]") || l.startsWith("non justifi")) return new String[]{"aucune", ""};
        if (l.startsWith("cahier des charges :") || l.startsWith("cdc :") || l.startsWith("cdc:")) s = s.substring(s.indexOf(':') + 1).strip();
        s = s.replaceAll("^[«\"“„‘'\\s]+", "").replaceAll("[»\"”’'\\s]+$", "");
        return s.isEmpty() ? null : new String[]{"cdc", s};
    }

    static List<Src> read(Model m) {
        List<Src> r = new ArrayList<>();
        if (m == null || m.doc == null) return r;
        NodeList pk = m.doc.getElementsByTagName("packagedElement");
        for (int i = 0; i < pk.getLength(); i++) {
            Element p = (Element) pk.item(i);
            if (!"uml:Package".equals(p.getAttribute("xmi:type")) || !PKG.equals(p.getAttribute("name"))) continue;
            for (Node n = p.getFirstChild(); n != null; n = n.getNextSibling()) {
                if (!(n instanceof Element c) || !c.getTagName().equals("ownedComment")) continue;
                Matcher bm = BODY.matcher(c.getAttribute("body"));
                if (!bm.matches()) continue;
                NodeList ae = c.getElementsByTagName("annotatedElement");
                if (ae.getLength() == 0) continue;
                String t = ((Element) ae.item(0)).getAttribute("xmi:idref");
                if (!m.byId.containsKey(t)) continue;
                r.add(new Src(c.getAttribute("xmi:id"), t, kindOfLabel(bm.group(1)), bm.group(2).strip()));
            }
        }
        return r;
    }

    static Map<String, Src> byTarget(Model m) {
        Map<String, Src> r = new LinkedHashMap<>();
        for (Src s : read(m)) r.put(s.target(), s);
        return r;
    }

    private static final Pattern PKG_RE = Pattern.compile("<packagedElement xmi:type=['\"]uml:Package['\"] xmi:id=['\"]([^'\"]+)['\"] name=['\"]" + Pattern.quote(PKG) + "['\"]");

    private static String pkgId(String t) {
        Matcher m = PKG_RE.matcher(t);
        return m.find() ? m.group(1) : null;
    }

    private static String ensurePkg(String t) {
        if (pkgId(t) != null) return t;
        Matcher m = Pattern.compile("<uml:Model\\b[^>]*?xmi:id=['\"]([^'\"]+)['\"]").matcher(t);
        if (!m.find()) throw new Edits.EditError("Modèle racine introuvable.");
        return Edits.insertInto(t, m.group(1), "<packagedElement xmi:type='uml:Package' xmi:id='" + Edits.newId(t) + "' name='" + PKG + "'/>");
    }

    /** Retire la source rattachée à un élément (s'il y en a une). */
    static String dropFor(String t, String target) {
        return t.replaceAll("[\\t ]*<ownedComment xmi:type=['\"]uml:Comment['\"] xmi:id=['\"][^'\"]+['\"] body=['\"]\\[Source IA [^'\"]*['\"]>\\s*<annotatedElement xmi:idref=['\"]" + Pattern.quote(target) + "['\"]/>\\s*</ownedComment>\\n?", "");
    }

    /** Rattache une source (texte brut rendu par l'IA, ou null) à un élément ; remplace l'ancienne. */
    static String put(String t, String target, String raw) {
        String[] k = parse(raw);
        return k == null ? t : put(t, target, k[0], k[1]);
    }

    static String put(String t, String target, String kind, String quote) {
        Map<String, String[]> one = new LinkedHashMap<>();
        one.put(target, new String[]{kind, quote});
        return putAll(t, one);
    }

    static String putAll(String t, Map<String, String[]> src) {
        if (src.isEmpty()) return t;
        for (String target : src.keySet()) t = dropFor(t, target);
        t = ensurePkg(t);
        String pid = pkgId(t);
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String[]> e : src.entrySet()) {
            String q = e.getValue()[1] == null ? "" : e.getValue()[1].strip();
            if (e.getValue()[0].equals("deduction")) q = q.replaceFirst("(?i)^d[ée]duction\\s*:?\\s*", "");
            String body = TAG + label(e.getValue()[0]) + "] " + q;
            if (sb.length() > 0) sb.append("\n\t\t");
            sb.append("<ownedComment xmi:type='uml:Comment' xmi:id='").append(Edits.newId(t)).append("' body='").append(Util.xesc(body.strip()))
                .append("'>\n\t\t\t<annotatedElement xmi:idref='").append(e.getKey()).append("'/>\n\t\t</ownedComment>");
        }
        return Edits.insertInto(t, pid, sb.toString());
    }

    /** Après une génération complète : rattache les sources renvoyées par l'IA aux éléments créés. */
    static String fromSpec(String t, Model m, Map<String, Object> spec) {
        Map<String, Src> have = byTarget(m);
        Map<String, String> reqByRid = new HashMap<>();
        for (Model.Req q : m.reqs) if (q.rid != null && !q.rid.isEmpty()) reqByRid.put(q.rid.toUpperCase(), q.id);
        Map<String, String> byName = new HashMap<>();
        for (Model.El e : m.byId.values()) {
            if (e.name.isEmpty()) continue;
            if (e.type.equals("uml:UseCase") || e.type.equals("uml:Actor") || (e.type.equals("uml:Class") && AiTools.isBlock(m, e))) byName.putIfAbsent(e.type + "|" + fold(e.name), e.id);
        }
        Map<String, String[]> add = new LinkedHashMap<>();
        for (String key : new String[]{"besoins", "exigences"})
            for (Object o : Json.list(spec, key)) addIf(add, have, reqByRid.get(Json.str(o, "id").strip().toUpperCase()), Json.str(o, "source"));
        for (Object o : Json.list(spec, "cas_utilisation")) addIf(add, have, byName.get("uml:UseCase|" + fold(Json.str(o, "nom"))), Json.str(o, "source"));
        for (String key : new String[]{"parties_prenantes", "systemes_externes"})
            for (Object o : Json.list(spec, key)) {
                String n = fold(Json.str(o, "nom"));
                String id = byName.get("uml:Actor|" + n);
                if (id == null) id = byName.get("uml:Class|" + n);
                addIf(add, have, id, Json.str(o, "source"));
            }
        for (Object o : Json.list(Json.map(spec, "architecture"), "composants")) addIf(add, have, byName.get("uml:Class|" + fold(Json.str(o, "nom"))), Json.str(o, "source"));
        // phases de vie : états de la machine à états « Cycle de vie »
        Map<String, String> phaseByName = new HashMap<>();
        for (Model.El e : m.byId.values()) {
            if (!e.type.equals("uml:State") || e.name.isEmpty() || e.el == null) continue;
            for (Node n = e.el.getParentNode(); n instanceof Element p; n = n.getParentNode())
                if ("uml:StateMachine".equals(p.getAttribute("xmi:type"))) { if (fold(p.getAttribute("name")).contains("cycle de vie")) phaseByName.putIfAbsent(fold(e.name), e.id); break; }
        }
        for (Object o : Json.list(spec, "phases")) addIf(add, have, phaseByName.get(fold(Json.str(o, "nom"))), Json.str(o, "source"));
        if (add.isEmpty()) return t;
        try {
            return putAll(t, add);
        } catch (RuntimeException e) {
            return t;
        }
    }

    private static void addIf(Map<String, String[]> add, Map<String, Src> have, String id, String raw) {
        if (id == null || have.containsKey(id) || add.containsKey(id)) return;
        String[] k = parse(raw);
        if (k != null) add.put(id, k);
    }

    /** Spec en attente : posée juste avant d'ouvrir un projet généré, consommée par App.openGenerated. */
    static volatile Map<String, Object> lastSpec;

    // ------------------------------------------------------------------ vérification des citations

    static String fold(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFKD).replaceAll("\\p{M}", "").toLowerCase().strip();
    }

    /** Texte du cahier des charges, découpé en pages, avec un index « lettres et chiffres seulement » pour retrouver les citations. */
    static final class Doc {
        final String name;
        final String text;
        final List<Integer> pageStart = new ArrayList<>();
        final boolean paged;
        final StringBuilder norm = new StringBuilder();
        int[] orig;
        final Map<String, List<int[]>> tri = new HashMap<>();

        Doc(String name, List<String> pages, boolean paged) {
            this.name = name;
            this.paged = paged;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < pages.size(); i++) {
                if (paged) sb.append(i == 0 ? "" : "\n\n").append("——— Page ").append(i + 1).append(" ———\n");
                pageStart.add(sb.length());
                sb.append(pages.get(i).replace("\r", ""));
            }
            this.text = sb.toString();
            int[] o = new int[text.length() * 2 + 16];
            int k = 0;
            List<String> words = new ArrayList<>();
            List<Integer> wpos = new ArrayList<>(), wend = new ArrayList<>();
            StringBuilder w = new StringBuilder();
            int ws = -1, we = -1;
            for (int i = 0; i < text.length(); i++) {
                String d = Normalizer.normalize(String.valueOf(text.charAt(i)), Normalizer.Form.NFKD);
                boolean any = false;
                for (int j = 0; j < d.length(); j++) {
                    char c = d.charAt(j);
                    if (Character.isLetterOrDigit(c)) {
                        if (k >= o.length) o = java.util.Arrays.copyOf(o, o.length * 2);
                        norm.append(Character.toLowerCase(c));
                        o[k++] = i;
                        if (w.length() == 0) ws = i;
                        we = i + 1;
                        w.append(Character.toLowerCase(c));
                        any = true;
                    }
                }
                if (!any && Character.getType(text.charAt(i)) != Character.NON_SPACING_MARK && w.length() > 0) {
                    words.add(w.toString());
                    wpos.add(ws);
                    wend.add(we);
                    w.setLength(0);
                }
            }
            if (w.length() > 0) { words.add(w.toString()); wpos.add(ws); wend.add(we); }
            this.orig = java.util.Arrays.copyOf(o, k);
            for (int i = 0; i + 2 < words.size(); i++) tri.computeIfAbsent(words.get(i) + " " + words.get(i + 1) + " " + words.get(i + 2), x -> new ArrayList<>()).add(new int[]{wpos.get(i), wend.get(i + 2)});
        }

        int pageOf(int pos) {
            int p = 0;
            for (int i = 0; i < pageStart.size(); i++) if (pageStart.get(i) <= pos) p = i;
            return p + 1;
        }
    }

    enum St { TROUVEE, APPROCHEE, INTROUVABLE, NON_VERIFIABLE, DEDUCTION, PROJET, NON_JUSTIFIEE, SANS }

    record Check(St st, int from, int to, int page) {
    }

    static Check check(Doc d, String kind, String quote) {
        switch (kind) {
            case "deduction": return new Check(St.DEDUCTION, -1, -1, 0);
            case "projet": return new Check(St.PROJET, -1, -1, 0);
            case "aucune": return new Check(St.NON_JUSTIFIEE, -1, -1, 0);
            default: break;
        }
        if (d == null) return new Check(St.NON_VERIFIABLE, -1, -1, 0);
        String[] frags = quote.split("\\[\\s*(?:…|\\.\\.\\.)\\s*\\]|…|\\.\\.\\.");
        int first = -1, last = -1, n = 0;
        boolean all = true;
        int from = 0;
        for (String f : frags) {
            String nf = norm(f);
            if (nf.length() < 6) continue;
            n++;
            int i = d.norm.indexOf(nf, from);
            if (i < 0) i = d.norm.indexOf(nf);
            if (i < 0) { all = false; break; }
            if (first < 0) first = i;
            last = i + nf.length() - 1;
            from = i + nf.length();
        }
        if (n > 0 && all) {
            int a = d.orig[first], b = d.orig[Math.max(first, last)] + 1;
            return new Check(St.TROUVEE, a, b, d.pageOf(a));
        }
        // correspondance approchée : la plupart des suites de trois mots de la citation sont dans le document
        List<String> ws = new ArrayList<>();
        for (String w : fold(quote).split("[^\\p{L}\\p{N}]+")) if (!w.isEmpty()) ws.add(w);
        // toutes les occurrences des suites de trois mots ; on garde la zone du document qui en regroupe le plus
        int tot = 0;
        List<int[]> occ = new ArrayList<>();
        for (int i = 0; i + 2 < ws.size(); i++) {
            tot++;
            List<int[]> ps = d.tri.get(ws.get(i) + " " + ws.get(i + 1) + " " + ws.get(i + 2));
            if (ps != null) for (int[] p : ps) occ.add(new int[]{p[0], p[1], i});
        }
        occ.sort((x, y) -> Integer.compare(x[0], y[0]));
        int span = Math.max(250, quote.length() * 3), hit = 0, a = -1, b = -1;
        for (int s0 = 0; s0 < occ.size(); s0++) {
            Set<Integer> seen = new HashSet<>();
            int e = s0, end = occ.get(s0)[1];
            for (; e < occ.size() && occ.get(e)[0] - occ.get(s0)[0] <= span; e++) { seen.add(occ.get(e)[2]); end = Math.max(end, occ.get(e)[1]); }
            if (seen.size() > hit) { hit = seen.size(); a = occ.get(s0)[0]; b = end; }
        }
        if (tot >= 2 && hit >= Math.max(2, Math.ceil(tot * 0.6))) {
            int end = Math.min(d.text.length(), b);
            if (end - a > 1200) end = a + 400;
            return new Check(St.APPROCHEE, a, end, d.pageOf(a));
        }
        return new Check(St.INTROUVABLE, -1, -1, 0);
    }

    static String norm(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : Normalizer.normalize(s, Normalizer.Form.NFKD).toCharArray()) if (Character.isLetterOrDigit(c)) b.append(Character.toLowerCase(c));
        return b.toString();
    }

    private static Path cachedPath;
    private static long cachedTime;
    private static Doc cached;

    /** Charge (et garde en mémoire) le texte du cahier des charges. null si absent ou illisible. */
    static synchronized Doc doc(Path p) {
        if (p == null || !Files.isRegularFile(p)) return null;
        try {
            long mt = Files.getLastModifiedTime(p).toMillis();
            if (p.equals(cachedPath) && mt == cachedTime) return cached;
            String n = p.getFileName().toString().toLowerCase();
            Doc d;
            if (n.endsWith(".pdf")) {
                List<String> pages = PdfText.pages(Files.readAllBytes(p));
                d = pages.isEmpty() ? null : new Doc(p.getFileName().toString(), pages, true);
                if (d != null && d.norm.length() < 40) d = null;
            } else {
                d = new Doc(p.getFileName().toString(), List.of(Gemini.readDocument(p)[1]), false);
            }
            cachedPath = p;
            cachedTime = mt;
            cached = d;
            return d;
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ éléments à sourcer

    /** Éléments du projet que l'onglet liste : exigences, cas d'utilisation, acteurs, blocs, messages sourcés. */
    static List<Model.El> elements(Model m, Map<String, Src> src) {
        List<Model.El> r = new ArrayList<>();
        Set<String> reqIds = new HashSet<>();
        for (Model.Req q : m.reqs) reqIds.add(q.id);
        for (Model.El e : m.byId.values()) {
            if (src.containsKey(e.id)) { r.add(e); continue; }
            if (e.name.isEmpty() || inLibrary(e)) continue;
            if (isPhase(e) || reqIds.contains(e.id) || e.type.equals("uml:UseCase") || e.type.equals("uml:Actor") || (e.type.equals("uml:Class") && AiTools.isBlock(m, e))) r.add(e);
        }
        return r;
    }

    /** État de la machine à états « Cycle de vie » = phase de vie du système. */
    static boolean isPhase(Model.El e) {
        if (!e.type.equals("uml:State") || e.el == null) return false;
        for (Node n = e.el.getParentNode(); n instanceof Element p; n = n.getParentNode())
            if ("uml:StateMachine".equals(p.getAttribute("xmi:type"))) return fold(p.getAttribute("name")).contains("cycle de vie");
        return false;
    }

    private static boolean inLibrary(Model.El e) {
        for (Node n = e.el == null ? null : e.el.getParentNode(); n instanceof Element p; n = n.getParentNode()) {
            String t = p.getAttribute("xmi:type");
            if (t.equals("uml:Profile")) return true;
            String nm = p.getAttribute("name");
            if (t.equals("uml:Package") && (nm.equals("Unit Imports") || nm.equals("IE29110") || nm.startsWith("SysML") || nm.equals("MD Customization for SysML"))) return true;
        }
        return false;
    }

    static String typeLabel(Model m, Model.El e) {
        for (Model.Req q : m.reqs) if (q.id.equals(e.id)) return "Exigence";
        return switch (e.type) {
            case "uml:UseCase" -> "Cas d'utilisation";
            case "uml:Actor" -> "Acteur";
            case "uml:Message" -> "Message";
            case "uml:State" -> isPhase(e) ? "Phase de vie" : "État";
            case "uml:Class" -> AiTools.isBlock(m, e) ? "Bloc" : "Classe";
            default -> Util.shortType(e.type);
        };
    }

    // ------------------------------------------------------------------ retrouver les sources (IA)

    /** Phrases du cahier des charges (sans les pieds de page répétés), pour que l'IA cite par numéro au lieu de recopier. */
    static List<String> sentences(Doc d) {
        List<String> out = new ArrayList<>();
        StringBuilder par = new StringBuilder();
        List<String> paras = new ArrayList<>();
        for (String line : d.text.split("\n")) {
            String l = line.strip().replaceAll("\\s+", " ");
            if (l.startsWith("——— Page ")) {
                if (par.length() > 0) { paras.add(par.toString()); par.setLength(0); }
                continue;
            }
            boolean bullet = l.matches("^([•\\-–▪◦*]|\\d+[.)]|[a-z][.)])\\s*.*");
            if (l.isEmpty() && !par.toString().matches(".*[.!?;:]$")) continue; // ligne vide au milieu d'une phrase (PDF)
            if (l.isEmpty() || bullet) {
                if (par.length() > 0) { paras.add(par.toString()); par.setLength(0); }
                l = l.replaceFirst("^([•\\-–▪◦*]|\\d+[.)]|[a-z][.)])\\s*", "");
                if (l.isEmpty()) continue;
            }
            if (par.length() > 0) par.append(' ');
            par.append(l);
            if (l.matches(".*[.!?;:]$") && par.length() > 60) { paras.add(par.toString()); par.setLength(0); }
        }
        if (par.length() > 0) paras.add(par.toString());
        Map<String, Integer> seen = new HashMap<>();
        for (String p : paras) seen.merge(norm(p).replaceAll("[0-9]", ""), 1, Integer::sum);
        for (String p : paras) {
            if (seen.get(norm(p).replaceAll("[0-9]", "")) > 2) continue; // en-têtes et pieds de page (numéro de page compris)
            if (p.contains(".....") || p.contains(". . . .")) continue; // table des matières
            for (String x : p.split("(?<=[.!?])\\s+(?=[A-ZÀ-ÖØ-Ý«\"])")) {
                x = x.strip();
                if (x.split("\\s+").length < 3 || norm(x).length() < 12) continue;
                while (x.length() > 420) {
                    int cut = x.lastIndexOf(' ', 400);
                    if (cut < 100) cut = 400;
                    out.add(x.substring(0, cut).strip());
                    x = x.substring(cut).strip();
                }
                out.add(x);
            }
        }
        return out;
    }

    /** mode : 0 = à vérifier + sans source, 1 = sans source seulement, 2 = tout. */
    static void findWithAi(App app, int mode) {
        if (app.project == null || app.model == null) return;
        Path docPath = AiTools.refDoc(app);
        if (docPath == null) {
            JOptionPane.showMessageDialog(app, "Pour retrouver les sources, rattache d'abord le cahier des charges au projet.", "Sources", JOptionPane.INFORMATION_MESSAGE);
            AiTools.chooseRefDoc(app);
            docPath = AiTools.refDoc(app);
            if (docPath == null) return;
        }
        Object[] c = AiTools.cfg(app);
        if (c == null) return;
        Model m = app.model;
        Doc d = doc(docPath);
        Map<String, Src> have = byTarget(m);
        List<Model.El> todo = new ArrayList<>();
        for (Model.El e : elements(m, have)) {
            if (e.type.equals("uml:Message") && mode != 2) continue;
            Src s = have.get(e.id);
            boolean take = switch (mode) {
                case 1 -> s == null;
                case 2 -> true;
                default -> s == null || (s.kind().equals("aucune")) || (s.kind().equals("cdc") && d != null && check(d, "cdc", s.quote()).st() == St.INTROUVABLE);
            };
            if (take) todo.add(e);
        }
        if (todo.isEmpty()) {
            app.flash(mode == 1 ? "Tous les éléments ont déjà une source." : "Rien à corriger : toutes les citations ont été retrouvées dans le cahier des charges.", false);
            return;
        }
        // cahier des charges lisible : découpé en phrases numérotées, l'IA ne fait que choisir des numéros
        List<String> sent = d == null ? List.of() : sentences(d);
        StringBuilder num = new StringBuilder();
        for (int i = 0; i < sent.size(); i++) num.append('P').append(i + 1).append(" : ").append(sent.get(i)).append('\n');
        boolean byNumber = !sent.isEmpty() && num.length() < 150000;
        int batch = 70, max = 280;
        if (todo.size() > max) todo = todo.subList(0, max);
        int nb = (todo.size() + batch - 1) / batch;
        if (JOptionPane.showConfirmDialog(app, "<html><body style='width:400px'>L'IA va chercher dans « " + Util.xesc(docPath.getFileName().toString()) + " » le passage qui justifie "
                + todo.size() + " élément(s).<br><br>" + (byNumber ? "Le document lui est donné découpé en phrases numérotées : elle choisit des numéros de phrases, et 6TM recopie lui-même le texte exact. Elle ne peut donc pas inventer de citation.<br><br>" : "")
                + "Cela utilise " + nb + " requête(s) (Gemini : Flash-Lite en priorité).</body></html>", "Retrouver les sources",
            JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        Map<String, String> reqText = new HashMap<>();
        for (Model.Req q : m.reqs) reqText.put(q.id, q.text == null ? "" : q.text);
        final List<Model.El> list = todo;
        final Path dp = docPath;
        Map<String, Object> schema = byNumber
            ? Gemini.O(List.of("sources"), "sources", Gemini.A(Gemini.O(List.of("cle", "type"), "cle", Gemini.S(), "type", Gemini.S("cdc", "deduction", "aucune"), "phrases", Gemini.A(Gemini.S()), "explication", Gemini.S())))
            : Gemini.O(List.of("sources"), "sources", Gemini.A(Gemini.O(List.of("cle", "source"), "cle", Gemini.S(), "source", Gemini.S())));
        AiTools.run(app, "Recherche des sources", () -> {
            Map<String, String[]> found = new LinkedHashMap<>();
            for (int b = 0; b < list.size(); b += batch) {
                StringBuilder sb = new StringBuilder();
                for (int i = b; i < Math.min(list.size(), b + batch); i++) {
                    Model.El e = list.get(i);
                    String tx = reqText.getOrDefault(e.id, "");
                    sb.append("K").append(i + 1).append(" | ").append(typeLabel(m, e)).append(" | ").append(m.label(e.id)).append(tx.isEmpty() ? "" : " | " + tx.replace('\n', ' ')).append('\n');
                }
                if (AiTools.progress != null) AiTools.progress.step("Recherche des sources (lot " + (b / batch + 1) + "/" + ((list.size() + batch - 1) / batch) + ")…");
                Map<String, Object> r;
                if (byNumber) {
                    String prompt = AiTools.ROLE + "Voici le CAHIER DES CHARGES du projet, découpé en phrases numérotées (P1, P2…), puis des éléments d'un modèle SysML.\n"
                        + "Pour chaque élément, indique les numéros des phrases (1 à 3, les plus précises) du cahier des charges qui le justifient : type « cdc » et phrases = [\"P12\", …].\n"
                        + "Attention : le texte d'une exigence est une reformulation ; cherche la phrase du cahier des charges qui exprime le MÊME besoin ou la même contrainte, même si elle est formulée autrement (valeurs, mots-clés).\n"
                        + "Si aucune phrase ne le dit, mais que l'élément s'en déduit raisonnablement : type « deduction » et explication courte (avec si possible les phrases d'appui). Si rien ne le justifie : type « aucune ».\n"
                        + "cle : la clé de l'élément (K1, K2…). Réponds pour chaque élément.\n\nCAHIER DES CHARGES :\n" + num
                        + "\nÉLÉMENTS (clé | type | nom | texte) :\n" + sb;
                    r = AiTools.ask((Ai.Provider) c[0], (String) c[1], prompt, schema, AiTools.progress, null, false);
                } else {
                    String prompt = AiTools.ROLE + "Pour chaque élément du modèle SysML ci-dessous, trouve dans le cahier des charges joint le passage qui le justifie.\n"
                        + "source : la citation EXACTE du cahier des charges, copiée mot pour mot (25 mots au plus ; « … » pour couper). Ce n'est PAS le texte de l'exigence : "
                        + "c'est la phrase du document d'origine. Sinon « déduction : … » en quelques mots, ou « aucune » si rien ne le justifie.\n"
                        + "cle : la clé de l'élément (K1, K2…). Réponds pour chaque élément.\n\nÉLÉMENTS (clé | type | nom | texte) :\n" + sb;
                    r = AiTools.ask((Ai.Provider) c[0], (String) c[1], prompt, schema, AiTools.progress, dp, true);
                }
                for (Object o : Json.list(r, "sources")) {
                    String k = Json.str(o, "cle").strip().toUpperCase();
                    if (!k.startsWith("K")) continue;
                    int i;
                    try { i = Integer.parseInt(k.substring(1)) - 1; } catch (NumberFormatException ex) { continue; }
                    if (i < b || i >= list.size()) continue;
                    String[] v;
                    if (byNumber) {
                        List<String> q = new ArrayList<>();
                        for (Object ph : Json.list(o, "phrases")) {
                            try {
                                int n = Integer.parseInt(String.valueOf(ph).replaceAll("[^0-9]", "")) - 1;
                                if (n >= 0 && n < sent.size() && !q.contains(sent.get(n))) q.add(sent.get(n));
                            } catch (NumberFormatException ignored) {
                            }
                        }
                        String ty = Json.str(o, "type");
                        if (ty.equals("cdc") && !q.isEmpty()) v = new String[]{"cdc", String.join(" … ", q.subList(0, Math.min(3, q.size())))};
                        else if (ty.equals("deduction")) v = new String[]{"deduction", Json.str(o, "explication").strip().replaceFirst("(?i)^d[ée]duction\\s*:?\\s*", "")};
                        else if (ty.equals("aucune")) v = new String[]{"aucune", ""};
                        else continue;
                    } else {
                        v = parse(Json.str(o, "source"));
                        if (v == null) continue;
                    }
                    found.put(list.get(i).id, v);
                }
            }
            return Map.<String, Object>of("found", found);
        }, r -> {
            @SuppressWarnings("unchecked") Map<String, String[]> add = (Map<String, String[]>) r.get("found");
            if (add.isEmpty()) { app.flash("L'IA n'a renvoyé aucune source exploitable." + AiTools.after(app), true); return; }
            if (app.apply(t -> putAll(t, add), "Sources retrouvées par l'IA (" + add.size() + ")"))
                app.flash(add.size() + " source(s) mise(s) à jour. 6TM a vérifié chaque citation dans le cahier des charges : regarde la colonne Statut." + AiTools.after(app), false);
        });
    }

    // ------------------------------------------------------------------ onglet

    static final class Panel extends JPanel {
        final App app;
        final JLabel summary = new JLabel(" ");
        final JLabel docLbl = new JLabel(" ");
        final JComboBox<String> filter = new JComboBox<>(new String[]{"Tout", "À vérifier", "Sans source", "Vérifiées", "Déductions"});
        final Model2 tm = new Model2();
        final JTable table = new JTable(tm);
        Doc doc;

        final class Row {
            Model.El el;
            String type, name, quote, kind;
            Check ck;
        }

        final class Model2 extends AbstractTableModel {
            final String[] cols = {"Élément", "Type", "Source", "Statut", "Page"};
            List<Row> rows = new ArrayList<>();

            public int getRowCount() { return rows.size(); }
            public int getColumnCount() { return cols.length; }
            public String getColumnName(int c) { return cols[c]; }

            public Object getValueAt(int r, int c) {
                Row x = rows.get(r);
                return switch (c) {
                    case 0 -> x.name;
                    case 1 -> x.type;
                    case 2 -> x.kind == null ? "" : (x.kind.equals("cdc") ? "« " + x.quote + " »" : label(x.kind) + (x.quote.isEmpty() ? "" : " : " + x.quote));
                    case 3 -> statusText(x.ck.st());
                    default -> x.ck.page() > 0 && doc != null && doc.paged ? String.valueOf(x.ck.page()) : "";
                };
            }

            public boolean isCellEditable(int r, int c) { return c == 2 && app.project != null && app.project.isZip; }

            public void setValueAt(Object v, int r, int c) {
                Row x = rows.get(r);
                String s = String.valueOf(v).strip();
                String[] k = parse(s);
                if (k != null && x.kind != null && s.equals(getValueAt(r, c))) return;
                String id = x.el.id;
                if (k == null) app.apply(t -> dropFor(t, id), "Source retirée");
                else app.apply(t -> put(t, id, k[0], k[1]), "Source modifiée");
            }
        }

        static String statusText(St s) {
            return switch (s) {
                case TROUVEE -> "✓ Trouvée";
                case APPROCHEE -> "≈ Approchée";
                case INTROUVABLE -> "⚠ Introuvable";
                case NON_VERIFIABLE -> "? Non vérifiable";
                case DEDUCTION -> "Déduction";
                case PROJET -> "Projet";
                case NON_JUSTIFIEE -> "⚠ Non justifié";
                default -> "— Sans source";
            };
        }

        Panel(App app) {
            super(new BorderLayout());
            this.app = app;
            JPanel top = new JPanel(new BorderLayout());
            top.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            bar.add(new JLabel("Afficher :"));
            bar.add(filter);
            JButton see = new JButton("Voir dans le cahier des charges");
            JButton find = new JButton("Retrouver les sources (IA)…");
            JButton att = new JButton("Cahier des charges…");
            bar.add(see);
            bar.add(find);
            bar.add(att);
            top.add(bar, BorderLayout.NORTH);
            JPanel info = new JPanel(new BorderLayout());
            info.setBorder(BorderFactory.createEmptyBorder(6, 2, 0, 2));
            info.add(summary, BorderLayout.WEST);
            info.add(docLbl, BorderLayout.EAST);
            top.add(info, BorderLayout.SOUTH);
            add(top, BorderLayout.NORTH);
            table.setAutoCreateRowSorter(true);
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            table.setRowHeight(22);
            table.getColumnModel().getColumn(0).setPreferredWidth(260);
            table.getColumnModel().getColumn(1).setPreferredWidth(110);
            table.getColumnModel().getColumn(2).setPreferredWidth(520);
            table.getColumnModel().getColumn(3).setPreferredWidth(120);
            table.getColumnModel().getColumn(4).setPreferredWidth(45);
            table.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
                public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                    Component k = super.getTableCellRendererComponent(t, v, s, f, r, c);
                    if (!s) {
                        String x = String.valueOf(v);
                        k.setForeground(x.startsWith("✓") ? new Color(0x2e7d32) : x.startsWith("⚠") ? new Color(0xc62828) : x.startsWith("≈") ? new Color(0xc77700) : x.startsWith("—") || x.startsWith("?") ? Color.GRAY : t.getForeground());
                    }
                    return k;
                }
            });
            table.setToolTipText("Double-clic sur une citation pour la corriger. Effacer la citation retire la source.");
            add(new JScrollPane(table), BorderLayout.CENTER);
            filter.addActionListener(e -> refresh());
            att.addActionListener(e -> { AiTools.chooseRefDoc(app); refresh(); });
            find.addActionListener(e -> {
                Object[] o = {"Corriger les « à vérifier » et compléter", "Seulement les éléments sans source", "Tout refaire", "Annuler"};
                int r = JOptionPane.showOptionDialog(app, "<html><body style='width:380px'>Pour quels éléments l'IA doit-elle chercher la source ?<br><br>"
                    + "<b>Corriger les « à vérifier »</b> : les citations introuvables, les éléments non justifiés et ceux sans source.</body></html>",
                    "Retrouver les sources", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, o, o[0]);
                if (r >= 0 && r <= 2) findWithAi(app, r);
            });
            see.addActionListener(e -> showSelected());
            table.getSelectionModel().addListSelectionListener(e -> {
                if (e.getValueIsAdjusting()) return;
                Row x = selected();
                if (x != null && app.model != null && app.model.byId.containsKey(x.el.id) && !x.el.type.equals("uml:Message")) app.select(x.el.id);
            });
            table.addMouseListener(new java.awt.event.MouseAdapter() {
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    if (e.getClickCount() == 2 && table.columnAtPoint(e.getPoint()) != 2) showSelected();
                }
            });
        }

        Row selected() {
            int v = table.getSelectedRow();
            return v < 0 ? null : tm.rows.get(table.convertRowIndexToModel(v));
        }

        void showSelected() {
            Row x = selected();
            if (doc == null) {
                JOptionPane.showMessageDialog(app, AiTools.refDoc(app) == null ? "Aucun cahier des charges n'est rattaché à ce projet (bouton « Cahier des charges… »)."
                    : "Le texte de ce cahier des charges n'a pas pu être lu (PDF scanné ou protégé ?).", "Sources", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            viewer(x);
        }

        void viewer(Row x) {
            JDialog d = new JDialog(app, "Cahier des charges — " + doc.name, false);
            JTextArea ta = new JTextArea(doc.text);
            ta.setEditable(false);
            ta.setLineWrap(true);
            ta.setWrapStyleWord(true);
            ta.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            ta.setMargin(new java.awt.Insets(10, 12, 10, 12));
            JLabel head = new JLabel();
            head.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            if (x != null && x.ck.from() >= 0) {
                head.setText("<html><b>" + Util.xesc(x.name) + "</b> — " + statusText(x.ck.st()) + (doc.paged ? ", page " + x.ck.page() : "") + "</html>");
                try {
                    ta.getHighlighter().addHighlight(x.ck.from(), Math.min(x.ck.to(), doc.text.length()),
                        new javax.swing.text.DefaultHighlighter.DefaultHighlightPainter(x.ck.st() == St.TROUVEE ? new Color(255, 230, 120) : new Color(255, 200, 150)));
                } catch (Exception ignored) {
                }
            } else if (x != null) {
                head.setText("<html><b>" + Util.xesc(x.name) + "</b> — " + statusText(x.ck.st()) + " : la citation n'a pas été retrouvée dans le document.</html>");
            } else head.setText("Sélectionne une ligne pour surligner sa citation.");
            d.add(head, BorderLayout.NORTH);
            JScrollPane sp = new JScrollPane(ta);
            d.add(sp, BorderLayout.CENTER);
            d.setSize(760, 640);
            d.setLocationRelativeTo(app);
            d.setVisible(true);
            if (x != null && x.ck.from() >= 0) {
                int pos = x.ck.from();
                javax.swing.SwingUtilities.invokeLater(() -> {
                    try {
                        java.awt.geom.Rectangle2D r = ta.modelToView2D(pos);
                        if (r != null) ta.scrollRectToVisible(new java.awt.Rectangle(0, (int) r.getY() - 120, 10, sp.getViewport().getHeight()));
                        ta.setCaretPosition(pos);
                    } catch (Exception ignored) {
                    }
                });
            }
        }

        void refresh() {
            Model m = app.model;
            List<Row> rows = new ArrayList<>();
            if (m == null || app.project == null) {
                tm.rows = rows;
                tm.fireTableDataChanged();
                summary.setText(" ");
                docLbl.setText(" ");
                return;
            }
            Path p = AiTools.refDoc(app);
            doc = doc(p);
            docLbl.setText(p == null ? "<html><font color='#c62828'>Aucun cahier des charges rattaché : les citations ne peuvent pas être vérifiées.</font></html>"
                : doc == null ? "<html><font color='#c77700'>« " + Util.xesc(p.getFileName().toString()) + " » : texte illisible (PDF scanné ?), vérification impossible.</font></html>"
                : "Cahier des charges : " + p.getFileName());
            Map<String, Src> src = byTarget(m);
            int[] cnt = new int[St.values().length];
            String f = (String) filter.getSelectedItem();
            for (Model.El e : elements(m, src)) {
                Row x = new Row();
                x.el = e;
                x.type = typeLabel(m, e);
                x.name = e.type.equals("uml:Message") ? e.name : m.label(e.id);
                Src s = src.get(e.id);
                if (s != null) {
                    x.kind = s.kind();
                    x.quote = s.quote();
                    x.ck = check(doc, s.kind(), s.quote());
                } else x.ck = new Check(St.SANS, -1, -1, 0);
                cnt[x.ck.st().ordinal()]++;
                St st = x.ck.st();
                boolean keep = switch (f) {
                    case "À vérifier" -> st == St.INTROUVABLE || st == St.APPROCHEE || st == St.NON_JUSTIFIEE;
                    case "Sans source" -> st == St.SANS;
                    case "Vérifiées" -> st == St.TROUVEE;
                    case "Déductions" -> st == St.DEDUCTION;
                    default -> true;
                };
                if (keep) rows.add(x);
            }
            rows.sort((a, b) -> {
                int c = Integer.compare(order(a.ck.st()), order(b.ck.st()));
                return c != 0 ? c : a.name.compareToIgnoreCase(b.name);
            });
            tm.rows = rows;
            tm.fireTableDataChanged();
            int sourced = 0;
            for (St s : St.values()) if (s != St.SANS) sourced += cnt[s.ordinal()];
            summary.setText("<html>" + sourced + " élément(s) sourcé(s) : <font color='#2e7d32'>" + cnt[St.TROUVEE.ordinal()] + " trouvée(s)</font> · <font color='#c77700'>"
                + cnt[St.APPROCHEE.ordinal()] + " approchée(s)</font> · <font color='#c62828'>" + (cnt[St.INTROUVABLE.ordinal()] + cnt[St.NON_JUSTIFIEE.ordinal()]) + " à vérifier</font> · "
                + cnt[St.DEDUCTION.ordinal()] + " déduction(s)" + (cnt[St.NON_VERIFIABLE.ordinal()] > 0 ? " · " + cnt[St.NON_VERIFIABLE.ordinal()] + " non vérifiable(s)" : "")
                + " — " + cnt[St.SANS.ordinal()] + " sans source</html>");
        }

        static int order(St s) {
            return switch (s) {
                case INTROUVABLE, NON_JUSTIFIEE -> 0;
                case APPROCHEE -> 1;
                case NON_VERIFIABLE -> 2;
                case DEDUCTION -> 3;
                case TROUVEE -> 4;
                case PROJET -> 5;
                default -> 6;
            };
        }
    }
}
