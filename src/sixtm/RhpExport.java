package sixtm;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

final class RhpExport {
   static final String SYSF = "$OMROOT\\Profiles\\SysML\\SysMLProfile_rpy\\SysML.sbs";
   static final Map<String, String[]> ST = new HashMap<>();
   static final Map<String, String> KIND_ST = Map.of(
      "Satisfy", "satisfy", "Trace", "trace", "Refine", "refine", "DeriveReqt", "deriveReqt", "Verify", "verify", "Allocate", "allocate", "Copy", "copy"
   );
   final sixtm.Model m;
   final String name;
   final String now;
   final Map<String, String> guid = new HashMap<>();
   final Map<String, sixtm.RhpExport.Unit> unitOf = new HashMap<>();
   final Map<String, String> m2 = new HashMap<>();
   final Map<String, String> ownerClass = new HashMap<>();
   final Map<String, List<String>> aggr = new LinkedHashMap<>();
   final Map<String, Integer> stats = new TreeMap<>();
   final Map<String, String> hname = new HashMap<>();
   final List<String> skipped = new ArrayList<>();
   sixtm.RhpExport.Unit root;
   static final Set<String> CONTAINERS = Set.of(
      "packagedElement", "nestedClassifier", "ownedAttribute", "ownedOperation", "ownedReception", "ownedBehavior", "ownedEnd"
   );
   static final Map<Integer, double[]> LOCAL = Map.of(
      87,
      new double[]{2.0, 329.0, 1061.0, 1451.0},
      124,
      new double[]{176.0, 252.0, 1259.0, 1394.0},
      125,
      new double[]{-2.0, -1.0, 1127.0, 1070.0},
      90,
      new double[]{0.0, 3.0, 1084.0, 1099.0},
      176,
      new double[]{0.0, 3.0, 1084.0, 1095.0},
      203,
      new double[]{0.0, 0.0, 216.0, 132.0}
   );
   static final String SYSML_PROFILE = "d9689b73-885e-44c4-896b-de43defa0a33";

   RhpExport(sixtm.Model var1, String var2) {
      this.m = var1;
      this.name = var2;
      LocalDateTime var3 = LocalDateTime.now();
      this.now = var3.getMonthValue()
         + "."
         + var3.getDayOfMonth()
         + "."
         + var3.getYear()
         + "::"
         + var3.getHour()
         + ":"
         + var3.getMinute()
         + ":"
         + var3.getSecond();
   }

   String g(String var1) {
      return this.guid.computeIfAbsent(var1, var0 -> UUID.nameUUIDFromBytes(("6tm:" + var0).getBytes(StandardCharsets.UTF_8)).toString());
   }

   String ng() {
      return UUID.randomUUID().toString();
   }

   void stat(String var1) {
      this.stats.merge(var1, 1, Integer::sum);
   }

   static String x(String var0) {
      if (var0 == null) {
         return "";
      } else {
         StringBuilder var1 = new StringBuilder();

         for (char var5 : var0.toCharArray()) {
            switch (var5) {
               case '\r':
                  break;
               case '&':
                  var1.append("&amp;");
                  break;
               case '<':
                  var1.append("&lt;");
                  break;
               case '>':
                  var1.append("&gt;");
                  break;
               default:
                  var1.append(var5);
            }
         }

         return var1.toString();
      }
   }

   static String a(String var0, String var1) {
      return "\t\t\t<" + var0 + " type=\"a\">" + x(var1) + "</" + var0 + ">\n";
   }

   void agg(String var1, String var2) {
      this.aggr.computeIfAbsent(var1, var0 -> new ArrayList<>()).add(var2);
   }

   String head(String var1, String var2, String var3, String var4) {
      return "\t\t<"
         + var1
         + " type=\"e\">\n"
         + a("_id", "GUID " + var2)
         + a("_myState", var4)
         + (var3 != null ? a("_name", var3) : "")
         + a("_modifiedTimeWeak", this.now)
         + a("_modifiedTime", this.now);
   }

   String aggList(String var1) {
      List var2 = this.aggr.get(var1);
      if (var2 != null && !var2.isEmpty()) {
         StringBuilder var3 = new StringBuilder("\t\t\t<AggregatesList type=\"e\">\n");

         for (String var5 : (Iterable<String>)(Iterable)(var2)) {
            var3.append("\t\t\t\t<value>GUID ").append(var5).append("</value>\n");
         }

         return var3.append("\t\t\t</AggregatesList>\n").toString();
      } else {
         return "";
      }
   }

   static String safe(String var0) {
      String var1 = Normalizer.normalize(var0 == null ? "" : var0, Form.NFD)
         .replaceAll("\\p{M}", "")
         .replaceAll("[^A-Za-z0-9_]+", "_")
         .replaceAll("^_+|_+$", "");
      return var1.isEmpty() ? "Pkg" : var1;
   }

   String stereoHandle(String var1) {
      String[] var2 = ST.get(var1);
      return var2 == null
         ? ""
         : "\t\t\t\t\t\t<IHandle type=\"e\">\n\t\t\t\t\t\t\t<_hm2Class type=\"a\">IStereotype</_hm2Class>\n"
            + (var2[1] != null ? "\t\t\t\t\t\t\t<_hfilename type=\"a\">" + x(var2[1]) + "</_hfilename>\n" : "")
            + "\t\t\t\t\t\t\t<_hsubsystem type=\"a\">"
            + var2[0]
            + "</_hsubsystem>\n\t\t\t\t\t\t\t<_hname type=\"a\">"
            + var1
            + "</_hname>\n"
            + (var2[2] != null ? "\t\t\t\t\t\t\t<_hid type=\"a\">GUID " + var2[2] + "</_hid>\n" : "")
            + "\t\t\t\t\t\t</IHandle>\n";
   }

   String stereos(String... var1) {
      StringBuilder var2 = new StringBuilder();

      for (String var6 : var1) {
         if (var6 != null) {
            var2.append(this.stereoHandle(var6));
         }
      }

      return var2.length() == 0
         ? ""
         : "\t\t\t<Stereotypes type=\"c\">\n\t\t\t\t<IRPYRawContainer type=\"e\">\n" + var2 + "\t\t\t\t</IRPYRawContainer>\n\t\t\t</Stereotypes>\n";
   }

   static String rel(String var0, String var1) {
      ArrayList var2 = new ArrayList<>(Arrays.asList(var0.split("/")));
      var2.remove(var2.size() - 1);
      ArrayList var3 = new ArrayList<>(Arrays.asList(var1.split("/")));
      int var4 = 0;

      while (var4 < var2.size() && var4 < var3.size() - 1 && ((String)var2.get(var4)).equals(var3.get(var4))) {
         var4++;
      }

      StringBuilder var5 = new StringBuilder(".");

      for (int var6 = var4; var6 < var2.size(); var6++) {
         var5.append("\\..");
      }

      for (int var7 = var4; var7 < var3.size(); var7++) {
         var5.append('\\').append((String)var3.get(var7));
      }

      return var5.toString();
   }

   String handle(String var1, String var2, sixtm.RhpExport.Unit var3) {
      sixtm.RhpExport.Unit var4 = this.unitOf.get(var2);
      sixtm.Model.El var5 = this.m.byId.get(var2);
      String var6 = this.m2.getOrDefault(var2, "IClass");
      StringBuilder var7 = new StringBuilder(
         "\t\t\t<" + var1 + " type=\"r\">\n\t\t\t\t<IHandle type=\"e\">\n\t\t\t\t\t<_hm2Class type=\"a\">" + var6 + "</_hm2Class>\n"
      );
      if (var4 != null && var4 != var3) {
         var7.append("\t\t\t\t\t<_hfilename type=\"a\">").append(x(rel(var3.path(), var4.path()))).append("</_hfilename>\n");
         if (!var4.sub().isEmpty()) {
            var7.append("\t\t\t\t\t<_hsubsystem type=\"a\">").append(x(var4.sub())).append("</_hsubsystem>\n");
         }

         if (this.ownerClass.containsKey(var2)) {
            var7.append("\t\t\t\t\t<_hclass type=\"a\">").append(x(this.ownerClass.get(var2))).append("</_hclass>\n");
         }

         var7.append("\t\t\t\t\t<_hname type=\"a\">").append(x(this.hname.containsKey(var2) ? this.hname.get(var2) : this.rname(var5))).append("</_hname>\n");
      }

      var7.append("\t\t\t\t\t<_hid type=\"a\">GUID ").append(this.g(var2)).append("</_hid>\n\t\t\t\t</IHandle>\n\t\t\t</" + var1 + ">\n");
      return var7.toString();
   }

   String emptyHandle(String var1) {
      return "\t\t\t<" + var1 + " type=\"r\">\n\t\t\t\t<IHandle type=\"e\">\n\t\t\t\t</IHandle>\n\t\t\t</" + var1 + ">\n";
   }

   String rname(sixtm.Model.El var1) {
      if (var1 == null) {
         return "";
      } else {
         sixtm.Model.Req var2 = this.m.reqById.get(var1.id);
         return var2 != null && !var2.rid.isEmpty() && !var1.name.startsWith(var2.rid) ? var2.rid + " - " + var1.name : var1.name;
      }
   }

   static boolean isPkg(Element var0) {
      String var1 = var0.getAttribute("xmi:type");
      return var1.equals("uml:Package") || var1.equals("uml:Model");
   }

