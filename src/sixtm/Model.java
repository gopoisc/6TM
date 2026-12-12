package sixtm;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

final class Model {
   static final Set<String> KNOWN = Set.of("DeriveReqt", "Satisfy", "Refine", "Verify", "Trace", "Copy", "Allocate");
   static final Set<String> TRACE_KINDS = KNOWN;
   final Document doc;
   final Map<String, sixtm.Model.El> byId = new LinkedHashMap<>();
   final Map<String, List<sixtm.Model.St>> stereos = new HashMap<>();
   final List<sixtm.Model.Rel> rels = new ArrayList<>();
   final Map<String, sixtm.Model.Rel> relById = new HashMap<>();
   final List<sixtm.Model.Dia> diagrams = new ArrayList<>();
   final List<sixtm.Model.Req> reqs = new ArrayList<>();
   final Map<String, sixtm.Model.Req> reqById = new HashMap<>();
   final Map<String, List<sixtm.Model.Dia>> elemDiagrams = new HashMap<>();
   final Map<String, String> stNames = new HashMap<>();
   final Element modelEl;
   static final Pattern HIDE_ST = Pattern.compile(
      "^PKG_|DiagramInfo|ReferenceProperty|additional|auxiliary|useCaseModel|DependencyMatrix|MatrixFilter|DiagramTable"
   );

