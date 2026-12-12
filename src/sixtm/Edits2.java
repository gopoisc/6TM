package sixtm;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

final class Edits2 {
   static final Set<String> VERTEX = Set.of("State", "PseudoState", "Pseudostate", "FinalState", "Decision");
   static final String[][] DIA_TYPES = new String[][]{
      {"Diagramme de blocs (BDD)", "SysML Block Definition Diagram", "Class Diagram", "sysml", "pkg"},
      {"Diagramme de blocs internes (IBD)", "SysML Internal Block Diagram", "Composite Structure Diagram", "sysml", "block"},
      {"Diagramme d'exigences", "Requirement Diagram", "Class Diagram", "req", "pkg"},
      {"Diagramme de cas d'utilisation", "SysML Use Case Diagram", "Use Case Diagram", "sysml", "pkg"},
      {"Machine à états", "SysML State Machine Diagram", "State Machine Diagram", "sysml", "sm"},
      {"Diagramme de séquence", "SysML Sequence Diagram", "Sequence Diagram", "sysml", "int"},
      {"Diagramme d'activité", "SysML Activity Diagram", "Activity Diagram", "sysml", "act"},
      {"Diagramme de paquetages", "SysML Package Diagram", "Package Diagram", "sysml", "pkg"},
      {"Diagramme paramétrique", "SysML Parametric Diagram", "Composite Structure Diagram", "sysml", "block"}
   };
   static final String FEAT_SYS = "com.nomagic.magicdraw.plugins.impl.sysml#SysML;MD_customization_for_SysML.mdzip;UML_Standard_Profile.mdzip";
   static final String FEAT_REQ = "com.nomagic.requirements#Cameo Requirements Modeler;UML_Standard_Profile.mdzip;MD Customization for Requirements.mdzip";
   static String lastDia;

   private Edits2() {
   }

   static String binAddInto(String var0, String var1, String var2) {
      int var3 = sixtm.Edits.findStart(var0, var1);
      int[] var4 = sixtm.Edits.spanOf(var0, var3);
      String var5 = var0.substring(var4[0], var4[1]);
      int var6 = var5.indexOf("<mdOwnedViews/>");
      int var7 = var5.indexOf("<mdOwnedViews>");
      if (var6 < 0 || var7 >= 0 && var6 >= var7) {
         int var9 = var0.lastIndexOf("</mdOwnedViews>", var4[1]);
         if (var9 < var4[0]) {
            throw new sixtm.Edits.EditError("Conteneur du diagramme illisible.");
         } else {
            return var0.substring(0, var9) + "\t" + var2 + "\n\t\t" + var0.substring(var9);
         }
      } else {
         int var8 = var4[0] + var6;
         return var0.substring(0, var8) + "<mdOwnedViews>\n\t\t" + var2 + "\n\t</mdOwnedViews>" + var0.substring(var8 + "<mdOwnedViews/>".length());
      }
   }

   static String fitFrame(String var0) {
      Matcher var1 = Pattern.compile("elementClass='DiagramFrame' xmi:id='([^']+)'").matcher(var0);
      if (!var1.find()) {
         return var0;
      } else {
         String var2 = var1.group(1);
         int var3 = sixtm.Edits.findStart(var0, var2);
         int var4 = var0.indexOf("<geometry>", var3);
         int var5 = var0.indexOf("</geometry>", var4);
         String[] var6 = var0.substring(var4 + 10, var5).split(",");
         if (var6.length < 4) {
            return var0;
         } else {
            double var7 = Double.parseDouble(var6[0].trim());
            double var9 = Double.parseDouble(var6[1].trim());
            double var11 = Double.parseDouble(var6[2].trim());
            double var13 = Double.parseDouble(var6[3].trim());
            double var15 = var7 + var11;
            double var17 = var9 + var13;
            Matcher var19 = Pattern.compile("<geometry>([^<]*)</geometry>").matcher(var0);

            while (var19.find()) {
               if (var19.start() != var4) {
                  String var20 = var19.group(1).trim();
                  if (var20.contains(";")) {
                     for (String var32 : var20.split(";")) {
                        String[] var25 = var32.trim().split(",");
                        if (var25.length == 2) {
                           var15 = Math.max(var15, Double.parseDouble(var25[0].trim()) + 25.0);
                           var17 = Math.max(var17, Double.parseDouble(var25[1].trim()) + 25.0);
                        }
                     }
                  } else {
                     String[] var21 = var20.split(",");
                     if (var21.length >= 4) {
                        double var22 = Double.parseDouble(var21[0].trim());
                        double var24 = Double.parseDouble(var21[1].trim());
                        double var26 = Double.parseDouble(var21[2].trim());
                        double var28 = Double.parseDouble(var21[3].trim());
                        if (!(var28 > 3000.0)) {
                           var15 = Math.max(var15, var22 + var26 + 25.0);
                           var17 = Math.max(var17, var24 + var28 + 25.0);
                        }
                     }
                  }
               }
            }

            return var15 <= var7 + var11 + 0.5 && var17 <= var9 + var13 + 0.5
               ? var0
               : sixtm.Edits.binSetGeom(var0, var2, g4(var7, var9, var15 - var7, var17 - var9));
         }
      }
   }

   static boolean inside(sixtm.DiagramData.View var0, double var1, double var3) {
      return var0 != null && var0.w > 0.0 && var1 >= var0.x && var1 <= var0.x + var0.w && var3 >= var0.y && var3 <= var0.y + Math.max(var0.h, var0.drawnH);
   }

   static sixtm.DiagramData.View deepest(sixtm.DiagramData var0, double var1, double var3, Set<String> var5) {
      sixtm.DiagramData.View var6 = null;

      for (sixtm.DiagramData.View var8 : var0.shapes) {
         if (var5.contains(var8.cls) && inside(var8, var1, var3) && (var6 == null || var8.depth >= var6.depth)) {
            var6 = var8;
         }
      }

      return var6;
   }

   static sixtm.DiagramData.View childOfClass(sixtm.DiagramData var0, sixtm.DiagramData.View var1, String var2) {
      for (sixtm.DiagramData.View var4 : var0.byVid.values()) {
         if (var4.parent == var1 && var2.equals(var4.cls)) {
            return var4;
         }
      }

      return null;
   }

   static String g4(double var0, double var2, double var4, double var6) {
      return Math.round(var0) + ", " + Math.round(var2) + ", " + Math.round(var4) + ", " + Math.round(var6);
   }

