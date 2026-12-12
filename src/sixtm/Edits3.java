package sixtm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.w3c.dom.Element;

/**
 * Édition des diagrammes de blocs internes (parts, ports, connecteurs) et des
 * diagrammes d'activité (actions, nœuds, couloirs, flux de contrôle et d'objets).
 * Même principe que Edits / Edits2 : on modifie le texte XMI et le binaire du diagramme.
 */
final class Edits3 {
    private Edits3() {}

    static final Set<String> ACT_NODES = Set.of("CallBehaviorAction", "OpaqueAction", "Action", "SignalAction", "PseudoNode",
        "Decision", "Bar", "Pin", "ObjectNode", "ActivityParameterNode", "CentralBufferNode", "DataStoreNode", "StructuredActivityNode");

    static String x(String s) { return Util.xesc(s); }

    static String g4(double a, double b, double c, double d) { return Edits2.g4(a, b, c, d); }

    /** Élément de contexte du diagramme (bloc pour un IBD, activité pour un diagramme d'activité). */
    static String context(Model m, Model.Dia d) {
        Model.Dia dd = m.dia(d.id);
        String c = dd != null && dd.el != null ? dd.el.getAttribute("context") : "";
        if (c.isEmpty()) c = d.owner;
        return c;
    }

    static String textBox(String vid, String text, double x, double y) {
        return "<mdElement elementClass='TextBox' xmi:id='" + vid + "'>\n\t\t\t<geometry>" + g4(x, y, Math.max(20, text.length() * 6.2), 12)
            + "</geometry>\n\t\t\t<mdOwnedViews/>\n\t\t\t<text>" + x(text) + "</text>\n\t\t</mdElement>";
    }

    // ================================================================ IBD

    static String ibdContext(Model m, Model.Dia d) {
        String c = context(m, d);
        Model.El e = m.byId.get(c);
        if (e == null || !e.type.equals("uml:Class")) throw new Edits.EditError("Bloc de contexte du diagramme introuvable.");
        return c;
    }

    /** Ajoute une part typée par un bloc existant (typeId) ou un nouveau bloc (newType). */
    static Project.State createPart(Project.State st, Model m, Model.Dia d, String name, String typeId, String newType, double px, double py) {
        String ctx = ibdContext(m, d);
        String text = st.text;
        String type = typeId;
        List<String> used = new ArrayList<>();
        if (type == null) {
            text = Edits.addElement(text, m.ownerPackageId(ctx), "Block", newType);
            type = Edits.lastNew;
            used.add(type);
        }
        String pid = Edits.newId(text);
        String nm = name == null || name.isBlank() ? "" : " name='" + x(name.strip()) + "'";
        text = Edits.insertInto(text, ctx, "<ownedAttribute xmi:type='uml:Property' xmi:id='" + pid + "'" + nm
            + " visibility='public' aggregation='composite' type='" + type + "'/>");
        String bin = st.bins.get(d.sid);
        String vid = Edits.newId(bin + text.length());
        bin = Edits.binAddRoot(bin, Edits.shapeXml(vid, "Part", pid, px - 90, py - 45, 180, 90));
        used.add(pid);
        text = Edits.addUsed(text, d.id, used);
        Edits.lastNew = pid;
        return new Project.State(text, st.bins).withBin(d.sid, Edits2.fitFrame(bin));
    }

