package sixtm;

import java.util.Map.Entry;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import sixtm.RhpConvert;
import sixtm.RhpReader;

final class RhpDiagrams {
    static final String FEAT = "com.nomagic.magicdraw.plugins.impl.sysml#SysML;MD_customization_for_SysML.mdzip;UML_Standard_Profile.mdzip";
    static final Map<String, String[]> TYPES = Map.of("ucd", new String[]{"SysML Use Case Diagram", "Use Case Diagram"}, "bdd", new String[]{"SysML Block Definition Diagram", "Class Diagram"}, "stm", new String[]{"SysML State Machine Diagram", "State Machine Diagram"}, "sd", new String[]{"SysML Sequence Diagram", "Sequence Diagram"});
    static final Set<String> DIAG = Set.of("IUCDiagram", "IDiagram", "IObjectModelDiagram", "IStructureDiagram", "IMSC", "IStateChartDiagram", "IActivityDiagram", "ICollaborationDiagram", "IComponentDiagram", "IDeploymentDiagram");
    final RhpConvert C;
    final RhpReader P;
    final Random rnd = new Random();
    int vn;
    final List<String> used = new ArrayList<String>();
    static final Map<String, String> SHAPE_OF = Map.of("uml:Actor", "Actor", "uml:UseCase", "UseCase", "uml:Class", "Class", "uml:Package", "Package", "uml:Signal", "Class");
    static final Set<String> LINKS = Set.of("CGIAssociationEnd", "CGIInheritance", "CGIDependency", "CGIGeneralization");

    RhpDiagrams(RhpConvert rhpConvert) {
        this.C = rhpConvert;
        this.P = rhpConvert.P;
    }

    static double[] nums(String string) {
        if (string == null) {
            return new double[0];
        }
        String[] stringArray = string.replace(',', ' ').trim().split("\\s+");
        ArrayList<Double> arrayList = new ArrayList<Double>();
        for (String string2 : stringArray) {
            try {
                arrayList.add(Double.parseDouble(string2));
            }
            catch (NumberFormatException numberFormatException) {
                // empty catch block
            }
        }
        double[] dArray = new double[arrayList.size()];
        int n = 0;
        while (n < dArray.length) {
            dArray[n] = (Double)arrayList.get(n);
            ++n;
        }
        return dArray;
    }

    static double[] tr(RhpReader.RObj rObj) {
        double[] dArray;
        double[] dArray2 = RhpDiagrams.nums(rObj.str("m_transform"));
        if (dArray2.length == 6) {
            dArray = dArray2;
            return dArray;
        }
        double[] dArray3 = new double[6];
        dArray3[0] = 1.0;
        dArray3[1] = 0.0;
        dArray3[2] = 0.0;
        dArray3[3] = 1.0;
        dArray3[4] = 0.0;
        dArray = dArray3;
        dArray3[5] = 0.0;
        return dArray;
    }

    static double[] ap(double[] dArray, double d, double d2) {
        return new double[]{dArray[0] * d + dArray[2] * d2 + dArray[4], dArray[1] * d + dArray[3] * d2 + dArray[5]};
    }

    static double[] bbox(RhpReader.RObj rObj) {
        double[] dArray = RhpDiagrams.nums(rObj.str("m_polygon"));
        if (dArray.length == 0 || dArray[0] < 2.0) {
            dArray = RhpDiagrams.nums(rObj.str("m_position"));
            if (dArray.length == 0) return null;
            if (dArray[0] < 2.0) {
                return null;
            }
        }
        int n = (int)dArray[0];
        double[] dArray2 = RhpDiagrams.tr(rObj);
        double d = 1.0E18;
        double d2 = 1.0E18;
        double d3 = -1.0E18;
        double d4 = -1.0E18;
        for (int i = 0; i < n && 2 + 2 * i < dArray.length; ++i) {
            double[] dArray3 = RhpDiagrams.ap(dArray2, dArray[1 + 2 * i], dArray[2 + 2 * i]);
            d = Math.min(d, dArray3[0]);
            d2 = Math.min(d2, dArray3[1]);
            d3 = Math.max(d3, dArray3[0]);
            d4 = Math.max(d4, dArray3[1]);
        }
        if (!(d3 - d < 1.0) || !(d4 - d2 < 1.0)) return new double[]{d, d2, d3 - d, d4 - d2};
        return null;
    }

    static double[] port(RhpReader.RObj rObj, String string) {
        double[] dArray = RhpDiagrams.nums(string);
        if (dArray.length < 2) return null;
        if (rObj != null) return RhpDiagrams.ap(RhpDiagrams.tr(rObj), dArray[0], dArray[1]);
        return null;
    }

    RhpReader.RObj chartOf(RhpReader.RObj rObj) {
        RhpReader.RObj rObj2;
        for (RhpReader.RObj object2 : rObj.kids) {
            if (!object2.cls.startsWith("CGI") || !object2.cls.endsWith("Chart")) continue;
            return object2;
        }
        List<Object> list = rObj.list("_graphicChart");
        if (!list.isEmpty() && list.get(0) instanceof RhpReader.RObj) {
            return (RhpReader.RObj)list.get(0);
        }
        Iterator<RhpReader.RObj> iterator = this.P.objs.iterator();
        do {
            if (!iterator.hasNext()) return null;
            rObj2 = iterator.next();
        } while (!rObj2.cls.startsWith("CGI") || !rObj2.cls.endsWith("Chart") || this.P.resolve(rObj2.get("m_pModelObject")) != rObj);
        return rObj2;
    }

