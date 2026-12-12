package sixtm;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.ChangeEvent;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.TableColumnModelEvent;
import javax.swing.event.TableColumnModelListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumnModel;
import org.w3c.dom.Element;

final class ReqPanel extends JPanel {
   static final Color RICON = sixtm.Util.hex("#ffd9dd");
   static final Color RICON_B = sixtm.Util.hex("#c49ca1");
   private JScrollPane sp;
   static final Font CELL = new Font("Arial", 0, 13);
   final sixtm.App app;
   final JTextField search = new sixtm.HintField("Chercher une exigence (Id, nom, texte)…", 28);
   final JComboBox<String> type = new JComboBox<>();
   final JLabel count = new JLabel();
   final JPanel cfgBar = new JPanel(new FlowLayout(0, 10, 4));
   final JTable table = new JTable();
   List<String> rows = new ArrayList<>();
   List<String> cols = new ArrayList<>();
   sixtm.Model.Dia cfg;
   private boolean filling;
   static final Map<String, String> COLNAMES = new LinkedHashMap<>();
   static final String[] DEFAULT_COLS;

   void applyTheme() {
      this.setBackground(sixtm.Theme.bg());
      this.cfgBar.setBackground(sixtm.Theme.cfgBg());
      this.cfgBar.setBorder(new CompoundBorder(new EmptyBorder(0, 10, 6, 10), new LineBorder(sixtm.Theme.cfgLine())));
      this.table.setGridColor(sixtm.Theme.grid());
      this.table.setBackground(sixtm.Theme.tableBg());
      this.table.setForeground(sixtm.Theme.ink());
      this.table.setSelectionBackground(sixtm.Theme.select());
      this.table.setSelectionForeground(sixtm.Theme.ink());
      this.sp.getViewport().setBackground(sixtm.Theme.tableBg());
      this.sp.setBorder(new CompoundBorder(new EmptyBorder(0, 10, 10, 10), new LineBorder(sixtm.Theme.line())));
      this.table.getTableHeader().repaint();
      this.repaint();
   }

   ReqPanel(final sixtm.App var1) {
      super(new BorderLayout());
      this.app = var1;
      JPanel var2 = new JPanel(new sixtm.WrapLayout(0, 8, 6));
      var2.setOpaque(false);
      this.search.putClientProperty("JTextField.placeholderText", "Chercher une exigence (Id, nom, texte)…");
      this.search.setToolTipText("Chercher une exigence (Id, nom, texte)");
      JButton var3 = new JButton("Copier pour Excel");
      var2.add(this.search);
      var2.add(this.type);
      var2.add(this.count);
      var2.add(var3);
      this.cfgBar.setVisible(false);
      JPanel var4 = new JPanel(new BorderLayout());
      var4.setOpaque(false);
      var4.add(var2, "North");
      var4.add(this.cfgBar, "South");
      this.add(var4, "North");
      this.table.setFont(CELL);
      this.table.setShowGrid(true);
      this.table.setFillsViewportHeight(true);
      this.table.setRowHeight(24);
      this.table.setAutoCreateRowSorter(false);
      JTableHeader var5 = this.table.getTableHeader();
      var5.setDefaultRenderer(new DefaultTableCellRenderer() {
         @Override
         public Component getTableCellRendererComponent(JTable var1, Object var2, boolean var3, boolean var4, int var5, int var6) {
            super.getTableCellRendererComponent(var1, var2, var3, var4, var5, var6);
            this.setHorizontalAlignment(0);
            this.setBackground(sixtm.Theme.tableHead());
            this.setForeground(sixtm.Theme.ink());
            this.setFont(sixtm.ReqPanel.CELL);
            this.setBorder(new MatteBorder(0, 0, 1, 1, sixtm.Theme.grid()));
            this.setPreferredSize(new Dimension(10, 28));
            return this;
         }
      });
      this.table.setDefaultRenderer(Object.class, new sixtm.ReqPanel.CellRenderer());
      this.sp = new JScrollPane(this.table);
      this.add(this.sp, "Center");
      this.search.getDocument().addDocumentListener(new DocumentListener() {
         @Override
         public void insertUpdate(DocumentEvent var1) {
            ReqPanel.this.draw();
         }

         @Override
         public void removeUpdate(DocumentEvent var1) {
            ReqPanel.this.draw();
         }

         @Override
         public void changedUpdate(DocumentEvent var1) {
            ReqPanel.this.draw();
         }
      });
      this.type.addActionListener(var1x -> {
         if (!this.filling) {
            this.draw();
         }
      });
      var3.addActionListener(var1x -> this.copyTsv());
      this.table.addMouseListener(new MouseAdapter() {
         @Override
         public void mouseClicked(MouseEvent var1x) {
            int var2 = ReqPanel.this.table.rowAtPoint(var1x.getPoint());
            if (var2 >= 0 && var2 < ReqPanel.this.rows.size()) {
               if (var1x.getClickCount() == 2) {
                  var1.props(ReqPanel.this.rows.get(var2));
               } else {
                  var1.select(ReqPanel.this.rows.get(var2));
               }
            }
         }
      });
      this.table.addComponentListener(new ComponentAdapter() {
         @Override
         public void componentResized(ComponentEvent var1) {
            SwingUtilities.invokeLater(ReqPanel.this::heights);
         }
      });
      this.table.getColumnModel().addColumnModelListener(new TableColumnModelListener() {
         @Override
         public void columnAdded(TableColumnModelEvent var1) {
         }

         @Override
         public void columnRemoved(TableColumnModelEvent var1) {
         }

         @Override
         public void columnMoved(TableColumnModelEvent var1) {
         }

         @Override
         public void columnSelectionChanged(ListSelectionEvent var1) {
         }

         @Override
         public void columnMarginChanged(ChangeEvent var1) {
            SwingUtilities.invokeLater(ReqPanel.this::heights);
         }
      });
   }

