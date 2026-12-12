package sixtm;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import javax.swing.JComponent;
import javax.swing.ToolTipManager;

/**
 * Matrice de dépendances affichée comme dans Cameo : zone de critères, légende,
 * en-têtes de colonnes verticaux, arbre compact par paquetage, flèches dans les cellules.
 */
final class CameoMatrix extends JComponent {
    final App app;
    Model m;
    Model.Dia dia;
    List<String> kinds = new ArrayList<>();
    String direction = "Row to column";
    final List<String[]> criteria = new ArrayList<>();
    // lignes / colonnes affichées : {id, "pkg" | "el"}
    final List<String[]> rows = new ArrayList<>(), cols = new ArrayList<>();
    final Map<String, List<String[]>> cells = new HashMap<>();   // "r|c" -> {kind, relId}
    final Set<String> pkgHits = new HashSet<>();                 // "rowPkg|col" etc. pour les marques grisées

    static final Font F = new Font("Arial", Font.PLAIN, 12), FB = new Font("Arial", Font.BOLD, 12), FS = new Font("Arial", Font.PLAIN, 11),
        FT = new Font("Arial", Font.BOLD, 13);
    static final Color GRID = new Color(0xC9, 0xCD, 0xD3), HEAD = new Color(0xF4, 0xF5, 0xF7), PKG = new Color(0xE6, 0xE9, 0xEE),
        ARROW = new Color(0x2F, 0x6D, 0xB5), ARROW_L = new Color(0xA9, 0xB4, 0xC2), CRIT = new Color(0xF0, 0xF2, 0xF5),
        CRIT_B = new Color(0xB9, 0xC0, 0xCA), SELBG = new Color(0xD6, 0xE6, 0xFA), INK = new Color(0x22, 0x22, 0x22), MUTED = new Color(0x55, 0x5B, 0x66);
    static final int CELL = 22, M = 12;
    int rowHeadW = 300, colHeadH = 180, critH = 0;
    int hoverR = -1, hoverC = -1;