   Model(sixtm.Project.State var1) throws Exception {
      DocumentBuilderFactory var2 = DocumentBuilderFactory.newInstance();
      var2.setNamespaceAware(false);
      var2.setExpandEntityReferences(true);
      this.doc = var2.newDocumentBuilder().parse(new InputSource(new StringReader(var1.text)));
      NodeList var3 = this.doc.getElementsByTagName("*");

      for (int var4 = 0; var4 < var3.getLength(); var4++) {
         Element var5 = (Element)var3.item(var4);
         String var6 = var5.getAttribute("xmi:id");
         String var7 = var5.getAttribute("xmi:type");
         if (!var6.isEmpty() && !var7.isEmpty()) {
            this.byId.put(var6, new sixtm.Model.El(var6, var7, var5.getAttribute("name"), var5));
         }
      }

      for (Element var20 : children(this.doc.getDocumentElement())) {
         String var26 = var20.getTagName();
         if (!var26.equals("uml:Model") && !var26.startsWith("xmi:")) {
            NamedNodeMap var30 = var20.getAttributes();

            for (int var8 = 0; var8 < var30.getLength(); var8++) {
               Attr var9 = (Attr)var30.item(var8);
               if (var9.getName().startsWith("base_")) {
                  String[] var10 = var26.contains(":") ? var26.split(":", 2) : new String[]{"", var26};
                  sixtm.Model.St var11 = new sixtm.Model.St(var10[0], var10[1]);

                  for (int var12 = 0; var12 < var30.getLength(); var12++) {
                     Attr var13 = (Attr)var30.item(var12);
                     if (!var13.getName().startsWith("base_") && !var13.getName().startsWith("xmi:")) {
                        var11.tv.put(var13.getName(), var13.getValue());
                     }
                  }

                  for (Element var54 : children(var20)) {
                     String var14 = var54.getAttribute("xmi:idref");
                     if (var14.isEmpty()) {
                        var14 = var54.getAttribute("href");
                     }

                     String var15 = var14.isEmpty() ? var54.getTextContent() : var14.replaceAll("^.*#", "");
                     var11.tv.merge(var54.getTagName(), var15, (var0, var1x) -> var0 + ", " + var1x);
                     var11.multi.computeIfAbsent(var54.getTagName(), var0 -> new ArrayList<>()).add(var14.isEmpty() ? var54.getTextContent() : var14);
                  }

                  this.stereos.computeIfAbsent(var9.getValue(), var0 -> new ArrayList<>()).add(var11);
               }
            }
         }
      }

      for (sixtm.Model.El var21 : this.byId.values()) {
         if (var21.type.equals("uml:Stereotype") && !var21.name.isEmpty()) {
            this.stNames.put(var21.name.replaceAll("[ \\-]", "_"), var21.name);
         }
      }

      for (sixtm.Model.El var22 : this.byId.values()) {
         String var27 = var22.st();
         sixtm.Model.Rel var31 = null;
         switch (var27) {
            case "Abstraction":
            case "Dependency":
            case "Usage":
            case "Realization":
               var31 = new sixtm.Model.Rel();
               var31.kind = var27;

               for (sixtm.Model.St var46 : this.st(var22.id)) {
                  if (KNOWN.contains(var46.name)) {
                     var31.kind = var46.name;
                     break;
                  }
               }

               var31.from = attrList(var22.el, "client");
               var31.to = attrList(var22.el, "supplier");
               break;
            case "Include":
               var31 = new sixtm.Model.Rel();
               var31.kind = "Include";
               var31.from.add(ownerId(var22.el));
               var31.to.add(var22.el.getAttribute("addition"));
               break;
            case "Extend":
               var31 = new sixtm.Model.Rel();
               var31.kind = "Extend";
               var31.from.add(ownerId(var22.el));
               var31.to.add(var22.el.getAttribute("extendedCase"));
               break;
            case "Generalization":
               var31 = new sixtm.Model.Rel();
               var31.kind = "Generalization";
               var31.from.add(ownerId(var22.el));
               var31.to.add(var22.el.getAttribute("general"));
               break;
            case "Transition":
               var31 = new sixtm.Model.Rel();
               var31.kind = "Transition";
               var31.from.add(var22.el.getAttribute("source"));
               var31.to.add(var22.el.getAttribute("target"));
               break;
            case "Association":
               List var40 = attrList(var22.el, "memberEnd");
               HashSet var45 = new HashSet<>(attrList(var22.el, "navigableOwnedEnd"));
               HashSet var51 = new HashSet();

               for (Element var57 : children(var22.el)) {
                  if (var57.getTagName().equals("ownedEnd")) {
                     var51.add(var57.getAttribute("xmi:id"));
                  }
               }

               if (var40.size() == 2) {
                  ArrayList var56 = new ArrayList();

                  for (String var60 : (Iterable<String>)(Iterable)(var40)) {
                     if (!var51.contains(var60) || var45.contains(var60)) {
                        var56.add(var60);
                     }
                  }

                  var31 = new sixtm.Model.Rel();
                  var31.kind = "Association";
                  var31.ends = var40;
                  if (var56.size() == 1) {
                     String var59 = (String)var56.get(0);
                     String var61 = ((String)var40.get(0)).equals(var59) ? (String)var40.get(1) : (String)var40.get(0);
                     var31.from.add(this.typeOf(var61));
                     var31.to.add(this.typeOf(var59));
                  } else {
                     var31.from.add(this.typeOf((String)var40.get(0)));
                     var31.to.add(this.typeOf((String)var40.get(1)));
                     var31.undirected = true;
                  }
               }
         }

         if (var31 != null) {
            var31.id = var22.id;
            this.rels.add(var31);
            this.relById.put(var22.id, var31);
         }
      }

      NodeList var19 = this.doc.getElementsByTagName("ownedDiagram");

      for (int var23 = 0; var23 < var19.getLength(); var23++) {
         Element var28 = (Element)var19.item(var23);
         sixtm.Model.Dia var32 = new sixtm.Model.Dia();
         var32.el = var28;
         var32.id = var28.getAttribute("xmi:id");
         var32.name = var28.getAttribute("name");
         if (var32.name.isEmpty()) {
            var32.name = "(sans nom)";
         }

         var32.owner = var28.getAttribute("ownerOfDiagram");
         NodeList var34 = var28.getElementsByTagName("diagram:DiagramRepresentationObject");
         var32.kind = var34.getLength() > 0 ? ((Element)var34.item(0)).getAttribute("type") : "";
         NodeList var37 = var28.getElementsByTagName("binaryObject");
         String var42 = var37.getLength() > 0 ? ((Element)var37.item(0)).getAttribute("streamContentID") : "";
         if (!var42.isEmpty() && var1.bins.containsKey(var42)) {
            var32.sid = var42;
            var32.xml = var1.bins.get(var42);
         }

         for (sixtm.Model.St var52 : this.st(var32.id)) {
            var32.cfg.put(var52.name, var52);
         }

         if (var32.cfg.containsKey("DependencyMatrix") || var32.kind.contains("Matrix")) {
            var32.cfgKind = "matrix";
         } else if (var32.cfg.containsKey("DiagramTable") || var32.kind.contains("Table")) {
            var32.cfgKind = "table";
         }

         this.diagrams.add(var32);
         if (var32.xml != null) {
            Matcher var48 = Pattern.compile("<elementID xmi:idref='([^']+)'").matcher(var32.xml);
            HashSet var53 = new HashSet();

            while (var48.find()) {
               if (var53.add(var48.group(1))) {
                  this.elemDiagrams.computeIfAbsent(var48.group(1), var0 -> new ArrayList<>()).add(var32);
               }
            }
         }
      }

      for (Entry var29 : this.stereos.entrySet()) {
         sixtm.Model.St var33 = null;
         sixtm.Model.St var35 = null;

         for (sixtm.Model.St var43 : (Iterable<sixtm.Model.St>)(Iterable)((List)var29.getValue())) {
            if (var43.name.equals("Requirement") && var43.prefix.equalsIgnoreCase("sysml")) {
               var33 = var43;
            }

            if (var43.name.startsWith("Exigence_")) {
               var35 = var43;
            }
         }

         if (var33 != null && this.byId.containsKey(var29.getKey())) {
            sixtm.Model.El var39 = this.byId.get(var29.getKey());
            sixtm.Model.Req var44 = new sixtm.Model.Req();
            var44.id = var39.id;
            var44.rid = var33.tv.getOrDefault("Id", "");
            var44.full = var39.name;
            String var49 = var39.name;
            if (!var44.rid.isEmpty() && var49.startsWith(var44.rid)) {
               var49 = var49.substring(var44.rid.length()).replaceFirst("^\\s*[-–:]\\s*", "");
            }

            var44.name = var49.isEmpty() ? var39.name : var49;
            var44.text = sixtm.Util.stripHtml(var33.tv.getOrDefault("Text", ""));
            var44.type = var35 != null
               ? var35.name.replace("Exigence_", "").replace("Constrainte", "Contrainte")
               : (var44.rid.toUpperCase().startsWith("OBJ") ? "Objectif" : "Exigence");
            this.reqs.add(var44);
            this.reqById.put(var44.id, var44);
         }
      }

      this.reqs
         .sort(
            (var0, var1x) -> sixtm.Util.natKey(var0.rid.isEmpty() ? var0.name : var0.rid)
                  .compareTo(sixtm.Util.natKey(var1x.rid.isEmpty() ? var1x.name : var1x.rid))
         );
      NodeList var25 = this.doc.getElementsByTagName("uml:Model");
      this.modelEl = var25.getLength() > 0 ? (Element)var25.item(0) : this.doc.getDocumentElement();
   }