    /** Ajoute un port (proxy) sur la part cliquée ; le port appartient au bloc qui type la part. */
    static Project.State createPort(Project.State st, Model m, Model.Dia d, DiagramData dd, String name, double px, double py) {
        DiagramData.View part = Edits2.deepest(dd, px, py, Set.of("Part"));
        if (part == null || part.ref == null) throw new Edits.EditError("Clique sur une part (un bloc du diagramme) pour y poser le port.");
        Model.El pe = m.byId.get(part.ref);
        String type = pe == null ? "" : pe.el.getAttribute("type");
        if (type.isEmpty() || !m.byId.containsKey(type)) throw new Edits.EditError("Cette part n'est pas typée par un bloc.");
        String text = st.text;
        String id = Edits.newId(text);
        text = Edits.insertInto(text, type, "<ownedAttribute xmi:type='uml:Port' xmi:id='" + id + "' name='" + x(name) + "' visibility='public' aggregation='composite'/>");
        text = Edits.addRoot(text, "<" + Edits.sysml(text) + ":ProxyPort xmi:id='" + Edits.newId(text) + "' base_Port='" + id + "'/>");
        // côté le plus proche du clic
        double dl = Math.abs(px - part.x), dr = Math.abs(part.x + part.w - px), dt = Math.abs(py - part.y), db = Math.abs(part.y + part.h - py);
        double mn = Math.min(Math.min(dl, dr), Math.min(dt, db));
        double vx, vy, tx, ty;
        double cy = Math.max(part.y + 4, Math.min(part.y + part.h - 20, py - 8)), cx = Math.max(part.x + 4, Math.min(part.x + part.w - 20, px - 8));
        if (mn == dl) { vx = part.x - 8; vy = cy; tx = vx - name.length() * 6.2 - 2; ty = vy - 12; }
        else if (mn == dr) { vx = part.x + part.w - 8; vy = cy; tx = vx + 18; ty = vy - 12; }
        else if (mn == dt) { vx = cx; vy = part.y - 8; tx = vx + 18; ty = vy - 14; }
        else { vx = cx; vy = part.y + part.h - 8; tx = vx + 18; ty = vy + 16; }
        String bin = st.bins.get(d.sid);
        String vid = Edits.newId(bin + text.length()), tid = Edits.newId(bin + vid);
        String xml = "<mdElement elementClass='Port' xmi:id='" + vid + "'>\n\t\t<elementID xmi:idref='" + id + "'/>\n\t\t<geometry>" + g4(vx, vy, 16, 16)
            + "</geometry>\n\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t<mdOwnedViews>\n\t\t" + textBox(tid, name, tx, ty)
            + "\n\t\t</mdOwnedViews>\n\t</mdElement>";
        bin = Edits2.binAddInto(bin, part.vid, xml);
        text = Edits.addUsed(text, d.id, List.of(id));
        Edits.lastNew = id;
        return new Project.State(text, st.bins).withBin(d.sid, Edits2.fitFrame(bin));
    }

    static boolean connectable(DiagramData.View v) {
        return v != null && v.ref != null && (v.cls.equals("Port") || v.cls.equals("Part"));
    }

    /** Connecteur entre deux ports (ou parts) ; src -> tgt. */
    static Project.State createConnector(Project.State st, Model m, Model.Dia d, DiagramData.View src, DiagramData.View tgt, String name) {
        if (!connectable(src) || !connectable(tgt)) throw new Edits.EditError("Un connecteur relie deux ports ou deux parts.");
        if (src.vid.equals(tgt.vid)) throw new Edits.EditError("Choisis deux extrémités différentes.");
        String ctx = ibdContext(m, d);
        String text = st.text;
        String id = Edits.newId(text), ea = Edits.newId(text + "a"), eb = Edits.newId(text + "b");
        String nm = name == null || name.isBlank() ? "" : " name='" + x(name.strip()) + "'";
        String endT = end(eb, tgt), endS = end(ea, src);
        text = Edits.insertInto(text, ctx, "<ownedConnector xmi:type='uml:Connector' xmi:id='" + id + "'" + nm + " visibility='public'>" + endS + endT + "</ownedConnector>");
        String bin = st.bins.get(d.sid);
        int[][] pts = Edits.linkGeom(tgt, src);
        String vid = Edits.newId(bin + text.length()), va = Edits.newId(bin + vid), vb = Edits.newId(bin + va), tid = Edits.newId(bin + vb);
        int[] p0 = pts[0], p1 = pts[pts.length - 1];
        StringBuilder b = new StringBuilder("<mdElement elementClass='Connector' xmi:id='" + vid + "'>\n\t\t<elementID xmi:idref='" + id + "'/>\n\t\t<linkFirstEndID xmi:idref='"
            + tgt.vid + "'/>\n\t\t<linkSecondEndID xmi:idref='" + src.vid + "'/>\n\t\t<geometry>" + Edits.gstr(pts) + "</geometry>\n\t\t<compartment compartmentID='TAGGED_VALUES'/>\n");
        if (!nm.isEmpty()) b.append("\t\t<linkNameID xmi:idref='").append(tid).append("'/>\n");
        b.append("\t\t<nameVisible xmi:value='true'/>\n\t\t<mdOwnedViews>\n");
        b.append("\t\t<mdElement elementClass='ConnectorEnd' xmi:id='").append(vb).append("'>\n\t\t\t<elementID xmi:idref='").append(eb).append("'/>\n\t\t\t<geometry>")
            .append(g4(p0[0] - 5, p0[1] - 5, 10, 10)).append("</geometry>\n\t\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t\t<mdOwnedViews/>\n\t\t</mdElement>\n");
        b.append("\t\t<mdElement elementClass='ConnectorEnd' xmi:id='").append(va).append("'>\n\t\t\t<elementID xmi:idref='").append(ea).append("'/>\n\t\t\t<geometry>")
            .append(g4(p1[0] - 5, p1[1] - 5, 10, 10)).append("</geometry>\n\t\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t\t<mdOwnedViews/>\n\t\t</mdElement>\n");
        if (!nm.isEmpty()) b.append("\t\t").append(textBox(tid, name.strip(), (p0[0] + p1[0]) / 2.0 - name.length() * 3, (p0[1] + p1[1]) / 2.0 + 3)).append('\n');
        b.append("\t\t</mdOwnedViews>\n\t</mdElement>");
        bin = Edits.binAddRoot(bin, b.toString());
        text = Edits.addUsed(text, d.id, List.of(id, ea, eb));
        return new Project.State(text, st.bins).withBin(d.sid, Edits2.fitFrame(bin));
    }

