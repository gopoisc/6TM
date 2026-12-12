package sixtm;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.lang.invoke.StringConcatFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Map.Entry;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ToolTipManager;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import org.w3c.dom.Element;

final class MatrixPanel extends JPanel {
   static final List<String> EDIT_KINDS = List.of("DeriveReqt", "Satisfy", "Refine", "Verify", "Trace", "Allocate");
   static final Map<String, String> KIND_FR = Map.ofEntries(
      Map.entry("DeriveReqt", "deriveReqt — dérivée de"),
      Map.entry("Satisfy", "satisfy — satisfait"),
      Map.entry("Refine", "refine — raffine"),
      Map.entry("Verify", "verify — vérifie"),
      Map.entry("Trace", "trace"),
      Map.entry("Include", "include"),
      Map.entry("Extend", "extend"),
      Map.entry("Abstraction", "abstraction"),
      Map.entry("Dependency", "dépendance"),
      Map.entry("Usage", "usage"),
      Map.entry("Realization", "réalisation"),
      Map.entry("Copy", "copy"),
      Map.entry("Allocate", "allocate"),
      Map.entry("Association", "association")
   );
   static final Color C_DER = sixtm.Util.hex("#1f5fbf");
   static final Color C_SAT = sixtm.Util.hex("#2f8a3e");
   static final Color C_REF = sixtm.Util.hex("#7b4fbf");
   static final Color C_OTH = sixtm.Util.hex("#5d6878");
   static final int CW = 26;
   static final int CH = 24;
   static final int RW = 330;
   static final int HH = 160;
   final sixtm.App app;
   final JComboBox<String[]> kind = new JComboBox<>();
   final JCheckBox reqOnly = new JCheckBox("Exigences seulement", true);
   final JCheckBox allReqs = new JCheckBox("Toutes les exigences");
   final JLabel legend = new JLabel();
   final JPanel cfgBar = new JPanel(new FlowLayout(0, 10, 4));
   final sixtm.MatrixPanel.Grid grid = new sixtm.MatrixPanel.Grid();
   final sixtm.MatrixPanel.ColHead colHead = new sixtm.MatrixPanel.ColHead();
   final sixtm.MatrixPanel.RowHead rowHead = new sixtm.MatrixPanel.RowHead();
   final JScrollPane sp;
   List<String> rows = new ArrayList<>();
   List<String> cols = new ArrayList<>();
   Map<String, List<String[]>> cells = new HashMap<>();
   String curKind = "*";
   sixtm.Model.Dia cfg;
   List<String> cfgKinds = List.of();
   private boolean filling;
   static final Map<String, String> SYSML_TYPES = Map.of(
      "_11_5EAPbeta_be00301_1147873190330_159934_2220",
      "req",
      "_19_0beta_8c4028a_1491909612801_342688_5361",
      "req",
      "_11_5EAPbeta_be00301_1147424179914_458922_958",
      "block"
   );

   void applyTheme() {
      this.setBackground(sixtm.Theme.bg());
      this.cfgBar.setBackground(sixtm.Theme.cfgBg());
      this.cfgBar.setBorder(new CompoundBorder(new EmptyBorder(0, 10, 6, 10), new LineBorder(sixtm.Theme.cfgLine())));
      this.sp.setBorder(new CompoundBorder(new EmptyBorder(0, 10, 10, 10), new LineBorder(sixtm.Theme.line())));
      this.sp.getViewport().setBackground(sixtm.Theme.tableBg());
      this.legend.setForeground(sixtm.Theme.muted());
      this.repaint();
   }