   List<sixtm.RhpReader.RObj> elements(sixtm.RhpReader.RObj var1) {
      ArrayList<RhpReader.RObj> var2 = new ArrayList<>();
      if (var1 == null) {
         return var2;
      } else {
         for (Object var4 : var1.list("elementList")) {
            if (var4 instanceof sixtm.RhpReader.RObj) {
               var2.add((sixtm.RhpReader.RObj)var4);
            }
         }

         if (var2.isEmpty()) {
            for (sixtm.RhpReader.RObj var13 : var1.kids) {
               if (var13.cls.startsWith("CGI")) {
                  var2.add(var13);
               }
            }
         }

         HashSet var12 = new HashSet();

         for (sixtm.RhpReader.RObj var5 : var2) {
            var12.add(var5.id);
         }

         ArrayList<RhpReader.RObj> var15 = new ArrayList<>();

         for (sixtm.RhpReader.RObj var6 : this.P.objs) {
            if (var6.cls.startsWith("CGI") && Objects.equals(var6.file, var1.file) && var6 != var1) {
               var15.add(var6);
            }
         }

         boolean var17 = true;

         while (var17) {
            var17 = false;

            for (sixtm.RhpReader.RObj var7 : var15) {
               if (var7.id != null && !var12.contains(var7.id)) {
                  String var8 = sixtm.RhpReader.guid(var7.str("m_pParent"));
                  String var9 = sixtm.RhpReader.guid(var7.str("m_pSource"));
                  String var10 = sixtm.RhpReader.guid(var7.str("m_pTarget"));
                  if (!var8.isEmpty() && var12.contains(var8) || !var9.isEmpty() && var12.contains(var9) && (var10.isEmpty() || var12.contains(var10))) {
                     var12.add(var7.id);
                     var2.add(var7);
                     var17 = true;
                  }
               }
            }
         }

         return var2;
      }
   }

    String vid() {
        return String.format("_rhpv_%010x_%d", this.rnd.nextLong() & 0xFFFFFFFFFFL, ++this.vn);
    }

    void use(String string) {
        if (string == null) return;
        if (this.used.contains(string)) return;
        this.used.add(string);
    }

    static String geo(double d, double d2, double d3, double d4) {
        return Math.round(d) + ", " + Math.round(d2) + ", " + Math.round(Math.max(d3, 1.0)) + ", " + Math.round(Math.max(d4, 1.0));
    }

    static String pgeo(List<double[]> list) {
        StringBuilder stringBuilder = new StringBuilder();
        Iterator<double[]> iterator = list.iterator();
        while (iterator.hasNext()) {
            double[] dArray = iterator.next();
            stringBuilder.append(Math.round(dArray[0])).append(", ").append(Math.round(dArray[1])).append("; ");
        }
        return stringBuilder.toString();
    }

