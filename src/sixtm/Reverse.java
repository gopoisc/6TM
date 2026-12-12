package sixtm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * Lecture d'un projet existant sous la forme de la spécification JSON utilisée
 * par la génération (même schéma que la réponse de l'IA). Sert à « Améliorer avec l'IA » :
 * on envoie ce qui existe, l'IA renvoie le modèle complété, 6TM n'ajoute que ce qui manque.
 */
final class Reverse {
    final Model m;
    String sysId, sysName = "";
    final Map<String, String> actors = new LinkedHashMap<>();   // id -> nom
    final Map<String, String> exts = new LinkedHashMap<>();
    final Map<String, String> ucs = new LinkedHashMap<>();
    final Map<String, String> subs = new LinkedHashMap<>();
    String problemId;

    Reverse(Model m) { this.m = m; }

    static String norm(String s) { return ReportGen.norm(s); }

    boolean st(String id, String... any) {
        for (String n : m.stereoNames(id)) {
            String k = norm(n);
            for (String a : any) if (k.equals(a)) return true;
        }
        return false;
    }

    String doc(Model.El e) {
        for (Node n = e.el.getFirstChild(); n != null; n = n.getNextSibling())
            if (n instanceof Element && ((Element) n).getTagName().equals("ownedComment")) {
                String b = ((Element) n).getAttribute("body");
                if (!b.isEmpty() && !b.startsWith(Sources.TAG)) return Util.stripHtml(b);
            }
        return "";
    }

    String rid(String id) {
        Model.Req r = m.reqById.get(id);
        return r == null ? "" : r.rid;
    }

    List<String> outs(String id, String kind) {
        List<String> o = new ArrayList<>();
        for (Model.Rel r : m.rels) if (r.kind.equals(kind) && r.from.contains(id)) o.addAll(r.to);
        return o;
    }

    String typeOf(String prop) {
        Model.El e = m.byId.get(prop);
        return e == null ? "" : e.el.getAttribute("type");
    }

    Map<String, Object> spec() {
        Map<String, Object> s = new LinkedHashMap<>();
        // système
        String guess = ReportGen.guessSystem(m, "");
        for (Model.El e : m.byId.values()) if (e.type.equals("uml:Class") && !e.name.isEmpty() && e.name.equals(guess) && !m.reqById.containsKey(e.id)) { sysId = e.id; sysName = e.name; break; }
        if (sysId == null) {
            // à défaut : le bloc qui satisfait le plus d'exigences
            int best = 0;
            for (Model.El e : m.byId.values()) {
                if (!e.type.equals("uml:Class") || m.reqById.containsKey(e.id) || !m.hasSt(e.id, "Block")) continue;
                int n = outs(e.id, "Satisfy").size();
                if (n > best) { best = n; sysId = e.id; sysName = e.name; }
            }
        }
        Map<String, Object> sys = new LinkedHashMap<>();
        sys.put("nom", sysName);
        sys.put("description", sysId == null ? "" : doc(m.byId.get(sysId)));
        s.put("systeme", sys);
        // problème
        for (Model.El e : m.byId.values())
            if (e.type.equals("uml:Comment") && st(e.id, "problem")) { problemId = e.id; s.put("probleme", m.label(e.id)); break; }
        // phases : états de la machine « Cycle de vie »
        List<Object> phases = new ArrayList<>(), tph = new ArrayList<>();
        Map<String, Object> etats = new LinkedHashMap<>();
        List<Object> ets = new ArrayList<>(), etr = new ArrayList<>();
        for (Model.El sm : m.byId.values()) {
            if (!sm.type.equals("uml:StateMachine")) continue;
            boolean cycle = norm(sm.name).contains("cycle");
            for (Model.El e : m.byId.values()) {
                if (!e.type.equals("uml:State") || !under(e.el, sm.el)) continue;
                if (cycle) phases.add(Map.of("nom", e.name));
                else {
                    Map<String, Object> x = new LinkedHashMap<>();
                    x.put("nom", e.name);
                    Element ps = parentState(e.el, sm.el);
                    x.put("parent", ps == null ? "" : ps.getAttribute("name"));
                    for (String l : ArchDraw.stateActs(m, e.id)) {
                        if (l.startsWith("entry / ")) x.put("entree", l.substring(8));
                        else if (l.startsWith("do / ")) x.put("activite", l.substring(5));
                        else if (l.startsWith("exit / ")) x.put("sortie", l.substring(7));
                    }
                    ets.add(x);
                }
            }
            for (Model.Rel r : m.rels) {
                if (!r.kind.equals("Transition")) continue;
                Model.El a = m.byId.get(r.f()), b = m.byId.get(r.t());
                if (a == null || b == null || !under(a.el, sm.el) || a.name.isEmpty() || b.name.isEmpty()) continue;
                Map<String, Object> t = new LinkedHashMap<>();
                t.put("de", a.name);
                t.put("vers", b.name);
                Model.El tr = m.byId.get(r.id);
                t.put("evenement", tr == null ? "" : m.transParts(tr)[0]);
                (cycle ? tph : etr).add(t);
            }
        }
        s.put("phases", phases);
        s.put("transitions_phases", tph);
        // acteurs et systèmes externes
        List<Object> pp = new ArrayList<>(), se = new ArrayList<>();
        for (Model.El e : m.byId.values()) {
            if (e.name.isEmpty()) continue;
            if (e.type.equals("uml:Actor")) { actors.put(e.id, e.name); pp.add(party(e)); }
            else if (e.type.equals("uml:Class") && !e.id.equals(sysId) && st(e.id, "systemeexterne", "systeme_externe")) { exts.put(e.id, e.name); se.add(party(e)); }
            else if (e.type.equals("uml:Class") && st(e.id, "soussysteme", "sous_systeme")) subs.put(e.id, e.name);
            else if (e.type.equals("uml:UseCase")) ucs.put(e.id, e.name);
        }
        s.put("parties_prenantes", pp);
        s.put("systemes_externes", se);
        // besoins et exigences
        List<Object> bes = new ArrayList<>(), exi = new ArrayList<>();
        for (Model.Req r : m.reqs) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("id", r.rid == null ? "" : r.rid);
            x.put("nom", m.byId.get(r.id).name);
            x.put("texte", r.text == null ? "" : r.text);
            x.put("categorie", category(r.id));
            if (ReportGen.isNeed(m, r)) bes.add(x);
            else {
                List<String> d = new ArrayList<>(), t = new ArrayList<>();
                for (String o : outs(r.id, "DeriveReqt")) if (!rid(o).isEmpty()) d.add(rid(o));
                for (String o : outs(r.id, "Trace")) if (!rid(o).isEmpty()) t.add(rid(o));
                x.put("derive_de", d);
                x.put("trace_besoins", t);
                exi.add(x);
            }
        }
        s.put("besoins", bes);
        s.put("exigences", exi);
        // cas d'utilisation
        List<Object> cu = new ArrayList<>();
        for (Map.Entry<String, String> u : ucs.entrySet()) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("nom", u.getValue());
            x.put("phase", "");
            List<String> ac = new ArrayList<>();
            for (Model.Rel r : m.rels) {
                if (!r.kind.equals("Association")) continue;
                String other = r.from.contains(u.getKey()) ? r.t() : r.to.contains(u.getKey()) ? r.f() : null;
                if (other != null && (actors.containsKey(other) || exts.containsKey(other))) ac.add(m.label(other));
            }
            x.put("acteurs", ac);
            List<String> rq = outs(u.getKey(), "Refine");
            x.put("exigence", rq.isEmpty() ? "" : rid(rq.get(0)));
            List<String> inc = new ArrayList<>();
            for (String o : outs(u.getKey(), "Include")) inc.add(m.label(o));
            x.put("inclut", inc);
            cu.add(x);
        }
        s.put("cas_utilisation", cu);
        // scénarios existants : on indique seulement leur nom
        List<Object> sc = new ArrayList<>();
        for (Model.Dia d : m.diagrams) if (d.kind != null && d.kind.contains("Sequence")) sc.add(Map.of("exigence", "", "participants", List.of(), "messages", List.of(), "diagramme_existant", d.name));
        s.put("scenarios", sc);
        etats.put("etat_initial", "");
        etats.put("etats", ets);
        etats.put("transitions", etr);
        s.put("etats_systeme", etats);
        s.put("concepts", List.of());
        // architecture
        List<Object> comps = new ArrayList<>();
        for (Map.Entry<String, String> c : subs.entrySet()) {
            Map<String, Object> x = new LinkedHashMap<>();
            x.put("nom", c.getValue());
            x.put("description", doc(m.byId.get(c.getKey())));
            List<String> sat = new ArrayList<>();
            for (String o : outs(c.getKey(), "Satisfy")) if (!rid(o).isEmpty()) sat.add(rid(o));
            x.put("exigences", sat);
            List<Object> ports = new ArrayList<>();
            for (Node n = m.byId.get(c.getKey()).el.getFirstChild(); n != null; n = n.getNextSibling())
                if (n instanceof Element && "uml:Port".equals(((Element) n).getAttribute("xmi:type")))
                    ports.add(Map.of("nom", ((Element) n).getAttribute("name"), "flux", "", "direction", "bidirectionnel"));
            x.put("ports", ports);
            comps.add(x);
        }
        s.put("architecture", Map.of("composants", comps, "liaisons", List.of()));
        // activités existantes (noms seulement)
        List<Object> fn = new ArrayList<>();
        LinkedHashSet<String> actNames = new LinkedHashSet<>();
        for (Model.Dia d : m.diagrams) if (d.kind != null && d.kind.contains("Activity")) actNames.add(d.name);
        for (String a : actNames) fn.add(Map.of("nom", a, "exigence", "", "actions", List.of()));
        s.put("fonctions", fn);
        return s;
    }

    Map<String, Object> party(Model.El e) {
        Map<String, Object> x = new LinkedHashMap<>();
        x.put("nom", e.name);
        x.put("description", doc(e));
        x.put("phases", List.of());
        x.put("relation", "");
        return x;
    }

    String category(String id) {
        for (String n : m.stereoNames(id)) {
            String k = norm(n);
            if (k.contains("finalite")) return "Finalité";
            if (k.contains("mission")) return "Mission";
            if (k.contains("fonctionnelle")) return "Fonctionnelle";
            if (k.contains("service")) return "Service attendu";
            if (k.contains("performance")) return "Performance";
            if (k.contains("interface")) return "Interface";
            if (k.contains("operationnel")) return k.contains("besoin") ? "Opérationnel" : "Opérationnelle";
            if (k.contains("contrainte") || k.contains("constrainte")) return "Contrainte";
            if (k.contains("validation")) return "Validation";
        }
        return "";
    }

    static boolean under(Element e, Element root) {
        for (Node p = e.getParentNode(); p != null; p = p.getParentNode()) if (p == root) return true;
        return false;
    }

    static Element parentState(Element e, Element root) {
        for (Node p = e.getParentNode(); p != null && p != root; p = p.getParentNode())
            if (p instanceof Element && "uml:State".equals(((Element) p).getAttribute("xmi:type"))) return (Element) p;
        return null;
    }
}
