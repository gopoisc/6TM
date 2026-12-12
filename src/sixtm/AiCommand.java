package sixtm;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * « Demander à l'IA » : une consigne en français (« ajoute un capteur de batterie relié à
 * l'unité de commande »), l'IA répond par une liste d'opérations, l'utilisateur coche celles
 * à appliquer, tout est fait en une seule étape annulable et affiché sur le diagramme ouvert.
 */
final class AiCommand {
    private AiCommand() {}

    static final String[] ACTIONS = {"creer_exigence", "creer_bloc", "creer_acteur", "creer_cas_utilisation", "lien", "renommer", "modifier_exigence"};
    static final String[] LINKS = {"satisfy", "deriveReqt", "refine", "trace", "verify", "allocate", "association", "composition", "generalisation", "include"};
    static String lastAsk = "";

    // ------------------------------------------------------------------ dialogue

    static void open(App app) {
        if (app.project == null || !app.project.isZip || app.model == null) {
            app.flash("Ouvre d'abord un projet Cameo (.mdzip).", true);
            return;
        }
        Model m = app.model;
        String sel = app.selRef != null && m.byId.containsKey(app.selRef) ? app.selRef : null;
        JTextArea ta = new JTextArea(lastAsk, 4, 52);
        ta.setLineWrap(true);
        ta.setWrapStyleWord(true);
        JPanel p = new JPanel(new BorderLayout(6, 8));
        String where = (app.curDia != null ? "Diagramme ouvert : <b>" + Util.xesc(app.curDia.name) + "</b>" : "Aucun diagramme ouvert")
            + (sel != null ? "<br>Élément sélectionné : <b>" + Util.xesc(m.label(sel)) + "</b> (tu peux écrire « celui-ci »)" : "");
        p.add(new JLabel("<html><body style='width:480px'><b>Que veux-tu faire ?</b><br>" + where + "<br><br><small>Exemples :<br>"
            + "· ajoute un capteur de batterie dans l'unité de commande et relie-le à l'exigence d'autonomie<br>"
            + "· crée trois exigences de sécurité dérivées de EF00<br>"
            + "· ajoute l'acteur Arbitre et le cas d'utilisation « Valider une manche »<br>"
            + "· renomme le bloc Pince en Préhenseur<br>"
            + "Rien n'est supprimé ; tu valides chaque modification avant qu'elle soit faite.</small></body></html>"), "North");
        p.add(new JScrollPane(ta), "Center");
        SwingUtilities.invokeLater(ta::requestFocusInWindow);
        if (JOptionPane.showConfirmDialog(app, p, "Demander à l'IA", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != 0) return;
        String ask = ta.getText().strip();
        if (ask.isEmpty()) return;
        lastAsk = ask;
        Object[] c = app.aiSettings(false);
        if (c == null) return;
        String prompt = prompt(app, m, sel, ask);
        AiTools.run(app, "Demander à l'IA", () -> AiTools.ask((Ai.Provider) c[0], (String) c[1], prompt, schema(), AiTools.progress), r -> review(app, r));
    }

    static Map<String, Object> schema() {
        return Gemini.O(List.of("operations", "explication"),
            "explication", Gemini.S(),
            "operations", Gemini.A(Gemini.O(List.of("action"),
                "action", Gemini.S(ACTIONS),
                "id", Gemini.S(), "nom", Gemini.S(), "texte", Gemini.S(), "description", Gemini.S(),
                "parent", Gemini.S(), "multiplicite", Gemini.S(),
                "type", Gemini.S(LINKS), "de", Gemini.S(), "vers", Gemini.S(),
                "cible", Gemini.S(), "nouveau_nom", Gemini.S(),
                "acteurs", Gemini.A(Gemini.S()), "source", Gemini.S())));
    }

    static String prompt(App app, Model m, String sel, String ask) {
        StringBuilder b = new StringBuilder(AiTools.ROLE);
        b.append("Tu modifies un modèle SysML existant à la demande de l'utilisateur. Réponds par la liste MINIMALE d'opérations qui réalise la demande, dans l'ordre où les appliquer.\n")
            .append("Opérations possibles (champ action) :\n")
            .append("- creer_exigence : id (suis la numérotation existante, ex. EF01.03), nom (verbe à l'infinitif), texte (« Le <système> doit … », vérifiable, pas de valeur inventée : « [à préciser] »), parent (id de l'exigence dont elle dérive, facultatif) ;\n")
            .append("- creer_bloc : nom, description, parent (nom du bloc qui le contient par composition, facultatif), multiplicite (facultatif) ;\n")
            .append("- creer_acteur : nom ;\n")
            .append("- creer_cas_utilisation : nom (verbe à l'infinitif), acteurs (noms des acteurs reliés) ;\n")
            .append("- lien : type (satisfy : bloc → exigence ; deriveReqt : exigence dérivée → exigence source ; refine : cas d'utilisation → exigence ; trace, verify, allocate ; association ; composition : tout → partie ; generalisation : spécifique → général ; include : cas → cas inclus), de, vers ;\n")
            .append("- renommer : cible, nouveau_nom ;\n")
            .append("- modifier_exigence : cible (id de l'exigence), texte.\n")
            .append("Pour désigner un élément (de, vers, cible, parent, acteurs) : utilise l'identifiant exact d'une exigence (ex. EF01) ou le nom EXACT d'un élément existant, ou le nom/id d'un élément que tu crées plus haut dans la liste. ")
            .append("Ne supprime jamais rien. Ne recrée pas un élément qui existe déjà. Si la demande est impossible ou floue, renvoie une liste vide et explique pourquoi dans explication. ")
            .append("Dans explication, résume en une ou deux phrases ce que tu proposes.\n\n");
        b.append(AiTools.context(m, 200));
        List<String> act = new ArrayList<>(), uc = new ArrayList<>();
        for (Model.El e : m.byId.values()) {
            if (e.name.isEmpty()) continue;
            if (e.type.equals("uml:Actor")) act.add(e.name);
            else if (e.type.equals("uml:UseCase")) uc.add(e.name);
        }
        b.append("Acteurs existants : ").append(String.join(", ", act)).append('\n');
        b.append("Cas d'utilisation existants : ").append(String.join(", ", uc)).append('\n');
        if (app.curDia != null) {
            b.append("Diagramme ouvert : ").append(app.curDia.name).append(" (").append(app.curDia.kind).append(")");
            if (app.curData != null) {
                Set<String> on = new LinkedHashSet<>();
                for (DiagramData.View v : app.curData.shapes) if (v.ref != null && m.byId.containsKey(v.ref) && !m.label(v.ref).isEmpty()) on.add(m.label(v.ref));
                List<String> l = new ArrayList<>(on);
                b.append(", il montre : ").append(String.join(", ", l.subList(0, Math.min(60, l.size()))));
            }
            b.append('\n');
        }
        if (sel != null) b.append("Élément sélectionné (« celui-ci ») : ").append(m.label(sel)).append('\n');
        b.append("\nDEMANDE DE L'UTILISATEUR : ").append(ask).append('\n');
        return b.toString();
    }

    // ------------------------------------------------------------------ validation et application

    static String describe(Object o) {
        String a = Json.str(o, "action");
        switch (a) {
            case "creer_exigence": return "Créer l'exigence " + Json.str(o, "id") + " « " + Json.str(o, "nom") + " »" + (Json.str(o, "parent").isEmpty() ? "" : ", dérivée de " + Json.str(o, "parent")) + " : " + Json.str(o, "texte");
            case "creer_bloc": return "Créer le bloc « " + Json.str(o, "nom") + " »" + (Json.str(o, "parent").isEmpty() ? "" : " dans « " + Json.str(o, "parent") + " »" + (Json.str(o, "multiplicite").isEmpty() ? "" : " [" + Json.str(o, "multiplicite") + "]")) + (Json.str(o, "description").isEmpty() ? "" : " : " + Json.str(o, "description"));
            case "creer_acteur": return "Créer l'acteur « " + Json.str(o, "nom") + " »";
            case "creer_cas_utilisation": {
                List<String> ac = new ArrayList<>();
                for (Object x : Json.list(o, "acteurs")) ac.add(String.valueOf(x));
                return "Créer le cas d'utilisation « " + Json.str(o, "nom") + " »" + (ac.isEmpty() ? "" : ", relié à " + String.join(", ", ac));
            }
            case "lien": return "Lien « " + Json.str(o, "type") + " » : " + Json.str(o, "de") + " → " + Json.str(o, "vers");
            case "renommer": return "Renommer « " + Json.str(o, "cible") + " » en « " + Json.str(o, "nouveau_nom") + " »";
            case "modifier_exigence": return "Nouveau texte pour " + Json.str(o, "cible") + " : " + Json.str(o, "texte");
            default: return a;
        }
    }

    static void review(App app, Map<String, Object> r) {
        List<Object> ops = Json.list(r, "operations");
        String expl = Json.str(r, "explication");
        if (ops.isEmpty()) {
            JOptionPane.showMessageDialog(app, "<html><body style='width:420px'>L'IA ne propose aucune modification.<br><br>" + Util.xesc(expl) + "</body></html>", "Demander à l'IA", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < ops.size(); i++) rows.add(new String[]{describe(ops.get(i)), Json.str(ops.get(i), "source"), String.valueOf(i)});
        List<String[]> pick = AiTools.pick(app, "Modifications proposées", expl.isEmpty() ? "Coche les modifications à appliquer :" : expl + "  —  Coche les modifications à appliquer :", new String[]{"Modification", "Source"}, rows);
        if (pick.isEmpty()) return;
        List<Object> chosen = new ArrayList<>();
        for (String[] p : pick) chosen.add(ops.get(Integer.parseInt(p[2])));
        Applier ap = new Applier(app.model, app.selRef);
        ap.ops = chosen;
        if (app.apply(ap::run, chosen.size() + " modification(s) demandée(s) à l'IA")) {
            placeOnDiagram(app, ap.created);
            placeInIbd(app, ap.nested);
            String msg = ap.done + " modification(s) appliquée(s)" + (ap.skipped.isEmpty() ? "" : ", " + ap.skipped.size() + " ignorée(s)") + ". Ctrl+Z pour tout annuler." + AiTools.after(app);
            app.flash(msg, !ap.skipped.isEmpty());
            if (!ap.skipped.isEmpty())
                JOptionPane.showMessageDialog(app, "<html><body style='width:440px'>Certaines modifications n'ont pas pu être faites :<br>• " + Util.xesc(String.join("\n", ap.skipped)).replace("\n", "<br>• ") + "</body></html>", "Demander à l'IA", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /** Applique les opérations sur le texte du modèle, en résolvant les noms (y compris des éléments créés dans la même demande). */
    static final class Applier {
        final Model m;
        final String sel;
        final Map<String, String> made = new HashMap<>();      // nom ou id (minuscules) -> xmi:id
        final Map<String, String> madeType = new HashMap<>();  // xmi:id -> uml type
        final Map<String, String> madePkg = new HashMap<>();   // xmi:id -> paquet
        final List<String> created = new ArrayList<>();
        /** {nouveau bloc, bloc parent, propriété de partie} : pour l'afficher dans un IBD. */
        final List<String[]> nested = new ArrayList<>();
        final List<String> skipped = new ArrayList<>();
        int done;

        Applier(Model m, String sel) { this.m = m; this.sel = sel; }

        String run(String t) {
            done = 0;
            skipped.clear();
            created.clear();
            nested.clear();
            made.clear();
            for (Object o : ops) {
                try {
                    int before = created.size();
                    t = one(t, o);
                    if (created.size() > before) t = Sources.put(t, created.get(before), Json.str(o, "source"));
                    done++;
                } catch (RuntimeException e) {
                    skipped.add(describe(o) + " — " + e.getMessage());
                }
            }
            if (done == 0) throw new Edits.EditError("Aucune modification n'a pu être appliquée.");
            return t;
        }

        List<Object> ops = List.of();

        String resolve(String name) {
            if (name == null) return null;
            String n = name.strip();
            if (n.isEmpty()) return null;
            String k = norm(n);
            if (made.containsKey(k)) return made.get(k);
            if (sel != null && (k.equals("celui-ci") || k.equals("celle-ci") || k.equals("selection") || k.equals("sélection"))) return sel;
            for (Model.Req q : m.reqs) if (q.rid != null && q.rid.equalsIgnoreCase(n)) return q.id;
            String best = null;
            for (Model.El e : m.byId.values()) {
                if (e.name.isEmpty() || e.type.equals("uml:Diagram")) continue;
                if (e.name.equals(n) && pref(e)) return e.id;
                if (best == null && norm(e.name).equals(k) && pref(e)) best = e.id;
            }
            if (best != null) return best;
            // « EF01 - Nom » ou « Nom (EF01) »
            for (Model.Req q : m.reqs)
                if (q.rid != null && !q.rid.isEmpty() && n.length() < q.rid.length() + 80
                    && java.util.regex.Pattern.compile("(?<![\\w.])" + java.util.regex.Pattern.quote(q.rid) + "(?![\\w.])", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(n).find()) return q.id;
            return null;
        }

        boolean pref(Model.El e) {
            return Set.of("uml:Class", "uml:Actor", "uml:UseCase", "uml:Package", "uml:Activity", "uml:Property").contains(e.type);
        }

        static String norm(String s) { return ReportGen.norm(s); }

        String need(String name, String what) {
            String id = resolve(name);
            if (id == null) throw new Edits.EditError(what + " « " + name + " » introuvable");
            return id;
        }

        String typeOf(String id) {
            if (madeType.containsKey(id)) return madeType.get(id);
            Model.El e = m.byId.get(id);
            return e == null ? "" : e.type;
        }

        String pkgOf(String id) {
            if (madePkg.containsKey(id)) return madePkg.get(id);
            String p = m.ownerPackageId(id);
            return p != null ? p : modelRoot();
        }

        String modelRoot() {
            for (Model.El e : m.byId.values()) if (e.type.equals("uml:Model")) return e.id;
            throw new Edits.EditError("modèle introuvable");
        }

        /** Paquet le plus garni en éléments du type donné (pour ranger un nouvel élément au bon endroit). */
        String pkgFor(String umlType, boolean req) {
            Map<String, Integer> c = new HashMap<>();
            for (Model.El e : m.byId.values()) {
                boolean ok = req ? m.reqById.containsKey(e.id) : e.type.equals(umlType) && !m.reqById.containsKey(e.id);
                if (!ok) continue;
                String p = m.ownerPackageId(e.id);
                if (p != null) c.merge(p, 1, Integer::sum);
            }
            String best = null;
            int n = -1;
            for (Map.Entry<String, Integer> e : c.entrySet()) if (e.getValue() > n) { n = e.getValue(); best = e.getKey(); }
            return best != null ? best : modelRoot();
        }

        void remember(String id, String type, String pkg, String... names) {
            for (String n : names) if (n != null && !n.isBlank()) made.put(norm(n.strip()), id);
            madeType.put(id, type);
            madePkg.put(id, pkg);
            created.add(id);
        }

        String one(String t, Object o) {
            String a = Json.str(o, "action");
            switch (a) {
                case "creer_exigence": {
                    String nom = Json.str(o, "nom").strip(), rid = Json.str(o, "id").strip(), txt = Json.str(o, "texte").strip();
                    if (nom.isEmpty()) throw new Edits.EditError("nom manquant");
                    for (Model.Req q : m.reqs) if (!rid.isEmpty() && rid.equalsIgnoreCase(q.rid)) throw new Edits.EditError("l'id " + rid + " existe déjà");
                    String parent = Json.str(o, "parent").isBlank() ? null : need(Json.str(o, "parent"), "exigence parente");
                    String pkg = parent != null ? pkgOf(parent) : pkgFor(null, true);
                    t = Edits.addReq(t, pkg, rid, nom, txt, null);
                    String id = Edits.lastNew;
                    t = Edits.setReq(t, id, nom, rid, txt, null);
                    remember(id, "uml:Class", pkg, nom, rid);
                    if (parent != null) t = AiTools.link(t, pkg, "DeriveReqt", id, parent);
                    return t;
                }
                case "creer_bloc": {
                    String nom = Json.str(o, "nom").strip();
                    if (nom.isEmpty()) throw new Edits.EditError("nom manquant");
                    if (resolve(nom) != null) throw new Edits.EditError("un élément « " + nom + " » existe déjà");
                    String parent = Json.str(o, "parent").isBlank() ? null : need(Json.str(o, "parent"), "bloc parent");
                    String pkg = parent != null ? pkgOf(parent) : pkgFor("uml:Class", false);
                    t = Edits.addElement(t, pkg, "Block", nom);
                    String id = Edits.lastNew;
                    if (!Json.str(o, "description").isBlank()) t = Edits4.setDoc(t, id, Json.str(o, "description").strip());
                    remember(id, "uml:Class", pkg, nom);
                    if (parent != null) {
                        t = AiTools.composition(t, pkg, parent, id, Json.str(o, "multiplicite"));
                        nested.add(new String[]{id, parent, AiTools.lastPartProp});
                    }
                    return t;
                }
                case "creer_acteur": {
                    String nom = Json.str(o, "nom").strip();
                    if (nom.isEmpty()) throw new Edits.EditError("nom manquant");
                    if (resolve(nom) != null) throw new Edits.EditError("« " + nom + " » existe déjà");
                    String pkg = pkgFor("uml:Actor", false);
                    t = Edits.addElement(t, pkg, "Actor", nom);
                    remember(Edits.lastNew, "uml:Actor", pkg, nom);
                    return t;
                }
                case "creer_cas_utilisation": {
                    String nom = Json.str(o, "nom").strip();
                    if (nom.isEmpty()) throw new Edits.EditError("nom manquant");
                    if (resolve(nom) != null) throw new Edits.EditError("« " + nom + " » existe déjà");
                    String pkg = pkgFor("uml:UseCase", false);
                    t = Edits.addElement(t, pkg, "UseCase", nom);
                    String id = Edits.lastNew;
                    remember(id, "uml:UseCase", pkg, nom);
                    for (Object ac : Json.list(o, "acteurs")) {
                        String aid = resolve(String.valueOf(ac));
                        if (aid != null) t = association(t, pkg, aid, id);
                    }
                    return t;
                }
                case "lien": {
                    String de = need(Json.str(o, "de"), "élément"), vers = need(Json.str(o, "vers"), "élément");
                    if (de.equals(vers)) throw new Edits.EditError("un élément ne peut pas être lié à lui-même");
                    String ty = Json.str(o, "type");
                    for (Model.Rel r : m.rels) if (r.from.contains(de) && r.to.contains(vers) && r.kind.equalsIgnoreCase(ty.replace("generalisation", "Generalization"))) throw new Edits.EditError("ce lien existe déjà");
                    switch (ty) {
                        case "satisfy": return AiTools.link(t, pkgOf(de), "Satisfy", de, vers);
                        case "deriveReqt": return AiTools.link(t, pkgOf(de), "DeriveReqt", de, vers);
                        case "refine": return AiTools.link(t, pkgOf(de), "Refine", de, vers);
                        case "trace": return AiTools.link(t, pkgOf(de), "Trace", de, vers);
                        case "verify": return AiTools.link(t, pkgOf(de), "Verify", de, vers);
                        case "allocate": return AiTools.link(t, pkgOf(de), "Allocate", de, vers);
                        case "association": return association(t, pkgOf(de), de, vers);
                        case "composition": return AiTools.composition(t, pkgOf(de), de, vers, "1");
                        case "generalisation":
                            return Edits.insertInto(t, de, "<generalization xmi:type='uml:Generalization' xmi:id='" + Edits.newId(t + de + vers) + "' general='" + vers + "'/>");
                        case "include":
                            if (!"uml:UseCase".equals(typeOf(de)) || !"uml:UseCase".equals(typeOf(vers))) throw new Edits.EditError("include relie deux cas d'utilisation");
                            return Edits.addUcRel(t, "Include", de, vers);
                        default: throw new Edits.EditError("type de lien inconnu : " + ty);
                    }
                }
                case "renommer": {
                    String id = need(Json.str(o, "cible"), "élément");
                    String nn = Json.str(o, "nouveau_nom").strip();
                    if (nn.isEmpty()) throw new Edits.EditError("nouveau nom vide");
                    t = Edits.rename(t, id, nn);
                    made.put(norm(nn), id);
                    return t;
                }
                case "modifier_exigence": {
                    String id = need(Json.str(o, "cible"), "exigence");
                    Model.Req q = m.reqById.get(id);
                    if (q == null) throw new Edits.EditError("ce n'est pas une exigence");
                    return Edits.setReq(t, id, null, q.rid == null ? "" : q.rid, Json.str(o, "texte").strip(), null);
                }
                default:
                    throw new Edits.EditError("opération inconnue « " + a + " »");
            }
        }

        String association(String t, String pkg, String a, String b) {
            String as = Edits.newId(t + a + b), e1 = Edits.newId(t + as), e2 = Edits.newId(t + e1);
            return Edits.insertInto(t, pkg, "<packagedElement xmi:type='uml:Association' xmi:id='" + as + "'><memberEnd xmi:idref='" + e1 + "'/><memberEnd xmi:idref='" + e2
                + "'/><ownedEnd xmi:type='uml:Property' xmi:id='" + e1 + "' visibility='public' type='" + b + "' association='" + as
                + "'/><ownedEnd xmi:type='uml:Property' xmi:id='" + e2 + "' visibility='public' type='" + a + "' association='" + as + "'/></packagedElement>");
        }
    }

    // ------------------------------------------------------------------ affichage

    /** Pose sur le diagramme ouvert les éléments créés qui y ont leur place, avec leurs liens. */
    static void placeOnDiagram(App app, List<String> ids) {
        if (app.curDia == null || app.curData == null || !Edits4.copyable(app.curDia) || ids.isEmpty()) return;
        Model m = app.model;
        String k = app.curDia.kind;
        List<String> put = new ArrayList<>();
        for (String id : ids) {
            Model.El e = m.byId.get(id);
            if (e == null || app.curData.views.containsKey(id)) continue;
            boolean req = m.reqById.containsKey(id);
            boolean ok;
            if (k.contains("Use Case")) ok = e.type.equals("uml:Actor") || e.type.equals("uml:UseCase");
            else if (k.contains("Requirement")) ok = req;
            else ok = !req && e.type.equals("uml:Class") || req && linkedToDiagram(app, id);
            if (ok) put.add(id);
        }
        if (put.isEmpty()) return;
        if (!app.editMode) app.setEditMode(true);
        Model.Dia d = app.curDia;
        DiagramData dd = app.curData;
        app.applyDia(st -> place(st, m, d, dd, put), put.size() + " élément(s) ajouté(s) au diagramme « " + d.name + " »");
    }

    /** Bloc interne ouvert : la nouvelle partie apparaît dans chaque part typée par le bloc parent. */
    static void placeInIbd(App app, List<String[]> nested) {
        if (nested.isEmpty() || app.curDia == null || app.curData == null || !app.curDia.kind.contains("Internal Block")) return;
        Model m = app.model;
        List<Object[]> todo = new ArrayList<>();
        for (String[] n : nested) {
            for (DiagramData.View v : app.curData.byVid.values()) {
                if (!"Part".equals(v.cls) || v.ref == null) continue;
                Model.El p = m.byId.get(v.ref);
                if (p != null && n[1].equals(p.el.getAttribute("type")) && m.byId.containsKey(n[2])) todo.add(new Object[]{v.vid, n[2]});
            }
        }
        if (todo.isEmpty()) return;
        if (!app.editMode) app.setEditMode(true);
        Model.Dia d = app.curDia;
        String ctx;
        try { ctx = Edits3.ibdContext(m, d); } catch (RuntimeException e) { ctx = null; }
        final String fctx = ctx;
        app.applyDia(st -> {
            for (Object[] t : todo) st = nestPart(st, d, (String) t[0], (String) t[1], fctx);
            return st;
        }, todo.size() + " partie(s) ajoutée(s) au diagramme « " + d.name + " »");
    }

    /** Ajoute une part imbriquée (format Cameo : dans les « parts » de la part parente), sous les parts existantes. */
    static Project.State nestPart(Project.State st, Model.Dia d, String parentVid, String prop, String ctx) {
        DiagramData dd = Edits4.parse(st, d);
        DiagramData.View pv = dd.byVid.get(parentVid);
        if (pv == null) return st;
        String bin = st.bins.get(d.sid);
        double low = pv.y + 26;
        for (DiagramData.View k : dd.byVid.values()) if (k.parent == pv && "Part".equals(k.cls)) low = Math.max(low, k.bottom() + 12);
        double w = Math.max(120, Math.min(240, pv.w - 40)), h = 34, x = pv.x + Math.max(10, (pv.w - w) / 2), y = low;
        String vid = Edits.newId(bin + prop);
        String view = "<mdElement elementClass='Part' xmi:id='" + vid + "'>\n\t<elementID xmi:idref='" + prop + "'/>\n"
            + (ctx == null ? "" : "\t<properties>\n\t\t<mdElement elementClass='ElementProperty'>\n\t\t\t<propertyID>CONTEXT_OF_VALUE_CONTEXT_COMPARTMENT</propertyID>\n\t\t\t<propertyGroup>VALUE_CONTEXT_COMPARTMENT_GROUP</propertyGroup>\n\t\t\t<propertyDescriptionID>CONTEXT_OF_VALUE_CONTEXT_COMPARTMENT_DESCRIPTION</propertyDescriptionID>\n\t\t\t<editable xmi:value='false'/>\n\t\t\t<selectableTypes xmi:value=''/>\n\t\t\t<useUnspecified xmi:value='false'/>\n\t\t\t<containment xmi:value='false'/>\n\t\t\t<typeElement xmi:value='false'/>\n\t\t\t<parentApplicant xmi:value='false'/>\n\t\t\t<value>" + ctx + "</value>\n\t\t</mdElement>\n\t</properties>\n")
            + "\t<geometry>" + Edits2.g4(x, y, w, h) + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<mdOwnedViews/>\n</mdElement>";
        // emplacement : la balise « parts » de la part parente (créée au besoin)
        int s = Edits.findStart(bin, parentVid);
        Edits.Tag tag = Edits.parseTag(bin, s);
        int[] sp = Edits.spanOf(bin, s);
        int i = tag.end, partsAt = -1;
        while (true) {
            int lt = bin.indexOf('<', i);
            if (lt < 0 || lt >= sp[1] || bin.startsWith("</", lt)) break;
            Edits.Tag c = Edits.parseTag(bin, lt);
            if (c.name.equals("parts")) { partsAt = lt; break; }
            i = Edits.spanOf(bin, lt)[1];
        }
        if (partsAt >= 0) {
            Edits.Tag pt = Edits.parseTag(bin, partsAt);
            if (pt.self) bin = bin.substring(0, partsAt) + "<parts>\n" + view + "\n</parts>" + bin.substring(pt.end);
            else {
                int close = bin.lastIndexOf("</parts>", Edits.spanOf(bin, partsAt)[1]);
                bin = bin.substring(0, close) + view + "\n" + bin.substring(close);
            }
        } else {
            int close = bin.lastIndexOf("</mdElement>", sp[1]);
            bin = bin.substring(0, close) + "<parts>\n" + view + "\n</parts>\n" + bin.substring(close);
        }
        // la part parente (et ses ancêtres) s'agrandit si besoin
        double need = y + h + 10;
        for (DiagramData.View a = pv; a != null && !"DiagramFrame".equals(a.cls); a = a.parent) {
            if (a.w <= 0) continue;
            if (a.y + a.h < need) bin = Edits.binSetGeom(bin, a.vid, Edits2.g4(a.x, a.y, a.w, need - a.y));
            need = Math.max(need, a.y + a.h) + 10;
        }
        String text = Edits.addUsed(st.text, d.id, List.of(prop));
        return new Project.State(text, st.bins).withBin(d.sid, Edits2.fitFrame(bin));
    }

    static boolean linkedToDiagram(App app, String id) {
        for (Model.Rel r : app.model.rels) {
            String o = r.f() != null && r.f().equals(id) ? r.t() : r.t() != null && r.t().equals(id) ? r.f() : null;
            if (o != null && app.curData.views.containsKey(o)) return true;
        }
        return false;
    }

    /** Une rangée sous le contenu actuel du diagramme, puis les traits manquants qui touchent ces éléments. */
    static Project.State place(Project.State st, Model m, Model.Dia d, DiagramData dd, List<String> ids) {
        String bin = st.bins.get(d.sid);
        String text = st.text;
        double maxY = 0, minX = 1e9, maxX = 0;
        for (DiagramData.View v : dd.shapes) {
            if (!v.isShape() || "DiagramFrame".equals(v.cls) || v.w <= 0) continue;
            maxY = Math.max(maxY, v.bottom());
            minX = Math.min(minX, v.x);
            maxX = Math.max(maxX, v.x + v.w);
        }
        if (minX > 1e8) { minX = 40; maxY = 40; maxX = 900; }
        double width = Math.max(700, maxX - minX);
        double x = minX, y = maxY + 70, rowH = 0;
        LinkedHashMap<String, DiagramData.View> views = new LinkedHashMap<>(dd.views);
        for (String id : ids) {
            double[] sz = Edits.defaultSize(m, id);
            if (x > minX && x + sz[0] > minX + width) { x = minX; y += rowH + 40; rowH = 0; }
            String vid = Edits.newId(bin + text.length() + id);
            bin = Edits.binAddRoot(bin, Edits.shapeXml(vid, Edits.shapeClassFor(m, id), id, x, y, sz[0], sz[1]));
            DiagramData.View v = new DiagramData.View();
            v.vid = vid; v.ref = id; v.x = x; v.y = y; v.w = sz[0]; v.h = sz[1];
            views.put(id, v);
            x += sz[0] + 30;
            rowH = Math.max(rowH, sz[1]);
        }
        text = Edits.addUsed(text, d.id, ids);
        Project.State ns = new Project.State(text, st.bins).withBin(d.sid, Edits2.fitFrame(bin));
        Set<String> nids = new HashSet<>(ids);
        List<Model.Rel> paths = new ArrayList<>();
        for (Model.Rel r : Edits.missingRels(m, views, Edits.drawnRels(dd), null))
            if (nids.contains(r.f()) || nids.contains(r.t())) paths.add(r);
        Project.State fin = paths.isEmpty() ? ns : Edits.addPaths(ns, m, d, views, paths);
        return fin.withBin(d.sid, Edits2.fitFrame(fin.bins.get(d.sid)));
    }
}
