package sixtm;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EventObject;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;

/**
 * Table d'exigences Cameo affichée et modifiable comme dans Cameo : zone de critères,
 * barre d'outils (ajouter, retirer, supprimer), arbre compact par paquetage,
 * colonnes #, Id, Nom, Texte… Double-clic sur une cellule pour la modifier.
 */
final class CameoTable extends JPanel {
    final App app;
    Model m;
    Model.Dia dia;
    String scope = "";
    boolean explicit, compact = true;
    final List<String> cols = new ArrayList<>();
    final List<Row> rows = new ArrayList<>();
    final List<String[]> criteria = new ArrayList<>();

    static final Font F = new Font("Segoe UI", Font.PLAIN, 12), FB = new Font("Segoe UI", Font.BOLD, 12), FH = new Font("Segoe UI", Font.PLAIN, 12);
    static final Color GRID = new Color(0xD4, 0xD7, 0xDC), HEAD = new Color(0xF2, 0xF3, 0xF5), HEAD_B = new Color(0xB9, 0xBE, 0xC6),
        NUM = new Color(0xF4, 0xF5, 0xF7), SEL = new Color(0xCC, 0xE4, 0xF7), PKG = new Color(0xF7, 0xF8, 0xFA), INK = new Color(0x1E, 0x1E, 0x1E),
        MUTED = new Color(0x5F, 0x66, 0x70), R_FILL = new Color(0xE9, 0xF1, 0xFB), R_LINE = new Color(0x4A, 0x6F, 0xA5), R_TXT = new Color(0x2F, 0x55, 0x97);

    static final class Row {
        String id;
        boolean pkg;
        int depth;
        String num = "";
    }

    final JLabel title = new JLabel();
    final CritPane crit = new CritPane();
    final TModel model = new TModel();
    final JTable table = new JTable(model) {
        @Override
        public boolean editCellAt(int r, int c, EventObject e) {
            if (e instanceof MouseEvent && ((MouseEvent) e).getClickCount() < 2) return false;
            return super.editCellAt(r, c, e);
        }
    };
    final JScrollPane sp = new JScrollPane(table);
    final JButton addBtn = new JButton("Nouvelle exigence"), addExBtn = new JButton("Ajouter des existantes…"),
        rmBtn = new JButton("Retirer de la table"), delBtn = new JButton("Supprimer du modèle"), xlBtn = new JButton("Copier pour Excel");

