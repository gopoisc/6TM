package sixtm;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import org.w3c.dom.Element;

final class PropsPanel extends JPanel implements Scrollable {
   static final Map<String, String> KIND_VERB = new LinkedHashMap<>();
   static final Set<String> NAMED_EDIT = Set.of(
      "Association",
      "Package",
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
      "Constraint",
      "Lifeline"
   );
   static final String[][] NEW_KINDS = new String[][]{
      {"Actor", "Acteur"}, {"Block", "Bloc"}, {"BlockExt", "Bloc « Système externe »"}, {"UseCase", "Cas d'utilisation"}, {"Package", "Paquetage"}
   };
   final sixtm.App app;
   final JScrollPane scroll;
   JTextField nameField;
   JTextArea nameArea;

   void applyTheme() {
      this.setBackground(sixtm.Theme.panel());
      this.scroll.setBorder(new MatteBorder(0, 1, 0, 0, sixtm.Theme.line()));
      this.scroll.getViewport().setBackground(sixtm.Theme.panel());
   }

   PropsPanel(sixtm.App var1) {
      this.app = var1;
      this.setLayout(new BoxLayout(this, 1));
      this.setBorder(new EmptyBorder(12, 14, 20, 14));
      this.scroll = new JScrollPane(this);
      this.scroll.getVerticalScrollBar().setUnitIncrement(16);
      this.scroll.setMinimumSize(new Dimension(220, 100));
      this.empty();
   }

   @Override
   public Dimension getPreferredScrollableViewportSize() {
      return this.getPreferredSize();
   }

   @Override
   public int getScrollableUnitIncrement(Rectangle var1, int var2, int var3) {
      return 16;
   }

   @Override
   public int getScrollableBlockIncrement(Rectangle var1, int var2, int var3) {
      return 120;
   }

   @Override
   public boolean getScrollableTracksViewportWidth() {
      return true;
   }

   @Override
   public boolean getScrollableTracksViewportHeight() {
      return false;
   }

   void empty() {
      this.removeAll();
      this.head(null);
      this.add(this.note("Double-clic sur un élément (ou clic droit → Propriétés) pour voir ses propriétés, ses liens et le modifier."));
      this.refreshUi();
   }

   private void refreshUi() {
      this.add(Box.createVerticalGlue());
      this.revalidate();
      this.repaint();
   }

   private void head(String var1) {
      JPanel var2 = new JPanel(new BorderLayout());
      var2.setOpaque(false);
      var2.setAlignmentX(0.0F);
      JLabel var3 = new JLabel(var1 == null ? "Propriétés" : var1);
      var3.setFont(new Font("Monospaced", 0, 11));
      var3.setForeground(sixtm.Theme.muted());
      JButton var4 = new JButton("×");
      var4.setToolTipText("Fermer le panneau (Échap)");
      var4.setMargin(new Insets(0, 6, 0, 6));
      var4.setFocusable(false);
      var4.addActionListener(var1x -> this.app.setPropsVisible(false));
      var2.add(var3, "Center");
      var2.add(var4, "East");
      var2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
      this.add(var2);
   }

   private JComponent title(String var1) {
      JTextArea var2 = text(var1);
      var2.setFont(var2.getFont().deriveFont(1, 16.0F));
      var2.setForeground(sixtm.Theme.ink());
      return var2;
   }

   static JTextArea text(String var0) {
      JTextArea var1 = new JTextArea(var0);
      var1.setLineWrap(true);
      var1.setWrapStyleWord(true);
      var1.setEditable(false);
      var1.setOpaque(false);
      var1.setBorder(null);
      var1.setFont(UIManager.getFont("Label.font"));
      var1.setAlignmentX(0.0F);
      return var1;
   }

   private JComponent note(String var1) {
      JTextArea var2 = text(var1);
      var2.setForeground(sixtm.Theme.muted());
      return var2;
   }

   private void section(String var1) {
      this.add(Box.createVerticalStrut(14));
      JLabel var2 = new JLabel(var1.toUpperCase());
      var2.setFont(var2.getFont().deriveFont(1, 11.0F));
      var2.setForeground(sixtm.Theme.muted());
      var2.setAlignmentX(0.0F);
      this.add(var2);
      this.add(Box.createVerticalStrut(5));
   }

   private void kv(String var1, String var2) {
      JPanel var3 = new JPanel(new BorderLayout(10, 0));
      var3.setOpaque(false);
      var3.setAlignmentX(0.0F);
      JLabel var4 = new JLabel(var1);
      var4.setFont(new Font("Monospaced", 0, 11));
      var4.setForeground(sixtm.Theme.muted());
      var4.setVerticalAlignment(1);
      var4.setPreferredSize(new Dimension(70, 18));
      var3.add(var4, "West");
      var3.add(text(var2), "Center");
      this.add(var3);
      this.add(Box.createVerticalStrut(3));
   }

