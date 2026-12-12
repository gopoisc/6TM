package sixtm;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.w3c.dom.Element;

final class Edits {
   static String lastNew;
   static sixtm.Model.Rel lastRel;
   static final Pattern TAGNAME = Pattern.compile("<([^\\s<>/]+)");
   static final Pattern ATTR = Pattern.compile("\\G\\s*(?:([^\\s=<>/]+)\\s*=\\s*('[^']*'|\"[^\"]*\")|(/?)>)");
   static final Random RND = new Random();
   static final Pattern REF_RE = Pattern.compile(
      "(?:xmi:idref|\\stype|\\sassociation|\\saddition|\\sextendedCase|\\sgeneral|\\ssource|\\starget|\\srepresents|\\sclassifierBehavior|\\sbase_\\w+|\\sownerOfDiagram|\\scontext|\\sevent|\\ssignature)=['\"]([^'\"\\s]+)['\"]|href=['\"]#([^'\"]+)['\"]|<usedElements>([^<]+)</usedElements>"
   );
   static final Pattern ID_RE = Pattern.compile("xmi:id=['\"]([^'\"]+)['\"]");
   static final Set<String> DRAW_KINDS = Set.of(
      "Association", "Include", "Extend", "DeriveReqt", "Satisfy", "Refine", "Verify", "Trace", "Copy", "Abstraction", "Dependency"
   );

   private Edits() {
   }

   static int findStart(String var0, String var1) {
      int var2 = var0.indexOf("xmi:id='" + var1 + "'");
      if (var2 < 0) {
         var2 = var0.indexOf("xmi:id=\"" + var1 + "\"");
      }

      if (var2 < 0) {
         throw new sixtm.Edits.EditError("Élément introuvable dans le fichier.");
      } else {
         return var0.lastIndexOf(60, var2);
      }
   }

   static sixtm.Edits.Tag parseTag(String var0, int var1) {
      Matcher var2 = TAGNAME.matcher(var0);
      if (var2.find(var1) && var2.start() == var1) {
         sixtm.Edits.Tag var3 = new sixtm.Edits.Tag();
         var3.name = var2.group(1);
         int var4 = var2.end();

         for (Matcher var5 = ATTR.matcher(var0); var5.find(var4); var4 = var5.end()) {
            if (var5.group(1) == null) {
               var3.end = var5.end();
               var3.self = "/".equals(var5.group(3));
               return var3;
            }

            String var6 = var5.group(2);
            var3.attrs.add(new String[]{var5.group(1), var6.substring(1, var6.length() - 1)});
            var3.pos.add(new int[]{var4, var5.end()});
         }

         throw new sixtm.Edits.EditError("Balise illisible.");
      } else {
         throw new sixtm.Edits.EditError("Balise illisible.");
      }
   }

   static int[] spanOf(String var0, int var1) {
      sixtm.Edits.Tag var2 = parseTag(var0, var1);
      if (var2.self) {
         return new int[]{var1, var2.end};
      } else {
         Matcher var3 = Pattern.compile("<(/?)" + Pattern.quote(var2.name) + "(?=[\\s>/])").matcher(var0);
         int var4 = 1;
         int var5 = var2.end;

         while (var3.find(var5)) {
            if (!var3.group(1).isEmpty()) {
               if (--var4 == 0) {
                  return new int[]{var1, var0.indexOf(62, var3.start()) + 1};
               }

               var5 = var3.end();
            } else {
               sixtm.Edits.Tag var6 = parseTag(var0, var3.start());
               if (!var6.self) {
                  var4++;
               }

               var5 = var6.end;
            }
         }

         throw new sixtm.Edits.EditError("Fin de l'élément introuvable.");
      }
   }

   static String setAttr(String var0, int var1, String var2, String var3) {
      sixtm.Edits.Tag var4 = parseTag(var0, var1);
      String var5 = var3 == null ? "" : " " + var2 + "='" + sixtm.Util.xesc(var3) + "'";

      for (int var6 = 0; var6 < var4.attrs.size(); var6++) {
         if (var4.attrs.get(var6)[0].equals(var2)) {
            int[] var7 = var4.pos.get(var6);
            return var0.substring(0, var7[0]) + var5 + var0.substring(var7[1]);
         }
      }

      if (var3 == null) {
         return var0;
      } else {
         int var8 = var4.pos.isEmpty() ? var1 + 1 + var4.name.length() : var4.pos.get(var4.pos.size() - 1)[1];
         return var0.substring(0, var8) + var5 + var0.substring(var8);
      }
   }

   static String cut(String var0, int var1, int var2) {
      int var3 = var1;

      while (var3 > 0 && (var0.charAt(var3 - 1) == ' ' || var0.charAt(var3 - 1) == '\t')) {
         var3--;
      }

      if (var3 > 0 && var0.charAt(var3 - 1) == '\n') {
         var3--;
      }

      return var0.substring(0, var3) + var0.substring(var2);
   }

   static String lineIndent(String var0, int var1) {
      int var2 = var0.lastIndexOf(10, var1) + 1;
      String var3 = var0.substring(var2, var1);
      int var4 = 0;

      while (var4 < var3.length() && (var3.charAt(var4) == '\t' || var3.charAt(var4) == ' ')) {
         var4++;
      }

      return var3.substring(0, var4);
   }

   static String insertInto(String var0, String var1, String var2) {
      int var3 = findStart(var0, var1);
      int[] var4 = spanOf(var0, var3);
      sixtm.Edits.Tag var5 = parseTag(var0, var3);
      String var6 = lineIndent(var0, var3);
      if (var5.self) {
         return var0.substring(0, var5.end - 2) + ">\n" + var6 + "\t" + var2 + "\n" + var6 + "</" + var5.name + ">" + var0.substring(var5.end);
      } else {
         int var7 = var0.lastIndexOf("</" + var5.name, var4[1] - 1);
         return var0.substring(0, var7) + "\t" + var2 + "\n" + var6 + var0.substring(var7);
      }
   }

   static String addRoot(String var0, String var1) {
      int var2 = var0.lastIndexOf("</xmi:XMI>");
      if (var2 < 0) {
         throw new sixtm.Edits.EditError("Fin du fichier XMI introuvable.");
      } else {
         return var0.substring(0, var2) + "\t" + var1 + "\n" + var0.substring(var2);
      }
   }

   static List<int[]> appsFor(String var0, String var1, List<String> var2) {
      ArrayList var3 = new ArrayList();
      int var4 = Math.max(0, var0.indexOf("</uml:Model>"));

      for (String var8 : new String[]{"'", "\""}) {
         String var9 = "=" + var8 + var1 + var8;

         for (int var10 = var0.indexOf(var9, var4); var10 >= 0; var10 = var0.indexOf(var9, var10 + 1)) {
            int var11 = var0.lastIndexOf(32, var10);
            String var12 = var0.substring(var11 + 1, var10);
            if (var12.startsWith("base_")) {
               int var13 = var0.lastIndexOf(60, var10);
               if (!var3.contains(var13)) {
                  var3.add(var13);
               }
            }
         }
      }

      var3.sort(Comparator.reverseOrder());
      ArrayList var14 = new ArrayList();

      for (int var16 : (Iterable<Integer>)(Iterable)(var3)) {
         var14.add(new int[]{var16});
         if (var2 != null) {
            var2.add(parseTag(var0, var16).name);
         }
      }

      return var14;
   }