   static String topRegion(sixtm.Model var0, sixtm.Model.Dia var1) {
      sixtm.Model.El var2 = var0.byId.get(var1.owner);
      if (var2 == null || !var2.type.equals("uml:StateMachine")) {
         String var3 = var0.dia(var1.id) != null && var0.dia(var1.id).el != null ? var0.dia(var1.id).el.getAttribute("context") : "";
         var2 = var0.byId.get(var3);
      }

      if (var2 != null && var2.type.equals("uml:StateMachine")) {
         Element var4 = sixtm.Edits.child(var2.el, "region");
         if (var4 == null) {
            throw new sixtm.Edits.EditError("La machine à états n'a pas de région.");
         } else {
            return var4.getAttribute("xmi:id");
         }
      } else {
         throw new sixtm.Edits.EditError("Machine à états du diagramme introuvable.");
      }
   }

   static String[] stmContainer(sixtm.Project.State[] var0, sixtm.Model var1, sixtm.Model.Dia var2, sixtm.DiagramData var3, double var4, double var6) {
      sixtm.DiagramData.View var8 = deepest(var3, var4, var6, Set.of("State"));
      if (var8 != null && var8.ref != null) {
         sixtm.DiagramData.View var9 = childOfClass(var3, var8, "Region");
         if (var9 != null && var9.ref != null) {
            return new String[]{var9.ref, var9.vid, null};
         } else {
            String var10 = var0[0].text;
            String var11 = var0[0].bins.get(var2.sid);
            String var12 = sixtm.Edits.newId(var10);
            var10 = sixtm.Edits.insertInto(var10, var8.ref, "<region xmi:type='uml:Region' xmi:id='" + var12 + "' visibility='public'/>");
            double var13 = Math.max(var8.w, 260.0);
            double var15 = Math.max(var8.h, 170.0);
            var11 = sixtm.Edits.binSetGeom(var11, var8.vid, g4(var8.x, var8.y, var13, var15));
            String var17 = sixtm.Edits.newId(var11 + var10.length());
            int var18 = sixtm.Edits.findStart(var11, var8.vid);
            int[] var19 = sixtm.Edits.spanOf(var11, var18);
            String var20 = var11.substring(var19[0], var19[1]);
            String var21 = "<regions>\n\t\t\t<mdElement elementClass='Region' xmi:id='"
               + var17
               + "'>\n\t\t\t\t<elementID xmi:idref='"
               + var12
               + "'/>\n\t\t\t\t<geometry>"
               + g4(var8.x + 3.0, var8.y + 18.0, var13 - 6.0, var15 - 21.0)
               + "</geometry>\n\t\t\t\t<mdOwnedViews/>\n\t\t\t</mdElement>\n\t\t</regions>\n\t";
            int var22 = var20.lastIndexOf("</mdElement>");
            var20 = var20.substring(0, var22) + var21 + var20.substring(var22);
            var11 = var11.substring(0, var19[0]) + var20 + var11.substring(var19[1]);
            var10 = sixtm.Edits.addUsed(var10, var2.id, List.of(var12));
            var0[0] = new sixtm.Project.State(var10, var0[0].bins).withBin(var2.sid, fitFrame(var11));
            return new String[]{var12, var17, var8.ref};
         }
      } else {
         return new String[]{topRegion(var1, var2), null, null};
      }
   }

   static sixtm.Project.State createStmNode(
      sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, sixtm.DiagramData var3, String var4, String var5, double var6, double var8
   ) {
      sixtm.Project.State[] var10 = new sixtm.Project.State[]{var0};
      String[] var11 = stmContainer(var10, var1, var2, var3, var6, var8);
      String var12 = var10[0].text;
      String var13 = var10[0].bins.get(var2.sid);
      if (var11[2] != null) {
         sixtm.DiagramData.View var14 = var3.views.get(var11[2]);
         if (var14 != null) {
            var6 = var14.x + 90.0;
            var8 = var14.y + 60.0;
         }
      }

      String var26 = sixtm.Edits.newId(var12);
      String var15;
      String var16;
      double var17;
      double var19;
      switch (var4) {
         case "State":
            var15 = "<subvertex xmi:type='uml:State' xmi:id='" + var26 + "' name='" + sixtm.Util.xesc(var5) + "' visibility='public'/>";
            var16 = "State";
            var17 = Math.max(110.0, (double)var5.length() * 7.2 + 34.0);
            var19 = 44.0;
            break;
         case "Initial":
            var15 = "<subvertex xmi:type='uml:Pseudostate' xmi:id='" + var26 + "' visibility='public'/>";
            var16 = "PseudoState";
            var19 = 18.0;
            var17 = 18.0;
            break;
         case "Final":
            var15 = "<subvertex xmi:type='uml:FinalState' xmi:id='" + var26 + "' visibility='public'/>";
            var16 = "FinalState";
            var19 = 22.0;
            var17 = 22.0;
            break;
         default:
            var15 = "<subvertex xmi:type='uml:Pseudostate' xmi:id='" + var26 + "' visibility='public' kind='choice'/>";
            var16 = "Decision";
            var19 = 26.0;
            var17 = 26.0;
      }

      var12 = sixtm.Edits.insertInto(var12, var11[0], var15);
      String var21 = sixtm.Edits.newId(var13 + var12.length() + var26);
      String var27 = sixtm.Edits.shapeXml(var21, var16, var26, var6 - var17 / 2.0, var8 - var19 / 2.0, var17, var19);
      var13 = var11[1] == null ? sixtm.Edits.binAddRoot(var13, var27) : binAddInto(var13, var11[1], var27);
      var12 = sixtm.Edits.addUsed(var12, var2.id, List.of(var26));
      sixtm.Edits.lastNew = var26;
      return new sixtm.Project.State(var12, var10[0].bins).withBin(var2.sid, fitFrame(var13));
   }