   private JComponent link(String var1, final Runnable var2) {
      JLabel var3 = new JLabel("<html><span style='color:" + sixtm.MatrixPanel.hx(sixtm.Theme.link()) + "'>" + sixtm.ReqPanel.esc(var1) + "</span></html>");
      var3.setCursor(Cursor.getPredefinedCursor(12));
      var3.addMouseListener(new MouseAdapter() {
         @Override
         public void mouseClicked(MouseEvent var1) {
            var2.run();
         }
      });
      return var3;
   }

   private void relRow(String var1, String var2, Runnable var3, boolean var4) {
      JPanel var5 = new JPanel(new BorderLayout(6, 0));
      var5.setOpaque(false);
      var5.setAlignmentX(0.0F);
      var5.setBorder(new MatteBorder(0, 0, 1, 0, sixtm.Theme.line2()));
      JLabel var6 = new JLabel(var1);
      var6.setFont(new Font("Monospaced", 0, 10));
      var6.setForeground(sixtm.Theme.muted());
      var6.setPreferredSize(new Dimension(80, 18));
      var5.add(var6, "West");
      var5.add(this.link(this.app.model.label(var2), () -> this.app.select(var2)), "Center");
      if (var3 != null) {
         JButton var7 = new JButton("×");
         var7.setMargin(new Insets(0, 4, 0, 4));
         var7.setFocusable(false);
         var7.setEnabled(!var4);
         var7.setToolTipText(var4 ? "Dessiné dans un diagramme : à supprimer dans Cameo" : "Supprimer ce lien");
         var7.addActionListener(var1x -> var3.run());
         var5.add(var7, "East");
      }

      var5.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
      this.add(var5);
   }

   private void field(String var1, JComponent var2) {
      JLabel var3 = new JLabel(var1);
      var3.setForeground(sixtm.Theme.muted());
      var3.setAlignmentX(0.0F);
      this.add(Box.createVerticalStrut(6));
      this.add(var3);
      this.add(Box.createVerticalStrut(2));
      var2.setAlignmentX(0.0F);
      if (!(var2 instanceof JScrollPane)) {
         var2.setMaximumSize(new Dimension(Integer.MAX_VALUE, var2.getPreferredSize().height));
      }

      this.add(var2);
   }

   private JButton button(String var1, Runnable var2) {
      JButton var3 = new JButton(var1);
      var3.addActionListener(var1x -> var2.run());
      JPanel var4 = new JPanel(new FlowLayout(0, 0, 6));
      var4.setOpaque(false);
      var4.setAlignmentX(0.0F);
      var4.add(var3);
      var4.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
      this.add(var4);
      return var3;
   }

   private JScrollPane area(JTextArea var1) {
      var1.setLineWrap(true);
      var1.setWrapStyleWord(true);
      var1.setRows(4);
      JScrollPane var2 = new JScrollPane(var1);
      var2.setPreferredSize(new Dimension(100, 90));
      var2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
      return var2;
   }

