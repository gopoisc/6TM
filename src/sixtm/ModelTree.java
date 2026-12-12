package sixtm;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.TransferHandler;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeExpansionListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import org.w3c.dom.Element;

final class ModelTree extends JPanel {
   static final Set<String> TREE_TYPES = Set.of(
      "Package",
      "Model",
      "Profile",
      "Class",
      "Actor",
      "UseCase",
      "StateMachine",
      "State",
      "FinalState",
      "Interaction",
      "Activity",
      "Signal",
      "DataType",
      "Enumeration",
      "Component",
      "Interface",
      "Port",
      "Property",
      "Lifeline",
      "Collaboration",
      "InstanceSpecification",
      "Constraint"
   );
   static final Set<String> REL_TYPES = Set.of("Abstraction", "Dependency", "Usage", "Realization", "Association");
   final sixtm.App app;
   final JTextField filter = new sixtm.HintField("Filtrer le modèle…  (Ctrl+F)", 10);
   final JTree tree = new JTree(new DefaultTreeModel(new DefaultMutableTreeNode()));
   sixtm.ModelTree.TNode root;
   Set<String> expanded = new HashSet<>();
   private boolean quiet;
   private JPanel top;
   private JScrollPane sp;

   void applyTheme() {
      Color var1 = sixtm.Theme.panel();
      this.setBackground(var1);
      this.top.setBackground(var1);
      this.tree.setBackground(var1);
      this.sp.getViewport().setBackground(var1);
      this.sp.setBorder(new MatteBorder(1, 0, 0, 0, sixtm.Theme.line()));
      this.setBorder(new MatteBorder(0, 0, 0, 1, sixtm.Theme.line()));
      this.tree.repaint();
   }