   static String newId(String var0) {
      String var1;
      do {
         var1 = "_19_0_4_"
            + Integer.toHexString(RND.nextInt(268435455))
            + "_"
            + System.currentTimeMillis()
            + "_"
            + String.format("%06d", RND.nextInt(1000000))
            + "_"
            + (10000 + RND.nextInt(89999));
      } while (var0.contains(var1));

      return var1;
   }

   static Map<String, String> prefixes(String var0) {
      int var1 = var0.indexOf("<xmi:XMI");
      String var2 = var0.substring(0, var0.indexOf(62, Math.max(0, var1)) + 1);
      HashMap var3 = new HashMap();
      Matcher var4 = Pattern.compile("xmlns:([\\w.-]+)=['\"]([^'\"]+)['\"]").matcher(var2);

      while (var4.find()) {
         if (var4.group(2).matches(".*/SysML/\\d+/SysML$") || var4.group(2).matches("(?i).*SysML\\.xmi$")) {
            var3.put("sysml", var4.group(1));
         }

         if (var4.group(2).endsWith("StandardProfile")) {
            var3.put("std", var4.group(1));
         }

         if (var4.group(1).equals("IE29110")) {
            var3.put("ie", "IE29110");
         }
      }

      return var3;
   }

   static String sysml(String var0) {
      String var1 = prefixes(var0).get("sysml");
      if (var1 == null) {
         throw new sixtm.Edits.EditError("Le profil SysML n'est pas déclaré dans ce projet.");
      } else {
         return var1;
      }
   }

   static String rename(String var0, String var1, String var2) {
      return setAttr(var0, findStart(var0, var1), "name", var2);
   }

   static String addLink(String var0, sixtm.Model var1, String var2, String var3, String var4) {
      if (var3.equals(var4)) {
         throw new sixtm.Edits.EditError("Un élément ne peut pas être lié à lui-même.");
      } else {
         for (sixtm.Model.Rel var6 : var1.rels) {
            if (var6.kind.equals(var2) && var6.from.contains(var3) && var6.to.contains(var4)) {
               throw new sixtm.Edits.EditError("Ce lien existe déjà.");
            }
         }

         String var8 = sysml(var0);
         String var9 = newId(var0);
         lastRel = new sixtm.Model.Rel();
         lastRel.id = var9;
         lastRel.kind = var2;
         lastRel.from.add(var3);
         lastRel.to.add(var4);
         var0 = insertInto(
            var0,
            var1.ownerPackageId(var3),
            "<packagedElement xmi:type='uml:Abstraction' xmi:id='"
               + var9
               + "'><client xmi:idref='"
               + var3
               + "'/><supplier xmi:idref='"
               + var4
               + "'/></packagedElement>"
         );
         return addRoot(var0, "<" + var8 + ":" + var2 + " xmi:id='" + newId(var0) + "' base_Abstraction='" + var9 + "'/>");
      }
   }

   static String setRelKind(String var0, sixtm.Model var1, String var2, String var3) {
      sixtm.Model.El var4 = var1.byId.get(var2);
      if (var4 != null && var4.type.equals("uml:Abstraction")) {
         ArrayList var5 = new ArrayList();
         List var6 = appsFor(var0, var2, var5);

         for (int var7 = 0; var7 < var6.size(); var7++) {
            String var8 = (String)var5.get(var7);
            if (sixtm.Model.KNOWN.contains(var8.substring(var8.indexOf(58) + 1))) {
               int[] var9 = spanOf(var0, ((int[])var6.get(var7))[0]);
               var0 = cut(var0, var9[0], var9[1]);
            }
         }

         return addRoot(var0, "<" + sysml(var0) + ":" + var3 + " xmi:id='" + newId(var0) + "' base_Abstraction='" + var2 + "'/>");
      } else {
         throw new sixtm.Edits.EditError("Seuls les liens de traçabilité peuvent changer de type.");
      }
   }

   static String reverseRel(String var0, String var1) {
      int var2 = findStart(var0, var1);
      int[] var3 = spanOf(var0, var2);
      String var4 = var0.substring(var3[0], var3[1]);
      if (var4.contains("<client") && var4.contains("<supplier")) {
         var4 = var4.replace("<client ", "<\u0001 ")
            .replace("<client>", "<\u0001>")
            .replace("</client>", "</\u0001>")
            .replace("<supplier ", "<client ")
            .replace("<supplier>", "<client>")
            .replace("</supplier>", "</client>")
            .replace("<\u0001 ", "<supplier ")
            .replace("<\u0001>", "<supplier>")
            .replace("</\u0001>", "</supplier>");
         return var0.substring(0, var3[0]) + var4 + var0.substring(var3[1]);
      } else {
         throw new sixtm.Edits.EditError("Ce lien ne peut pas être inversé ici.");
      }
   }

   static String binReverseLink(String var0, String var1) {
      Matcher var2 = Pattern.compile("<elementID xmi:idref=['\"]" + Pattern.quote(var1) + "['\"]\\s*/>").matcher(var0);
      StringBuilder var3 = new StringBuilder();
      int var4 = 0;

      while (var2.find()) {
         int var5 = var2.end();
         int var6 = var0.indexOf("<mdOwnedViews", var5);
         int var7 = var0.indexOf("</mdElement>", var5);
         int var8 = var6 < 0 ? var7 : (var7 < 0 ? var6 : Math.min(var6, var7));
         if (var8 >= 0) {
            String var9 = var0.substring(var5, var8);
            Matcher var10 = Pattern.compile("<linkFirstEndID xmi:idref=(['\"])([^'\"]+)\\1").matcher(var9);
            Matcher var11 = Pattern.compile("<linkSecondEndID xmi:idref=(['\"])([^'\"]+)\\1").matcher(var9);
            if (var10.find() && var11.find()) {
               String var12 = var10.group(2);
               String var13 = var11.group(2);
               var9 = var9.replace(
                     "<linkFirstEndID xmi:idref=" + var10.group(1) + var12 + var10.group(1), "<linkFirstEndID xmi:idref=" + var10.group(1) + var10.group(1)
                  )
                  .replace(
                     "<linkSecondEndID xmi:idref=" + var11.group(1) + var13 + var11.group(1),
                     "<linkSecondEndID xmi:idref=" + var11.group(1) + var12 + var11.group(1)
                  )
                  .replace("\u0002", var13);
               Matcher var14 = Pattern.compile("<geometry>([^<]*)</geometry>").matcher(var9);
               if (var14.find() && var14.group(1).contains(";")) {
                  ArrayList var15 = new ArrayList();

                  for (String var19 : var14.group(1).split(";")) {
                     if (!var19.isBlank()) {
                        var15.add(var19.trim());
                     }
                  }

                  Collections.reverse(var15);
                  var9 = var9.substring(0, var14.start(1)) + String.join("; ", var15) + ";" + var9.substring(var14.end(1));
               }

               var3.append(var0, var4, var5).append(var9);
               var4 = var8;
            }
         }
      }

      var3.append(var0.substring(var4));
      return var3.toString();
   }