   void show(String var1) {
      sixtm.Model var2 = this.app.model;
      sixtm.Model.El var3 = var2.byId.get(var1);
      this.removeAll();
      this.nameField = null;
      this.nameArea = null;
      if (var3 == null) {
         this.head(null);
         this.add(this.note("Élément introuvable dans ce modèle."));
         this.refreshUi();
      } else {
         sixtm.Model.Req var4 = var2.reqById.get(var1);
         String var5 = var3.st();
         List var6 = var2.stereoNames(var1);
         this.head(var5 + (var6.isEmpty() ? "" : "  «" + String.join(", ", var6) + "»"));
         this.add(this.title(var2.label(var1)));
         String var7 = var2.ownerPath(var1);
         if (!var7.isEmpty()) {
            this.add(this.note(var7));
         }

         if (var4 != null) {
            this.section("Exigence");
            if (!var4.rid.isEmpty()) {
               this.kv("Id", var4.rid);
            }

            this.kv("Type", var4.type);
            if (!var4.text.isEmpty()) {
               this.kv("Texte", var4.text);
            }
         }

         for (sixtm.Model.St var9 : var2.st(var1)) {
            if (!var9.tv.isEmpty() && !var9.name.equals("Requirement")) {
               this.section("«" + var9.name + "»");

               for (Entry var11 : var9.tv.entrySet()) {
                  String var12 = (String)var11.getKey();
                  if (!var12.equals("dependencyCriteria") && !var12.endsWith("Query")) {
                     String var13 = (String)var11.getValue();
                     this.kv(var12, var2.byId.containsKey(var13) ? var2.label(var13) : sixtm.Util.stripHtml(var13));
                  }
               }
            }
         }

         ArrayList var16 = new ArrayList();

         for (Element var20 : sixtm.Model.children(var3.el)) {
            if (var20.getTagName().equals("ownedComment") && !var20.getAttribute("body").startsWith(sixtm.Sources.TAG)) {
               String var23 = sixtm.Util.stripHtml(var20.getAttribute("body"));
               if (!var23.isEmpty()) {
                  var16.add(var23);
               }
            }
         }

         if (!var16.isEmpty()) {
            this.section("Documentation");

            for (String var21 : (Iterable<String>)(Iterable)(var16)) {
               this.add(text(var21));
            }
         }

         sixtm.Sources.Src srcIa = sixtm.Sources.byTarget(var2).get(var1);
         if (srcIa != null) {
            this.section("Source (IA)");
            this.add(text(srcIa.kind().equals("cdc") ? "« " + srcIa.quote() + " »" : sixtm.Sources.label(srcIa.kind()) + (srcIa.quote().isEmpty() ? "" : " : " + srcIa.quote())));
         }

         ArrayList var19 = new ArrayList();
         ArrayList var22 = new ArrayList();

         for (sixtm.Model.Rel var26 : var2.rels) {
            if (var26.from.contains(var1)) {
               var19.add(var26);
            }

            if (var26.to.contains(var1)) {
               var22.add(var26);
            }
         }

         this.relBlock("Liens sortants", var19, true);
         this.relBlock("Liens entrants", var22, false);
         List var25 = var2.elemDiagrams.getOrDefault(var1, List.of());
         if (!var25.isEmpty()) {
            this.section("Présent dans");

            for (sixtm.Model.Dia var28 : (Iterable<sixtm.Model.Dia>)(Iterable)(var25)) {
               JPanel var14 = new JPanel(new BorderLayout(6, 0));
               var14.setOpaque(false);
               var14.setAlignmentX(0.0F);
               JLabel var15 = new JLabel("diagramme");
               var15.setFont(new Font("Monospaced", 0, 10));
               var15.setForeground(sixtm.Theme.muted());
               var15.setPreferredSize(new Dimension(80, 18));
               var14.add(var15, "West");
               var14.add(this.link(var28.name, () -> {
                  this.app.openDiagram(var28.id, false);
                  this.app.showDiagramTab();
                  this.app.select(var1);
               }), "Center");
               var14.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
               this.add(var14);
            }
         }

         if (this.app.editMode && this.app.diaEditable() && var2.placeable(var1)) {
            this.section("Diagramme « " + this.app.curDia.name + " »");
            if (this.app.curData.views.containsKey(var1)) {
               this.button("Liens non tracés de cet élément…", () -> this.app.showMissing(var1));
            } else {
               this.button("Placer sur ce diagramme", () -> {
                  Point2D var2x = this.app.canvas.toModel(new Point(this.app.canvas.getWidth() / 2, this.app.canvas.getHeight() / 2));
                  this.app.placeAt(var1, var2x.getX(), var2x.getY());
               });
               this.add(this.note("Ou glisse-le depuis l'arborescence à l'endroit voulu."));
            }
         }

         if (this.app.project.isZip) {
            this.editForms(var1, var3, var4, var5, var25);
         }

         this.refreshUi();
      }
   }

   private void relBlock(String var1, List<sixtm.Model.Rel> var2, boolean var3) {
      if (!var2.isEmpty()) {
         this.section(var1 + " (" + var2.size() + ")");
         sixtm.Model var4 = this.app.model;

         for (sixtm.Model.Rel var6 : var2) {
            for (String var8 : var3 ? var6.to : var6.from) {
               String var9 = var6.kind.equals("Association") ? (var6.undirected ? "assoc. —" : "assoc. →") : var6.kind;
               Runnable var10 = null;
               boolean var11 = var4.elemDiagrams.containsKey(var6.id);
               if (this.app.project.isZip && (sixtm.Model.TRACE_KINDS.contains(var6.kind) || Set.of("Association", "Include", "Extend").contains(var6.kind))) {
                  ArrayList var12 = new ArrayList();
                  var12.add(var6.id);
                  if (var6.ends != null) {
                     var12.addAll(var6.ends);
                  }

                  var10 = () -> this.app
                        .apply(
                           var1xx -> sixtm.Edits.deleteIds(var1xx, var12),
                           "Lien " + var6.kind + " supprimé : " + var4.label(var6.f()) + " → " + var4.label(var6.t())
                        );
               }

               this.relRow(var9, var8, var10, var11);
            }
         }
      }
   }

