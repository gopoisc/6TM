package sixtm;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Édition groupée des diagrammes : sélection multiple (déplacer, aligner, retirer),
 * copier / coller / dupliquer, rangement automatique, affichage des éléments liés
 * et création des tables d'exigences Cameo.
 */
final class Edits4 {
    private Edits4() {}

    static final Pattern XMI_ID = Pattern.compile("xmi:id='([^']+)'");
    static final Pattern GEOM = Pattern.compile("<geometry>([^<]*)</geometry>");
    static final Set<String> NOT_TOP = Set.of("DiagramFrame", "LifeLineLine", "Activation", "InteractionOperand", "Region",
        "SwimlaneHeader", "SwimlaneCell", "ConnectorEnd", "Port", "Pin");

    /** Diagrammes où l'on peut copier, coller et dupliquer des formes. */
    static boolean copyable(Model.Dia d) {
        return d != null && d.kind != null && d.kind.matches("(?i).*(Block Definition|Requirement Diagram|Use Case|Package Diagram|Class Diagram).*");
    }

    /** Diagrammes que l'on peut ranger automatiquement. */
    static boolean layoutable(Model.Dia d) {
        return d != null && d.kind != null && d.kind.matches("(?i).*(Block Definition|Requirement Diagram|Use Case|Package Diagram|Class Diagram|Internal Block).*");
    }

    static double bottomH(DiagramData.View v) { return Math.max(v.h, v.drawnH); }

    static DiagramData.View box(DiagramData.View v, double[] b) {
        DiagramData.View n = new DiagramData.View();
        n.vid = v.vid; n.cls = v.cls; n.ref = v.ref;
        n.x = b[0]; n.y = b[1]; n.w = b[2]; n.h = b[3];
        return n;
    }

    // ------------------------------------------------------------------ géométrie groupée

    /**
     * Applique de nouvelles boîtes à plusieurs formes à la fois. Les formes contenues
     * (ports, étiquettes…) suivent leur parent, les traits sont recalés une seule fois
     * avec la position finale des deux extrémités. route = tous les traits touchés
     * sont retracés à angles droits.
     */
    static Project.State setBoxes(Project.State st, Model.Dia d, DiagramData dd, Map<String, double[]> tops, boolean route) {
        String bin = st.bins.get(d.sid);
        Map<String, double[]> nb = new LinkedHashMap<>();
        for (Map.Entry<String, double[]> e : tops.entrySet()) {
            DiagramData.View v = dd.byVid.get(e.getKey());
            if (v == null || v.w < 0) continue;
            double[] b = e.getValue();
            nb.put(v.vid, b);
            double dx = b[0] - v.x, dy = b[1] - v.y;
            if (Math.abs(dx) < 0.01 && Math.abs(dy) < 0.01) continue;
            for (DiagramData.View k : dd.byVid.values()) {
                if (k.isLink() || k.w < 0 || tops.containsKey(k.vid) || !Edits3.under(k, v)) continue;
                nb.put(k.vid, new double[]{k.x + dx, k.y + dy, k.w, k.h});
            }
        }
        for (Map.Entry<String, double[]> e : nb.entrySet()) {
            double[] b = e.getValue();
            bin = Edits.binSetGeom(bin, e.getKey(), Edits2.g4(b[0], b[1], b[2], b[3]));
        }
        for (DiagramData.View l : dd.links) {
            boolean a = nb.containsKey(l.l1), b = nb.containsKey(l.l2);
            if (!a && !b) continue;
            DiagramData.View e1 = dd.byVid.get(l.l1), e2 = dd.byVid.get(l.l2);
            if (e1 == null || e2 == null || e1.w < 0 || e2.w < 0 || l.cls.startsWith("Seq")) continue;
            DiagramData.View n1 = a ? box(e1, nb.get(l.l1)) : e1, n2 = b ? box(e2, nb.get(l.l2)) : e2;
            double d1x = n1.x - e1.x, d1y = n1.y - e1.y, d2x = n2.x - e2.x, d2y = n2.y - e2.y;
            boolean sameSize = Math.abs(n1.w - e1.w) < 0.5 && Math.abs(n1.h - e1.h) < 0.5 && Math.abs(n2.w - e2.w) < 0.5 && Math.abs(n2.h - e2.h) < 0.5;
            int[][] pts;
            if (route && !l.l1.equals(l.l2)) {
                pts = ortho(n1, n2);
            } else if (a && b && sameSize && Math.abs(d1x - d2x) < 0.5 && Math.abs(d1y - d2y) < 0.5) {
                pts = new int[l.pts.length][];
                for (int i = 0; i < l.pts.length; i++) pts[i] = new int[]{(int) Math.round(l.pts[i][0] + d1x), (int) Math.round(l.pts[i][1] + d1y)};
            } else if (l.pts.length > 2 && a != b) {
                pts = Edits.keepBends(l.pts, a ? e1 : e2, a ? n1 : n2, a, b);
            } else {
                pts = Edits.linkGeom(n1, n2);
            }
            bin = Edits.binSetGeom(bin, l.vid, Edits.gstr(pts));
            int[] p0 = pts[0], pn = pts[pts.length - 1];
            double omx = (l.pts[0][0] + l.pts[l.pts.length - 1][0]) / 2.0, omy = (l.pts[0][1] + l.pts[l.pts.length - 1][1]) / 2.0;
            double mx = (p0[0] + pn[0]) / 2.0, my = (p0[1] + pn[1]) / 2.0;
            if (l.r1 != null && bin.contains("xmi:id='" + l.r1 + "'")) bin = Edits.binSetGeom(bin, l.r1, (p0[0] - 5) + ", " + (p0[1] - 5) + ", 10, 10");
            if (l.r2 != null && bin.contains("xmi:id='" + l.r2 + "'")) bin = Edits.binSetGeom(bin, l.r2, (pn[0] - 5) + ", " + (pn[1] - 5) + ", 10, 10");
            for (int i = 0; i < l.kids.size(); i++) {
                DiagramData.View k = l.kids.get(i);
                if (k.w < 0) continue;
                if (k.cls.equals("ConnectorEnd")) {
                    int[] p = i == 0 ? p0 : pn;
                    bin = Edits.binSetGeom(bin, k.vid, Edits2.g4(p[0] - 5, p[1] - 5, 10, 10));
                } else {
                    bin = Edits.binSetGeom(bin, k.vid, Edits2.g4(k.x + mx - omx, k.y + my - omy, k.w, k.h));
                }
            }
        }
        return st.withBin(d.sid, Edits2.fitFrame(bin));
    }

