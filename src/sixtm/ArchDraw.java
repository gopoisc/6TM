package sixtm;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Dessin des éléments d'architecture (IBD : parts, ports, connecteurs) et
 * d'activité (actions, broches, nœuds, couloirs) pour les trois styles
 * CAM / RHA / CAP. Appelé en tête de DiagramCanvas.drawShape.
 */
final class ArchDraw {
    private ArchDraw() {}

    static final Set<String> CLASSES = Set.of(
        "Part", "Port", "ConnectorEnd", "CallBehaviorAction", "OpaqueAction", "Action", "SignalAction",
        "Pin", "PseudoNode", "Bar", "Swimlane", "SwimlaneHeader", "SwimlaneCell", "ObjectNode",
        "ActivityParameterNode", "CentralBufferNode", "DataStoreNode", "StructuredActivityNode", "DiagramShape",
        "Separator", "Split", "DiagramLegendShape");

    // Cameo
    static final Color ACT1 = Util.hex("#fffbc2"), ACT2 = Util.hex("#fffff6"), ACT_S = Util.hex("#a99a5c");
    static final Color LANE_H = Util.hex("#f3ecd5"), LANE_S = Util.hex("#8f7a50");
    // Rhapsody
    static final Color R_ACT = Util.hex("#fffad9"), R_ACT_S = Util.hex("#b49a3c");

