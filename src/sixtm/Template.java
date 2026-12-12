package sixtm;

import java.awt.Component;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.prefs.Preferences;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Modèles fournis par l'utilisateur.
 *
 * 6TM ne livre aucun fichier Cameo : pour créer un projet (génération par l'IA, conversion
 * Rhapsody), il part d'un projet SysML vide que l'utilisateur a lui-même créé avec son Cameo.
 * 6TM y ajoute ensuite ce qu'il lui faut (son profil de stéréotypes et quelques paquets),
 * tout cela écrit par 6TM. Le fichier de l'utilisateur n'est jamais modifié.
 *
 * De même, le rapport Word peut utiliser le modèle .docx de l'utilisateur (styles, en-tête,
 * pied de page) ; sinon 6TM utilise son modèle neutre.
 */
final class Template {
    private Template() {}

    static final Preferences P = Preferences.userNodeForPackage(App.class);
    static final String MODEL = "com.nomagic.magicdraw.uml_model.model";

    // ------------------------------------------------------------------ projet vierge Cameo

    static Path blankPath() {
        String s = P.get("blankProject", "");
        return s.isEmpty() ? null : Paths.get(s);
    }

    static boolean ready() {
        Path p = blankPath();
        return p != null && Files.isRegularFile(p);
    }

    /** Vérifie qu'un modèle de projet est choisi ; sinon explique et propose de le choisir. */
    static boolean ensure(Component parent) {
        if (ready()) return true;
        return choose(parent, true);
    }

    static final String HOWTO = "<html><body style='width:430px'>"
        + "<b>6TM a besoin d'un projet SysML vide créé avec votre Cameo.</b><br><br>"
        + "Il sert de point de départ aux projets que 6TM fabrique (génération par l'IA, conversion Rhapsody). "
        + "6TM ne peut pas le fournir lui-même : il contient les profils SysML de Cameo, qui appartiennent à son éditeur.<br><br>"
        + "<b>À faire une seule fois, dans Cameo :</b><br>"
        + "1. Fichier &gt; Nouveau projet &gt; <i>SysML Project</i> (ou <i>Systems Engineering Project</i>)<br>"
        + "2. Nommez-le par exemple <i>vide</i>, cliquez sur Créer<br>"
        + "3. Enregistrez-le tel quel (Fichier &gt; Enregistrer), sans rien ajouter<br><br>"
        + "Puis choisissez ce fichier .mdzip ici. Il n'est jamais modifié ; vous pourrez en changer dans "
        + "<i>Outils &gt; Modèle de projet Cameo…</i><br><br>"
        + "<small>Astuce : si votre école ou votre entreprise fournit un projet de départ (avec son profil), "
        + "vous pouvez le choisir à la place : 6TM gardera ses stéréotypes.</small></body></html>";