   private void editForms(String var1, sixtm.Model.El var2, sixtm.Model.Req var3, String var4, List<sixtm.Model.Dia> var5) {
      sixtm.Model var6 = this.app.model;
      List var7 = var6.ieTypes();
      if (var4.equals("Comment")) {
         this.section("Modifier la note");
         JTextArea var8 = new JTextArea(var6.label(var1));
         var8.setRows(6);
         JScrollPane var9 = this.area(var8);
         var9.setPreferredSize(new Dimension(100, 140));
         var9.setMaximumSize(new Dimension(Integer.MAX_VALUE, 220));
         this.field("Texte", var9);
         this.nameArea = var8;
         this.button("Enregistrer la note", () -> {
            String var4x = var8.getText().trim();
            if (!var4x.equals(var6.label(var1))) {
               this.app.apply(var2xx -> sixtm.Edits.setComment(var2xx, var1, var4x), "Note modifiée");
            }
         });
      } else if (var4.equals("Transition")) {
         String[] var18 = var6.transParts(var2);
         this.section("Modifier la transition");
         JTextField var21 = new JTextField(var18[0]);
         JTextField var10 = new JTextField(var18[1]);
         JTextField var11 = new JTextField(var18[2]);
         this.nameField = var21;
         this.field("Déclencheur (événement)", var21);
         this.field("Garde  [condition]", var10);
         this.field("Effet  / action", var11);
         Runnable var12 = () -> this.app
               .apply(
                  var5xx -> sixtm.Edits.setTransition(var5xx, var6, var1, var21.getText(), var10.getText(), var11.getText()),
                  "Transition modifiée : "
                     + (var21.getText().trim()
                           + (var10.getText().isBlank() ? "" : " [" + var10.getText().trim() + "]")
                           + (var11.getText().isBlank() ? "" : " / " + var11.getText().trim()))
                        .trim()
               );
         var21.addActionListener(var1x -> var12.run());
         var10.addActionListener(var1x -> var12.run());
         var11.addActionListener(var1x -> var12.run());
         this.button("Enregistrer la transition", var12);
         this.add(this.note("Affiché sur le diagramme : déclencheur [garde] / effet."));
      } else if (var3 == null) {
         this.section("Modifier");
         JTextField var19 = new JTextField(var2.name);
         this.nameField = var19;
         this.field(var4.equals("Message") ? "Texte du message" : "Nom", var19);
         Runnable var22 = () -> {
            String var5x = var19.getText().trim();
            if (!var5x.equals(var2.name)) {
               if (var5x.isEmpty() && !Set.of("Abstraction", "Dependency", "Association", "Include", "Extend", "Generalization").contains(var4)) {
                  this.app.flash("Le nom ne peut pas être vide.", true);
               } else {
                  this.app
                     .apply(
                        var2xx -> sixtm.Edits.rename(var2xx, var1, var5x),
                        "Renommé « " + (var2.name.isEmpty() ? "sans nom" : var2.name) + " » en « " + (var5x.isEmpty() ? "sans nom" : var5x) + " »"
                     );
               }
            }
         };
         var19.addActionListener(var1x -> var22.run());
         this.button(var4.equals("Message") ? "Modifier le message" : "Renommer", var22);
      }

      if (var4.equals("State")) {
         this.section("Activités internes de l'état");
         String[] cur = {"", "", ""};
         for (String l : ArchDraw.stateActs(var6, var1)) {
            if (l.startsWith("entry / ")) cur[0] = l.substring(8);
            else if (l.startsWith("do / ")) cur[1] = l.substring(5);
            else if (l.startsWith("exit / ")) cur[2] = l.substring(7);
         }
         JTextField fe = new JTextField(cur[0]), fd = new JTextField(cur[1]), fx = new JTextField(cur[2]);
         this.field("À l'entrée  (entry)", fe);
         this.field("Pendant l'état  (do)", fd);
         this.field("À la sortie  (exit)", fx);
         this.button("Enregistrer les activités", () -> this.app.apply(
            stx -> sixtm.Edits3.setStateActs(stx, var1, fe.getText(), fd.getText(), fx.getText()), "Activités internes de « " + var2.name + " » modifiées"));
      }

      sixtm.Model.Rel var20 = var6.relById.get(var1);
      if (var20 != null && var2.type.equals("uml:Abstraction")) {
         this.section("Modifier le lien");
         this.kv("Source", var6.label(var20.f()));
         this.kv("Cible", var6.label(var20.t()));
         String[] var23 = new String[]{"DeriveReqt", "Satisfy", "Refine", "Verify", "Trace", "Copy", "Allocate"};
         JComboBox var28 = new JComboBox();

         for (String var14 : var23) {
            var28.addItem("«" + (var14.equals("Allocate") ? "allocate" : sixtm.Model.stereoTxt(var14)) + "»");
         }

         var28.setSelectedIndex(Math.max(0, Arrays.asList(var23).indexOf(var20.kind)));
         this.field("Type", var28);
         this.button(
            "Changer le type",
            () -> {
               String var6x = var23[var28.getSelectedIndex()];
               if (!var6x.equals(var20.kind)) {
                  this.app
                     .apply(
                        var3xx -> sixtm.Edits.setRelKind(var3xx, var6, var1, var6x),
                        "Lien «" + sixtm.Model.stereoTxt(var20.kind) + "» changé en «" + sixtm.Model.stereoTxt(var6x) + "»"
                     );
               }
            }
         );
         this.button("Inverser le sens (source ⇄ cible)", () -> this.app.applyAll(var1xx -> {
               String var2xx = sixtm.Edits.reverseRel(var1xx.text, var1);
               LinkedHashMap var3xx = new LinkedHashMap<>(var1xx.bins);

               for (Entry var5x : var1xx.bins.entrySet()) {
                  if (((String)var5x.getValue()).contains(var1)) {
                     var3xx.put((String)var5x.getKey(), sixtm.Edits.binReverseLink((String)var5x.getValue(), var1));
                  }
               }

               return new sixtm.Project.State(var2xx, var3xx);
            }, "Lien inversé : " + var6.label(var20.t()) + " → " + var6.label(var20.f())));
      }

      if (var3 != null) {
         this.section("Modifier l'exigence");
         JTextField var24 = new JTextField(var2.name);
         this.nameField = var24;
         JTextField var29 = new JTextField(var3.rid);
         JTextArea var37 = new JTextArea(var3.text);
         this.field("Nom (tel qu'affiché dans Cameo)", var24);
         this.field("Id", var29);
         this.field("Texte", this.area(var37));
         JComboBox var46 = null;
         if (!var7.isEmpty()) {
            var46 = this.typeCombo(var7);
            String var55 = null;

            for (sixtm.Model.St var15 : var6.st(var1)) {
               if (var15.name.startsWith("Exigence_")) {
                  var55 = var15.name;
               }
            }

            select(var46, var55);
            this.field("Type (profil IE29110)", var46);
         }

         final JComboBox var46f = var46; this.button(
            "Enregistrer l'exigence",
            () -> this.app
                  .apply(
                     var6xx -> sixtm.Edits.setReq(
                           var6xx,
                           var1,
                           var24.getText().trim().isEmpty() ? var2.name : var24.getText().trim(),
                           var29.getText().trim(),
                           var37.getText().trim(),
                           var46f == null ? null : typeVal(var46f)
                        ),
                     "Exigence " + (var29.getText().trim().isEmpty() ? var2.name : var29.getText().trim()) + " modifiée"
                  )
         );
      }

      if (var3 != null || Set.of("Class", "UseCase", "Actor", "Interaction", "StateMachine", "Activity").contains(var4)) {
         this.section("Ajouter un lien de traçabilité");
         JComboBox var25 = new JComboBox();

         for (Entry var38 : KIND_VERB.entrySet()) {
            var25.addItem((String)var38.getValue() + "  («" + sixtm.Model.stereoTxt((String)var38.getKey()) + "»)");
         }

         var25.setSelectedIndex(var3 != null ? 0 : 1);
         List var31 = this.linkCandidates(var1);
         JComboBox var39 = this.targetCombo(var31);
         this.field("Cet élément…", var25);
         this.field("…l'élément cible (tape un Id ou un nom)", var39);
         this.button(
            "Ajouter le lien",
            () -> {
               String var6x = String.valueOf(var39.getEditor().getItem()).trim();
               String[] var7x = find(var31, var6x);
               if (var6x.isEmpty()) {
                  this.app.flash("Choisis un élément cible.", true);
               } else if (var7x == null) {
                  this.app.flash("« " + var6x + " » ne correspond à aucun élément. Choisis dans la liste proposée.", true);
               } else {
                  String var8x = new ArrayList<>(KIND_VERB.keySet()).get(var25.getSelectedIndex());
                  this.app
                     .apply(
                        var4xx -> sixtm.Edits.addLink(var4xx, var6, var8x, var1, var7x[1]),
                        "Lien " + var8x + " ajouté : " + var6.label(var1) + " → " + var6.label(var7x[1])
                     );
               }
            }
         );
         this.add(this.note("Sens SysML : pour « est dérivé de », choisis l'exigence source comme cible. Pour « satisfait », pars du bloc vers l'exigence."));
      }

      if (var4.equals("Package") || var4.equals("Model")) {
         this.section("Nouvel élément dans « " + var6.label(var1) + " »");
         JComboBox var26 = new JComboBox();
         ArrayList var32 = new ArrayList();

         for (String[] var63 : NEW_KINDS) {
            if (!var63[0].equals("BlockExt") || var6.profileHas(this.app.project.state.text, "Système_externe")) {
               var26.addItem(var63[1]);
               var32.add(var63[0]);
            }
         }

         JTextField var41 = new JTextField();
         this.field("Type", var26);
         this.field("Nom", var41);
         Runnable var48 = () -> {
            String var5x = var41.getText().trim();
            if (var5x.isEmpty()) {
               this.app.flash("Donne un nom à l'élément.", true);
            } else {
               String var6x = (String)var32.get(var26.getSelectedIndex());
               if (this.app.apply(var3xx -> sixtm.Edits.addElement(var3xx, var1, var6x, var5x), var26.getSelectedItem() + " « " + var5x + " » créé")) {
                  this.app.select(sixtm.Edits.lastNew);
               }
            }
         };
         var41.addActionListener(var1x -> var48.run());
         this.button("Créer", var48);
      }

      boolean var27 = var4.equals("Actor") || var4.equals("UseCase") || var4.equals("Class") && var3 == null;
      if (var27) {
         this.section("Relier à un autre élément");
         JComboBox var33 = new JComboBox<>(new String[]{"Association orientée (flèche vers la cible)", "Association non orientée"});
         if (var4.equals("UseCase")) {
            var33.addItem("«include» : ce cas inclut la cible");
            var33.addItem("«extend» : ce cas étend la cible");
         }

         ArrayList<String[]> var42 = new ArrayList();

         for (sixtm.Model.El var57 : var6.byId.values()) {
            String var64 = var57.st();
            if ((var64.equals("Actor") || var64.equals("UseCase") || var64.equals("Class") && !var6.reqById.containsKey(var57.id))
               && !var57.name.isEmpty()
               && !var57.id.equals(var1)) {
               var42.add(
                  new String[]{
                     var57.name
                        + " · "
                        + (
                           var64.equals("Actor")
                              ? "acteur"
                              : (var64.equals("UseCase") ? "cas d'utilisation" : (var6.hasSt(var57.id, "Block") ? "bloc" : "classe"))
                        ),
                     var57.id,
                     var64
                  }
               );
            }
         }

         var42.sort(Comparator.comparing(var0 -> sixtm.Util.natKey(var0[0])));
         JComboBox var50 = this.targetCombo(var42);
         JTextField var58 = new JTextField();
         this.field("Type de relation", var33);
         this.field("Cible", var50);
         this.field("Nom de l'association (optionnel)", var58);
         this.button(
            "Ajouter la relation",
            () -> {
               String var7x = String.valueOf(var50.getEditor().getItem()).trim();
               String[] var8x = find(var42, var7x);
               if (var8x == null) {
                  this.app.flash(var7x.isEmpty() ? "Choisis une cible." : "« " + var7x + " » ne correspond à aucun élément. Choisis dans la liste.", true);
               } else {
                  int var9x = var33.getSelectedIndex();
                  String var10x = var58.getText().trim();
                  if (var9x >= 2) {
                     String var11x = var9x == 2 ? "Include" : "Extend";
                     if (!var8x[2].equals("UseCase")) {
                        this.app.flash("«" + var11x.toLowerCase() + "» relie deux cas d'utilisation.", true);
                        return;
                     }

                     this.app
                        .apply(
                           var3xx -> sixtm.Edits.addUcRel(var3xx, var11x, var1, var8x[1]),
                           "«" + var11x.toLowerCase() + "» ajouté : " + var6.label(var1) + " → " + var6.label(var8x[1])
                        );
                  } else {
                     this.app
                        .apply(
                           var5xx -> sixtm.Edits.addAssociation(var5xx, var6, var1, var8x[1], var10x, var9x == 0),
                           "Association ajoutée : "
                              + var6.label(var1)
                              + (var9x == 0 ? " → " : " — ")
                              + var6.label(var8x[1])
                              + (var10x.isEmpty() ? "" : " (" + var10x + ")")
                        );
                  }
               }
            }
         );
      }

      if (var4.equals("Package") || var4.equals("Model") || var3 != null) {
         String var34 = !var4.equals("Package") && !var4.equals("Model") ? var6.ownerPackageId(var1) : var1;
         this.section("Nouvelle exigence dans « " + (var6.byId.containsKey(var34) ? var6.label(var34) : "le modèle") + " »");
         JTextField var43 = new JTextField();
         JTextField var51 = new JTextField();
         JTextArea var59 = new JTextArea();
         this.field("Id (ex. EF22)", var43);
         this.field("Nom", var51);
         this.field("Texte", this.area(var59));
         JComboBox var65 = null;
         if (!var7.isEmpty()) {
            var65 = this.typeCombo(var7);
            if (var3 != null) {
               String var66 = null;

               for (sixtm.Model.St var17 : var6.st(var1)) {
                  if (var17.name.startsWith("Exigence_")) {
                     var66 = var17.name;
                  }
               }

               select(var65, var66);
            }

            this.field("Type", var65);
         }

         JComboBox var67 = var65;
         this.button(
            "Créer l'exigence",
            () -> {
               String var7x = var43.getText().trim();
               String var8x = var51.getText().trim();
               if (var8x.isEmpty()) {
                  this.app.flash("Donne un nom à l'exigence.", true);
               } else {
                  for (sixtm.Model.Req var10x : var6.reqs) {
                     if (!var7x.isEmpty() && var10x.rid.equals(var7x)) {
                        this.app.flash("L'Id " + var7x + " existe déjà.", true);
                        return;
                     }
                  }

                  if (this.app
                     .apply(
                        var5xx -> sixtm.Edits.addReq(var5xx, var34, var7x, var8x, var59.getText().trim(), var67 == null ? "" : typeVal(var67)),
                        "Exigence " + (var7x.isEmpty() ? "" : var7x + " - ") + var8x + " créée"
                     )) {
                     this.app.select(sixtm.Edits.lastNew);
                  }
               }
            }
         );
      }

      if (var3 != null || var27 || var4.equals("Association")) {
         this.section("Supprimer");
         boolean var35 = false;
         List var44 = var3 != null ? null : sixtm.Edits.cascadeFor(var6, var1);
         if (var3 == null) {
            for (String var61 : (Iterable<String>)(Iterable)(var44)) {
               if (var6.elemDiagrams.containsKey(var61)) {
                  var35 = true;
               }
            }
         } else {
            for (sixtm.Model.Rel var60 : var6.rels) {
               if ((var60.from.contains(var1) || var60.to.contains(var1)) && var6.elemDiagrams.containsKey(var60.id)) {
                  var35 = true;
               }
            }

            if (!var5.isEmpty()) {
               var35 = true;
            }
         }

         if (var35) {
            this.add(this.note("Cet élément (ou un de ses liens) est dessiné dans un diagramme : retire-le d'abord du diagramme, ou supprime-le dans Cameo."));
         } else {
            JButton var54 = this.button("Supprimer du modèle…", () -> sixtm.Shortcuts.deleteFromModel(this.app, var1, true));
            var54.setForeground(sixtm.Theme.hl());
         }
      }
   }