    /** Retourne true si la vue a été dessinée ici. */
    static boolean draw(DiagramCanvas c, Graphics2D g, DiagramData.View v, Model m) {
        if (!CLASSES.contains(v.cls)) return false;
        double x = v.x, y = v.y, w = v.w, h = v.h, cx = x + w / 2.0;
        Model.El e = v.ref == null ? null : m.byId.get(v.ref);
        String t = e == null ? "" : e.st();
        boolean rh = DiagramCanvas.rhapsody, cap = DiagramCanvas.capella;
        Font fb = cap ? DiagramCanvas.C_FB : rh ? DiagramCanvas.R_FB : DiagramCanvas.F_B;
        Font ft = cap ? DiagramCanvas.C_F : rh ? DiagramCanvas.R_F : DiagramCanvas.F_TXT;
        Font fs = cap ? DiagramCanvas.C_FS : rh ? DiagramCanvas.R_FS : DiagramCanvas.F_ST;
        g.setStroke(new BasicStroke(1f));
        switch (v.cls) {
            case "ConnectorEnd":
                return true;
            case "Separator": {
                // séparateur d'opérandes d'un fragment combiné : trait tireté + garde
                g.setColor(DiagramCanvas.LINE);
                g.setStroke(DiagramCanvas.dash(1f));
                g.draw(new java.awt.geom.Line2D.Double(x, y + h / 2, x + w, y + h / 2));
                g.setStroke(new BasicStroke(1f));
                if (v.text != null && !v.text.isEmpty()) {
                    g.setColor(Color.BLACK);
                    DiagramCanvas.textL(g, v.text, x + 8, y + h / 2 - 3, ft);
                }
                return true;
            }
            case "Split":
                g.setColor(DiagramCanvas.LINE);
                g.setStroke(DiagramCanvas.dash(1f));
                g.draw(new java.awt.geom.Line2D.Double(x, y + h / 2, x + w, y + h / 2));
                g.setStroke(new BasicStroke(1f));
                return true;
            case "DiagramLegendShape": {
                // légende Cameo : cadre blanc, texte centré en gras
                Shape r = new Rectangle2D.Double(x, y, w, h);
                g.setColor(Color.WHITE);
                g.fill(r);
                c.outline(g, r, v, Color.BLACK);
                g.setColor(Color.BLACK);
                String name = e == null ? "" : e.name;
                java.util.List<String> lines = new java.util.ArrayList<>();
                for (String part : name.split("\\r?\\n")) lines.addAll(DiagramCanvas.wrap(g, part, w - 8, fb));
                double ty = y + Math.max(13, (h - lines.size() * 13) / 2 + 10);
                for (String l : lines) { DiagramCanvas.textC(g, l, cx, ty, fb); ty += 13; }
                c.hit(v, r);
                return true;
            }
            case "DiagramShape": {
                Model.Dia d = v.ref == null ? null : m.dia(v.ref);
                if (d == null) return false;
                Shape r = new Rectangle2D.Double(x, y, w, h);
                g.setColor(Color.WHITE);
                g.fill(r);
                c.outline(g, r, v, cap ? DiagramCanvas.C_BORDER : rh ? DiagramCanvas.R_BLUE : DiagramCanvas.LINE);
                String k = d.kind == null ? "" : d.kind;
                String ab = k.contains("State") ? "stm" : k.contains("Activity") ? "act" : k.contains("Internal") ? "ibd"
                    : k.contains("Block") ? "bdd" : k.contains("Sequence") ? "sd" : k.contains("Use Case") ? "uc" : k.contains("Requirement") ? "req" : "dia";
                String ti = ab + " " + d.name;
                g.setFont(fb);
                double tw = Math.min(w - 4, g.getFontMetrics().stringWidth(ti) + 18);
                Path2D p = new Path2D.Double();
                p.moveTo(x, y); p.lineTo(x + tw, y); p.lineTo(x + tw, y + 12); p.lineTo(x + tw - 7, y + 19); p.lineTo(x, y + 19); p.closePath();
                g.setColor(Color.BLACK);
                g.draw(p);
                DiagramCanvas.textL(g, DiagramCanvas.fit(g, ti, tw - 10), x + 5, y + 14, fb);
                c.hit(v, r);
                return true;
            }
            case "Part": {
                Shape r = new Rectangle2D.Double(x, y, w, h);
                Color s;
                if (cap) { capFill(c, g, r, DiagramCanvas.C_COMP_MIN, DiagramCanvas.C_COMP); s = DiagramCanvas.C_BORDER; }
                else if (rh) { g.setColor(DiagramCanvas.R_FILL); g.fill(r); s = DiagramCanvas.R_BLUE; }
                else { c.fillGrad(g, r, DiagramCanvas.BLK1, DiagramCanvas.BLK2, true); s = DiagramCanvas.BLK_S; }
                c.outline(g, r, v, s);
                g.setColor(Color.BLACK);
                List<String> st = new ArrayList<>();
                for (String n : m.stereoNames(v.ref)) if (!n.equalsIgnoreCase("PartProperty")) st.add("«" + n + "»");
                String lab = partLabel(m, e);
                boolean nested = false;
                if (v.hasKids && c.dd != null) for (DiagramData.View k : c.dd.shapes) if (k.parent == v && !k.cls.equals("Port")) { nested = true; break; }
                double ty = nested && h > 70 ? y + 14 : y + h / 2.0 - (st.size() * 12 + 13) / 2.0 + 11;
                for (String s1 : st) { DiagramCanvas.textC(g, s1, cx, ty, fs); ty += 12; }
                for (String l : DiagramCanvas.wrap(g, lab, w - 10, fb)) { DiagramCanvas.textC(g, l, cx, ty + 1, fb); ty += 13; }
                if (cap) DiagramCanvas.capIcon(g, x + 4, y + 4, false);
                c.hit(v, r);
                return true;
            }
            case "Port": {
                Shape r = new Rectangle2D.Double(x, y, w, h);
                Color s;
                if (cap) { g.setColor(Color.WHITE); g.fill(r); s = DiagramCanvas.C_BORDER; }
                else if (rh) { g.setColor(Color.WHITE); g.fill(r); s = DiagramCanvas.R_BLUE; }
                else { c.fillGrad(g, r, DiagramCanvas.BLK1, DiagramCanvas.BLK2, false); s = DiagramCanvas.BLK_S; }
                c.outline(g, r, v, s);
                // direction de flux éventuelle (« in » / « out » dans le nom du type)
                String dir = e == null ? "" : e.el.getAttribute("direction");
                if (!dir.isEmpty()) arrowIn(g, x, y, w, h, dir.equals("out"), s);
                c.hit(v, r);
                return true;
            }
            case "Pin": {
                Shape r = new Rectangle2D.Double(x, y, w, h);
                g.setColor(Color.WHITE);
                g.fill(r);
                c.outline(g, r, v, cap ? DiagramCanvas.C_FUNC_B : rh ? R_ACT_S : DiagramCanvas.LINE);
                c.hit(v, r);
                return true;
            }
            case "CallBehaviorAction": case "OpaqueAction": case "Action": case "StructuredActivityNode": {
                Shape r = new RoundRectangle2D.Double(x, y, w, h, 16, 16);
                fillAction(c, g, r, v, cap, rh);
                String lab = actionLabel(m, e);
                List<String> st = new ArrayList<>();
                for (String n : m.stereoNames(v.ref)) st.add("«" + n + "»");
                List<String> lines = DiagramCanvas.wrap(g, lab, w - (t.equals("CallBehaviorAction") ? 22 : 10), cap ? fb : ft);
                double ty = y + h / 2.0 - (st.size() * 12 + lines.size() * 13) / 2.0 + 10;
                g.setColor(Color.BLACK);
                for (String s1 : st) { DiagramCanvas.textC(g, s1, cx, ty, fs); ty += 12; }
                for (String l : lines) { DiagramCanvas.textC(g, l, cx, ty, cap ? fb : ft); ty += 13; }
                if (t.equals("CallBehaviorAction")) rake(g, x + w - 14, y + h - 13);
                c.hit(v, r);
                return true;
            }
            case "SignalAction": {
                boolean accept = t.contains("Accept");
                Path2D p = new Path2D.Double();
                double k = Math.min(14, w / 4);
                if (accept) { // pentagone concave
                    p.moveTo(x, y); p.lineTo(x + w, y); p.lineTo(x + w, y + h); p.lineTo(x, y + h); p.lineTo(x + k, y + h / 2); p.closePath();
                } else { // pentagone convexe
                    p.moveTo(x, y); p.lineTo(x + w - k, y); p.lineTo(x + w, y + h / 2); p.lineTo(x + w - k, y + h); p.lineTo(x, y + h); p.closePath();
                }
                fillAction(c, g, p, v, cap, rh);
                String lab = actionLabel(m, e);
                List<String> lines = DiagramCanvas.wrap(g, lab, w - k - 8, ft);
                double ty = y + h / 2.0 - lines.size() * 13 / 2.0 + 10;
                g.setColor(Color.BLACK);
                double tx = accept ? cx + k / 2 : cx - k / 2;
                for (String l : lines) { DiagramCanvas.textC(g, l, tx, ty, ft); ty += 13; }
                c.hit(v, p);
                return true;
            }
            case "PseudoNode": {
                double r0 = Math.min(w, h) / 2.0, cy = y + h / 2.0;
                Ellipse2D o = new Ellipse2D.Double(cx - r0, cy - r0, 2 * r0, 2 * r0);
                Color ink = cap ? Util.hex("#333333") : Color.BLACK;
                if (t.equals("InitialNode")) {
                    g.setColor(ink); g.fill(o);
                } else {
                    g.setColor(Color.WHITE); g.fill(o); g.setColor(ink); g.draw(o);
                    if (t.equals("FlowFinalNode")) {
                        double q = r0 * 0.7;
                        g.draw(new Line2D.Double(cx - q, cy - q, cx + q, cy + q));
                        g.draw(new Line2D.Double(cx + q, cy - q, cx - q, cy + q));
                    } else {
                        double q = r0 * 0.6;
                        g.fill(new Ellipse2D.Double(cx - q, cy - q, 2 * q, 2 * q));
                    }
                }
                c.hit(v, o);
                return true;
            }
            case "Bar": {
                Shape r = new Rectangle2D.Double(x, y, w, h);
                g.setColor(cap ? Util.hex("#333333") : Color.BLACK);
                g.fill(r);
                c.hit(v, new Rectangle2D.Double(x - 3, y - 3, w + 6, h + 6));
                return true;
            }
            case "Swimlane": {
                g.setColor(cap ? DiagramCanvas.C_BORDER : rh ? DiagramCanvas.R_BLUE : LANE_S);
                g.draw(new Rectangle2D.Double(x, y, w, h));
                return true;
            }
            case "SwimlaneCell": {
                Shape r = new Rectangle2D.Double(x, y, w, h);
                if (cap) { g.setColor(new Color(243, 249, 255)); g.fill(r); g.setColor(DiagramCanvas.C_BORDER); }
                else if (rh) { g.setColor(Color.WHITE); g.fill(r); g.setColor(DiagramCanvas.R_BLUE); }
                else { g.setColor(Util.hex("#fbf8ee")); g.fill(r); g.setColor(LANE_S); }
                g.draw(r);
                return true;
            }
            case "SwimlaneHeader": {
                Shape r = new Rectangle2D.Double(x, y, w, h);
                if (cap) { capFill(c, g, r, DiagramCanvas.C_COMP_MIN, DiagramCanvas.C_COMP); c.outline(g, r, v, DiagramCanvas.C_BORDER); }
                else if (rh) { g.setColor(DiagramCanvas.R_BLUE2); g.fill(r); c.outline(g, r, v, DiagramCanvas.R_BLUE); }
                else { g.setColor(LANE_H); g.fill(r); c.outline(g, r, v, LANE_S); }
                g.setColor(Color.BLACK);
                List<String> st = new ArrayList<>();
                if (!cap) for (String n : m.stereoNames(v.ref)) st.add("«" + n + "»");
                String lab = partitionLabel(m, e);
                double ty = y + h / 2.0 - (st.size() * 12 + 13) / 2.0 + 10;
                for (String s1 : st) { DiagramCanvas.textC(g, s1, cx, ty, fs); ty += 12; }
                DiagramCanvas.textC(g, DiagramCanvas.fit(g, lab, w - 6), cx, ty, fb);
                c.hit(v, r);
                return true;
            }
            default: { // nœuds objet
                Shape r = new Rectangle2D.Double(x, y, w, h);
                g.setColor(Color.WHITE);
                g.fill(r);
                c.outline(g, r, v, DiagramCanvas.LINE);
                g.setColor(Color.BLACK);
                String lab = e == null ? "" : e.name;
                Model.El ty = e == null ? null : m.byId.get(e.el.getAttribute("type"));
                if (ty != null) lab = lab + " : " + ty.name;
                if (t.equals("DataStoreNode")) DiagramCanvas.textC(g, "«datastore»", cx, y + 13, fs);
                DiagramCanvas.textC(g, DiagramCanvas.fit(g, lab, w - 6), cx, y + h / 2 + 4, ft);
                c.hit(v, r);
                return true;
            }
        }
    }