   static sixtm.Project.State createTransition(
      sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, sixtm.DiagramData.View var3, sixtm.DiagramData.View var4, String var5
   ) {
      if (VERTEX.contains(var3.cls) && VERTEX.contains(var4.cls)) {
         sixtm.Model.El var6 = var1.byId.get(var3.ref);
         if (var6 == null) {
            throw new sixtm.Edits.EditError("État source introuvable.");
         } else {
            Node var7 = var6.el.getParentNode();
            String var8 = var7 instanceof Element ? ((Element)var7).getAttribute("xmi:id") : "";
            if (var8.isEmpty()) {
               var8 = topRegion(var1, var2);
            }

            String var9 = var5;
            String var10 = "";
            String var11 = "";
            Matcher var12 = Pattern.compile("^([^\\[/]*)(?:\\[([^\\]]*)\\])?\\s*(?:/(.*))?$").matcher(var5.trim());
            if (var12.matches()) {
               var9 = var12.group(1) == null ? "" : var12.group(1).trim();
               var10 = var12.group(2) == null ? "" : var12.group(2).trim();
               var11 = var12.group(3) == null ? "" : var12.group(3).trim();
            }

            String var13 = var0.text;
            String var14 = sixtm.Edits.newId(var13);
            StringBuilder var15 = new StringBuilder(
               "<transition xmi:type='uml:Transition' xmi:id='" + var14 + "' visibility='public' source='" + var3.ref + "' target='" + var4.ref + "'"
            );
            String var16 = var10.isEmpty() ? null : sixtm.Edits.newId(var13 + "g");
            if (var16 != null) {
               var15.append(" guard='").append(var16).append("'");
            }

            var15.append(">");
            if (!var9.isEmpty()) {
               String var17 = sixtm.Edits.newId(var13 + "e");
               var13 = sixtm.Edits.insertInto(
                  var13,
                  var1.ownerPackageId(var3.ref),
                  "<packagedElement xmi:type='uml:SignalEvent' xmi:id='" + var17 + "' name='" + sixtm.Util.xesc(var9) + "'/>"
               );
               var15.append("<trigger xmi:type='uml:Trigger' xmi:id='")
                  .append(sixtm.Edits.newId(var13 + "t"))
                  .append("' visibility='public' event='")
                  .append(var17)
                  .append("'/>");
            }

            if (var16 != null) {
               var15.append("<ownedRule xmi:type='uml:Constraint' xmi:id='")
                  .append(var16)
                  .append("'><specification xmi:type='uml:OpaqueExpression' xmi:id='")
                  .append(sixtm.Edits.newId(var13 + "s"))
                  .append("'><body>")
                  .append(sixtm.Util.xesc(var10))
                  .append("</body><language>English</language></specification></ownedRule>");
            }

            if (!var11.isEmpty()) {
               var15.append("<effect xmi:type='uml:Activity' xmi:id='")
                  .append(sixtm.Edits.newId(var13 + "f"))
                  .append("' name='")
                  .append(sixtm.Util.xesc(var11))
                  .append("'/>");
            }

            var15.append("</transition>");
            var13 = sixtm.Edits.insertInto(var13, var8, var15.toString());
            String var27 = var0.bins.get(var2.sid);
            int[][] var18 = var3 != var4 && !var3.vid.equals(var4.vid) ? sixtm.Edits.linkGeom(var4, var3) : selfLoop(var3);
            String var19 = sixtm.Edits.newId(var27);
            String var20 = sixtm.Edits.newId(var27 + var19);
            String var21 = (var9 + (var10.isEmpty() ? "" : " [" + var10 + "]") + (var11.isEmpty() ? "" : " / " + var11)).trim();
            int var22 = (var18[0][0] + var18[var18.length - 1][0]) / 2;
            int var23 = (var18[0][1] + var18[var18.length - 1][1]) / 2;
            String var24 = "<mdElement elementClass='Transition' xmi:id='"
               + var19
               + "'>\n\t\t<elementID xmi:idref='"
               + var14
               + "'/>\n\t\t<linkFirstEndID xmi:idref='"
               + var4.vid
               + "'/>\n\t\t<linkSecondEndID xmi:idref='"
               + var3.vid
               + "'/>\n\t\t<geometry>"
               + sixtm.Edits.gstr(var18)
               + "</geometry>\n\t\t<compartment compartmentID='TAGGED_VALUES'/>"
               + (
                  var21.isEmpty()
                     ? "\n\t\t<nameVisible xmi:value='true'/>\n\t\t<mdOwnedViews/>"
                     : "\n\t\t<linkNameID xmi:idref='"
                        + var20
                        + "'/>\n\t\t<nameVisible xmi:value='true'/>\n\t\t<mdOwnedViews>\n\t\t\t<mdElement elementClass='TextBox' xmi:id='"
                        + var20
                        + "'>\n\t\t\t\t<geometry>"
                        + (var22 + 4)
                        + ", "
                        + (var23 - 16)
                        + ", "
                        + Math.max(30, var21.length() * 6)
                        + ", 12</geometry>\n\t\t\t\t<mdOwnedViews/>\n\t\t\t\t<text>"
                        + sixtm.Util.xesc(var21)
                        + "</text>\n\t\t\t</mdElement>\n\t\t</mdOwnedViews>"
               )
               + "\n\t</mdElement>";
            var27 = sixtm.Edits.binAddRoot(var27, var24);
            var13 = sixtm.Edits.addUsed(var13, var2.id, List.of(var14));
            return new sixtm.Project.State(var13, var0.bins).withBin(var2.sid, fitFrame(var27));
         }
      } else {
         throw new sixtm.Edits.EditError("Une transition relie deux états (ou pseudo-états).");
      }
   }

   static int[][] selfLoop(sixtm.DiagramData.View var0) {
      int var1 = (int)(var0.x + var0.w * 0.75);
      int var2 = (int)(var0.x + var0.w * 0.25);
      int var3 = (int)var0.y;
      return new int[][]{{var1, var3}, {var1, var3 - 22}, {var2, var3 - 22}, {var2, var3}};
   }

   static String interactionOf(sixtm.Model var0, sixtm.Model.Dia var1) {
      sixtm.Model.El var2 = var0.byId.get(var1.owner);
      if (var2 != null && var2.type.equals("uml:Interaction")) {
         return var2.id;
      } else {
         sixtm.Model.Dia var3 = var0.dia(var1.id);
         String var4 = var3 != null && var3.el != null ? var3.el.getAttribute("context") : "";
         var2 = var0.byId.get(var4);
         if (var2 != null && var2.type.equals("uml:Interaction")) {
            return var2.id;
         } else {
            throw new sixtm.Edits.EditError("Interaction du diagramme introuvable.");
         }
      }
   }