    static String end(String id, DiagramData.View v) {
        if (v.cls.equals("Port") && v.parent != null && v.parent.ref != null && v.parent.cls.equals("Part"))
            return "<end xmi:type='uml:ConnectorEnd' xmi:id='" + id + "' partWithPort='" + v.parent.ref + "' role='" + v.ref + "'/>";
        return "<end xmi:type='uml:ConnectorEnd' xmi:id='" + id + "' role='" + v.ref + "'/>";
    }

    // ================================================================ activités

    static String activity(Model m, Model.Dia d) {
        String c = context(m, d);
        Model.El e = m.byId.get(c);
        if (e == null || !e.type.equals("uml:Activity")) {
            e = m.byId.get(d.owner);
            if (e == null || !e.type.equals("uml:Activity")) throw new Edits.EditError("Activité du diagramme introuvable.");
        }
        return e.id;
    }

    /** Cellule de couloir sous le clic et partition correspondante : {vid cellule, id partition}. */
    static String[] laneAt(DiagramData dd, double px, double py) {
        DiagramData.View cell = Edits2.deepest(dd, px, py, Set.of("SwimlaneCell"));
        if (cell == null) return null;
        for (DiagramData.View h : dd.shapes) {
            if (h.cls.equals("SwimlaneHeader") && h.parent == cell.parent && Math.abs(h.x - cell.x) < 2 && Math.abs(h.w - cell.w) < 2) return new String[]{cell.vid, h.ref};
            if (h.cls.equals("SwimlaneHeader") && h.parent == cell.parent && Math.abs(h.y - cell.y) < 2 && Math.abs(h.h - cell.h) < 2) return new String[]{cell.vid, h.ref};
        }
        return new String[]{cell.vid, null};
    }