   static String binSetText(String var0, String var1, String var2) {
      int var3 = var0.indexOf("xmi:id='" + var1 + "'");
      if (var3 < 0) {
         var3 = var0.indexOf("xmi:id=\"" + var1 + "\"");
      }

      if (var3 < 0) {
         throw new sixtm.Edits.EditError("Note introuvable dans le diagramme.");
      } else {
         int var4 = var0.indexOf("<text>", var3);
         int var5 = var0.indexOf("</text>", var3);
         int var6 = var0.indexOf("</mdElement>", var3);
         if (var4 >= 0 && var5 >= var4 && (var6 < 0 || var5 <= var6)) {
            return var0.substring(0, var4 + 6) + sixtm.Util.xesc(var2) + var0.substring(var5);
         } else {
            throw new sixtm.Edits.EditError("Cette note n'a pas de texte modifiable.");
         }
      }
   }

   static sixtm.Project.State syncTexts(sixtm.Project.State var0, sixtm.Model var1, sixtm.Model var2) {
      LinkedHashMap var3 = null;
      Iterator var4 = var0.bins.entrySet().iterator();

      while (true) {
         Entry var5;
         String var6;
         sixtm.DiagramData var7;
         while (true) {
            if (!var4.hasNext()) {
               return var3 == null ? var0 : new sixtm.Project.State(var0.text, var3);
            }

            var5 = (Entry)var4.next();
            var6 = (String)var5.getValue();
            if (var6 != null && var6.contains("<text>")) {
               try {
                  var7 = new sixtm.DiagramData(var6);
                  break;
               } catch (Exception var17) {
               }
            }
         }

         String var8 = var6;

         for (sixtm.DiagramData.View var10 : var7.texts) {
            if (var10.parent != null && var10.parent.ref != null) {
               String var11 = sixtm.DiagramCanvas.liveText(var1, var10);
               String var12 = sixtm.DiagramCanvas.liveText(var2, var10);
               if (!var11.equals(var12)) {
                  int var13 = var8.indexOf("xmi:id='" + var10.vid + "'");
                  if (var13 < 0) {
                     var13 = var8.indexOf("xmi:id=\"" + var10.vid + "\"");
                  }

                  if (var13 >= 0) {
                     int var14 = var8.indexOf("<text>", var13);
                     int var15 = var8.indexOf("</text>", var13);
                     int var16 = var8.indexOf("</mdElement>", var13);
                     if (var14 >= 0 && var15 >= var14 && (var16 < 0 || var15 <= var16)) {
                        var8 = var8.substring(0, var14 + 6) + sixtm.Util.xesc(var12) + var8.substring(var15);
                     }
                  }
               }
            }
         }

         if (!var8.equals(var6)) {
            if (var3 == null) {
               var3 = new LinkedHashMap<>(var0.bins);
            }

            var3.put((String)var5.getKey(), var8);
         }
      }
   }

   static String setComment(String var0, String var1, String var2) {
      int var3 = findStart(var0, var1);
      sixtm.Edits.Tag var4 = parseTag(var0, var3);

      for (String[] var6 : var4.attrs) {
         if (var6[0].equals("body")) {
            return setAttr(var0, var3, "body", var2);
         }
      }

      if (!var4.self) {
         int[] var8 = spanOf(var0, var3);
         String var9 = var0.substring(var8[0], var8[1]);
         Matcher var7 = Pattern.compile("<body>([\\s\\S]*?)</body>").matcher(var9);
         if (var7.find()) {
            return var0.substring(0, var8[0] + var7.start(1)) + sixtm.Util.xesc(var2) + var0.substring(var8[0] + var7.end(1));
         }
      }

      return setAttr(var0, var3, "body", var2);
   }

   static Element child(Element var0, String var1) {
      for (Element var3 : sixtm.Model.children(var0)) {
         if (var3.getTagName().equals(var1)) {
            return var3;
         }
      }

      return null;
   }

   static int uses(String var0, String var1) {
      int var2 = 0;

      for (String var6 : new String[]{"'", "\""}) {
         String var7 = "=" + var6 + var1 + var6;

         for (int var8 = var0.indexOf(var7); var8 >= 0; var8 = var0.indexOf(var7, var8 + 1)) {
            if (!var0.startsWith("xmi:id", var8 - 6)) {
               var2++;
            }
         }
      }

      return var2;
   }

   static String setTransition(String var0, sixtm.Model var1, String var2, String var3, String var4, String var5) {
      sixtm.Model.El var6 = var1.byId.get(var2);
      if (var6 == null) {
         throw new sixtm.Edits.EditError("Transition introuvable.");
      } else {
         var3 = var3.trim();
         var4 = var4.trim().replaceAll("^\\[|\\]$", "").trim();
         var5 = var5.trim().replaceAll("^/", "").trim();
         String[] var7 = var1.transParts(var6);
         if (!var3.equals(var7[0])) {
            Element var8 = child(var6.el, "trigger");
            String var9 = var8 == null ? "" : var8.getAttribute("event");
            if (var3.isEmpty()) {
               if (var8 != null) {
                  int[] var10 = spanOf(var0, findStart(var0, var8.getAttribute("xmi:id")));
                  var0 = cut(var0, var10[0], var10[1]);
               }
            } else if (!var9.isEmpty() && var1.byId.containsKey(var9) && uses(var0, var9) == 1) {
               var0 = setAttr(var0, findStart(var0, var9), "name", var3);
               sixtm.Model.El var24 = var1.byId.get(var9);
               String var11 = var24.el.getAttribute("signal");
               if (!var11.isEmpty() && var1.byId.containsKey(var11) && uses(var0, var11) == 1) {
                  var0 = setAttr(var0, findStart(var0, var11), "name", var3);
               }
            } else {
               String var23 = newId(var0);
               var0 = insertInto(
                  var0, var1.ownerPackageId(var2), "<packagedElement xmi:type='uml:SignalEvent' xmi:id='" + var23 + "' name='" + sixtm.Util.xesc(var3) + "'/>"
               );
               if (var8 != null) {
                  var0 = setAttr(var0, findStart(var0, var8.getAttribute("xmi:id")), "event", var23);
               } else {
                  var0 = insertInto(var0, var2, "<trigger xmi:type='uml:Trigger' xmi:id='" + newId(var0) + "' visibility='public' event='" + var23 + "'/>");
               }
            }
         }

         if (!var4.equals(var7[1])) {
            int var19 = findStart(var0, var2);
            String var21 = parseTag(var0, var19).attrs.stream().filter(var0x -> var0x[0].equals("guard")).map(var0x -> (String)var0x[1]).findFirst().orElse("");
            Element var25 = child(var6.el, "guard");
            if (var21.isEmpty() && var25 != null) {
               var21 = var25.getAttribute("xmi:id");
            }

            if (!var21.isEmpty()) {
               try {
                  int[] var26 = spanOf(var0, findStart(var0, var21));
                  var0 = cut(var0, var26[0], var26[1]);
               } catch (sixtm.Edits.EditError var13) {
               }

               var0 = setAttr(var0, findStart(var0, var2), "guard", null);
            }

            if (!var4.isEmpty()) {
               String var27 = newId(var0);
               String var12 = newId(var0 + var27);
               var0 = insertInto(
                  var0,
                  var2,
                  "<ownedRule xmi:type='uml:Constraint' xmi:id='"
                     + var27
                     + "'><specification xmi:type='uml:OpaqueExpression' xmi:id='"
                     + var12
                     + "'><body>"
                     + sixtm.Util.xesc(var4)
                     + "</body><language>English</language></specification></ownedRule>"
               );
               var0 = setAttr(var0, findStart(var0, var2), "guard", var27);
            }
         }

         if (!var5.equals(var7[2])) {
            Element var20 = child(var6.el, "effect");
            if (var20 != null && var5.isEmpty()) {
               int[] var22 = spanOf(var0, findStart(var0, var20.getAttribute("xmi:id")));
               var0 = cut(var0, var22[0], var22[1]);
            } else if (var20 != null) {
               var0 = setAttr(var0, findStart(var0, var20.getAttribute("xmi:id")), "name", var5);
            } else if (!var5.isEmpty()) {
               var0 = insertInto(var0, var2, "<effect xmi:type='uml:Activity' xmi:id='" + newId(var0) + "' name='" + sixtm.Util.xesc(var5) + "'/>");
            }
         }

         return var0;
      }
   }