    /**
     * Tracé orthogonal « en arbre » : si les formes sont l'une au-dessus de l'autre, on part du
     * milieu du bord, on descend jusqu'à mi-hauteur de l'écart, on rejoint l'autre axe, on redescend.
     * Même chose à l'horizontale ; sinon tracé à angles droits classique.
     */
    static int[][] ortho(DiagramData.View a, DiagramData.View b) {
        double ax0 = a.x, ax1 = a.x + a.w, ay0 = a.y, ay1 = a.y + bottomH(a);
        double bx0 = b.x, bx1 = b.x + b.w, by0 = b.y, by1 = b.y + bottomH(b);
        double acx = (ax0 + ax1) / 2, acy = (ay0 + ay1) / 2, bcx = (bx0 + bx1) / 2, bcy = (by0 + by1) / 2;
        boolean vsep = ay1 + 12 <= by0 || by1 + 12 <= ay0;
        boolean hsep = ax1 + 12 <= bx0 || bx1 + 12 <= ax0;
        double ox0 = Math.max(ax0, bx0), ox1 = Math.min(ax1, bx1), oy0 = Math.max(ay0, by0), oy1 = Math.min(ay1, by1);
        boolean small = a.w < 30 || b.w < 30; // ports : on part du centre
        if (vsep && (!hsep || !small || Math.abs(bcy - acy) >= Math.abs(bcx - acx) * 0.6)) {
            boolean down = ay1 <= by0;
            double ys = down ? ay1 : ay0, ye = down ? by0 : by1;
            if (ox1 - ox0 > 16 && !small && (Math.abs(acx - bcx) < 4 || acx < ox0 || acx > ox1 || bcx < ox0 || bcx > ox1)) {
                double x = Math.abs(acx - bcx) < 4 ? acx : (ox0 + ox1) / 2;
                return new int[][]{{r(x), r(ys)}, {r(x), r(ye)}};
            }
            if (Math.abs(acx - bcx) < 2) return new int[][]{{r(acx), r(ys)}, {r(acx), r(ye)}};
            double ym = (ys + ye) / 2;
            return new int[][]{{r(acx), r(ys)}, {r(acx), r(ym)}, {r(bcx), r(ym)}, {r(bcx), r(ye)}};
        }
        if (hsep) {
            boolean right = ax1 <= bx0;
            double xs = right ? ax1 : ax0, xe = right ? bx0 : bx1;
            if (oy1 - oy0 > 16 && !small) {
                double y = (oy0 + oy1) / 2;
                return new int[][]{{r(xs), r(y)}, {r(xe), r(y)}};
            }
            if (Math.abs(acy - bcy) < 2) return new int[][]{{r(xs), r(acy)}, {r(xe), r(acy)}};
            double xm = (xs + xe) / 2;
            return new int[][]{{r(xs), r(acy)}, {r(xm), r(acy)}, {r(xm), r(bcy)}, {r(xe), r(bcy)}};
        }
        return toInt(Edits2.rectilinear(a, b));
    }

    static int r(double v) { return (int) Math.round(v); }

    static int[][] toInt(double[][] p) {
        int[][] r = new int[p.length][];
        for (int i = 0; i < p.length; i++) r[i] = new int[]{(int) Math.round(p[i][0]), (int) Math.round(p[i][1])};
        return r;
    }

    /** Formes de premier niveau parmi une sélection (on ignore celles contenues dans une autre forme sélectionnée). */
    static List<DiagramData.View> topsOf(DiagramData dd, Collection<String> vids) {
        List<DiagramData.View> all = new ArrayList<>();
        for (String v : vids) {
            DiagramData.View x = dd.byVid.get(v);
            if (x != null && x.isShape()) all.add(x);
        }
        List<DiagramData.View> out = new ArrayList<>();
        for (DiagramData.View v : all) {
            boolean inner = false;
            for (DiagramData.View o : all) if (o != v && Edits3.under(v, o)) inner = true;
            if (!inner) out.add(v);
        }
        return out;
    }

    /** Déplacement d'un groupe de formes. */
    static Project.State moveMany(Project.State st, Model.Dia d, DiagramData dd, Collection<String> vids, double dx, double dy) {
        Map<String, double[]> m = new LinkedHashMap<>();
        for (DiagramData.View v : topsOf(dd, vids)) m.put(v.vid, new double[]{v.x + dx, v.y + dy, v.w, v.h});
        if (m.isEmpty()) throw new Edits.EditError("Rien à déplacer.");
        return setBoxes(st, d, dd, m, false);
    }

    // ------------------------------------------------------------------ alignement

    static final String[][] ALIGN = {
        {"left", "Aligner à gauche"}, {"hcenter", "Centrer horizontalement"}, {"right", "Aligner à droite"},
        {"top", "Aligner en haut"}, {"vmiddle", "Centrer verticalement"}, {"bottom", "Aligner en bas"},
        {"distH", "Répartir horizontalement"}, {"distV", "Répartir verticalement"},
        {"sameW", "Même largeur"}, {"sameH", "Même hauteur"}, {"grid", "Caler sur la grille"}};

    static Map<String, double[]> align(DiagramData dd, Collection<String> vids, String mode, int grid) {
        List<DiagramData.View> vs = topsOf(dd, vids);
        Map<String, double[]> out = new LinkedHashMap<>();
        if (vs.isEmpty()) return out;
        double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9;
        for (DiagramData.View v : vs) {
            minX = Math.min(minX, v.x); minY = Math.min(minY, v.y);
            maxX = Math.max(maxX, v.x + v.w); maxY = Math.max(maxY, v.y + bottomH(v));
        }
        DiagramData.View first = vs.get(0);
        switch (mode) {
            case "distH":
            case "distV": {
                boolean h = mode.equals("distH");
                List<DiagramData.View> s = new ArrayList<>(vs);
                s.sort(Comparator.comparingDouble(v -> h ? v.x + v.w / 2 : v.y + bottomH(v) / 2));
                double total = 0;
                for (DiagramData.View v : s) total += h ? v.w : bottomH(v);
                double span = h ? maxX - minX : maxY - minY;
                double gap = s.size() > 1 ? (span - total) / (s.size() - 1) : 0;
                if (gap < 10) gap = 30; // pas assez de place : on écarte
                double p = h ? s.get(0).x : s.get(0).y;
                for (DiagramData.View v : s) {
                    out.put(v.vid, h ? new double[]{p, v.y, v.w, v.h} : new double[]{v.x, p, v.w, v.h});
                    p += (h ? v.w : bottomH(v)) + gap;
                }
                return out;
            }
            default:
        }
        for (DiagramData.View v : vs) {
            double x = v.x, y = v.y, w = v.w, hh = v.h, bh = bottomH(v);
            switch (mode) {
                case "left": x = minX; break;
                case "right": x = maxX - w; break;
                case "hcenter": x = (minX + maxX) / 2 - w / 2; break;
                case "top": y = minY; break;
                case "bottom": y = maxY - bh; break;
                case "vmiddle": y = (minY + maxY) / 2 - bh / 2; break;
                case "sameW": w = first.w; break;
                case "sameH": hh = first.h; break;
                case "grid": x = Math.round(x / grid) * (double) grid; y = Math.round(y / grid) * (double) grid; break;
                default:
            }
            out.put(v.vid, new double[]{x, y, w, hh});
        }
        return out;
    }

    // ------------------------------------------------------------------ retrait groupé

    static Project.State removeMany(Project.State st, Model m, Model.Dia d, Collection<String> vids) {
        List<String> links = new ArrayList<>(), shapes = new ArrayList<>();
        DiagramData dd0 = parse(st, d);
        for (String v : vids) {
            DiagramData.View x = dd0.byVid.get(v);
            if (x == null || "DiagramFrame".equals(x.cls)) continue;
            (x.isLink() ? links : shapes).add(v);
        }
        int n = 0;
        for (String v : links) {
            DiagramData dd = parse(st, d);
            DiagramData.View x = dd.byVid.get(v);
            if (x == null) continue;
            st = Edits.removeLink(st, m, d, x);
            n++;
        }
        for (String v : shapes) {
            DiagramData dd = parse(st, d);
            DiagramData.View x = dd.byVid.get(v);
            if (x == null) continue;
            st = removeDeep(st, m, d, dd, x);
            n++;
        }
        if (n == 0) throw new Edits.EditError("Rien à retirer.");
        return st;
    }

    static DiagramData parse(Project.State st, Model.Dia d) {
        try {
            return new DiagramData(st.bins.get(d.sid));
        } catch (Exception e) {
            throw new Edits.EditError("Diagramme illisible.");
        }
    }