   static sixtm.Project.State createLifeline(
      sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, sixtm.DiagramData var3, String var4, String var5, double var6
   ) {
      String var8 = interactionOf(var1, var2);
      String var9 = var0.text;
      if (var4 == null) {
         var9 = sixtm.Edits.addElement(var9, var1.ownerPackageId(var8), "Block", var5);
         var4 = sixtm.Edits.lastNew;
      }

      String var10 = sixtm.Edits.newId(var9);
      String var11 = sixtm.Edits.newId(var9 + var10);
      var9 = sixtm.Edits.insertInto(var9, var8, "<ownedAttribute xmi:type='uml:Property' xmi:id='" + var10 + "' visibility='public' type='" + var4 + "'/>");
      var9 = sixtm.Edits.insertInto(var9, var8, "<lifeline xmi:type='uml:Lifeline' xmi:id='" + var11 + "' visibility='public' represents='" + var10 + "'/>");
      double var12 = 75.0;
      double var14 = 48.0;
      double var16 = 400.0;
      boolean var18 = false;

      for (sixtm.DiagramData.View var20 : var3.shapes) {
         if (var20.cls.equals("SequenceLifeline")) {
            if (!var18) {
               var12 = var20.y;
               var14 = var20.h;
               var18 = true;
            }

            var12 = Math.min(var12, var20.y);
         }
      }

      for (sixtm.DiagramData.View var33 : var3.shapes) {
         if (var33.cls.equals("LifeLineLine")) {
            var16 = Math.max(var16, var33.y + var33.h);
         }
      }

      String var32 = var4 != null && var1.byId.containsKey(var4) ? var1.byId.get(var4).name : var5;
      double var34 = (double)Math.max(100, Math.min(220, 7 * (var32 == null ? 10 : var32.length() + 2) + 24));
      String var22 = var0.bins.get(var2.sid);
      String var23 = sixtm.Edits.newId(var22 + var9.length());
      String var24 = sixtm.Edits.newId(var22 + var23);
      String var27 = "<mdElement elementClass='SequenceLifeline' xmi:id='"
         + var23
         + "'>\n\t\t<elementID xmi:idref='"
         + var11
         + "'/>\n\t\t<geometry>"
         + g4(var6 - var34 / 2.0, var12, var34, var14)
         + "</geometry>\n\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t<mdOwnedViews>\n\t\t\t<mdElement elementClass='LifeLineLine' xmi:id='"
         + var24
         + "'>\n\t\t\t\t<elementID xmi:idref='"
         + var11
         + "'/>\n\t\t\t\t<geometry>"
         + g4(var6, var12 + var14, 0.0, var16 - var12 - var14)
         + "</geometry>\n\t\t\t\t<mdOwnedViews/>\n\t\t\t</mdElement>\n\t\t</mdOwnedViews>\n\t</mdElement>";
      var22 = sixtm.Edits.binAddRoot(var22, var27);
      var9 = sixtm.Edits.addUsed(var9, var2.id, List.of(var11, var10, var4));
      sixtm.Edits.lastNew = var11;
      return new sixtm.Project.State(var9, var0.bins).withBin(var2.sid, fitFrame(var22));
   }

   static sixtm.DiagramData.View lineAt(sixtm.DiagramData var0, double var1, double var3) {
      sixtm.DiagramData.View var5 = null;
      double var6 = 30.0;

      for (sixtm.DiagramData.View var9 : var0.shapes) {
         if (var9.cls.equals("LifeLineLine")) {
            double var10 = Math.abs(var9.x - var1);
            if (var10 < var6 && var3 >= var9.y - 60.0 && var3 <= var9.y + var9.h + 30.0) {
               var6 = var10;
               var5 = var9;
            }
         }
      }

      if (var5 == null) {
         sixtm.DiagramData.View var12 = deepest(var0, var1, var3, Set.of("SequenceLifeline"));
         if (var12 != null) {
            var5 = childOfClass(var0, var12, "LifeLineLine");
         }
      }

      return var5;
   }

   static sixtm.Project.State createMessage(
      sixtm.Project.State var0,
      sixtm.Model var1,
      sixtm.Model.Dia var2,
      sixtm.DiagramData var3,
      sixtm.DiagramData.View var4,
      sixtm.DiagramData.View var5,
      double var6,
      String var8,
      String var9
   ) {
      String var10 = interactionOf(var1, var2);
      String var11 = var0.text;
      String var12 = var4.ref;
      String var13 = var5.ref;
      if (var12 != null && var13 != null) {
         String var14 = null;
         double var15 = 1.0E18;

         for (sixtm.DiagramData.View var18 : var3.links) {
            if ((var18.cls.equals("SeqMessage") || var18.cls.equals("SeqSelfMessage")) && var18.ref != null) {
               double var19 = Math.min(var18.pts[0][1], var18.pts[var18.pts.length - 1][1]);
               if (var19 > var6 && var19 < var15) {
                  var15 = var19;
                  var14 = var18.ref;
               }
            }
         }

         String var46 = sixtm.Edits.newId(var11);
         String var47 = sixtm.Edits.newId(var11 + var46);
         String var48 = sixtm.Edits.newId(var11 + var47);
         String var20 = "<fragment xmi:type='uml:MessageOccurrenceSpecification' xmi:id='"
            + var47
            + "' visibility='public' message='"
            + var46
            + "'><covered xmi:idref='"
            + var12
            + "'/></fragment>\n<fragment xmi:type='uml:MessageOccurrenceSpecification' xmi:id='"
            + var48
            + "' visibility='public' message='"
            + var46
            + "'><covered xmi:idref='"
            + var13
            + "'/></fragment>";
         int[] var21 = sixtm.Edits.spanOf(var11, sixtm.Edits.findStart(var11, var10));
         int var22 = -1;
         if (var14 != null) {
            Matcher var23 = Pattern.compile("<fragment\\b[^>]*\\bmessage=['\"]" + Pattern.quote(var14) + "['\"]").matcher(var11);
            var23.region(var21[0], var21[1]);
            if (var23.find()) {
               var22 = var11.lastIndexOf(10, var23.start()) + 1;
            }
         }

         if (var22 > 0) {
            String var49 = sixtm.Edits.lineIndent(var11, var22 + 1);
            var11 = var11.substring(0, var22) + var49 + var20.replace("\n", "\n" + var49) + "\n" + var11.substring(var22);
         } else {
            var11 = sixtm.Edits.insertInto(var11, var10, var20.split("\n")[0]);
            var11 = sixtm.Edits.insertInto(var11, var10, var20.split("\n")[1]);
         }

         var11 = sixtm.Edits.insertInto(
            var11,
            var10,
            "<message xmi:type='uml:Message' xmi:id='"
               + var46
               + "' name='"
               + sixtm.Util.xesc(var8)
               + "' visibility='public' messageSort='"
               + var9
               + "' receiveEvent='"
               + var48
               + "' sendEvent='"
               + var47
               + "'/>"
         );
         var11 = sixtm.Edits.insertInto(var11, var12, "<coveredBy xmi:idref='" + var47 + "'/>");
         var11 = sixtm.Edits.insertInto(var11, var13, "<coveredBy xmi:idref='" + var48 + "'/>");
         String var50 = var0.bins.get(var2.sid);
         double var24 = var4.x;
         double var26 = var5.x;
         int var28 = (int)Math.round(var6);
         boolean var29 = var4.vid.equals(var5.vid);
         int[][] var30 = var29
            ? new int[][]{{(int)var24 + 5, var28}, {(int)var24 + 45, var28}, {(int)var24 + 45, var28 + 18}, {(int)var24 + 5, var28 + 18}}
            : new int[][]{{(int)var26, var28}, {(int)var24, var28}};
         String var31 = sixtm.Edits.newId(var50);
         String var32 = sixtm.Edits.newId(var50 + var31);
         double var33 = var29 ? var24 + 50.0 : (var24 + var26) / 2.0 - (double)(var8.length() * 3);
         String var35 = "<mdElement elementClass='"
            + (var29 ? "SeqSelfMessage" : "SeqMessage")
            + "' xmi:id='"
            + var31
            + "'>\n\t\t<elementID xmi:idref='"
            + var46
            + "'/>\n\t\t<linkFirstEndID xmi:idref='"
            + var5.vid
            + "'/>\n\t\t<linkSecondEndID xmi:idref='"
            + var4.vid
            + "'/>\n\t\t<geometry>"
            + sixtm.Edits.gstr(var30)
            + "</geometry>\n\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t<compartment compartmentID='CONVEYED_INFORMATION_A' isContentLocked='true'/>\n\t\t<compartment compartmentID='CONVEYED_INFORMATION_B' isContentLocked='true'/>\n\t\t<linkNameID xmi:idref='"
            + var32
            + "'/>\n\t\t<nameVisible xmi:value='true'/>\n\t\t<mdOwnedViews>\n\t\t\t<mdElement elementClass='MessageSignature' xmi:id='"
            + var32
            + "'>\n\t\t\t\t<geometry>"
            + g4(var33, (double)(var28 - 15), Math.max(30.0, (double)var8.length() * 6.2), 12.0)
            + "</geometry>\n\t\t\t\t<mdOwnedViews/>\n\t\t\t\t<text>"
            + sixtm.Util.xesc(var8)
            + "</text>\n\t\t\t</mdElement>\n\t\t</mdOwnedViews>\n\t</mdElement>";
         var50 = binAddInto(var50, var4.vid, var35);
         double var36 = var6 + (double)(var29 ? 18 : 0) + 50.0;

         for (sixtm.DiagramData.View var39 : var3.shapes) {
            if (var39.cls.equals("LifeLineLine") && var39.y + var39.h < var36) {
               var50 = sixtm.Edits.binSetGeom(var50, var39.vid, g4(var39.x, var39.y, 0.0, var36 - var39.y));
            }
         }

         var11 = sixtm.Edits.addUsed(var11, var2.id, List.of(var46));
         return new sixtm.Project.State(var11, var0.bins).withBin(var2.sid, fitFrame(var50));
      } else {
         throw new sixtm.Edits.EditError("Ligne de vie introuvable.");
      }
   }