    static boolean choose(Component parent, boolean firstTime) {
        String cur = ready() ? "<br><br>Modèle actuel : <b>" + blankPath().getFileName() + "</b>" : "";
        Object[] opts = {"Choisir le fichier…", "Annuler"};
        int r = JOptionPane.showOptionDialog(parent, HOWTO.replace("</body>", cur + "</body>"), "Modèle de projet Cameo",
            JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, opts, opts[0]);
        if (r != 0) return false;
        Path start = blankPath() != null && blankPath().getParent() != null ? blankPath().getParent() : Paths.get(P.get("dir", System.getProperty("user.home")));
        JFileChooser fc = new NativeChooser(start.toString());
        fc.setFileFilter(new FileNameExtensionFilter("Projet Cameo vide (*.mdzip)", "mdzip"));
        if (fc.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) return false;
        File f = fc.getSelectedFile();
        try {
            String why = validate(Files.readAllBytes(f.toPath()));
            if (why != null) {
                JOptionPane.showMessageDialog(parent, "<html><body style='width:380px'>" + why + "</body></html>", "Modèle de projet", JOptionPane.WARNING_MESSAGE);
                return false;
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(parent, "Lecture impossible : " + e.getMessage(), "Modèle de projet", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        P.put("blankProject", f.getAbsolutePath());
        return true;
    }

    /** null si le fichier convient, sinon la raison. */
    static String validate(byte[] b) throws IOException {
        Map<String, byte[]> z = unzip(b);
        byte[] m = z.get(MODEL);
        if (m == null) return "Ce fichier n'est pas un projet Cameo enregistré au format .mdzip.";
        String t = new String(m, StandardCharsets.UTF_8);
        if (!t.contains("<uml:Model")) return "Projet Cameo illisible (pas de modèle UML).";
        if (!t.contains("xmlns:sysml=") && !t.contains("SysML.xmi")) return "Ce projet n'utilise pas SysML. Créez-le dans Cameo avec le modèle <i>SysML Project</i>.";
        if (projectId(z) == null) return "Projet Cameo incomplet (identifiant de projet absent).";
        return null;
    }

    /** Le projet vierge tel que l'utilisateur l'a fourni. */
    static byte[] blank() throws IOException {
        Path p = blankPath();
        if (p == null || !Files.isRegularFile(p))
            throw new IOException("Aucun modèle de projet Cameo n'est choisi (Outils > Modèle de projet Cameo…).");
        byte[] b = Files.readAllBytes(p);
        String why = validate(b);
        if (why != null) throw new IOException(why.replaceAll("<[^>]+>", ""));
        return b;
    }

    /** Le projet vierge préparé pour la génération : profil 6TM et paquets de départ ajoutés. */
    static byte[] base() throws IOException {
        return prepare(blank());
    }

    // ------------------------------------------------------------------ préparation

    /** Stéréotypes du profil (nom, métaclasse). Écrits par 6TM : vocabulaire de la démarche d'ingénierie système. */
    static final String[][] STEREOTYPES = {
        {"AD-Scénario", "Diagram"}, {"BDD-Concepts", "Diagram"}, {"BDD-Contexte-Conception", "Diagram"},
        {"BDD-Contexte-Exploitation", "Diagram"}, {"BDD-Contexte-Support", "Diagram"}, {"BDD-Contexte-Retrait", "Diagram"},
        {"BDD-Contexte", "Diagram"}, {"BDD-Architecture", "Diagram"},
        {"Besoin-Contrainte", "Element"}, {"Besoin-Finalité", "Element"}, {"Besoin-Mission", "Element"},
        {"Besoin-Interface", "Element"}, {"Besoin-Opérationnel", "Element"}, {"Besoin-Performance", "Element"},
        {"Besoin-Service attendu", "Element"},
        {"Exigence-Constrainte", "Element"}, {"Exigence-Finalité", "Element"}, {"Exigence-Fonctionnelle", "Element"},
        {"Exigence-Interface", "Element"}, {"Exigence-Mission", "Element"}, {"Exigence-Opérationnelle", "Element"},
        {"Exigence-Performance", "Element"}, {"Exigence-Validation", "Element"},
        {"MV-Matrice tracabilité", "Diagram"},
        {"PKG-SR2", "Element"}, {"PKG-SR2.1-3", "Element"}, {"PKG-SR2.4-7", "Element"}, {"PKG-SR2.8", "Element"},
        {"PP-Impactée", "Element"}, {"PP-Impliquée dans la réalisation", "Element"}, {"PP-Interessée par l'utilisation", "Element"},
        {"PP-Labellisation", "Element"},
        {"RD-Exigences fonctionnelles", "Diagram"}, {"RD-PFMS", "Diagram"}, {"SD-Interactions", "Diagram"},
        {"STMD-Cycle de vie", "Diagram"}, {"STMD-Etats", "Diagram"}, {"STMD-Etats systeme", "Diagram"},
        {"Système", "Element"}, {"Système externe", "Element"}, {"Sous-système", "Element"}, {"Acteur système", "Element"},
        {"UCD-Exploitation", "Diagram"}, {"UCD-Support", "Diagram"}, {"UCD-Retrait", "Diagram"},
        {"TV-Table besoins", "Element"}, {"TV-Table exigences", "Element"}};

    static final String PROFILE = "IE29110";
    static final String NS = "http://www.magicdraw.com/schemas/IE29110.xmi";

    static Map<String, byte[]> unzip(byte[] b) throws IOException {
        Map<String, byte[]> z = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(b))) {
            ZipEntry e;
            while ((e = in.getNextEntry()) != null) z.put(e.getName(), in.readAllBytes());
        }
        return z;
    }

    static byte[] zip(Map<String, byte[]> z) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bo)) {
            for (Map.Entry<String, byte[]> e : z.entrySet()) {
                out.putNextEntry(new ZipEntry(e.getKey()));
                out.write(e.getValue());
                out.closeEntry();
            }
        }
        return bo.toByteArray();
    }

    static String projectId(Map<String, byte[]> z) {
        for (String k : z.keySet()) if (k.startsWith("PROJECT-")) return k.substring(8);
        return null;
    }

    static int seq;

    static String id() {
        return String.format("_6tm_%d_%06d_%d", System.currentTimeMillis(), (int) (Math.random() * 1e6), ++seq);
    }

    static String esc(String s) { return Util.xesc(s); }

    static byte[] prepare(byte[] mdzip) throws IOException {
        Map<String, byte[]> z = unzip(mdzip);
        String t = new String(z.get(MODEL), StandardCharsets.UTF_8);
        String pid = projectId(z);
        Matcher mm = Pattern.compile("<uml:Model xmi:type='uml:Model' xmi:id='([^']+)'").matcher(t);
        if (!mm.find()) throw new IOException("Modèle UML introuvable dans le projet de départ.");
        String modelId = mm.group(1);
        Map<String, String> sid = new LinkedHashMap<>();
        Matcher sm = Pattern.compile("<packagedElement xmi:type='uml:Stereotype' xmi:id='([^']+)' name='([^']+)'").matcher(t);
        while (sm.find()) sid.put(sm.group(2).replace("&#39;", "'").replace("&apos;", "'"), sm.group(1));
        StringBuilder hrefs = new StringBuilder();
        // 1. profil (s'il n'existe pas déjà, par exemple dans un projet de départ d'école)
        if (!t.contains("xmi:type='uml:Profile'") || !Pattern.compile("xmi:type='uml:Profile' xmi:id='[^']+' name='" + PROFILE + "'").matcher(t).find()) {
            StringBuilder p = new StringBuilder();
            p.append("<packagedElement xmi:type='uml:Profile' xmi:id='").append(id()).append("' name='").append(PROFILE).append("' URI='").append(NS).append("'>\n");
            for (String[] s : STEREOTYPES) {
                if (sid.containsKey(s[0])) continue;
                String st = id(), ext = id(), base = id(), end = id();
                sid.put(s[0], st);
                String low = "base_" + s[1];
                p.append("\t\t\t<packagedElement xmi:type='uml:Stereotype' xmi:id='").append(st).append("' name='").append(esc(s[0])).append("'>\n")
                    .append("\t\t\t\t<ownedAttribute xmi:type='uml:Property' xmi:id='").append(base).append("' name='").append(low).append("' visibility='private' association='").append(ext).append("'>\n")
                    .append("\t\t\t\t\t<type href='http://www.omg.org/spec/UML/20131001/UML.xmi#").append(s[1]).append("'/>\n")
                    .append("\t\t\t\t</ownedAttribute>\n")
                    .append("\t\t\t</packagedElement>\n")
                    .append("\t\t\t<packagedElement xmi:type='uml:Extension' xmi:id='").append(ext).append("'>\n")
                    .append("\t\t\t\t<memberEnd xmi:idref='").append(base).append("'/>\n")
                    .append("\t\t\t\t<memberEnd xmi:idref='").append(end).append("'/>\n")
                    .append("\t\t\t\t<navigableOwnedEnd xmi:idref='").append(end).append("'/>\n")
                    .append("\t\t\t\t<ownedEnd xmi:type='uml:ExtensionEnd' xmi:id='").append(end).append("' name='extension_").append(esc(ascii(s[0]))).append("' visibility='private' aggregation='composite' type='").append(st).append("' association='").append(ext).append("'/>\n")
                    .append("\t\t\t</packagedElement>\n");
            }
            p.append("\t\t</packagedElement>");
            t = Edits.insertInto(t, modelId, p.toString());
            if (!t.contains("xmlns:" + PROFILE + "=")) t = t.replaceFirst("<xmi:XMI ", "<xmi:XMI xmlns:" + PROFILE + "='" + NS + "' ");
        }
        // 2. paquets de départ, marqués par leur stéréotype
        String[][] pk = {
            {"Definir et analyser les exigences système", "", "PKG-SR2"},
            {"Définir les besoins des parties prenantes", "Definir et analyser les exigences système", "PKG-SR2.1-3"},
            {"Besoins", "Définir les besoins des parties prenantes", ""},
            {"Définir les exigences systèmes", "Definir et analyser les exigences système", "PKG-SR2.4-7"},
            {"Exigences", "Définir les exigences systèmes", ""},
            {"Parties prenantes", "Définir les exigences systèmes", ""},
            {"Systèmes externes", "Définir les exigences systèmes", ""},
            {"Tracer les exigences", "Definir et analyser les exigences système", "PKG-SR2.8"}};
        Map<String, String> pkgId = new LinkedHashMap<>();
        for (String[] k : pk) {
            Matcher f = Pattern.compile("<packagedElement xmi:type='uml:Package' xmi:id='([^']+)' name='" + Pattern.quote(esc(k[0])) + "'").matcher(t);
            if (f.find()) { pkgId.put(k[0], f.group(1)); continue; }
            String id = id();
            String owner = k[1].isEmpty() ? modelId : pkgId.get(k[1]);
            t = Edits.insertInto(t, owner, "<packagedElement xmi:type='uml:Package' xmi:id='" + id + "' name='" + esc(k[0]) + "'/>");
            pkgId.put(k[0], id);
            if (!k[2].isEmpty() && sid.containsKey(k[2])) {
                String tag = PROFILE + ":" + k[2].replace('-', '_').replace(' ', '_').replace('.', '_').replace("'", "");
                t = Edits.addRoot(t, "<" + tag + " xmi:id='" + id() + "' base_Element='" + id + "'/>");
                String line = "<stereotype name='" + tag + "' stereotypeHREF='local:/PROJECT-" + pid + "?resource=com.nomagic.magicdraw.uml_umodel.model#" + sid.get(k[2]) + "'/>";
                if (!t.contains("<stereotype name='" + tag + "'")) hrefs.append("\t\t\t").append(line).append("\n");
            }
        }
        int h = t.indexOf("</stereotypesHREFS>");
        if (h > 0 && hrefs.length() > 0) t = t.substring(0, h) + hrefs + t.substring(h);
        z.put(MODEL, t.getBytes(StandardCharsets.UTF_8));
        return zip(z);
    }

    /** Nom XML d'un stéréotype : Cameo retire les accents et la ponctuation des noms de balise. */
    static String ascii(String s) {
        String n = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.replace("'", "");
    }

    // ------------------------------------------------------------------ modèle Word

    static Path wordPath() {
        String s = P.get("reportTemplate", "");
        return s.isEmpty() ? null : Paths.get(s);
    }

    static boolean chooseWord(Component parent) {
        Path cur = wordPath();
        Object[] opts = cur == null ? new Object[]{"Choisir un .docx…", "Annuler"} : new Object[]{"Choisir un autre .docx…", "Revenir au modèle neutre", "Annuler"};
        String msg = "<html><body style='width:420px'><b>Modèle Word du rapport</b><br><br>"
            + "Par défaut, 6TM produit un rapport avec une mise en page sobre. Vous pouvez utiliser à la place "
            + "un document Word à vous (charte de votre école ou de votre entreprise) : 6TM reprend ses <b>styles</b> "
            + "(titres, police, tableaux), son <b>en-tête</b> et son <b>pied de page</b>. Le contenu du document est ignoré.<br><br>"
            + "Dans l'en-tête ou le pied de page, vous pouvez écrire <b>{{SYS}}</b> (nom du système) et <b>{{TITLE}}</b> (titre du rapport)."
            + (cur == null ? "" : "<br><br>Modèle actuel : <b>" + cur.getFileName() + "</b>") + "</body></html>";
        int r = JOptionPane.showOptionDialog(parent, msg, "Modèle Word", JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, opts, opts[0]);
        if (cur != null && r == 1) { P.remove("reportTemplate"); return true; }
        if (r != 0) return false;
        JFileChooser fc = new NativeChooser(cur != null && cur.getParent() != null ? cur.getParent().toString() : P.get("dir", System.getProperty("user.home")));
        fc.setFileFilter(new FileNameExtensionFilter("Document Word (*.docx, *.dotx)", "docx", "dotx"));
        if (fc.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) return false;
        try {
            Map<String, byte[]> z = unzip(Files.readAllBytes(fc.getSelectedFile().toPath()));
            if (!z.containsKey("word/styles.xml")) throw new IOException("ce fichier n'est pas un document Word");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(parent, "Modèle refusé : " + e.getMessage(), "Modèle Word", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        P.put("reportTemplate", fc.getSelectedFile().getAbsolutePath());
        return true;
    }

    // ------------------------------------------------------------------ parties du modèle Word

    static final String[][] NEUTRAL_IDS = {
        {"Titre1", "Heading1"}, {"Titre2", "Heading2"}, {"Titre3", "Heading3"}, {"TM1", "TOC1"}, {"TM2", "TOC2"}, {"TM3", "TOC3"},
        {"En-ttedetabledesmatires", "TOCHeading"}, {"Grilledutableau", "TableGrid"}};

    /** Parties Word du rapport : le modèle neutre, complété ou remplacé par le modèle .docx de l'utilisateur. */
    static LinkedHashMap<String, byte[]> wordParts() throws IOException {
        LinkedHashMap<String, byte[]> p = new LinkedHashMap<>();
        try (java.io.InputStream in = Template.class.getResourceAsStream("report_template.zip")) {
            if (in == null) throw new IOException("Modèle de rapport introuvable dans 6TM.");
            p.putAll(unzip(in.readAllBytes()));
        }
        Path u = wordPath();
        if (u == null || !Files.isRegularFile(u)) return p;
        Map<String, byte[]> d;
        try {
            d = unzip(Files.readAllBytes(u));
        } catch (IOException e) {
            return p;
        }
        byte[] us = d.get("word/styles.xml");
        if (us == null) return p;
        String neutral = new String(p.get("word/styles.xml"), StandardCharsets.UTF_8);
        p.put("word/styles.xml", mergeStyles(new String(us, StandardCharsets.UTF_8), neutral).getBytes(StandardCharsets.UTF_8));
        for (String k : new String[]{"word/numbering.xml", "word/theme/theme1.xml", "word/fontTable.xml"}) if (d.containsKey(k)) p.put(k, d.get(k));
        String rels = d.containsKey("word/_rels/document.xml.rels") ? new String(d.get("word/_rels/document.xml.rels"), StandardCharsets.UTF_8) : "";
        String doc = d.containsKey("word/document.xml") ? new String(d.get("word/document.xml"), StandardCharsets.UTF_8) : "";
        for (String kind : new String[]{"header", "footer"}) {
            String target = partTarget(doc, rels, kind);
            if (target == null || !d.containsKey("word/" + target)) continue;
            String dest = kind + "1.xml";
            p.put("word/" + dest, d.get("word/" + target));
            p.remove("word/_rels/" + dest + ".rels");
            byte[] hr = d.get("word/_rels/" + target.replaceAll("^.*/", "") + ".rels");
            if (hr == null) continue;
            p.put("word/_rels/" + dest + ".rels", hr);
            Matcher t = Pattern.compile("Target=\"([^\"]+)\"(?![^>]*TargetMode=\"External\")").matcher(new String(hr, StandardCharsets.UTF_8));
            while (t.find()) {
                String f = "word/" + t.group(1);
                if (d.containsKey(f)) p.put(f, d.get(f));
            }
        }
        return p;
    }

    /** Cible de l'en-tête (ou du pied de page) par défaut du document Word. */
    static String partTarget(String doc, String rels, String kind) {
        String rid = null;
        Matcher m = Pattern.compile("<w:" + kind + "Reference w:type=\"default\" r:id=\"([^\"]+)\"").matcher(doc);
        while (m.find()) rid = m.group(1);
        Matcher r = Pattern.compile("<Relationship [^>]*>").matcher(rels);
        String first = null;
        while (r.find()) {
            String tag = r.group();
            if (!tag.contains("relationships/" + kind + "\"")) continue;
            Matcher id = Pattern.compile("Id=\"([^\"]+)\"").matcher(tag), tg = Pattern.compile("Target=\"([^\"]+)\"").matcher(tag);
            if (!id.find() || !tg.find()) continue;
            if (first == null) first = tg.group(1);
            if (id.group(1).equals(rid)) return tg.group(1);
        }
        return first;
    }

    static boolean english(String styles) {
        return !styles.contains("w:styleId=\"Titre1\"") && styles.contains("w:styleId=\"Heading1\"");
    }

    /** Ajoute aux styles de l'utilisateur ceux qui manquent au rapport (titres, sommaire, tableau). */
    static String mergeStyles(String user, String neutral) {
        boolean en = english(user);
        StringBuilder add = new StringBuilder();
        for (String[] ids : NEUTRAL_IDS) {
            String want = en ? ids[1] : ids[0];
            if (user.contains("w:styleId=\"" + want + "\"")) continue;
            Matcher m = Pattern.compile("<w:style [^>]*w:styleId=\"" + Pattern.quote(ids[0]) + "\">.*?</w:style>", Pattern.DOTALL).matcher(neutral);
            if (m.find()) add.append(m.group().replace("w:styleId=\"" + ids[0] + "\"", "w:styleId=\"" + want + "\""));
        }
        int i = user.lastIndexOf("</w:styles>");
        return i < 0 ? user : user.substring(0, i) + add + user.substring(i);
    }

    /** Si le modèle est en anglais (Heading1…), le document suit ses noms de styles. */
    static String mapStyles(Map<String, byte[]> parts, String doc) {
        byte[] st = parts.get("word/styles.xml");
        if (st == null || !english(new String(st, StandardCharsets.UTF_8))) return doc;
        for (String[] ids : NEUTRAL_IDS)
            doc = doc.replace("w:pStyle w:val=\"" + ids[0] + "\"", "w:pStyle w:val=\"" + ids[1] + "\"").replace("w:tblStyle w:val=\"" + ids[0] + "\"", "w:tblStyle w:val=\"" + ids[1] + "\"");
        return doc;
    }

    static byte[] contentTypes(Map<String, byte[]> parts) {
        String app = "application/vnd.openxmlformats-officedocument.";
        String[][] known = {
            {"word/styles.xml", app + "wordprocessingml.styles+xml"}, {"word/numbering.xml", app + "wordprocessingml.numbering+xml"},
            {"word/settings.xml", app + "wordprocessingml.settings+xml"}, {"word/webSettings.xml", app + "wordprocessingml.webSettings+xml"},
            {"word/footnotes.xml", app + "wordprocessingml.footnotes+xml"}, {"word/endnotes.xml", app + "wordprocessingml.endnotes+xml"},
            {"word/header1.xml", app + "wordprocessingml.header+xml"}, {"word/footer1.xml", app + "wordprocessingml.footer+xml"},
            {"word/fontTable.xml", app + "wordprocessingml.fontTable+xml"}, {"word/theme/theme1.xml", app + "theme+xml"},
            {"docProps/core.xml", "application/vnd.openxmlformats-package.core-properties+xml"}, {"docProps/app.xml", app + "extended-properties+xml"}};
        StringBuilder b = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">");
        for (String[] e : new String[][]{{"png", "image/png"}, {"jpeg", "image/jpeg"}, {"jpg", "image/jpeg"}, {"gif", "image/gif"}, {"emf", "image/x-emf"}, {"wmf", "image/x-wmf"}, {"svg", "image/svg+xml"}, {"bmp", "image/bmp"},
            {"rels", "application/vnd.openxmlformats-package.relationships+xml"}, {"xml", "application/xml"}})
            b.append("<Default Extension=\"").append(e[0]).append("\" ContentType=\"").append(e[1]).append("\"/>");
        b.append("<Override PartName=\"/word/document.xml\" ContentType=\"").append(app).append("wordprocessingml.document.main+xml\"/>");
        for (String[] k : known) if (parts.containsKey(k[0])) b.append("<Override PartName=\"/").append(k[0]).append("\" ContentType=\"").append(k[1]).append("\"/>");
        return b.append("</Types>").toString().getBytes(StandardCharsets.UTF_8);
    }

    static String extraRels(Map<String, byte[]> parts) { return ""; }
}