   boolean skipPkg(Element var1) {
      String var2 = var1.getAttribute("name");
      return var1.getAttribute("xmi:type").equals("uml:Profile") || var2.equals("Unit Imports");
   }

   void collectUnits(Element var1, sixtm.RhpExport.Unit var2) {
      HashSet var3 = new HashSet();

      for (Element var5 : sixtm.Model.children(var1)) {
         if (var5.getTagName().equals("packagedElement") && isPkg(var5) && !this.skipPkg(var5)) {
            sixtm.RhpExport.Unit var6 = new sixtm.RhpExport.Unit();
            var6.cid = var5.getAttribute("xmi:id");
            var6.guid = this.g(var6.cid);
            var6.name = var5.getAttribute("name");
            var6.parent = var2;
            String var7 = safe(var6.name);
            String var8 = var7;
            int var9 = 2;

            while (var3.contains(var7.toLowerCase())) {
               var7 = var8 + "_" + var9++;
            }

            var3.add(var7.toLowerCase());
            var6.file = var7;
            var2.kids.add(var6);
            this.unitOf.put(var6.cid, var6);
            this.m2.put(var6.cid, "ISubsystem");
            this.collectUnits(var5, var6);
         }
      }
   }

   void folders(sixtm.RhpExport.Unit var1, String var2) {
      for (sixtm.RhpExport.Unit var4 : var1.kids) {
         if (!var4.kids.isEmpty()) {
            var4.folder = (var2.isEmpty() ? "" : var2 + "/") + var4.file;
            this.folders(var4, var4.folder);
         } else {
            var4.folder = var2;
         }
      }
   }

   void index(Element var1, sixtm.RhpExport.Unit var2, String var3) {
      for (Element var5 : sixtm.Model.children(var1)) {
         if (CONTAINERS.contains(var5.getTagName())) {
            String var6 = var5.getAttribute("xmi:id");
            String var7 = var5.getAttribute("xmi:type");
            if (isPkg(var5)) {
               sixtm.RhpExport.Unit var11 = this.unitOf.get(var6);
               if (var11 != null) {
                  this.index(var5, var11, null);
               }
            } else {
               String var8 = switch (var7) {
                  case "uml:Class" -> this.m.reqById.containsKey(var6) ? "IRequirement" : "IClass";
                  case "uml:Actor" -> "IActor";
                  case "uml:UseCase" -> "IUseCase";
                  case "uml:Signal" -> "IEvent";
                  case "uml:Port" -> "IPort";
                  case "uml:Operation" -> "IPrimitiveOperation";
                  case "uml:Property" -> var5.getTagName().equals("ownedEnd")
                  ? null
                  : (
                     var5.getAttribute("aggregation").equals("composite") && this.isClassifierType(var5)
                        ? "IPart"
                        : (!var5.getAttribute("association").isEmpty() ? null : "IAttribute")
                  );
                  default -> null;
               };
               if (var8 != null) {
                  this.m2.put(var6, var8);
                  this.unitOf.put(var6, var2);
                  if (var3 != null) {
                     this.ownerClass.put(var6, var3);
                  }

                  if (Set.of("IClass", "IActor", "IUseCase", "IRequirement").contains(var8)) {
                     this.index(var5, var2, var5.getAttribute("name"));
                  }
               }
            }
         }
      }
   }

   boolean isClassifierType(Element var1) {
      String var2 = var1.getAttribute("type");
      sixtm.Model.El var3 = this.m.byId.get(var2);
      return var3 != null && Set.of("uml:Class", "uml:Actor").contains(var3.type) && !this.m.reqById.containsKey(var2);
   }

   void prepassRelations() {
      for (sixtm.Model.Rel var2 : this.m.rels) {
         if ((sixtm.Model.KNOWN.contains(var2.kind) || var2.kind.equals("Include") || var2.kind.equals("Extend"))
            && var2.f() != null
            && var2.t() != null
            && this.m2.containsKey(var2.f())
            && this.m2.containsKey(var2.t())) {
            this.m2.put(var2.id, "IDependency");
            this.unitOf.put(var2.id, this.unitOf.get(var2.f()));
            this.hname.put(var2.id, this.rname(this.m.byId.get(var2.t())));
            sixtm.Model.El var3 = this.m.byId.get(var2.f());
            if (var3 != null && !"ISubsystem".equals(this.m2.get(var2.f()))) {
               this.ownerClass.put(var2.id, var3.name);
            }
         }

         if (var2.kind.equals("Association") && var2.ends != null && var2.ends.size() == 2) {
            sixtm.Model.El var13 = this.m.byId.get(var2.ends.get(0));
            sixtm.Model.El var4 = this.m.byId.get(var2.ends.get(1));
            if (var13 != null
               && var4 != null
               && !var13.el.getAttribute("aggregation").equals("composite")
               && !var4.el.getAttribute("aggregation").equals("composite")) {
               String var5 = var13.el.getAttribute("type");
               String var6 = var4.el.getAttribute("type");
               if (this.m2.containsKey(var5) && this.m2.containsKey(var6)) {
                  for (sixtm.Model.El[] var10 : new sixtm.Model.El[][]{{var13, var4}, {var4, var13}}) {
                     String var11 = var10[0].el.getAttribute("type");
                     String var12 = var10[1].el.getAttribute("type");
                     this.m2.put(var10[0].id, "IAssociationEnd");
                     this.unitOf.put(var10[0].id, this.unitOf.get(var12));
                     this.ownerClass.put(var10[0].id, this.m.byId.get(var12).name);
                     this.hname.put(var10[0].id, var10[0].name.isEmpty() ? "its" + safe(this.m.byId.get(var11).name) : var10[0].name);
                  }
               }
            }
         }
      }
   }

   static String cgiText(String var0, String var1, int var2) {
      return "\t\t\t<"
         + var0
         + " type=\"p\">\n\t\t\t\t<CGIText type=\"e\">\n"
         + (var1 != null && !var1.isEmpty() ? "\t\t\t\t\t<m_str type=\"a\">" + x(pct(var1)) + "</m_str>\n" : "")
         + "\t\t\t\t\t<m_style type=\"a\">Arial; 10 0 0 0 1 </m_style>\n\t\t\t\t\t<m_color type=\"p\">\n\t\t\t\t\t\t<IColor type=\"e\">\n\t\t\t\t\t\t\t<m_fgColor type=\"a\">0</m_fgColor>\n\t\t\t\t\t\t\t<m_bgColor type=\"a\">0</m_bgColor>\n\t\t\t\t\t\t\t<m_bgFlag type=\"a\">0</m_bgFlag>\n\t\t\t\t\t\t</IColor>\n\t\t\t\t\t</m_color>\n\t\t\t\t\t<m_position type=\"a\">1 0 0  </m_position>\n\t\t\t\t\t<m_nIdent type=\"a\">0</m_nIdent>\n\t\t\t\t\t<m_bImplicitSetRectPoints type=\"a\">0</m_bImplicitSetRectPoints>\n"
         + (var2 >= 0 ? "\t\t\t\t\t<m_nOrientationCtrlPt type=\"a\">" + var2 + "</m_nOrientationCtrlPt>\n" : "")
         + "\t\t\t\t</CGIText>\n\t\t\t</"
         + var0
         + ">\n";
   }

   static String pct(String var0) {
      StringBuilder var1 = new StringBuilder();

      for (char var5 : var0.toCharArray()) {
         if (var5 == '%') {
            var1.append("%25");
         } else if (var5 == '\n') {
            var1.append("%0D%0A");
         } else if (var5 != '\r') {
            if (var5 < 128) {
               var1.append(var5);
            } else {
               byte[] var6 = String.valueOf(var5).getBytes(Charset.forName("windows-1252"));

               for (byte var10 : var6) {
                  var1.append('%').append(String.format("%02X", var10 & 255));
               }
            }
         }
      }

      return var1.toString();
   }

   static String rtf(String var0) {
      StringBuilder var1 = new StringBuilder();

      for (char var5 : var0.toCharArray()) {
         if (var5 != '\\' && var5 != '{' && var5 != '}') {
            if (var5 == '\n') {
               var1.append("\\par%0D\n");
            } else if (var5 != '\r') {
               if (var5 < 128) {
                  var1.append(var5);
               } else {
                  byte[] var6 = String.valueOf(var5).getBytes(Charset.forName("windows-1252"));

                  for (byte var10 : var6) {
                     var1.append("\\'").append(String.format("%02x", var10 & 255));
                  }
               }
            }
         } else {
            var1.append('\\').append(var5);
         }
      }

      return "{\\rtf1\\ansi\\ansicpg1252\\deff0\\deflang1036{\\fonttbl{\\f0\\fnil\\fprq13\\fcharset0 Tahoma;}}%0D\n\\viewkind4\\uc1\\pard\\f0\\fs16 "
         + var1
         + "\\par%0D\n}%0D\n";
   }

   static String num(double var0) {
      long var2 = Math.round(var0);
      return String.valueOf(var2);
   }

   String modelHandle(String var1, sixtm.RhpExport.Unit var2) {
      return this.handle("m_pModelObject", var1, var2);
   }