   static sixtm.Project.State createComment(sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, String var3, double var4, double var6) {
      String var8 = var0.text;
      String var9 = sixtm.Edits.newId(var8);
      String var10 = sixtm.Edits.diaPkg(var1, var2);
      var8 = sixtm.Edits.insertInto(var8, var10, "<ownedComment xmi:type='uml:Comment' xmi:id='" + var9 + "' body='" + sixtm.Util.xesc(var3) + "'/>");
      String var11 = var0.bins.get(var2.sid);
      String var12 = sixtm.Edits.newId(var11 + var8.length());
      double var13 = 220.0;
      double var15 = Math.max(50.0, 24.0 + 14.0 * Math.ceil((double)var3.length() * 6.3 / 200.0));
      var11 = sixtm.Edits.binAddRoot(var11, sixtm.Edits.shapeXml(var12, "Comment", var9, var4 - var13 / 2.0, var6 - var15 / 2.0, var13, var15));
      var8 = sixtm.Edits.addUsed(var8, var2.id, List.of(var9));
      sixtm.Edits.lastNew = var9;
      return new sixtm.Project.State(var8, var0.bins).withBin(var2.sid, fitFrame(var11));
   }

   static sixtm.Project.State createNote(sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, String var3, double var4, double var6) {
      String var8 = var0.bins.get(var2.sid);
      String var9 = sixtm.Edits.newId(var8 + var3.length());
      double var10 = 180.0;
      double var12 = Math.max(42.0, 20.0 + 14.0 * Math.ceil((double)var3.length() * 6.6 / 160.0));
      String var14 = "<mdElement elementClass='Note' xmi:id='"
         + var9
         + "'>\n\t\t<elementID xmi:idref='"
         + var2.owner
         + "'/>\n\t\t<geometry>"
         + g4(var4 - var10 / 2.0, var6 - var12 / 2.0, var10, var12)
         + "</geometry>\n\t\t<compartment compartmentID='TAGGED_VALUES2'/>\n\t\t<mdOwnedViews/>\n\t\t<text>"
         + sixtm.Util.xesc(var3)
         + "</text>\n\t</mdElement>";
      return var0.withBin(var2.sid, fitFrame(sixtm.Edits.binAddRoot(var8, var14)));
   }

   static sixtm.Project.State createAnchor(
      sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, sixtm.DiagramData.View var3, sixtm.DiagramData.View var4
   ) {
      if (!var3.cls.equals("Note") && !var3.cls.equals("Comment")) {
         sixtm.DiagramData.View var5 = var3;
         var3 = var4;
         var4 = var5;
      }

      if (!var3.cls.equals("Note") && !var3.cls.equals("Comment")) {
         throw new sixtm.Edits.EditError("Une ancre part d'une note ou d'un commentaire.");
      } else {
         String var9 = var0.text;
         if (var3.cls.equals("Comment")
            && var3.ref != null
            && var4.ref != null
            && var1.byId.containsKey(var4.ref)
            && !var9.substring(
                  sixtm.Edits.spanOf(var9, sixtm.Edits.findStart(var9, var3.ref))[0], sixtm.Edits.spanOf(var9, sixtm.Edits.findStart(var9, var3.ref))[1]
               )
               .contains("annotatedElement xmi:idref='" + var4.ref + "'")) {
            var9 = sixtm.Edits.insertInto(var9, var3.ref, "<annotatedElement xmi:idref='" + var4.ref + "'/>");
         }

         String var6 = var0.bins.get(var2.sid);
         String var7 = sixtm.Edits.newId(var6);
         int[][] var8 = sixtm.Edits.linkGeom(var4, var3);
         var6 = sixtm.Edits.binAddRoot(
            var6,
            "<mdElement elementClass='NoteAnchor' xmi:id='"
               + var7
               + "'>\n\t\t<linkFirstEndID xmi:idref='"
               + var4.vid
               + "'/>\n\t\t<linkSecondEndID xmi:idref='"
               + var3.vid
               + "'/>\n\t\t<geometry>"
               + sixtm.Edits.gstr(var8)
               + "</geometry>\n\t</mdElement>"
         );
         return new sixtm.Project.State(var9, var0.bins).withBin(var2.sid, fitFrame(var6));
      }
   }