    String[] shape(String string, String string2, double[] dArray, String string3) {
        String string4 = this.vid();
        this.use(string2);
        return new String[]{string4, "<mdElement elementClass='" + string + "' xmi:id='" + string4 + "'>\n\t<elementID xmi:idref='" + string2 + "'/>\n\t<geometry>" + RhpDiagrams.geo(dArray[0], dArray[1], dArray[2], dArray[3]) + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n" + (String)(string3 == null || string3.isEmpty() ? "\t<mdOwnedViews/>\n" : "\t<mdOwnedViews>" + string3 + "</mdOwnedViews>\n") + "</mdElement>"};
    }

    String[] label(String string, String string2, double d, double d2) {
        String string3 = this.vid();
        double d3 = Math.max(20, string2.length() * 6);
        return new String[]{string3, "<mdElement elementClass='" + string + "' xmi:id='" + string3 + "'>\n\t<geometry>" + RhpDiagrams.geo(d, d2, d3, 12.0) + "</geometry>\n\t<mdOwnedViews/>\n\t<text>" + RhpConvert.esc(string2) + "</text>\n</mdElement>"};
    }

    String[] path(String string, String string2, String string3, String string4, List<double[]> list, String string5) {
        String string6 = this.vid();
        this.use(string2);
        return new String[]{string6, "<mdElement elementClass='" + string + "' xmi:id='" + string6 + "'>\n\t<elementID xmi:idref='" + string2 + "'/>\n\t<linkFirstEndID xmi:idref='" + string3 + "'/>\n\t<linkSecondEndID xmi:idref='" + string4 + "'/>\n\t<geometry>" + RhpDiagrams.pgeo(list) + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n" + string5 + "</mdElement>"};
    }

    static String ind(String string, String string2) {
        return string.replace("\n", "\n" + string2);
    }

    static double[] clip(double[] dArray, double d, double d2) {
        double d3 = dArray[0] + dArray[2] / 2.0;
        double d4 = dArray[1] + dArray[3] / 2.0;
        double d5 = d - d3;
        double d6 = d2 - d4;
        if (d5 == 0.0 && d6 == 0.0) {
            return new double[]{d3, d4};
        }
        double d7 = 1.0E18;
        if (d5 != 0.0) {
            d7 = Math.min(d7, dArray[2] / 2.0 / Math.abs(d5));
        }
        if (d6 == 0.0) return new double[]{d3 + d5 * d7, d4 + d6 * d7};
        d7 = Math.min(d7, dArray[3] / 2.0 / Math.abs(d6));
        return new double[]{d3 + d5 * d7, d4 + d6 * d7};
    }

    static boolean inside(double[] dArray, double[] dArray2, double d) {
        if (dArray2 == null) return false;
        if (!(dArray[0] - d <= dArray2[0])) return false;
        if (!(dArray2[0] <= dArray[0] + dArray[2] + d)) return false;
        if (!(dArray[1] - d <= dArray2[1])) return false;
        if (!(dArray2[1] <= dArray[1] + dArray[3] + d)) return false;
        return true;
    }

    static List<double[]> linkPts(double[] dArray, double[] dArray2, double[] dArray3, double[] dArray4) {
        double[] dArray5 = RhpDiagrams.inside(dArray2, dArray4, 6.0) ? dArray4 : RhpDiagrams.clip(dArray2, dArray[0] + dArray[2] / 2.0, dArray[1] + dArray[3] / 2.0);
        double[] dArray6 = RhpDiagrams.inside(dArray, dArray3, 6.0) ? dArray3 : RhpDiagrams.clip(dArray, dArray2[0] + dArray2[2] / 2.0, dArray2[1] + dArray2[3] / 2.0);
        return new ArrayList<double[]>(List.of(dArray5, dArray6));
    }

    static List<double[]> withBends(List<double[]> list, RhpReader.RObj rObj, double d, double d2) {
        double[] dArray = RhpDiagrams.nums(rObj.str("m_arrow"));
        if (dArray.length < 3) return list;
        if (list.size() != 2) {
            return list;
        }
        int n = (int)dArray[0];
        ArrayList<double[]> arrayList = new ArrayList<double[]>();
        for (int i = 0; i < n && 2 + 2 * i < dArray.length; ++i) {
            arrayList.add(new double[]{dArray[1 + 2 * i] + d, dArray[2 + 2 * i] + d2});
        }
        Collections.reverse(arrayList);
        ArrayList<double[]> arrayList2 = new ArrayList<double[]>();
        arrayList2.add(list.get(0));
        arrayList2.addAll(arrayList);
        arrayList2.add(list.get(1));
        return arrayList2;
    }

    static double[] shift(double[] dArray, double d, double d2) {
        if (dArray == null) {
            return null;
        }
        double[] dArray2 = new double[2];
        dArray2[0] = dArray[0] + d;
        double[] dArray3 = dArray2;
        dArray2[1] = dArray[1] + d2;
        return dArray3;
    }

    String cam(RhpReader.RObj rObj) {
        return this.C.mid(rObj);
    }

    RhpReader.RObj model(RhpReader.RObj rObj) {
        return this.P.resolve(rObj.get("m_pModelObject"));
    }

   List<String> classDiagram(List<sixtm.RhpReader.RObj> var1) {
      ArrayList<Object[]> var2 = new ArrayList<>();

      for (sixtm.RhpReader.RObj var4 : var1) {
         sixtm.RhpReader.RObj var5 = this.model(var4);
         String var6 = this.cam(var5);
         if (var6 != null
            && !LINKS.contains(var4.cls)
            && !var4.cls.equals("CGIDiagramFrame")
            && !var4.cls.equals("CGIAnchor")
            && (!var4.cls.equals("CGIClass") || !var5.name().equals("TopLevel"))) {
            double[] var7 = bbox(var4);
            if (var7 != null) {
               String var8 = SHAPE_OF.get(this.C.el.get(var6).type());
               if (var8 != null) {
                  var2.add(new Object[]{var4, var6, var8, var7});
               }
            }
         }
      }

      double[] var25 = normalize(var2.stream().map(var0 -> (double[])var0[3]).toList(), 30.0, 60.0);
      ArrayList<String> var26 = new ArrayList<>();
      HashMap var27 = new HashMap();

      for (Object[] var30 : (Iterable<Object[]>)(Iterable)(var2)) {
         double[] var32 = (double[])var30[3];
         var32[0] += var25[0];
         var32[1] += var25[1];
         if (var30[2].equals("Actor")) {
            var32[2] = Math.max(var32[2], 40.0);
            var32[3] = Math.max(var32[3], 60.0);
         }

         String[] var9 = this.shape((String)var30[2], (String)var30[1], var32, null);
         var26.add(var9[1]);
         var27.put(((sixtm.RhpReader.RObj)var30[0]).id, new Object[]{var9[0], var32, var30[0]});
      }

      for (sixtm.RhpReader.RObj var31 : var1) {
         if (LINKS.contains(var31.cls)) {
            Object[] var33 = (Object[])var27.get(sixtm.RhpReader.guid(var31.str("m_pSource")));
            Object[] var34 = (Object[])var27.get(sixtm.RhpReader.guid(var31.str("m_pTarget")));
            if (var33 != null && var34 != null) {
               sixtm.RhpReader.RObj var10 = this.model(var31);
               double[] var11 = shift(port((sixtm.RhpReader.RObj)var33[2], var31.str("m_SourcePort")), var25[0], var25[1]);
               double[] var12 = shift(port((sixtm.RhpReader.RObj)var34[2], var31.str("m_TargetPort")), var25[0], var25[1]);
               List var13 = withBends(linkPts((double[])var33[1], (double[])var34[1], var11, var12), var31, var25[0], var25[1]);
               String var14 = "\t<compartment compartmentID='CONVEYED_INFORMATION_A' isContentLocked='true'/>\n\t<compartment compartmentID='CONVEYED_INFORMATION_B' isContentLocked='true'/>\n";
               if (var31.cls.equals("CGIAssociationEnd")) {
                  String var35 = this.cam(var10);
                  String var36 = var35 == null ? null : this.C.endAssoc.get(var35);
                  if (var36 != null) {
                     sixtm.RhpConvert.E var37 = this.C.el.get(var36);
                     ArrayList var40 = new ArrayList();

                     for (sixtm.RhpConvert.E var44 : var37.kids) {
                        if (var44.tag.equals("memberEnd")) {
                           var40.add(var44.a.get("xmi:idref"));
                        }
                     }

                     String var43 = this.cam(this.model((sixtm.RhpReader.RObj)var34[2]));
                     String var45 = (String)var40.get(0);

                     for (String var22 : (Iterable<String>)(Iterable)(var40)) {
                        sixtm.RhpConvert.E var50 = this.C.el.get(var22);
                        if (var50 != null && Objects.equals(var50.a.get("type"), var43)) {
                           var45 = var22;
                           break;
                        }
                     }

                     String var47 = (String)var40.get(var40.size() - 1);

                     for (String var51 : (Iterable<String>)(Iterable)(var40)) {
                        if (!var51.equals(var45)) {
                           var47 = var51;
                           break;
                        }
                     }

                     String var49 = this.vid();
                     String var52 = this.vid();
                     this.use(var45);
                     this.use(var47);
                     String var24 = var14
                        + "\t<nameVisible xmi:value='true'/>\n\t<mdOwnedViews>\n\t\t<mdElement elementClass='Role' xmi:id='"
                        + var49
                        + "'>\n\t\t\t<elementID xmi:idref='"
                        + var45
                        + "'/>\n\t\t\t<geometry>"
                        + geo(((double[])var13.get(0))[0] - 5.0, ((double[])var13.get(0))[1] - 5.0, 10.0, 10.0)
                        + "</geometry>\n\t\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t\t<mdOwnedViews/>\n\t\t</mdElement>\n\t\t<mdElement elementClass='Role' xmi:id='"
                        + var52
                        + "'>\n\t\t\t<elementID xmi:idref='"
                        + var47
                        + "'/>\n\t\t\t<geometry>"
                        + geo(((double[])var13.get(var13.size() - 1))[0] - 5.0, ((double[])var13.get(var13.size() - 1))[1] - 5.0, 10.0, 10.0)
                        + "</geometry>\n\t\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t\t<mdOwnedViews/>\n\t\t</mdElement>\n\t</mdOwnedViews>\n\t<associationFirstEndID xmi:idref='"
                        + var49
                        + "'/>\n\t<associationSecondEndID xmi:idref='"
                        + var52
                        + "'/>\n";
                     var26.add(this.path("Association", var36, (String)var34[0], (String)var33[0], var13, var24)[1]);
                  }
               } else {
                  String var15 = this.cam(var10);
                  if (var15 != null) {
                     String var16 = "uml:Generalization".equals(this.C.el.get(var15).type()) ? "Generalization" : "Dependency";
                     String var17 = null;
                     if (var16.equals("Dependency")) {
                        for (String var19 : this.C.apps) {
                           Matcher var20 = Pattern.compile("<sysml:(\\w+) [^>]*base_Abstraction='" + Pattern.quote(var15) + "'").matcher(var19);
                           if (var20.find()) {
                              var17 = stereo(var20.group(1));
                           }
                        }
                     }

                     String var38 = var14 + "\t<nameVisible xmi:value='true'/>\n";
                     if (var17 != null) {
                        double var41 = (((double[])var13.get(0))[0] + ((double[])var13.get(var13.size() - 1))[0]) / 2.0;
                        double var21 = (((double[])var13.get(0))[1] + ((double[])var13.get(var13.size() - 1))[1]) / 2.0;
                        String[] var23 = this.label("TextBoxWithIcon", "«" + var17 + "»", var41 + 4.0, var21 - 6.0);
                        var38 = var38
                           + "\t<mdOwnedViews>\n\t\t"
                           + ind(var23[1], "\t\t")
                           + "\n\t</mdOwnedViews>\n\t<linkStereotypeID xmi:idref='"
                           + var23[0]
                           + "'/>\n";
                     } else {
                        var38 = var38 + "\t<mdOwnedViews/>\n";
                     }

                     var26.add(this.path(var16, var15, (String)var34[0], (String)var33[0], var13, var38)[1]);
                  }
               }
            }
         }
      }

      return var26;
   }

    static String stereo(String string) {
        switch (string) {
            case "DeriveReqt": {
                return "deriveReqt";
            }
            case "Satisfy": {
                return "satisfy";
            }
            case "Refine": {
                return "refine";
            }
            case "Verify": {
                return "verify";
            }
            case "Trace": {
                return "trace";
            }
            case "Copy": {
                return "copy";
            }
            case "Allocate": {
                return "allocate";
            }
        }
        String string2 = string;
        return string2;
    }

    static double[] normalize(List<double[]> list, double d, double d2) {
        if (list.isEmpty()) {
            return new double[]{0.0, 0.0};
        }
        double d3 = 1.0E18;
        double d4 = 1.0E18;
        Iterator<double[]> iterator = list.iterator();
        while (iterator.hasNext()) {
            double[] dArray = iterator.next();
            d3 = Math.min(d3, dArray[0]);
            d4 = Math.min(d4, dArray[1]);
        }
        return new double[]{d - d3, d2 - d4};
    }

    /*
     * Unable to fully structure code
     */
   String transitionText(String var1) {
      sixtm.RhpConvert.E var2 = this.C.el.get(var1);
      if (var2 == null) {
         return "";
      } else {
         String var3 = "";
         String var4 = "";
         String var5 = "";

         for (sixtm.RhpConvert.E var7 : var2.kids) {
            if (var7.tag.equals("trigger")) {
               sixtm.RhpConvert.E var13 = this.C.el.get(var7.a.get("event"));
               if (var13 != null && var13.a.get("name") != null) {
                  var3 = var13.a.get("name");
               }
            } else if (!var7.tag.equals("ownedRule")) {
               if (var7.tag.equals("effect")) {
                  for (sixtm.RhpConvert.E var14 : var7.kids) {
                     if (var14.tag.equals("body")) {
                        var5 = (var14.text == null ? "" : var14.text).replace('\n', ' ').strip();
                     }
                  }
               }
            } else {
               for (sixtm.RhpConvert.E var9 : var7.kids) {
                  for (sixtm.RhpConvert.E var11 : var9.kids) {
                     if (var11.tag.equals("body")) {
                        var4 = var11.text == null ? "" : var11.text;
                     }
                  }
               }
            }
         }

         return (var3 + (var4.isEmpty() ? "" : " [" + var4 + "]") + (var5.isEmpty() ? "" : " / " + var5)).strip();
      }
   }

   List<String> stmDiagram(List<sixtm.RhpReader.RObj> var1) {
      ArrayList<Object[]> var2 = new ArrayList<>();
      HashMap<String, RhpReader.RObj> var3 = new HashMap<>();

      for (sixtm.RhpReader.RObj var5 : var1) {
         var3.put(var5.id, var5);
      }

      for (sixtm.RhpReader.RObj var33 : var1) {
         if (Set.of("CGIState", "CGIConnector", "CGIActionState").contains(var33.cls)) {
            sixtm.RhpReader.RObj var6 = this.model(var33);
            double[] var7 = bbox(var33);
            if (var6 != null && var7 != null && (!var6.cls.equals("IState") || !sixtm.RhpReader.guid(var6.str("_parent")).isEmpty())) {
               String var8 = this.cam(var6);
               if (var8 != null) {
                  var2.add(new Object[]{var33, var6, var8, var7});
               }
            }
         }
      }

      double[] var32 = normalize(var2.stream().map(var0 -> (double[])var0[3]).toList(), 40.0, 70.0);

      for (Object[] var36 : (Iterable<Object[]>)(Iterable)(var2)) {
         double[] var39 = (double[])var36[3];
         var39[0] += var32[0];
         var39[1] += var32[1];
      }

      HashMap<String, Object> var35 = new HashMap<>();

      for (Object[] var40 : (Iterable<Object[]>)(Iterable)(var2)) {
         var35.put(((sixtm.RhpReader.RObj)var40[1]).id, var40);
      }

      HashMap<String, List<Object[]>> var38 = new HashMap<>();

      for (Object[] var43 : (Iterable<Object[]>)(Iterable)(var2)) {
         String var9 = sixtm.RhpReader.guid(((sixtm.RhpReader.RObj)var43[1]).str("_parent"));
         var38.computeIfAbsent(var35.containsKey(var9) ? var9 : "", var0 -> new ArrayList<>()).add(var43);
      }

      HashMap var42 = new HashMap();
      ArrayList var44 = new ArrayList();

      for (Object[] var10 : var38.getOrDefault("", List.of())) {
         var44.add(this.renderState(var10, var38, var42));
      }

      for (sixtm.RhpReader.RObj var47 : var1) {
         if (var47.cls.equals("CGITrans")) {
            sixtm.RhpReader.RObj var11 = this.model(var47);
            if (var11 != null) {
               String var12 = this.cam(var11);
               if (var12 != null) {
                  String var13 = sixtm.RhpReader.guid(var11.str("_itsSource"));
                  String var14 = sixtm.RhpReader.guid(var11.str("_itsTarget"));
                  Object[] var15 = (Object[])var42.get(var14);
                  if (var15 != null) {
                     sixtm.RhpReader.RObj var16 = (sixtm.RhpReader.RObj)var3.get(sixtm.RhpReader.guid(var47.str("m_pSource")));
                     sixtm.RhpReader.RObj var17 = (sixtm.RhpReader.RObj)var3.get(sixtm.RhpReader.guid(var47.str("m_pTarget")));
                     double[] var18 = shift(port(var17, var47.str("m_TargetPort")), var32[0], var32[1]);
                     double[] var19 = (double[])var15[1];
                     Object[] var20;
                     if (var11.cls.equals("IDefaultDrvdTrans")) {
                        String var21 = this.C.initOf.get(var11.id);
                        if (var21 == null) {
                           continue;
                        }

                        double[] var22 = var16 != null ? shift(port(var16, var47.str("m_SourcePort")), var32[0], var32[1]) : null;
                        if (var22 == null) {
                           double[] var23 = nums(var47.str("m_SourcePort"));
                           var22 = var23.length >= 2 && var23[0] > 0.0 && var23[0] < 5000.0 && var23[1] > 0.0 && var23[1] < 5000.0
                              ? new double[]{var23[0], var23[1]}
                              : new double[]{var19[0] - 30.0, var19[1] - 30.0};
                        }

                        double[] var50 = new double[]{var22[0] - 9.0, var22[1] - 9.0, 18.0, 18.0};
                        String[] var24 = this.shape("PseudoState", var21, var50, null);
                        var44.add(var24[1]);
                        var20 = new Object[]{var24[0], var50};
                     } else {
                        var20 = (Object[])var42.get(var13);
                        if (var20 == null) {
                           continue;
                        }
                     }

                     double[] var48 = var16 != null && !var11.cls.equals("IDefaultDrvdTrans")
                        ? shift(port(var16, var47.str("m_SourcePort")), var32[0], var32[1])
                        : null;
                     double[] var51 = (double[])var20[1];
                     List var49;
                     if (var13.equals(var14) && var20 == var15) {
                        var49 = List.of(
                           new double[]{var51[0] + var51[2] * 0.75, var51[1]},
                           new double[]{var51[0] + var51[2] * 0.75, var51[1] - 20.0},
                           new double[]{var51[0] + var51[2] * 0.25, var51[1] - 20.0},
                           new double[]{var51[0] + var51[2] * 0.25, var51[1]}
                        );
                     } else {
                        var49 = withBends(linkPts(var51, var19, var48, var18), var47, var32[0], var32[1]);
                     }

                     String var52 = this.transitionText(var12);
                     String var25 = "\t<nameVisible xmi:value='true'/>\n";
                     if (!var52.isEmpty()) {
                        double var26 = (((double[])var49.get(0))[0] + ((double[])var49.get(var49.size() - 1))[0]) / 2.0;
                        double var28 = (((double[])var49.get(0))[1] + ((double[])var49.get(var49.size() - 1))[1]) / 2.0;
                        String[] var30 = this.label("TextBox", var52, var26 + 4.0, var28 - 14.0);
                        var25 = "\t<linkNameID xmi:idref='"
                           + var30[0]
                           + "'/>\n"
                           + var25
                           + "\t<mdOwnedViews>\n\t\t"
                           + ind(var30[1], "\t\t")
                           + "\n\t</mdOwnedViews>\n";
                     }

                     var44.add(this.path("Transition", var12, (String)var15[0], (String)var20[0], var49, var25)[1]);
                  }
               }
            }
         }
      }

      return var44;
   }

   String renderState(Object[] var1, Map<String, List<Object[]>> var2, Map<String, Object[]> var3) {
      sixtm.RhpReader.RObj var4 = (sixtm.RhpReader.RObj)var1[1];
      String var5 = (String)var1[2];
      double[] var6 = (double[])var1[3];
      String var7 = this.C.el.get(var5).type();
      if ("uml:Pseudostate".equals(var7)) {
         boolean var17 = "choice".equals(this.C.el.get(var5).a.get("kind"));
         double var19 = var6[0] + var6[2] / 2.0;
         double var23 = var6[1] + var6[3] / 2.0;
         double[] var26 = var17 ? new double[]{var19 - 12.0, var23 - 12.0, 24.0, 24.0} : new double[]{var19 - 9.0, var23 - 9.0, 18.0, 18.0};
         String[] var27 = this.shape(var17 ? "Decision" : "PseudoState", var5, var26, null);
         var3.put(var4.id, new Object[]{var27[0], var26});
         return var27[1];
      } else if ("uml:FinalState".equals(var7)) {
         double var16 = var6[0] + var6[2] / 2.0;
         double var21 = var6[1] + var6[3] / 2.0;
         double[] var24 = new double[]{var16 - 11.0, var21 - 11.0, 22.0, 22.0};
         String[] var25 = this.shape("FinalState", var5, var24, null);
         var3.put(var4.id, new Object[]{var25[0], var24});
         return var25[1];
      } else {
         List var8 = var2.getOrDefault(var4.id, List.of());
         if (var8.isEmpty()) {
            String[] var18 = this.shape("State", var5, var6, null);
            var3.put(var4.id, new Object[]{var18[0], var6});
            return var18[1];
         } else {
            ArrayList<String> var9 = new ArrayList<>();

            for (Object[] var11 : (Iterable<Object[]>)(Iterable)(var8)) {
               var9.add(this.renderState(var11, var2, var3));
            }

            List var20 = this.C.regionsOf.getOrDefault(var4.id, List.of());
            String[] var22;
            if (!var20.isEmpty()) {
               String var12 = this.vid();
               this.use((String)var20.get(0));
               StringBuilder var13 = new StringBuilder(
                  "\n\t\t<mdElement elementClass='Region' xmi:id='"
                     + var12
                     + "'>\n\t\t\t<elementID xmi:idref='"
                     + (String)var20.get(0)
                     + "'/>\n\t\t\t<geometry>"
                     + geo(var6[0] + 3.0, var6[1] + 18.0, var6[2] - 6.0, var6[3] - 21.0)
                     + "</geometry>\n\t\t\t<mdOwnedViews>\n"
               );

               for (String var15 : (Iterable<String>)(Iterable)(var9)) {
                  var13.append("\t\t\t\t").append(ind(var15, "\t\t\t\t")).append('\n');
               }

               var13.append("\t\t\t</mdOwnedViews>\n\t\t</mdElement>\n\t");
               var22 = this.shape("State", var5, var6, null);
               var22[1] = var22[1].replace("\t<mdOwnedViews/>\n</mdElement>", "\t<mdOwnedViews/>\n\t<regions>" + var13 + "</regions>\n</mdElement>");
            } else {
               var22 = this.shape("State", var5, var6, null);
            }

            var3.put(var4.id, new Object[]{var22[0], var6});
            return var22[1];
         }
      }
   }

    String lifelineLabel(String string) {
        String string2;
        RhpConvert.E e = this.C.el.get(string);
        if (e == null) {
            return "";
        }
        RhpConvert.E e2 = this.C.el.get(e.a.get("represents"));
        RhpConvert.E e3 = e2 != null ? this.C.el.get(e2.a.get("type")) : null;
        String string3 = e2 != null ? String.valueOf(e2.a.getOrDefault("name", "")) : String.valueOf(e.a.getOrDefault("name", ""));
        if (e3 != null) {
            string2 = String.valueOf(e3.a.getOrDefault("name", ""));
            return string3 + " : " + string2;
        }
        string2 = "";
        return string3 + " : " + string2;
    }

   List<String> sdDiagram(List<sixtm.RhpReader.RObj> var1) {
      HashMap<String, RhpReader.RObj> var2 = new HashMap<>();

      for (sixtm.RhpReader.RObj var4 : var1) {
         var2.put(var4.id, var4);
      }

      ArrayList<Object[]> var42 = new ArrayList<>();

      for (sixtm.RhpReader.RObj var5 : var1) {
         if (var5.cls.equals("CGIMscColumnCR")) {
            sixtm.RhpReader.RObj var6 = this.model(var5);
            double[] var7 = bbox(var5);
            if (var7 == null) {
               double[] var8 = tr(var5);
               var7 = new double[]{var8[4], var8[5], 96.0, 4.0};
            }

            String var50 = this.cam(var6);
            if (var50 != null) {
               var42.add(new Object[]{var5, var6, var50, var7});
            }
         }
      }

      if (var42.isEmpty()) {
         return new ArrayList<>();
      } else {
         var42.sort(Comparator.comparingDouble(var0 -> ((double[])var0[3])[0]));
         ArrayList<Object[]> var44 = new ArrayList<>();

         for (sixtm.RhpReader.RObj var47 : var1) {
            if (var47.cls.equals("CGIMscMessage")) {
               sixtm.RhpReader.RObj var49 = this.model(var47);
               String var51 = this.cam(var49);
               if (var51 != null) {
                  sixtm.RhpReader.RObj var9 = (sixtm.RhpReader.RObj)var2.get(sixtm.RhpReader.guid(var47.str("m_pSource")));
                  sixtm.RhpReader.RObj var10 = (sixtm.RhpReader.RObj)var2.get(sixtm.RhpReader.guid(var47.str("m_pTarget")));
                  double[] var11 = port(var9, var47.str("m_SourcePort"));
                  double[] var12 = port(var10, var47.str("m_TargetPort"));
                  var44.add(new Object[]{var11 != null ? var11[1] : (var12 != null ? var12[1] : 0.0), var49, var51});
               }
            }
         }

         var44.sort(Comparator.comparingDouble(var0 -> (Double)var0[0]));
         HashMap<String, double[]> var46 = new HashMap<>();
         double var48 = 40.0;

         for (Object[] var54 : (Iterable<Object[]>)(Iterable)(var42)) {
            double var55 = (double)Math.max(90, Math.min(200, 7 * this.lifelineLabel((String)var54[2]).length() + 20));
            var46.put(((sixtm.RhpReader.RObj)var54[1]).id, new double[]{var48, var55});
            var48 += var55 + 70.0;
         }

         double var53 = 75.0;
         double var56 = 48.0;
         double var57 = var53 + var56 + 40.0;
         ArrayList<Double> var14 = new ArrayList<>();
         double var15 = var57;

         for (int var17 = 0; var17 < var44.size(); var17++) {
            var14.add(var15);
            var15 += 45.0;
         }

         double var58 = (var14.isEmpty() ? var57 : (Double)var14.get(var14.size() - 1)) + 60.0;
         LinkedHashMap<String, List> var19 = new LinkedHashMap<>();

         for (int var20 = 0; var20 < var44.size(); var20++) {
            sixtm.RhpReader.RObj var21 = (sixtm.RhpReader.RObj)((Object[])var44.get(var20))[1];

            for (sixtm.RhpReader.RObj var25 : new sixtm.RhpReader.RObj[]{this.P.resolve(var21.get("m_pSender")), this.P.resolve(var21.get("m_pReceiver"))}) {
               if (var25 != null) {
                  var19.computeIfAbsent(var25.id, var0 -> new ArrayList<>()).add((Double)var14.get(var20));
               }
            }
         }

         HashMap<String, Object[]> var59 = new HashMap<>();

         for (Entry var62 : var19.entrySet()) {
            var59.put(
               (String)var62.getKey(),
               new Object[]{
                  this.vid(),
                  Collections.<Double>min((Collection<? extends Double>)var62.getValue()) - 10.0,
                  Collections.<Double>max((Collection<? extends Double>)var62.getValue()) + 10.0
               }
            );
         }

         HashMap var61 = new HashMap();

         for (Object[] var66 : (Iterable<Object[]>)(Iterable)(var42)) {
            var61.put(((sixtm.RhpReader.RObj)var66[1]).id, new ArrayList());
         }

         for (int var64 = 0; var64 < var44.size(); var64++) {
            sixtm.RhpReader.RObj var67 = (sixtm.RhpReader.RObj)((Object[])var44.get(var64))[1];
            String var69 = (String)((Object[])var44.get(var64))[2];
            double var71 = (Double)var14.get(var64);
            sixtm.RhpReader.RObj var27 = this.P.resolve(var67.get("m_pSender"));
            sixtm.RhpReader.RObj var28 = this.P.resolve(var67.get("m_pReceiver"));
            if (var27 != null && var28 != null && var46.containsKey(var27.id) && var46.containsKey(var28.id)) {
               double var29 = ((double[])var46.get(var27.id))[0] + ((double[])var46.get(var27.id))[1] / 2.0;
               double var31 = ((double[])var46.get(var28.id))[0] + ((double[])var46.get(var28.id))[1] / 2.0;
               String var33 = this.C.el.get(var69).a.getOrDefault("name", "");
               List var34;
               String var35;
               String var36;
               String var37;
               if (var27.id.equals(var28.id)) {
                  var34 = List.of(
                     new double[]{var29 + 5.0, var71},
                     new double[]{var29 + 45.0, var71},
                     new double[]{var29 + 45.0, var71 + 18.0},
                     new double[]{var29 + 5.0, var71 + 18.0}
                  );
                  var35 = "SeqSelfMessage";
                  var36 = var37 = (String)((Object[])var59.get(var27.id))[0];
               } else {
                  double var38 = var31 > var29 ? var31 - 5.0 : var31 + 5.0;
                  double var40 = var31 > var29 ? var29 + 5.0 : var29 - 5.0;
                  var34 = List.of(new double[]{var38, var71}, new double[]{var40, var71});
                  var35 = "SeqMessage";
                  var36 = (String)((Object[])var59.get(var28.id))[0];
                  var37 = (String)((Object[])var59.get(var27.id))[0];
               }

               String[] var82 = this.label("MessageSignature", var33, (var29 + var31) / 2.0 - (double)(var33.length() * 3), var71 - 15.0);
               String var39 = "\t<compartment compartmentID='CONVEYED_INFORMATION_A' isContentLocked='true'/>\n\t<compartment compartmentID='CONVEYED_INFORMATION_B' isContentLocked='true'/>\n\t<linkNameID xmi:idref='"
                  + var82[0]
                  + "'/>\n\t<nameVisible xmi:value='true'/>\n\t<mdOwnedViews>\n\t\t"
                  + ind(var82[1], "\t\t")
                  + "\n\t</mdOwnedViews>\n";
               ((List)var61.get(var27.id)).add(this.path(var35, var69, var36, var37, var34, var39)[1]);
            }
         }

         ArrayList<String> var65 = new ArrayList<>();

         for (Object[] var70 : (Iterable<Object[]>)(Iterable)(var42)) {
            sixtm.RhpReader.RObj var72 = (sixtm.RhpReader.RObj)var70[1];
            String var26 = (String)var70[2];
            double var73 = ((double[])var46.get(var72.id))[0];
            double var74 = ((double[])var46.get(var72.id))[1];
            double var75 = var73 + var74 / 2.0;
            this.use(var26);
            StringBuilder var76 = new StringBuilder();
            if (var59.containsKey(var72.id)) {
               Object[] var77 = (Object[])var59.get(var72.id);
               var76.append("<mdElement elementClass='Activation' xmi:id='")
                  .append(var77[0])
                  .append("'>\n\t<elementID xmi:idref='")
                  .append(var26)
                  .append("'/>\n\t<geometry>")
                  .append(geo(var75 - 5.0, (Double)var77[1], 10.0, (Double)var77[2] - (Double)var77[1]))
                  .append("</geometry>\n</mdElement>");
            }

            for (String var80 : (Iterable<String>)(Iterable)((List)var61.get(var72.id))) {
               var76.append('\n').append(var80);
            }

            String var79 = this.vid();
            String var81 = "<mdElement elementClass='LifeLineLine' xmi:id='"
               + var79
               + "'>\n\t<elementID xmi:idref='"
               + var26
               + "'/>\n\t<geometry>"
               + geo(var75, var53 + var56, 0.0, var58 - var53 - var56)
               + "</geometry>\n\t<mdOwnedViews>"
               + (var76.length() > 0 ? "\n\t\t" + ind(var76.toString().strip(), "\t\t") : "")
               + "\n\t</mdOwnedViews>\n</mdElement>";
            var65.add(this.shape("SequenceLifeline", var26, new double[]{var73, var53, var74, var56}, "\n\t\t" + ind(var81, "\t\t") + "\n\t")[1]);
         }

         return var65;
      }
   }

    String frame(String string, List<String> list) {
        double d = 600.0;
        double d2 = 400.0;
        boolean bl = false;
        Matcher matcher = Pattern.compile("<geometry>([\\d\\-.]+), ([\\d\\-.]+), ([\\d\\-.]+), ([\\d\\-.]+)</geometry>").matcher(String.join((CharSequence)"\n", list));
        while (matcher.find()) {
            double d3 = Double.parseDouble(matcher.group(1));
            double d4 = Double.parseDouble(matcher.group(2));
            double d5 = Double.parseDouble(matcher.group(3));
            double d6 = Double.parseDouble(matcher.group(4));
            if (!bl) {
                d = 0.0;
                d2 = 0.0;
                bl = true;
            }
            d = Math.max(d, d3 + d5);
            d2 = Math.max(d2, d4 + d6);
        }
        Matcher matcher2 = Pattern.compile("([\\d\\-.]+), ([\\d\\-.]+);").matcher(String.join((CharSequence)"\n", list));
        while (true) {
            if (!matcher2.find()) {
                double d7 = Math.max(400.0, d + 35.0);
                double d8 = Math.max(300.0, d2 + 35.0);
                return "<mdElement elementClass='DiagramFrame' xmi:id='" + this.vid() + "'>\n\t<elementID xmi:idref='" + string + "'/>\n\t<geometry>" + RhpDiagrams.geo(5.0, 5.0, d7, d8) + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<mdOwnedViews/>\n</mdElement>";
            }
            d = Math.max(d, Double.parseDouble(matcher2.group(1)));
            d2 = Math.max(d2, Double.parseDouble(matcher2.group(2)));
        }
    }

    String rid64() {
        return String.format("_%016x", this.rnd.nextLong());
    }

    void convertAll() {
        Iterator<RhpReader.RObj> iterator = new ArrayList<RhpReader.RObj>(this.P.by.values()).iterator();
        while (iterator.hasNext()) {
            Object object;
            String string;
            List<String> list;
            String string2;
            String string3;
            RhpReader.RObj rObj;
            block32: {
                rObj = iterator.next();
                if (!DIAG.contains(rObj.cls)) continue;
                RhpReader.RObj rObj2 = rObj.parent;
                string3 = null;
                this.vn = 0;
                this.used.clear();
                List<RhpReader.RObj> list2 = this.elements(this.chartOf(rObj));
                try {
                    switch (rObj.cls) {
                        case "IUCDiagram": {
                            string2 = "ucd";
                            list = this.classDiagram(list2);
                            string = rObj2 != null ? this.C.map.get(rObj2.id) : null;
                            break block32;
                        }
                        case "IDiagram": 
                        case "IObjectModelDiagram": {
                            string2 = "bdd";
                            list = this.classDiagram(list2);
                            string = rObj2 != null ? this.C.map.get(rObj2.id) : null;
                            break block32;
                        }
                        case "IStateChartDiagram": {
                            string2 = "stm";
                            list = this.stmDiagram(list2);
                            string3 = string = rObj2 != null ? this.C.mid(rObj2) : null;
                            break block32;
                        }
                        case "IMSC": {
                            string2 = "sd";
                            list = this.sdDiagram(list2);
                            string3 = string = this.C.mid(rObj);
                            break block32;
                        }
                        default: {
                            this.C.diaSkipped.add(rObj.name() + " (" + RhpDiagrams.kindName(rObj.cls) + ")");
                            break;
                        }
                    }
                }
                catch (Exception exception) {
                    exception.printStackTrace();
                    this.C.diaSkipped.add(rObj.name() + " (erreur)");
                }
                continue;
            }
            if (string == null || !this.C.el.containsKey(string)) {
                string = this.C.rootId;
            }
            String string4 = this.C.nid("dg");
            ArrayList<String> arrayList = new ArrayList<String>();
            arrayList.add(this.frame(string4, list));
            arrayList.addAll(list);
            String string5 = "BINARY-" + String.valueOf(UUID.randomUUID());
            StringBuilder stringBuilder = new StringBuilder("<?xml version='1.0' encoding='UTF-8'?>\n\n<mdOwnedViews>\n");
            for (String string6 : arrayList) {
                stringBuilder.append('\t').append(RhpDiagrams.ind(string6, "\t")).append('\n');
            }
            stringBuilder.append("</mdOwnedViews>\n");
            this.C.extraFiles.put(string5, stringBuilder.toString().getBytes(StandardCharsets.UTF_8));
            Object object2 = rObj.name();
            if (string2.equals("stm") && (((String)object2).startsWith("statechartdiagram") || ((String)object2).isEmpty())) {
                RhpReader.RObj rObj2 = rObj.parent != null ? rObj.parent.parent : null;
                object = this.C.el.get(string);
                Object object3 = object2 = object != null && ((RhpConvert.E)object).a.get("name") != null ? ((RhpConvert.E)object).a.get("name") : object2;
                if (rObj2 != null && ((String)object2).startsWith("statechart")) {
                    object2 = rObj2.name();
                }
            }
            String[] stringArray2 = TYPES.get(string2);
            object = new StringBuilder();
            for (String string7 : this.used) {
                ((StringBuilder)object).append("\n\t\t\t\t<usedObjects href='#").append(string7).append("'/>");
            }
            for (String string7 : this.used) {
                ((StringBuilder)object).append("\n\t\t\t\t<usedElements>").append(string7).append("</usedElements>");
            }
            String string8 = "<ownedDiagram xmi:type='uml:Diagram' xmi:id='" + string4 + "' name='" + RhpConvert.esc((String)object2) + "' visibility='public'" + (String)(string3 != null ? " context='" + string3 + "'" : "") + " ownerOfDiagram='" + string + "'>\n\t<xmi:Extension extender='MagicDraw UML 19.0'>\n\t\t<diagramRepresentation>\n\t\t\t<diagram:DiagramRepresentationObject ID='" + this.C.nid("dro") + "' initialFrameSizeSet='true' requiredFeature='com.nomagic.magicdraw.plugins.impl.sysml#SysML;MD_customization_for_SysML.mdzip;UML_Standard_Profile.mdzip' type='" + stringArray2[0] + "' umlType='" + stringArray2[1] + "' xmi:id='" + this.rid64() + "' xmi:version='2.0' xmlns:binary='http://www.nomagic.com/ns/cameo/client/binary/1.0' xmlns:diagram='http://www.nomagic.com/ns/magicdraw/core/diagram/1.0' xmlns:xmi='http://www.omg.org/XMI' xmlns:xsi='http://www.w3.org/2001/XMLSchema-instance'>\n\t\t\t\t<diagramContents contentHash='" + String.valueOf(UUID.randomUUID()) + "' exporterName='MagicDraw UML' exporterVersion='19.0 v9' xmi:id='" + this.rid64() + "'>\n\t\t\t\t\t<binaryObject streamContentID='" + string5 + "' xmi:id='" + this.rid64() + "' xsi:type='binary:StreamIdentityBinaryObject'/>" + String.valueOf(object) + "\n\t\t\t\t</diagramContents>\n\t\t\t</diagram:DiagramRepresentationObject>\n\t\t</diagramRepresentation>\n\t</xmi:Extension>\n</ownedDiagram>";
            this.C.addDiagram(string, string8);
            this.C.apps.add("\t<MagicDraw_Profile:DiagramInfo xmi:id='" + this.C.nid("di") + "' base_Diagram='" + string4 + "' Author='6TM' Last_modified_by='6TM'/>");
            this.C.stat("diagrammes " + (switch (string2) {
                case "ucd" -> "de cas d'utilisation";
                case "bdd" -> "de blocs";
                case "stm" -> "d'\u00e9tats";
                default -> "de s\u00e9quence";
            }));
        }
    }

    static String kindName(String string) {
        switch (string) {
            case "IActivityDiagram": {
                return "activit\u00e9";
            }
            case "IStructureDiagram": {
                return "blocs internes";
            }
            case "ICollaborationDiagram": {
                return "collaboration";
            }
        }
        String string2 = string;
        return string2;
    }
}