   static String deleteIds(String var0, Collection<String> var1) {
      for (String var3 : var1) {
         if (var3 != null) {
            for (int[] var5 : appsFor(var0, var3, null)) {
               int[] var6 = spanOf(var0, var5[0]);
               var0 = cut(var0, var6[0], var6[1]);
            }

            int var8 = -1;

            try {
               var8 = findStart(var0, var3);
            } catch (sixtm.Edits.EditError var7) {
               var8 = -1;
            }

            if (var8 >= 0) {
               int[] var10 = spanOf(var0, var8);
               var0 = cut(var0, var10[0], var10[1]);
            }

            var0 = sixtm.Sources.dropFor(var0, var3);
            var0 = var0.replaceAll("[\\t ]*<usedObjects href=['\"]#" + Pattern.quote(var3) + "['\"]/>\\n?", "")
               .replaceAll("[\\t ]*<usedElements>" + Pattern.quote(var3) + "</usedElements>\\n?", "");
         }
      }

      return var0;
   }

   static String setReq(String var0, String var1, String var2, String var3, String var4, String var5) {
      String var6 = sysml(var0);
      if (var2 != null) {
         var0 = rename(var0, var1, var2);
      }

      ArrayList var7 = new ArrayList();
      List var8 = appsFor(var0, var1, var7);
      int var9 = var7.indexOf(var6 + ":Requirement");
      if (var9 < 0) {
         var0 = addRoot(
            var0,
            "<"
               + var6
               + ":Requirement xmi:id='"
               + newId(var0)
               + "' base_Class='"
               + var1
               + "' Id='"
               + sixtm.Util.xesc(var3)
               + "' Text='"
               + sixtm.Util.xesc(var4)
               + "'/>"
         );
      } else {
         var0 = setAttr(var0, ((int[])var8.get(var9))[0], "Id", var3);
         var7.clear();
         var8 = appsFor(var0, var1, var7);
         var9 = var7.indexOf(var6 + ":Requirement");
         var0 = setAttr(var0, ((int[])var8.get(var9))[0], "Text", var4);
      }

      if (var5 != null) {
         var7.clear();
         var8 = appsFor(var0, var1, var7);
         ArrayList var10 = new ArrayList();

         for (int var11 = 0; var11 < var7.size(); var11++) {
            if (((String)var7.get(var11)).startsWith("IE29110:Exigence_")) {
               var10.add(var11);
            }
         }

         if (var10.size() == 1 && !var5.isEmpty() && ((String)var7.get((Integer)var10.get(0))).equals("IE29110:" + var5)) {
            return var0;
         }

         if (var10.isEmpty() && var5.isEmpty()) {
            return var0;
         }

         for (int var12 : (Iterable<Integer>)(Iterable)(var10)) {
            int[] var13 = spanOf(var0, ((int[])var8.get(var12))[0]);
            var0 = cut(var0, var13[0], var13[1]);
         }

         if (!var5.isEmpty()) {
            if (!prefixes(var0).containsKey("ie")) {
               throw new sixtm.Edits.EditError("Le profil IE29110 n'est pas déclaré dans ce projet.");
            }

            var0 = addRoot(var0, "<IE29110:" + var5 + " xmi:id='" + newId(var0) + "' base_Element='" + var1 + "'/>");
         }
      }

      return var0;
   }

   static String addReq(String var0, String var1, String var2, String var3, String var4, String var5) {
      String var6 = newId(var0);
      String var7 = var2.isEmpty() ? var3 : var2 + " - " + var3;
      var0 = insertInto(var0, var1, "<packagedElement xmi:type='uml:Class' xmi:id='" + var6 + "' name='" + sixtm.Util.xesc(var7) + "'/>");
      var0 = setReq(var0, var6, null, var2, var4, var5);
      lastNew = var6;
      return var0;
   }

   static String addElement(String var0, String var1, String var2, String var3) {
      String var4 = newId(var0);

      String var5 = switch (var2) {
         case "Actor" -> "uml:Actor";
         case "UseCase" -> "uml:UseCase";
         case "Package" -> "uml:Package";
         default -> "uml:Class";
      };
      var0 = insertInto(var0, var1, "<packagedElement xmi:type='" + var5 + "' xmi:id='" + var4 + "' name='" + sixtm.Util.xesc(var3) + "'/>");
      if (var2.equals("Block") || var2.equals("BlockExt")) {
         var0 = addRoot(var0, "<" + sysml(var0) + ":Block xmi:id='" + newId(var0) + "' base_Class='" + var4 + "'/>");
         if (var2.equals("BlockExt")) {
            var0 = addRoot(var0, "<IE29110:Système_externe xmi:id='" + newId(var0) + "' base_Element='" + var4 + "'/>");
         }
      }

      lastNew = var4;
      return var0;
   }

   static String addAssociation(String var0, sixtm.Model var1, String var2, String var3, String var4, boolean var5) {
      if (var2.equals(var3)) {
         throw new sixtm.Edits.EditError("Choisis deux éléments différents.");
      } else {
         String var6 = newId(var0);
         String var7 = newId(var0);
         String var8 = newId(var0 + var7);
         String var9 = "<packagedElement xmi:type='uml:Association' xmi:id='"
            + var6
            + "'"
            + (var4.isEmpty() ? "" : " name='" + sixtm.Util.xesc(var4) + "'")
            + ">"
            + (var5 ? "<navigableOwnedEnd xmi:idref='" + var8 + "'/>" : "")
            + "<memberEnd xmi:idref='"
            + var8
            + "'/><memberEnd xmi:idref='"
            + var7
            + "'/><ownedEnd xmi:type='uml:Property' xmi:id='"
            + var8
            + "' visibility='public' type='"
            + var3
            + "' association='"
            + var6
            + "'/><ownedEnd xmi:type='uml:Property' xmi:id='"
            + var7
            + "' visibility='public' type='"
            + var2
            + "' association='"
            + var6
            + "'/></packagedElement>";
         lastRel = new sixtm.Model.Rel();
         lastRel.id = var6;
         lastRel.kind = "Association";
         lastRel.from.add(var2);
         lastRel.to.add(var3);
         lastRel.ends = List.of(var8, var7);
         lastRel.endTypes = Map.of(var8, var3, var7, var2);
         lastRel.name = var4;
         lastRel.undirected = !var5;
         return insertInto(var0, var1.ownerPackageId(var2), var9);
      }
   }