   static sixtm.Project.State createGeneralization(
      sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, sixtm.DiagramData.View var3, sixtm.DiagramData.View var4
   ) {
      if (var3.ref != null && var4.ref != null && !var3.ref.equals(var4.ref)) {
         String var5 = var0.text;
         String var6 = sixtm.Edits.newId(var5);
         var5 = sixtm.Edits.insertInto(var5, var3.ref, "<generalization xmi:type='uml:Generalization' xmi:id='" + var6 + "' general='" + var4.ref + "'/>");
         String var7 = var0.bins.get(var2.sid);
         String var8 = sixtm.Edits.newId(var7);
         int[][] var9 = sixtm.Edits.linkGeom(var4, var3);
         var7 = sixtm.Edits.binAddRoot(
            var7,
            "<mdElement elementClass='Generalization' xmi:id='"
               + var8
               + "'>\n\t\t<elementID xmi:idref='"
               + var6
               + "'/>\n\t\t<linkFirstEndID xmi:idref='"
               + var4.vid
               + "'/>\n\t\t<linkSecondEndID xmi:idref='"
               + var3.vid
               + "'/>\n\t\t<geometry>"
               + sixtm.Edits.gstr(var9)
               + "</geometry>\n\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t<compartment compartmentID='CONVEYED_INFORMATION_A' isContentLocked='true'/>\n\t\t<compartment compartmentID='CONVEYED_INFORMATION_B' isContentLocked='true'/>\n\t\t<nameVisible xmi:value='true'/>\n\t\t<mdOwnedViews/>\n\t</mdElement>"
         );
         var5 = sixtm.Edits.addUsed(var5, var2.id, List.of(var6));
         return new sixtm.Project.State(var5, var0.bins).withBin(var2.sid, fitFrame(var7));
      } else {
         throw new sixtm.Edits.EditError("Choisis deux éléments différents.");
      }
   }

   static sixtm.Project.State createComposition(
      sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, sixtm.DiagramData.View var3, sixtm.DiagramData.View var4, String var5
   ) {
      if (var3.ref != null && var4.ref != null && !var3.ref.equals(var4.ref)) {
         String var6 = var0.text;
         String var7 = sixtm.Edits.newId(var6);
         String var8 = sixtm.Edits.newId(var6 + var7);
         String var9 = sixtm.Edits.newId(var6 + var8);
         var6 = sixtm.Edits.insertInto(
            var6,
            var3.ref,
            "<ownedAttribute xmi:type='uml:Property' xmi:id='"
               + var8
               + "'"
               + (var5.isEmpty() ? "" : " name='" + sixtm.Util.xesc(var5) + "'")
               + " visibility='private' aggregation='composite' type='"
               + var4.ref
               + "' association='"
               + var7
               + "'/>"
         );
         var6 = sixtm.Edits.insertInto(
            var6,
            var1.ownerPackageId(var3.ref),
            "<packagedElement xmi:type='uml:Association' xmi:id='"
               + var7
               + "'><memberEnd xmi:idref='"
               + var8
               + "'/><memberEnd xmi:idref='"
               + var9
               + "'/><ownedEnd xmi:type='uml:Property' xmi:id='"
               + var9
               + "' visibility='private' type='"
               + var3.ref
               + "' association='"
               + var7
               + "'/></packagedElement>"
         );
         sixtm.Model.Rel var10 = new sixtm.Model.Rel();
         var10.id = var7;
         var10.kind = "Association";
         var10.from.add(var3.ref);
         var10.to.add(var4.ref);
         var10.ends = List.of(var8, var9);
         var10.endTypes = Map.of(var8, var4.ref, var9, var3.ref);
         var10.name = "";
         String var11 = var0.bins.get(var2.sid);
         var11 = sixtm.Edits.binAddRoot(var11, sixtm.Edits.pathXml(var11, var1, var10, var4, var3));
         var6 = sixtm.Edits.addUsed(var6, var2.id, List.of(var7, var8, var9));
         return new sixtm.Project.State(var6, var0.bins).withBin(var2.sid, fitFrame(var11));
      } else {
         throw new sixtm.Edits.EditError("Choisis deux blocs différents.");
      }
   }

   static sixtm.Project.State createInContainer(
      sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, sixtm.DiagramData var3, String var4, String var5, double var6, double var8
   ) {
      sixtm.DiagramData.View var10 = !var4.equals("Package") && !var4.equals("Actor") && !var4.equals("BlockExt")
         ? deepest(var3, var6, var8, Set.of("Package"))
         : null;
      if ((var10 == null || var10.ref == null || !var1.byId.containsKey(var10.ref)) && !var4.equals("Package")) {
         return sixtm.Edits.createNode(var0, var1, var2, var4, var5, var6, var8);
      } else {
         String var11 = var10 != null && var10.ref != null ? var10.ref : homePackage(var1, var4, sixtm.Edits.diaPkg(var1, var2));
         String var12 = sixtm.Edits.addElement(var0.text, var11, var4, var5);
         String var13 = sixtm.Edits.lastNew;
         String var14 = var4.equals("Actor") ? "Actor" : (var4.equals("UseCase") ? "UseCase" : (var4.equals("Package") ? "Package" : "Class"));
         double var15 = var4.equals("Actor") ? 80.0 : (var4.equals("Package") ? 360.0 : 170.0);
         double var17 = var4.equals("Actor") ? 42.0 : (var4.equals("Package") ? 260.0 : (var4.equals("UseCase") ? 62.0 : 70.0));
         String var19 = var0.bins.get(var2.sid);
         String var20 = sixtm.Edits.newId(var19 + var12.length());
         String var21 = sixtm.Edits.shapeXml(
            var20, var14, var13, var4.equals("Package") ? var6 : var6 - var15 / 2.0, var4.equals("Package") ? var8 : var8 - var17 / 2.0, var15, var17
         );
         var19 = var10 != null && var10.ref != null ? binAddInto(var19, var10.vid, var21) : sixtm.Edits.binAddRoot(var19, var21);
         var12 = sixtm.Edits.addUsed(var12, var2.id, List.of(var13));
         return new sixtm.Project.State(var12, var0.bins).withBin(var2.sid, fitFrame(var19));
      }
   }