   MatrixPanel(sixtm.App var1) {
      super(new BorderLayout());
      this.app = var1;
      JPanel var2 = new JPanel(new sixtm.WrapLayout(0, 8, 6));
      var2.setOpaque(false);
      this.kind.setRenderer(new DefaultListCellRenderer() {
         @Override
         public Component getListCellRendererComponent(JList<?> var1, Object var2, int var3, boolean var4, boolean var5) {
            return super.getListCellRendererComponent(var1, var2 == null ? "" : ((String[])var2)[1], var3, var4, var5);
         }
      });
      JButton var3 = new JButton("Copier pour Excel");
      this.reqOnly.setOpaque(false);
      this.allReqs.setOpaque(false);
      var2.add(this.kind);
      var2.add(this.reqOnly);
      var2.add(this.allReqs);
      var2.add(this.legend);
      var2.add(var3);
      this.cfgBar.setVisible(false);
      JPanel var4 = new JPanel(new BorderLayout());
      var4.setOpaque(false);
      var4.add(var2, "North");
      var4.add(this.cfgBar, "South");
      this.add(var4, "North");
      this.sp = new JScrollPane(this.grid);
      this.sp.setColumnHeaderView(this.colHead);
      this.sp.setRowHeaderView(this.rowHead);
      JPanel var5 = new JPanel(new BorderLayout()) {
         @Override
         protected void paintComponent(Graphics var1) {
            var1.setColor(sixtm.Theme.tableBg());
            var1.fillRect(0, 0, this.getWidth(), this.getHeight());
            var1.setColor(sixtm.Theme.muted());
            var1.setFont(this.getFont().deriveFont(11.0F));
            var1.drawString("SOURCE ↓ · CIBLE →", 10, this.getHeight() - 10);
            var1.setColor(sixtm.Theme.line());
            var1.drawLine(0, this.getHeight() - 1, this.getWidth(), this.getHeight() - 1);
            var1.drawLine(this.getWidth() - 1, 0, this.getWidth() - 1, this.getHeight());
         }
      };
      this.sp.setCorner("UPPER_LEFT_CORNER", var5);
      this.sp.getVerticalScrollBar().setUnitIncrement(24);
      this.sp.getHorizontalScrollBar().setUnitIncrement(26);
      this.add(this.sp, "Center");
      this.kind.addActionListener(var1x -> {
         if (!this.filling) {
            this.cfg = null;
            String[] var2x = (String[])this.kind.getSelectedItem();
            this.curKind = var2x == null ? "*" : var2x[0];
            this.compute();
         }
      });
      this.reqOnly.addActionListener(var1x -> this.compute());
      this.allReqs.addActionListener(var1x -> this.compute());
      var3.addActionListener(var1x -> this.copyTsv());
   }

   void refresh() {
      sixtm.Model var1 = this.app.model;
      this.filling = true;
      TreeMap<String,Integer> var2 = new TreeMap();

      for (sixtm.Model.Rel var4 : var1.rels) {
         if (!var4.kind.equals("Transition") && !var4.kind.equals("Generalization")) {
            var2.merge(var4.kind, 1, Integer::sum);
         }
      }

      if (this.app.project.isZip) {
         for (String var8 : EDIT_KINDS) {
            var2.putIfAbsent(var8, 0);
         }
      }

      ArrayList<Map.Entry<String,Integer>> var7 = new ArrayList(var2.entrySet());
      var7.sort((var0, var1x) -> (Integer)var1x.getValue() - (Integer)var0.getValue());
      this.kind.removeAllItems();
      this.kind.addItem(new String[]{"*", "Tous les liens de traçabilité"});

      for (Entry var5 : (Iterable<Entry>)(Iterable)(var7)) {
         this.kind.addItem(new String[]{(String)var5.getKey(), KIND_FR.getOrDefault(var5.getKey(), (String)var5.getKey()) + "  (" + var5.getValue() + ")"});
      }

      String var10 = this.curKind.equals("*") && var2.getOrDefault("DeriveReqt", 0) > 0 && this.rows.isEmpty() ? "DeriveReqt" : this.curKind;

      for (int var11 = 0; var11 < this.kind.getItemCount(); var11++) {
         if (this.kind.getItemAt(var11)[0].equals(var10)) {
            this.kind.setSelectedIndex(var11);
         }
      }

      this.curKind = ((String[])this.kind.getSelectedItem())[0];
      this.filling = false;
      if (this.cfg != null) {
         sixtm.Model.Dia var12 = var1.dia(this.cfg.id);
         if (var12 != null) {
            this.openCfg(var12);
            return;
         }

         this.cfg = null;
      }

      this.compute();
   }