   static double[] place(int var0, double var1, double var3, double var5, double var7) {
      double[] var9 = LOCAL.getOrDefault(var0, new double[]{0.0, 0.0, 1000.0, 1000.0});
      double var10 = var5 / (var9[2] - var9[0]);
      double var12 = var7 / (var9[3] - var9[1]);
      return new double[]{var10, var12, var1 - var10 * var9[0], var3 - var12 * var9[1]};
   }

   static String poly(int var0) {
      double[] var1 = LOCAL.getOrDefault(var0, new double[]{0.0, 0.0, 1000.0, 1000.0});
      return "4 "
         + num(var1[0])
         + " "
         + num(var1[1])
         + "  "
         + num(var1[0])
         + " "
         + num(var1[3])
         + "  "
         + num(var1[2])
         + " "
         + num(var1[3])
         + "  "
         + num(var1[2])
         + " "
         + num(var1[1])
         + "  ";
   }

   static String tr(double[] var0) {
      return String.format(Locale.ROOT, "%.6g 0 0 %.6g %.4f %.4f ", var0[0], var0[1], var0[2], var0[3]);
   }

   String cgiShape(
      String var1,
      int var2,
      String var3,
      String var4,
      sixtm.RhpExport.Unit var5,
      String var6,
      String var7,
      double var8,
      double var10,
      double var12,
      double var14,
      String var16
   ) {
      double[] var17 = place(var2, var8, var10, var12, var14);
      return "\t\t<"
         + var1
         + " type=\"e\">\n"
         + a("_id", "GUID " + var3)
         + a("m_type", String.valueOf(var2))
         + (var4 != null ? this.modelHandle(var4, var5) : this.emptyHandle("m_pModelObject"))
         + "\t\t\t<m_pParent type=\"s\">GUID "
         + var6
         + "</m_pParent>\n"
         + cgiText("m_name", var7, 5)
         + a("m_drawBehavior", "4104")
         + a("m_transform", tr(var17))
         + a("m_bIsPreferencesInitialized", "0")
         + cgiText("m_AdditionalLabel", "", 1)
         + a("m_polygon", poly(var2))
         + a("m_nNameFormat", "0")
         + a("m_nIsNameFormat", "0")
         + var16
         + "\t\t</"
         + var1
         + ">\n";
   }

   static String arrow(double[][] var0) {
      if (var0.length <= 2) {
         return "";
      } else {
         StringBuilder var1 = new StringBuilder(String.valueOf(var0.length - 2));

         for (int var2 = var0.length - 2; var2 >= 1; var2--) {
            var1.append(' ').append(num(var0[var2][0])).append(' ').append(num(var0[var2][1])).append(' ');
         }

         return a("m_arrow", var1.toString());
      }
   }

   String linkCommon(
      int var1, String var2, String var3, sixtm.RhpExport.Unit var4, String var5, String var6, String var7, double[][] var8, double[] var9, double[] var10
   ) {
      double[] var11 = var8[var8.length - 1];
      double[] var12 = var8[0];
      double[] var13 = place((int)var9[4], var9[0], var9[1], var9[2], var9[3]);
      double[] var14 = place((int)var10[4], var10[0], var10[1], var10[2], var10[3]);
      return a("_id", "GUID " + var2)
         + a("m_type", String.valueOf(var1))
         + this.modelHandle(var3, var4)
         + "\t\t\t<m_pParent type=\"s\" />\n"
         + cgiText("m_name", "", 8)
         + a("m_drawBehavior", "4104")
         + a("m_bIsPreferencesInitialized", "0")
         + "\t\t\t<m_pSource type=\"s\">GUID "
         + var5
         + "</m_pSource>\n"
         + a("m_sourceType", "'F'")
         + "\t\t\t<m_pTarget type=\"s\">GUID "
         + var6
         + "</m_pTarget>\n"
         + a("m_targetType", "'T'")
         + a("m_direction", "' '")
         + cgiText("m_rpn", var7, 8)
         + arrow(var8)
         + a("m_anglePoint1", "0 0 ")
         + a("m_anglePoint2", "0 0 ")
         + a("m_line_style", var8.length > 2 ? "2" : "0")
         + a("m_SourcePort", num((var11[0] - var13[2]) / var13[0]) + " " + num((var11[1] - var13[3]) / var13[1]) + " ")
         + a("m_TargetPort", num((var12[0] - var14[2]) / var14[0]) + " " + num((var12[1] - var14[3]) / var14[1]) + " ");
   }

   String assocTail(String var1, sixtm.RhpExport.Unit var2) {
      StringBuilder var3 = new StringBuilder();
      if (var1 != null) {
         sixtm.RhpExport.Unit var4 = this.unitOf.get(var1);
         var3.append(
            "\t\t\t<m_pInverseModelObject type=\"r\">\n\t\t\t\t<IAssociationEndHandle type=\"e\">\n\t\t\t\t\t<_hm2Class type=\"a\">IAssociationEnd</_hm2Class>\n"
         );
         if (var4 != null && var4 != var2) {
            var3.append("\t\t\t\t\t<_hfilename type=\"a\">")
               .append(x(rel(var2.path(), var4.path())))
               .append("</_hfilename>\n\t\t\t\t\t<_hsubsystem type=\"a\">")
               .append(x(var4.sub()))
               .append("</_hsubsystem>\n\t\t\t\t\t<_hclass type=\"a\">")
               .append(x(this.ownerClass.getOrDefault(var1, "")))
               .append("</_hclass>\n\t\t\t\t\t<_hname type=\"a\">")
               .append(x(this.hname.getOrDefault(var1, "")))
               .append("</_hname>\n");
         }

         var3.append("\t\t\t\t\t<_hid type=\"a\">GUID ")
            .append(this.g(var1))
            .append("</_hid>\n\t\t\t\t</IAssociationEndHandle>\n\t\t\t</m_pInverseModelObject>\n");
      } else {
         var3.append(
            "\t\t\t<m_pInverseModelObject type=\"r\">\n\t\t\t\t<IAssociationEndHandle type=\"e\">\n\t\t\t\t</IAssociationEndHandle>\n\t\t\t</m_pInverseModelObject>\n"
         );
      }

      var3.append(
         "\t\t\t<m_pInstance type=\"r\">\n\t\t\t\t<IObjectLinkHandle type=\"e\">\n\t\t\t\t</IObjectLinkHandle>\n\t\t\t</m_pInstance>\n\t\t\t<m_pInverseInstance type=\"r\">\n\t\t\t\t<IObjectLinkHandle type=\"e\">\n\t\t\t\t</IObjectLinkHandle>\n\t\t\t</m_pInverseInstance>\n"
      );

      for (String var7 : new String[]{"m_bShowSourceMultiplicity", "m_bShowSourceRole", "m_bShowTargetMultiplicity", "m_bShowTargetRole"}) {
         var3.append(a(var7, "0"));
      }

      var3.append(a("m_bShowLinkName", "1"))
         .append(a("m_bShowSpecificType", "0"))
         .append(a("m_bInstance", "0"))
         .append(a("m_bShowQualifier1", "0"))
         .append(a("m_bShowQualifier2", "0"));
      var3.append(cgiText("m_sourceRole", "", -1))
         .append(cgiText("m_targetRole", "", -1))
         .append(cgiText("m_sourceMultiplicity", "1", -1))
         .append(cgiText("m_targetMultiplicity", "1", -1))
         .append(cgiText("m_sourceQualifier", "", 8))
         .append(cgiText("m_targetQualifier", "", 8));
      return var3.toString();
   }