   void refresh() {
      this.filling = true;
      String var1 = (String)this.type.getSelectedItem();
      this.type.removeAllItems();
      this.type.addItem("Tous les types");
      TreeSet var2 = new TreeSet();

      for (sixtm.Model.Req var4 : this.app.model.reqs) {
         var2.add(var4.type);
      }

      for (String var7 : (Iterable<String>)(Iterable)(var2)) {
         this.type.addItem(var7);
      }

      if (var1 != null) {
         this.type.setSelectedItem(var1);
      }

      this.filling = false;
      if (this.cfg != null) {
         sixtm.Model.Dia var6 = this.app.model.dia(this.cfg.id);
         if (var6 != null) {
            this.openCfg(var6);
            return;
         }

         this.cfg = null;
      }

      this.draw();
   }

   void openCfg(sixtm.Model.Dia var1) {
      this.cfg = var1;
      sixtm.Model var2 = this.app.model;
      Map var3 = var1.cfg;
      sixtm.Model.St var4 = (sixtm.Model.St)var3.get("DiagramTable");
      ArrayList var5 = var4 != null && var4.multi.containsKey("columnIds")
         ? new ArrayList<>(var4.multi.get("columnIds"))
         : new ArrayList<>(List.of("_NUMBER_", "QPROP:Element:Id", "QPROP:Element:name", "QPROP:Element:Text"));
      if (var4 != null && var4.multi.containsKey("hideColumns")) {
         var5.removeAll(var4.multi.get("hideColumns"));
      }

      this.cols = var5;
      ArrayList var6 = new ArrayList();
      if (var4 != null && var4.multi.containsKey("rowElements")) {
         for (String var8 : var4.multi.get("rowElements")) {
            if (var2.byId.containsKey(var8)) {
               var6.add(var8);
            }
         }
      }

      if (var6.isEmpty() && var4 != null) {
         List var15 = var4.multi.getOrDefault("rowElementType", List.of());
         String var17 = var4.tv.getOrDefault("scope", "");

         for (String var10 : var2.byId.keySet()) {
            boolean var11 = false;

            for (String var13 : (Iterable<String>)(Iterable)(var15)) {
               if (sixtm.MatrixPanel.typeTest(var2, var13, var10)) {
                  var11 = true;
               }
            }

            if (var11 && sixtm.MatrixPanel.inScopes(var2, var10, var17.isEmpty() ? List.of() : Arrays.asList(var17.split("\\s+")))) {
               var6.add(var10);
            }
         }
      }

      String var16 = var4 != null && var4.multi.containsKey("sort") ? var4.multi.get("sort").get(0) : "";
      if (var16.contains("name^Asc")) {
         var6.sort(Comparator.comparing(var1x -> sixtm.Util.natKey(var2.byId.get(var1x).name)));
      } else if (this.cols.contains("QPROP:Element:Id")) {
         var6.sort(Comparator.comparing(var1x -> sixtm.Util.natKey(var2.reqById.containsKey(var1x) ? var2.reqById.get(var1x).rid : "")));
      }

      this.rows = var6;
      this.cfgBar.removeAll();
      JLabel var18 = new JLabel("<html>Tableau Cameo <b>« " + esc(var1.name) + " »</b> · " + var6.size() + " lignes</html>");
      JButton var19 = new JButton("Revenir à la liste des exigences");
      var19.addActionListener(var1x -> {
         this.cfg = null;
         this.draw();
      });
      this.cfgBar.add(var18);
      this.cfgBar.add(var19);
      this.cfgBar.setVisible(true);
      this.search.setEnabled(false);
      this.type.setEnabled(false);
      String[] var20 = new String[this.cols.size()];

      for (int var21 = 0; var21 < var20.length; var21++) {
         var20[var21] = COLNAMES.getOrDefault(this.cols.get(var21), this.cols.get(var21).replace("QPROP:Element:", ""));
      }

      Object[][] var22 = new Object[this.rows.size()][this.cols.size()];

      for (int var23 = 0; var23 < this.rows.size(); var23++) {
         for (int var25 = 0; var25 < this.cols.size(); var25++) {
            var22[var23][var25] = this.cell(this.cols.get(var25), this.rows.get(var23), var23);
         }
      }

      this.setModel(var20, var22);
      this.count.setText(this.rows.size() + " lignes");
      int[] var24 = new int[this.cols.size()];

      for (int var26 = 0; var26 < var24.length; var26++) {
         String var14 = this.cols.get(var26);
         var24[var26] = var14.equals("_NUMBER_")
            ? 36
            : (var14.endsWith(":Id") ? 80 : (var14.endsWith("STEREOTYPES") ? 230 : (var14.endsWith(":name") ? 300 : (var14.endsWith(":Text") ? 420 : 160))));
      }

      this.applyWidths(var24);
   }