   static List<Element> children(Element var0) {
      ArrayList var1 = new ArrayList();

      for (Node var2 = var0.getFirstChild(); var2 != null; var2 = var2.getNextSibling()) {
         if (var2 instanceof Element) {
            var1.add((Element)var2);
         }
      }

      return var1;
   }

   static List<String> attrList(Element var0, String var1) {
      ArrayList var2 = new ArrayList();
      String var3 = var0.getAttribute(var1);
      if (!var3.isEmpty()) {
         var2.addAll(Arrays.asList(var3.trim().split("\\s+")));
      }

      for (Element var5 : children(var0)) {
         if (var5.getTagName().equals(var1)) {
            String var6 = var5.getAttribute("xmi:idref");
            if (!var6.isEmpty()) {
               var2.add(var6);
            }
         }
      }

      return var2;
   }

   static String ownerId(Element var0) {
      Node var1 = var0.getParentNode();

      while (var1 instanceof Element && ((Element)var1).getAttribute("xmi:id").isEmpty()) {
         var1 = var1.getParentNode();
      }

      return var1 instanceof Element ? ((Element)var1).getAttribute("xmi:id") : null;
   }

   String typeOf(String var1) {
      sixtm.Model.El var2 = this.byId.get(var1);
      return var2 == null ? null : var2.el.getAttribute("type");
   }

   List<sixtm.Model.St> st(String var1) {
      return this.stereos.getOrDefault(var1, Collections.emptyList());
   }

   boolean hasSt(String var1, String var2) {
      for (sixtm.Model.St var4 : this.st(var1)) {
         if (var4.name.equals(var2)) {
            return true;
         }
      }

      return false;
   }