   void emitDiagrams(sixtm.RhpExport.Unit var1, List<String> var2) {
      for (sixtm.Model.Dia var4 : this.m.diagrams) {
         if (var4.xml != null && var4.cfgKind == null) {
            String var5 = var4.owner;
            sixtm.RhpExport.Unit var6 = this.unitOf.get(var5);
            if (var6 == null && var5 != null && var5.equals(this.root.cid)) {
               var6 = this.root.kids.isEmpty() ? null : this.root.kids.get(0);
            }

            if (var6 == var1) {
               String var7 = var4.kind;
               boolean var8 = var7.contains("Use Case");
               boolean var9 = var7.contains("Block Definition");
               boolean var10 = var7.contains("Requirement");
               boolean var11 = var7.contains("Class");
               if (!var8 && !var9 && !var10 && !var11) {
                  this.skipped.add(var4.name + " (" + var7 + ")");
               } else {
                  sixtm.DiagramData var12;
                  try {
                     var12 = new sixtm.DiagramData(var4.xml);
                  } catch (Exception var43) {
                     this.skipped.add(var4.name);
                     continue;
                  }

                  String var13 = this.g(var4.id);
                  String var14 = this.ng();
                  String var15 = this.ng();
                  String var16 = this.ng();
                  ArrayList var17 = new ArrayList();
                  ArrayList var18 = new ArrayList();
                  var18.add(var15);
                  var18.add(var16);
                  HashMap var19 = new HashMap();
                  double var20 = 400.0;
                  double var22 = 300.0;

                  for (sixtm.DiagramData.View var25 : var12.shapes) {
                     if ((var25.cls.equals("Comment") || var25.cls.equals("Note")) && var25.w > 0.0) {
                        String var47;
                        if (var25.cls.equals("Note")) {
                           var47 = var25.text == null ? "" : var25.text;
                        } else {
                           var47 = var25.ref != null && this.m.byId.containsKey(var25.ref) ? this.m.label(var25.ref) : (var25.text == null ? "" : var25.text);
                           List var51 = var25.ref != null ? this.m.stereoNames(var25.ref) : List.of();
                           if (!var51.isEmpty()) {
                              var47 = "«" + String.join(", ", var51) + "»\n" + var47;
                           }
                        }

                        var47 = var47.strip();
                        if (!var47.isEmpty()) {
                           double var52 = var25.x * 1.35;
                           double var56 = var25.y * 1.35;
                           double var63 = Math.max(var25.w * 1.35, 120.0);
                           double var70 = Math.max(
                              var25.h * 1.35, 16.0 * ((double)var47.length() * 7.0 / Math.max(var63 - 12.0, 40.0) + (double)var47.split("\n").length) + 16.0
                           );
                           String var75 = this.ng();
                           double[] var77 = place(90, var52, var56, var63, var70);
                           var17.add(
                              "\t\t<CGIAnnotation type=\"e\">\n"
                                 + a("_id", "GUID " + var75)
                                 + a("m_type", "90")
                                 + this.emptyHandle("m_pModelObject")
                                 + "\t\t\t<m_pParent type=\"s\">GUID "
                                 + var15
                                 + "</m_pParent>\n"
                                 + cgiText("m_name", var47, 5)
                                 + a("m_drawBehavior", "4096")
                                 + a("m_transform", tr(var77))
                                 + a("m_bIsPreferencesInitialized", "1")
                                 + cgiText("m_AdditionalLabel", "", 1)
                                 + a("m_polygon", poly(90))
                                 + a("m_nNameFormat", "0")
                                 + a("m_nIsNameFormat", "0")
                                 + a("_iTempdisplayTextFlag", "1")
                                 + a("m_bIsBoxStyle", "0")
                                 + "\t\t\t<m_pNoteText type=\"p\"><IDescription type=\"e\">\n\t\t\t\t<_textRTF type=\"a\">"
                                 + x(rtf(var47))
                                 + "</_textRTF>\n\t\t\t</IDescription>\n\t\t\t</m_pNoteText>\n\t\t</CGIAnnotation>\n"
                           );
                           var18.add(var75);
                           var20 = Math.max(var20, var52 + var63);
                           var22 = Math.max(var22, var56 + var70);
                        }
                     } else if (var25.ref != null
                        && this.m2.containsKey(var25.ref)
                        && !(var25.w <= 0.0)
                        && Set.of("Actor", "UseCase", "Class", "Block", "Interface").contains(var25.cls)) {
                        String var26 = this.m2.get(var25.ref);
                        String var27 = this.ng();
                        sixtm.Model.El var28 = this.m.byId.get(var25.ref);
                        String var29 = var28 == null ? "" : this.rname(var28);
                        double[] var30 = new double[]{var25.x * 1.35, var25.y * 1.35, var25.w * 1.35, Math.max(var25.h * 1.35, 20.0), 0.0};
                        if (var26.equals("IActor")) {
                           double var31 = var25.x + var25.w / 2.0;
                           var30[0] = var31 * 1.35 - 22.0;
                           var30[2] = 44.0;
                           var30[3] = Math.max(var25.h * 1.35, 80.0);
                        }

                        String var62;
                        switch (var26) {
                           case "IActor":
                              var62 = this.cgiShape("CGIBasicClass", 124, var27, var25.ref, var1, var15, var29, var30[0], var30[1], var30[2], var30[3], "");
                              break;
                           case "IUseCase":
                              var62 = this.cgiShape("CGIBasicClass", 125, var27, var25.ref, var1, var15, var29, var30[0], var30[1], var30[2], var30[3], "");
                              break;
                           case "IClass":
                              var62 = this.cgiShape(
                                 "CGIClass",
                                 87,
                                 var27,
                                 var25.ref,
                                 var1,
                                 var15,
                                 var29,
                                 var30[0],
                                 var30[1],
                                 var30[2],
                                 var30[3],
                                 "\t\t\t<Attrs type=\"c\">\n\t\t\t\t<IRPYRawContainer type=\"e\">\n\t\t\t\t</IRPYRawContainer>\n\t\t\t</Attrs>\n\t\t\t<Operations type=\"c\">\n\t\t\t\t<IRPYRawContainer type=\"e\">\n\t\t\t\t</IRPYRawContainer>\n\t\t\t</Operations>\n"
                              );
                              break;
                           case "IRequirement":
                              sixtm.Model.Req var34 = this.m.reqById.get(var25.ref);
                              String var35 = var34 == null ? "" : var34.text;
                              String var36 = var34 == null ? "" : var34.rid;
                              var30[2] = Math.max(var30[2], 160.0);
                              double var37 = Math.max((var30[2] - 12.0) / 7.0, 10.0);
                              double var39 = Math.ceil((double)var29.length() / var37)
                                 + Math.ceil((double)var36.length() / var37)
                                 + Math.ceil((double)Math.min(var35.length(), 600) / var37)
                                 + 2.0;
                              var30[3] = Math.max(var30[3], var39 * 15.0 + 20.0);
                              String var41 = this.ng();
                              String var42 = this.ng();
                              var62 = this.cgiShape(
                                 "CGIAnnotation",
                                 176,
                                 var27,
                                 var25.ref,
                                 var1,
                                 var15,
                                 var29,
                                 var30[0],
                                 var30[1],
                                 var30[2],
                                 var30[3],
                                 a("frameset", "<frameset rows=50%25,50%25>\n<frame name=IDTextCompartment>\n<frame name=SpecificationTextCompartment>")
                                    + a("_iTempdisplayTextFlag", "2")
                                    + a("m_bIsBoxStyle", "1")
                                    + "\t\t\t<AggregatesList type=\"e\">\n\t\t\t\t<value>GUID "
                                    + var41
                                    + "</value>\n\t\t\t\t<value>GUID "
                                    + var42
                                    + "</value>\n\t\t\t</AggregatesList>\n"
                              );
                              var62 = var62
                                 + "\t\t<CGICompartment type=\"e\">\n"
                                 + a("_id", "GUID " + var41)
                                 + a("m_name", "ID")
                                 + a("m_displayOption", "All")
                                 + a("m_bShowInherited", "0")
                                 + a("m_bOrdered", "0")
                                 + "\t\t</CGICompartment>\n\t\t<CGICompartment type=\"e\">\n"
                                 + a("_id", "GUID " + var42)
                                 + a("m_name", "Specification")
                                 + a("m_displayOption", "All")
                                 + a("m_bShowInherited", "0")
                                 + a("m_bOrdered", "0")
                                 + "\t\t</CGICompartment>\n";
                              break;
                           default:
                              continue;
                        }
                        var30[4] = switch (var26) {
                           case "IActor" -> 124.0;
                           case "IUseCase" -> 125.0;
                           case "IClass" -> 87.0;
                           default -> 176.0;
                        };
                        var17.add(var62);
                        var18.add(var27);
                        var19.put(var25.vid, new Object[]{var27, var30});
                        var20 = Math.max(var20, var30[0] + var30[2]);
                        var22 = Math.max(var22, var30[1] + var30[3]);
                     }
                  }

                  for (sixtm.DiagramData.View var46 : var12.links) {
                     if (var46.ref != null && var46.pts != null && var46.pts.length >= 2) {
                        Object[] var49 = (Object[])var19.get(var46.l1);
                        Object[] var53 = (Object[])var19.get(var46.l2);
                        if (var49 != null && var53 != null) {
                           sixtm.Model.Rel var54 = this.m.relById.get(var46.ref);
                           if (var54 != null) {
                              String var57 = this.ng();
                              double[] var59 = (double[])var53[1];
                              double[] var64 = (double[])var49[1];
                              double[][] var32 = new double[var46.pts.length][];

                              for (int var71 = 0; var71 < var32.length; var71++) {
                                 var32[var71] = new double[]{var46.pts[var71][0] * 1.35, var46.pts[var71][1] * 1.35};
                              }

                              if (var54.kind.equals("Association")) {
                                 if (var54.ends == null || var54.ends.size() != 2) {
                                    continue;
                                 }

                                 sixtm.Model.El var72 = this.m.byId.get(var54.ends.get(0));
                                 sixtm.Model.El var74 = this.m.byId.get(var54.ends.get(1));
                                 if (var72 == null || var74 == null) {
                                    continue;
                                 }

                                 String var76 = var12.byVid.get(var46.l2).ref;
                                 String var78 = var12.byVid.get(var46.l1).ref;
                                 sixtm.Model.El var79 = var72.el.getAttribute("aggregation").equals("composite")
                                    ? var72
                                    : (var74.el.getAttribute("aggregation").equals("composite") ? var74 : null);
                                 if (var79 != null) {
                                    if (!"IPart".equals(this.m2.get(var79.id))) {
                                       continue;
                                    }

                                    boolean var38 = var79.el.getAttribute("type").equals(var78);
                                    Object[] var81 = var38 ? var53 : var49;
                                    Object[] var40 = var38 ? var49 : var53;
                                    double[][] var83 = var32;
                                    if (!var38) {
                                       var83 = (double[][])var32.clone();
                                       Collections.reverse(Arrays.asList(var83));
                                    }

                                    var17.add(
                                       "\t\t<CGIAssociationEnd type=\"e\">\n"
                                          + this.linkCommon(
                                             36, var57, var79.id, var1, (String)var81[0], (String)var40[0], "", var83, (double[])var81[1], (double[])var40[1]
                                          )
                                          + this.assocTail(null, var1)
                                          + a("m_specificType", "type_122")
                                          + "\t\t</CGIAssociationEnd>\n"
                                    );
                                 } else {
                                    sixtm.Model.El var80 = var72.el.getAttribute("type").equals(var78) ? var72 : var74;
                                    sixtm.Model.El var82 = var80 == var72 ? var74 : var72;
                                    if (!this.m2.containsKey(var80.id)) {
                                       continue;
                                    }

                                    var17.add(
                                       "\t\t<CGIAssociationEnd type=\"e\">\n"
                                          + this.linkCommon(92, var57, var80.id, var1, (String)var53[0], (String)var49[0], "", var32, var59, var64)
                                          + this.assocTail(var82.id, var1)
                                          + a("m_specificType", "symmetric_type")
                                          + "\t\t</CGIAssociationEnd>\n"
                                    );
                                 }
                              } else {
                                 if (!this.m2.containsKey(var54.id) || !"IDependency".equals(this.m2.get(var54.id))) {
                                    continue;
                                 }

                                 String var73 = var54.kind.equals("Include")
                                    ? "include"
                                    : (var54.kind.equals("Extend") ? "extend" : KIND_ST.getOrDefault(var54.kind, ""));
                                 var17.add(
                                    "\t\t<CGIInheritance type=\"e\">\n"
                                       + this.linkCommon(128, var57, var54.id, var1, (String)var53[0], (String)var49[0], var73, var32, var59, var64)
                                       + a("m_ShowName", "0")
                                       + a("m_ShowStereotype", "1")
                                       + "\t\t</CGIInheritance>\n"
                                 );
                              }

                              var18.add(var57);
                           }
                        }
                     }
                  }

                  double var45 = var20 + 40.0;
                  double var50 = var22 + 40.0;
                  String var55 = "\t\t<CGIClass type=\"e\">\n"
                     + a("_id", "GUID " + var15)
                     + a("m_type", "78")
                     + "\t\t\t<m_pModelObject type=\"r\">\n\t\t\t\t<IHandle type=\"e\">\n\t\t\t\t\t<_hm2Class type=\"a\">IClass</_hm2Class>\n\t\t\t\t\t<_hid type=\"a\">GUID "
                     + var1.topLevel
                     + "</_hid>\n\t\t\t\t</IHandle>\n\t\t\t</m_pModelObject>\n\t\t\t<m_pParent type=\"s\" />\n"
                     + cgiText("m_name", "TopLevel", 5)
                     + a("m_drawBehavior", "0")
                     + a("m_bIsPreferencesInitialized", "0")
                     + cgiText("m_AdditionalLabel", "", 1)
                     + a("m_polygon", "0 ")
                     + a("m_nNameFormat", "0")
                     + a("m_nIsNameFormat", "0")
                     + "\t\t\t<Attrs type=\"c\">\n\t\t\t\t<IRPYRawContainer type=\"e\">\n\t\t\t\t</IRPYRawContainer>\n\t\t\t</Attrs>\n\t\t\t<Operations type=\"c\">\n\t\t\t\t<IRPYRawContainer type=\"e\">\n\t\t\t\t</IRPYRawContainer>\n\t\t\t</Operations>\n\t\t</CGIClass>\n";
                  String var58 = "\t\t<CGIDiagramFrame type=\"e\">\n"
                     + a("_id", "GUID " + var16)
                     + a("m_type", "203")
                     + this.emptyHandle("m_pModelObject")
                     + "\t\t\t<m_pParent type=\"s\">GUID "
                     + var15
                     + "</m_pParent>\n"
                     + cgiText("m_name", "", 8)
                     + a("m_drawBehavior", "4096")
                     + a("m_transform", tr(place(203, 5.0, 5.0, var45, var50)))
                     + a("m_bIsPreferencesInitialized", "1")
                     + cgiText("m_AdditionalLabel", "", 1)
                     + a("m_polygon", poly(203))
                     + a("m_nNameFormat", "0")
                     + a("m_nIsNameFormat", "0")
                     + "\t\t</CGIDiagramFrame>\n";
                  StringBuilder var60 = new StringBuilder(
                     "\t\t<CGIClassChart type=\"e\">\n"
                        + a("_id", "GUID " + var14)
                        + a("m_type", "0")
                        + "\t\t\t<m_pModelObject type=\"r\">\n\t\t\t\t<IHandle type=\"e\">\n\t\t\t\t\t<_hm2Class type=\"a\">"
                        + (var8 ? "IUCDiagram" : "IDiagram")
                        + "</_hm2Class>\n\t\t\t\t\t<_hid type=\"a\">GUID "
                        + var13
                        + "</_hid>\n\t\t\t\t</IHandle>\n\t\t\t</m_pModelObject>\n\t\t\t<m_pParent type=\"s\" />\n"
                        + cgiText("m_name", "", 8)
                        + a("m_drawBehavior", "0")
                        + a("m_bIsPreferencesInitialized", "0")
                        + a("elementList", String.valueOf(var18.size()))
                        + a("m_access", "'Z'")
                        + a("m_modified", "'N'")
                        + a("m_nModifyDate", "0")
                        + a("m_nCreateDate", "0")
                        + a("m_bScaleWithZoom", "1")
                        + a("m_arrowStyle", "'S'")
                        + "\t\t\t<m_pRoot type=\"s\">GUID "
                        + var15
                        + "</m_pRoot>\n"
                        + a("m_currentLeftTop", "0 0 ")
                        + a("m_currentRightBottom", "0 0 ")
                        + a("m_bFreezeCompartmentContent", "0")
                        + "\t\t\t<AggregatesList type=\"e\">\n"
                  );

                  for (String var67 : (Iterable<String>)(Iterable)(var18)) {
                     var60.append("\t\t\t\t<value>GUID ").append(var67).append("</value>\n");
                  }

                  var60.append("\t\t\t</AggregatesList>\n\t\t</CGIClassChart>\n");
                  String var66 = var8 ? "IUCDiagram" : "IDiagram";
                  String var68 = var9
                     ? "\t\t\t<Stereotypes type=\"c\">\n\t\t\t\t<IRPYRawContainer type=\"e\">\n\t\t\t\t\t\t<IHandle type=\"e\">\n\t\t\t\t\t\t\t<_hm2Class type=\"a\">IStereotype</_hm2Class>\n\t\t\t\t\t\t\t<_hfilename type=\"a\">"
                        + x("$OMROOT\\Profiles\\SysML\\SysMLProfile_rpy\\SysML.sbs")
                        + "</_hfilename>\n\t\t\t\t\t\t\t<_hsubsystem type=\"a\">SysML::Diagrams</_hsubsystem>\n\t\t\t\t\t\t\t<_hname type=\"a\">Block Definition Diagram</_hname>\n\t\t\t\t\t\t\t<_hid type=\"a\">GUID 6c142614-3349-49e9-8c6b-0236be5f6b61</_hid>\n\t\t\t\t\t\t</IHandle>\n\t\t\t\t</IRPYRawContainer>\n\t\t\t</Stereotypes>\n"
                     : "";
                  var2.add(
                     "\t\t<"
                        + var66
                        + " type=\"e\">\n"
                        + a("_id", "GUID " + var13)
                        + a("_myState", "8192")
                        + a("_name", var4.name)
                        + var68
                        + a("_modifiedTimeWeak", this.now)
                        + a("_modifiedTime", this.now)
                        + a("_lastModifiedTime", this.now)
                        + this.emptyHandle("m_hReferencedDiagram")
                        + "\t\t\t<_defaultSubsystem type=\"r\">\n\t\t\t\t<IHandle type=\"e\">\n\t\t\t\t\t<_hm2Class type=\"a\">ISubsystem</_hm2Class>\n\t\t\t\t\t<_hid type=\"a\">GUID "
                        + var1.guid
                        + "</_hid>\n\t\t\t\t</IHandle>\n\t\t\t</_defaultSubsystem>\n\t\t\t<AggregatesList type=\"e\">\n\t\t\t\t<value>GUID "
                        + var14
                        + "</value>\n\t\t\t</AggregatesList>\n\t\t</"
                        + var66
                        + ">\n"
                  );
                  var2.add(var60.toString());
                  var2.add(var55);
                  var2.add(var58);
                  var2.addAll(var17);
                  this.agg(var1.guid, var13);
                  this.stat(
                     var8 ? "diagrammes de cas d'utilisation" : (var9 ? "diagrammes de blocs" : (var10 ? "diagrammes d'exigences" : "diagrammes de classes"))
                  );
               }
            }
         }
      }
   }