   static String esc(String var0) {
      return var0.replace("&", "&amp;").replace("<", "&lt;");
   }

   Object cell(String var1, String var2, int var3) {
      sixtm.Model var4 = this.app.model;
      sixtm.Model.Req var5 = var4.reqById.get(var2);
      sixtm.Model.El var6 = var4.byId.get(var2);
      switch (var1) {
         case "_NUMBER_":
            return String.valueOf(var3 + 1);
         case "QPROP:Element:Id":
            return var5 == null ? "" : var5.rid;
         case "QPROP:Element:APPLIED_STEREOTYPES":
            ArrayList var14 = new ArrayList();

            for (sixtm.Model.St var16 : var4.st(var2)) {
               if (!sixtm.Model.HIDE_ST.matcher(var16.name).find()) {
                  boolean var12 = var16.prefix.equals("sysml") || var16.prefix.equals("StandardProfile");
                  var14.add(
                     new String[]{
                        var12 ? var16.name : var4.stNames.getOrDefault(var16.name, var16.name),
                        var12 ? "[" + var6.st() + "]" : "[Element]",
                        var16.name.equals("Requirement") ? "R" : ""
                     }
                  );
               }
            }

            return new sixtm.ReqPanel.Stereo(var14);
         case "QPROP:Element:name":
            return new sixtm.ReqPanel.Named(var6.name.isEmpty() ? var4.label(var2) : var6.name, var5 != null);
         case "QPROP:Element:Text":
            return var5 == null ? "" : var5.text;
         case "QPROP:Element:owner":
            String var13 = sixtm.Model.ownerId(var6.el);
            return var13 == null ? "" : var4.label(var13);
         case "QPROP:Element:RefinedBy":
            return this.ids(var4.relsOf(var2, "Refine", false));
         case "QPROP:Element:TracedTo":
            return this.ids(var4.relsOf(var2, "Trace", true));
         case "QPROP:Element:SatisfiedBy":
            return this.ids(var4.relsOf(var2, "Satisfy", false));
         case "QPROP:Element:DerivedFrom":
            return this.ids(var4.relsOf(var2, "DeriveReqt", true));
         case "QPROP:Element:Derived":
            return this.ids(var4.relsOf(var2, "DeriveReqt", false));
         case "QPROP:Element:VerifiedBy":
            return this.ids(var4.relsOf(var2, "Verify", false));
         case "QPROP:Element:documentation":
            StringBuilder var9 = new StringBuilder();

            for (Element var11 : sixtm.Model.children(var6.el)) {
               if (var11.getTagName().equals("ownedComment") && !var11.getAttribute("body").startsWith(sixtm.Sources.TAG)) {
                  var9.append(sixtm.Util.stripHtml(var11.getAttribute("body"))).append(' ');
               }
            }

            return var9.toString().trim();
         default:
            return "";
      }
   }

   String ids(List<String> var1) {
      ArrayList var2 = new ArrayList();

      for (String var4 : var1) {
         sixtm.Model.Req var5 = this.app.model.reqById.get(var4);
         var2.add(var5 != null && !var5.rid.isEmpty() ? var5.rid : this.app.model.label(var4));
      }

      return String.join(", ", var2);
   }