   static String addUcRel(String var0, String var1, String var2, String var3) {
      if (var2.equals(var3)) {
         throw new sixtm.Edits.EditError("Choisis deux cas d'utilisation différents.");
      } else {
         String var4 = newId(var0);
         lastRel = new sixtm.Model.Rel();
         lastRel.id = var4;
         lastRel.kind = var1;
         lastRel.from.add(var2);
         lastRel.to.add(var3);
         return var1.equals("Include")
            ? insertInto(var0, var2, "<include xmi:type='uml:Include' xmi:id='" + var4 + "' visibility='public' addition='" + var3 + "'/>")
            : insertInto(var0, var2, "<extend xmi:type='uml:Extend' xmi:id='" + var4 + "' visibility='public' extendedCase='" + var3 + "'/>");
      }
   }

   static List<String> cascadeFor(sixtm.Model var0, String var1) {
      LinkedHashSet var2 = new LinkedHashSet();

      for (sixtm.Model.Rel var4 : var0.rels) {
         if (!var4.kind.equals("Transition")
            && !var4.kind.equals("Generalization")
            && (var4.id.equals(var1) || var4.from.contains(var1) || var4.to.contains(var1))) {
            if (!var4.id.equals(var1)) {
               var2.add(var4.id);
            }

            if (var4.ends != null) {
               var2.addAll(var4.ends);
            }
         }
      }

      var2.add(var1);
      return new ArrayList<>(var2);
   }

   static Set<String> orphans(String var0) {
      HashSet var1 = new HashSet();
      Matcher var2 = ID_RE.matcher(var0);

      while (var2.find()) {
         var1.add(var2.group(1));
      }

      HashSet var3 = new HashSet();
      var2 = REF_RE.matcher(var0);

      while (var2.find()) {
         String var4 = var2.group(1) != null ? var2.group(1) : (var2.group(2) != null ? var2.group(2) : var2.group(3));
         if (var4 != null && !var1.contains(var4) && !var4.contains(":")) {
            var3.add(var4);
         }
      }

      return var3;
   }

   static String binAddRoot(String var0, String var1) {
      int var2 = var0.lastIndexOf("</mdOwnedViews>");
      if (var2 < 0) {
         throw new sixtm.Edits.EditError("Diagramme illisible.");
      } else {
         return var0.substring(0, var2) + "\t" + var1 + "\n" + var0.substring(var2);
      }
   }

   static String binSetGeom(String var0, String var1, String var2) {
      int var3 = findStart(var0, var1);
      int var4 = var0.indexOf("<geometry>", var3);
      int var5 = var0.indexOf("</geometry>", var4);
      if (var4 >= 0 && var5 >= 0) {
         return var0.substring(0, var4 + 10) + var2 + var0.substring(var5);
      } else {
         throw new sixtm.Edits.EditError("Géométrie introuvable.");
      }
   }

   static int[] diaSpan(String var0, String var1) {
      return spanOf(var0, findStart(var0, var1));
   }

   static String addUsed(String var0, String var1, Collection<String> var2) {
      for (String var4 : var2) {
         if (var4 != null) {
            int[] var5 = diaSpan(var0, var1);
            if (!var0.substring(var5[0], var5[1]).contains("<usedElements>" + var4 + "</usedElements>")) {
               int var6 = var0.indexOf("</diagramContents>", var5[0]);
               if (var6 < 0 || var6 > var5[1]) {
                  throw new sixtm.Edits.EditError("Contenu du diagramme introuvable dans le modèle.");
               }

               int var7 = var0.indexOf("<binaryObject", var5[0]);
               String var8 = lineIndent(var0, var7);
               int var9 = var0.lastIndexOf("<usedObjects ", var6);
               int var10 = var9 > var5[0] ? var0.indexOf(62, var9) + 1 : var0.indexOf(62, var7) + 1;
               var0 = var0.substring(0, var10) + "\n" + var8 + "<usedObjects href='#" + var4 + "'/>" + var0.substring(var10);
               int var11 = var0.indexOf("</diagramContents>", var5[0]);
               int var12 = var0.lastIndexOf(10, var11);
               var0 = var0.substring(0, var12) + "\n" + var8 + "<usedElements>" + var4 + "</usedElements>" + var0.substring(var12);
            }
         }
      }

      return var0;
   }

   static String removeUsed(String var0, String var1, Collection<String> var2) {
      for (String var4 : var2) {
         if (var4 != null) {
            int[] var5 = diaSpan(var0, var1);
            String var6 = var0.substring(var5[0], var5[1]);
            var6 = var6.replaceAll("\\n[\\t ]*<usedObjects href=['\"]#" + Pattern.quote(var4) + "['\"]/>", "")
               .replaceAll("\\n[\\t ]*<usedElements>" + Pattern.quote(var4) + "</usedElements>", "");
            var0 = var0.substring(0, var5[0]) + var6 + var0.substring(var5[1]);
         }
      }

      return var0;
   }

   static String shapeXml(String var0, String var1, String var2, double var3, double var5, double var7, double var9) {
      return "<mdElement elementClass='"
         + var1
         + "' xmi:id='"
         + var0
         + "'>\n\t\t<elementID xmi:idref='"
         + var2
         + "'/>\n\t\t<geometry>"
         + (int)Math.round(var3)
         + ", "
         + (int)Math.round(var5)
         + ", "
         + (int)var7
         + ", "
         + (int)var9
         + "</geometry>\n\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t<mdOwnedViews/>\n\t</mdElement>";
   }

   static int[] clipRect(sixtm.DiagramData.View var0, double var1, double var3) {
      double var5 = var0.x + var0.w / 2.0;
      double var7 = var0.y + var0.h / 2.0;
      double var9 = var1 - var5;
      double var11 = var3 - var7;
      if (var9 == 0.0 && var11 == 0.0) {
         return new int[]{(int)Math.round(var5), (int)Math.round(var7)};
      } else {
         double var13 = Double.MAX_VALUE;
         if (var9 != 0.0) {
            var13 = Math.min(var13, var0.w / 2.0 / Math.abs(var9));
         }

         if (var11 != 0.0) {
            var13 = Math.min(var13, var0.h / 2.0 / Math.abs(var11));
         }

         return new int[]{(int)Math.round(var5 + var9 * var13), (int)Math.round(var7 + var11 * var13)};
      }
   }

   static int[][] linkGeom(sixtm.DiagramData.View var0, sixtm.DiagramData.View var1) {
      int[] var2 = clipRect(var0, var1.x + var1.w / 2.0, var1.y + var1.h / 2.0);
      int[] var3 = clipRect(var1, var0.x + var0.w / 2.0, var0.y + var0.h / 2.0);
      return new int[][]{var2, var3};
   }