   void emitUnit(sixtm.RhpExport.Unit var1, Element var2) {
      var1.topLevel = this.ng();
      ArrayList var3 = new ArrayList();

      for (Element var5 : sixtm.Model.children(var2)) {
         if (CONTAINERS.contains(var5.getTagName())) {
            String var6 = var5.getAttribute("xmi:id");
            String var7 = this.m2.get(var6);
            if (var7 != null && this.unitOf.get(var6) == var1 && !var7.equals("ISubsystem")) {
               this.emitElement(var5, var1, var1.guid, var3);
            }
         }
      }

      this.agg(var1.guid, var1.topLevel);
      this.emitDiagrams(var1, var3);

      for (sixtm.RhpExport.Unit var10 : var1.kids) {
         this.agg(var1.guid, var10.guid);
      }

      StringBuilder var9 = new StringBuilder();
      var9.append(this.head("ISubsystem", var1.guid, var1.name, "8192"))
         .append(a("_lastID", "1"))
         .append(a("weakCGTime", this.now))
         .append(a("strongCGTime", this.now))
         .append("\t\t\t<_defaultComposite type=\"s\">GUID ")
         .append(var1.topLevel)
         .append("</_defaultComposite>\n")
         .append(a("_eventsBaseID", "-1"))
         .append(a("_configurationRelatedTime", "1.2.1990::0:0:0"))
         .append(this.aggList(var1.guid))
         .append("\t\t</ISubsystem>\n");
      var1.objs.add(var9.toString());
      var1.objs
         .add(
            this.head("IClass", var1.topLevel, "TopLevel", "40960")
               + a("weakCGTime", this.now)
               + a("strongCGTime", this.now)
               + this.emptyHandle("_itsStateChart")
               + a("_classModifier", "Unspecified")
               + "\t\t</IClass>\n"
         );
      var1.objs.addAll(var3);

      for (sixtm.RhpExport.Unit var12 : var1.kids) {
         var1.objs
            .add(
               "\t\t<ISubsystem type=\"e\">\n"
                  + a("fileName", var12.file)
                  + (!var12.kids.isEmpty() ? a("_persistAs", var12.file) : "")
                  + a("_id", "GUID " + var12.guid)
                  + "\t\t</ISubsystem>\n"
            );
      }

      this.stat("paquetages");
   }