   void draw() {
      if (this.cfg == null) {
         this.cfgBar.setVisible(false);
         this.search.setEnabled(true);
         this.type.setEnabled(true);
         sixtm.Model var1 = this.app.model;
         if (var1 != null) {
            String var2 = this.search.getText().trim().toLowerCase();
            String var3 = (String)this.type.getSelectedItem();
            boolean var4 = var3 == null || var3.equals("Tous les types");
            this.rows = new ArrayList<>();
            ArrayList<Object[]> var5 = new ArrayList();

            for (sixtm.Model.Req var7 : var1.reqs) {
               if ((var4 || var7.type.equals(var3)) && (var2.isEmpty() || (var7.rid + " " + var7.name + " " + var7.text).toLowerCase().contains(var2))) {
                  this.rows.add(var7.id);
                  var5.add(
                     new Object[]{
                        var7.rid.isEmpty() ? "—" : var7.rid,
                        var7.name,
                        var7.type,
                        var7.text,
                        this.ids(var1.relsOf(var7.id, "DeriveReqt", true)),
                        this.ids(var1.relsOf(var7.id, "DeriveReqt", false)),
                        this.ids(var1.relsOf(var7.id, "Satisfy", false))
                     }
                  );
               }
            }

            this.setModel(DEFAULT_COLS, var5.toArray(new Object[0][]));
            this.count.setText(this.rows.size() + " / " + var1.reqs.size());
            this.applyWidths(new int[]{70, 220, 110, 420, 110, 160, 120});
         }
      }
   }

   private void setModel(String[] var1, Object[][] var2) {
      this.table.setModel(new DefaultTableModel(var2, var1) {
         @Override
         public boolean isCellEditable(int var1, int var2) {
            return false;
         }
      });
   }

   private void applyWidths(int[] var1) {
      TableColumnModel var2 = this.table.getColumnModel();

      for (int var3 = 0; var3 < Math.min(var1.length, var2.getColumnCount()); var3++) {
         var2.getColumn(var3).setPreferredWidth(var1[var3]);
      }

      SwingUtilities.invokeLater(this::heights);
   }

   void heights() {
      for (int var1 = 0; var1 < this.table.getRowCount(); var1++) {
         int var2 = 24;

         for (int var3 = 0; var3 < this.table.getColumnCount(); var3++) {
            Component var4 = this.table.prepareRenderer(this.table.getCellRenderer(var1, var3), var1, var3);
            var4.setSize(this.table.getColumnModel().getColumn(var3).getWidth(), 32767);
            var2 = Math.max(var2, var4.getPreferredSize().height + 6);
         }

         if (this.table.getRowHeight(var1) != var2) {
            this.table.setRowHeight(var1, var2);
         }
      }
   }

   void copyTsv() {
      StringBuilder var1 = new StringBuilder();

      for (int var2 = 0; var2 < this.table.getColumnCount(); var2++) {
         var1.append(var2 > 0 ? "\t" : "").append(this.table.getColumnName(var2));
      }

      for (int var4 = 0; var4 < this.table.getRowCount(); var4++) {
         var1.append('\n');

         for (int var3 = 0; var3 < this.table.getColumnCount(); var3++) {
            var1.append(var3 > 0 ? "\t" : "").append(String.valueOf(this.table.getValueAt(var4, var3)).replaceAll("[\\t\\n]+", " "));
         }
      }

      sixtm.App.copy(var1.toString());
      this.app.flash("Tableau copié : colle-le dans Excel.", false);
   }

   static {
      String[][] var0 = new String[][]{
         {"_NUMBER_", "#"},
         {"QPROP:Element:Id", "Id"},
         {"QPROP:Element:APPLIED_STEREOTYPES", "Stéréotype appliqué"},
         {"QPROP:Element:name", "Nom"},
         {"QPROP:Element:Text", "Texte"},
         {"QPROP:Element:owner", "Propriétaire"},
         {"QPROP:Element:RefinedBy", "Raffinée par"},
         {"QPROP:Element:TracedTo", "Tracée vers"},
         {"QPROP:Element:SatisfiedBy", "Satisfaite par"},
         {"QPROP:Element:DerivedFrom", "Dérivée de"},
         {"QPROP:Element:Derived", "Dérivées"},
         {"QPROP:Element:VerifiedBy", "Vérifiée par"},
         {"QPROP:Element:documentation", "Documentation"},
         {"QPROP:Element:source", "Source"},
         {"QPROP:Element:Master", "Maître"},
         {"QPROP:Element:verifyMethod", "Méthode de vérification"},
         {"QPROP:Element:risk", "Risque"}
      };

      for (String[] var4 : var0) {
         COLNAMES.put(var4[0], var4[1]);
      }

      DEFAULT_COLS = new String[]{"Id", "Nom", "Type", "Énoncé", "Dérivée de", "Filles", "Satisfaite par"};
   }