   static int[][] keepBends(double[][] var0, sixtm.DiagramData.View var1, sixtm.DiagramData.View var2, boolean var3, boolean var4) {
      double[][] var5 = new double[var0.length][];

      for (int var6 = 0; var6 < var0.length; var6++) {
         var5[var6] = (double[])var0[var6].clone();
      }

      for (int var27 = 0; var27 < 2; var27++) {
         if ((var27 != 0 || var3) && (var27 != 1 || var4)) {
            int var7 = var27 == 0 ? 0 : var5.length - 1;
            int var8 = var27 == 0 ? 1 : var5.length - 2;
            double var9 = var1.x;
            double var11 = var1.y;
            double var13 = Math.max(1.0, var1.w);
            double var15 = Math.max(1.0, var1.h);
            double var17 = (var5[var7][0] - var9) / var13;
            double var19 = (var5[var7][1] - var11) / var15;
            var17 = Math.max(0.0, Math.min(1.0, var17));
            var19 = Math.max(0.0, Math.min(1.0, var19));
            double var21 = var2.x + var17 * var2.w;
            double var23 = var2.y + var19 * var2.h;
            boolean var25 = Math.abs(var5[var7][0] - var5[var8][0]) < 1.0;
            boolean var26 = Math.abs(var5[var7][1] - var5[var8][1]) < 1.0;
            var5[var7] = new double[]{var21, var23};
            if (var25) {
               var5[var8][0] = var21;
            } else if (var26) {
               var5[var8][1] = var23;
            }
         }
      }

      int[][] var28 = new int[var5.length][];

      for (int var29 = 0; var29 < var5.length; var29++) {
         var28[var29] = new int[]{(int)Math.round(var5[var29][0]), (int)Math.round(var5[var29][1])};
      }

      return var28;
   }

   static String gstr(int[][] var0) {
      StringBuilder var1 = new StringBuilder();

      for (int[] var5 : var0) {
         var1.append(var5[0]).append(", ").append(var5[1]).append("; ");
      }

      return var1.toString();
   }

   static String vidNew(String var0, String var1) {
      return newId(var0 + var1.length());
   }

   static String pathXml(String var0, sixtm.Model var1, sixtm.Model.Rel var2, sixtm.DiagramData.View var3, sixtm.DiagramData.View var4) {
      int[][] var5 = linkGeom(var3, var4);
      int[] var6 = var5[0];
      int[] var7 = var5[1];
      String var8 = newId(var0);
      int var9 = (var6[0] + var7[0]) / 2;
      int var10 = (var6[1] + var7[1]) / 2;
      String var11 = "\n\t\t<elementID xmi:idref='"
         + var2.id
         + "'/>\n\t\t<linkFirstEndID xmi:idref='"
         + var3.vid
         + "'/>\n\t\t<linkSecondEndID xmi:idref='"
         + var4.vid
         + "'/>\n\t\t<geometry>"
         + gstr(var5)
         + "</geometry>\n\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t<compartment compartmentID='CONVEYED_INFORMATION_A' isContentLocked='true'/>\n\t\t<compartment compartmentID='CONVEYED_INFORMATION_B' isContentLocked='true'/>";
      if (var2.kind.equals("Association")) {
         String var18 = null;
         String var19 = null;

         for (String var23 : var2.ends) {
            String var16 = var2.endTypes != null && var2.endTypes.containsKey(var23) ? var2.endTypes.get(var23) : var1.typeOf(var23);
            if (Objects.equals(var16, var3.ref) && var18 == null) {
               var18 = var23;
            }
         }

         if (var18 == null) {
            var18 = var2.ends.get(0);
         }

         for (String var24 : var2.ends) {
            if (!var24.equals(var18)) {
               var19 = var24;
            }
         }

         String var22 = newId(var0 + var8);
         String var25 = newId(var0 + var8 + var22);
         String var26 = newId(var0 + var22 + var25);
         String var17 = var2.name != null ? var2.name : (var1.byId.containsKey(var2.id) ? var1.byId.get(var2.id).name : "");
         return "<mdElement elementClass='Association' xmi:id='"
            + var8
            + "'>"
            + var11
            + (var17.isEmpty() ? "" : "\n\t\t<linkNameID xmi:idref='" + var26 + "'/>")
            + "\n\t\t<nameVisible xmi:value='true'/>\n\t\t<mdOwnedViews>\n\t\t\t<mdElement elementClass='Role' xmi:id='"
            + var22
            + "'>\n\t\t\t\t<elementID xmi:idref='"
            + var18
            + "'/>\n\t\t\t\t<geometry>"
            + (var6[0] - 5)
            + ", "
            + (var6[1] - 5)
            + ", 10, 10</geometry>\n\t\t\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t\t\t<mdOwnedViews/>\n\t\t\t</mdElement>\n\t\t\t<mdElement elementClass='Role' xmi:id='"
            + var25
            + "'>\n\t\t\t\t<elementID xmi:idref='"
            + var19
            + "'/>\n\t\t\t\t<geometry>"
            + (var7[0] - 5)
            + ", "
            + (var7[1] - 5)
            + ", 10, 10</geometry>\n\t\t\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t\t\t<mdOwnedViews/>\n\t\t\t</mdElement>"
            + (
               var17.isEmpty()
                  ? ""
                  : "\n\t\t\t<mdElement elementClass='AssociationTextBox' xmi:id='"
                     + var26
                     + "'>\n\t\t\t\t<geometry>"
                     + (var9 + 4)
                     + ", "
                     + (var10 - 16)
                     + ", "
                     + Math.max(30, var17.length() * 6)
                     + ", 12</geometry>\n\t\t\t\t<mdOwnedViews/>\n\t\t\t\t<text>"
                     + sixtm.Util.xesc(var17)
                     + "</text>\n\t\t\t</mdElement>"
            )
            + "\n\t\t</mdOwnedViews>\n\t\t<associationFirstEndID xmi:idref='"
            + var22
            + "'/>\n\t\t<associationSecondEndID xmi:idref='"
            + var25
            + "'/>\n\t</mdElement>";
      } else {
         String var12 = var2.kind.equals("Include") ? "Include" : (var2.kind.equals("Extend") ? "Extend" : "Dependency");
         String var13 = sixtm.Model.stereoTxt(var2.kind);
         boolean var14 = !var13.equals(var2.kind) || var2.kind.equals("Include");
         String var15 = newId(var0 + var8);
         return "<mdElement elementClass='"
            + var12
            + "' xmi:id='"
            + var8
            + "'>"
            + var11
            + "\n\t\t<nameVisible xmi:value='true'/>"
            + (
               var14
                  ? "\n\t\t<mdOwnedViews>\n\t\t\t<mdElement elementClass='TextBoxWithIcon' xmi:id='"
                     + var15
                     + "'>\n\t\t\t\t<geometry>"
                     + (var9 + 4)
                     + ", "
                     + (var10 - 6)
                     + ", "
                     + (var13.length() * 6 + 14)
                     + ", 12</geometry>\n\t\t\t\t<mdOwnedViews/>\n\t\t\t\t<text>«"
                     + var13
                     + "»</text>\n\t\t\t</mdElement>\n\t\t</mdOwnedViews>\n\t\t<linkStereotypeID xmi:idref='"
                     + var15
                     + "'/>"
                  : "\n\t\t<mdOwnedViews/>"
            )
            + "\n\t</mdElement>";
      }
   }