    /** Crée un nœud d'activité : Action, Initial, ActFinal, FlowFinal, Decision, Merge, Fork, Join. */
    static Project.State createActNode(Project.State st, Model m, Model.Dia d, DiagramData dd, String kind, String name, double px, double py) {
        String act = activity(m, d);
        String text = st.text;
        String id = Edits.newId(text);
        String[] lane = laneAt(dd, px, py);
        String inPart = lane != null && lane[1] != null ? "<inPartition xmi:idref='" + lane[1] + "'/>" : "";
        String type, cls;
        double w, h;
        String extra = "";
        List<String> used = new ArrayList<>();
        switch (kind) {
            case "Action": {
                // l'action appelle une fonction (activité) du même nom
                String fn = Edits.newId(text + "f");
                text = Edits.insertInto(text, m.ownerPackageId(act), "<packagedElement xmi:type='uml:Activity' xmi:id='" + fn + "' name='" + x(name) + "' visibility='public'/>");
                type = "uml:CallBehaviorAction";
                extra = " behavior='" + fn + "'";
                cls = "CallBehaviorAction";
                w = Math.min(190, Math.max(120, name.length() * 6.4 + 34));
                h = 44;
                used.add(fn);
                break;
            }
            case "Initial": type = "uml:InitialNode"; cls = "PseudoNode"; w = h = 18; break;
            case "ActFinal": type = "uml:ActivityFinalNode"; cls = "PseudoNode"; w = h = 20; break;
            case "FlowFinal": type = "uml:FlowFinalNode"; cls = "PseudoNode"; w = h = 20; break;
            case "Merge": type = "uml:MergeNode"; cls = "Decision"; w = h = 30; break;
            case "Fork": type = "uml:ForkNode"; cls = "Bar"; w = 90; h = 6; break;
            case "Join": type = "uml:JoinNode"; cls = "Bar"; w = 90; h = 6; break;
            default: type = "uml:DecisionNode"; cls = "Decision"; w = h = 30;
        }
        text = Edits.insertInto(text, act, "<node xmi:type='" + type + "' xmi:id='" + id + "' visibility='public'" + extra
            + (inPart.isEmpty() ? "/>" : ">" + inPart + "</node>"));
        if (lane != null && lane[1] != null) text = Edits.insertInto(text, lane[1], "<node xmi:idref='" + id + "'/>");
        String bin = st.bins.get(d.sid);
        String vid = Edits.newId(bin + text.length());
        String xml = Edits.shapeXml(vid, cls, id, px - w / 2, py - h / 2, w, h);
        bin = lane != null ? Edits2.binAddInto(bin, lane[0], xml) : Edits.binAddRoot(bin, xml);
        used.add(id);
        text = Edits.addUsed(text, d.id, used);
        Edits.lastNew = id;
        return new Project.State(text, st.bins).withBin(d.sid, Edits2.fitFrame(bin));
    }

    static boolean isActNode(DiagramData.View v) {
        return v != null && v.ref != null && ACT_NODES.contains(v.cls);
    }

    /** Flux de contrôle (object=false) ou d'objets (object=true) de src vers tgt. */
    static Project.State createFlow(Project.State st, Model m, Model.Dia d, DiagramData dd, DiagramData.View src, DiagramData.View tgt, boolean object, String label) {
        if (!isActNode(src) || !isActNode(tgt)) throw new Edits.EditError("Un flux relie deux nœuds de l'activité (actions, débuts, fins, décisions…).");
        String act = activity(m, d);
        String text = st.text;
        String bin = st.bins.get(d.sid);
        List<String> used = new ArrayList<>();
        DiagramData.View s = src, t = tgt;
        String sRef = src.ref, tRef = tgt.ref;
        String sVid = src.vid, tVid = tgt.vid;
        double[][] geo;
        if (object) {
            String obj = label == null || label.isBlank() ? "objet" : label.strip();
            // broche de sortie sur la source, d'entrée sur la cible (si ce sont des actions)
            if (isAction(src)) {
                String pin = Edits.newId(text + "o");
                text = Edits.insertInto(text, src.ref, "<result xmi:type='uml:OutputPin' xmi:id='" + pin + "' name='" + x(obj) + "' visibility='public'/>");
                double[] pp = pinPos(src, tgt);
                String pv = Edits.newId(bin + pin);
                bin = Edits2.binAddInto(bin, src.vid, pinXml(pv, pin, pp, obj, Edits.newId(bin + pv)));
                sRef = pin;
                sVid = pv;
                s = fake(pp);
                used.add(pin);
            }
            if (isAction(tgt)) {
                String pin = Edits.newId(text + "i");
                text = Edits.insertInto(text, tgt.ref, "<argument xmi:type='uml:InputPin' xmi:id='" + pin + "' name='" + x(obj) + "' visibility='public'/>");
                double[] pp = pinPos(tgt, src);
                String pv = Edits.newId(bin + pin);
                bin = Edits2.binAddInto(bin, tgt.vid, pinXml(pv, pin, pp, obj, Edits.newId(bin + pv)));
                tRef = pin;
                tVid = pv;
                t = fake(pp);
                used.add(pin);
            }
        }
        String id = Edits.newId(text + "e");
        String guard = !object && label != null && !label.isBlank() ? label.strip().replaceAll("^\\[|\\]$", "") : null;
        StringBuilder e = new StringBuilder("<edge xmi:type='uml:" + (object ? "ObjectFlow" : "ControlFlow") + "' xmi:id='" + id + "' visibility='public' source='" + sRef + "' target='" + tRef + "'>");
        if (guard != null) e.append("<guard xmi:type='uml:OpaqueExpression' xmi:id='").append(Edits.newId(text + "g")).append("'><body>").append(x(guard)).append("</body><language>English</language></guard>");
        e.append("<weight xmi:type='uml:LiteralUnlimitedNatural' xmi:id='").append(Edits.newId(text + "w")).append("' value='1'/></edge>");
        text = Edits.insertInto(text, act, e.toString());
        int[][] pts = Edits.linkGeom(t, s);
        String vid = Edits.newId(bin + text.length()), tid = Edits.newId(bin + vid);
        String gl = guard == null ? null : "[" + guard + "]";
        int mx = (pts[0][0] + pts[pts.length - 1][0]) / 2, my = (pts[0][1] + pts[pts.length - 1][1]) / 2;
        String xml = "<mdElement elementClass='" + (object ? "ObjectFlow" : "ControlFlow") + "' xmi:id='" + vid + "'>\n\t\t<elementID xmi:idref='" + id
            + "'/>\n\t\t<linkFirstEndID xmi:idref='" + tVid + "'/>\n\t\t<linkSecondEndID xmi:idref='" + sVid + "'/>\n\t\t<geometry>" + Edits.gstr(pts)
            + "</geometry>\n\t\t<compartment compartmentID='TAGGED_VALUES'/>\n"
            + (gl == null ? "\t\t<nameVisible xmi:value='true'/>\n\t\t<mdOwnedViews/>\n"
                : "\t\t<linkNameID xmi:idref='" + tid + "'/>\n\t\t<nameVisible xmi:value='true'/>\n\t\t<mdOwnedViews>\n\t\t" + textBox(tid, gl, mx + 4, my - 14) + "\n\t\t</mdOwnedViews>\n")
            + "\t</mdElement>";
        bin = Edits.binAddRoot(bin, xml);
        used.add(id);
        text = Edits.addUsed(text, d.id, used);
        return new Project.State(text, st.bins).withBin(d.sid, Edits2.fitFrame(bin));
    }