   String label(String var1) {
      if (var1 == null) {
         return "";
      } else {
         sixtm.Model.Req var2 = this.reqById.get(var1);
         if (var2 != null) {
            return (var2.rid.isEmpty() ? "" : var2.rid + " - ") + var2.name;
         } else {
            for (sixtm.Model.Dia var4 : this.diagrams) {
               if (var4.id.equals(var1)) {
                  return var4.name;
               }
            }

            sixtm.Model.El var10 = this.byId.get(var1);
            if (var10 == null) {
               return var1;
            } else if (!var10.name.isEmpty()) {
               return var10.name;
            } else {
               String var11 = var10.st();
               switch (var11) {
                  case "Lifeline":
                     String var14 = var10.el.getAttribute("represents");
                     sixtm.Model.El var15 = this.byId.get(var14);
                     if (var15 != null) {
                        sixtm.Model.El var9 = this.byId.get(var15.el.getAttribute("type"));
                        return var15.name + (var9 != null ? " : " + var9.name : "");
                     }
                     break;
                  case "Comment":
                     String var13 = var10.el.getAttribute("body");
                     if (var13.isEmpty()) {
                        NodeList var8 = var10.el.getElementsByTagName("body");
                        if (var8.getLength() > 0) {
                           var13 = var8.item(0).getTextContent();
                        }
                     }

                     return sixtm.Util.stripHtml(var13);
                  case "Transition":
                     return this.transLabel(var10);
                  case "Pseudostate":
                     return var10.el.getAttribute("kind").isEmpty() ? "initial" : var10.el.getAttribute("kind");
                  case "Abstraction":
                  case "Dependency":
                  case "Usage":
                  case "Realization":
                     sixtm.Model.Rel var12 = this.relById.get(var1);
                     if (var12 != null) {
                        return "«" + stereoTxt(var12.kind) + "» " + this.label(var12.f()) + " → " + this.label(var12.t());
                     }
                     break;
                  case "Association":
                     sixtm.Model.Rel var7 = this.relById.get(var1);
                     if (var7 != null) {
                        return this.label(var7.f()) + (var7.undirected ? " — " : " → ") + this.label(var7.t());
                     }
               }

               String var16x = archLabel(var10, var11);
               if (var16x != null) {
                  return var16x;
               }
               return "(" + var11 + ")";
            }
         }
      }
   }

   static String stereoTxt(String var0) {
      switch (var0) {
         case "DeriveReqt":
            return "deriveReqt";
         case "Satisfy":
            return "satisfy";
         case "Refine":
            return "refine";
         case "Verify":
            return "verify";
         case "Trace":
            return "trace";
         case "Copy":
            return "copy";
         case "Include":
            return "include";
         case "Extend":
            return "extend";
         default:
            return var0;
      }
   }

   String[] transParts(sixtm.Model.El var1) {
      ArrayList var2 = new ArrayList();
      String var3 = "";
      String var4 = "";
      String var5 = var1.el.getAttribute("guard");

      for (Element var7 : children(var1.el)) {
         String var8 = var7.getTagName();
         if (var8.equals("trigger")) {
            sixtm.Model.El var9 = this.byId.get(var7.getAttribute("event"));
            if (var9 != null) {
               String var10 = var9.name;
               if (var10.isEmpty()) {
                  sixtm.Model.El var11 = this.byId.get(var9.el.getAttribute("signal"));
                  if (var11 != null) {
                     var10 = var11.name;
                  }
               }

               if (var10.isEmpty() && var9.type.equals("uml:TimeEvent")) {
                  var10 = "after(…)";
               }

               if (!var10.isEmpty()) {
                  var2.add(var10);
               }
            }
         }

         if (var8.equals("guard") || var8.equals("ownedRule") && (var5.isEmpty() || var7.getAttribute("xmi:id").equals(var5))) {
            NodeList var12 = var7.getElementsByTagName("body");
            if (var12.getLength() > 0 && !var12.item(0).getTextContent().isBlank()) {
               var3 = var12.item(0).getTextContent().trim();
            }
         }

         if (var8.equals("effect")) {
            var4 = var7.getAttribute("name");
         }
      }

      return new String[]{String.join(", ", var2), var3, var4};
   }