   ModelTree(final sixtm.App var1) {
      super(new BorderLayout());
      this.app = var1;
      this.setMinimumSize(new Dimension(160, 100));
      this.filter.putClientProperty("JTextField.placeholderText", "Filtrer le modèle…");
      this.filter.setToolTipText("Filtrer le modèle (Ctrl+F)");
      this.top = new JPanel(new BorderLayout());
      this.top.setBorder(new EmptyBorder(8, 8, 8, 8));
      this.top.add(this.filter);
      this.add(this.top, "North");
      this.tree.setRootVisible(true);
      this.tree.setShowsRootHandles(true);
      this.tree.setRowHeight(22);
      this.tree.setBorder(new EmptyBorder(2, 4, 8, 4));
      this.tree.setCellRenderer(new DefaultTreeCellRenderer() {
         @Override
         public Component getTreeCellRendererComponent(JTree var1, Object var2, boolean var3, boolean var4, boolean var5, int var6, boolean var7) {
            super.getTreeCellRendererComponent(var1, var2, var3, var4, var5, var6, var7);
            if (((DefaultMutableTreeNode)var2).getUserObject() instanceof sixtm.ModelTree.TNode var9) {
               this.setIcon(sixtm.Icons.forKind(var9.cls, var9.txt));
               this.setText(var9.name);
               this.setToolTipText(var9.name);
            }

            return this;
         }
      });
      ToolTipManager.sharedInstance().registerComponent(this.tree);
      this.sp = new JScrollPane(this.tree);
      this.add(this.sp, "Center");
      this.filter.getDocument().addDocumentListener(new DocumentListener() {
         @Override
         public void insertUpdate(DocumentEvent var1) {
            ModelTree.this.refill();
         }

         @Override
         public void removeUpdate(DocumentEvent var1) {
            ModelTree.this.refill();
         }

         @Override
         public void changedUpdate(DocumentEvent var1) {
            ModelTree.this.refill();
         }
      });
      this.tree.addTreeExpansionListener(new TreeExpansionListener() {
         @Override
         public void treeExpanded(TreeExpansionEvent var1) {
            if (!ModelTree.this.quiet && ModelTree.this.filter.getText().isBlank()) {
               sixtm.ModelTree.TNode var2 = sixtm.ModelTree.node(var1.getPath());
               if (var2 != null) {
                  ModelTree.this.expanded.add(var2.id);
               }
            }
         }

         @Override
         public void treeCollapsed(TreeExpansionEvent var1) {
            if (!ModelTree.this.quiet && ModelTree.this.filter.getText().isBlank()) {
               sixtm.ModelTree.TNode var2 = sixtm.ModelTree.node(var1.getPath());
               if (var2 != null) {
                  ModelTree.this.expanded.remove(var2.id);
               }
            }
         }
      });
      this.tree.addMouseListener(new MouseAdapter() {
         @Override
         public void mousePressed(MouseEvent var1x) {
            if (var1x.isPopupTrigger()) {
               ModelTree.this.popup(var1x);
            }
         }

         @Override
         public void mouseReleased(MouseEvent var1x) {
            if (var1x.isPopupTrigger()) {
               ModelTree.this.popup(var1x);
            }
         }

         @Override
         public void mouseClicked(MouseEvent var1x) {
            if (SwingUtilities.isLeftMouseButton(var1x)) {
               TreePath var2 = ModelTree.this.tree.getPathForLocation(var1x.getX(), var1x.getY());
               if (var2 != null) {
                  sixtm.ModelTree.TNode var3 = sixtm.ModelTree.node(var2);
                  if (var3 != null) {
                     if (var1x.getClickCount() == 1) {
                        ModelTree.this.activate(var3);
                     } else if (var1x.getClickCount() == 2 && var3.dia == null && !var3.folder && var1.model.byId.containsKey(var3.id)) {
                        var1.props(var3.id);
                     }
                  }
               }
            }
         }
      });
      this.tree.addKeyListener(new KeyAdapter() {
         @Override
         public void keyPressed(KeyEvent var1x) {
            if (var1x.getKeyCode() == 10) {
               sixtm.ModelTree.TNode var2 = sixtm.ModelTree.node(ModelTree.this.tree.getSelectionPath());
               if (var2 != null) {
                  if (var2.dia == null && !var2.folder) {
                     var1.props(var2.id);
                  } else {
                     ModelTree.this.activate(var2);
                  }
               }

               var1x.consume();
            }
         }
      });
      this.tree
         .addTreeSelectionListener(
            var2 -> {
               if (!this.quiet) {
                  sixtm.ModelTree.TNode var3 = node(var2.getPath());
                  if (var3 != null
                     && var3.dia == null
                     && !var3.folder
                     && var1.model != null
                     && var1.model.byId.containsKey(var3.id)
                     && !var3.id.equals(var1.selRef)) {
                     var1.focusDia = false;
                     var1.selView = null;
                     var1.selRef = var3.id;
                     var1.propsPanel.show(var3.id);
                     var1.canvas.repaint();
                  }
               }
            }
         );
      this.tree.setDragEnabled(true);
      this.tree.setTransferHandler(new TransferHandler() {
         @Override
         public int getSourceActions(JComponent var1x) {
            return 1;
         }

         @Override
         protected Transferable createTransferable(JComponent var1x) {
            sixtm.ModelTree.TNode var2 = sixtm.ModelTree.node(ModelTree.this.tree.getSelectionPath());
            return var2 != null && var1.model != null && var1.model.placeable(var2.id) ? new StringSelection("sixtm:" + var2.id) : null;
         }
      });
   }

   static sixtm.ModelTree.TNode node(TreePath var0) {
      if (var0 == null) {
         return null;
      } else {
         Object var1 = ((DefaultMutableTreeNode)var0.getLastPathComponent()).getUserObject();
         return var1 instanceof sixtm.ModelTree.TNode ? (sixtm.ModelTree.TNode)var1 : null;
      }
   }

   void activate(sixtm.ModelTree.TNode var1) {
      if (var1.folder) {
         TreePath var2 = this.pathOf(var1.id);
         if (var2 != null) {
            if (this.tree.isExpanded(var2)) {
               this.tree.collapsePath(var2);
            } else {
               this.tree.expandPath(var2);
            }
         }
      } else if (var1.dia != null) {
         if ("matrix".equals(var1.dia.cfgKind)) {
            this.app.showMatrix(var1.dia);
         } else if ("table".equals(var1.dia.cfgKind)) {
            this.app.showTable(var1.dia);
         } else {
            this.app.openDiagram(var1.id, false);
            this.app.showDiagramTab();
         }
      } else {
         if (this.app.model.byId.containsKey(var1.id)) {
            this.app.focusDia = false;
            this.app.selView = null;
            this.app.select(var1.id);
         }
      }
   }

   void resetExpansion() {
      this.expanded = null;
   }