   void compute() {
      this.cfgBar.setVisible(this.cfg != null);
      this.kind.setEnabled(this.cfg == null);
      this.reqOnly.setEnabled(this.cfg == null);
      this.allReqs.setEnabled(this.cfg == null);
      if (this.cfg != null) {
         this.layoutGrid();
      } else {
         sixtm.Model var1 = this.app.model;
         String var2 = this.curKind;
         boolean var3 = this.reqOnly.isSelected();
         boolean var4 = this.allReqs.isSelected() && !var2.equals("*");
         LinkedHashSet var5 = new LinkedHashSet();
         LinkedHashSet var6 = new LinkedHashSet();
         this.cells = new HashMap<>();

         for (sixtm.Model.Rel var8 : var1.rels) {
            if (var2.equals("*") ? sixtm.Model.TRACE_KINDS.contains(var8.kind) : var8.kind.equals(var2)) {
               for (String var10 : var8.from) {
                  for (String var12 : var8.to) {
                     if (var10 != null
                        && var12 != null
                        && (!var3 || var8.kind.equals("Satisfy") || var1.reqById.containsKey(var10) && var1.reqById.containsKey(var12))
                        && (!var3 || !var8.kind.equals("Satisfy") || var1.reqById.containsKey(var12))) {
                        var5.add(var10);
                        var6.add(var12);
                        this.cells.computeIfAbsent(var10 + "|" + var12, var0 -> new ArrayList<>()).add(new String[]{var8.kind, var8.id});
                     }
                  }
               }
            }
         }

         if (var4) {
            for (sixtm.Model.Req var16 : var1.reqs) {
               var6.add(var16.id);
            }

            if (var2.equals("Satisfy")) {
               for (sixtm.Model.El var17 : var1.byId.values()) {
                  if (var17.st().equals("Class") && var1.hasSt(var17.id, "Block")) {
                     var5.add(var17.id);
                  }
               }
            } else {
               for (sixtm.Model.Req var18 : var1.reqs) {
                  var5.add(var18.id);
               }
            }
         }

         this.rows = this.sorted(var5);
         this.cols = this.sorted(var6);
         this.layoutGrid();
      }
   }

   List<String> sorted(Collection<String> var1) {
      ArrayList<String> var2 = new ArrayList();

      for (String var4 : var1) {
         if (this.app.model.byId.containsKey(var4)) {
            var2.add(var4);
         }
      }

      var2.sort(Comparator.comparing(var1x -> sixtm.Util.natKey(this.app.model.treeLabel(var1x))));
      return var2;
   }

   boolean editable() {
      return this.cfg == null && this.app.project.isZip && EDIT_KINDS.contains(this.curKind);
   }

   void layoutGrid() {
      int var1 = 0;

      for (List var3 : this.cells.values()) {
         var1 += var3.size();
      }

      this.legend
         .setText(
            "<html><span style='color:"
               + hx(kcol("DeriveReqt"))
               + "'>↗</span> deriveReqt &nbsp; <span style='color:"
               + hx(kcol("Satisfy"))
               + "'>✓</span> satisfy &nbsp; <span style='color:"
               + hx(kcol("Refine"))
               + "'>◇</span> refine &nbsp; "
               + var1
               + " liens · "
               + this.rows.size()
               + " × "
               + this.cols.size()
               + (this.editable() ? " · clic sur une case = ajouter / retirer" : "")
               + "</html>"
         );
      this.grid.setPreferredSize(new Dimension(Math.max(1, this.cols.size() * 26), Math.max(1, this.rows.size() * 24)));
      this.colHead.setPreferredSize(new Dimension(Math.max(1, this.cols.size() * 26), 160));
      this.rowHead.setPreferredSize(new Dimension(330, Math.max(1, this.rows.size() * 24)));
      this.grid.revalidate();
      this.colHead.revalidate();
      this.rowHead.revalidate();
      this.repaint();
   }

   static boolean typeTest(sixtm.Model var0, String var1, String var2) {
      if (var1 != null && !var1.isEmpty()) {
         String var3 = var1.replaceAll("^.*#", "");
         String var4 = SYSML_TYPES.get(var3);
         if ("req".equals(var4)) {
            return var0.reqById.containsKey(var2);
         } else if ("block".equals(var4)) {
            return var0.hasSt(var2, "Block");
         } else if (!var1.contains("UML.xmi#")) {
            return false;
         } else {
            sixtm.Model.El var5 = var0.byId.get(var2);
            return var5 != null && var5.type.equals("uml:" + var3);
         }
      } else {
         return true;
      }
   }

   static boolean inScopes(sixtm.Model var0, String var1, List<String> var2) {
      if (var2.isEmpty()) {
         return true;
      } else {
         sixtm.Model.El var3 = var0.byId.get(var1);

         for (org.w3c.dom.Node var4 = var3 == null ? null : var3.el; var4 instanceof Element; var4 = var4.getParentNode()) {
            String var5 = ((Element)var4).getAttribute("xmi:id");
            if (!var5.isEmpty() && var2.contains(var5)) {
               return true;
            }
         }

         return false;
      }
   }