   static List<sixtm.Model.Rel> missingRels(sixtm.Model var0, Map<String, sixtm.DiagramData.View> var1, Set<String> var2, String var3) {
      ArrayList var4 = new ArrayList();

      for (sixtm.Model.Rel var6 : var0.rels) {
         String var7 = var6.f();
         String var8 = var6.t();
         if (DRAW_KINDS.contains(var6.kind)
            && !var2.contains(var6.id)
            && var7 != null
            && var8 != null
            && !var7.equals(var8)
            && var1.containsKey(var7)
            && var1.containsKey(var8)
            && (var3 == null || var7.equals(var3) || var8.equals(var3))) {
            var4.add(var6);
         }
      }

      return var4;
   }

   static Set<String> drawnRels(sixtm.DiagramData var0) {
      HashSet var1 = new HashSet();

      for (sixtm.DiagramData.View var3 : var0.links) {
         if (var3.ref != null) {
            var1.add(var3.ref);
         }
      }

      return var1;
   }

   static sixtm.Project.State addPaths(
      sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, Map<String, sixtm.DiagramData.View> var3, List<sixtm.Model.Rel> var4
   ) {
      String var5 = var0.text;
      String var6 = var0.bins.get(var2.sid);
      ArrayList var7 = new ArrayList();

      for (sixtm.Model.Rel var9 : var4) {
         var6 = binAddRoot(var6, pathXml(var6, var1, var9, (sixtm.DiagramData.View)var3.get(var9.t()), (sixtm.DiagramData.View)var3.get(var9.f())));
         var7.add(var9.id);
         if (var9.ends != null) {
            var7.addAll(var9.ends);
         }
      }

      return new sixtm.Project.State(addUsed(var5, var2.id, var7), var0.bins).withBin(var2.sid, var6);
   }

   static String shapeClassFor(sixtm.Model var0, String var1) {
      String var2 = var0.byId.get(var1).st();
      return var2.equals("Actor") ? "Actor" : (var2.equals("UseCase") ? "UseCase" : "Class");
   }

   static double[] defaultSize(sixtm.Model var0, String var1) {
      String var2 = var0.byId.get(var1).st();
      if (var2.equals("Actor")) {
         return new double[]{80.0, 42.0};
      } else if (var2.equals("UseCase")) {
         return new double[]{170.0, 70.0};
      } else {
         return var0.reqById.containsKey(var1) ? new double[]{230.0, 120.0} : new double[]{170.0, 70.0};
      }
   }

   static sixtm.Project.State placeOn(
      sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, sixtm.DiagramData var3, String var4, double var5, double var7
   ) {
      if (var3.views.containsKey(var4)) {
         throw new sixtm.Edits.EditError("« " + var1.label(var4) + " » est déjà sur ce diagramme.");
      } else {
         double[] var9 = defaultSize(var1, var4);
         double var10 = (double)Math.round(var5 - var9[0] / 2.0);
         double var12 = (double)Math.round(var7 - var9[1] / 2.0);
         String var14 = var0.bins.get(var2.sid);
         String var15 = newId(var14 + var0.text.length());
         var14 = binAddRoot(var14, shapeXml(var15, shapeClassFor(var1, var4), var4, var10, var12, var9[0], var9[1]));
         String var16 = addUsed(var0.text, var2.id, List.of(var4));
         LinkedHashMap var17 = new LinkedHashMap<>(var3.views);
         sixtm.DiagramData.View var18 = new sixtm.DiagramData.View();
         var18.vid = var15;
         var18.ref = var4;
         var18.x = var10;
         var18.y = var12;
         var18.w = var9[0];
         var18.h = var9[1];
         var17.put(var4, var18);
         ArrayList var19 = new ArrayList();

         for (sixtm.Model.Rel var21 : (Iterable<sixtm.Model.Rel>)(Iterable)(missingRels(var1, var17, drawnRels(var3), var4))) {
            if (!var1.elemDiagrams.containsKey(var21.id)) {
               var19.add(var21);
            }
         }

         return addPaths(new sixtm.Project.State(var16, var0.bins).withBin(var2.sid, var14), var1, var2, var17, var19);
      }
   }

   static sixtm.Project.State drawSome(sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, sixtm.DiagramData var3, Collection<String> var4) {
      ArrayList var5 = new ArrayList();

      for (sixtm.Model.Rel var7 : missingRels(var1, var3.views, drawnRels(var3), null)) {
         if (var4.contains(var7.id)) {
            var5.add(var7);
         }
      }

      if (var5.isEmpty()) {
         throw new sixtm.Edits.EditError("Rien à tracer.");
      } else {
         return addPaths(var0, var1, var2, var3.views, var5);
      }
   }

   static sixtm.Project.State moveView(
      sixtm.Project.State var0, sixtm.Model.Dia var1, sixtm.DiagramData var2, sixtm.DiagramData.View var3, double var4, double var6
   ) {
      sixtm.Project.State st = setViewBox(var0, var1, var2, var3, var3.x + var4, var3.y + var6, var3.w, var3.h);
      return var3.hasKids ? sixtm.Edits3.moveKids(st, var1, var2, var3, var4, var6) : st;
   }

   static sixtm.Project.State setViewBox(
      sixtm.Project.State var0, sixtm.Model.Dia var1, sixtm.DiagramData var2, sixtm.DiagramData.View var3, double var4, double var6, double var8, double var10
   ) {
      String var12 = var0.bins.get(var1.sid);
      sixtm.DiagramData.View var13 = new sixtm.DiagramData.View();
      var13.vid = var3.vid;
      var13.x = (double)Math.round(var4);
      var13.y = (double)Math.round(var6);
      var13.w = (double)Math.round(var8);
      var13.h = (double)Math.round(var10);
      var12 = binSetGeom(var12, var3.vid, (int)var13.x + ", " + (int)var13.y + ", " + (int)var13.w + ", " + (int)var13.h);

      for (sixtm.DiagramData.View var15 : var2.links) {
         if (Objects.equals(var15.l1, var3.vid) || Objects.equals(var15.l2, var3.vid)) {
            sixtm.DiagramData.View var16 = var2.byVid.get(var15.l1);
            sixtm.DiagramData.View var17 = var2.byVid.get(var15.l2);
            if (var16 != null && var17 != null && !(var16.w < 0.0) && !(var17.w < 0.0)) {
               sixtm.DiagramData.View var18 = var16.vid.equals(var3.vid) ? var13 : var16;
               sixtm.DiagramData.View var19 = var17.vid.equals(var3.vid) ? var13 : var17;
               int[][] var20 = var15.pts != null && var15.pts.length > 2
                  ? keepBends(var15.pts, var3, var13, var16.vid.equals(var3.vid), var17.vid.equals(var3.vid))
                  : linkGeom(var18, var19);
               var12 = binSetGeom(var12, var15.vid, gstr(var20));
               int var21 = (var20[0][0] + var20[1][0]) / 2;
               int var22 = (var20[0][1] + var20[1][1]) / 2;

               for (sixtm.DiagramData.View var24 : var15.kids) {
                  if (var24.cls.equals("Role")) {
                     int[] var25 = var24.vid.equals(var15.r1) ? var20[0] : (var24.vid.equals(var15.r2) ? var20[1] : null);
                     if (var25 != null) {
                        var12 = binSetGeom(var12, var24.vid, var25[0] - 5 + ", " + (var25[1] - 5) + ", 10, 10");
                     }
                  } else if (var24.w >= 0.0 && (var15.pts == null || var15.pts.length <= 2)) {
                     var12 = binSetGeom(var12, var24.vid, var21 + 4 + ", " + (var22 - 14) + ", " + (int)var24.w + ", " + (int)var24.h);
                  }
               }
            }
         }
      }

      return var0.withBin(var1.sid, var12);
   }