   private JComboBox<String> typeCombo(List<String> var1) {
      JComboBox var2 = new JComboBox();
      var2.addItem("(aucun)");

      for (String var4 : var1) {
         var2.addItem(sixtm.Model.typeLabel(var4));
      }

      var2.putClientProperty("types", var1);
      return var2;
   }

   private static String typeVal(JComboBox<String> var0) {
      int var1 = var0.getSelectedIndex();
      return var1 <= 0 ? "" : (String)((List)var0.getClientProperty("types")).get(var1 - 1);
   }

   private static void select(JComboBox<String> var0, String var1) {
      if (var1 == null) {
         var0.setSelectedIndex(0);
      } else {
         int var2 = ((List)var0.getClientProperty("types")).indexOf(var1);
         var0.setSelectedIndex(var2 < 0 ? 0 : var2 + 1);
      }
   }

   private JComboBox<String> targetCombo(List<String[]> var1) {
      JComboBox var2 = new JComboBox();
      var2.setEditable(true);

      for (String[] var4 : var1) {
         var2.addItem(var4[0]);
      }

      var2.setSelectedItem("");
      var2.setMaximumRowCount(16);
      return var2;
   }

   static String[] find(List<String[]> var0, String var1) {
      if (var1.isEmpty()) {
         return null;
      } else {
         String var2 = var1.toLowerCase();

         for (String[] var4 : var0) {
            if (var4[0].equals(var1)) {
               return var4;
            }
         }

         for (String[] var7 : var0) {
            if (var7[0].toLowerCase().startsWith(var2 + " ") || var7[0].toLowerCase().startsWith(var2 + " -")) {
               return var7;
            }
         }

         for (String[] var8 : var0) {
            if (var8[0].equalsIgnoreCase(var1)) {
               return var8;
            }
         }

         return null;
      }
   }