    /** Retire une forme du diagramme avec tout ce qu'elle contient (ports, broches, étiquettes) et les traits qui s'y rattachent. */
    static Project.State removeDeep(Project.State st, Model m, Model.Dia d, DiagramData dd, DiagramData.View v) {
        if (!v.hasKids) return Edits.removeView(st, m, d, dd, v);
        String bin = st.bins.get(d.sid);
        Set<String> inside = new HashSet<>();
        List<String> refs = new ArrayList<>();
        inside.add(v.vid);
        refs.add(v.ref);
        for (DiagramData.View k : dd.byVid.values()) if (Edits3.under(k, v)) { inside.add(k.vid); refs.add(k.ref); }
        for (DiagramData.View l : dd.links) {
            if (inside.contains(l.vid)) continue;
            if (!inside.contains(l.l1) && !inside.contains(l.l2)) continue;
            if (!bin.contains("xmi:id='" + l.vid + "'")) continue;
            int[] sp = Edits.spanOf(bin, Edits.findStart(bin, l.vid));
            bin = Edits.cut(bin, sp[0], sp[1]);
            refs.add(l.ref);
            Model.Rel r = m.relById.get(l.ref);
            if (r != null && r.ends != null) refs.addAll(r.ends);
        }
        int[] sp = Edits.spanOf(bin, Edits.findStart(bin, v.vid));
        bin = Edits.cut(bin, sp[0], sp[1]);
        return new Project.State(Edits.removeUsed(st.text, d.id, stillFilter(bin, refs)), st.bins).withBin(d.sid, Edits2.fitFrame(bin));
    }

    static List<String> stillFilter(String bin, List<String> ids) {
        Set<String> still = new HashSet<>();
        Matcher mm = Pattern.compile("<elementID xmi:idref='([^']+)'").matcher(bin);
        while (mm.find()) still.add(mm.group(1));
        List<String> out = new ArrayList<>();
        for (String s : ids) if (s != null && !still.contains(s)) out.add(s);
        return out;
    }

    // ------------------------------------------------------------------ presse-papiers

    static final class Clip {
        String project;
        String diaId;
        final List<Item> items = new ArrayList<>();
        double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9;
    }

    static final class Item {
        String ref, xml;
        double x, y, w, h;
    }

    static Clip copy(Project.State st, Model m, Model.Dia d, DiagramData dd, Collection<String> vids, String projectKey) {
        Clip c = new Clip();
        c.project = projectKey;
        c.diaId = d.id;
        String bin = st.bins.get(d.sid);
        for (DiagramData.View v : topsOf(dd, vids)) {
            if (v.ref == null || !m.byId.containsKey(v.ref) || NOT_TOP.contains(v.cls)) continue;
            Item it = new Item();
            it.ref = v.ref;
            int[] sp = Edits.spanOf(bin, Edits.findStart(bin, v.vid));
            it.xml = bin.substring(sp[0], sp[1]);
            it.x = v.x; it.y = v.y; it.w = v.w; it.h = bottomH(v);
            c.items.add(it);
            c.minX = Math.min(c.minX, v.x); c.minY = Math.min(c.minY, v.y);
            c.maxX = Math.max(c.maxX, v.x + v.w); c.maxY = Math.max(c.maxY, v.y + it.h);
        }
        return c;
    }

    /**
     * Colle le presse-papiers sur le diagramme d, décalé de (dx, dy). Un élément absent du
     * diagramme y est simplement affiché ; un élément déjà présent (ou si dup) est dupliqué
     * dans le modèle. Les vues créées sont ajoutées à outVids.
     */
    static Project.State paste(Project.State st, Model m, Model.Dia d, DiagramData dd, Clip c, double dx, double dy, boolean dup, List<String> outVids, int[] stats) {
        String text = st.text;
        String bin = st.bins.get(d.sid);
        Set<String> used = new LinkedHashSet<>();
        Set<String> placedRefs = new HashSet<>();
        for (Item it : c.items) {
            if (!m.byId.containsKey(it.ref)) continue;
            boolean copyEl = dup || dd.views.containsKey(it.ref) || placedRefs.contains(it.ref);
            Map<String, String> map = new HashMap<>();
            if (copyEl) {
                Object[] r = duplicateElement(text, m, it.ref);
                text = (String) r[0];
                @SuppressWarnings("unchecked") Map<String, String> em = (Map<String, String>) r[1];
                map.putAll(em);
                stats[1]++;
            } else {
                stats[0]++;
            }
            placedRefs.add(it.ref);
            String xml = it.xml;
            Matcher mm = XMI_ID.matcher(xml);
            List<String> vids = new ArrayList<>();
            while (mm.find()) vids.add(mm.group(1));
            for (String v : vids) {
                String nv = Edits.newId(bin + text.length() + v);
                map.put(v, nv);
            }
            xml = remap(xml, map);
            xml = shiftGeom(xml, dx, dy);
            bin = Edits.binAddRoot(bin, xml);
            Matcher er = Pattern.compile("<elementID xmi:idref='([^']+)'").matcher(xml);
            while (er.find()) used.add(er.group(1));
            Matcher top = XMI_ID.matcher(xml);
            if (top.find()) outVids.add(top.group(1));
        }
        text = Edits.addUsed(text, d.id, used);
        Project.State ns = new Project.State(text, st.bins).withBin(d.sid, bin);
        // traits entre les éléments collés (affichage simple)
        Set<String> refsHere = new HashSet<>();
        for (Item it : c.items) refsHere.add(it.ref);
        DiagramData nd = parse(ns, d);
        List<Model.Rel> rels = new ArrayList<>();
        for (Model.Rel r : Edits.missingRels(m, nd.views, Edits.drawnRels(nd), null))
            if (refsHere.contains(r.f()) && refsHere.contains(r.t()) && !dd.views.containsKey(r.f()) && !dd.views.containsKey(r.t())) rels.add(r);
        if (!rels.isEmpty()) ns = Edits.addPaths(ns, m, d, nd.views, rels);
        return ns;
    }

    static String remap(String s, Map<String, String> map) {
        if (map.isEmpty()) return s;
        StringBuilder alt = new StringBuilder();
        List<String> keys = new ArrayList<>(map.keySet());
        keys.sort((a, b) -> b.length() - a.length());
        for (String k : keys) alt.append(alt.length() == 0 ? "" : "|").append(Pattern.quote(k));
        Matcher mm = Pattern.compile(alt.toString()).matcher(s);
        StringBuilder out = new StringBuilder();
        while (mm.find()) mm.appendReplacement(out, Matcher.quoteReplacement(map.get(mm.group())));
        mm.appendTail(out);
        return out.toString();
    }

    static String shiftGeom(String xml, double dx, double dy) {
        Matcher mm = GEOM.matcher(xml);
        StringBuilder out = new StringBuilder();
        while (mm.find()) {
            String g = mm.group(1).trim();
            String ng;
            if (g.contains(";")) {
                StringBuilder b = new StringBuilder();
                for (String p : g.split(";")) {
                    p = p.trim();
                    if (p.isEmpty()) continue;
                    String[] xy = p.split(",");
                    b.append(Math.round(Double.parseDouble(xy[0].trim()) + dx)).append(", ").append(Math.round(Double.parseDouble(xy[1].trim()) + dy)).append("; ");
                }
                ng = b.toString();
            } else {
                String[] a = g.split(",");
                if (a.length < 4) { mm.appendReplacement(out, Matcher.quoteReplacement(mm.group())); continue; }
                ng = Edits2.g4(Double.parseDouble(a[0].trim()) + dx, Double.parseDouble(a[1].trim()) + dy, Double.parseDouble(a[2].trim()), Double.parseDouble(a[3].trim()));
            }
            mm.appendReplacement(out, Matcher.quoteReplacement("<geometry>" + ng + "</geometry>"));
        }
        mm.appendTail(out);
        return out.toString();
    }