   void rebuild() {
      sixtm.Model var1 = this.app.model;
      HashMap<String, List<sixtm.Model.Dia>> var2 = new HashMap();

      for (sixtm.Model.Dia var4 : var1.diagrams) {
         if (var4.xml != null || var4.cfgKind != null) {
            var2.computeIfAbsent(var4.owner, var0 -> new ArrayList<>()).add(var4);
         }
      }

      String var5 = var1.modelEl.getAttribute("xmi:id");
      this.root = new sixtm.ModelTree.TNode();
      this.root.id = var5;
      this.root.o = var1.byId.get(var5);
      this.root.name = var1.modelEl.getAttribute("name").isEmpty() ? "Modèle" : var1.modelEl.getAttribute("name");
      this.root.cls = "pkg";
      this.root.txt = "P";
      ArrayList var6 = new ArrayList();
      this.walk(var1.modelEl, this.root, var6, var2);
      this.finish(this.root, var6, var2);
      if (this.expanded == null) {
         this.expanded = new HashSet<>();
         this.expanded.add(this.root.id);
      }

      this.refill();
   }

   private sixtm.ModelTree.TNode mk(String var1) {
      sixtm.Model var2 = this.app.model;
      sixtm.ModelTree.TNode var3 = new sixtm.ModelTree.TNode();
      var3.id = var1;
      var3.o = var2.byId.get(var1);
      var3.name = var2.treeLabel(var1);
      String[] var4 = this.icon(var3);
      var3.cls = var4[0];
      var3.txt = var4[1];
      return var3;
   }

   private void walk(Element var1, sixtm.ModelTree.TNode var2, List<sixtm.ModelTree.TNode> var3, Map<String, List<sixtm.Model.Dia>> var4) {
      for (Element var6 : sixtm.Model.children(var1)) {
         if (!var6.getTagName().equals("xmi:Extension")) {
            String var7 = var6.getAttribute("xmi:id");
            String var8 = sixtm.Util.shortType(var6.getAttribute("xmi:type"));
            if (!var7.isEmpty() && REL_TYPES.contains(var8) && var6.getTagName().equals("packagedElement")) {
               var3.add(this.mk(var7));
            } else if (var7.isEmpty()
               || !var8.equals("Comment")
               || !var6.getTagName().equals("ownedComment")
               || var2.o == null
               || !var2.o.type.equals("uml:Package") && !var2.o.type.equals("uml:Model")) {
               if (var7.isEmpty() || !TREE_TYPES.contains(var8) || var8.equals("Property") && var6.getAttribute("name").isEmpty()) {
                  this.walk(var6, var2, var3, var4);
               } else {
                  sixtm.ModelTree.TNode var9 = this.mk(var7);
                  ArrayList var10 = new ArrayList();
                  var2.kids.add(var9);
                  this.walk(var6, var9, var10, var4);
                  this.finish(var9, var10, var4);
               }
            } else {
               var2.kids.add(this.mk(var7));
            }
         }
      }
   }

   private void finish(sixtm.ModelTree.TNode var1, List<sixtm.ModelTree.TNode> var2, Map<String, List<sixtm.Model.Dia>> var3) {
      ArrayList var4 = new ArrayList();

      for (sixtm.Model.Dia var6 : var3.getOrDefault(var1.id, List.of())) {
         sixtm.ModelTree.TNode var7 = new sixtm.ModelTree.TNode();
         var7.id = var6.id;
         var7.name = var6.name;
         var7.dia = var6;
         var7.cls = "matrix".equals(var6.cfgKind) ? "mx" : ("table".equals(var6.cfgKind) ? "tbl" : "dia");
         var7.txt = "matrix".equals(var6.cfgKind) ? "M" : ("table".equals(var6.cfgKind) ? "T" : "D");
         var4.add(var7);
      }

      Comparator<sixtm.ModelTree.TNode> var10 = Comparator.comparing((sixtm.ModelTree.TNode var0) -> sixtm.Util.natKey(var0.name));
      var4.sort(var10);
      ArrayList var11 = new ArrayList();
      ArrayList var12 = new ArrayList();

      for (sixtm.ModelTree.TNode var9 : var1.kids) {
         if (var9.o == null || !var9.o.type.equals("uml:Package") && !var9.o.type.equals("uml:Model") && !var9.o.type.equals("uml:Profile")) {
            var12.add(var9);
         } else {
            var11.add(var9);
         }
      }

      var11.sort(var10);
      var12.sort(var10);
      ArrayList var13 = new ArrayList();
      if (!var2.isEmpty()) {
         sixtm.ModelTree.TNode var14 = new sixtm.ModelTree.TNode();
         var14.id = "rel:" + var1.id;
         var14.name = "Relations";
         var14.folder = true;
         var14.cls = "rel";
         var14.txt = "↗";
         var2.sort(var10);
         var14.kids.addAll(var2);
         var13.add(var14);
      }

      var13.addAll(var11);
      var13.addAll(var4);
      var13.addAll(var12);
      var1.kids.clear();
      var1.kids.addAll(var13);
   }