   String transLabel(sixtm.Model.El var1) {
      String[] var2 = this.transParts(var1);
      String var3 = var2[0] + (var2[1].isEmpty() ? "" : " [" + var2[1] + "]") + (var2[2].isEmpty() ? "" : " / " + var2[2]);
      var3 = var3.trim();
      return var3.isEmpty() ? var1.name : var3;
   }

   List<String> stereoNames(String var1) {
      ArrayList var2 = new ArrayList();

      for (sixtm.Model.St var4 : this.st(var1)) {
         if (!HIDE_ST.matcher(var4.name).find()) {
            if (!var4.prefix.equals("sysml") && !var4.prefix.equals("StandardProfile")) {
               var2.add(this.stNames.getOrDefault(var4.name, var4.name.replace('_', ' ')));
            } else {
               var2.add(Character.toLowerCase(var4.name.charAt(0)) + var4.name.substring(1));
            }
         }
      }

      return var2;
   }

   String treeLabel(String var1) {
      sixtm.Model.Req var2 = this.reqById.get(var1);
      if (var2 == null) {
         sixtm.Model.El var4 = this.byId.get(var1);
         return var4 != null && var4.type.equals("uml:Comment") ? sixtm.Util.truncate(this.label(var1), 70) : this.label(var1);
      } else {
         String var3 = this.byId.get(var1).name;
         return !var2.rid.isEmpty() && !var3.startsWith(var2.rid) ? var2.rid + " " + var3 : var3;
      }
   }

   String ownerPackageId(String var1) {
      sixtm.Model.El var2 = this.byId.get(var1);

      for (Node var3 = var2 == null ? null : var2.el.getParentNode(); var3 instanceof Element; var3 = var3.getParentNode()) {
         String var4 = ((Element)var3).getAttribute("xmi:type");
         if (var4.equals("uml:Package") || var4.equals("uml:Model") || var4.equals("uml:Profile")) {
            return ((Element)var3).getAttribute("xmi:id");
         }
      }

      return this.modelEl.getAttribute("xmi:id");
   }

   String ownerPath(String var1) {
      sixtm.Model.El var2 = this.byId.get(var1);
      if (var2 == null) {
         return "";
      } else {
         LinkedList var3 = new LinkedList();

         for (Node var4 = var2.el.getParentNode(); var4 instanceof Element && var4 != this.doc.getDocumentElement(); var4 = var4.getParentNode()) {
            Element var5 = (Element)var4;
            if (!var5.getAttribute("xmi:id").isEmpty() && !var5.getAttribute("name").isEmpty()) {
               var3.addFirst(var5.getAttribute("name"));
            }
         }

         return String.join(" › ", var3);
      }
   }

   sixtm.Model.Dia dia(String var1) {
      for (sixtm.Model.Dia var3 : this.diagrams) {
         if (var3.id.equals(var1)) {
            return var3;
         }
      }

      return null;
   }

   List<String> relsOf(String var1, String var2, boolean var3) {
      ArrayList var4 = new ArrayList();

      for (sixtm.Model.Rel var6 : this.rels) {
         if (var6.kind.equals(var2) && (var3 ? var6.from.contains(var1) : var6.to.contains(var1))) {
            var4.addAll(var3 ? var6.to : var6.from);
         }
      }

      return var4;
   }

   List<String> ieTypes() {
      TreeSet var1 = new TreeSet();

      for (List var3 : this.stereos.values()) {
         for (sixtm.Model.St var5 : (Iterable<sixtm.Model.St>)(Iterable)(var3)) {
            if (var5.prefix.equals("IE29110") && var5.name.startsWith("Exigence_")) {
               var1.add(var5.name);
            }
         }
      }

      return new ArrayList<>(var1);
   }

   static String typeLabel(String var0) {
      return var0.replace("Exigence_", "").replace("Constrainte", "Contrainte");
   }

   boolean placeable(String var1) {
      sixtm.Model.El var2 = this.byId.get(var1);
      if (var2 == null) {
         return false;
      } else {
         String var3 = var2.st();
         return var3.equals("Actor") || var3.equals("UseCase") || var3.equals("Class");
      }
   }

   boolean profileHas(String var1, String var2) {
      return Pattern.compile("uml:Stereotype['\"][^>]*name=['\"]" + Pattern.quote(var2).replace("_", "\\E[ _]\\Q") + "['\"]").matcher(var1).find();
   }

   private Map<String, List<sixtm.Model.Dia>> attachedMap;