    CameoMatrix(App app) {
        this.app = app;
        setBackground(Color.WHITE);
        setOpaque(true);
        ToolTipManager.sharedInstance().registerComponent(this);
        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int[] rc = cellAt(e.getX(), e.getY());
                if (rc[0] != hoverR || rc[1] != hoverC) {
                    hoverR = rc[0];
                    hoverC = rc[1];
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverR = hoverC = -1;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                int[] rc = cellAt(e.getX(), e.getY());
                String id = null;
                if (rc[0] >= 0 && rc[1] < 0) id = rows.get(rc[0])[0];
                else if (rc[1] >= 0 && rc[0] < 0) id = cols.get(rc[1])[0];
                else if (rc[0] >= 0 && rc[1] >= 0) {
                    List<String[]> l = cells.get(rows.get(rc[0])[0] + "|" + cols.get(rc[1])[0]);
                    if (l != null && !l.isEmpty()) id = l.get(0)[1];
                }
                if (id != null && m.byId.containsKey(id)) CameoMatrix.this.app.select(id);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    // ------------------------------------------------------------ calcul

    void open(Model model, Model.Dia d) {
        this.m = model;
        this.dia = d;
        rows.clear();
        cols.clear();
        cells.clear();
        pkgHits.clear();
        criteria.clear();
        Model.St dm = d.cfg.get("DependencyMatrix"), mf = d.cfg.get("MatrixFilter");
        Map<String, String> a = dm == null ? Map.of() : dm.tv, f = mf == null ? Map.of() : mf.tv;
        kinds = MatrixPanel.critKinds(a.get("dependencyCriteria"));
        direction = a.getOrDefault("direction", "Row to column");
        List<String> rs = f.getOrDefault("rowScope", "").isEmpty() ? List.of() : Arrays.asList(f.get("rowScope").split("\\s+"));
        List<String> cs = f.getOrDefault("columnScope", "").isEmpty() ? List.of() : Arrays.asList(f.get("columnScope").split("\\s+"));
        List<String> rt = mf == null ? List.of() : mf.multi.getOrDefault("rowElementType", List.of());
        List<String> ct = mf == null ? List.of() : mf.multi.getOrDefault("columnElementType", List.of());
        Predicate<String> rowOk = x -> (rt.isEmpty() || rt.stream().anyMatch(t -> MatrixPanel.typeTest(m, t, x))) && MatrixPanel.inScopes(m, x, rs);
        Predicate<String> colOk = x -> (ct.isEmpty() || ct.stream().anyMatch(t -> MatrixPanel.typeTest(m, t, x))) && MatrixPanel.inScopes(m, x, cs);
        Set<String> kset = new HashSet<>(kinds);
        LinkedHashSet<String> r = new LinkedHashSet<>(), c = new LinkedHashSet<>();
        for (Model.Rel rel : m.rels) {
            if (!kset.isEmpty() ? !kset.contains(rel.kind) : !Model.TRACE_KINDS.contains(rel.kind)) continue;
            String s = rel.f(), t = rel.t();
            if (s == null || t == null) continue;
            if (!direction.equals("Column to row") && rowOk.test(s) && colOk.test(t)) {
                r.add(s); c.add(t);
                cells.computeIfAbsent(s + "|" + t, k -> new ArrayList<>()).add(new String[]{rel.kind, rel.id, "out"});
            }
            if (!direction.equals("Row to column") && rowOk.test(t) && colOk.test(s)) {
                r.add(t); c.add(s);
                cells.computeIfAbsent(t + "|" + s, k -> new ArrayList<>()).add(new String[]{rel.kind, rel.id, "in"});
            }
        }
        if (a.getOrDefault("showElements", "All").equals("All")) {
            for (String id : m.byId.keySet()) {
                Model.El e = m.byId.get(id);
                if (e.name.isEmpty() || isPkg(e)) continue;
                if ((!rt.isEmpty() || !rs.isEmpty()) && rowOk.test(id)) r.add(id);
                if ((!ct.isEmpty() || !cs.isEmpty()) && colOk.test(id)) c.add(id);
            }
        }
        tree(r, rows);
        tree(c, cols);
        for (String[] rr : rows) for (String[] cc : cols) {
            if (rr[1].equals("el") && cc[1].equals("el")) continue;
            if (hasUnder(rr, cc)) pkgHits.add(rr[0] + "|" + cc[0]);
        }
        // critères affichés comme dans Cameo
        criteria.add(new String[]{"Row Element Type", typeNames(rt)});
        criteria.add(new String[]{"Row Scope", scopeNames(rs, a)});
        criteria.add(new String[]{"Column Element Type", typeNames(ct)});
        criteria.add(new String[]{"Column Scope", scopeNames(cs, a)});
        criteria.add(new String[]{"Dependency Criteria", kinds.isEmpty() ? "Toutes les dépendances" : String.join(", ", kinds)});
        criteria.add(new String[]{"Direction", direction});
        layoutSizes();
        revalidate();
        repaint();
    }

    static boolean isPkg(Model.El e) {
        return e.type.equals("uml:Package") || e.type.equals("uml:Model") || e.type.equals("uml:Profile");
    }

    boolean hasUnder(String[] rr, String[] cc) {
        for (Map.Entry<String, List<String[]>> e : cells.entrySet()) {
            String[] k = e.getKey().split("\\|", 2);
            boolean rOk = rr[1].equals("el") ? k[0].equals(rr[0]) : rr[0].equals(m.ownerPackageId(k[0]));
            boolean cOk = cc[1].equals("el") ? k[1].equals(cc[0]) : cc[0].equals(m.ownerPackageId(k[1]));
            if (rOk && cOk) return true;
        }
        return false;
    }

    /** Arbre compact : un en-tête par paquetage propriétaire, puis ses éléments. */
    void tree(Set<String> ids, List<String[]> out) {
        Map<String, List<String>> byPkg = new LinkedHashMap<>();
        for (String id : ids) if (m.byId.containsKey(id)) byPkg.computeIfAbsent(m.ownerPackageId(id), k -> new ArrayList<>()).add(id);
        List<String> pkgs = new ArrayList<>(byPkg.keySet());
        pkgs.sort(Comparator.comparing(p -> Util.natKey(m.label(p))));
        for (String p : pkgs) {
            out.add(new String[]{p, "pkg"});
            List<String> l = byPkg.get(p);
            l.sort(Comparator.comparing(x -> Util.natKey(m.treeLabel(x))));
            for (String x : l) out.add(new String[]{x, "el"});
        }
    }

    String typeNames(List<String> t) {
        if (t.isEmpty()) return "Tous";
        List<String> n = new ArrayList<>();
        for (String s : t) {
            String k = s.replaceAll("^.*#", "");
            String v = MatrixPanel.SYSML_TYPES.get(k);
            n.add("req".equals(v) ? "Requirement" : "block".equals(v) ? "Block" : k.startsWith("_") ? "Stéréotype" : k);
        }
        return String.join(", ", n);
    }

    String scopeNames(List<String> s, Map<String, String> a) {
        if (s.isEmpty()) return "true".equals(a.get("takeWholeModelAsScope")) ? "Tout le modèle" : "—";
        List<String> n = new ArrayList<>();
        for (String x : s) n.add(m.byId.containsKey(x) ? m.label(x) : x);
        return String.join(", ", n);
    }

    // ------------------------------------------------------------ dimensions

    void layoutSizes() {
        BufferedImage tmp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = tmp.createGraphics();
        int rw = 160;
        g.setFont(FB);
        FontMetrics fb = g.getFontMetrics();
        g.setFont(F);
        FontMetrics f = g.getFontMetrics();
        for (String[] r : rows) rw = Math.max(rw, (r[1].equals("pkg") ? fb.stringWidth(m.label(r[0])) + 34 : f.stringWidth(m.treeLabel(r[0])) + 52));
        rowHeadW = Math.min(420, rw + 10);
        int ch = 90;
        for (String[] c : cols) ch = Math.max(ch, (c[1].equals("pkg") ? fb.stringWidth(m.label(c[0])) : f.stringWidth(m.treeLabel(c[0]))) + 40);
        colHeadH = Math.min(320, ch);
        critH = criteria.size() * 19 + 34;
        g.dispose();
        setPreferredSize(new Dimension(M * 2 + rowHeadW + cols.size() * CELL + 2, M * 2 + critH + 14 + colHeadH + rows.size() * CELL + 2));
    }

    int gx() { return M + rowHeadW; }

    int gy() { return M + critH + 14 + colHeadH; }

    int[] cellAt(int x, int y) {
        int c = x >= gx() ? (x - gx()) / CELL : -1, r = y >= gy() ? (y - gy()) / CELL : -1;
        if (c >= cols.size()) c = -1;
        if (r >= rows.size()) r = -1;
        if (x < M || y < M + critH + 14) return new int[]{-1, -1};
        if (x < gx() && y < gy()) return new int[]{-1, -1};
        return new int[]{r, c};
    }

    @Override
    public String getToolTipText(MouseEvent e) {
        int[] rc = cellAt(e.getX(), e.getY());
        if (rc[0] < 0 || rc[1] < 0) return null;
        List<String[]> l = cells.get(rows.get(rc[0])[0] + "|" + cols.get(rc[1])[0]);
        if (l == null) return null;
        StringBuilder b = new StringBuilder("<html>");
        for (String[] k : l) b.append("«").append(Model.stereoTxt(k[0])).append("» ")
            .append(m.label(k[2].equals("out") ? rows.get(rc[0])[0] : cols.get(rc[1])[0])).append(" → ")
            .append(m.label(k[2].equals("out") ? cols.get(rc[1])[0] : rows.get(rc[0])[0])).append("<br>");
        return b.append("</html>").toString();
    }

    // ------------------------------------------------------------ dessin

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        DiagramCanvas.hints(g);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, getWidth(), getHeight());
        if (m != null) paintMatrix(g, true);
        g.dispose();
    }