   static sixtm.Project.State removeView(sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, sixtm.DiagramData var3, sixtm.DiagramData.View var4) {
      if (var4.hasKids) {
         throw new sixtm.Edits.EditError("Cette forme en contient d'autres : retire-la dans Cameo.");
      } else {
         String var5 = var0.bins.get(var2.sid);
         ArrayList var6 = new ArrayList();
         var6.add(var4.ref);

         for (sixtm.DiagramData.View var8 : var3.links) {
            if (Objects.equals(var8.l1, var4.vid) || Objects.equals(var8.l2, var4.vid)) {
               int[] var9 = spanOf(var5, findStart(var5, var8.vid));
               var5 = cut(var5, var9[0], var9[1]);
               var6.add(var8.ref);
               sixtm.Model.Rel var10 = var1.relById.get(var8.ref);
               if (var10 != null && var10.ends != null) {
                  var6.addAll(var10.ends);
               }
            }
         }

         int[] var12 = spanOf(var5, findStart(var5, var4.vid));
         var5 = cut(var5, var12[0], var12[1]);
         return new sixtm.Project.State(removeUsed(var0.text, var2.id, stillFilter(var5, var6)), var0.bins).withBin(var2.sid, var5);
      }
   }

   static sixtm.Project.State removeLink(sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, sixtm.DiagramData.View var3) {
      String var4 = var0.bins.get(var2.sid);
      int[] var5 = spanOf(var4, findStart(var4, var3.vid));
      var4 = cut(var4, var5[0], var5[1]);
      ArrayList var6 = new ArrayList();
      var6.add(var3.ref);
      sixtm.Model.Rel var7 = var1.relById.get(var3.ref);
      if (var7 != null && var7.ends != null) {
         var6.addAll(var7.ends);
      }

      return new sixtm.Project.State(removeUsed(var0.text, var2.id, stillFilter(var4, var6)), var0.bins).withBin(var2.sid, var4);
   }

   private static List<String> stillFilter(String var0, List<String> var1) {
      HashSet var2 = new HashSet();
      Matcher var3 = Pattern.compile("<elementID xmi:idref='([^']+)'").matcher(var0);

      while (var3.find()) {
         var2.add(var3.group(1));
      }

      ArrayList var4 = new ArrayList();

      for (String var6 : var1) {
         if (var6 != null && !var2.contains(var6)) {
            var4.add(var6);
         }
      }

      return var4;
   }

   static String diaPkg(sixtm.Model var0, sixtm.Model.Dia var1) {
      sixtm.Model.El var2 = var0.byId.get(var1.owner);
      return var2 == null || !var2.type.equals("uml:Package") && !var2.type.equals("uml:Model") && !var2.type.equals("uml:Profile")
         ? var0.ownerPackageId(var1.owner)
         : var1.owner;
   }

   static sixtm.Project.State createNode(sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, String var3, String var4, double var5, double var7) {
      String var9 = diaPkg(var1, var2);
      String var10;
      String var11;
      double var12;
      double var14;
      if (var3.equals("Req")) {
         Matcher var16 = Pattern.compile("^([A-Za-z]+\\d+(?:\\.\\d+)*)\\s*[-–:]\\s*(.+)$").matcher(var4);
         boolean var17 = var16.matches();
         var10 = addReq(var0.text, var9, var17 ? var16.group(1) : "", var17 ? var16.group(2) : var4, "", "");
         var11 = "Class";
         var12 = 230.0;
         var14 = 120.0;
      } else {
         var10 = addElement(var0.text, sixtm.Edits2.homePackage(var1, var3, var9), var3, var4);
         var11 = var3.equals("Actor") ? "Actor" : (var3.equals("UseCase") ? "UseCase" : "Class");
         var12 = var3.equals("Actor") ? 80.0 : 170.0;
         var14 = var3.equals("Actor") ? 42.0 : 70.0;
      }

      String var20 = lastNew;
      String var21 = var0.bins.get(var2.sid);
      String var18 = newId(var21 + var10.length());
      var21 = binAddRoot(var21, shapeXml(var18, var11, var20, var5, var7, var12, var14));
      var10 = addUsed(var10, var2.id, List.of(var20));
      return new sixtm.Project.State(var10, var0.bins).withBin(var2.sid, sixtm.Edits2.fitFrame(var21));
   }

   static sixtm.Project.State createEdge(
      sixtm.Project.State var0, sixtm.Model var1, sixtm.Model.Dia var2, String var3, sixtm.DiagramData.View var4, sixtm.DiagramData.View var5, String var6
   ) {
      String var7;
      sixtm.Model.Rel var8;
      if (var3.equals("assoc") || var3.equals("dassoc")) {
         var7 = addAssociation(var0.text, var1, var4.ref, var5.ref, var6, var3.equals("dassoc"));
         var8 = lastRel;
      } else if (!var3.equals("Include") && !var3.equals("Extend")) {
         var7 = addLink(var0.text, var1, var3, var4.ref, var5.ref);
         var8 = lastRel;
      } else {
         var7 = addUcRel(var0.text, var3, var4.ref, var5.ref);
         var8 = lastRel;
      }

      String var9 = binAddRoot(var0.bins.get(var2.sid), pathXml(var0.bins.get(var2.sid), var1, var8, var5, var4));
      ArrayList var10 = new ArrayList();
      var10.add(var8.id);
      if (var8.ends != null) {
         var10.addAll(var8.ends);
      }

      return new sixtm.Project.State(addUsed(var7, var2.id, var10), var0.bins).withBin(var2.sid, var9);
   }

   static String binCheck(String var0) {
      try {
         new sixtm.DiagramData(var0);
      } catch (Exception var3) {
         return "le diagramme serait devenu illisible";
      }

      HashSet var1 = new HashSet();
      Matcher var2 = Pattern.compile("xmi:id='([^']+)'").matcher(var0);

      while (var2.find()) {
         var1.add(var2.group(1));
      }

      var2 = Pattern.compile("<(linkFirstEndID|linkSecondEndID|linkNameID|linkStereotypeID|associationFirstEndID|associationSecondEndID) xmi:idref='([^']+)'")
         .matcher(var0);

      while (var2.find()) {
         if (!var1.contains(var2.group(2))) {
            return "un lien du diagramme pointerait vers une forme absente";
         }
      }

      return null;
   }

   static final class EditError extends RuntimeException {
      EditError(String var1) {
         super(var1);
      }
   }

   static final class Tag {
      String name;
      List<String[]> attrs = new ArrayList<>();
      List<int[]> pos = new ArrayList<>();
      int end;
      boolean self;
   }
}