   static String homePackage(sixtm.Model var0, String var1, String var2) {
      String var3 = var1.equals("Actor") ? "partiesprenantes" : (var1.equals("BlockExt") ? "systemesexternes" : null);
      if (var3 == null) {
         return var2;
      } else {
         String var4 = null;
         int var5 = 99;

         for (sixtm.Model.El var7 : var0.byId.values()) {
            if (var7.type.equals("uml:Package") && sixtm.ReportGen.norm(var7.name).equals(var3)) {
               int var8 = 0;

               for (Node var9 = var7.el.getParentNode(); var9 != null; var9 = var9.getParentNode()) {
                  var8++;
               }

               String var12 = var2;
               boolean var10 = false;

               for (Node var11 = var7.el.getParentNode(); var11 instanceof Element; var11 = var11.getParentNode()) {
                  if (var12.equals(((Element)var11).getAttribute("xmi:id"))) {
                     var10 = true;
                  }
               }

               int var13 = var10 ? var8 - 50 : var8;
               if (var4 == null || var13 < var5) {
                  var4 = var7.id;
                  var5 = var13;
               }
            }
         }

         return var4 != null ? var4 : var2;
      }
   }

   static boolean isPkg(sixtm.Model.El var0) {
      return var0 != null && (var0.type.equals("uml:Package") || var0.type.equals("uml:Model"));
   }

   static boolean isBlockLike(sixtm.Model var0, sixtm.Model.El var1) {
      return var1 != null && var1.type.equals("uml:Class") && !var0.reqById.containsKey(var1.id);
   }

   static String addOwnedDiagram(String var0, String var1, String var2) {
      int var3 = sixtm.Edits.findStart(var0, var1);
      sixtm.Edits.Tag var4 = sixtm.Edits.parseTag(var0, var3);
      String var5 = sixtm.Edits.lineIndent(var0, var3);
      if (var4.self) {
         return var0.substring(0, var4.end - 2)
            + ">\n"
            + var5
            + "\t<xmi:Extension extender='MagicDraw UML 19.0'>\n"
            + var5
            + "\t\t<modelExtension>\n"
            + var2
            + "\n"
            + var5
            + "\t\t</modelExtension>\n"
            + var5
            + "\t</xmi:Extension>\n"
            + var5
            + "</"
            + var4.name
            + ">"
            + var0.substring(var4.end);
      } else {
         int var6 = var4.end;
         int var7 = var6;

         while (var7 < var0.length() && Character.isWhitespace(var0.charAt(var7))) {
            var7++;
         }

         if (var0.startsWith("<xmi:Extension", var7)) {
            int[] var8 = sixtm.Edits.spanOf(var0, var7);
            int var9 = var0.indexOf("<modelExtension", var7);
            if (var9 > 0 && var9 < var8[1]) {
               sixtm.Edits.Tag var12 = sixtm.Edits.parseTag(var0, var9);
               if (var12.self) {
                  return var0.substring(0, var9) + "<modelExtension>\n" + var2 + "\n" + var5 + "\t\t</modelExtension>" + var0.substring(var12.end);
               } else {
                  int var11 = var0.indexOf("</modelExtension>", var9);
                  return var0.substring(0, var11) + var2 + "\n" + var5 + "\t\t" + var0.substring(var11);
               }
            } else {
               int var10 = var0.lastIndexOf("</xmi:Extension>", var8[1]);
               return var0.substring(0, var10) + "\t<modelExtension>\n" + var2 + "\n" + var5 + "\t\t</modelExtension>\n" + var5 + "\t" + var0.substring(var10);
            }
         } else {
            return var0.substring(0, var6)
               + "\n"
               + var5
               + "\t<xmi:Extension extender='MagicDraw UML 19.0'>\n"
               + var5
               + "\t\t<modelExtension>\n"
               + var2
               + "\n"
               + var5
               + "\t\t</modelExtension>\n"
               + var5
               + "\t</xmi:Extension>"
               + var0.substring(var6);
         }
      }
   }

   static sixtm.Project.State createDiagram(sixtm.Project.State var0, sixtm.Model var1, String var2, int var3, String var4) {
      String[] var5 = DIA_TYPES[var3];
      String var6 = var0.text;
      sixtm.Model.El var7 = var2 == null ? null : var1.byId.get(var2);
      String var8 = var7 == null ? var1.modelEl.getAttribute("xmi:id") : (isPkg(var7) ? var7.id : var1.ownerPackageId(var7.id));
      String var10 = null;
      String var11 = var5[4];
      String var9;
      switch (var11) {
         case "pkg":
            var9 = var8;
            break;
         case "block":
            if (!isBlockLike(var1, var7)) {
               throw new sixtm.Edits.EditError("Sélectionne d'abord un bloc dans l'arborescence : ce diagramme montre l'intérieur d'un bloc.");
            }

            var9 = var7.id;
            var10 = var7.id;
            break;
         default:
            String var13 = var5[4].equals("sm") ? "uml:StateMachine" : (var5[4].equals("int") ? "uml:Interaction" : "uml:Activity");
            if (var7 != null && var7.type.equals(var13)) {
               var9 = var7.id;
            } else {
               String var14 = sixtm.Edits.newId(var6);
               boolean var15 = var7 != null && (isBlockLike(var1, var7) || var7.type.equals("uml:UseCase") || var7.type.equals("uml:Actor"));
               String var16 = var5[4].equals("sm")
                  ? "<region xmi:type='uml:Region' xmi:id='" + sixtm.Edits.newId(var6 + var14) + "' visibility='public'/>"
                  : "";
               String var17 = "<"
                  + (var15 ? "ownedBehavior" : "packagedElement")
                  + " xmi:type='"
                  + var13
                  + "' xmi:id='"
                  + var14
                  + "' name='"
                  + sixtm.Util.xesc(var4)
                  + "' visibility='public'"
                  + (var16.isEmpty() ? "/>" : ">" + var16 + "</" + (var15 ? "ownedBehavior" : "packagedElement") + ">");
               var6 = sixtm.Edits.insertInto(var6, var15 ? var7.id : var8, var17);
               if (var15) {
                  int var18 = sixtm.Edits.findStart(var6, var7.id);
                  if (sixtm.Edits.parseTag(var6, var18).attrs.stream().noneMatch(var0x -> var0x[0].equals("classifierBehavior"))) {
                     var6 = sixtm.Edits.setAttr(var6, var18, "classifierBehavior", var14);
                  }
               }

               var9 = var14;
            }

            var10 = var9;
      }

      var11 = sixtm.Edits.newId(var6);
      String var22 = "BINARY-" + UUID.randomUUID();
      String var23 = sixtm.Edits.newId(var6 + var11);
      double var24 = var5[2].equals("Sequence Diagram") ? 700.0 : 800.0;
      double var25 = var5[2].equals("Sequence Diagram") ? 500.0 : 560.0;
      String var26 = "<?xml version='1.0' encoding='UTF-8'?>\n\n<mdOwnedViews>\n\t<mdElement elementClass='DiagramFrame' xmi:id='"
         + var23
         + "'>\n\t\t<elementID xmi:idref='"
         + var11
         + "'/>\n\t\t<geometry>"
         + g4(5.0, 5.0, var24, var25)
         + "</geometry>\n\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t<mdOwnedViews/>\n\t</mdElement>\n</mdOwnedViews>\n";
      String var19 = "<ownedDiagram xmi:type='uml:Diagram' xmi:id='"
         + var11
         + "' name='"
         + sixtm.Util.xesc(var4)
         + "' visibility='public'"
         + (var10 != null ? " context='" + var10 + "'" : "")
         + " ownerOfDiagram='"
         + var9
         + "'>\n\t<xmi:Extension extender='MagicDraw UML 19.0'>\n\t\t<diagramRepresentation>\n\t\t\t<diagram:DiagramRepresentationObject ID='"
         + sixtm.Edits.newId(var6 + "r")
         + "' initialFrameSizeSet='true' requiredFeature='"
         + (
            var5[3].equals("req")
               ? "com.nomagic.requirements#Cameo Requirements Modeler;UML_Standard_Profile.mdzip;MD Customization for Requirements.mdzip"
               : "com.nomagic.magicdraw.plugins.impl.sysml#SysML;MD_customization_for_SysML.mdzip;UML_Standard_Profile.mdzip"
         )
         + "' type='"
         + var5[1]
         + "' umlType='"
         + var5[2]
         + "' xmi:id='"
         + sixtm.Edits.newId(var6 + "o")
         + "' xmi:version='2.0' xmlns:binary='http://www.nomagic.com/ns/cameo/client/binary/1.0' xmlns:diagram='http://www.nomagic.com/ns/magicdraw/core/diagram/1.0' xmlns:xmi='http://www.omg.org/XMI' xmlns:xsi='http://www.w3.org/2001/XMLSchema-instance'>\n\t\t\t\t<diagramContents contentHash='"
         + UUID.randomUUID()
         + "' exporterName='MagicDraw UML' exporterVersion='19.0 v9' xmi:id='"
         + sixtm.Edits.newId(var6 + "c")
         + "'>\n\t\t\t\t\t<binaryObject streamContentID='"
         + var22
         + "' xmi:id='"
         + sixtm.Edits.newId(var6 + "b")
         + "' xsi:type='binary:StreamIdentityBinaryObject'/>\n\t\t\t\t</diagramContents>\n\t\t\t</diagram:DiagramRepresentationObject>\n\t\t</diagramRepresentation>\n\t</xmi:Extension>\n</ownedDiagram>";
      var6 = addOwnedDiagram(var6, var9, var19);
      lastDia = var11;
      return new sixtm.Project.State(var6, var0.bins).withBin(var22, var26);
   }