   static List<String> critKinds(String var0) {
      ArrayList var1 = new ArrayList();
      if (var0 == null) {
         return var1;
      } else {
         Matcher var2 = Pattern.compile("key=\"name\">\\s*<value>([^<]+)</value>").matcher(var0);

         while (var2.find()) {
            String var3 = var2.group(1).trim().replaceAll("\\s+", "");
            if (!var3.equals("Query") && !var3.equals("Union")) {
               var1.add(var3);
            }
         }

         return var1;
      }
   }

   void openCfg(sixtm.Model.Dia var1) {
      this.cfg = var1;
      sixtm.Model var2 = this.app.model;
      sixtm.Model.St var3 = var1.cfg.get("DependencyMatrix");
      sixtm.Model.St var4 = var1.cfg.get("MatrixFilter");
      Map<String,String> var5 = var3 == null ? Map.of() : var3.tv;
      Map<String,String> var6 = var4 == null ? Map.of() : var4.tv;
      this.cfgKinds = critKinds((String)var5.get("dependencyCriteria"));
      HashSet var7 = new HashSet<>(this.cfgKinds);
      List<String> var8 = var6.getOrDefault("rowScope", "").isEmpty() ? List.of() : Arrays.asList(((String)var6.get("rowScope")).split("\\s+"));
      List<String> var9 = var6.getOrDefault("columnScope", "").isEmpty() ? List.of() : Arrays.asList(((String)var6.get("columnScope")).split("\\s+"));
      List<String> var10 = var4 == null ? List.of() : var4.multi.getOrDefault("rowElementType", List.of());
      List<String> var11 = var4 == null ? List.of() : var4.multi.getOrDefault("columnElementType", List.of());
      String var12 = var5.getOrDefault("direction", "Row to column");
      Predicate<String> var13 = var3x -> (var10.isEmpty() || var10.stream().anyMatch(var2xx -> typeTest(var2, var2xx, var3x))) && inScopes(var2, var3x, var8);
      Predicate<String> var14 = var3x -> (var11.isEmpty() || var11.stream().anyMatch(var2xx -> typeTest(var2, var2xx, var3x))) && inScopes(var2, var3x, var9);
      LinkedHashSet var15 = new LinkedHashSet();
      LinkedHashSet var16 = new LinkedHashSet();
      this.cells = new HashMap<>();

      for (sixtm.Model.Rel var18 : var2.rels) {
         if (var7.isEmpty() || var7.contains(var18.kind)) {
            String var19 = var18.f();
            String var20 = var18.t();
            if (var19 != null && var20 != null) {
               if (!var12.equals("Column to row") && var13.test(var19) && var14.test(var20)) {
                  var15.add(var19);
                  var16.add(var20);
                  this.cells.computeIfAbsent(var19 + "|" + var20, var0 -> new ArrayList<>()).add(new String[]{var18.kind, var18.id});
               }

               if (!var12.equals("Row to column") && var13.test(var20) && var14.test(var19)) {
                  var15.add(var20);
                  var16.add(var19);
                  this.cells.computeIfAbsent(var20 + "|" + var19, var0 -> new ArrayList<>()).add(new String[]{var18.kind, var18.id});
               }
            }
         }
      }

      if (var5.getOrDefault("showElements", "All").equals("All")) {
         for (String var23 : var2.byId.keySet()) {
            if ((!var10.isEmpty() || !var8.isEmpty()) && var13.test(var23)) {
               var15.add(var23);
            }

            if ((!var11.isEmpty() || !var9.isEmpty()) && var14.test(var23)) {
               var16.add(var23);
            }
         }
      }

      this.rows = this.sorted(var15);
      this.cols = this.sorted(var16);
      this.cfgBar.removeAll();
      this.cfgBar
         .add(
            new JLabel(
               "<html>Matrice Cameo <b>« "
                  + sixtm.ReqPanel.esc(var1.name)
                  + " »</b> · liens : "
                  + (this.cfgKinds.isEmpty() ? "tous" : String.join(", ", this.cfgKinds))
                  + "</html>"
            )
         );
      JButton var22 = new JButton("Revenir à la matrice libre");
      var22.addActionListener(var1x -> {
         this.cfg = null;
         this.compute();
      });
      this.cfgBar.add(var22);
      this.compute();
   }