    BufferedImage render(double scale) {
        Dimension d = getPreferredSize();
        BufferedImage im = new BufferedImage((int) Math.ceil(d.width * scale), (int) Math.ceil(d.height * scale), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        DiagramCanvas.hints(g);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, im.getWidth(), im.getHeight());
        g.scale(scale, scale);
        int hr = hoverR, hc = hoverC;
        hoverR = hoverC = -1;
        paintMatrix(g, false);
        hoverR = hr;
        hoverC = hc;
        g.dispose();
        return im;
    }

    void paintMatrix(Graphics2D g, boolean live) {
        // --- critères (zone « Criteria » de Cameo)
        int w = Math.max(rowHeadW + cols.size() * CELL, 520);
        RoundRectangle2D box = new RoundRectangle2D.Double(M, M, w, critH, 6, 6);
        g.setColor(CRIT);
        g.fill(box);
        g.setColor(CRIT_B);
        g.draw(box);
        g.setFont(FT);
        g.setColor(INK);
        g.drawString("Criteria", M + 10, M + 19);
        g.setColor(CRIT_B);
        g.draw(new Line2D.Double(M + 1, M + 26, M + w - 1, M + 26));
        int y = M + 43;
        for (String[] c : criteria) {
            g.setFont(FB);
            g.setColor(MUTED);
            g.drawString(c[0] + " :", M + 12, y);
            g.setFont(F);
            g.setColor(INK);
            g.drawString(DiagramCanvas.fit(g, c[1], w - 190), M + 170, y);
            y += 19;
        }
        int x0 = M, y0 = M + critH + 14, gx = gx(), gy = gy();
        int gw = cols.size() * CELL, gh = rows.size() * CELL;
        // --- coin : légende
        g.setColor(Color.WHITE);
        g.fillRect(x0, y0, rowHeadW, colHeadH);
        g.setColor(GRID);
        g.drawRect(x0, y0, rowHeadW, colHeadH);
        g.setFont(FB);
        g.setColor(INK);
        g.drawString("Legend", x0 + 10, y0 + 20);
        int ly = y0 + 40;
        g.setFont(F);
        List<String> lk = kinds.isEmpty() ? List.of("Dependency") : kinds;
        for (String k : lk) {
            arrow(g, x0 + 12, ly - 12, ARROW, false);
            g.setColor(INK);
            g.drawString(k, x0 + 34, ly);
            ly += 20;
        }
        if (!direction.equals("Row to column")) {
            arrow(g, x0 + 12, ly - 12, ARROW, true);
            g.setColor(INK);
            g.drawString("(dépendance inverse)", x0 + 34, ly);
        }
        // --- en-têtes de colonnes (texte vertical)
        for (int i = 0; i < cols.size(); i++) {
            String[] c = cols.get(i);
            int cx = gx + i * CELL;
            boolean pkg = c[1].equals("pkg");
            g.setColor(live && i == hoverC ? SELBG : pkg ? PKG : HEAD);
            g.fillRect(cx, y0, CELL, colHeadH);
            g.setColor(GRID);
            g.drawRect(cx, y0, CELL, colHeadH);
            icon(g, c[0], pkg, cx + 4, y0 + colHeadH - 18);
            AffineTransform at = g.getTransform();
            g.translate(cx + 15, y0 + colHeadH - 24);
            g.rotate(-Math.PI / 2);
            g.setFont(pkg ? FB : F);
            g.setColor(INK);
            g.drawString(DiagramCanvas.fit(g, pkg ? m.label(c[0]) : m.treeLabel(c[0]), colHeadH - 32), 0, 0);
            g.setTransform(at);
        }
        // --- en-têtes de lignes (arbre compact)
        for (int j = 0; j < rows.size(); j++) {
            String[] r = rows.get(j);
            int ry = gy + j * CELL;
            boolean pkg = r[1].equals("pkg");
            g.setColor(live && j == hoverR ? SELBG : pkg ? PKG : Color.WHITE);
            g.fillRect(x0, ry, rowHeadW, CELL);
            g.setColor(GRID);
            g.drawRect(x0, ry, rowHeadW, CELL);
            int ix = x0 + (pkg ? 6 : 24);
            if (pkg) {
                Path2D tri = new Path2D.Double();
                tri.moveTo(ix, ry + 8); tri.lineTo(ix + 8, ry + 8); tri.lineTo(ix + 4, ry + 13); tri.closePath();
                g.setColor(MUTED);
                g.fill(tri);
                ix += 12;
            }
            icon(g, r[0], pkg, ix, ry + 4);
            g.setFont(pkg ? FB : F);
            g.setColor(INK);
            g.drawString(DiagramCanvas.fit(g, pkg ? m.label(r[0]) : m.treeLabel(r[0]), rowHeadW - (ix - x0) - 24), ix + 19, ry + 15);
        }
        // --- cellules
        for (int j = 0; j < rows.size(); j++) {
            for (int i = 0; i < cols.size(); i++) {
                int cx = gx + i * CELL, ry = gy + j * CELL;
                boolean pkg = rows.get(j)[1].equals("pkg") || cols.get(i)[1].equals("pkg");
                Color bg = pkg ? new Color(0xF3, 0xF5, 0xF8) : Color.WHITE;
                if (live && (j == hoverR || i == hoverC)) bg = new Color(0xEE, 0xF4, 0xFD);
                g.setColor(bg);
                g.fillRect(cx, ry, CELL, CELL);
                g.setColor(GRID);
                g.drawRect(cx, ry, CELL, CELL);
                List<String[]> l = cells.get(rows.get(j)[0] + "|" + cols.get(i)[0]);
                if (l != null && !l.isEmpty()) {
                    boolean out = false, in = false;
                    for (String[] k : l) if (k[2].equals("out")) out = true; else in = true;
                    if (out) arrow(g, cx + 3, ry + 3, ARROW, false);
                    if (in) arrow(g, cx + 3, ry + 3, ARROW, true);
                    if (l.size() > 1) {
                        g.setFont(new Font("Arial", Font.BOLD, 9));
                        g.setColor(ARROW);
                        g.drawString(String.valueOf(l.size()), cx + CELL - 8, ry + CELL - 3);
                    }
                } else if (pkg && pkgHits.contains(rows.get(j)[0] + "|" + cols.get(i)[0])) {
                    arrow(g, cx + 3, ry + 3, ARROW_L, false);
                }
            }
        }
        g.setColor(new Color(0x8A, 0x93, 0xA0));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRect(x0, y0, rowHeadW + gw, colHeadH + gh);
        g.setStroke(new BasicStroke(1f));
        if (rows.isEmpty() || cols.isEmpty()) {
            g.setFont(F);
            g.setColor(MUTED);
            g.drawString("Aucun élément ne correspond aux critères de la matrice.", x0 + 10, gy + 20);
        }
    }