   String[] icon(sixtm.ModelTree.TNode var1) {
      sixtm.Model var2 = this.app.model;
      sixtm.Model.El var3 = var1.o;
      if (var3 == null) {
         return new String[]{"pkg", "P"};
      } else {
         String var4 = var3.st();
         if (var3.type.equals("uml:Comment")) {
            boolean var5 = var2.hasSt(var3.id, "Problem");
            boolean var7 = var2.hasSt(var3.id, "Rationale");
            return new String[]{"note", var5 ? "N·P" : (var7 ? "N·R" : "N")};
         } else if (REL_TYPES.contains(var4)) {
            return new String[]{"rel", var4.equals("Association") ? "As" : "↗"};
         } else if (var2.reqById.containsKey(var3.id)) {
            return new String[]{"req", "R"};
         } else {
            switch (var4) {
               case "Package":
               case "Model":
               case "Profile":
                  return new String[]{"pkg", "P"};
               case "Class":
                  return new String[]{"blk", var2.hasSt(var3.id, "Block") ? "B" : "C"};
               case "Actor":
                  return new String[]{"act", "A"};
               case "UseCase":
                  return new String[]{"uc", "UC"};
               case "StateMachine":
                  return new String[]{"st", "SM"};
               case "State":
               case "FinalState":
                  return new String[]{"st", "S"};
               case "Interaction":
                  return new String[]{"", "SD"};
               case "Property":
               case "Port":
                  return new String[]{"", "pr"};
               case "Lifeline":
                  return new String[]{"", "LL"};
               default:
                  return new String[]{"", var4.length() > 2 ? var4.substring(0, 2) : var4};
            }
         }
      }
   }

   void refill() {
      if (this.root != null) {
         String var1 = this.filter.getText().trim().toLowerCase();
         DefaultMutableTreeNode var2 = this.build(this.root, var1);
         if (var2 == null) {
            var2 = new DefaultMutableTreeNode(this.root);
         }

         this.quiet = true;
         this.tree.setModel(new DefaultTreeModel(var2));
         if (!var1.isEmpty()) {
            for (int var3 = 0; var3 < this.tree.getRowCount(); var3++) {
               this.tree.expandRow(var3);
            }
         } else {
            this.restore(var2);
         }

         this.quiet = false;
         if (this.app.selRef != null) {
            this.selectId(this.app.selRef);
         }
      }
   }

   private DefaultMutableTreeNode build(sixtm.ModelTree.TNode var1, String var2) {
      DefaultMutableTreeNode var3 = new DefaultMutableTreeNode(var1);

      for (sixtm.ModelTree.TNode var5 : var1.kids) {
         DefaultMutableTreeNode var6 = this.build(var5, var2);
         if (var6 != null) {
            var3.add(var6);
         }
      }

      if (var1.folder && var3.getChildCount() == 0) {
         return null;
      } else {
         return !var2.isEmpty() && var3.getChildCount() == 0 && !var1.name.toLowerCase().contains(var2) ? null : var3;
      }
   }

   private void restore(DefaultMutableTreeNode var1) {
      Enumeration var2 = var1.breadthFirstEnumeration();
      ArrayList var3 = new ArrayList();

      while (var2.hasMoreElements()) {
         DefaultMutableTreeNode var4 = (DefaultMutableTreeNode)var2.nextElement();
         sixtm.ModelTree.TNode var5 = (sixtm.ModelTree.TNode)var4.getUserObject();
         if (this.expanded.contains(var5.id)) {
            var3.add(new TreePath(var4.getPath()));
         }
      }

      for (TreePath var7 : (Iterable<TreePath>)(Iterable)(var3)) {
         this.tree.expandPath(var7);
      }
   }