   static sixtm.Project.State setLinkPoints(sixtm.Project.State var0, sixtm.Model.Dia var1, sixtm.DiagramData.View var2, double[][] var3) {
      String var4 = var0.bins.get(var1.sid);
      int[][] var5 = new int[var3.length][];

      for (int var6 = 0; var6 < var3.length; var6++) {
         var5[var6] = new int[]{(int)Math.round(var3[var6][0]), (int)Math.round(var3[var6][1])};
      }

      var4 = sixtm.Edits.binSetGeom(var4, var2.vid, sixtm.Edits.gstr(var5));

      for (sixtm.DiagramData.View var7 : var2.kids) {
         if ("Role".equals(var7.cls)) {
            int[] var8 = var7.vid.equals(var2.r1) ? var5[0] : (var7.vid.equals(var2.r2) ? var5[var5.length - 1] : null);
            if (var8 != null) {
               var4 = sixtm.Edits.binSetGeom(var4, var7.vid, var8[0] - 5 + ", " + (var8[1] - 5) + ", 10, 10");
            }
         }
      }

      return var0.withBin(var1.sid, fitFrame(var4));
   }

   static double[] toBorder(sixtm.DiagramData.View var0, double var1, double var3) {
      double var5 = var0.x;
      double var7 = var0.y;
      double var9 = var0.x + var0.w;
      double var11 = var0.y + Math.max(var0.h, var0.drawnH);
      double var13 = Math.max(var5, Math.min(var9, var1));
      double var15 = Math.max(var7, Math.min(var11, var3));
      double var17 = Math.abs(var13 - var5);
      double var19 = Math.abs(var9 - var13);
      double var21 = Math.abs(var15 - var7);
      double var23 = Math.abs(var11 - var15);
      double var25 = Math.min(Math.min(var17, var19), Math.min(var21, var23));
      if (var25 == var17) {
         var13 = var5;
      } else if (var25 == var19) {
         var13 = var9;
      } else if (var25 == var21) {
         var15 = var7;
      } else {
         var15 = var11;
      }

      return new double[]{var13, var15};
   }

   static double[][] rectilinear(sixtm.DiagramData.View var0, sixtm.DiagramData.View var1) {
      double var2 = var1.x;
      double var4 = var1.y;
      double var6 = var1.x + var1.w;
      double var8 = var1.y + Math.max(var1.h, var1.drawnH);
      double var10 = var0.x;
      double var12 = var0.y;
      double var14 = var0.x + var0.w;
      double var16 = var0.y + Math.max(var0.h, var0.drawnH);
      double var18 = (var2 + var6) / 2.0;
      double var20 = (var4 + var8) / 2.0;
      double var22 = (var10 + var14) / 2.0;
      double var24 = (var12 + var16) / 2.0;
      double var26 = Math.max(var2, var10);
      double var28 = Math.min(var6, var14);
      double var30 = Math.max(var4, var12);
      double var32 = Math.min(var8, var16);
      if (var28 - var26 > 10.0) {
         double var43 = (var26 + var28) / 2.0;
         return var24 > var20 ? new double[][]{{var43, var12}, {var43, var8}} : new double[][]{{var43, var16}, {var43, var4}};
      } else if (var32 - var30 > 10.0) {
         double var42 = (var30 + var32) / 2.0;
         return var22 > var18 ? new double[][]{{var10, var42}, {var6, var42}} : new double[][]{{var14, var42}, {var2, var42}};
      } else if (Math.abs(var22 - var18) >= Math.abs(var24 - var20)) {
         boolean var41 = var22 > var18;
         double var44 = var41 ? var6 : var2;
         double var45 = var41 ? var10 : var14;
         double var46 = (var44 + var45) / 2.0;
         return new double[][]{{var45, var24}, {var46, var24}, {var46, var20}, {var44, var20}};
      } else {
         boolean var34 = var24 > var20;
         double var35 = var34 ? var8 : var4;
         double var37 = var34 ? var12 : var16;
         double var39 = (var35 + var37) / 2.0;
         return new double[][]{{var22, var37}, {var22, var39}, {var18, var39}, {var18, var35}};
      }
   }
}