    static boolean isAction(DiagramData.View v) {
        return Set.of("CallBehaviorAction", "OpaqueAction", "Action", "SignalAction", "StructuredActivityNode").contains(v.cls);
    }

    static DiagramData.View fake(double[] b) {
        DiagramData.View v = new DiagramData.View();
        v.x = b[0];
        v.y = b[1];
        v.w = 12;
        v.h = 12;
        return v;
    }

    /** Position d'une broche sur le bord de l'action qui fait face à l'autre extrémité : {x, y, edge}. */
    static double[] pinPos(DiagramData.View a, DiagramData.View o) {
        double ax = a.x + a.w / 2, ay = a.y + a.h / 2, ox = o.x + o.w / 2, oy = o.y + o.h / 2;
        double dx = ox - ax, dy = oy - ay;
        if (Math.abs(dy) * a.w >= Math.abs(dx) * a.h) {
            return dy > 0 ? new double[]{ax - 6, a.y + a.h - 6, 2} : new double[]{ax - 6, a.y - 6, 0};
        }
        return dx > 0 ? new double[]{a.x + a.w - 6, ay - 6, 1} : new double[]{a.x - 6, ay - 6, 3};
    }

    static String pinXml(String vid, String pin, double[] p, String name, String tid) {
        return "<mdElement elementClass='Pin' xmi:id='" + vid + "'>\n\t\t<elementID xmi:idref='" + pin + "'/>\n\t\t<geometry>" + g4(p[0], p[1], 12, 12)
            + "</geometry>\n\t\t<edge xmi:value='" + (int) p[2] + "'/>\n\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t<mdOwnedViews>\n\t\t"
            + textBox(tid, name, p[0] + 16, p[2] == 0 ? p[1] - 12 : p[1] + 12) + "\n\t\t</mdOwnedViews>\n\t</mdElement>";
    }