    /** Flèche de dépendance Cameo (diagonale ↗, ou ↙ pour le sens inverse) dans un carré de 16 px. */
    static void arrow(Graphics2D g, int x, int y, Color c, boolean reverse) {
        g.setColor(c);
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double ax = x + 3, ay = y + 13, bx = x + 13, by = y + 3;
        if (reverse) { double t = ax; ax = bx; bx = t; t = ay; ay = by; by = t; }
        g.draw(new Line2D.Double(ax, ay, bx, by));
        double ang = Math.atan2(by - ay, bx - ax);
        Path2D h = new Path2D.Double();
        h.moveTo(bx, by);
        h.lineTo(bx - 6 * Math.cos(ang - 0.5), by - 6 * Math.sin(ang - 0.5));
        h.lineTo(bx - 6 * Math.cos(ang + 0.5), by - 6 * Math.sin(ang + 0.5));
        h.closePath();
        g.fill(h);
        g.setStroke(new BasicStroke(1f));
    }

    /** Petite icône de type d'élément, façon arbre Cameo. */
    void icon(Graphics2D g, String id, boolean pkg, int x, int y) {
        Model.El e = m.byId.get(id);
        g.setStroke(new BasicStroke(1f));
        if (pkg || e == null || isPkg(e)) {
            g.setColor(new Color(0xE8, 0xC5, 0x6A));
            g.fill(new Rectangle2D.Double(x, y + 3, 14, 10));
            g.fill(new Rectangle2D.Double(x, y + 1, 6, 3));
            g.setColor(new Color(0x9C, 0x7A, 0x2A));
            g.draw(new Rectangle2D.Double(x, y + 3, 14, 10));
            return;
        }
        if (m.reqById.containsKey(id)) {
            g.setColor(Color.WHITE);
            g.fill(new Rectangle2D.Double(x, y, 13, 14));
            g.setColor(new Color(0xA1, 0x55, 0x4B));
            g.draw(new Rectangle2D.Double(x, y, 13, 14));
            g.setFont(new Font("Arial", Font.BOLD, 9));
            g.drawString("R", x + 4, y + 11);
            return;
        }
        switch (e.type) {
            case "uml:Activity": {
                g.setColor(new Color(0xFF, 0xF8, 0xC8));
                g.fill(new RoundRectangle2D.Double(x, y + 2, 14, 10, 5, 5));
                g.setColor(new Color(0x8C, 0x7A, 0x2E));
                g.draw(new RoundRectangle2D.Double(x, y + 2, 14, 10, 5, 5));
                return;
            }
            case "uml:UseCase": {
                g.setColor(new Color(0xFF, 0xFB, 0xD0));
                g.fill(new Ellipse2D.Double(x, y + 3, 14, 9));
                g.setColor(new Color(0x8C, 0x8A, 0x5A));
                g.draw(new Ellipse2D.Double(x, y + 3, 14, 9));
                return;
            }
            case "uml:Actor": {
                g.setColor(new Color(0x5A, 0x4A, 0x2A));
                g.draw(new Ellipse2D.Double(x + 4, y, 5, 5));
                g.draw(new Line2D.Double(x + 6.5, y + 5, x + 6.5, y + 10));
                g.draw(new Line2D.Double(x + 2, y + 7, x + 11, y + 7));
                g.draw(new Line2D.Double(x + 6.5, y + 10, x + 3, y + 14));
                g.draw(new Line2D.Double(x + 6.5, y + 10, x + 10, y + 14));
                return;
            }
            default:
                DiagramCanvas.blockIcon(g, x + 2, y + 2);
        }
    }

    @Override
    public Rectangle getVisibleRect() {
        return super.getVisibleRect();
    }
}