   void emitElement(Element var1, sixtm.RhpExport.Unit var2, String var3, List<String> var4) {
      String var5 = var1.getAttribute("xmi:id");
      String var6 = this.m2.get(var5);
      String var7 = this.g(var5);
      sixtm.Model.El var8 = this.m.byId.get(var5);
      this.agg(var3, var7);
      ArrayList var9 = new ArrayList();
      switch (var6) {
         case "IRequirement":
            sixtm.Model.Req var18 = this.m.reqById.get(var5);
            this.deps(var5, var2, var9);
            var4.add(
               this.head("IRequirement", var7, this.rname(var8), "8192")
                  + a("_body", var18 != null ? var18.text : "")
                  + (var18 != null && !var18.rid.isEmpty() ? a("reqID", var18.rid) : "")
                  + this.aggList(var7)
                  + "\t\t</IRequirement>\n"
            );

            for (Element var21 : sixtm.Model.children(var1)) {
               if (var21.getTagName().equals("nestedClassifier") && this.m.reqById.containsKey(var21.getAttribute("xmi:id"))) {
                  this.m2.put(var21.getAttribute("xmi:id"), "IRequirement");
                  this.unitOf.put(var21.getAttribute("xmi:id"), var2);
                  this.emitElement(var21, var2, var2.guid, var9);
               }
            }

            this.stat("exigences");
            break;
         case "IClass":
         case "IActor":
         case "IUseCase":
            for (Element var13 : sixtm.Model.children(var1)) {
               String var14 = var13.getAttribute("xmi:id");
               if (this.m2.containsKey(var14) && this.unitOf.get(var14) == var2 && CONTAINERS.contains(var13.getTagName())) {
                  this.emitElement(var13, var2, var7, var9);
               }
            }

            this.assocEnds(var5, var2, var7, var9);
            this.deps(var5, var2, var9);
            this.ucRels(var5, var2, var9);
            String var17 = null;
            if (var6.equals("IClass")) {
               var17 = this.m.hasSt(var5, "InterfaceBlock") ? "interfaceBlock" : (this.m.hasSt(var5, "Block") ? "Block" : null);
            }

            var4.add(
               this.head(var6, var7, var8.name, "8192")
                  + this.stereos(var17)
                  + a("_lastID", "1")
                  + a("weakCGTime", this.now)
                  + a("strongCGTime", this.now)
                  + this.emptyHandle("_itsStateChart")
                  + a("_classModifier", "Unspecified")
                  + this.aggList(var7)
                  + "\t\t</"
                  + var6
                  + ">\n"
            );

            this.stat(switch (var6) {
               case "IActor" -> "acteurs";
               case "IUseCase" -> "cas d'utilisation";
               default -> var17 != null ? "blocs" : "classes";
            });
            break;
         case "IEvent":
            this.deps(var5, var2, var9);
            var4.add(
               this.head("IEvent", var7, var8.name, "8192")
                  + a("_virtual", "0")
                  + "\t\t\t<Args type=\"c\">\n\t\t\t\t<IRPYRawContainer type=\"e\">\n\t\t\t\t</IRPYRawContainer>\n\t\t\t</Args>\n"
                  + this.aggList(var7)
                  + "\t\t</IEvent>\n"
            );
            this.stat("évènements");
            break;
         case "IPort":
            String var15 = var1.getAttribute("type");
            this.deps(var5, var2, var9);
            var4.add(
               this.head("IPort", var7, var8.name, "8192")
                  + this.stereos(this.m.hasSt(var5, "ProxyPort") ? "proxyPort" : null)
                  + a("_lastID", "1")
                  + a("_multiplicity", "1")
                  + (this.m2.containsKey(var15) ? this.handle("_otherClass", var15, var2) : this.emptyHandle("_otherClass"))
                  + this.emptyHandle("_inverse")
                  + a("_reversed", var1.getAttribute("isConjugated").equals("true") ? "1" : "0")
                  + a("_behavioral", var1.getAttribute("isBehavior").equals("true") ? "1" : "0")
                  + this.aggList(var7)
                  + "\t\t</IPort>\n"
            );
            this.stat("ports");
            break;
         case "IPart":
            String var12 = var1.getAttribute("type");
            this.deps(var5, var2, var9);
            var4.add(
               this.head(
                     "IPart",
                     var7,
                     var8.name.isEmpty() ? "its" + (this.m.byId.containsKey(var12) ? safe(this.m.byId.get(var12).name) : "Part") : var8.name,
                     "8192"
                  )
                  + a("_multiplicity", "1")
                  + (this.m2.containsKey(var12) ? this.handle("_otherClass", var12, var2) : this.emptyHandle("_otherClass"))
                  + this.emptyHandle("_inverse")
                  + this.aggList(var7)
                  + "\t\t</IPart>\n"
            );
            this.stat("parts");
            break;
         case "IAttribute":
            if (var8.name.isEmpty()) {
               this.aggr.get(var3).remove(var7);
               return;
            }

            this.deps(var5, var2, var9);
            var4.add(
               this.head("IAttribute", var7, var8.name, "8192")
                  + this.stereos(this.m.hasSt(this.ownerOf(var1), "Block") ? "ValueProperty" : null)
                  + a("_lastID", "1")
                  + a("_isOrdered", "0")
                  + a("_protection", "iPublic")
                  + a("_static", "0")
                  + a("_isReferenceAttr", "0")
                  + a("_isConstant", "0")
                  + this.aggList(var7)
                  + "\t\t</IAttribute>\n"
            );
            this.stat("propriétés");
            break;
         case "IPrimitiveOperation":
            this.deps(var5, var2, var9);
            var4.add(
               this.head("IPrimitiveOperation", var7, var8.name, "8192")
                  + a("_lastID", "1")
                  + a("_virtual", "1")
                  + "\t\t\t<Args type=\"c\">\n\t\t\t\t<IRPYRawContainer type=\"e\">\n\t\t\t\t</IRPYRawContainer>\n\t\t\t</Args>\n"
                  + a("_abstract", "0")
                  + a("_final", "0")
                  + a("_concurrency", "Sequential")
                  + a("_protection", "iPublic")
                  + a("_static", "0")
                  + a("_constant", "0")
                  + this.aggList(var7)
                  + "\t\t</IPrimitiveOperation>\n"
            );
            this.stat("opérations");
            break;
         default:
            this.aggr.get(var3).remove(var7);
            return;
      }

      var4.addAll(var9);
   }

   String ownerOf(Element var1) {
      Node var2 = var1.getParentNode();
      return var2 instanceof Element ? ((Element)var2).getAttribute("xmi:id") : "";
   }

   void deps(String var1, sixtm.RhpExport.Unit var2, List<String> var3) {
      for (sixtm.Model.Rel var5 : this.m.rels) {
         if (sixtm.Model.KNOWN.contains(var5.kind) && var1.equals(var5.f()) && var5.t() != null && this.m2.containsKey(var5.t())) {
            String var6 = KIND_ST.get(var5.kind);
            String var7 = this.g(var5.id);
            this.agg(this.g(var1), var7);
            var3.add(
               this.head("IDependency", var7, this.rname(this.m.byId.get(var5.t())), "8192")
                  + this.stereos(var6)
                  + this.handle("_dependsOn", var5.t(), var2)
                  + this.handle("_dependent", var1, var2)
                  + "\t\t</IDependency>\n"
            );
            this.stat("liens " + var6);
         }
      }
   }