   /** Diagrammes rattachés à un élément : ceux qu'il possède, et ceux de ses comportements (ex. le diagramme de séquence de l'interaction d'un cas d'utilisation). */
   List<sixtm.Model.Dia> attached(String id) {
      if (this.attachedMap == null) {
         Map<String, List<sixtm.Model.Dia>> m = new HashMap<>();
         for (sixtm.Model.Dia d : this.diagrams) {
            org.w3c.dom.Node n = d.el == null ? null : d.el.getParentNode();
            while (n instanceof Element && ((Element)n).getAttribute("xmi:id").isEmpty()) n = n.getParentNode();
            if (!(n instanceof Element)) continue;
            Element o = (Element)n;
            m.computeIfAbsent(o.getAttribute("xmi:id"), k -> new ArrayList<>()).add(d);
            String t = o.getAttribute("xmi:type");
            if (o.getTagName().equals("ownedBehavior") || t.equals("uml:Interaction") || t.equals("uml:Activity") || t.equals("uml:StateMachine")) {
               org.w3c.dom.Node p = o.getParentNode();
               while (p instanceof Element && ((Element)p).getAttribute("xmi:id").isEmpty()) p = p.getParentNode();
               if (p instanceof Element) m.computeIfAbsent(((Element)p).getAttribute("xmi:id"), k -> new ArrayList<>()).add(d);
            }
         }
         this.attachedMap = m;
      }
      return this.attachedMap.getOrDefault(id, List.of());
   }

   static final class Dia {
      String id;
      String name;
      String owner;
      String kind;
      String sid;
      String cfgKind;
      Element el;
      String xml;
      Map<String, sixtm.Model.St> cfg = new HashMap<>();
   }

   static final class El {
      final String id;
      final String type;
      final String name;
      final Element el;

      El(String var1, String var2, String var3, Element var4) {
         this.id = var1;
         this.type = var2;
         this.name = var3;
         this.el = var4;
      }

      String st() {
         return sixtm.Util.shortType(this.type);
      }
   }

   static final class Rel {
      String id;
      String kind;
      List<String> from = new ArrayList<>();
      List<String> to = new ArrayList<>();
      List<String> ends;
      boolean undirected;
      Map<String, String> endTypes;
      String name;

      String f() {
         return this.from.isEmpty() ? null : this.from.get(0);
      }

      String t() {
         return this.to.isEmpty() ? null : this.to.get(0);
      }
   }

   static final class Req {
      String id;
      String rid;
      String name;
      String full;
      String text;
      String type;
   }

   static final class St {
      final String prefix;
      final String name;
      final Map<String, String> tv = new LinkedHashMap<>();
      final Map<String, List<String>> multi = new LinkedHashMap<>();

      St(String var1, String var2) {
         this.prefix = var1;
         this.name = var2;
      }
   }

   String archLabel(sixtm.Model.El e, String st) {
      switch (st) {
         case "CallBehaviorAction": case "AcceptEventAction": case "SendSignalAction": case "OpaqueAction": {
            String a = ArchDraw.actionLabel(this, e);
            return a.isEmpty() ? null : a;
         }
         case "ActivityPartition": {
            String a = ArchDraw.partitionLabel(this, e);
            return a.isEmpty() ? null : a;
         }
         case "InitialNode": return "Début";
         case "ActivityFinalNode": return "Fin";
         case "FlowFinalNode": return "Fin de flux";
         case "DecisionNode": return "Décision";
         case "MergeNode": return "Fusion";
         case "ForkNode": return "Bifurcation";
         case "JoinNode": return "Jonction";
         case "ControlFlow": case "ObjectFlow": case "Connector": {
            org.w3c.dom.Element x = e.el;
            String a = x.getAttribute("source"), b = x.getAttribute("target");
            if (a.isEmpty()) {
               org.w3c.dom.NodeList ends = x.getElementsByTagName("end");
               if (ends.getLength() >= 2) {
                  a = ((org.w3c.dom.Element) ends.item(0)).getAttribute("role");
                  b = ((org.w3c.dom.Element) ends.item(1)).getAttribute("role");
               }
            }
            if (a.isEmpty() || b.isEmpty()) return null;
            return this.label(a) + " → " + this.label(b);
         }
         default: return null;
      }
   }
}