    /** Ajoute un couloir (partition) qui représente le bloc choisi. */
    static Project.State createLane(Project.State st, Model m, Model.Dia d, DiagramData dd, String blockId, double px, double py) {
        String act = activity(m, d);
        String text = st.text;
        String id = Edits.newId(text);
        text = Edits.insertInto(text, act, "<group xmi:type='uml:ActivityPartition' xmi:id='" + id + "' visibility='public' represents='" + blockId + "'/>");
        text = Edits.insertInto(text, act, "<partition xmi:idref='" + id + "'/>");
        text = Edits.addRoot(text, "<" + Edits.sysml(text) + ":AllocateActivityPartition xmi:id='" + Edits.newId(text) + "' base_ActivityPartition='" + id + "'/>");
        String bin = st.bins.get(d.sid);
        DiagramData.View lane = null;
        for (DiagramData.View v : dd.shapes) if (v.cls.equals("Swimlane")) { lane = v; break; }
        double w = 230, head = 40;
        String hv = Edits.newId(bin + text.length()), cv = Edits.newId(bin + hv);
        if (lane == null) {
            double h = 480;
            String sv = Edits.newId(bin + cv);
            String xml = "<mdElement elementClass='Swimlane' xmi:id='" + sv + "'>\n\t\t<geometry>" + g4(px - w / 2, py - 20, w, h) + "</geometry>\n\t\t<mdOwnedViews>\n\t\t"
                + header(hv, id, px - w / 2, py - 20, w, head) + "\n\t\t" + cell(cv, px - w / 2, py - 20 + head, w, h - head) + "\n\t\t</mdOwnedViews>\n\t</mdElement>";
            bin = Edits.binAddRoot(bin, xml);
        } else {
            double nx = lane.x + lane.w;
            bin = Edits.binSetGeom(bin, lane.vid, g4(lane.x, lane.y, lane.w + w, lane.h));
            bin = Edits2.binAddInto(bin, lane.vid, header(hv, id, nx, lane.y, w, head));
            bin = Edits2.binAddInto(bin, lane.vid, cell(cv, nx, lane.y + head, w, lane.h - head));
        }
        text = Edits.addUsed(text, d.id, List.of(id));
        Edits.lastNew = id;
        return new Project.State(text, st.bins).withBin(d.sid, Edits2.fitFrame(bin));
    }

    static String header(String vid, String ref, double x, double y, double w, double h) {
        return "<mdElement elementClass='SwimlaneHeader' xmi:id='" + vid + "'>\n\t\t\t<elementID xmi:idref='" + ref + "'/>\n\t\t\t<geometry>" + g4(x, y, w, h)
            + "</geometry>\n\t\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t\t<mdOwnedViews/>\n\t\t</mdElement>";
    }

    static String cell(String vid, double x, double y, double w, double h) {
        return "<mdElement elementClass='SwimlaneCell' xmi:id='" + vid + "'>\n\t\t\t<geometry>" + g4(x, y, w, h) + "</geometry>\n\t\t\t<mdOwnedViews/>\n\t\t</mdElement>";
    }

    /** Blocs du modèle (hors exigences), triés par nom : {id, nom}. */
    static List<String[]> blocks(Model m) {
        List<String[]> out = new ArrayList<>();
        for (Model.El e : m.byId.values())
            if (e.type.equals("uml:Class") && !m.reqById.containsKey(e.id) && !e.name.isEmpty() && m.hasSt(e.id, "Block")) out.add(new String[]{e.id, e.name});
        out.sort(Comparator.comparing(a -> a[1].toLowerCase()));
        return out;
    }

    /** Parts (propriétés typées par un bloc) du modèle : {id, « nom : Type »}. */
    static List<String[]> parts(Model m) {
        List<String[]> out = new ArrayList<>();
        for (Model.El e : m.byId.values()) {
            if (!e.type.equals("uml:Property")) continue;
            Element el = e.el;
            if (!"composite".equals(el.getAttribute("aggregation"))) continue;
            Model.El t = m.byId.get(el.getAttribute("type"));
            if (t == null || !t.type.equals("uml:Class") || m.reqById.containsKey(t.id)) continue;
            out.add(new String[]{e.id, (e.name.isEmpty() ? "" : e.name) + " : " + t.name});
        }
        out.sort(Comparator.comparing(a -> a[1].toLowerCase()));
        return out;
    }

    // ================================================================ déplacement d'un conteneur

    static boolean under(DiagramData.View v, DiagramData.View root) {
        for (DiagramData.View p = v.parent; p != null; p = p.parent) if (p == root) return true;
        return false;
    }