    CameoTable(App app) {
        super(new BorderLayout());
        this.app = app;
        setBackground(Color.WHITE);
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 13));
        title.setBorder(new EmptyBorder(8, 12, 4, 12));
        title.setIcon(new javax.swing.ImageIcon(tableIcon()));
        top.add(title, "North");
        top.add(crit, "Center");
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        bar.setBackground(Color.WHITE);
        bar.setBorder(new EmptyBorder(2, 6, 4, 6));
        for (JButton b : new JButton[]{addBtn, addExBtn, rmBtn, delBtn, xlBtn}) {
            b.setFocusable(false);
            b.setFont(F);
            bar.add(b);
        }
        addBtn.setToolTipText("Crée une exigence dans la portée de la table");
        addExBtn.setToolTipText("Ajoute à la table des exigences existantes");
        rmBtn.setToolTipText("Retire les lignes sélectionnées de la table (l'exigence reste dans le modèle)");
        delBtn.setToolTipText("Supprime les exigences sélectionnées du modèle");
        top.add(bar, "South");
        add(top, "North");
        table.setFont(F);
        table.setRowHeight(24);
        table.setShowGrid(true);
        table.setGridColor(GRID);
        table.setIntercellSpacing(new Dimension(1, 1));
        table.setFillsViewportHeight(true);
        table.setBackground(Color.WHITE);
        table.setSelectionBackground(SEL);
        table.setSelectionForeground(INK);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        table.setDefaultRenderer(Object.class, new CellR());
        table.setDefaultEditor(Object.class, new CellE());
        JTableHeader h = table.getTableHeader();
        h.setDefaultRenderer(new HeadR());
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(10, 26));
        sp.setBorder(BorderFactory.createCompoundBorder(new EmptyBorder(0, 10, 10, 10), BorderFactory.createLineBorder(HEAD_B)));
        sp.getViewport().setBackground(Color.WHITE);
        sp.getVerticalScrollBar().setUnitIncrement(22);
        add(sp, "Center");
        addBtn.addActionListener(e -> addNew());
        addExBtn.addActionListener(e -> addExisting());
        rmBtn.addActionListener(e -> removeRows(false));
        delBtn.addActionListener(e -> removeRows(true));
        xlBtn.addActionListener(e -> copyTsv());
        table.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { pop(e); }
            @Override public void mouseReleased(MouseEvent e) { pop(e); }
            @Override public void mouseClicked(MouseEvent e) {
                int r = table.rowAtPoint(e.getPoint());
                if (r >= 0 && r < rows.size() && !rows.get(r).pkg && SwingUtilities.isLeftMouseButton(e)) app.select(rows.get(r).id);
            }
        });
        table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "rmRow");
        table.getActionMap().put("rmRow", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { if (!table.isEditing()) removeRows(false); }
        });
        table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0), "editCell");
        table.getActionMap().put("editCell", new javax.swing.AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                int r = table.getSelectedRow(), c = table.getSelectedColumn();
                if (r >= 0 && c >= 0 && model.isCellEditable(r, c)) table.editCellAt(r, c);
            }
        });
    }

    // ------------------------------------------------------------------ chargement

    void open(Model mm, Model.Dia d) {
        this.m = mm;
        this.dia = d;
        if (table.isEditing()) table.getCellEditor().cancelCellEditing();
        Model.St st = d.cfg.get("DiagramTable");
        cols.clear();
        if (st != null && st.multi.containsKey("columnIds")) cols.addAll(st.multi.get("columnIds"));
        else cols.addAll(List.of("_NUMBER_", "QPROP:Element:Id", "QPROP:Element:name", "QPROP:Element:Text"));
        if (st != null && st.multi.containsKey("hideColumns")) cols.removeAll(st.multi.get("hideColumns"));
        if (cols.isEmpty()) cols.addAll(List.of("_NUMBER_", "QPROP:Element:Id", "QPROP:Element:name", "QPROP:Element:Text"));
        scope = st == null ? "" : st.tv.getOrDefault("scope", "").trim();
        compact = st == null || !"List".equals(st.tv.get("displayMode"));
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        explicit = false;
        if (st != null) {
            for (String x : st.multi.getOrDefault("rowElements", List.of())) if (mm.byId.containsKey(x)) { ids.add(x); explicit = true; }
            String add = st.tv.getOrDefault("additionalElements", "").trim();
            if (!add.isEmpty()) for (String x : add.split("\\s+")) if (mm.byId.containsKey(x)) { ids.add(x); explicit = true; }
            List<String> types = st.multi.getOrDefault("rowElementType", List.of());
            if (!scope.isEmpty() && !types.isEmpty()) {
                List<String> sc = Arrays.asList(scope.split("\\s+"));
                for (String x : mm.byId.keySet()) {
                    boolean ok = false;
                    for (String t : types) if (MatrixPanel.typeTest(mm, t, x)) ok = true;
                    if (ok && !sc.contains(x) && MatrixPanel.inScopes(mm, x, sc)) ids.add(x);
                }
            }
        }
        if (ids.isEmpty() && st == null) for (Model.Req r : mm.reqs) ids.add(r.id);
        List<String> list = new ArrayList<>(ids);
        String sort = st != null && st.multi.containsKey("sort") ? st.multi.get("sort").get(0) : "";
        if (sort.contains("name^Asc")) list.sort(Comparator.comparing(x -> Util.natKey(mm.byId.get(x).name)));
        else list.sort(Comparator.comparing(x -> Util.natKey(mm.reqById.containsKey(x) ? mm.reqById.get(x).rid + " " + mm.byId.get(x).name : mm.byId.get(x).name)));
        buildRows(list);
        // critères
        criteria.clear();
        String type = "Exigence";
        if (st != null) for (String t : st.multi.getOrDefault("rowElementType", List.of())) {
            String k = MatrixPanel.SYSML_TYPES.get(t.replaceAll("^.*#", ""));
            type = "req".equals(k) ? "Exigence (Requirement)" : "block".equals(k) ? "Bloc" : t.replaceAll("^.*#", "");
        }
        criteria.add(new String[]{"Type d'élément", type});
        StringBuilder sc = new StringBuilder();
        if (!scope.isEmpty()) for (String s : scope.split("\\s+")) sc.append(sc.length() == 0 ? "" : ", ").append(mm.label(s));
        criteria.add(new String[]{"Portée", sc.length() == 0 ? (explicit ? "Éléments ajoutés à la main" : "Tout le modèle") : sc.toString()});
        criteria.add(new String[]{"Affichage", compact ? "Arbre compact" : "Liste"});
        crit.repaint();
        String kind = d.kind == null || d.kind.isEmpty() ? "Table" : d.kind;
        title.setText("<html>" + esc(d.name) + "  <span style='color:#6b7280;font-weight:normal'>· " + esc(kind) + " · " + rows.stream().filter(x -> !x.pkg).count() + " lignes</span></html>");
        boolean editable = app.project != null && app.project.isZip;
        addBtn.setEnabled(editable && (!scope.isEmpty() || explicit));
        addExBtn.setEnabled(editable && !d.cfg.isEmpty());
        rmBtn.setEnabled(editable && explicit);
        delBtn.setEnabled(editable);
        model.fireTableStructureChanged();
        widths();
        SwingUtilities.invokeLater(this::heights);
    }

    void buildRows(List<String> list) {
        rows.clear();
        int n = 0;
        if (!compact) {
            for (String id : list) { Row r = new Row(); r.id = id; r.num = String.valueOf(++n); rows.add(r); }
            return;
        }
        // arbre compact : on regroupe par paquet propriétaire (sous la portée)
        Map<String, List<String>> by = new LinkedHashMap<>();
        Set<String> sc = scope.isEmpty() ? Set.of() : new java.util.HashSet<>(Arrays.asList(scope.split("\\s+")));
        for (String id : list) {
            String o = Model.ownerId(m.byId.get(id).el);
            // les exigences imbriquées restent sous leur parent
            while (o != null && m.reqById.containsKey(o) && list.contains(o)) o = null;
            String key = o == null || sc.contains(o) || !m.byId.containsKey(o) || m.reqById.containsKey(o) ? "" : o;
            by.computeIfAbsent(key, k -> new ArrayList<>()).add(id);
        }
        List<String> keys = new ArrayList<>(by.keySet());
        keys.sort(Comparator.comparing(k -> k.isEmpty() ? "" : Util.natKey(m.label(k))));
        for (String k : keys) {
            int depth = 0;
            if (!k.isEmpty()) {
                Row p = new Row();
                p.id = k;
                p.pkg = true;
                rows.add(p);
                depth = 1;
            }
            for (String id : by.get(k)) addTree(id, depth, list, ++n + "", true);
        }
    }

    void addTree(String id, int depth, List<String> list, String num, boolean top) {
        if (!top) return;
        Row r = new Row();
        r.id = id;
        r.depth = depth;
        r.num = num;
        rows.add(r);
    }

    void widths() {
        TableColumnModel cm = table.getColumnModel();
        for (int i = 0; i < cols.size() && i < cm.getColumnCount(); i++) {
            String c = cols.get(i);
            int w = c.equals("_NUMBER_") ? 44 : c.endsWith(":Id") || c.startsWith("Id") ? 90 : c.contains("name") ? 280 : c.contains("Text") || c.contains("documentation") ? 460 : 180;
            cm.getColumn(i).setPreferredWidth(w);
            if (c.equals("_NUMBER_")) { cm.getColumn(i).setMaxWidth(60); cm.getColumn(i).setMinWidth(36); }
        }
    }

    void heights() {
        for (int r = 0; r < table.getRowCount(); r++) {
            int h = 24;
            for (int c = 0; c < table.getColumnCount(); c++) {
                Component comp = table.prepareRenderer(table.getCellRenderer(r, c), r, c);
                comp.setSize(table.getColumnModel().getColumn(c).getWidth(), 32767);
                h = Math.max(h, comp.getPreferredSize().height + 4);
            }
            if (table.getRowHeight(r) != h) table.setRowHeight(r, h);
        }
    }

    static String esc(String s) { return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;"); }

    static String colKey(String c) {
        if (c.startsWith("QPROP:")) return c;
        String base = c.replaceAll("\\d+$", "");
        switch (base) {
            case "name": return "QPROP:Element:name";
            case "documentation": return "QPROP:Element:documentation";
            case "id": case "Id": return "QPROP:Element:Id";
            case "text": case "Text": return "QPROP:Element:Text";
            default: return c;
        }
    }

    static String colName(String c) {
        if (c.equals("_NUMBER_")) return "#";
        String k = colKey(c);
        return ReqPanel.COLNAMES.getOrDefault(k, k.replace("QPROP:Element:", "").replaceAll("\\d+$", ""));
    }

    String value(int r, int c) {
        Row row = rows.get(r);
        String col = cols.get(c);
        if (row.pkg) return col.equals("_NUMBER_") ? "" : colKey(col).equals("QPROP:Element:name") ? m.label(row.id) : "";
        if (col.equals("_NUMBER_")) return row.num;
        Object v = app.reqPanel.cell(colKey(col), row.id, r);
        if (v instanceof ReqPanel.Named) return ((ReqPanel.Named) v).name();
        if (v instanceof ReqPanel.Stereo) {
            StringBuilder b = new StringBuilder();
            for (String[] l : ((ReqPanel.Stereo) v).lines()) b.append(b.length() == 0 ? "" : ", ").append("«").append(l[0]).append("»");
            return b.toString();
        }
        return v == null ? "" : String.valueOf(v);
    }

    boolean editableCol(String col) {
        String k = colKey(col);
        return k.equals("QPROP:Element:name") || k.equals("QPROP:Element:Id") || k.equals("QPROP:Element:Text") || k.equals("QPROP:Element:documentation");
    }

    final class TModel extends AbstractTableModel {
        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return cols.size(); }
        @Override public String getColumnName(int c) { return colName(cols.get(c)); }
        @Override public Object getValueAt(int r, int c) { return value(r, c); }
        @Override public boolean isCellEditable(int r, int c) {
            if (app.project == null || !app.project.isZip || r >= rows.size()) return false;
            Row row = rows.get(r);
            if (row.pkg) return colKey(cols.get(c)).equals("QPROP:Element:name");
            String k = colKey(cols.get(c));
            if ((k.endsWith(":Id") || k.endsWith(":Text")) && !m.reqById.containsKey(row.id)) return false;
            return editableCol(cols.get(c));
        }
        @Override public void setValueAt(Object v, int r, int c) {
            if (r >= rows.size()) return;
            String nv = String.valueOf(v).trim(), old = value(r, c);
            if (nv.equals(old.trim())) return;
            Row row = rows.get(r);
            String k = colKey(cols.get(c));
            String id = row.id;
            Model.Req q = m.reqById.get(id);
            String label = m.label(id);
            SwingUtilities.invokeLater(() -> {
                switch (k) {
                    case "QPROP:Element:name":
                        if (nv.isEmpty()) { app.flash("Le nom ne peut pas être vide.", true); return; }
                        app.apply(t -> Edits.rename(t, id, nv), "« " + label + " » renommé en « " + nv + " »");
                        break;
                    case "QPROP:Element:Id":
                        app.apply(t -> Edits.setReq(t, id, null, nv, q.text == null ? "" : q.text, null), "Id de « " + label + " » : " + nv);
                        break;
                    case "QPROP:Element:Text":
                        app.apply(t -> Edits.setReq(t, id, null, q.rid == null ? "" : q.rid, nv, null), "Texte de « " + label + " » modifié");
                        break;
                    case "QPROP:Element:documentation":
                        app.apply(t -> Edits4.setDoc(t, id, nv), "Documentation de « " + label + " » modifiée");
                        break;
                    default:
                }
            });
        }
    }

    // ------------------------------------------------------------------ actions

    String newOwner() {
        if (!scope.isEmpty()) return scope.split("\\s+")[0];
        // table à lignes explicites : le paquet de la première exigence
        for (Row r : rows) if (!r.pkg) { String o = Model.ownerId(m.byId.get(r.id).el); if (o != null) return o; }
        return null;
    }

    void addNew() {
        String owner = newOwner();
        if (owner == null) { app.flash("Impossible de savoir où créer l'exigence : la table n'a pas de portée.", true); return; }
        String rid = "";
        for (Model.Req q : m.reqs) if (q.rid != null && !q.rid.isEmpty()) { rid = Edits4.nextRid(m, q.rid); }
        String last = null;
        for (Row r : rows) if (!r.pkg && m.reqById.containsKey(r.id) && !m.reqById.get(r.id).rid.isEmpty()) last = m.reqById.get(r.id).rid;
        if (last != null) rid = Edits4.nextRid(m, last);
        JTextField id = new JTextField(rid, 10), name = new JTextField(28);
        JTextArea txt = new JTextArea(4, 28);
        txt.setLineWrap(true);
        txt.setWrapStyleWord(true);
        JPanel p = new JPanel(new java.awt.GridBagLayout());
        java.awt.GridBagConstraints g = new java.awt.GridBagConstraints();
        g.anchor = java.awt.GridBagConstraints.WEST;
        g.insets = new java.awt.Insets(3, 3, 3, 3);
        g.gridx = 0; g.gridy = 0; p.add(new JLabel("Id"), g); g.gridx = 1; p.add(id, g);
        g.gridx = 0; g.gridy = 1; p.add(new JLabel("Nom"), g); g.gridx = 1; p.add(name, g);
        g.gridx = 0; g.gridy = 2; g.anchor = java.awt.GridBagConstraints.NORTHWEST; p.add(new JLabel("Texte"), g); g.gridx = 1; p.add(new JScrollPane(txt), g);
        SwingUtilities.invokeLater(name::requestFocusInWindow);
        if (JOptionPane.showConfirmDialog(this, p, "Nouvelle exigence dans « " + dia.name + " »", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != 0) return;
        String n = name.getText().trim();
        if (n.isEmpty()) { app.flash("Donne un nom à l'exigence.", true); return; }
        String fid = id.getText().trim(), ft = txt.getText().trim(), diaId = dia.id;
        boolean expl = explicit;
        app.apply(t -> {
            String r = Edits.addReq(t, owner, "", n, ft, null);
            String nid = Edits.lastNew;
            r = Edits.setReq(r, nid, n, fid, ft, null);
            if (expl) r = Edits4.tableAddRow(r, diaId, nid);
            return r;
        }, "Exigence « " + n + " » ajoutée à la table");
    }

    void addExisting() {
        Set<String> here = new java.util.HashSet<>();
        for (Row r : rows) here.add(r.id);
        List<String> cand = new ArrayList<>();
        for (Model.Req q : m.reqs) if (!here.contains(q.id)) cand.add(q.id);
        if (cand.isEmpty()) { app.flash("Toutes les exigences sont déjà dans la table.", false); return; }
        cand.sort(Comparator.comparing(x -> Util.natKey(m.reqById.get(x).rid + " " + m.byId.get(x).name)));
        JList<String> list = new JList<>(cand.toArray(new String[0]));
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Model.Req q = m.reqById.get((String) v);
                return super.getListCellRendererComponent(l, (q.rid.isEmpty() ? "" : q.rid + "  ") + m.byId.get((String) v).name, i, s, f);
            }
        });
        list.setVisibleRowCount(16);
        JScrollPane s = new JScrollPane(list);
        s.setPreferredSize(new Dimension(460, 320));
        if (JOptionPane.showConfirmDialog(this, s, "Ajouter à « " + dia.name + " » (Ctrl+clic pour en choisir plusieurs)", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != 0) return;
        List<String> pick = list.getSelectedValuesList();
        if (pick.isEmpty()) return;
        String diaId = dia.id;
        boolean wasScope = !explicit && !scope.isEmpty();
        app.apply(t -> {
            for (String x : pick) t = Edits4.tableAddRow(wasScope ? forceExplicit(t, diaId) : t, diaId, x);
            return t;
        }, pick.size() + " exigence(s) ajoutée(s) à « " + dia.name + " »");
    }

    /** Une table définie par sa seule portée reçoit en plus une liste explicite (additionalElements). */
    static String forceExplicit(String t, String diaId) {
        for (int[] p : Edits.appsFor(t, diaId, null)) {
            Edits.Tag tag = Edits.parseTag(t, p[0]);
            if (!tag.name.endsWith(":DiagramTable")) continue;
            for (String[] a : tag.attrs) if (a[0].equals("additionalElements")) return t;
            return Edits.setAttr(t, p[0], "additionalElements", " ");
        }
        return t;
    }

    List<String> selectedIds() {
        List<String> out = new ArrayList<>();
        for (int r : table.getSelectedRows()) if (r < rows.size() && !rows.get(r).pkg) out.add(rows.get(r).id);
        return out;
    }

    void removeRows(boolean fromModel) {
        List<String> ids = selectedIds();
        if (ids.isEmpty()) { app.flash("Sélectionne d'abord une ou plusieurs lignes.", true); return; }
        if (!fromModel) {
            if (!explicit) { app.flash("Cette table affiche toutes les exigences de sa portée : déplace l'exigence ou supprime-la du modèle.", true); return; }
            String diaId = dia.id;
            app.apply(t -> { for (String x : ids) t = Edits4.tableRemoveRow(t, diaId, x); return t; }, ids.size() + " ligne(s) retirée(s) de « " + dia.name + " »");
            return;
        }
        if (ids.size() == 1) { Shortcuts.deleteFromModel(app, ids.get(0), true); return; }
        if (JOptionPane.showConfirmDialog(this, "Supprimer " + ids.size() + " exigences du modèle avec leurs liens ?", "Supprimer", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) != 0) return;
        for (String x : ids) if (app.model.byId.containsKey(x)) Shortcuts.deleteFromModel(app, x, false);
    }

    void copyTsv() {
        StringBuilder b = new StringBuilder();
        for (int c = 0; c < cols.size(); c++) b.append(c > 0 ? "\t" : "").append(colName(cols.get(c)));
        for (int r = 0; r < rows.size(); r++) {
            b.append('\n');
            for (int c = 0; c < cols.size(); c++) b.append(c > 0 ? "\t" : "").append(value(r, c).replaceAll("[\\t\\n\\r]+", " "));
        }
        App.copy(b.toString());
        app.flash("Table copiée : colle-la dans Excel.", false);
    }

    void pop(MouseEvent e) {
        if (!e.isPopupTrigger()) return;
        int r = table.rowAtPoint(e.getPoint());
        if (r >= 0 && !table.isRowSelected(r)) table.setRowSelectionInterval(r, r);
        JPopupMenu p = new JPopupMenu();
        boolean ed = app.project != null && app.project.isZip;
        if (r >= 0 && r < rows.size() && !rows.get(r).pkg) {
            String id = rows.get(r).id;
            p.add(DiagramCanvas.item("Propriétés", () -> app.props(id)));
            p.add(DiagramCanvas.item("Afficher dans l'arborescence", () -> app.tree.selectId(id)));
            AiTools.addMenu(p, app, id);
            if (ed) {
                p.addSeparator();
                int c = table.columnAtPoint(e.getPoint());
                if (c >= 0 && model.isCellEditable(r, c)) p.add(DiagramCanvas.item("Modifier « " + colName(cols.get(c)) + " »", () -> table.editCellAt(r, c)));
                if (explicit) p.add(DiagramCanvas.item("Retirer de la table", () -> removeRows(false)));
                p.add(DiagramCanvas.item("Supprimer du modèle", () -> removeRows(true)));
            }
        }
        if (ed) {
            if (p.getComponentCount() > 0) p.addSeparator();
            if (addBtn.isEnabled()) p.add(DiagramCanvas.item("Nouvelle exigence…", this::addNew));
            if (addExBtn.isEnabled()) p.add(DiagramCanvas.item("Ajouter des existantes…", this::addExisting));
        }
        p.add(DiagramCanvas.item("Copier pour Excel", this::copyTsv));
        p.add(DiagramCanvas.item("Exporter en PNG", app::exportPng));
        p.show(table, e.getX(), e.getY());
    }

    // ------------------------------------------------------------------ rendu

    static BufferedImage tableIcon() {
        BufferedImage im = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(1, 2, 14, 12);
        g.setColor(new Color(0x3C, 0x6E, 0xB4));
        g.fillRect(1, 2, 14, 4);
        g.setColor(new Color(0x6A, 0x74, 0x80));
        g.drawRect(1, 2, 13, 11);
        g.drawLine(1, 9, 14, 9);
        g.drawLine(6, 6, 6, 13);
        g.dispose();
        return im;
    }

    static void reqIcon(Graphics2D g, int x, int y) {
        g.setColor(R_FILL);
        g.fillRect(x, y, 13, 13);
        g.setColor(R_LINE);
        g.drawRect(x, y, 12, 12);
        g.setColor(R_TXT);
        g.setFont(new Font("Arial", Font.BOLD, 10));
        g.drawString("R", x + 3, y + 10);
    }

    static void pkgIcon(Graphics2D g, int x, int y) {
        g.setColor(new Color(0xF3, 0xD9, 0x8B));
        g.fillRect(x, y + 3, 14, 10);
        g.fillRect(x, y + 1, 6, 3);
        g.setColor(new Color(0xA7, 0x86, 0x2E));
        g.drawRect(x, y + 3, 13, 9);
        g.drawRect(x, y + 1, 5, 2);
    }

    final class HeadR extends JComponent implements TableCellRenderer {
        String text = "";
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) { text = String.valueOf(v); return this; }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setPaint(new java.awt.GradientPaint(0, 0, Color.WHITE, 0, getHeight(), HEAD));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(HEAD_B);
            g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            g.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
            g.setColor(INK);
            g.setFont(FH);
            java.awt.FontMetrics fm = g.getFontMetrics();
            String s = DiagramCanvasText.fit(fm, text, getWidth() - 10);
            int x = text.equals("#") ? (getWidth() - fm.stringWidth(s)) / 2 : 6;
            g.drawString(s, x, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
        }
    }

    final class CellR implements TableCellRenderer {
        final JTextArea area = new JTextArea();
        final NameCell name = new NameCell();
        CellR() {
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setFont(F);
            area.setBorder(new EmptyBorder(3, 5, 3, 5));
        }
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
            Row row = r < rows.size() ? rows.get(r) : null;
            String col = cols.get(c);
            Color bg = sel ? SEL : row != null && row.pkg ? PKG : col.equals("_NUMBER_") ? NUM : Color.WHITE;
            if (colKey(col).equals("QPROP:Element:name") && row != null) {
                name.text = String.valueOf(v);
                name.pkg = row.pkg;
                name.req = !row.pkg && m.reqById.containsKey(row.id);
                name.depth = row.depth;
                name.setBackground(bg);
                return name;
            }
            area.setText(String.valueOf(v));
            area.setBackground(bg);
            area.setForeground(col.equals("_NUMBER_") ? MUTED : INK);
            area.setFont(row != null && row.pkg ? FB : F);
            return area;
        }
    }

    final class NameCell extends JComponent {
        String text = "";
        boolean pkg, req;
        int depth;
        NameCell() { setOpaque(true); }
        @Override public Dimension getPreferredSize() {
            int w = Math.max(60, getWidth() - 30 - depth * 16);
            java.awt.FontMetrics fm = getFontMetrics(F);
            int lines = Math.max(1, (int) Math.ceil(fm.stringWidth(text) / (double) w));
            return new Dimension(100, Math.max(22, lines * (fm.getHeight()) + 6));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
            int x = 5 + depth * 16;
            if (pkg) pkgIcon(g, x, 4);
            else if (req) reqIcon(g, x, 4);
            x += 19;
            g.setFont(pkg ? FB : F);
            g.setColor(INK);
            java.awt.FontMetrics fm = g.getFontMetrics();
            int y = 4 + fm.getAscent();
            int maxW = getWidth() - x - 4;
            StringBuilder line = new StringBuilder();
            for (String w : text.split(" ")) {
                String t = line.length() == 0 ? w : line + " " + w;
                if (fm.stringWidth(t) > maxW && line.length() > 0) {
                    g.drawString(line.toString(), x, y);
                    y += fm.getHeight();
                    line = new StringBuilder(w);
                } else line = new StringBuilder(t);
            }
            g.drawString(line.toString(), x, y);
        }
    }

    final class CellE extends AbstractCellEditor implements TableCellEditor {
        final JTextArea area = new JTextArea();
        final JScrollPane wrap = new JScrollPane(area);
        CellE() {
            area.setLineWrap(true);
            area.setWrapStyleWord(true);
            area.setFont(F);
            area.setBorder(new EmptyBorder(3, 5, 3, 5));
            wrap.setBorder(BorderFactory.createLineBorder(new Color(0x2D, 0x73, 0xBB), 2));
            area.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "commit");
            area.getActionMap().put("commit", new javax.swing.AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) { stopCellEditing(); }
            });
            area.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, KeyEvent.SHIFT_DOWN_MASK), "insert-break");
            area.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancel");
            area.getActionMap().put("cancel", new javax.swing.AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) { cancelCellEditing(); }
            });
        }
        @Override public Object getCellEditorValue() { return area.getText(); }
        @Override public Component getTableCellEditorComponent(JTable t, Object v, boolean s, int r, int c) {
            area.setText(String.valueOf(v));
            SwingUtilities.invokeLater(() -> { area.requestFocusInWindow(); area.selectAll(); });
            int need = Math.max(t.getRowHeight(r), colKey(cols.get(c)).endsWith(":Text") ? 90 : 26);
            if (t.getRowHeight(r) < need) t.setRowHeight(r, need);
            return wrap;
        }
    }

    final class CritPane extends JComponent {
        @Override public Dimension getPreferredSize() { return new Dimension(200, 30 + 18 * Math.max(1, criteria.size())); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int x = 10, y = 2, w = getWidth() - 20, h = getHeight() - 6;
            g.setColor(new Color(0xF0, 0xF2, 0xF5));
            g.fillRoundRect(x, y, w, h, 6, 6);
            g.setColor(new Color(0xB9, 0xC0, 0xCA));
            g.setStroke(new BasicStroke(1f));
            g.drawRoundRect(x, y, w, h, 6, 6);
            g.setFont(FB);
            g.setColor(INK);
            g.drawString("Critères", x + 10, y + 17);
            g.setFont(F);
            int yy = y + 36;
            for (String[] c : criteria) {
                g.setColor(MUTED);
                g.drawString(c[0] + " :", x + 22, yy - 2);
                g.setColor(INK);
                g.drawString(c[1], x + 140, yy - 2);
                yy += 18;
            }
        }
    }

    /** Image PNG de la table (export). */
    BufferedImage render(double scale) {
        if (table.isEditing()) table.getCellEditor().cancelCellEditing();
        int w = Math.max(table.getWidth(), 600), hh = table.getTableHeader().getHeight() + table.getHeight();
        int th = title.getHeight() + crit.getHeight();
        BufferedImage im = new BufferedImage((int) ((w + 20) * scale), (int) ((hh + th + 20) * scale), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        g.scale(scale, scale);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w + 20, hh + th + 20);
        g.translate(0, 0);
        title.paint(g.create(0, 0, title.getWidth(), title.getHeight()));
        crit.paint(g.create(0, title.getHeight(), crit.getWidth(), crit.getHeight()));
        Graphics2D t = (Graphics2D) g.create(10, th + 4, w, hh);
        table.getTableHeader().paint(t);
        t.translate(0, table.getTableHeader().getHeight());
        table.paint(t);
        t.setColor(HEAD_B);
        t.drawRect(0, -table.getTableHeader().getHeight(), table.getWidth() - 1, hh - 1);
        g.dispose();
        return im;
    }

    // petit utilitaire de texte (ellipse)
    static final class DiagramCanvasText {
        static String fit(java.awt.FontMetrics fm, String s, int w) {
            if (fm.stringWidth(s) <= w) return s;
            while (s.length() > 1 && fm.stringWidth(s + "…") > w) s = s.substring(0, s.length() - 1);
            return s + "…";
        }
    }

}