   void cellClick(int var1, int var2) {
      if (var1 >= 0 && var2 >= 0 && var1 < this.rows.size() && var2 < this.cols.size()) {
         String var3 = this.rows.get(var1);
         String var4 = this.cols.get(var2);
         if (this.editable() && !var3.equals(var4)) {
            List var5 = this.cells.get(var3 + "|" + var4);
            sixtm.Model var6 = this.app.model;
            String var7 = this.curKind;
            if (var5 != null) {
               ArrayList var8 = new ArrayList();

               for (String[] var10 : (Iterable<String[]>)(Iterable)(var5)) {
                  if (var10[0].equals(var7)) {
                     var8.add(var10[1]);
                  }
               }

               for (String var12 : (Iterable<String>)(Iterable)(var8)) {
                  if (var6.elemDiagrams.containsKey(var12)) {
                     this.app.flash("Ce lien est dessiné dans un diagramme : supprime-le dans Cameo.", true);
                     return;
                  }
               }

               this.app.apply(var1x -> sixtm.Edits.deleteIds(var1x, var8), "Lien " + var7 + " retiré : " + var6.label(var3) + " → " + var6.label(var4));
            } else {
               this.app
                  .apply(
                     var4x -> sixtm.Edits.addLink(var4x, var6, var7, var3, var4), "Lien " + var7 + " ajouté : " + var6.label(var3) + " → " + var6.label(var4)
                  );
            }
         } else {
            this.app.select(var3);
         }
      }
   }

   void copyTsv() {
      sixtm.Model var1 = this.app.model;
      StringBuilder var2 = new StringBuilder();

      for (String var4 : this.cols) {
         var2.append('\t').append(var1.label(var4));
      }

      for (String var12 : this.rows) {
         var2.append('\n').append(var1.label(var12));

         for (String var6 : this.cols) {
            List var7 = this.cells.get(var12 + "|" + var6);
            var2.append('\t');
            if (var7 != null) {
               ArrayList var8 = new ArrayList();

               for (String[] var10 : (Iterable<String[]>)(Iterable)(var7)) {
                  var8.add(var10[0]);
               }

               var2.append(String.join("/", var8));
            }
         }
      }

      sixtm.App.copy(var2.toString().replaceAll("[ \\t]*\\n", "\n"));
      this.app.flash("Matrice copiée : colle-la dans Excel.", false);
   }

   static String glyph(String var0) {
      return switch (var0) {
         case "DeriveReqt", "Trace" -> "↗";
         case "Satisfy" -> "✓";
         case "Refine" -> "◇";
         case "Verify" -> "V";
         default -> "●";
      };
   }

   static Color kcol(String var0) {
      boolean var1 = sixtm.Theme.dark;

      return switch (var0) {
         case "DeriveReqt" -> var1 ? sixtm.Util.hex("#7ea6ff") : C_DER;
         case "Satisfy" -> var1 ? sixtm.Util.hex("#6fcf7f") : C_SAT;
         case "Refine" -> var1 ? sixtm.Util.hex("#b79cf0") : C_REF;
         default -> var1 ? sixtm.Util.hex("#9aa4b3") : C_OTH;
      };
   }

   static String hx(Color var0) {
      return String.format("#%02x%02x%02x", var0.getRed(), var0.getGreen(), var0.getBlue());
   }

   String rowLabel(String var1) {
      sixtm.Model.Req var2 = this.app.model.reqById.get(var1);
      return var2 != null && !var2.rid.isEmpty() ? var2.rid + "  " + var2.name : this.app.model.label(var1);
   }