   static final class CellRenderer implements TableCellRenderer {
      final JTextArea area = new JTextArea();
      final sixtm.ReqPanel.StereoCell st = new sixtm.ReqPanel.StereoCell();

      CellRenderer() {
         this.area.setLineWrap(true);
         this.area.setWrapStyleWord(true);
         this.area.setFont(sixtm.ReqPanel.CELL);
         this.area.setBorder(new EmptyBorder(3, 6, 3, 6));
         this.area.setOpaque(true);
      }

      @Override
      public Component getTableCellRendererComponent(JTable var1, Object var2, boolean var3, boolean var4, int var5, int var6) {
         Color var7 = var3 ? sixtm.Theme.select() : sixtm.Theme.tableBg();
         if (!(var2 instanceof sixtm.ReqPanel.Stereo) && !(var2 instanceof sixtm.ReqPanel.Named)) {
            this.area.setText(var2 == null ? "" : var2.toString());
            this.area.setBackground(var7);
            this.area.setForeground(sixtm.Theme.ink());
            return this.area;
         } else {
            this.st.value = var2;
            this.st.setBackground(var7);
            return this.st;
         }
      }
   }

   static record Named(String name, boolean req) {
      @Override
      public String toString() {
         return this.name;
      }
   }

   static record Stereo(List<String[]> lines) {
      @Override
      public String toString() {
         StringBuilder var1 = new StringBuilder();

         for (String[] var3 : this.lines) {
            var1.append(var3[0]).append(' ').append(var3[1]).append(' ');
         }

         return var1.toString().trim();
      }
   }

   static final class StereoCell extends JComponent {
      Object value;

      StereoCell() {
         this.setOpaque(true);
         this.setFont(sixtm.ReqPanel.CELL);
      }

      @Override
      public Dimension getPreferredSize() {
         int var1 = this.value instanceof sixtm.ReqPanel.Stereo ? Math.max(1, ((sixtm.ReqPanel.Stereo)this.value).lines().size()) : 1;
         return new Dimension(100, var1 * 22 + 4);
      }

      @Override
      protected void paintComponent(Graphics var1) {
         Graphics2D var2 = (Graphics2D)var1;
         sixtm.DiagramCanvas.hints(var2);
         var2.setColor(this.getBackground());
         var2.fillRect(0, 0, this.getWidth(), this.getHeight());
         var2.setFont(sixtm.ReqPanel.CELL);
         FontMetrics var3 = var2.getFontMetrics();
         if (this.value instanceof sixtm.ReqPanel.Named var9) {
            int var10 = (this.getHeight() + var3.getAscent()) / 2 - 2;
            byte var11 = 6;
            if (var9.req()) {
               ricon(var2, var11, var10 - 11);
               var11 += 18;
            }

            var2.setColor(sixtm.Theme.ink());
            var2.drawString(var9.name(), var11, var10);
         } else {
            sixtm.ReqPanel.Stereo var4 = (sixtm.ReqPanel.Stereo)this.value;
            byte var5 = 18;

            for (String[] var7 : var4.lines()) {
               int var8 = 6;
               if (!var7[2].isEmpty()) {
                  ricon(var2, var8, var5 - 11);
               } else {
                  var2.setColor(sixtm.Theme.meta());
                  var2.drawString("«»", var8, var5);
               }

               var8 += 18;
               var2.setColor(sixtm.Theme.ink());
               var2.drawString(var7[0], var8, var5);
               var8 += var3.stringWidth(var7[0]) + 4;
               var2.setColor(sixtm.Theme.meta());
               var2.drawString(var7[1], var8, var5);
               var5 += 22;
            }
         }
      }

      static void ricon(Graphics2D var0, int var1, int var2) {
         var0.setColor(sixtm.ReqPanel.RICON);
         var0.fillRect(var1, var2, 13, 13);
         var0.setColor(sixtm.ReqPanel.RICON_B);
         var0.drawRect(var1, var2, 13, 13);
         var0.setColor(sixtm.Util.hex("#6b3a40"));
         var0.setFont(new Font("Arial", 1, 9));
         var0.drawString("R", var1 + 4, var2 + 10);
         var0.setFont(sixtm.ReqPanel.CELL);
      }
   }
}