    static void fillAction(DiagramCanvas c, Graphics2D g, Shape r, DiagramData.View v, boolean cap, boolean rh) {
        if (cap) { capFill(c, g, r, DiagramCanvas.C_FUNC_MIN, DiagramCanvas.C_FUNC); c.outline(g, r, v, DiagramCanvas.C_FUNC_B); }
        else if (rh) { g.setColor(R_ACT); g.fill(r); c.outline(g, r, v, R_ACT_S); }
        else { c.fillGrad(g, r, ACT1, ACT2, true); c.outline(g, r, v, ACT_S); }
    }

    static void capFill(DiagramCanvas c, Graphics2D g, Shape r, Color top, Color bottom) {
        Rectangle2D b = r.getBounds2D();
        g.setPaint(new java.awt.GradientPaint((float) b.getX(), (float) b.getY(), top, (float) b.getX(), (float) b.getMaxY(), bottom));
        g.fill(r);
    }

    static void rake(Graphics2D g, double x, double y) {
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(1f));
        g.draw(new Line2D.Double(x + 5, y, x + 5, y + 9));
        g.draw(new Line2D.Double(x + 1, y + 4, x + 9, y + 4));
        g.draw(new Line2D.Double(x + 1, y + 4, x + 1, y + 9));
        g.draw(new Line2D.Double(x + 9, y + 4, x + 9, y + 9));
    }

    static void arrowIn(Graphics2D g, double x, double y, double w, double h, boolean out, Color s) {
        double cy = y + h / 2, a = x + 3, b = x + w - 3;
        Path2D p = new Path2D.Double();
        if (out) { p.moveTo(a, cy - 3.5); p.lineTo(b, cy); p.lineTo(a, cy + 3.5); }
        else { p.moveTo(b, cy - 3.5); p.lineTo(a, cy); p.lineTo(b, cy + 3.5); }
        g.setColor(s);
        g.draw(p);
    }

    /** « nom : Type » pour une part / propriété. */
    static String partLabel(Model m, Model.El e) {
        if (e == null) return "";
        Model.El ty = m.byId.get(e.el.getAttribute("type"));
        String n = e.name;
        String mult = multiplicity(e.el);
        if (ty == null) return n + mult;
        return (n.isEmpty() ? "" : n) + " : " + ty.name + mult;
    }

    /** Multiplicité affichée par Cameo quand elle est renseignée : « [1] », « [6] », « [0..*] ». */
    static String multiplicity(org.w3c.dom.Element p) {
        String lo = null, up = null;
        org.w3c.dom.NodeList l = p.getElementsByTagName("lowerValue"), u = p.getElementsByTagName("upperValue");
        for (int i = 0; i < l.getLength(); i++) if (l.item(i).getParentNode() == p || ((org.w3c.dom.Element) l.item(i).getParentNode()).getTagName().equals("modelExtension")) { lo = ((org.w3c.dom.Element) l.item(i)).getAttribute("value"); break; }
        for (int i = 0; i < u.getLength(); i++) if (u.item(i).getParentNode() == p || ((org.w3c.dom.Element) u.item(i).getParentNode()).getTagName().equals("modelExtension")) { up = ((org.w3c.dom.Element) u.item(i)).getAttribute("value"); break; }
        if (lo == null && up == null) return "";
        if (lo == null || lo.isEmpty()) lo = lo == null ? "1" : "0";
        if (up == null) up = "1";
        if (up.isEmpty() || up.equals("-1")) up = "*";
        return lo.equals(up) ? " [" + lo + "]" : " [" + lo + ".." + up + "]";
    }

    static String actionLabel(Model m, Model.El e) {
        if (e == null) return "";
        if (!e.name.isEmpty()) return e.name;
        String b = e.el.getAttribute("behavior");
        Model.El be = b.isEmpty() ? null : m.byId.get(b);
        if (be != null) return be.name;
        String sig = e.el.getAttribute("signal");
        Model.El se = sig.isEmpty() ? null : m.byId.get(sig);
        if (se != null) return se.name;
        // AcceptEventAction : nom du signal de l'évènement déclencheur
        org.w3c.dom.NodeList tr = e.el.getElementsByTagName("trigger");
        if (tr.getLength() > 0) {
            Model.El ev = m.byId.get(((org.w3c.dom.Element) tr.item(0)).getAttribute("event"));
            if (ev != null) {
                if (!ev.name.isEmpty()) return ev.name;
                Model.El s2 = m.byId.get(ev.el.getAttribute("signal"));
                if (s2 != null) return s2.name;
            }
        }
        return "";
    }

    static String partitionLabel(Model m, Model.El e) {
        if (e == null) return "";
        if (!e.name.isEmpty()) return e.name;
        Model.El r = m.byId.get(e.el.getAttribute("represents"));
        if (r == null) return "";
        if (r.type.equals("uml:Property")) return partLabel(m, r);
        return r.name;
    }

    /** « entry / … », « do / … », « exit / … » d'un état. */
    static List<String> stateActs(Model m, String ref) {
        List<String> out = new ArrayList<>();
        Model.El e = ref == null ? null : m.byId.get(ref);
        if (e == null) return out;
        String[][] k = {{"entry", "entry"}, {"doActivity", "do"}, {"exit", "exit"}};
        for (String[] kk : k) {
            for (org.w3c.dom.Node n = e.el.getFirstChild(); n != null; n = n.getNextSibling()) {
                if (n instanceof org.w3c.dom.Element && ((org.w3c.dom.Element) n).getTagName().equals(kk[0])) {
                    org.w3c.dom.Element x = (org.w3c.dom.Element) n;
                    String t = x.getAttribute("name");
                    if (t.isEmpty()) {
                        Model.El b = m.byId.get(x.getAttribute("behavior"));
                        t = b == null ? "" : b.name;
                    }
                    if (!t.isEmpty()) out.add(kk[1] + " / " + t);
                }
            }
        }
        return out;
    }
}