   final class ColHead extends JComponent {
      ColHead() {
         this.setOpaque(true);
         this.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent var1) {
               int var2 = var1.getX() / 26;
               if (var2 >= 0 && var2 < MatrixPanel.this.cols.size()) {
                  if (var1.getClickCount() == 2) {
                     MatrixPanel.this.app.props(MatrixPanel.this.cols.get(var2));
                  } else {
                     MatrixPanel.this.app.select(MatrixPanel.this.cols.get(var2));
                  }
               }
            }
         });
      }

      @Override
      protected void paintComponent(Graphics var1) {
         Graphics2D var2 = (Graphics2D)var1;
         sixtm.DiagramCanvas.hints(var2);
         var2.setColor(sixtm.Theme.tableBg());
         var2.fillRect(0, 0, this.getWidth(), this.getHeight());
         var2.setFont(new Font("Dialog", 0, 11));
         FontMetrics var3 = var2.getFontMetrics();

         for (int var4 = 0; var4 < MatrixPanel.this.cols.size(); var4++) {
            String var5 = MatrixPanel.this.rowLabel(MatrixPanel.this.cols.get(var4));

            while (var3.stringWidth(var5) > 148 && var5.length() > 3) {
               var5 = var5.substring(0, var5.length() - 2);
            }

            if (!var5.equals(MatrixPanel.this.rowLabel(MatrixPanel.this.cols.get(var4)))) {
               var5 = var5 + "…";
            }

            AffineTransform var6 = var2.getTransform();
            var2.translate(var4 * 26 + 13 + 4, 154);
            var2.rotate(-Math.PI / 2);
            var2.setColor(sixtm.Theme.ink());
            var2.drawString(var5, 0, 0);
            var2.setTransform(var6);
            var2.setColor(sixtm.Theme.line2());
            var2.drawLine(var4 * 26, 0, var4 * 26, 160);
         }

         var2.setColor(sixtm.Theme.line());
         var2.drawLine(0, 159, this.getWidth(), 159);
      }
   }

   final class Grid extends JComponent {
      int hr = -1;
      int hc = -1;

      Grid() {
         this.setOpaque(true);
         ToolTipManager.sharedInstance().registerComponent(this);
         MouseAdapter var2 = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent var1) {
               MatrixPanel.this.cellClick(var1.getY() / 24, var1.getX() / 26);
            }

            @Override
            public void mouseMoved(MouseEvent var1) {
               Grid.this.hr = var1.getY() / 24;
               Grid.this.hc = var1.getX() / 26;
               Grid.this.repaint();
               MatrixPanel.this.rowHead.repaint();
            }

            @Override
            public void mouseExited(MouseEvent var1) {
               Grid.this.hr = Grid.this.hc = -1;
               Grid.this.repaint();
               MatrixPanel.this.rowHead.repaint();
            }
         };
         this.addMouseListener(var2);
         this.addMouseMotionListener(var2);
      }

      @Override
      public String getToolTipText(MouseEvent var1) {
         int var2 = var1.getY() / 24;
         int var3 = var1.getX() / 26;
         if (var2 >= 0 && var3 >= 0 && var2 < MatrixPanel.this.rows.size() && var3 < MatrixPanel.this.cols.size()) {
            List var4 = MatrixPanel.this.cells.get(MatrixPanel.this.rows.get(var2) + "|" + MatrixPanel.this.cols.get(var3));
            String var5 = MatrixPanel.this.app.model.label(MatrixPanel.this.rows.get(var2))
               + "  →  "
               + MatrixPanel.this.app.model.label(MatrixPanel.this.cols.get(var3));
            return var4 == null
               ? (MatrixPanel.this.editable() ? "Ajouter «" + MatrixPanel.this.curKind + "» : " + var5 : null)
               : var5 + "  «" + ((String[])var4.get(0))[0] + "»";
         } else {
            return null;
         }
      }

      @Override
      protected void paintComponent(Graphics var1) {
         Graphics2D var2 = (Graphics2D)var1;
         sixtm.DiagramCanvas.hints(var2);
         var2.setColor(sixtm.Theme.tableBg());
         var2.fillRect(0, 0, this.getWidth(), this.getHeight());
         Rectangle var3 = var2.getClipBounds();
         int var4 = Math.max(0, var3.y / 24);
         int var5 = Math.min(MatrixPanel.this.rows.size(), (var3.y + var3.height) / 24 + 1);
         int var6 = Math.max(0, var3.x / 26);
         int var7 = Math.min(MatrixPanel.this.cols.size(), (var3.x + var3.width) / 26 + 1);
         var2.setFont(new Font("Dialog", 1, 13));

         for (int var8 = var4; var8 < var5; var8++) {
            if (var8 == this.hr) {
               var2.setColor(sixtm.Theme.dark ? new Color(126, 166, 255, 28) : new Color(31, 95, 191, 18));
               var2.fillRect(0, var8 * 24, this.getWidth(), 24);
            }

            for (int var9 = var6; var9 < var7; var9++) {
               List var10 = MatrixPanel.this.cells.get(MatrixPanel.this.rows.get(var8) + "|" + MatrixPanel.this.cols.get(var9));
               if (var10 != null) {
                  // flèche de dépendance, comme dans les matrices Cameo
                  sixtm.CameoMatrix.arrow(var2, var9 * 26 + 5, var8 * 24 + 4, sixtm.Theme.dark ? sixtm.Util.hex("#7ea6ff") : sixtm.CameoMatrix.ARROW, false);
                  if (var10.size() > 1) {
                     var2.setFont(new Font("Arial", 1, 9));
                     var2.drawString(String.valueOf(var10.size()), var9 * 26 + 18, var8 * 24 + 21);
                  }
               }

               if (MatrixPanel.this.editable() && var8 == this.hr && var9 == this.hc) {
                  var2.setColor(sixtm.Theme.accent());
                  var2.setStroke(new BasicStroke(2.0F));
                  var2.drawRect(var9 * 26 + 1, var8 * 24 + 1, 24, 22);
               }
            }
         }

         var2.setColor(sixtm.Theme.dark ? sixtm.Theme.line2() : sixtm.CameoMatrix.GRID);
         var2.setStroke(new BasicStroke(1.0F));

         for (int var14 = var4; var14 <= var5; var14++) {
            var2.drawLine(0, var14 * 24, MatrixPanel.this.cols.size() * 26, var14 * 24);
         }

         for (int var15 = var6; var15 <= var7; var15++) {
            var2.drawLine(var15 * 26, 0, var15 * 26, MatrixPanel.this.rows.size() * 24);
         }
      }
   }

   final class RowHead extends JComponent {
      RowHead() {
         this.setOpaque(true);
         this.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent var1) {
               int var2 = var1.getY() / 24;
               if (var2 >= 0 && var2 < MatrixPanel.this.rows.size()) {
                  if (var1.getClickCount() == 2) {
                     MatrixPanel.this.app.props(MatrixPanel.this.rows.get(var2));
                  } else {
                     MatrixPanel.this.app.select(MatrixPanel.this.rows.get(var2));
                  }
               }
            }
         });
      }

      @Override
      protected void paintComponent(Graphics var1) {
         Graphics2D var2 = (Graphics2D)var1;
         sixtm.DiagramCanvas.hints(var2);
         var2.setColor(sixtm.Theme.tableBg());
         var2.fillRect(0, 0, this.getWidth(), this.getHeight());
         Font var3 = new Font("Dialog", 0, 12);
         Font var4 = new Font("Monospaced", 0, 11);

         for (int var5 = 0; var5 < MatrixPanel.this.rows.size(); var5++) {
            if (var5 == MatrixPanel.this.grid.hr) {
               var2.setColor(sixtm.Theme.dark ? new Color(126, 166, 255, 28) : new Color(31, 95, 191, 18));
               var2.fillRect(0, var5 * 24, this.getWidth(), 24);
            }

            String var6 = MatrixPanel.this.rows.get(var5);
            sixtm.Model.Req var7 = MatrixPanel.this.app.model.reqById.get(var6);
            int var8 = 10;
            if (var7 != null && !var7.rid.isEmpty()) {
               var2.setFont(var4);
               var2.setColor(sixtm.Theme.muted());
               var2.drawString(var7.rid, var8, var5 * 24 + 16);
               var8 += var2.getFontMetrics().stringWidth(var7.rid) + 8;
            }

            var2.setFont(var3);
            var2.setColor(var6.equals(MatrixPanel.this.app.selRef) ? sixtm.Theme.accent() : sixtm.Theme.ink());
            String var9 = var7 != null ? var7.name : MatrixPanel.this.app.model.label(var6);
            FontMetrics var10 = var2.getFontMetrics();

            while (var10.stringWidth(var9) > 330 - var8 - 8 && var9.length() > 3) {
               var9 = var9.substring(0, var9.length() - 2);
            }

            if (!var9.equals(var7 != null ? var7.name : MatrixPanel.this.app.model.label(var6))) {
               var9 = var9 + "…";
            }

            var2.drawString(var9, var8, var5 * 24 + 16);
            var2.setColor(sixtm.Theme.line2());
            var2.drawLine(0, (var5 + 1) * 24, this.getWidth(), (var5 + 1) * 24);
         }

         var2.setColor(sixtm.Theme.line());
         var2.drawLine(this.getWidth() - 1, 0, this.getWidth() - 1, this.getHeight());
      }
   }
}