   private List<String[]> linkCandidates(String var1) {
      sixtm.Model var2 = this.app.model;
      ArrayList var3 = new ArrayList();

      for (sixtm.Model.Req var5 : var2.reqs) {
         var3.add(var5.id);
      }

      for (sixtm.Model.El var11 : var2.byId.values()) {
         String var6 = var11.st();
         if (Set.of("Class", "UseCase", "Actor", "Interaction", "StateMachine", "Activity").contains(var6)
            && !var11.name.isEmpty()
            && !var2.reqById.containsKey(var11.id)) {
            var3.add(var11.id);
         }
      }

      HashMap var10 = new HashMap();
      ArrayList var12 = new ArrayList();

      for (String var7 : (Iterable<String>)(Iterable)(var3)) {
         if (!var7.equals(var1)) {
            String var8 = var2.label(var7);
            if (var10.containsKey(var8)) {
               var8 = var8 + " · " + var2.byId.get(var7).st();
            }

            var10.put(var8, var7);
            var12.add(new String[]{var8, var7});
         }
      }

      return var12;
   }

   void showMissing(String var1) {
      sixtm.Model var2 = this.app.model;
      this.removeAll();
      this.head("Diagramme « " + this.app.curDia.name + " »");
      this.add(this.title(var1 != null ? "Autres liens de « " + var2.label(var1) + " »" : "Liens non tracés"));
      List var3 = sixtm.Edits.missingRels(var2, this.app.curData.views, sixtm.Edits.drawnRels(this.app.curData), var1);
      if (var3.isEmpty()) {
         this.add(this.note("Tous les liens entre les éléments affichés sont déjà tracés."));
         this.refreshUi();
      } else {
         this.add(Box.createVerticalStrut(6));
         this.add(
            this.note(
               "Ces relations existent dans le modèle entre des éléments de ce diagramme. Celles déjà dessinées dans un autre diagramme sont décochées : dans un diagramme de contexte par phase, on ne garde en général que celles de la phase."
            )
         );
         ArrayList var4 = new ArrayList();

         for (sixtm.Model.Rel var6 : (Iterable<sixtm.Model.Rel>)(Iterable)(var3)) {
            List var7 = var2.elemDiagrams.getOrDefault(var6.id, List.of());
            String var8 = var6.kind.equals("Association") ? (var6.undirected ? "association" : "association →") : "«" + sixtm.Model.stereoTxt(var6.kind) + "»";
            String var9 = var2.byId.containsKey(var6.id) ? var2.byId.get(var6.id).name : "";
            StringBuilder var10 = new StringBuilder(
               "<html>" + sixtm.ReqPanel.esc(var2.label(var6.f()) + "  " + var8 + "  " + var2.label(var6.t()) + (var9.isEmpty() ? "" : "  (" + var9 + ")"))
            );
            if (!var7.isEmpty()) {
               ArrayList var11 = new ArrayList();

               for (sixtm.Model.Dia var13 : (Iterable<sixtm.Model.Dia>)(Iterable)(var7)) {
                  var11.add(var13.name);
               }

               var10.append("<br><span style='color:" + sixtm.MatrixPanel.hx(sixtm.Theme.muted()) + "'>déjà dans « ")
                  .append(sixtm.ReqPanel.esc(String.join(" », « ", var11)))
                  .append(" »</span>");
            }

            JCheckBox var16 = new JCheckBox(var10 + "</html>", var7.isEmpty());
            var16.setOpaque(false);
            var16.setAlignmentX(0.0F);
            this.add(var16);
            var4.add(new Object[]{var16, var6.id});
         }

         sixtm.Model.Dia var14 = this.app.curDia;
         sixtm.DiagramData var15 = this.app.curData;
         this.button(
            "Tracer les liens cochés",
            () -> {
               ArrayList var5 = new ArrayList();

               for (Object[] var7x : (Iterable<Object[]>)(Iterable)(var4)) {
                  if (((JCheckBox)var7x[0]).isSelected()) {
                     var5.add((String)var7x[1]);
                  }
               }

               if (var5.isEmpty()) {
                  this.app.flash("Coche au moins un lien.", true);
               } else {
                  this.app
                     .applyDia(
                        var4xx -> sixtm.Edits.drawSome(var4xx, var2, var14, var15, var5),
                        var5.size() + (var5.size() > 1 ? " liens tracés" : " lien tracé") + " sur « " + var14.name + " »"
                     );
               }
            }
         );
         this.refreshUi();
      }
   }

   static {
      KIND_VERB.put("DeriveReqt", "est dérivé de");
      KIND_VERB.put("Satisfy", "satisfait");
      KIND_VERB.put("Refine", "raffine");
      KIND_VERB.put("Verify", "vérifie");
      KIND_VERB.put("Trace", "trace vers");
   }
}