   void ucRels(String var1, sixtm.RhpExport.Unit var2, List<String> var3) {
      for (sixtm.Model.Rel var5 : this.m.rels) {
         if ((var5.kind.equals("Include") || var5.kind.equals("Extend")) && var1.equals(var5.f()) && var5.t() != null && this.m2.containsKey(var5.t())) {
            String var6 = this.g(var5.id);
            this.agg(this.g(var1), var6);
            String var7 = var5.kind.equals("Include") ? "include" : "extend";
            var3.add(
               this.head("IDependency", var6, this.rname(this.m.byId.get(var5.t())), "8192")
                  + "\t\t\t<Stereotypes type=\"c\">\n\t\t\t\t<IRPYRawContainer type=\"e\">\n\t\t\t\t\t\t<IHandle type=\"e\">\n\t\t\t\t\t\t\t<_hm2Class type=\"a\">IStereotype</_hm2Class>\n\t\t\t\t\t\t\t<_hsubsystem type=\"a\">PredefinedTypes</_hsubsystem>\n\t\t\t\t\t\t\t<_hname type=\"a\">"
                  + var7
                  + "</_hname>\n\t\t\t\t\t\t</IHandle>\n\t\t\t\t</IRPYRawContainer>\n\t\t\t</Stereotypes>\n"
                  + this.handle("_dependsOn", var5.t(), var2)
                  + this.handle("_dependent", var1, var2)
                  + "\t\t</IDependency>\n"
            );
            this.stat("liens " + var7);
         }
      }
   }

   void assocEnds(String var1, sixtm.RhpExport.Unit var2, String var3, List<String> var4) {
      for (sixtm.Model.Rel var6 : this.m.rels) {
         if (var6.kind.equals("Association") && var6.ends != null && var6.ends.size() == 2) {
            sixtm.Model.El var7 = this.m.byId.get(var6.ends.get(0));
            sixtm.Model.El var8 = this.m.byId.get(var6.ends.get(1));
            if (var7 != null
               && var8 != null
               && !var7.el.getAttribute("aggregation").equals("composite")
               && !var8.el.getAttribute("aggregation").equals("composite")) {
               String var9 = var7.el.getAttribute("type");
               String var10 = var8.el.getAttribute("type");
               if (this.m2.containsKey(var9) && this.m2.containsKey(var10)) {
                  for (int var11 = 0; var11 < 2; var11++) {
                     sixtm.Model.El var12 = var11 == 0 ? var7 : var8;
                     sixtm.Model.El var13 = var11 == 0 ? var8 : var7;
                     String var14 = var12.el.getAttribute("type");
                     String var15 = var13.el.getAttribute("type");
                     if (var15.equals(var1)) {
                        String var16 = this.g(var12.id);
                        String var17 = this.g(var13.id);
                        boolean var18 = var6.undirected || this.isNavigable(var6, var12.id);
                        this.agg(var3, var16);
                        String var19 = var12.name.isEmpty() ? "its" + safe(this.m.byId.get(var14).name) : var12.name;
                        var4.add(
                           this.head("IAssociationEnd", var16, var19, "8192")
                              + a("_multiplicity", "1")
                              + this.handle("_otherClass", var14, var2)
                              + "\t\t\t<_inverse type=\"r\">\n\t\t\t\t<IAssociationEndHandle type=\"e\">\n\t\t\t\t\t<_hm2Class type=\"a\">IAssociationEnd</_hm2Class>\n"
                              + (
                                 this.unitOf.get(var14) != var2
                                    ? "\t\t\t\t\t<_hfilename type=\"a\">"
                                       + x(rel(var2.path(), this.unitOf.get(var14).path()))
                                       + "</_hfilename>\n\t\t\t\t\t<_hsubsystem type=\"a\">"
                                       + x(this.unitOf.get(var14).sub())
                                       + "</_hsubsystem>\n\t\t\t\t\t<_hclass type=\"a\">"
                                       + x(this.m.byId.get(var14).name)
                                       + "</_hclass>\n\t\t\t\t\t<_hname type=\"a\">"
                                       + x(var13.name.isEmpty() ? "its" + safe(this.m.byId.get(var15).name) : var13.name)
                                       + "</_hname>\n"
                                    : ""
                              )
                              + "\t\t\t\t\t<_hid type=\"a\">GUID "
                              + var17
                              + "</_hid>\n\t\t\t\t</IAssociationEndHandle>\n\t\t\t</_inverse>\n"
                              + a("_linkType", "Assoc")
                              + a("_navigability", var18 ? "Navigable" : "NonNavigable")
                              + "\t\t</IAssociationEnd>\n"
                        );
                        if (var11 == 0 || !var15.equals(var7.el.getAttribute("type"))) {
                           this.stat("extrémités d'association");
                        }
                     }
                  }
               }
            }
         }
      }
   }

   boolean isNavigable(sixtm.Model.Rel var1, String var2) {
      sixtm.Model.El var3 = this.m.byId.get(var1.id);
      if (var3 == null) {
         return true;
      } else {
         boolean var4 = false;

         for (String var6 : sixtm.Model.attrList(var3.el, "navigableOwnedEnd")) {
            var4 = true;
            if (var6.equals(var2)) {
               return true;
            }
         }

         sixtm.Model.El var7 = this.m.byId.get(var2);
         return var7 != null && !var7.el.getParentNode().equals(var3.el) ? true : !var4;
      }
   }

   static String file(String var0) {
      return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<RhapsodyArchive>\n\t<MagicNumber></MagicNumber>\n\t<CODE-PAGE>1252</CODE-PAGE>\n\t<version>110.0</version>\n\t<lang>C++</lang>\n\t<BuildNo>202406120938</BuildNo>\n\t<RMMMinimumClientVersion>100.0</RMMMinimumClientVersion>\n\t\n\t<RHAPSODY-MODEL>\n"
         + var0
         + "\t\t\n\t</RHAPSODY-MODEL>\n\t<OslcLinks type=\"c\">\n\t\t<IRPYRawContainer type=\"e\">\n\t\t</IRPYRawContainer>\n\t</OslcLinks>\n\n<INCLUDES-RHAPSODY-INDEX>false</INCLUDES-RHAPSODY-INDEX>\n</RhapsodyArchive>\n";
   }