    /** Copie un élément du modèle (avec son contenu et ses stéréotypes) juste après l'original. Renvoie {texte, ancienId→nouvelId}. */
    static Object[] duplicateElement(String text, Model m, String id) {
        Model.El el = m.byId.get(id);
        if (el == null) throw new Edits.EditError("Élément introuvable.");
        if (!Set.of("uml:Class", "uml:Actor", "uml:UseCase", "uml:Package", "uml:Comment", "uml:Interface", "uml:Signal", "uml:DataType", "uml:Enumeration").contains(el.type))
            throw new Edits.EditError("Ce type d'élément (« " + el.type.replace("uml:", "") + " ») ne se duplique pas ici.");
        int s = Edits.findStart(text, id);
        int[] sp = Edits.spanOf(text, s);
        String frag = text.substring(sp[0], sp[1]);
        frag = stripBlocks(frag, "xmi:Extension");
        frag = stripBlocks(frag, "ownedDiagram");
        frag = stripAssocEnds(frag);
        Map<String, String> map = new LinkedHashMap<>();
        Matcher mm = XMI_ID.matcher(frag);
        while (mm.find()) map.put(mm.group(1), Edits.newId(text + map.size()));
        frag = remap(frag, map);
        if (!el.name.isEmpty()) frag = Edits.setAttr(frag, 0, "name", el.name + " (copie)");
        String indent = Edits.lineIndent(text, sp[0]);
        text = text.substring(0, sp[1]) + "\n" + indent + frag + text.substring(sp[1]);
        // applications de stéréotypes
        StringBuilder apps = new StringBuilder();
        for (Map.Entry<String, String> e : map.entrySet()) {
            for (int[] p : Edits.appsFor(text, e.getKey(), null)) {
                int[] asp = Edits.spanOf(text, p[0]);
                String a = text.substring(asp[0], asp[1]);
                Map<String, String> am = new HashMap<>(map);
                Matcher ai = XMI_ID.matcher(a);
                while (ai.find()) am.put(ai.group(1), Edits.newId(text + apps.length() + ai.group(1)));
                a = remap(a, am);
                Edits.Tag t = Edits.parseTag(a, 0);
                if (t.name.endsWith(":Requirement")) {
                    for (String[] at : t.attrs) if (at[0].equals("Id") && !at[1].isEmpty()) a = Edits.setAttr(a, 0, "Id", nextRid(m, at[1].replace("&amp;", "&").replace("&apos;", "'").replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">")));
                }
                apps.append(a).append("\n");
            }
        }
        if (apps.length() > 0) for (String a : apps.toString().split("\n")) if (!a.isBlank()) text = Edits.addRoot(text, a);
        Edits.lastNew = map.getOrDefault(id, null);
        return new Object[]{text, map};
    }

    static String stripBlocks(String frag, String tag) {
        for (int guard = 0; guard < 500; guard++) {
            int i = frag.indexOf("<" + tag, 1);
            if (i < 0) return frag;
            int[] sp = Edits.spanOf(frag, i);
            frag = Edits.cut(frag, sp[0], sp[1]);
        }
        return frag;
    }

    /** Retire les propriétés qui sont des bouts d'association (parts) : l'association n'est pas copiée. */
    static String stripAssocEnds(String frag) {
        Pattern p = Pattern.compile("<ownedAttribute\\b[^>]*\\bassociation='");
        for (int guard = 0; guard < 500; guard++) {
            Matcher mm = p.matcher(frag);
            if (!mm.find()) return frag;
            int[] sp = Edits.spanOf(frag, mm.start());
            frag = Edits.cut(frag, sp[0], sp[1]);
        }
        return frag;
    }

    static String nextRid(Model m, String rid) {
        Matcher mm = Pattern.compile("^(.*?)(\\d+)$").matcher(rid);
        if (!mm.find()) return rid + "-copie";
        String pre = mm.group(1);
        int width = mm.group(2).length(), max = 0;
        for (Model.Req r : m.reqs) {
            if (r.rid == null || !r.rid.startsWith(pre)) continue;
            String rest = r.rid.substring(pre.length());
            if (rest.matches("\\d+")) max = Math.max(max, Integer.parseInt(rest));
        }
        return pre + String.format("%0" + width + "d", max + 1);
    }

    // ------------------------------------------------------------------ rangement automatique

    static boolean topLevel(DiagramData.View v, Model m) {
        if (!v.isShape() || v.w <= 0 || NOT_TOP.contains(v.cls)) return false;
        if (v.parent != null && !"DiagramFrame".equals(v.parent.cls)) return false;
        return v.ref != null && m.byId.containsKey(v.ref) || "Note".equals(v.cls) || "TextArea".equals(v.cls);
    }

    static DiagramData.View topOf(DiagramData.View v, Set<DiagramData.View> tops) {
        for (DiagramData.View p = v; p != null; p = p.parent) if (tops.contains(p)) return p;
        return null;
    }

    /** Range les formes de premier niveau en couches (les éléments « généraux » en haut), sans chevauchement. */
    static Map<String, double[]> layout(Model m, Model.Dia d, DiagramData dd) {
        List<DiagramData.View> nodes = new ArrayList<>();
        for (DiagramData.View v : dd.shapes) if (topLevel(v, m)) nodes.add(v);
        Map<String, double[]> out = new LinkedHashMap<>();
        if (nodes.size() < 2) return out;
        Set<DiagramData.View> tops = new HashSet<>(nodes);
        Map<DiagramData.View, Integer> idx = new HashMap<>();
        for (int i = 0; i < nodes.size(); i++) idx.put(nodes.get(i), i);
        int n = nodes.size();
        List<Set<Integer>> up = new ArrayList<>(), down = new ArrayList<>(), nb = new ArrayList<>();
        for (int i = 0; i < n; i++) { up.add(new LinkedHashSet<>()); down.add(new LinkedHashSet<>()); nb.add(new LinkedHashSet<>()); }
        boolean uc = d.kind.contains("Use Case");
        for (DiagramData.View l : dd.links) {
            DiagramData.View a = dd.byVid.get(l.l1), b = dd.byVid.get(l.l2);
            if (a == null || b == null) continue;
            a = topOf(a, tops); b = topOf(b, tops);
            if (a == null || b == null || a == b) continue;
            Model.Rel r = m.relById.get(l.ref);
            // a (premier bout) / b (second bout) : on cherche qui va au-dessus
            DiagramData.View hi = b, lo = a;
            if (r != null && r.f() != null && r.t() != null) {
                String kind = r.kind;
                boolean srcAbove = Set.of("Include", "Extend", "Association", "Containment", "Usage").contains(kind);
                String hiRef = srcAbove ? r.f() : r.t();
                DiagramData.View top1 = refTop(dd, hiRef, tops), top2 = refTop(dd, srcAbove ? r.t() : r.f(), tops);
                if (top1 != null && top2 != null && top1 != top2) { hi = top1; lo = top2; }
            }
            int h = idx.get(hi), lw = idx.get(lo);
            down.get(h).add(lw);
            up.get(lw).add(h);
            nb.get(h).add(lw);
            nb.get(lw).add(h);
        }
        double x0 = 1e9, y0 = 1e9;
        for (DiagramData.View v : nodes) { x0 = Math.min(x0, v.x); y0 = Math.min(y0, v.y); }
        if (uc) return layoutUc(m, dd, nodes, tops, nb, x0, y0);
        if (d.kind.contains("Internal Block")) return layoutIbd(m, dd, nodes, nb, x0, y0);
        // couches : plus long chemin depuis les sommets, cycles ignorés
        int[] rank = new int[n];
        int[] state = new int[n];
        for (int i = 0; i < n; i++) if (up.get(i).isEmpty()) dfsRank(i, 0, down, rank, state, new HashSet<>());
        for (int i = 0; i < n; i++) if (state[i] == 0) dfsRank(i, 0, down, rank, state, new HashSet<>());
        List<Integer> isolated = new ArrayList<>();
        int maxRank = 0;
        for (int i = 0; i < n; i++) {
            if (nb.get(i).isEmpty()) isolated.add(i);
            else maxRank = Math.max(maxRank, rank[i]);
        }
        List<List<Integer>> layers = new ArrayList<>();
        for (int r = 0; r <= maxRank; r++) layers.add(new ArrayList<>());
        for (int i = 0; i < n; i++) if (!nb.get(i).isEmpty()) layers.get(rank[i]).add(i);
        layers.removeIf(List::isEmpty);
        // ordre initial : position actuelle
        for (List<Integer> L : layers) L.sort(Comparator.comparingDouble(i -> nodes.get(i).x));
        // balayages barycentriques
        double[] pos = new double[n];
        for (int pass = 0; pass < 6; pass++) {
            for (List<Integer> L : layers) for (int k = 0; k < L.size(); k++) pos[L.get(k)] = k;
            boolean downward = pass % 2 == 0;
            for (int li = downward ? 1 : layers.size() - 2; downward ? li < layers.size() : li >= 0; li += downward ? 1 : -1) {
                List<Integer> L = layers.get(li);
                Map<Integer, Double> bc = new HashMap<>();
                for (int i : L) {
                    Set<Integer> ref = downward ? up.get(i) : down.get(i);
                    double s = 0; int c = 0;
                    for (int j : ref) { s += pos[j]; c++; }
                    bc.put(i, c == 0 ? pos[i] : s / c);
                }
                L.sort(Comparator.comparingDouble(bc::get));
                for (int k = 0; k < L.size(); k++) pos[L.get(k)] = k;
            }
        }
        double gapX = 50, gapY = 80;
        // couches trop larges : on les replie sur plusieurs rangées
        List<List<Integer>> rows = new ArrayList<>();
        for (List<Integer> L : layers) {
            List<Integer> cur = new ArrayList<>();
            double w = 0;
            for (int i : L) {
                double vw = nodes.get(i).w;
                if (!cur.isEmpty() && w + vw > 1500) { rows.add(cur); cur = new ArrayList<>(); w = 0; }
                cur.add(i);
                w += vw + gapX;
            }
            if (!cur.isEmpty()) rows.add(cur);
        }
        // éléments sans lien : rangée(s) en bas
        List<Integer> cur = new ArrayList<>();
        double cw = 0;
        isolated.sort(Comparator.comparingDouble((Integer i) -> nodes.get(i).y).thenComparingDouble(i -> nodes.get(i).x));
        for (int i : isolated) {
            double vw = nodes.get(i).w;
            if (!cur.isEmpty() && cw + vw > 1500) { rows.add(cur); cur = new ArrayList<>(); cw = 0; }
            cur.add(i);
            cw += vw + gapX;
        }
        if (!cur.isEmpty()) rows.add(cur);
        double maxW = 0;
        for (List<Integer> R : rows) maxW = Math.max(maxW, rowWidth(nodes, R, gapX));
        double[] cx = new double[n];
        double y = y0;
        double[] rowY = new double[rows.size()];
        for (int ri = 0; ri < rows.size(); ri++) {
            List<Integer> R = rows.get(ri);
            double w = rowWidth(nodes, R, gapX);
            double x = x0 + (maxW - w) / 2;
            double hmax = 0;
            for (int i : R) {
                DiagramData.View v = nodes.get(i);
                cx[i] = x + v.w / 2;
                x += v.w + gapX;
                hmax = Math.max(hmax, bottomH(v));
            }
            rowY[ri] = y;
            y += hmax + gapY;
        }
        // rapprochement des enfants sous leurs parents (une passe, ordre conservé)
        for (int ri = 1; ri < rows.size(); ri++) {
            List<Integer> R = rows.get(ri);
            double[] want = new double[R.size()];
            for (int k = 0; k < R.size(); k++) {
                int i = R.get(k);
                double s = 0; int c = 0;
                for (int j : up.get(i)) { s += cx[j]; c++; }
                want[k] = c == 0 ? cx[i] : s / c;
            }
            // gauche → droite sans chevauchement
            double lastRight = -1e9;
            for (int k = 0; k < R.size(); k++) {
                DiagramData.View v = nodes.get(R.get(k));
                double c = Math.max(want[k], lastRight + gapX + v.w / 2);
                cx[R.get(k)] = c;
                lastRight = c + v.w / 2;
            }
            // recentrage si on a dérivé à droite
            double minL = 1e9;
            for (int i : R) minL = Math.min(minL, cx[i] - nodes.get(i).w / 2);
            if (minL < x0 - 200) for (int i : R) cx[i] += x0 - minL;
        }
        for (int ri = 0; ri < rows.size(); ri++) {
            for (int i : rows.get(ri)) {
                DiagramData.View v = nodes.get(i);
                out.put(v.vid, new double[]{Math.round(cx[i] - v.w / 2), Math.round(rowY[ri]), v.w, v.h});
            }
        }
        // on garde le coin haut-gauche d'origine
        double mx = 1e9;
        for (double[] b : out.values()) mx = Math.min(mx, b[0]);
        for (double[] b : out.values()) b[0] += x0 - mx;
        return out;
    }

    static DiagramData.View refTop(DiagramData dd, String ref, Set<DiagramData.View> tops) {
        DiagramData.View v = dd.views.get(ref);
        if (v == null) {
            for (DiagramData.View x : dd.byVid.values()) if (ref.equals(x.ref) && x.isShape()) { v = x; break; }
        }
        return v == null ? null : topOf(v, tops);
    }

    static void dfsRank(int i, int r, List<Set<Integer>> down, int[] rank, int[] state, Set<Integer> path) {
        if (state[i] != 0 && rank[i] >= r) return;
        if (path.contains(i)) return;
        rank[i] = Math.max(rank[i], r);
        state[i] = 1;
        path.add(i);
        for (int j : down.get(i)) dfsRank(j, rank[i] + 1, down, rank, state, path);
        path.remove(i);
    }

    static double rowWidth(List<DiagramData.View> nodes, List<Integer> R, double gap) {
        double w = 0;
        for (int i : R) w += nodes.get(i).w;
        return w + gap * Math.max(0, R.size() - 1);
    }

    /** Cas d'utilisation : le sujet et les cas au centre, acteurs et systèmes externes en colonnes à gauche (et à droite s'ils sont nombreux). */
    static Map<String, double[]> layoutUc(Model m, DiagramData dd, List<DiagramData.View> nodes, Set<DiagramData.View> tops, List<Set<Integer>> nb, double x0, double y0) {
        List<Integer> sides = new ArrayList<>(), mid = new ArrayList<>();
        for (int i = 0; i < nodes.size(); i++) {
            DiagramData.View v = nodes.get(i);
            Model.El e = v.ref == null ? null : m.byId.get(v.ref);
            boolean center = v.hasKids || e != null && (e.type.equals("uml:UseCase") || e.type.equals("uml:Package")) || "UseCase".equals(v.cls);
            (center ? mid : sides).add(i);
        }
        Map<String, double[]> out = new LinkedHashMap<>();
        mid.sort(Comparator.comparingDouble((Integer i) -> nodes.get(i).y).thenComparingDouble(i -> nodes.get(i).x));
        double sideW = 0;
        for (int i : sides) sideW = Math.max(sideW, nodes.get(i).w);
        boolean twoSides = sides.size() > 4;
        double midX = x0 + (sides.isEmpty() ? 0 : sideW + 150);
        int cols = mid.size() > 6 ? 2 : 1;
        double colW = 0;
        for (int i : mid) colW = Math.max(colW, nodes.get(i).w);
        double[] colY = new double[cols];
        for (int c = 0; c < cols; c++) colY[c] = y0;
        Map<DiagramData.View, double[]> shift = new HashMap<>();
        for (int i : mid) {
            DiagramData.View v = nodes.get(i);
            int c = cols == 1 ? 0 : (colY[0] <= colY[1] ? 0 : 1);
            double x = Math.round(midX + c * (colW + 60) + (colW - v.w) / 2), y = Math.round(colY[c]);
            out.put(v.vid, new double[]{x, y, v.w, v.h});
            shift.put(v, new double[]{x - v.x, y - v.y});
            colY[c] += bottomH(v) + 40;
        }
        double midRight = midX + cols * colW + (cols - 1) * 60;
        // hauteur souhaitée d'un acteur : la moyenne des cas qu'il touche (à leur nouvelle place)
        Map<Integer, Double> want = new HashMap<>();
        for (int i : sides) {
            DiagramData.View sv = nodes.get(i);
            double sum = 0; int c = 0;
            for (DiagramData.View l : dd.links) {
                DiagramData.View e1 = dd.byVid.get(l.l1), e2 = dd.byVid.get(l.l2);
                if (e1 == null || e2 == null) continue;
                DiagramData.View t1 = topOf(e1, tops), t2 = topOf(e2, tops);
                DiagramData.View other = t1 == sv ? e2 : t2 == sv ? e1 : null;
                DiagramData.View ot = t1 == sv ? t2 : t1;
                if (other == null || ot == null || !shift.containsKey(ot)) continue;
                sum += other.y + bottomH(other) / 2 + shift.get(ot)[1];
                c++;
            }
            want.put(i, c == 0 ? sv.y : sum / c);
        }
        List<Integer> left = new ArrayList<>(), right = new ArrayList<>();
        List<Integer> sorted = new ArrayList<>(sides);
        sorted.sort(Comparator.comparingDouble(want::get));
        for (int j = 0; j < sorted.size(); j++) (twoSides && j % 2 == 1 ? right : left).add(sorted.get(j));
        for (List<Integer> side : List.of(left, right)) {
            double last = -1e9;
            for (int i : side) {
                DiagramData.View v = nodes.get(i);
                double y = Math.max(want.get(i) - bottomH(v) / 2, last + 40);
                y = Math.max(y, y0);
                double x = side == left ? x0 + (sideW - v.w) / 2 : midRight + 150 + (sideW - v.w) / 2;
                out.put(v.vid, new double[]{Math.round(x), Math.round(y), v.w, v.h});
                last = y + bottomH(v);
            }
        }
        return out;
    }

    /** Bloc interne : le composant le plus connecté au centre, ses voisins autour ; les ports passent du côté de leur partenaire. */
    static Map<String, double[]> layoutIbd(Model m, DiagramData dd, List<DiagramData.View> nodes, List<Set<Integer>> nb, double x0, double y0) {
        int n = nodes.size();
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) order.add(i);
        order.sort((a, b) -> nb.get(b).size() - nb.get(a).size());
        // parcours en largeur depuis le plus connecté
        List<Integer> seq = new ArrayList<>();
        Set<Integer> seen = new HashSet<>();
        for (int start : order) {
            if (seen.contains(start)) continue;
            java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>();
            q.add(start);
            seen.add(start);
            while (!q.isEmpty()) {
                int i = q.poll();
                seq.add(i);
                List<Integer> ns = new ArrayList<>(nb.get(i));
                ns.sort((a, b) -> nb.get(b).size() - nb.get(a).size());
                for (int j : ns) if (seen.add(j)) q.add(j);
            }
        }
        int[][] slots = {{1, 1}, {0, 1}, {2, 1}, {1, 0}, {1, 2}, {0, 0}, {2, 0}, {0, 2}, {2, 2}, {3, 1}, {3, 0}, {3, 2}, {4, 1}, {4, 0}, {4, 2}};
        double cw = 0, ch = 0;
        for (DiagramData.View v : nodes) { cw = Math.max(cw, v.w); ch = Math.max(ch, bottomH(v)); }
        cw += 220; ch += 120;
        Map<String, double[]> out = new LinkedHashMap<>();
        Map<DiagramData.View, double[]> nbx = new HashMap<>();
        for (int k = 0; k < seq.size(); k++) {
            DiagramData.View v = nodes.get(seq.get(k));
            int col, row;
            if (k < slots.length) { col = slots[k][0]; row = slots[k][1]; }
            else { col = 5 + (k - slots.length) / 3; row = (k - slots.length) % 3; }
            double cx = x0 + col * cw + cw / 2, cy = y0 + row * ch + ch / 2;
            double[] b = {Math.round(cx - v.w / 2), Math.round(cy - bottomH(v) / 2), v.w, v.h};
            out.put(v.vid, b);
            nbx.put(v, b);
        }
        // ports : du côté du partenaire, répartis régulièrement
        Set<DiagramData.View> tops = new HashSet<>(nodes);
        Map<String, double[]> ports = new LinkedHashMap<>();
        for (DiagramData.View p : nodes) {
            double[] pb = nbx.get(p);
            Map<String, List<Object[]>> side = new LinkedHashMap<>();
            for (DiagramData.View k : dd.byVid.values()) {
                if (k.parent != p || !"Port".equals(k.cls) || k.w <= 0) continue;
                double sx = 0, sy = 0; int c = 0;
                for (DiagramData.View l : dd.links) {
                    String other = k.vid.equals(l.l1) ? l.l2 : k.vid.equals(l.l2) ? l.l1 : null;
                    if (other == null || dd.byVid.get(other) == null) continue;
                    DiagramData.View ot = topOf(dd.byVid.get(other), tops);
                    if (ot == null || ot == p || !nbx.containsKey(ot)) continue;
                    double[] ob = nbx.get(ot);
                    sx += ob[0] + ob[2] / 2; sy += ob[1] + ob[3] / 2; c++;
                }
                if (c == 0) continue;
                double dx = sx / c - (pb[0] + pb[2] / 2), dy = sy / c - (pb[1] + pb[3] / 2);
                String sd = Math.abs(dx) * pb[3] >= Math.abs(dy) * pb[2] ? (dx >= 0 ? "R" : "L") : (dy >= 0 ? "B" : "T");
                side.computeIfAbsent(sd, z -> new ArrayList<>()).add(new Object[]{k, sd.equals("R") || sd.equals("L") ? sy / c : sx / c});
            }
            for (Map.Entry<String, List<Object[]>> e : side.entrySet()) {
                List<Object[]> L = e.getValue();
                L.sort(Comparator.comparingDouble(o -> (Double) o[1]));
                String sd = e.getKey();
                for (int i = 0; i < L.size(); i++) {
                    DiagramData.View k = (DiagramData.View) L.get(i)[0];
                    double t = (i + 1.0) / (L.size() + 1.0);
                    double x, y;
                    switch (sd) {
                        case "R": x = pb[0] + pb[2] - k.w / 2; y = pb[1] + t * pb[3] - k.h / 2; break;
                        case "L": x = pb[0] - k.w / 2; y = pb[1] + t * pb[3] - k.h / 2; break;
                        case "T": x = pb[0] + t * pb[2] - k.w / 2; y = pb[1] - k.h / 2; break;
                        default: x = pb[0] + t * pb[2] - k.w / 2; y = pb[1] + pb[3] - k.h / 2;
                    }
                    ports.put(k.vid, new double[]{Math.round(x), Math.round(y), k.w, k.h});
                    for (DiagramData.View lb : dd.byVid.values()) {
                        if (lb.parent != k || lb.w <= 0) continue;
                        double lx, ly;
                        switch (sd) {
                            case "R": lx = x + k.w + 3; ly = y - lb.h - 1; break;
                            case "L": lx = x - lb.w - 3; ly = y - lb.h - 1; break;
                            case "T": lx = x + k.w + 3; ly = y - lb.h - 2; break;
                            default: lx = x + k.w + 3; ly = y + k.h + 2;
                        }
                        ports.put(lb.vid, new double[]{Math.round(lx), Math.round(ly), lb.w, lb.h});
                    }
                }
            }
        }
        out.putAll(ports);
        return out;
    }

    // ------------------------------------------------------------------ éléments liés

    static final class Related {
        final String id, group;
        final boolean above;
        Related(String id, String group, boolean above) { this.id = id; this.group = group; this.above = above; }
    }

    /** Éléments reliés à ref qui ne sont pas encore sur le diagramme. */
    static List<Related> related(Model m, DiagramData dd, String ref) {
        Map<String, Related> out = new LinkedHashMap<>();
        for (Model.Rel r : m.rels) {
            if (!Edits.DRAW_KINDS.contains(r.kind)) continue;
            String f = r.f(), t = r.t();
            if (f == null || t == null || f.equals(t)) continue;
            String o;
            boolean above;
            if (f.equals(ref)) { o = t; above = true; }
            else if (t.equals(ref)) { o = f; above = false; }
            else continue;
            if (dd.views.containsKey(o) || out.containsKey(o)) continue;
            Model.El e = m.byId.get(o);
            if (e == null) continue;
            String g;
            if (m.reqById.containsKey(o)) g = "Exigences";
            else if (e.type.equals("uml:Actor")) g = "Acteurs";
            else if (e.type.equals("uml:UseCase")) g = "Cas d'utilisation";
            else if (e.type.equals("uml:Class")) g = "Blocs et classes";
            else continue;
            if (r.kind.equals("Generalization")) above = f.equals(ref);
            if (r.kind.equals("Association")) {
                // composition : le tout au-dessus, les parties en dessous
                if (ownsComposite(m, ref, o)) above = false;
                else if (ownsComposite(m, o, ref)) above = true;
            }
            out.put(o, new Related(o, g, above));
        }
        return new ArrayList<>(out.values());
    }

    static boolean ownsComposite(Model m, String whole, String part) {
        Model.El w = m.byId.get(whole);
        if (w == null) return false;
        for (org.w3c.dom.Node n = w.el.getFirstChild(); n != null; n = n.getNextSibling())
            if (n instanceof org.w3c.dom.Element && ((org.w3c.dom.Element) n).getTagName().equals("ownedAttribute")
                && "composite".equals(((org.w3c.dom.Element) n).getAttribute("aggregation")) && part.equals(((org.w3c.dom.Element) n).getAttribute("type"))) return true;
        return false;
    }

    /** Place les éléments liés autour de ref (au-dessus ce vers quoi il pointe, en dessous ce qui pointe vers lui) et trace leurs liens. */
    static Project.State showRelated(Project.State st, Model m, Model.Dia d, DiagramData dd, String ref, List<Related> rel) {
        DiagramData.View a = dd.views.get(ref);
        if (a == null) throw new Edits.EditError("Élément absent du diagramme.");
        if (rel.isEmpty()) throw new Edits.EditError("Aucun élément lié à ajouter.");
        String bin = st.bins.get(d.sid);
        String text = st.text;
        List<double[]> occupied = new ArrayList<>();
        for (DiagramData.View v : dd.shapes) if (v.isShape() && !"DiagramFrame".equals(v.cls) && v.w > 0 && (v.parent == null || "DiagramFrame".equals(v.parent.cls))) occupied.add(new double[]{v.x, v.y, v.w, bottomH(v)});
        LinkedHashMap<String, DiagramData.View> views = new LinkedHashMap<>(dd.views);
        List<String> ids = new ArrayList<>();
        double minY = 10, minX = 10;
        for (DiagramData.View v : dd.shapes) if ("DiagramFrame".equals(v.cls)) { minY = v.y + 45; minX = v.x + 15; }
        // ce qui irait au-dessus du cadre passe en dessous (le cadre ne s'agrandit que vers le bas et la droite)
        List<Related> fixed = new ArrayList<>();
        for (Related r : rel) {
            double[] sz = Edits.defaultSize(m, r.id);
            boolean up = r.above && a.y - 70 - sz[1] >= minY;
            fixed.add(up == r.above ? r : new Related(r.id, r.group, false));
        }
        rel = fixed;
        for (boolean above : new boolean[]{true, false}) {
            List<Related> row = new ArrayList<>();
            for (Related r : rel) if (r.above == above) row.add(r);
            if (row.isEmpty()) continue;
            // rangées d'au plus 5
            for (int s = 0; s < row.size(); s += 5) {
                List<Related> part = row.subList(s, Math.min(row.size(), s + 5));
                double total = 0, hmax = 0;
                List<double[]> sizes = new ArrayList<>();
                for (Related r : part) { double[] sz = Edits.defaultSize(m, r.id); sizes.add(sz); total += sz[0]; hmax = Math.max(hmax, sz[1]); }
                total += 30 * (part.size() - 1);
                double x = Math.max(minX, Math.round(a.x + a.w / 2 - total / 2));
                double y = above ? a.y - 70 - hmax - (s / 5) * (hmax + 40) : a.y + bottomH(a) + 70 + (s / 5) * (hmax + 40);
                for (int guard = 0; guard < 60 && hits(occupied, x, y, total, hmax); guard++) {
                    y += above ? -40 : 40;
                    if (above && y < minY) { above = false; y = a.y + bottomH(a) + 70; }
                }
                occupied.add(new double[]{x, y, total, hmax});
                for (int i = 0; i < part.size(); i++) {
                    Related r = part.get(i);
                    double[] sz = sizes.get(i);
                    String vid = Edits.newId(bin + text.length() + r.id);
                    bin = Edits.binAddRoot(bin, Edits.shapeXml(vid, Edits.shapeClassFor(m, r.id), r.id, x, y + (hmax - sz[1]) / 2, sz[0], sz[1]));
                    DiagramData.View v = new DiagramData.View();
                    v.vid = vid; v.ref = r.id; v.x = x; v.y = y + (hmax - sz[1]) / 2; v.w = sz[0]; v.h = sz[1];
                    views.put(r.id, v);
                    ids.add(r.id);
                    x += sz[0] + 30;
                }
            }
        }
        text = Edits.addUsed(text, d.id, ids);
        Project.State ns = new Project.State(text, st.bins).withBin(d.sid, Edits2.fitFrame(bin));
        Set<String> nids = new HashSet<>(ids);
        List<Model.Rel> paths = new ArrayList<>();
        for (Model.Rel r : Edits.missingRels(m, views, Edits.drawnRels(dd), null))
            if (nids.contains(r.f()) || nids.contains(r.t())) paths.add(r);
        Project.State fin = Edits.addPaths(ns, m, d, views, paths);
        return fin.withBin(d.sid, Edits2.fitFrame(fin.bins.get(d.sid)));
    }

    static boolean hits(List<double[]> occ, double x, double y, double w, double h) {
        for (double[] o : occ) if (x < o[0] + o[2] + 10 && o[0] < x + w + 10 && y < o[1] + o[3] + 10 && o[1] < y + h + 10) return true;
        return false;
    }

    // ------------------------------------------------------------------ tables d'exigences

    static final String REQ_TYPE_HREF = "SysML Profile.mdzip#_19_0beta_8c4028a_1491909612801_342688_5361";

    /** Crée une table d'exigences Cameo (type « Requirement Table ») dont la portée est le paquet scope. */
    static String createReqTable(String text, String owner, String scope, String name) {
        if (!Edits.prefixes(text).isEmpty() && !text.contains("xmlns:MagicDraw_Profile="))
            throw new Edits.EditError("Le profil MagicDraw n'est pas déclaré dans ce projet : crée la table dans Cameo.");
        String id = Edits.newId(text), r = Edits.newId(text + 1), dc = Edits.newId(text + 2), bo = Edits.newId(text + 3), ap = Edits.newId(text + 4), rid = Edits.newId(text + 5);
        String dia = "<ownedDiagram xmi:type='uml:Diagram' xmi:id='" + id + "' name='" + Util.xesc(name) + "' visibility='public' ownerOfDiagram='" + owner
            + "'>\n\t<xmi:Extension extender='MagicDraw UML 19.0'>\n\t\t<diagramRepresentation>\n\t\t\t<diagram:DiagramRepresentationObject ID='" + rid
            + "' initialFrameSizeSet='true' requiredFeature='com.nomagic.requirements#Cameo Requirements Modeler;SysML Profile.mdzip;MD Customization for Requirements.mdzip' type='Requirement Table' umlType='Class Diagram' xmi:id='"
            + r + "' xmi:version='2.0' xmlns:binary='http://www.nomagic.com/ns/cameo/client/binary/1.0' xmlns:diagram='http://www.nomagic.com/ns/magicdraw/core/diagram/1.0' xmlns:xmi='http://www.omg.org/XMI' xmlns:xsi='http://www.w3.org/2001/XMLSchema-instance'>\n\t\t\t\t<diagramContents xmi:id='"
            + dc + "'>\n\t\t\t\t\t<binaryObject xmi:id='" + bo + "' xsi:type='binary:StreamIdentityBinaryObject'/>\n\t\t\t\t</diagramContents>\n\t\t\t</diagram:DiagramRepresentationObject>\n\t\t</diagramRepresentation>\n\t</xmi:Extension>\n</ownedDiagram>";
        text = Edits2.addOwnedDiagram(text, owner, dia);
        text = Edits.addRoot(text, "<MagicDraw_Profile:DiagramTable xmi:id='" + ap + "' base_Diagram='" + id
            + "' showDetailedColumnName='false' typesIncludeSubtypes='true' displayMode='Compact tree' showElementNumber='true' showColumnIcons='true' showScopeAsRoot='false' showScope='true' showFilter='true' showElementType='true' scope='"
            + scope + "'>\n\t\t<rowElementType href='" + REQ_TYPE_HREF + "'/>\n\t\t<columnIds>_NUMBER_</columnIds>\n\t\t<columnIds>QPROP:Element:Id</columnIds>\n\t\t<columnIds>QPROP:Element:name</columnIds>\n\t\t<columnIds>QPROP:Element:Text</columnIds>\n\t</MagicDraw_Profile:DiagramTable>");
        Edits.lastNew = id;
        return text;
    }

    /** Ajoute un élément aux lignes explicites d'une table (additionalElements). */
    static String tableAddRow(String text, String diaId, String elId) {
        List<String> names = new ArrayList<>();
        for (int[] p : Edits.appsFor(text, diaId, names)) {
            Edits.Tag t = Edits.parseTag(text, p[0]);
            if (!t.name.endsWith(":DiagramTable")) continue;
            String cur = "";
            for (String[] a : t.attrs) if (a[0].equals("additionalElements")) cur = a[1];
            if (!cur.isEmpty() || hasChild(text, p[0], "rowElements")) {
                if (hasChild(text, p[0], "rowElements")) {
                    int[] sp = Edits.spanOf(text, p[0]);
                    int close = text.lastIndexOf("</", sp[1] - 1);
                    return text.substring(0, close) + "\t<rowElements>" + elId + "</rowElements>\n\t" + text.substring(close);
                }
                return Edits.setAttr(text, p[0], "additionalElements", (cur + " " + elId).trim());
            }
            return text; // table définie par portée : le nouvel élément y apparaît déjà
        }
        return text;
    }

    /** Retire un élément des lignes explicites d'une table. */
    static String tableRemoveRow(String text, String diaId, String elId) {
        for (int[] p : Edits.appsFor(text, diaId, null)) {
            Edits.Tag t = Edits.parseTag(text, p[0]);
            if (!t.name.endsWith(":DiagramTable")) continue;
            int[] sp = Edits.spanOf(text, p[0]);
            String span = text.substring(sp[0], sp[1]);
            String ns = span.replaceAll("[\\t ]*<rowElements>" + Pattern.quote(elId) + "</rowElements>\\n?", "");
            text = text.substring(0, sp[0]) + ns + text.substring(sp[1]);
            t = Edits.parseTag(text, p[0]);
            for (String[] a : t.attrs) if (a[0].equals("additionalElements")) {
                List<String> ids = new ArrayList<>(List.of(a[1].trim().split("\\s+")));
                ids.remove(elId);
                text = Edits.setAttr(text, p[0], "additionalElements", String.join(" ", ids));
            }
            return text;
        }
        return text;
    }

    static boolean hasChild(String text, int start, String tag) {
        int[] sp = Edits.spanOf(text, start);
        return text.substring(sp[0], sp[1]).contains("<" + tag + ">");
    }

    /** Documentation d'un élément (premier commentaire possédé), créée au besoin. */
    static String setDoc(String text, String id, String body) {
        int s = Edits.findStart(text, id);
        Edits.Tag t = Edits.parseTag(text, s);
        if (t.self) {
            if (body.isEmpty()) return text;
            return Edits.insertInto(text, id, docXml(text, id, body));
        }
        int[] sp = Edits.spanOf(text, s);
        int i = t.end;
        while (true) {
            int lt = text.indexOf('<', i);
            if (lt < 0 || lt >= sp[1] || text.startsWith("</", lt)) break;
            if (text.startsWith("<!--", lt)) { i = text.indexOf("-->", lt) + 3; continue; }
            Edits.Tag c = Edits.parseTag(text, lt);
            if (c.name.equals("ownedComment")) return Edits.setAttr(text, lt, "body", body);
            i = Edits.spanOf(text, lt)[1];
        }
        if (body.isEmpty()) return text;
        return Edits.insertInto(text, id, docXml(text, id, body));
    }

    static String docXml(String text, String id, String body) {
        return "<ownedComment xmi:type='uml:Comment' xmi:id='" + Edits.newId(text) + "' body='" + Util.xesc(body) + "'><annotatedElement xmi:idref='" + id + "'/></ownedComment>";
    }
}