    /** Déplace les vues contenues dans root (ports, broches, étiquettes, sous-états…) et recale les liens. */
    static Project.State moveKids(Project.State st, Model.Dia d, DiagramData dd, DiagramData.View root, double dx, double dy) {
        String bin = st.bins.get(d.sid);
        java.util.Set<String> moved = new java.util.HashSet<>();
        moved.add(root.vid);
        for (DiagramData.View v : dd.byVid.values()) {
            if (!under(v, root) || v.isLink()) continue;
            moved.add(v.vid);
            if (v.w >= 0) bin = Edits.binSetGeom(bin, v.vid, g4(v.x + dx, v.y + dy, v.w, v.h));
        }
        for (DiagramData.View l : dd.links) {
            boolean a = moved.contains(l.l1), b = moved.contains(l.l2);
            if (!a && !b) continue;
            boolean direct = l.l1 != null && l.l1.equals(root.vid) || l.l2 != null && l.l2.equals(root.vid);
            if (a && b) {
                int[][] pts = new int[l.pts.length][];
                for (int i = 0; i < l.pts.length; i++) pts[i] = new int[]{(int) Math.round(l.pts[i][0] + dx), (int) Math.round(l.pts[i][1] + dy)};
                bin = Edits.binSetGeom(bin, l.vid, Edits.gstr(pts));
                for (DiagramData.View k : l.kids) if (k.w >= 0) bin = Edits.binSetGeom(bin, k.vid, g4(k.x + dx, k.y + dy, k.w, k.h));
                continue;
            }
            if (direct) continue; // déjà recalé par setViewBox
            DiagramData.View e1 = dd.byVid.get(l.l1), e2 = dd.byVid.get(l.l2);
            if (e1 == null || e2 == null) continue;
            DiagramData.View n1 = a ? shifted(e1, dx, dy) : e1, n2 = b ? shifted(e2, dx, dy) : e2;
            int[][] pts;
            if (l.pts != null && l.pts.length > 2) {
                DiagramData.View old = a ? e1 : e2, nw = a ? n1 : n2;
                pts = Edits.keepBends(l.pts, old, nw, a, b);
            } else pts = Edits.linkGeom(n1, n2);
            bin = Edits.binSetGeom(bin, l.vid, Edits.gstr(pts));
            for (DiagramData.View k : l.kids) {
                if (k.cls.equals("ConnectorEnd") || k.cls.equals("Role")) {
                    int[] p = k.vid.equals(l.kids.get(0).vid) ? pts[0] : pts[pts.length - 1];
                    bin = Edits.binSetGeom(bin, k.vid, g4(p[0] - 5, p[1] - 5, 10, 10));
                }
            }
        }
        return st.withBin(d.sid, Edits2.fitFrame(bin));
    }

    static DiagramData.View shifted(DiagramData.View v, double dx, double dy) {
        DiagramData.View n = new DiagramData.View();
        n.vid = v.vid;
        n.x = v.x + dx;
        n.y = v.y + dy;
        n.w = v.w;
        n.h = v.h;
        return n;
    }

    // ================================================================ activités internes d'un état

    /** Remplace entry / doActivity / exit de l'état par les textes donnés (vide = supprimé). */
    static String setStateActs(String text, String stateId, String entry, String doA, String exit) {
        int a = Edits.findStart(text, stateId);
        Edits.Tag t = Edits.parseTag(text, a);
        String ind = Edits.lineIndent(text, a) + "\t";
        if (t.self) {
            text = text.substring(0, t.end - 2) + ">\n" + Edits.lineIndent(text, a) + "</" + t.name + ">" + text.substring(t.end);
            t = Edits.parseTag(text, a);
        }
        // retirer les comportements existants (enfants directs, avant toute région)
        int[] span = Edits.spanOf(text, a);
        String body = text.substring(t.end, span[1]);
        int reg = body.indexOf("<region");
        String head = reg < 0 ? body : body.substring(0, reg), tail = reg < 0 ? "" : body.substring(reg);
        head = head.replaceAll("(?s)\\s*<(entry|doActivity|exit)\\b[^>]*?/>", "")
                   .replaceAll("(?s)\\s*<(entry|doActivity|exit)\\b[^>]*?[^/]>.*?</\\1>", "");
        StringBuilder add = new StringBuilder();
        String[][] k = {{"entry", entry}, {"doActivity", doA}, {"exit", exit}};
        for (String[] kk : k) {
            if (kk[1] == null || kk[1].isBlank()) continue;
            add.append("\n").append(ind).append("<").append(kk[0]).append(" xmi:type='uml:Activity' xmi:id='").append(Edits.newId(text + kk[0]))
               .append("' name='").append(x(kk[1].strip())).append("' visibility='public'/>");
        }
        return text.substring(0, t.end) + add + head + tail + text.substring(span[1]);
    }
}