   byte[] build() throws IOException {
      this.root = new sixtm.RhpExport.Unit();
      this.root.cid = this.m.modelEl.getAttribute("xmi:id");
      this.root.name = "";
      this.root.folder = "";
      this.root.file = "";
      this.collectUnits(this.m.modelEl, this.root);
      this.folders(this.root, "");
      this.index(this.m.modelEl, this.root, null);
      boolean var1 = false;

      for (String var3 : this.unitOf.keySet()) {
         if (this.unitOf.get(var3) == this.root && !"ISubsystem".equals(this.m2.get(var3))) {
            var1 = true;
         }
      }

      sixtm.RhpExport.Unit var21 = null;
      if (var1) {
         var21 = new sixtm.RhpExport.Unit();
         var21.cid = this.root.cid + "_racine";
         var21.guid = this.ng();
         var21.name = "Model";
         var21.file = "Model";
         var21.folder = "";
         var21.parent = this.root;
         this.root.kids.add(0, var21);

         for (Entry var4 : this.unitOf.entrySet()) {
            if (var4.getValue() == this.root) {
               var4.setValue(var21);
            }
         }
      }

      this.prepassRelations();
      HashMap var23 = new HashMap();

      for (Element var5 : this.allPackages(this.m.modelEl)) {
         var23.put(var5.getAttribute("xmi:id"), var5);
      }

      ArrayList var25 = new ArrayList();
      this.walk(this.root, var25);

      for (sixtm.RhpExport.Unit var6 : (Iterable<sixtm.RhpExport.Unit>)(Iterable)(var25)) {
         this.emitUnit(var6, var6 == var21 ? this.m.modelEl : (Element)var23.get(var6.cid));
      }

      String var27 = safe(this.name);
      LinkedHashMap var28 = new LinkedHashMap();

      for (sixtm.RhpExport.Unit var8 : (Iterable<sixtm.RhpExport.Unit>)(Iterable)(var25)) {
         var28.put(var27 + "_rpy/" + var8.path(), file(String.join("", var8.objs)));
      }

      String var29 = this.ng();
      String var30 = this.ng();
      String var9 = this.ng();
      String var10 = this.ng();
      var28.put(
         var27 + "_rpy/DefaultComponent.cmpx",
         file(
            this.head("IComponent", var29, "DefaultComponent", "139264")
               + a("m_buildType", "Executable")
               + "\t\t\t<m_configActive type=\"r\">\n\t\t\t\t<ICodeGenConfigInfoHandle type=\"e\">\n\t\t\t\t\t<_hm2Class type=\"a\">ICodeGenConfigInfo</_hm2Class>\n\t\t\t\t\t<_hid type=\"a\">GUID "
               + var30
               + "</_hid>\n\t\t\t\t</ICodeGenConfigInfoHandle>\n\t\t\t</m_configActive>\n"
               + a("weakCGTime", this.now)
               + a("strongCGTime", this.now)
               + "\t\t\t<AggregatesList type=\"e\">\n\t\t\t\t<value>GUID "
               + var9
               + "</value>\n\t\t\t\t<value>GUID "
               + var30
               + "</value>\n\t\t\t</AggregatesList>\n\t\t</IComponent>\n"
               + this.head("IFolder", var9, "Files", "73728")
               + "\t\t</IFolder>\n"
               + this.head("ICodeGenConfigInfo", var30, "DefaultConfig", "8192")
               + a("_scopeType", "Explicit")
               + a("_instrumentation", "None")
               + a("_timeModel", "RealTime")
               + a("_statechartImplementation", "Flat")
               + a("weakCGTime", this.now)
               + a("strongCGTime", this.now)
               + "\t\t\t<AggregatesList type=\"e\">\n\t\t\t\t<value>GUID "
               + var10
               + "</value>\n\t\t\t</AggregatesList>\n\t\t</ICodeGenConfigInfo>\n"
               + this.head("IFolder", var10, "DefaultConfig", "8192")
               + "\t\t</IFolder>\n"
         )
      );
      String var11 = this.ng();
      StringBuilder var12 = new StringBuilder(this.head("IProject", var11, this.name, "8192"));
      sixtm.RhpExport.Unit var13 = this.root.kids.isEmpty() ? null : this.root.kids.get(0);
      if (var13 != null) {
         var12.append(
               "\t\t\t<_defaultSubsystem type=\"r\">\n\t\t\t\t<ISubsystemHandle type=\"e\">\n\t\t\t\t\t<_hm2Class type=\"a\">ISubsystem</_hm2Class>\n\t\t\t\t\t<_hname type=\"a\">"
            )
            .append(x(var13.name))
            .append("</_hname>\n\t\t\t\t\t<_hid type=\"a\">GUID ")
            .append(var13.guid)
            .append("</_hid>\n\t\t\t\t</ISubsystemHandle>\n\t\t\t</_defaultSubsystem>\n");
      }

      var12.append(
            "\t\t\t<_component type=\"r\">\n\t\t\t\t<IHandle type=\"e\">\n\t\t\t\t\t<_hm2Class type=\"a\">IComponent</_hm2Class>\n\t\t\t\t\t<_hname type=\"a\">DefaultComponent</_hname>\n\t\t\t\t\t<_hid type=\"a\">GUID "
         )
         .append(var29)
         .append("</_hid>\n\t\t\t\t</IHandle>\n\t\t\t</_component>\n");
      var12.append("\t\t\t<Multiplicities type=\"c\">\n\t\t\t\t<IRPYRawContainer type=\"e\">\n");

      for (String var17 : new String[]{"1", "*", "0,1", "1..*"}) {
         var12.append("\t\t\t\t\t<IMultiplicityItem type=\"e\">\n\t\t\t\t\t\t<_name type=\"a\">")
            .append(var17)
            .append("</_name>\n\t\t\t\t\t\t<_count type=\"a\">-1</_count>\n\t\t\t\t\t</IMultiplicityItem>\n");
      }

      var12.append("\t\t\t\t</IRPYRawContainer>\n\t\t\t</Multiplicities>\n").append(a("_isImportedFromDM", "0"));

      for (String var41 : new String[]{"Diagrams", "MSCS", "Components", "mapOslcAddedCollections", "mapAssociationsToRemove"}) {
         var12.append("\t\t\t<")
            .append(var41)
            .append(" type=\"c\">\n\t\t\t\t<IRPYRawContainer type=\"e\">\n\t\t\t\t</IRPYRawContainer>\n\t\t\t</")
            .append(var41)
            .append(">\n");
      }

      var12.append("\t\t\t<AggregatesList type=\"e\">\n\t\t\t\t<value>GUID ").append("d9689b73-885e-44c4-896b-de43defa0a33").append("</value>\n");

      for (sixtm.RhpExport.Unit var36 : this.root.kids) {
         var12.append("\t\t\t\t<value>GUID ").append(var36.guid).append("</value>\n");
      }

      var12.append("\t\t\t\t<value>GUID ").append(var29).append("</value>\n\t\t\t</AggregatesList>\n\t\t</IProject>\n");
      var12.append("\t\t<IProfile type=\"e\">\n")
         .append(a("fileName", "SysML"))
         .append(a("_persistAs", "$OMROOT/Profiles/SysML/SysMLProfile_rpy/"))
         .append(a("_id", "GUID d9689b73-885e-44c4-896b-de43defa0a33"))
         .append(a("_partOfTheModelKind", "referenceunit"))
         .append("\t\t</IProfile>\n");

      for (sixtm.RhpExport.Unit var37 : this.root.kids) {
         var12.append("\t\t<ISubsystem type=\"e\">\n")
            .append(a("fileName", var37.file))
            .append(!var37.kids.isEmpty() ? a("_persistAs", var37.file) : "")
            .append(a("_id", "GUID " + var37.guid))
            .append("\t\t</ISubsystem>\n");
      }

      var12.append("\t\t<IComponent type=\"e\">\n").append(a("fileName", "DefaultComponent")).append(a("_id", "GUID " + var29)).append("\t\t</IComponent>\n");
      LinkedHashMap var34 = new LinkedHashMap();
      var34.put(var27 + ".rpyx", file(var12.toString()));
      var34.putAll(var28);
      ByteArrayOutputStream var38 = new ByteArrayOutputStream();

      try (ZipOutputStream var40 = new ZipOutputStream(var38)) {
         for (Entry var18 : (Iterable<Entry>)(Iterable)(var34.entrySet())) {
            var40.putNextEntry(new ZipEntry((String)var18.getKey()));
            var40.write(((String)var18.getValue()).getBytes(StandardCharsets.UTF_8));
            var40.closeEntry();
         }
      }

      return var38.toByteArray();
   }

   void walk(sixtm.RhpExport.Unit var1, List<sixtm.RhpExport.Unit> var2) {
      for (sixtm.RhpExport.Unit var4 : var1.kids) {
         var2.add(var4);
         this.walk(var4, var2);
      }
   }

   List<Element> allPackages(Element var1) {
      ArrayList var2 = new ArrayList();

      for (Element var4 : sixtm.Model.children(var1)) {
         if (var4.getTagName().equals("packagedElement") && isPkg(var4)) {
            var2.add(var4);
            var2.addAll(this.allPackages(var4));
         }
      }

      return var2;
   }

   String report() {
      ArrayList var1 = new ArrayList();
      this.stats.forEach((var1x, var2) -> var1.add(var2 + " " + var1x));
      return String.join(", ", var1);
   }

   static {
      ST.put("Block", new String[]{"SysML::Blocks", "$OMROOT\\Profiles\\SysML\\SysMLProfile_rpy\\SysML.sbs", "f685432f-691e-4ff1-be70-4d09d19457e1"});
      ST.put(
         "interfaceBlock",
         new String[]{"SysML::PortsAndFlows", "$OMROOT\\Profiles\\SysML\\SysMLProfile_rpy\\SysML.sbs", "b2944aa1-daf4-4596-9707-d7ae5b2f2976"}
      );
      ST.put("proxyPort", new String[]{"SysML::PortsAndFlows", "$OMROOT\\Profiles\\SysML\\SysMLProfile_rpy\\SysML.sbs", "b04e5e63-f5d7-4e3d-8000-2e07f5be4e8a"});
      ST.put("ValueProperty", new String[]{"SysML::Blocks", "$OMROOT\\Profiles\\SysML\\SysMLProfile_rpy\\SysML.sbs", "04164f8c-01a3-4eab-b4a4-c37aae7a46e9"});
      ST.put("refine", new String[]{"SysML::ModelElements", "$OMROOT\\Profiles\\SysML\\SysMLProfile_rpy\\SysML.sbs", "daa19553-3ef8-4893-93f5-79989a9c6916"});
      ST.put("allocate", new String[]{"SysML::Allocation", "$OMROOT\\Profiles\\SysML\\SysMLProfile_rpy\\SysML.sbs", "71e4a680-c847-499c-8160-bc05f6a1f2eb"});
      ST.put("connector", new String[]{"SysML::Blocks", "$OMROOT\\Profiles\\SysML\\SysMLProfile_rpy\\SysML.sbs", "af0f57c0-ca41-456e-87cc-be8bf10a1c55"});
      ST.put("satisfy", new String[]{"PredefinedTypes", null, "69acc50f-e21e-4b4a-a51e-863efe75ce18"});
      ST.put("trace", new String[]{"PredefinedTypes", null, "eba444ab-8581-4b96-9d6b-f99c142d15a9"});
      ST.put("deriveReqt", new String[]{"SysML::Requirements", "$OMROOT\\Profiles\\SysML\\SysMLProfile_rpy\\SysML.sbs", null});
      ST.put("verify", new String[]{"PredefinedTypes", null, null});
      ST.put("copy", new String[]{"SysML::Requirements", "$OMROOT\\Profiles\\SysML\\SysMLProfile_rpy\\SysML.sbs", null});
   }

   final class Unit {
      String cid;
      String guid;
      String name;
      String file;
      String folder;
      sixtm.RhpExport.Unit parent;
      final List<sixtm.RhpExport.Unit> kids = new ArrayList<>();
      final List<String> objs = new ArrayList<>();
      String topLevel;

      String path() {
         return (this.folder.isEmpty() ? "" : this.folder + "/") + this.file + ".sbsx";
      }

      String sub() {
         ArrayList var1 = new ArrayList();

         for (sixtm.RhpExport.Unit var2 = this; var2 != null && var2 != RhpExport.this.root; var2 = var2.parent) {
            var1.add(0, var2.name);
         }

         return String.join("::", var1);
      }
   }
}