   TreePath pathOf(String var1) {
      DefaultMutableTreeNode var2 = (DefaultMutableTreeNode)this.tree.getModel().getRoot();
      Enumeration var3 = var2.depthFirstEnumeration();

      while (var3.hasMoreElements()) {
         DefaultMutableTreeNode var4 = (DefaultMutableTreeNode)var3.nextElement();
         Object var5 = var4.getUserObject();
         if (var5 instanceof sixtm.ModelTree.TNode && ((sixtm.ModelTree.TNode)var5).id.equals(var1)) {
            return new TreePath(var4.getPath());
         }
      }

      return null;
   }

   void selectId(String var1) {
      TreePath var2 = this.pathOf(var1);
      if (var2 != null) {
         TreePath var3 = var2.getParentPath();
         if (var3 == null || this.tree.isVisible(var2)) {
            this.quiet = true;
            this.tree.setSelectionPath(var2);
            this.tree.scrollPathToVisible(var2);
            this.quiet = false;
         }
      }
   }

   void focusFilter() {
      this.filter.requestFocusInWindow();
      this.filter.selectAll();
   }

   private void popup(MouseEvent var1) {
      TreePath var2 = this.tree.getPathForLocation(var1.getX(), var1.getY());
      if (var2 != null) {
         this.tree.setSelectionPath(var2);
         sixtm.ModelTree.TNode var3 = node(var2);
         if (var3 != null) {
            JPopupMenu var4 = new JPopupMenu();
            JMenuItem var5 = new JMenuItem(sixtm.Util.truncate(var3.name, 60));
            var5.setEnabled(false);
            var4.add(var5);
            var4.addSeparator();
            if (var3.dia != null) {
               var4.add(sixtm.DiagramCanvas.item("Ouvrir", () -> this.activate(var3)));
            } else if (!var3.folder) {
               var4.add(sixtm.DiagramCanvas.item("Propriétés", () -> this.app.props(var3.id)));
               sixtm.Model.El var6 = this.app.model.byId.get(var3.id);
               if (this.app.project.isZip && var6 != null && (var6.type.equals("uml:Package") || var6.type.equals("uml:Model"))) {
                  var4.add(sixtm.DiagramCanvas.item("Nouvel élément / exigence…", () -> this.app.props(var3.id)));
               }

               if (this.app.project.isZip && var6 != null) {
                  var4.add(sixtm.DiagramCanvas.item("Nouveau diagramme ici…", () -> this.app.newDiagram(var3.id)));
               }

               if (this.app.model.placeable(var3.id) && this.app.diaEditable()) {
                  if (this.app.curData.views.containsKey(var3.id)) {
                     var4.add(sixtm.DiagramCanvas.item("Liens non tracés de cet élément…", () -> {
                        if (!this.app.editMode) {
                           this.app.setEditMode(true);
                        }

                        this.app.showDiagramTab();
                        this.app.showMissing(var3.id);
                     }));
                  } else {
                     var4.add(sixtm.DiagramCanvas.item("Placer sur « " + this.app.curDia.name + " »", () -> {
                        this.app.showDiagramTab();
                        Point2D var2x = this.app.canvas.toModel(new Point(this.app.canvas.getWidth() / 2, this.app.canvas.getHeight() / 2));
                        this.app.placeAt(var3.id, var2x.getX(), var2x.getY());
                     }));
                  }
               }

               sixtm.AiTools.addMenu(var4, this.app, var3.id);
               if (this.app.project.isZip) {
                  var4.addSeparator();
                  var4.add(sixtm.DiagramCanvas.item("Renommer (F2)", () -> {
                     this.app.select(var3.id);
                     sixtm.Shortcuts.rename(this.app);
                  }));
                  var4.add(sixtm.DiagramCanvas.item("Supprimer du modèle (Ctrl+D)", () -> {
                     this.app.select(var3.id);
                     sixtm.Shortcuts.deleteFromModel(this.app, var3.id, true);
                  }));
               }
            } else {
               var4.add(sixtm.DiagramCanvas.item("Déplier / replier", () -> this.activate(var3)));
            }

            var4.show(this.tree, var1.getX(), var1.getY());
         }
      }
   }

   static final class TNode {
      String id;
      String name;
      String cls;
      String txt;
      sixtm.Model.Dia dia;
      boolean folder;
      sixtm.Model.El o;
      final List<sixtm.ModelTree.TNode> kids = new ArrayList<>();

      @Override
      public String toString() {
         return this.name;
      }
   }
}
