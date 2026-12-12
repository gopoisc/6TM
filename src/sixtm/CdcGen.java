package sixtm;

import java.util.Map.Entry;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.invoke.LambdaMetafactory;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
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
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import sixtm.Json;
import sixtm.ReportGen;
import sixtm.RhpConvert;
import sixtm.RhpDiagrams;

final class CdcGen {
    static final String MODEL = "com.nomagic.magicdraw.uml_model.model";
    final Map<String, Object> S;
    final Random rnd = new Random();
    int n;
    final Map<String, RhpConvert.E> holder = new LinkedHashMap<String, RhpConvert.E>();
    final Map<String, List<String>> diaOf = new LinkedHashMap<String, List<String>>();
    final Map<String, RhpConvert.E> el = new HashMap<String, RhpConvert.E>();
    final List<String> apps = new ArrayList<String>();
    final LinkedHashMap<String, byte[]> bins = new LinkedHashMap();
    final Set<String> ieUsed = new TreeSet<String>();
    final Map<String, String> ieIds = new HashMap<String, String>();
    final Map<String, Integer> stats = new TreeMap<String, Integer>();
    final List<String> warn = new ArrayList<String>();
    String PKG_DEF;
    String PKG_REQ;
    String PKG_PP;
    String PKG_EXT;
    String PKG_BES;
    String PKG_TRACE;
    String sys;
    String sysId;
    final Map<String, String> actor = new LinkedHashMap<String, String>();
    final Map<String, String> ext = new LinkedHashMap<String, String>();
    final Map<String, String> uc = new LinkedHashMap<String, String>();
    final Map<String, String> events = new HashMap<String, String>();
    final Map<String, String> req = new LinkedHashMap<String, String>();
    final Map<String, String> bes = new LinkedHashMap<String, String>();
    final Map<String, String> reqName = new HashMap<String, String>();
    final Map<String, String> reqText = new HashMap<String, String>();
    final Map<String, String> reqCat = new HashMap<String, String>();
    final Map<String, String> nameOf = new HashMap<String, String>();
    final Map<String, List<String>> phasesOf = new HashMap<String, List<String>>();
    final Map<String, String> relOf = new HashMap<String, String>();
    final List<String[]> derives = new ArrayList<String[]>();
    final List<String[]> traces = new ArrayList<String[]>();
    final List<String[]> refines = new ArrayList<String[]>();
    final List<String[]> satisfies = new ArrayList<String[]>();
    final Map<String, String> relId = new HashMap<String, String>();
    final Map<String, String[]> assocSys = new HashMap<String, String[]>();
    final List<String[]> ucAssoc = new ArrayList<String[]>();
    final List<String[]> includes = new ArrayList<String[]>();
    final List<String[]> extendsL = new ArrayList<String[]>();
    final Map<String, String> ucPhase = new HashMap<String, String>();
    final Map<String, String> ucReq = new HashMap<String, String>();
    final List<String[]> concepts = new ArrayList<String[]>();
    String problemId;
    final Map<String, RhpConvert.E> stateE = new HashMap<String, RhpConvert.E>();
    final Map<String, List<String>> stateInt = new HashMap<String, List<String>>();
    // mode « Améliorer avec l'IA » : projet existant à compléter
    Model old;
    Reverse rev;
    String baseText;
    String modelId;
    final Set<String> oldDia = new HashSet<String>();
    final Set<String> placeholders = new HashSet<String>();
    final Map<String, String> ucPkg = new LinkedHashMap<String, String>();
    final Map<String, String> ucPhaseName = new HashMap<String, String>();
    static final String FEAT_SYS = "com.nomagic.magicdraw.plugins.impl.sysml#SysML;MD_customization_for_SysML.mdzip;UML_Standard_Profile.mdzip";
    static final String FEAT_REQ = "com.nomagic.requirements#Cameo Requirements Modeler;UML_Standard_Profile.mdzip;MD Customization for Requirements.mdzip";
    static final double HEAD = 30.0;
    static final double PADX = 22.0;
    static final double PADB = 22.0;
    static final double INIT = 52.0;

    CdcGen(Map<String, Object> map) {
        this.S = map;
    }

    String id(String string) {
        return String.format("_6tm_%s_%08x_%d", string, this.rnd.nextInt(), ++this.n);
    }

    void stat(String string) {
        this.stats.merge(string, 1, Integer::sum);
    }

    static String norm(String string) {
        return ReportGen.norm(string);
    }

    RhpConvert.E put(String string2, RhpConvert.E e) {
        (this.el.containsKey(string2) ? this.el.get(string2) : this.holder.computeIfAbsent(string2, string -> new RhpConvert.E("HOLDER", new String[0]))).add(e);
        this.el.put(e.id(), e);
        if (e.a.get("name") == null) return e;
        this.nameOf.put(e.id(), e.a.get("name"));
        return e;
    }

    void ie(String string, String string2, String string3) {
        String string4 = string.replace('-', '_').replace(' ', '_').replace("'", "");
        if (!this.ieIds.containsKey(string)) {
            this.warn.add("st\u00e9r\u00e9otype " + string + " absent du profil");
            return;
        }
        this.ieUsed.add(string);
        this.apps.add("\t<IE29110:" + string4 + " xmi:id='" + this.id("app") + "' " + string2 + "='" + string3 + "'/>");
    }

    void sysml(String string, String string2, String string3, String ... stringArray) {
        StringBuilder stringBuilder = new StringBuilder("\t<sysml:" + string + " xmi:id='" + this.id("app") + "' " + string2 + "='" + string3 + "'");
        int n = 0;
        while (true) {
            if (n + 1 >= stringArray.length) {
                this.apps.add(stringBuilder.append("/>").toString());
                return;
            }
            if (stringArray[n + 1] != null && !stringArray[n + 1].isEmpty()) {
                stringBuilder.append(' ').append(stringArray[n]).append("='").append(RhpConvert.esc(stringArray[n + 1])).append('\'');
            }
            n += 2;
        }
    }

    String abstraction(String string, String string2, String string3, String string4) {
        String string5 = string2 + ">" + string3 + ">" + string4;
        if (this.relId.containsKey(string5)) {
            return this.relId.get(string5);
        }
        String string6 = this.id("rel");
        RhpConvert.E e = this.put(string, new RhpConvert.E("packagedElement", "xmi:type", "uml:Abstraction", "xmi:id", string6));
        e.add(new RhpConvert.E("client", "xmi:idref", string2));
        e.add(new RhpConvert.E("supplier", "xmi:idref", string3));
        this.sysml(string4, "base_Abstraction", string6, new String[0]);
        this.relId.put(string5, string6);
        this.stat("liens " + string4);
        return string6;
    }

    String[] association(String string, String string2, String string3, String string4) {
        String string5 = this.id("as");
        String string6 = this.id("ae");
        String string7 = this.id("ae");
        RhpConvert.E e = this.put(string, new RhpConvert.E("packagedElement", "xmi:type", "uml:Association", "xmi:id", string5, "name", string4 == null || string4.isBlank() ? null : string4));
        e.add(new RhpConvert.E("memberEnd", "xmi:idref", string6));
        e.add(new RhpConvert.E("memberEnd", "xmi:idref", string7));
        RhpConvert.E e2 = e.add(new RhpConvert.E("ownedEnd", "xmi:type", "uml:Property", "xmi:id", string6, "visibility", "public", "type", string2, "association", string5));
        RhpConvert.E e3 = e.add(new RhpConvert.E("ownedEnd", "xmi:type", "uml:Property", "xmi:id", string7, "visibility", "public", "type", string3, "association", string5));
        this.el.put(string6, e2);
        this.el.put(string7, e3);
        this.stat("associations");
        return new String[]{string5, string6, string7};
    }

    String event(String string) {
        String string2 = CdcGen.norm(string);
        if (this.events.containsKey(string2)) {
            return this.events.get(string2);
        }
        String string3 = this.id("ev");
        this.put(this.PKG_DEF, new RhpConvert.E("packagedElement", "xmi:type", "uml:SignalEvent", "xmi:id", string3, "name", string));
        this.events.put(string2, string3);
        return string3;
    }

   static String cap(String var0) {
      var0 = var0 == null ? "" : var0.strip();
      return var0.isEmpty() ? var0 : Character.toUpperCase(var0.charAt(0)) + var0.substring(1);
   }

    String who(String string, boolean bl) {
        String string2 = CdcGen.norm(string);
        if (string2.isEmpty()) {
            return null;
        }
        if (string2.equals(CdcGen.norm(this.sys))) return this.sysId;
        if (string2.equals("systeme")) return this.sysId;
        if (string2.equals("lesysteme")) return this.sysId;
        if (string2.equals("system")) return this.sysId;
        if (CdcGen.norm(this.sys).contains(string2) && string2.length() > 3) {
            return this.sysId;
        }
        if (this.actor.containsKey(string2)) {
            return this.actor.get(string2);
        }
        if (this.ext.containsKey(string2)) {
            return this.ext.get(string2);
        }
        for (Map.Entry<String, String> entry : this.actor.entrySet()) {
            if (entry.getKey().contains(string2)) return entry.getValue();
            if (!string2.contains(entry.getKey())) continue;
            return entry.getValue();
        }
        for (Map.Entry<String, String> entry : this.ext.entrySet()) {
            if (entry.getKey().contains(string2)) return entry.getValue();
            if (!string2.contains(entry.getKey())) continue;
            return entry.getValue();
        }
        if (!bl) {
            return null;
        }
        String string3 = this.id("act");
        this.put(this.PKG_PP, new RhpConvert.E("packagedElement", "xmi:type", "uml:Actor", "xmi:id", string3, "name", CdcGen.cap(string)));
        this.actor.put(string2, string3);
        this.stat("parties prenantes");
        return string3;
    }

    String reqRef(String string) {
        if (string == null) {
            return null;
        }
        String string2 = string.strip().toUpperCase(Locale.ROOT).replace(" ", "");
        return this.req.getOrDefault(string2, this.bes.get(string2));
    }

    /*
     * Could not resolve type clashes
     * Unable to fully structure code
     */
   void build() {
      Map var1 = sixtm.Json.map(this.S, "systeme");
      this.sys = sixtm.Json.str(var1, "nom");
      if (this.sys.isEmpty()) {
         this.sys = "Système";
      }

      boolean sysNew = this.sysId == null;
      if (sysNew) {
         this.sysId = this.id("sys");
         this.put(this.PKG_DEF, new sixtm.RhpConvert.E("packagedElement", "xmi:type", "uml:Class", "xmi:id", this.sysId, "name", this.sys));
         this.sysml("Block", "base_Class", this.sysId);
         this.ie("Système", "base_Element", this.sysId);
      } else if (this.rev != null && !this.rev.sysName.isEmpty()) {
         this.sys = this.rev.sysName;
      }
      String var2 = sixtm.Json.str(var1, "description");
      if (sysNew && !var2.isEmpty()) {
         this.el
            .get(this.sysId)
            .add(new sixtm.RhpConvert.E("ownedComment", "xmi:type", "uml:Comment", "xmi:id", this.id("cm"), "body", var2))
            .add(new sixtm.RhpConvert.E("annotatedElement", "xmi:idref", this.sysId));
      }

      for (Object var4 : sixtm.Json.list(this.S, "parties_prenantes")) {
         String var5 = cap(sixtm.Json.str(var4, "nom"));
         if (!var5.isEmpty() && !this.actor.containsKey(norm(var5))) {
            String var6 = this.id("act");
            sixtm.RhpConvert.E var7 = this.put(this.PKG_PP, new sixtm.RhpConvert.E("packagedElement", "xmi:type", "uml:Actor", "xmi:id", var6, "name", var5));
            this.doc(var7, sixtm.Json.str(var4, "description"));
            this.actor.put(norm(var5), var6);
            this.phasesOf.put(var6, sixtm.Json.strs(var4, "phases"));
            this.relOf.put(var6, sixtm.Json.str(var4, "relation"));
            this.stat("parties prenantes");
         } else if (!var5.isEmpty() && this.actor.containsKey(norm(var5))) {
            this.phasesOf.putIfAbsent(this.actor.get(norm(var5)), sixtm.Json.strs(var4, "phases"));
            this.relOf.putIfAbsent(this.actor.get(norm(var5)), sixtm.Json.str(var4, "relation"));
         }
      }

      for (Object var23 : sixtm.Json.list(this.S, "systemes_externes")) {
         String var32 = cap(sixtm.Json.str(var23, "nom"));
         if (!var32.isEmpty() && !this.ext.containsKey(norm(var32)) && !this.actor.containsKey(norm(var32))) {
            String var39 = this.id("ext");
            sixtm.RhpConvert.E var44 = this.put(
               this.PKG_EXT, new sixtm.RhpConvert.E("packagedElement", "xmi:type", "uml:Class", "xmi:id", var39, "name", var32)
            );
            this.doc(var44, sixtm.Json.str(var23, "description"));
            this.sysml("Block", "base_Class", var39);
            this.ie("Système externe", "base_Element", var39);
            this.ext.put(norm(var32), var39);
            this.phasesOf.put(var39, sixtm.Json.strs(var23, "phases"));
            this.relOf.put(var39, sixtm.Json.str(var23, "relation"));
            this.stat("systèmes externes");
         } else if (!var32.isEmpty() && this.ext.containsKey(norm(var32))) {
            this.phasesOf.putIfAbsent(this.ext.get(norm(var32)), sixtm.Json.strs(var23, "phases"));
            this.relOf.putIfAbsent(this.ext.get(norm(var32)), sixtm.Json.str(var23, "relation"));
         }
      }

      for (String var24 : new ArrayList<>(this.actor.values())) {
         String[] ex24 = this.oldAssoc(this.sysId, var24);
         this.assocSys.put(var24, ex24 != null ? ex24 : this.association(this.PKG_PP, this.sysId, var24, this.relOf.get(var24)));
      }

      for (String var25 : new ArrayList<>(this.ext.values())) {
         String[] ex25 = this.oldAssoc(this.sysId, var25);
         this.assocSys.put(var25, ex25 != null ? ex25 : this.association(this.PKG_EXT, this.sysId, var25, this.relOf.get(var25)));
      }

      for (Object var26 : sixtm.Json.list(this.S, "besoins")) {
         String var33 = sixtm.Json.str(var26, "id").toUpperCase(Locale.ROOT).replace(" ", "");
         String var40 = cap(sixtm.Json.str(var26, "nom"));
         if (!var33.isEmpty() && !this.bes.containsKey(var33) && !this.req.containsKey(var33)) {
            String var45 = this.id("bes");
            this.put(this.PKG_BES, new sixtm.RhpConvert.E("packagedElement", "xmi:type", "uml:Class", "xmi:id", var45, "name", var40));
            this.sysml("Requirement", "base_Class", var45, "Id", var33, "Text", sixtm.Json.str(var26, "texte"));
            String var8 = norm(sixtm.Json.str(var26, "categorie"));
            String var9 = var8.startsWith("final")
               ? "Besoin-Finalité"
               : (
                  var8.startsWith("mission")
                     ? "Besoin-Mission"
                     : (
                        var8.startsWith("perf")
                           ? "Besoin-Performance"
                           : (
                              var8.startsWith("interf")
                                 ? "Besoin-Interface"
                                 : (
                                    var8.startsWith("oper")
                                       ? "Besoin-Opérationnel"
                                       : (var8.startsWith("contr") ? "Besoin-Contrainte" : "Besoin-Service attendu")
                                 )
                           )
                     )
               );
            this.ie(var9, "base_Element", var45);
            this.bes.put(var33, var45);
            this.stat("besoins");
         }
      }

      ArrayList var22 = new ArrayList<>(sixtm.Json.list(this.S, "exigences"));

      for (Object var34 : var22) {
         String var41 = sixtm.Json.str(var34, "id").toUpperCase(Locale.ROOT).replace(" ", "");
         String var46 = cap(sixtm.Json.str(var34, "nom"));
         if (!var41.isEmpty() && !this.req.containsKey(var41) && !this.bes.containsKey(var41)) {
            this.addReq(var41, var46, sixtm.Json.str(var34, "texte"), sixtm.Json.str(var34, "categorie"));
         }
      }

      for (Object var35 : var22) {
         String var42 = this.reqRef(sixtm.Json.str(var35, "id"));
         if (var42 != null) {
            for (String var54 : sixtm.Json.strs(var35, "derive_de")) {
               String var61 = this.req.get(var54.toUpperCase(Locale.ROOT).replace(" ", ""));
               if (var61 != null && !var61.equals(var42)) {
                  this.derives.add(new String[]{var42, var61});
               }
            }

            for (String var55 : sixtm.Json.strs(var35, "trace_besoins")) {
               String var62 = this.bes.get(var55.toUpperCase(Locale.ROOT).replace(" ", ""));
               if (var62 != null) {
                  this.traces.add(new String[]{var42, var62});
               }
            }
         }
      }

      for (String[] var36 : this.derives) {
         this.abstraction(this.PKG_REQ, var36[0], var36[1], "DeriveReqt");
      }

      for (String[] var37 : this.traces) {
         this.abstraction(this.PKG_TRACE, var37[0], var37[1], "Trace");
      }

      String var31 = this.findReq("Finalité", "EF00");
      String var38 = this.findReq("Mission", "EF01");
      if (var38 != null) {
         this.satisfies.add(new String[]{this.sysId, var38});
      }

      if (var38 != null && var31 != null && !this.relId.containsKey(var38 + ">" + var31 + ">DeriveReqt")) {
         this.abstraction(this.PKG_REQ, var38, var31, "DeriveReqt");
         this.derives.add(new String[]{var38, var31});
      }

      String var43 = sixtm.Json.str(this.S, "probleme");
      if (!var43.isEmpty() && this.problemId == null) {
         this.problemId = this.id("pb");
         sixtm.RhpConvert.E var49 = this.put(
            this.PKG_DEF, new sixtm.RhpConvert.E("ownedComment", "xmi:type", "uml:Comment", "xmi:id", this.problemId, "body", var43)
         );
         String var56 = var31 != null ? var31 : this.sysId;
         var49.add(new sixtm.RhpConvert.E("annotatedElement", "xmi:idref", var56));
         this.sysml("Problem", "base_Comment", this.problemId);
      }

      for (Object var57 : this.old != null && this.oldDia.contains(norm("Concepts système")) ? List.of() : sixtm.Json.list(this.S, "concepts")) {
         String var63 = cap(sixtm.Json.str(var57, "nom"));
         if (!var63.isEmpty()) {
            String var10 = sixtm.Json.str(var57, "justification");
            String var11 = null;
            if (!var10.isEmpty()) {
               var11 = this.id("rat");
               this.put(this.PKG_DEF, new sixtm.RhpConvert.E("ownedComment", "xmi:type", "uml:Comment", "xmi:id", var11, "body", var10));
               this.sysml("Rationale", "base_Comment", var11);
            }

            this.concepts.add(new String[]{var63, var11});
            this.stat("concepts");
         }
      }

      for (String[] var58 : this.satisfies) {
         this.abstraction(this.PKG_DEF, var58[0], var58[1], "Satisfy");
      }

      for (Object var59 : sixtm.Json.list(this.S, "cas_utilisation")) {
         String var64 = cap(sixtm.Json.str(var59, "nom"));
         if (!var64.isEmpty() && !this.uc.containsKey(norm(var64))) {
            String var66 = this.id("uc");
            String var69 = matchPhase(sixtm.Json.str(var59, "phase"), this.phaseList());
            String var12 = this.ucPkg
               .computeIfAbsent(
                  var69,
                  var1x -> {
                     String exPkg = this.old != null && this.baseText != null ? this.pkgByName(this.baseText, this.sys + " " + phaseLabel(var1x)) : null;
                     if (exPkg != null) {
                        this.ph(exPkg);
                        return exPkg;
                     }
                     String var2x = this.id("pkg");
                     this.put(
                        this.PKG_DEF,
                        new sixtm.RhpConvert.E("packagedElement", "xmi:type", "uml:Package", "xmi:id", var2x, "name", this.sys + " " + phaseLabel(var1x))
                     );
                     return var2x;
                  }
               );
            this.put(var12, new sixtm.RhpConvert.E("packagedElement", "xmi:type", "uml:UseCase", "xmi:id", var66, "name", var64));
            this.ucPhaseName.put(var66, var69);
            this.uc.put(norm(var64), var66);
            this.ucPhase.put(var66, sixtm.Json.str(var59, "phase"));
            this.stat("cas d'utilisation");
            String var13 = this.reqRef(sixtm.Json.str(var59, "exigence"));
            if (var13 == null) {
               for (Entry var15 : this.reqName.entrySet()) {
                  if (norm((String)var15.getValue()).equals(norm(var64))) {
                     var13 = (String)var15.getKey();
                  }
               }
            }

            if (var13 != null) {
               this.ucReq.put(var66, var13);
               this.refines.add(new String[]{var66, var13});
               this.abstraction(this.PKG_DEF, var66, var13, "Refine");
            }

            for (String var76 : sixtm.Json.strs(var59, "acteurs")) {
               String var16 = this.who(var76, true);
               if (var16 != null && !var16.equals(this.sysId)) {
                  String[] var17 = this.association(this.PKG_DEF, var16, var66, null);
                  this.ucAssoc.add(new String[]{var17[0], var17[1], var17[2], var16, var66});
               }
            }
         }
      }

      for (Object var60 : sixtm.Json.list(this.S, "cas_utilisation")) {
         String var65 = this.uc.get(norm(sixtm.Json.str(var60, "nom")));
         if (var65 != null) {
            for (String var70 : sixtm.Json.strs(var60, "inclut")) {
               String var72 = this.uc.get(norm(var70));
               if (var72 != null && !var72.equals(var65) && !this.oldRel("Include", var65, var72)) {
                  String var74 = this.id("inc");
                  this.el
                     .get(var65)
                     .add(new sixtm.RhpConvert.E("include", "xmi:type", "uml:Include", "xmi:id", var74, "visibility", "public", "addition", var72));
                  this.includes.add(new String[]{var74, var65, var72});
                  this.stat("inclusions");
               }
            }

            String var68 = sixtm.Json.str(var60, "etend");
            String var71 = this.uc.get(norm(var68));
            if (var71 != null && !var71.equals(var65) && !this.oldRel("Extend", var65, var71)) {
               String var73 = this.id("ext");
               this.el
                  .get(var65)
                  .add(new sixtm.RhpConvert.E("extend", "xmi:type", "uml:Extend", "xmi:id", var73, "visibility", "public", "extendedCase", var71));
               this.extendsL.add(new String[]{var73, var65, var71});
               this.stat("extensions");
            }
         }
      }
   }

    void doc(RhpConvert.E e, String string) {
        if (string == null) return;
        if (string.isBlank()) return;
        e.add(new RhpConvert.E("ownedComment", "xmi:type", "uml:Comment", "xmi:id", this.id("cm"), "body", string.strip())).add(new RhpConvert.E("annotatedElement", "xmi:idref", e.id()));
    }

    String addReq(String string, String string2, String string3, String string4) {
        String string5 = this.id("req");
        this.put(this.PKG_REQ, new RhpConvert.E("packagedElement", "xmi:type", "uml:Class", "xmi:id", string5, "name", string2));
        this.sysml("Requirement", "base_Class", string5, "Id", string, "Text", string3);
        String string6 = CdcGen.norm(string4);
        if (string6.startsWith("final")) {
            this.ie("Exigence-Finalit\u00e9", "base_Element", string5);
            this.ie("Exigence-Fonctionnelle", "base_Element", string5);
        } else if (string6.startsWith("mission")) {
            this.ie("Exigence-Mission", "base_Element", string5);
            this.ie("Exigence-Fonctionnelle", "base_Element", string5);
        } else if (string6.startsWith("perf")) {
            this.ie("Exigence-Performance", "base_Element", string5);
        } else if (string6.startsWith("interf")) {
            this.ie("Exigence-Interface", "base_Element", string5);
        } else if (string6.startsWith("oper")) {
            this.ie("Exigence-Op\u00e9rationnelle", "base_Element", string5);
        } else if (string6.startsWith("contr") || string6.startsWith("constr")) {
            this.ie("Exigence-Constrainte", "base_Element", string5);
        } else if (string6.startsWith("valid") || string6.startsWith("verif")) {
            this.ie("Exigence-Validation", "base_Element", string5);
        } else {
            this.ie("Exigence-Fonctionnelle", "base_Element", string5);
        }
        this.req.put(string, string5);
        this.reqName.put(string5, string2);
        this.reqText.put(string5, string3);
        this.reqCat.put(string5, string6.isEmpty() ? "fonctionnelle" : string6);
        this.stat("exigences");
        return string5;
    }

    String findReq(String string, String string2) {
        Map.Entry<String, String> entry;
        if (this.req.containsKey(string2)) {
            return this.req.get(string2);
        }
        Iterator<Map.Entry<String, String>> iterator = this.reqCat.entrySet().iterator();
        do {
            if (!iterator.hasNext()) return null;
        } while (!(entry = iterator.next()).getValue().startsWith(CdcGen.norm(string)));
        return entry.getKey();
    }

    String ridOf(String string) {
        Map.Entry<String, String> entry;
        Iterator<Map.Entry<String, String>> iterator = this.req.entrySet().iterator();
        do {
            if (!iterator.hasNext()) return "";
        } while (!(entry = iterator.next()).getValue().equals(string));
        return entry.getKey();
    }

   Object[] stateMachine(String var1, List<Object> var2, String var3, List<Object> var4) {
      String var5 = this.id("sm");
      String var6 = this.id("rg");
      String var7 = this.id("ini");
      sixtm.RhpConvert.E var8 = this.el
         .get(this.sysId)
         .add(new sixtm.RhpConvert.E("ownedBehavior", "xmi:type", "uml:StateMachine", "xmi:id", var5, "name", var1));
      this.el.put(var5, var8);
      this.nameOf.put(var5, var1);
      sixtm.RhpConvert.E var9 = var8.add(new sixtm.RhpConvert.E("region", "xmi:type", "uml:Region", "xmi:id", var6, "visibility", "public"));
      var9.add(new sixtm.RhpConvert.E("subvertex", "xmi:type", "uml:Pseudostate", "xmi:id", var7, "visibility", "public"));
      ArrayList var10 = new ArrayList();

      for (Object var12 : var2) {
         if (var12 instanceof String) {
            var10.add(new String[]{(String)var12, ""});
         } else {
            var10.add(new String[]{sixtm.Json.str(var12, "nom"), sixtm.Json.str(var12, "parent")});
         }
      }

      for (Object var34 : var4) {
         for (String var16 : new String[]{sixtm.Json.str(var34, "de"), sixtm.Json.str(var34, "vers")}) {
            var10.add(new String[]{var16, ""});
         }
      }

      LinkedHashMap var33 = new LinkedHashMap();
      LinkedHashMap var35 = new LinkedHashMap();
      HashMap var36 = new HashMap();
      HashMap var37 = new HashMap();
      HashMap var38 = new HashMap();

      for (String[] var17 : (Iterable<String[]>)(Iterable)(var10)) {
         if (!norm(var17[1]).isEmpty() && !norm(var17[0]).equals(norm(var17[1]))) {
            var38.putIfAbsent(norm(var17[0]), var17[1]);
         }
      }

      ArrayList var40 = new ArrayList();
      @SuppressWarnings("unchecked") Function<String,String>[] var41 = new Function[1];
      var41[0] = var9x -> {
         String var10x = norm(var9x);
         if (var10x.isEmpty()) {
            return null;
         } else if (var33.containsKey(var10x)) {
            return (String)var33.get(var10x);
         } else {
            String var11 = (String)var38.get(var10x);
            String var12x = null;
            if (var11 != null) {
               HashSet var13 = new HashSet();
               String var14 = var11;

               boolean var15;
               for (var15 = false; var14 != null; var14 = (String)var38.get(norm(var14))) {
                  if (!var13.add(norm(var14)) || norm(var14).equals(var10x)) {
                     var15 = true;
                     break;
                  }
               }

               if (!var15) {
                  var12x = (String)var41[0].apply(var11);
               }
            }

            if (var33.containsKey(var10x)) {
               return (String)var33.get(var10x);
            } else {
               sixtm.RhpConvert.E var16x = var9;
               if (var12x != null) {
                  var16x = (sixtm.RhpConvert.E)var37.get(var12x);
                  if (var16x == null) {
                     var16x = ((sixtm.RhpConvert.E)var36.get(var12x))
                        .add(new sixtm.RhpConvert.E("region", "xmi:type", "uml:Region", "xmi:id", this.id("rg"), "visibility", "public"));
                     var37.put(var12x, var16x);
                  }
               }

               String var17x = this.id("st");
               sixtm.RhpConvert.E var18 = var16x.add(
                  new sixtm.RhpConvert.E("subvertex", "xmi:type", "uml:State", "xmi:id", var17x, "name", cap(var9x), "visibility", "public")
               );
               var33.put(var10x, var17x);
               var36.put(var17x, var18);
               var35.put(var17x, var12x);
               this.nameOf.put(var17x, cap(var9x));
               var40.add(var17x);
               this.stat("états");
               return var17x;
            }
         }
      };

      for (String[] var19 : (Iterable<String[]>)(Iterable)(var10)) {
         var41[0].apply(var19[0]);
      }

      this.stateE.putAll(var36);
      ArrayList var42 = new ArrayList();
      LinkedHashMap var43 = new LinkedHashMap();
      if (var33.isEmpty()) {
         return new Object[]{var5, var7, var33, var42, var35, var43, var40};
      } else {
         String var20 = (String)var33.getOrDefault(norm(var3), (String)var40.get(0));

         while (var35.get(var20) != null) {
            var20 = (String)var35.get(var20);
         }

         String var21 = this.id("tr");
         var9.add(new sixtm.RhpConvert.E("transition", "xmi:type", "uml:Transition", "xmi:id", var21, "visibility", "public", "source", var7, "target", var20));
         var42.add(new String[]{var21, var7, var20, ""});

         for (Entry var23 : (Iterable<Entry>)(Iterable)(var37.entrySet())) {
            String var24 = (String)var23.getKey();
            String var25 = null;

            for (String var27 : (Iterable<String>)(Iterable)(var40)) {
               if (var24.equals(var35.get(var27))) {
                  var25 = var27;
                  break;
               }
            }

            if (var25 != null) {
               String var48 = this.id("ini");
               String var50 = this.id("tr");
               ((sixtm.RhpConvert.E)var23.getValue())
                  .kids
                  .add(0, new sixtm.RhpConvert.E("subvertex", "xmi:type", "uml:Pseudostate", "xmi:id", var48, "visibility", "public"));
               ((sixtm.RhpConvert.E)var23.getValue())
                  .add(
                     new sixtm.RhpConvert.E(
                        "transition", "xmi:type", "uml:Transition", "xmi:id", var50, "visibility", "public", "source", var48, "target", var25
                     )
                  );
               var43.put(var24, new String[]{var48, var50, var25});
            }
         }

         for (Object var45 : var4) {
            String var46 = (String)var33.get(norm(sixtm.Json.str(var45, "de")));
            String var47 = (String)var33.get(norm(sixtm.Json.str(var45, "vers")));
            if (var46 != null && var47 != null) {
               ArrayList var49 = new ArrayList();

               for (String var51 = (String)var35.get(var46); var51 != null; var51 = (String)var35.get(var51)) {
                  var49.add(var51);
               }

               String var52 = null;

               for (String var28 = (String)var35.get(var47); var28 != null; var28 = (String)var35.get(var28)) {
                  if (var49.contains(var28)) {
                     var52 = var28;
                     break;
                  }
               }

               sixtm.RhpConvert.E var53 = var52 == null ? var9 : (sixtm.RhpConvert.E)var37.get(var52);
               String var29 = sixtm.Json.str(var45, "evenement");
               String var30 = this.id("tr");
               sixtm.RhpConvert.E var31 = var53.add(
                  new sixtm.RhpConvert.E("transition", "xmi:type", "uml:Transition", "xmi:id", var30, "visibility", "public", "source", var46, "target", var47)
               );
               if (!var29.isEmpty()) {
                  var31.add(
                     new sixtm.RhpConvert.E("trigger", "xmi:type", "uml:Trigger", "xmi:id", this.id("tg"), "visibility", "public", "event", this.event(var29))
                  );
               }

               var42.add(new String[]{var30, var46, var47, var29});
               this.stat("transitions");
            }
         }

         this.stat("machines à états");
         return new Object[]{var5, var7, var33, var42, var35, var43, var40};
      }
   }

   Object[] interaction(String var1, String var2, List<String> var3, List<Object> var4) {
      String var5 = this.id("it");
      sixtm.RhpConvert.E var6 = this.el.get(var1);
      sixtm.RhpConvert.E var7 = var6.add(new sixtm.RhpConvert.E("ownedBehavior", "xmi:type", "uml:Interaction", "xmi:id", var5, "name", var2));
      this.el.put(var5, var7);
      this.nameOf.put(var5, var2);
      if ("uml:UseCase".equals(var6.type()) && var6.a.get("classifierBehavior") == null) {
         var6.a.put("classifierBehavior", var5);
      }

      ArrayList<String> var8 = new ArrayList<>();

      for (String var10 : var3) {
         String var11 = this.who(var10, true);
         if (var11 != null && !var8.contains(var11)) {
            var8.add(var11);
         }
      }

      for (Object var28 : var4) {
         for (String var14 : new String[]{sixtm.Json.str(var28, "de"), sixtm.Json.str(var28, "vers")}) {
            String var15 = this.who(var14, true);
            if (var15 != null && !var8.contains(var15)) {
               var8.add(var15);
            }
         }
      }

      if (var8.remove(this.sysId)) {
         var8.add(Math.min(1, var8.size()), this.sysId);
      }

      LinkedHashMap var27 = new LinkedHashMap();
      ArrayList<String[]> var29 = new ArrayList<>();

      for (String var33 : (Iterable<String>)(Iterable)(var8)) {
         String var37 = this.id("lp");
         sixtm.RhpConvert.E var41 = var7.add(
            new sixtm.RhpConvert.E("ownedAttribute", "xmi:type", "uml:Property", "xmi:id", var37, "visibility", "public", "type", var33)
         );
         this.el.put(var37, var41);
      }

      int var32 = 0;

      for (sixtm.RhpConvert.E var38 : new ArrayList<>(var7.kids)) {
         if ("ownedAttribute".equals(var38.tag)) {
            String var42 = this.id("ll");
            sixtm.RhpConvert.E var44 = new sixtm.RhpConvert.E(
               "lifeline", "xmi:type", "uml:Lifeline", "xmi:id", var42, "visibility", "public", "represents", var38.id()
            );
            var27.put((String)var8.get(var32), var44);
            this.el.put(var42, var44);
            var29.add(new String[]{var42, (String)var8.get(var32)});
            var32++;
         }
      }

      for (sixtm.RhpConvert.E var39 : (Iterable<sixtm.RhpConvert.E>)(Iterable)(var27.values())) {
         var7.add(var39);
      }

      ArrayList var36 = new ArrayList();
      ArrayList<RhpConvert.E> var40 = new ArrayList<>();
      ArrayList<String[]> var43 = new ArrayList<>();

      for (Object var16 : var4) {
         String var17 = this.who(sixtm.Json.str(var16, "de"), false);
         String var18 = this.who(sixtm.Json.str(var16, "vers"), false);
         String var19 = sixtm.Json.str(var16, "message");
         if (var17 != null && var18 != null && var27.containsKey(var17) && var27.containsKey(var18) && !var19.isEmpty()) {
            String var20 = this.id("ms");
            String var21 = this.id("mo");
            String var22 = this.id("mo");
            sixtm.RhpConvert.E var23 = new sixtm.RhpConvert.E(
               "fragment", "xmi:type", "uml:MessageOccurrenceSpecification", "xmi:id", var21, "visibility", "public", "message", var20
            );
            var23.add(new sixtm.RhpConvert.E("covered", "xmi:idref", ((sixtm.RhpConvert.E)var27.get(var17)).id()));
            sixtm.RhpConvert.E var24 = new sixtm.RhpConvert.E(
               "fragment", "xmi:type", "uml:MessageOccurrenceSpecification", "xmi:id", var22, "visibility", "public", "message", var20
            );
            var24.add(new sixtm.RhpConvert.E("covered", "xmi:idref", ((sixtm.RhpConvert.E)var27.get(var18)).id()));
            var36.add(var23);
            var36.add(var24);
            ((sixtm.RhpConvert.E)var27.get(var17)).add(new sixtm.RhpConvert.E("coveredBy", "xmi:idref", var21));
            ((sixtm.RhpConvert.E)var27.get(var18)).add(new sixtm.RhpConvert.E("coveredBy", "xmi:idref", var22));
            sixtm.RhpConvert.E var25 = new sixtm.RhpConvert.E(
               "message",
               "xmi:type",
               "uml:Message",
               "xmi:id",
               var20,
               "name",
               var19,
               "visibility",
               "public",
               "messageSort",
               "asynchSignal",
               "receiveEvent",
               var22,
               "sendEvent",
               var21
            );
            var40.add(var25);
            this.el.put(var20, var25);
            var43.add(new String[]{var20, ((sixtm.RhpConvert.E)var27.get(var17)).id(), ((sixtm.RhpConvert.E)var27.get(var18)).id(), var19});
            this.stat("messages");
         }
      }

      for (sixtm.RhpConvert.E var48 : (Iterable<sixtm.RhpConvert.E>)(Iterable)(var36)) {
         var7.add(var48);
      }

      for (sixtm.RhpConvert.E var49 : (Iterable<sixtm.RhpConvert.E>)(Iterable)(var40)) {
         var7.add(var49);
      }

      this.stat("scénarios");
      return new Object[]{var5, var29, var43};
   }

   void diagram(sixtm.CdcGen.D var1, String var2, String var3, String var4, String var5, String var6, String var7, String var8) {
      if (this.old != null) {
         boolean fresh = false;
         for (String u : var1.used) if (!this.old.byId.containsKey(u)) fresh = true;
         if (!fresh) return;
         if (this.oldDia.contains(norm(var2))) var2 = var2 + " (complété par l'IA)";
      }
      String var9 = this.id("dg");
      ArrayList<Object> var10 = new ArrayList<>();
      double var11 = 400.0;
      double var13 = 300.0;

      for (double[] var16 : var1.box.values()) {
         var11 = Math.max(var11, var16[0] + var16[2]);
         var13 = Math.max(var13, var16[1] + var16[3]);
      }

      for (Matcher var21 = Pattern.compile("<geometry>([\\d\\-.]+), ([\\d\\-.]+), ([\\d\\-.]+), ([\\d\\-.]+)</geometry>")
            .matcher(String.join("\n", var1.views));
         var21.find();
         var13 = Math.max(var13, Double.parseDouble(var21.group(2)) + Double.parseDouble(var21.group(4)))
      ) {
         var11 = Math.max(var11, Double.parseDouble(var21.group(1)) + Double.parseDouble(var21.group(3)));
      }

      var10.add(
         "<mdElement elementClass='DiagramFrame' xmi:id='"
            + var1.vid()
            + "'>\n\t<elementID xmi:idref='"
            + var9
            + "'/>\n\t<geometry>"
            + sixtm.RhpDiagrams.geo(5.0, 5.0, var11 + 35.0, var13 + 35.0)
            + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<mdOwnedViews/>\n</mdElement>"
      );
      var10.addAll(var1.views);
      String var22 = "BINARY-" + UUID.randomUUID();
      StringBuilder var17 = new StringBuilder("<?xml version='1.0' encoding='UTF-8'?>\n\n<mdOwnedViews>\n");

      for (String var19 : (Iterable<String>)(Iterable)(var10)) {
         var17.append('\t').append(sixtm.RhpDiagrams.ind(var19, "\t")).append('\n');
      }

      var17.append("</mdOwnedViews>\n");
      this.bins.put(var22, var17.toString().getBytes(StandardCharsets.UTF_8));
      StringBuilder var23 = new StringBuilder();

      for (String var20 : var1.used) {
         var23.append("\n\t\t\t\t<usedObjects href='#").append(var20).append("'/>");
      }

      for (String var27 : var1.used) {
         var23.append("\n\t\t\t\t<usedElements>").append(var27).append("</usedElements>");
      }

      String var26 = "<ownedDiagram xmi:type='uml:Diagram' xmi:id='"
         + var9
         + "' name='"
         + sixtm.RhpConvert.esc(var2)
         + "' visibility='public'"
         + (var7 != null ? " context='" + var7 + "'" : "")
         + " ownerOfDiagram='"
         + var6
         + "'>\n\t<xmi:Extension extender='MagicDraw UML 19.0'>\n\t\t<diagramRepresentation>\n\t\t\t<diagram:DiagramRepresentationObject ID='"
         + this.id("dro")
         + "' initialFrameSizeSet='true' requiredFeature='"
         + var5
         + "' type='"
         + var3
         + "' umlType='"
         + var4
         + "' xmi:id='"
         + this.id("dr")
         + "' xmi:version='2.0' xmlns:binary='http://www.nomagic.com/ns/cameo/client/binary/1.0' xmlns:diagram='http://www.nomagic.com/ns/magicdraw/core/diagram/1.0' xmlns:xmi='http://www.omg.org/XMI' xmlns:xsi='http://www.w3.org/2001/XMLSchema-instance'>\n\t\t\t\t<diagramContents contentHash='"
         + UUID.randomUUID()
         + "' exporterName='MagicDraw UML' exporterVersion='19.0 v9' xmi:id='"
         + this.id("dc")
         + "'>\n\t\t\t\t\t<binaryObject streamContentID='"
         + var22
         + "' xmi:id='"
         + this.id("bo")
         + "' xsi:type='binary:StreamIdentityBinaryObject'/>"
         + var23
         + "\n\t\t\t\t</diagramContents>\n\t\t\t</diagram:DiagramRepresentationObject>\n\t\t</diagramRepresentation>\n\t</xmi:Extension>\n</ownedDiagram>";
      this.diaOf.computeIfAbsent(var6, var0 -> new ArrayList<>()).add(var26);
      this.apps.add("\t<MagicDraw_Profile:DiagramInfo xmi:id='" + this.id("di") + "' base_Diagram='" + var9 + "' Author='6TM' Last_modified_by='6TM'/>");
      if (var8 != null) {
         this.ie(var8, "base_Diagram", var9);
      }

      this.stat("diagrammes");
   }

    static double reqH(String string, String string2, double d) {
        int n = (int)Math.max(20.0, (d - 16.0) / 6.3);
        int n2 = 3 + (int)Math.ceil((double)string.length() / (double)n) + (int)Math.ceil((double)Math.max(1, string2.length()) / (double)n);
        return Math.max(84, 14 * n2 + 14);
    }

    static double blockW(String string) {
        return Math.max(150.0, (double)string.length() * 7.5 + 30.0);
    }

    static double actorW(String string) {
        return Math.max(70.0, Math.min(160.0, (double)string.length() * 6.5));
    }

    static double ucW(String string) {
        return Math.max(150.0, Math.min(240.0, (double)string.length() * 6.4 + 40.0));
    }

    double reqBox(D d, String string, double d2, double d3, double d4) {
        double d5 = CdcGen.reqH(this.nameOf.getOrDefault(string, ""), this.reqText.getOrDefault(string, ""), d4);
        d.shape("Class", string, d2, d3, d4, d5);
        return d5;
    }

    String relIdOf(String string, String string2, String string3) {
        return this.relId.get(string + ">" + string2 + ">" + string3);
    }

   void diagrams() {
      List var1 = sixtm.Json.list(this.S, "phases");
      ArrayList var2 = new ArrayList();

      for (Object var4 : var1) {
         String var5 = cap(sixtm.Json.str(var4, "nom"));
         if (!var5.isEmpty()) {
            var2.add(var5);
         }
      }

      String var55 = this.findReq("Finalité", "EF00");
      String var56 = this.findReq("Mission", "EF01");
      sixtm.CdcGen.D var57 = new sixtm.CdcGen.D();
      if (this.problemId != null) {
         var57.shape("Comment", this.problemId, 30.0, 50.0, 300.0, Math.max(70.0, 40.0 + (double)sixtm.Json.str(this.S, "probleme").length() / 45.0 * 14.0));
      }

      if (var55 != null) {
         this.reqBox(var57, var55, 430.0, 50.0, 330.0);
      }

      var57.shape("Class", this.sysId, 30.0, 300.0, blockW(this.sys), 90.0);
      if (var56 != null) {
         this.reqBox(var57, var56, 430.0, 300.0, 330.0);
      }

      if (this.problemId != null) {
         var57.anchor(this.problemId, var55 != null ? var55 : this.sysId);
      }

      if (var56 != null) {
         var57.stereoLink("Dependency", this.relIdOf(this.sysId, var56, "Satisfy"), this.sysId, var56, "satisfy");
      }

      if (var56 != null && var55 != null) {
         var57.stereoLink("Dependency", this.relIdOf(var56, var55, "DeriveReqt"), var56, var55, "deriveReqt");
      }

      this.diagram(
         var57,
         "PFMS",
         "Requirement Diagram",
         "Class Diagram",
         "com.nomagic.requirements#Cameo Requirements Modeler;UML_Standard_Profile.mdzip;MD Customization for Requirements.mdzip",
         this.PKG_DEF,
         null,
         "RD-PFMS"
      );
      if (!var2.isEmpty() && !this.oldSm(true)) {
         Object[] var58 = this.stateMachine("Cycle de vie", new ArrayList<>(var2), (String)var2.get(0), sixtm.Json.list(this.S, "transitions_phases"));
         this.stmDiagram(var58, "Cycle de vie", "STMD-Cycle de vie", true);
      }

      for (String var6 : (Iterable<String>)(Iterable)(var2)) {
         sixtm.CdcGen.D var7 = new sixtm.CdcGen.D();
         ArrayList var8 = new ArrayList();
         ArrayList var9 = new ArrayList();

         for (String var11 : this.actor.values()) {
            if (this.inPhase(var11, var6, var2)) {
               var8.add(var11);
            }
         }

         for (String var89 : this.ext.values()) {
            if (this.inPhase(var89, var6, var2)) {
               var9.add(var89);
            }
         }

         if (!var8.isEmpty() || !var9.isEmpty()) {
            int var82 = Math.max(var8.size(), var9.size());
            double var90 = (double)Math.max(260, var82 * 110);
            double var13 = blockW(this.sys);
            double var15 = 380.0;
            double var17 = 60.0 + var90 / 2.0 - 45.0;
            var7.shape("Class", this.sysId, var15, var17, var13, 90.0);

            for (int var19 = 0; var19 < var8.size(); var19++) {
               String var20 = (String)var8.get(var19);
               double var21 = actorW(this.nameOf.get(var20));
               var7.shape("Actor", var20, (double)(60 + var19 % 2 * 40), 60.0 + (double)var19 * (var90 / (double)Math.max(1, var8.size())) + 10.0, var21, 80.0);
            }

            double var123 = var15 + var13 + 220.0;

            for (int var129 = 0; var129 < var9.size(); var129++) {
               String var22 = (String)var9.get(var129);
               var7.shape(
                  "Class", var22, var123, 60.0 + (double)var129 * (var90 / (double)Math.max(1, var9.size())) + 10.0, blockW(this.nameOf.get(var22)), 80.0
               );
            }

            for (String var135 : (Iterable<String>)(Iterable)(var8)) {
               String[] var23 = this.assocSys.get(var135);
               if (var23 == null) {
                  // acteur ou système externe apparu après coup (cité seulement dans un cas d'utilisation ou un scénario)
                  var23 = this.association(this.actor.containsValue(var135) ? this.PKG_PP : this.PKG_EXT, this.sysId, var135, this.relOf.get(var135));
                  this.assocSys.put(var135, var23);
               }
               var7.assoc(var23[0], var23[1], var23[2], this.sysId, var135, this.relOf.get(var135));
            }

            for (String var136 : (Iterable<String>)(Iterable)(var9)) {
               String[] var138 = this.assocSys.get(var136);
               if (var138 == null) {
                  // acteur ou système externe apparu après coup (cité seulement dans un cas d'utilisation ou un scénario)
                  var138 = this.association(this.actor.containsValue(var136) ? this.PKG_PP : this.PKG_EXT, this.sysId, var136, this.relOf.get(var136));
                  this.assocSys.put(var136, var138);
               }
               var7.assoc(var138[0], var138[1], var138[2], this.sysId, var136, this.relOf.get(var136));
            }

            this.diagram(
               var7,
               "Contexte " + phaseLabel(var6),
               "SysML Block Definition Diagram",
               "Class Diagram",
               "com.nomagic.magicdraw.plugins.impl.sysml#SysML;MD_customization_for_SysML.mdzip;UML_Standard_Profile.mdzip",
               this.PKG_DEF,
               null,
               "BDD-Contexte"
            );
         }
      }

      if (!this.concepts.isEmpty()) {
         var57 = new sixtm.CdcGen.D();
         double var62 = 50.0;
         double var73 = 160.0;
         ArrayList var83 = new ArrayList();

         for (String[] var12 : this.concepts) {
            double var101 = Math.max(42.0, 16.0 + 14.0 * Math.ceil((double)var12[0].length() * 6.6 / (var73 - 16.0)));
            double var112 = 0.0;
            if (var12[1] != null) {
               String var116 = this.el.get(var12[1]).a.get("body");
               var112 = Math.max(52.0, 30.0 + 14.0 * Math.ceil((double)var116.length() * 6.3 / 260.0));
            }

            double var117 = Math.max(var101, var112);
            var83.add(new double[]{var62, var101, var112, var117});
            var62 += var117 + 30.0;
         }

         double var92 = 90.0;
         double var102 = Math.max(50.0, (var62 - 30.0) / 2.0 - var92 / 2.0 + 25.0);
         var57.shape("Class", this.sysId, 30.0, var102, blockW(this.sys), var92);
         double var113 = 30.0 + blockW(this.sys) + 70.0;
         double var118 = var113 + var73 + 90.0;

         for (int var124 = 0; var124 < this.concepts.size(); var124++) {
            String[] var127 = this.concepts.get(var124);
            double[] var132 = (double[])var83.get(var124);
            String var137 = "note:" + var124;
            String var139 = var57.vid();
            String var24 = var57.vid();
            double var25 = var132[0] + (var132[3] - var132[1]) / 2.0;
            var57.view.put(var137, var139);
            var57.box.put(var137, new double[]{var113, var25, var73, var132[1]});
            var57.views
               .add(
                  "<mdElement elementClass='Note' xmi:id='"
                     + var139
                     + "'>\n\t<elementID xmi:idref='"
                     + this.sysId
                     + "'/>\n\t<geometry>"
                     + sixtm.RhpDiagrams.geo(var113, var25, var73, var132[1])
                     + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES2'/>\n\t<mdOwnedViews/>\n\t<text>"
                     + sixtm.RhpConvert.esc(var127[0])
                     + "</text>\n\t<active xmi:idref='"
                     + var24
                     + "'/>\n</mdElement>"
               );
            List var27 = var57.pts(this.sysId, var137, 0.0);
            var57.views
               .add(
                  "<mdElement elementClass='NoteAnchor' xmi:id='"
                     + var24
                     + "'>\n\t<linkFirstEndID xmi:idref='"
                     + var57.view.get(this.sysId)
                     + "'/>\n\t<linkSecondEndID xmi:idref='"
                     + var139
                     + "'/>\n\t<geometry>"
                     + sixtm.RhpDiagrams.pgeo(var27)
                     + "</geometry>\n</mdElement>"
               );
            if (var127[1] != null) {
               var57.shape("Comment", var127[1], var118, var132[0] + (var132[3] - var132[2]) / 2.0, 280.0, var132[2]);
               var57.path("NoteAnchor", null, var137, var127[1], var57.pts(var137, var127[1], 0.0), null);
            }
         }

         this.diagram(
            var57,
            "Concepts système",
            "SysML Block Definition Diagram",
            "Class Diagram",
            "com.nomagic.magicdraw.plugins.impl.sysml#SysML;MD_customization_for_SysML.mdzip;UML_Standard_Profile.mdzip",
            this.PKG_DEF,
            null,
            "BDD-Concepts"
         );
      }

      LinkedHashMap<String,List<String>> var61 = new LinkedHashMap();

      for (String var68 : this.uc.values()) {
         String var74 = this.ucPhaseName.getOrDefault(var68, matchPhase(this.ucPhase.get(var68), var2));
         var61.computeIfAbsent(var74, var0 -> new ArrayList<>()).add(var68);
      }

      for (Entry var69 : (Iterable<Entry>)(Iterable)(var61.entrySet())) {
         sixtm.CdcGen.D var75 = new sixtm.CdcGen.D();
         List var78 = (List)var69.getValue();
         LinkedHashMap<String,List<String>> var84 = new LinkedHashMap();
         LinkedHashMap<String,List<String>> var93 = new LinkedHashMap();
         HashSet var98 = new HashSet();

         for (String[] var14 : this.includes) {
            if (var78.contains(var14[1]) && var78.contains(var14[2]) && !var98.contains(var14[2])) {
               var84.computeIfAbsent(var14[1], var0 -> new ArrayList<>()).add(var14[2]);
               var98.add(var14[2]);
            }
         }

         for (String[] var108 : this.extendsL) {
            if (var78.contains(var108[1]) && var78.contains(var108[2]) && !var98.contains(var108[1])) {
               var93.computeIfAbsent(var108[2], var0 -> new ArrayList<>()).add(var108[1]);
               var98.add(var108[1]);
            }
         }

         ArrayList var105 = new ArrayList();

         for (String var114 : (Iterable<String>)(Iterable)(var78)) {
            if (!var98.contains(var114)) {
               var105.add(var114);
            }
         }

         if (var105.isEmpty()) {
            var105.add((String)var78.get(0));
         }

         LinkedHashMap var110 = new LinkedHashMap();
         // place en haut du cadre pour centrer la pile d'acteurs / de systèmes externes sur le cas principal
         Set<String> sideA = new HashSet<>(), sideE = new HashSet<>();
         for (String[] ua : this.ucAssoc) if (var78.contains(ua[4])) (this.actor.containsValue(ua[3]) ? sideA : sideE).add(ua[3]);
         double stackA = sideA.size() * 98.0 - 18.0, stackE = sideE.size() * 88.0 - 18.0;
         double var115 = Math.max(0.0, Math.max(stackA, stackE) / 2.0 - 50.0);

         for (String var18 : (Iterable<String>)(Iterable)(var105)) {
            List var125 = var84.getOrDefault(var18, List.of());
            List var128 = var93.getOrDefault(var18, List.of());
            double var133 = Math.max(190.0, ucW(this.nameOf.get(var18)) * 1.15);
            double var140 = var125.isEmpty() && var128.isEmpty() ? 62.0 : 96.0;
            double var30 = 0.0;
            double var32 = var115;
            var110.put(var18, new double[]{var30, var32, var133, var140});
            // cas inclus puis cas d'extension : une rangée sous le cas principal (deux rangées décalées au-delà de 6).
            // Les traits partent en éventail du cas principal sans traverser d'autre bulle, et ceux des
            // acteurs (à gauche) et des systèmes externes (à droite) passent au-dessus de la rangée.
            List<String> kids = new ArrayList<>(var125);
            kids.addAll(var128);
            // les cas reliés à un acteur vont à gauche, ceux reliés à un système externe à droite : leurs traits ne croisent pas les autres bulles
            Map<String, Integer> side = new HashMap<>();
            Set<String> onParent = new HashSet<>();
            for (String[] ua : this.ucAssoc) if (ua[4].equals(var18)) onParent.add(ua[3]);
            for (String[] ua : this.ucAssoc) if (kids.contains(ua[4]) && !onParent.contains(ua[3])) side.merge(ua[4], this.actor.containsValue(ua[3]) ? -1 : 1, Integer::sum); // seuls les traits réellement dessinés
            kids.sort(Comparator.comparingInt(k -> Integer.signum(side.getOrDefault(k, 0))));
            int nk = kids.size();
            int perRow = nk <= 6 ? nk : (nk + 1) / 2;
            for (int r0 = 0; r0 * Math.max(1, perRow) < nk; r0++) {
               List<String> row = kids.subList(r0 * perRow, Math.min(nk, (r0 + 1) * perRow));
               double tot = -40.0;
               for (String k : row) tot += Math.max(150.0, ucW(this.nameOf.get(k))) + 40.0;
               double kx = var30 - tot / 2.0 + (r0 % 2 == 1 ? 60.0 : 0.0);
               double ky = var32 + var140 / 2.0 + 120.0 + r0 * 100.0;
               for (String k : row) {
                  double w = Math.max(150.0, ucW(this.nameOf.get(k)));
                  var110.put(k, new double[]{kx + w / 2.0, ky, ucW(this.nameOf.get(k)), 56.0});
                  kx += w + 40.0;
               }
            }

            double var166 = 0.0;

            for (double[] var37 : (Iterable<double[]>)(Iterable)(var110.values())) {
               var166 = Math.max(var166, var37[1] + var37[3] / 2.0);
            }

            var115 = var166 + 90.0;
         }

         for (String var122 : (Iterable<String>)(Iterable)(var78)) {
            if (!var110.containsKey(var122)) {
               var110.put(var122, new double[]{0.0, var115, ucW(this.nameOf.get(var122)), 56.0});
               var115 += 80.0;
            }
         }

         double var121 = 1.0E9;
         double var126 = 1.0E9;
         double var134 = -1.0E9;
         double var141 = -1.0E9;

         for (double[] var145 : (Iterable<double[]>)(Iterable)(var110.values())) {
            var121 = Math.min(var121, var145[0] - var145[2] / 2.0);
            var126 = Math.min(var126, var145[1] - var145[3] / 2.0);
            var134 = Math.max(var134, var145[0] + var145[2] / 2.0);
            var141 = Math.max(var141, var145[1] + var145[3] / 2.0);
         }

         HashSet var144 = new HashSet(var105);
         HashMap var146 = new HashMap();

         for (Entry var150 : (Iterable<Entry>)(Iterable)(var84.entrySet())) {
            for (String var158 : (Iterable<String>)(Iterable)((List)var150.getValue())) {
               var146.put(var158, (String)var150.getKey());
            }
         }

         for (Entry var151 : (Iterable<Entry>)(Iterable)(var93.entrySet())) {
            for (String var159 : (Iterable<String>)(Iterable)((List)var151.getValue())) {
               var146.put(var159, (String)var151.getKey());
            }
         }

         HashSet var149 = new HashSet();

         for (String[] var155 : this.ucAssoc) {
            var149.add(var155[3] + ">" + var155[4]);
         }

         ArrayList var153 = new ArrayList();

         for (String[] var160 : this.ucAssoc) {
            if (var78.contains(var160[4])) {
               String var31 = (String)var146.get(var160[4]);
               if (var31 == null || !var149.contains(var160[3] + ">" + var31)) {
                  var153.add(var160);
               }
            }
         }

         ArrayList var157 = new ArrayList();
         ArrayList var161 = new ArrayList();
         ArrayList var162 = new ArrayList();
         HashMap<String,Double> var163 = new HashMap();

         for (String[] var167 : (Iterable<String[]>)(Iterable)(var153)) {
            String var169 = var167[3];
            double var171 = ((double[])var110.get(var167[4]))[1];
            var163.merge(var169, var171, (var0, var1x) -> (var0 + var1x) / 2.0);
            if (this.actor.containsValue(var169)) {
               if (!var157.contains(var169)) {
                  var157.add(var169);
               }
            } else if (!var161.contains(var169) && !var162.contains(var169)) {
               if (var144.contains(var167[4]) && var161.size() < 2 && !var105.isEmpty()) {
                  var161.add(var169);
               } else {
                  var162.add(var169);
               }
            }
         }

         double var164 = 300.0 - var121;
         double var170 = 110.0 - var126;
         double var172 = var121 + var164 - 40.0;
         double var39 = var126 + var170 - 50.0;
         double var41 = var134 - var121 + 80.0;
         double var43 = var141 - var126 + 85.0;
         BiFunction<List<String>,double[],Map<String,double[]>> var45 = (var6x, var7x) -> {
            LinkedHashMap<String,double[]> var8x = new LinkedHashMap();
            var6x.sort(Comparator.comparingDouble(var1xx -> var163.getOrDefault(var1xx, 0.0)));
            double var9x = -1.0E9;

            for (String var12x : var6x) {
               boolean var13x = this.actor.containsValue(var12x);
               double var14x = var13x ? 80.0 : 70.0;
               double var16 = var13x ? actorW(this.nameOf.get(var12x)) : blockW(this.nameOf.get(var12x));
               double var18x = Math.max(var163.getOrDefault(var12x, 0.0) + var170 - var14x / 2.0, var9x + 18.0);
               var18x = Math.max(var18x, var39);
               var8x.put(var12x, new double[]{var7x[0] < 0.0 ? -var7x[0] - var16 : var7x[0], var18x, var16, var14x});
               var9x = var18x + var14x;
            }

            // pile centrée sur les cas d'utilisation reliés (au lieu de pendre vers le bas)
            if (!var8x.isEmpty()) {
               double top = 1.0E9, tmin = 1.0E9, tmax = -1.0E9;
               for (Map.Entry<String, double[]> en : var8x.entrySet()) {
                  top = Math.min(top, en.getValue()[1]);
                  double tg = var163.getOrDefault(en.getKey(), 0.0) + var170;
                  tmin = Math.min(tmin, tg);
                  tmax = Math.max(tmax, tg);
               }
               double shift = Math.min((top + var9x) / 2.0 - (tmin + tmax) / 2.0, top - var39);
               if (shift > 0) for (double[] g : var8x.values()) g[1] -= shift;
            }
            return var8x;
         };
         ArrayList var46 = new ArrayList(var157);
         ArrayList var47 = new ArrayList(var161);
         var47.addAll(var162);
         Map var48 = (Map)var45.apply(var46, new double[]{-(var172 - 50.0)});
         Map var49 = (Map)var45.apply(var47, new double[]{var172 + var41 + 60.0});
         String var50 = this.ucPkg.get(var69.getKey());
         var75.sink = new ArrayList<>();

         for (String var52 : (Iterable<String>)(Iterable)(var78)) {
            double[] var53 = (double[])var110.get(var52);
            var75.shape("UseCase", var52, var53[0] + var164 - var53[2] / 2.0, var53[1] + var170 - var53[3] / 2.0, var53[2], var53[3]);
         }

         for (String[] var176 : this.includes) {
            if (var78.contains(var176[1]) && var78.contains(var176[2])) {
               var75.stereoLink("Include", var176[0], var176[1], var176[2], "include");
            }
         }

         for (String[] var177 : this.extendsL) {
            if (var78.contains(var177[1]) && var78.contains(var177[2])) {
               var75.stereoLink("Extend", var177[0], var177[1], var177[2], "extend");
            }
         }

         List var175 = var75.sink;
         var75.sink = var75.views;
         if (var50 != null) {
            var75.shapeKids("Package", var50, var172, var39, var41, var43, var175);
         } else {
            var75.views.addAll(var175);
         }

         for (Entry var182 : (Iterable<Entry>)(Iterable)(var48.entrySet())) {
            double[] var54 = (double[])var182.getValue();
            var75.shape(this.actor.containsValue(var182.getKey()) ? "Actor" : "Class", (String)var182.getKey(), var54[0], var54[1], var54[2], var54[3]);
         }

         for (Entry var183 : (Iterable<Entry>)(Iterable)(var49.entrySet())) {
            double[] var186 = (double[])var183.getValue();
            var75.shape("Class", (String)var183.getKey(), var186[0], var186[1], var186[2], var186[3]);
         }

         for (String[] var184 : (Iterable<String[]>)(Iterable)(var153)) {
            var75.assoc(var184[0], var184[1], var184[2], var184[3], var184[4], null);
         }

         String var181 = norm((String)var69.getKey());
         String var185 = var181.contains("exploit") || var181.contains("utilis")
            ? "UCD-Exploitation"
            : (
               !var181.contains("mainten") && !var181.contains("support")
                  ? (!var181.contains("retrait") && !var181.contains("fin") ? null : "UCD-Retrait")
                  : "UCD-Support"
            );
         this.diagram(
            var75,
            "CU " + phaseLabel((String)var69.getKey()),
            "SysML Use Case Diagram",
            "Use Case Diagram",
            "com.nomagic.magicdraw.plugins.impl.sysml#SysML;MD_customization_for_SysML.mdzip;UML_Standard_Profile.mdzip",
            this.PKG_DEF,
            null,
            var185
         );
      }

      sixtm.CdcGen.D var65 = new sixtm.CdcGen.D();
      double var70 = 50.0;
      ArrayList var79 = new ArrayList();

      for (Entry var94 : this.req.entrySet()) {
         String var99 = this.reqCat.get(var94.getValue());
         if (var99.startsWith("fonct") || var99.startsWith("mission")) {
            var79.add((String)var94.getValue());
         }
      }

      for (String var95 : (Iterable<String>)(Iterable)(var79)) {
         String var100 = null;

         for (Entry var111 : this.ucReq.entrySet()) {
            if (((String)var111.getValue()).equals(var95)) {
               var100 = (String)var111.getKey();
            }
         }

         double var107 = this.reqBox(var65, var95, 330.0, var70, 440.0);
         if (var100 != null) {
            var65.shape("UseCase", var100, 30.0, var70 + var107 / 2.0 - 31.0, ucW(this.nameOf.get(var100)), 62.0);
            var65.stereoLink("Dependency", this.relIdOf(var100, var95, "Refine"), var100, var95, "refine");
         }

         var70 += var107 + 25.0;
      }

      if (!var79.isEmpty()) {
         this.diagram(
            var65,
            "DE Exigences fonctionnelles",
            "Requirement Diagram",
            "Class Diagram",
            "com.nomagic.requirements#Cameo Requirements Modeler;UML_Standard_Profile.mdzip;MD Customization for Requirements.mdzip",
            this.PKG_DEF,
            null,
            "RD-Exigences fonctionnelles"
         );
      }

      for (Object var71 : sixtm.Json.list(this.S, "scenarios")) {
         String var76 = this.reqRef(sixtm.Json.str(var71, "exigence"));
         if (var76 != null || sdName != null) {
            String var80 = this.sysId;

            if (var76 != null) {
               for (Entry var96 : this.ucReq.entrySet()) {
                  if (((String)var96.getValue()).equals(var76)) {
                     var80 = (String)var96.getKey();
                  }
               }
            }
            if (sdOwner != null) {
               var80 = sdOwner;
            }

            String var88 = sdName != null ? sdName : "DS " + this.nameOf.getOrDefault(var76, sixtm.Json.str(var71, "exigence"));
            if (sdName == null && this.oldSd(this.nameOf.getOrDefault(var76, "")) || sixtm.Json.list(var71, "messages").isEmpty()) {
               continue;
            }
            Object[] var97 = this.interaction(var80, var88, sixtm.Json.strs(var71, "participants"), sixtm.Json.list(var71, "messages"));
            this.sdDiagram(var97, var88);
         }
      }

      Map var67 = sixtm.Json.map(this.S, "etats_systeme");
      List var72 = sixtm.Json.list(var67, "etats");
      if (!var72.isEmpty() && !this.oldSm(false)) {
         Object[] var77 = this.stateMachine("Etats système", var72, sixtm.Json.str(var67, "etat_initial"), sixtm.Json.list(var67, "transitions"));
         this.internalActs(var77, var72);
         this.stmDiagram(var77, "DSTM Etats système", "STMD-Etats systeme", false);
      }
   }

    List<String> phaseList() {
        ArrayList<String> arrayList = new ArrayList<String>();
        Iterator<Object> iterator = Json.list(this.S, "phases").iterator();
        while (iterator.hasNext()) {
            Object object = iterator.next();
            String string = CdcGen.cap(Json.str(object, "nom"));
            if (string.isEmpty()) continue;
            arrayList.add(string);
        }
        return arrayList;
    }

    boolean inPhase(String string, String string2, List<String> list) {
        String string3;
        String string4;
        List list2 = this.phasesOf.getOrDefault(string, List.of());
        if (list2.isEmpty()) {
            if (CdcGen.norm(string2).contains("exploit")) return true;
            if (list.indexOf(string2) == Math.min(1, list.size() - 1)) return true;
            return false;
        }
        Iterator iterator = list2.iterator();
        do {
            if (!iterator.hasNext()) return false;
            String string5 = (String)iterator.next();
            string3 = CdcGen.norm(string5);
            if (string3.equals(string4 = CdcGen.norm(string2))) return true;
            if (string3.contains(string4)) return true;
        } while (!string4.contains(string3));
        return true;
    }

    static String matchPhase(String string, List<String> list) {
        String string2;
        String string3 = CdcGen.norm(string);
        for (String string4 : list) {
            if (string3.isEmpty()) continue;
            if (CdcGen.norm(string4).equals(string3)) return string4;
            if (CdcGen.norm(string4).contains(string3)) return string4;
            if (!string3.contains(CdcGen.norm(string4))) continue;
            return string4;
        }
        for (String string4 : list) {
            if (!CdcGen.norm(string4).contains("exploit")) continue;
            return string4;
        }
        if (!list.isEmpty()) {
            string2 = list.get(Math.min(1, list.size() - 1));
            return string2;
        }
        if (string == null) return "Exploitation";
        if (string.isBlank()) return "Exploitation";
        string2 = CdcGen.cap(string);
        return string2;
    }

   static String phaseLabel(String var0) {
      String var1 = var0.toLowerCase(Locale.ROOT);
      return !var1.startsWith("en ") && !var1.startsWith("de ") && !var1.startsWith("lors") ? "en " + var1 : var1;
   }

   void stmLayout(
      String var1,
      Map<String, List<String>> var2,
      List<String[]> var3,
      Map<String, String> var4,
      Map<String, String[]> var5,
      String var6,
      Map<String, double[]> var7,
      Map<String, double[]> var8
   ) {
      List var9 = var2.getOrDefault(var1, List.of());

      for (String var11 : (Iterable<String>)(Iterable)(var9)) {
         if (var2.containsKey(var11)) {
            this.stmLayout(var11, var2, var3, var4, var5, var6, var7, var8);
         }
      }

      for (String var42 : (Iterable<String>)(Iterable)(var9)) {
         if (!var2.containsKey(var42)) {
            List<String> varIa = this.stateInt.getOrDefault(var42, List.of());
            double varIw = 0.0;
            for (String varL : varIa) varIw = Math.max(varIw, varL.length() * 6.0 + 24.0);
            var8.put(var42, new double[]{Math.max(Math.max(130.0, varIw), (double)this.nameOf.get(var42).length() * 7.2 + 34.0), varIa.isEmpty() ? 44.0 : 34.0 + 14.0 * varIa.size()});
         }
      }

      if (!var9.isEmpty()) {
         Function<String,String> var41 = var2x -> {
            String var3x = var2x;

            while (var3x != null && !Objects.equals(var4.get(var3x), var1.isEmpty() ? null : var1)) {
               var3x = (String)var4.get(var3x);
            }

            return var3x;
         };
         ArrayList var43 = new ArrayList();

         for (String[] var13 : var3) {
            String var14 = (String)var41.apply(var13[1]);
            String var15 = (String)var41.apply(var13[2]);
            if (var14 != null && var15 != null && !var14.equals(var15) && var9.contains(var14) && var9.contains(var15)) {
               var43.add(new String[]{var14, var15});
            }
         }

         String var44 = var1.isEmpty() ? var6 : (var5.containsKey(var1) ? ((String[])var5.get(var1))[2] : (String)var9.get(0));
         if (var44 == null || !var9.contains(var44)) {
            var44 = (String)var9.get(0);
         }

         LinkedHashMap var45 = new LinkedHashMap();
         ArrayDeque var46 = new ArrayDeque();
         var45.put(var44, 0);
         var46.add(var44);

         while (!var46.isEmpty()) {
            String var47 = (String)var46.poll();

            for (String[] var17 : (Iterable<String[]>)(Iterable)(var43)) {
               if (var17[0].equals(var47) && !var45.containsKey(var17[1])) {
                  var45.put(var17[1], (Integer)var45.get(var47) + 1);
                  var46.add(var17[1]);
               }
            }
         }

         int var48 = 0;

         for (int var52 : (Iterable<Integer>)(Iterable)(var45.values())) {
            var48 = Math.max(var48, var52);
         }

         for (String var53 : (Iterable<String>)(Iterable)(var9)) {
            if (!var45.containsKey(var53)) {
               var45.put(var53, ++var48);
            }
         }

         ArrayList<List<String>> var51 = new ArrayList();

         for (int var54 = 0; var54 <= var48; var54++) {
            var51.add(new ArrayList());
         }

         for (String var18 : (Iterable<String>)(Iterable)(var9)) {
            ((List)var51.get((Integer)var45.get(var18))).add(var18);
         }

         var51.removeIf(List::isEmpty);
         HashMap var56 = new HashMap();

         for (int var57 = 0; var57 < var51.size(); var57++) {
            for (String var20 : (Iterable<String>)(Iterable)((List)var51.get(var57))) {
               var56.put(var20, var57);
            }
         }

         HashMap<Object, Double> var58 = new HashMap<>();

         for (int var59 = 0; var59 < ((List)var51.get(0)).size(); var59++) {
            var58.put((String)((List)var51.get(0)).get(var59), (double)var59);
         }

         for (int var60 = 1; var60 < var51.size(); var60++) {
            List var62 = (List)var51.get(var60);
            HashMap<String, Double> var21 = new HashMap<>();

            for (String var23 : (Iterable<String>)(Iterable)(var62)) {
               double var24 = 0.0;
               int var26 = 0;

               for (String[] var28 : (Iterable<String[]>)(Iterable)(var43)) {
                  String var29 = var28[1].equals(var23) ? var28[0] : (var28[0].equals(var23) ? var28[1] : null);
                  if (var29 != null && (Integer)var56.get(var29) < var60) {
                     var24 += var58.get(var29);
                     var26++;
                  }
               }

               var21.put(var23, var26 == 0 ? 1000.0 + (double)var62.indexOf(var23) : var24 / (double)var26);
            }

            var62.sort(Comparator.comparingDouble(var21::get));
            double var68 = -1.0;

            for (String var25 : (Iterable<String>)(Iterable)(var62)) {
               double var77 = var21.get(var25) >= 1000.0 ? var68 + 1.0 : Math.max((double)Math.round((Double)var21.get(var25)), var68 + 1.0);
               var58.put(var25, var77);
               var68 = var77;
            }
         }

         int var61 = 0;

         for (double var65 : (Iterable<Double>)(Iterable)(var58.values())) {
            var61 = Math.max(var61, (int)var65 + 1);
         }

         double[] var64 = new double[var61];

         for (String var69 : (Iterable<String>)(Iterable)(var9)) {
            int var71 = (int)Math.round((Double)var58.get(var69));
            var64[var71] = Math.max(var64[var71], ((double[])var8.get(var69))[0]);
         }

         double[] var67 = new double[var61];
         double var70 = 0.0;

         for (int var73 = 0; var73 < var61; var73++) {
            var67[var73] = var70;
            var70 += var64[var73] + 90.0;
         }

         int[] var74 = new int[var51.size()];

         for (String[] var78 : (Iterable<String[]>)(Iterable)(var43)) {
            int var79 = (Integer)var56.get(var78[0]);
            int var81 = (Integer)var56.get(var78[1]);

            for (int var82 = Math.min(var79, var81); var82 < Math.max(var79, var81); var82++) {
               var74[var82]++;
            }

            if (var79 == var81) {
               var74[var79]++;
            }
         }

         double var76 = 0.0;
         double var80 = 0.0;
         double var83 = 0.0;

         for (int var31 = 0; var31 < var51.size(); var31++) {
            double var32 = 0.0;

            for (String var35 : (Iterable<String>)(Iterable)((List)var51.get(var31))) {
               var32 = Math.max(var32, ((double[])var8.get(var35))[1]);
            }

            for (String var85 : (Iterable<String>)(Iterable)((List)var51.get(var31))) {
               int var36 = (int)Math.round((Double)var58.get(var85));
               double[] var37 = (double[])var8.get(var85);
               double var38 = var67[var36] + (var64[var36] - var37[0]) / 2.0;
               var7.put(var85, new double[]{var38, var76});
               var80 = Math.max(var80, var38 + var37[0]);
            }

            var83 = var76 + var32;
            var76 += var32 + (double)Math.max(78, 34 + var74[var31] * 16);
         }

         if (!var1.isEmpty()) {
            var8.put(var1, new double[]{Math.max(var80 + 44.0, (double)this.nameOf.get(var1).length() * 7.5 + 40.0), var83 + 30.0 + 52.0 + 22.0});
         } else {
            var8.put("", new double[]{var80, var83});
         }
      }
   }

   void stmDiagram(Object[] var1, String var2, String var3, boolean var4) {
      Map var5 = (Map)var1[2];
      List var6 = (List)var1[3];
      Map var7 = (Map)var1[4];
      Map var8 = (Map)var1[5];
      List var9 = (List)var1[6];
      if (!var5.isEmpty()) {
         sixtm.CdcGen.D var10 = new sixtm.CdcGen.D();
         LinkedHashMap<String, List<String>> var11 = new LinkedHashMap<>();

         for (String var13 : (Iterable<String>)(Iterable)(var9)) {
            var11.computeIfAbsent(var7.get(var13) == null ? "" : (String)var7.get(var13), var0 -> new ArrayList<>()).add(var13);
         }

         ArrayList var25 = new ArrayList(var6.subList(1, var6.size()));
         String var26 = ((String[])var6.get(0))[2];
         HashMap<String, double[]> var14 = new HashMap<>();
         HashMap<String, double[]> var15 = new HashMap<>();
         this.stmLayout("", var11, var25, var7, var8, var26, var14, var15);
         HashMap<String, double[]> var16 = new HashMap<>();
         @SuppressWarnings("unchecked") BiConsumer<String,double[]>[] var17 = new BiConsumer[1];
         var17[0] = (var5x, var6x) -> {
            for (String var8x : var11.getOrDefault(var5x, List.of())) {
               double[] var9x = (double[])var14.get(var8x);
               double[] var10x = (double[])var15.get(var8x);
               double[] var11x = new double[]{var6x[0] + var9x[0], var6x[1] + var9x[1], var10x[0], var10x[1]};
               var16.put(var8x, var11x);
               if (var11.containsKey(var8x)) {
                  var17[0].accept(var8x, new double[]{var11x[0] + 22.0, var11x[1] + 30.0 + 52.0});
               }
            }
         };
         var17[0].accept("", new double[]{70.0, 120.0});
         HashMap<String, String> var18 = new HashMap<>(var7);

         for (String var20 : (Iterable<String>)(Iterable)(var16.keySet())) {
            var10.view.put(var20, var10.vid());
            var10.use(var20);
            var10.box.put(var20, (double[])var16.get(var20));
         }

         for (Entry var29 : (Iterable<Entry>)(Iterable)(var8.entrySet())) {
            String[] var21 = (String[])var29.getValue();
            if (var16.containsKey(var21[2])) {
               double[] var22 = (double[])var16.get(var21[2]);
               var10.view.put(var21[0], var10.vid());
               var10.use(var21[0]);
               var10.box.put(var21[0], new double[]{var22[0] + var22[2] / 2.0 - 9.0, var22[1] - 40.0, 18.0, 18.0});
               var18.put(var21[0], (String)var29.getKey());
            }
         }

         double[] var28 = (double[])var16.get(var26);
         ArrayList<String[]> var30 = new ArrayList<>();
         var30.add((String[])var6.get(0));

         for (String[] var33 : (Iterable<String[]>)(Iterable)(var8.values())) {
            var30.add(new String[]{var33[1], var33[0], var33[2], ""});
         }

         var30.addAll(var25);
         HashMap<String,List<String>> var32 = new HashMap();
         var10.view.put((String)var1[1], var10.vid());
         var10.use((String)var1[1]);
         var10.box.put((String)var1[1], new double[]{var28[0] + var28[2] / 2.0 - 9.0, var28[1] - 62.0, 18.0, 18.0});
         new sixtm.CdcGen.Router(var10, var16, var18, var32).route(var30);
         @SuppressWarnings("unchecked") Function<String,Object>[] var34 = new Function[1];
         var34[0] = var6x -> {
            double[] var7x = var10.box.get(var6x);
            String var8x = var10.view.get(var6x);
            if (!var11.containsKey(var6x)) {
               return "<mdElement elementClass='State' xmi:id='"
                  + var8x
                  + "'>\n\t<elementID xmi:idref='"
                  + var6x
                  + "'/>\n\t<geometry>"
                  + sixtm.RhpDiagrams.geo(var7x[0], var7x[1], var7x[2], var7x[3])
                  + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<mdOwnedViews/>\n</mdElement>";
            } else {
               StringBuilder var9x = new StringBuilder();

               for (String var11x : (Iterable<String>)(Iterable)((List)var11.get(var6x))) {
                  var9x.append("\t\t\t\t").append(sixtm.RhpDiagrams.ind((String)var34[0].apply(var11x), "\t\t\t\t")).append('\n');
               }

               String[] var15x = (String[])var8.get(var6x);
               if (var15x != null && var10.box.containsKey(var15x[0])) {
                  double[] var16x = var10.box.get(var15x[0]);
                  var9x.append("\t\t\t\t<mdElement elementClass='PseudoState' xmi:id='")
                     .append(var10.view.get(var15x[0]))
                     .append("'>\n\t\t\t\t\t<elementID xmi:idref='")
                     .append(var15x[0])
                     .append("'/>\n\t\t\t\t\t<geometry>")
                     .append(sixtm.RhpDiagrams.geo(var16x[0], var16x[1], 18.0, 18.0))
                     .append("</geometry>\n\t\t\t\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t\t\t\t<mdOwnedViews/>\n\t\t\t\t</mdElement>\n");
               }

               for (String var12 : var32.getOrDefault(var6x, List.of())) {
                  var9x.append("\t\t\t\t").append(sixtm.RhpDiagrams.ind(var12, "\t\t\t\t")).append('\n');
               }

               String var18x = null;
               sixtm.RhpConvert.E var19 = this.findState(var6x);
               if (var19 != null) {
                  for (sixtm.RhpConvert.E var14x : var19.kids) {
                     if ("region".equals(var14x.tag)) {
                        var18x = var14x.id();
                        break;
                     }
                  }
               }

               String var20x = var10.vid();
               var10.use(var18x);
               return "<mdElement elementClass='State' xmi:id='"
                  + var8x
                  + "'>\n\t<elementID xmi:idref='"
                  + var6x
                  + "'/>\n\t<geometry>"
                  + sixtm.RhpDiagrams.geo(var7x[0], var7x[1], var7x[2], var7x[3])
                  + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<mdOwnedViews/>\n\t<regions>\n\t\t<mdElement elementClass='Region' xmi:id='"
                  + var20x
                  + "'>\n\t\t\t<elementID xmi:idref='"
                  + var18x
                  + "'/>\n\t\t\t<geometry>"
                  + sixtm.RhpDiagrams.geo(var7x[0] + 3.0, var7x[1] + 18.0, var7x[2] - 6.0, var7x[3] - 21.0)
                  + "</geometry>\n\t\t\t<mdOwnedViews>\n"
                  + var9x
                  + "\t\t\t</mdOwnedViews>\n\t\t</mdElement>\n\t</regions>\n</mdElement>";
            }
         };

         for (String var24 : (Iterable<String>)(Iterable)((List)var11.get(""))) {
            var10.views.add((String)var34[0].apply(var24));
         }

         var10.views
            .add(
               "<mdElement elementClass='PseudoState' xmi:id='"
                  + var10.view.get((String)var1[1])
                  + "'>\n\t<elementID xmi:idref='"
                  + var1[1]
                  + "'/>\n\t<geometry>"
                  + sixtm.RhpDiagrams.geo(var28[0] + var28[2] / 2.0 - 9.0, var28[1] - 62.0, 18.0, 18.0)
                  + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<mdOwnedViews/>\n</mdElement>"
            );
         var10.views.addAll(var32.getOrDefault("", List.of()));
         this.diagram(
            var10,
            var2,
            "SysML State Machine Diagram",
            "State Machine Diagram",
            "com.nomagic.magicdraw.plugins.impl.sysml#SysML;MD_customization_for_SysML.mdzip;UML_Standard_Profile.mdzip",
            (String)var1[0],
            (String)var1[0],
            var3
         );
      }
   }

    RhpConvert.E findState(String string) {
        return this.stateE.get(string);
    }

    static int sameDir(List<String[]> list, String[] stringArray) {
        int n = 0;
        Iterator<String[]> iterator = list.iterator();
        while (iterator.hasNext()) {
            String[] stringArray2 = iterator.next();
            if (stringArray2 == stringArray) {
                return n;
            }
            if (!stringArray2[1].equals(stringArray[1]) || !stringArray2[2].equals(stringArray[2])) continue;
            ++n;
        }
        return n;
    }

    static boolean hasReverse(List<String[]> list, String[] stringArray) {
        String[] stringArray2;
        Iterator<String[]> iterator = list.iterator();
        do {
            if (!iterator.hasNext()) return false;
        } while (!(stringArray2 = iterator.next())[1].equals(stringArray[2]) || !stringArray2[2].equals(stringArray[1]));
        return true;
    }

   void sdDiagram(Object[] var1, String var2) {
      List var3 = (List)var1[1];
      List var4 = (List)var1[2];
      if (!var3.isEmpty()) {
         sixtm.CdcGen.D var5 = new sixtm.CdcGen.D();
         HashMap<String, double[]> var6 = new HashMap<>();
         double var7 = 40.0;

         for (String[] var10 : (Iterable<String[]>)(Iterable)(var3)) {
            String var11 = ": " + this.nameOf.getOrDefault(var10[1], "");
            double var12 = (double)Math.max(100, Math.min(220, 7 * var11.length() + 24));
            var6.put(var10[0], new double[]{var7, var12});
            var7 += var12 + 80.0;
         }

         double var39 = 75.0;
         double var40 = 48.0;
         double var13 = var39 + var40 + 40.0;
         ArrayList<Double> var15 = new ArrayList<>();
         double var16 = var13;

         for (int var18 = 0; var18 < var4.size(); var18++) {
            var15.add(var16);
            var16 += 48.0;
         }

         double var41 = (var15.isEmpty() ? var13 : (Double)var15.get(var15.size() - 1)) + 60.0;
         LinkedHashMap<String, List> var20 = new LinkedHashMap<>();

         for (int var21 = 0; var21 < var4.size(); var21++) {
            for (String var25 : new String[]{((String[])var4.get(var21))[1], ((String[])var4.get(var21))[2]}) {
               var20.computeIfAbsent(var25, var0 -> new ArrayList<>()).add((Double)var15.get(var21));
            }
         }

         HashMap<String, Object[]> var42 = new HashMap<>();

         for (Entry var45 : var20.entrySet()) {
            var42.put(
               (String)var45.getKey(),
               new Object[]{
                  var5.vid(),
                  Collections.<Double>min((Collection<? extends Double>)var45.getValue()) - 10.0,
                  Collections.<Double>max((Collection<? extends Double>)var45.getValue()) + 10.0
               }
            );
         }

         HashMap var44 = new HashMap();

         for (String[] var49 : (Iterable<String[]>)(Iterable)(var3)) {
            var44.put(var49[0], new ArrayList());
         }

         for (int var47 = 0; var47 < var4.size(); var47++) {
            String[] var50 = (String[])var4.get(var47);
            double var52 = (Double)var15.get(var47);
            double var27 = ((double[])var6.get(var50[1]))[0] + ((double[])var6.get(var50[1]))[1] / 2.0;
            double var29 = ((double[])var6.get(var50[2]))[0] + ((double[])var6.get(var50[2]))[1] / 2.0;
            List var31;
            String var32;
            String var33;
            String var34;
            if (var50[1].equals(var50[2])) {
               var31 = List.of(
                  new double[]{var27 + 5.0, var52},
                  new double[]{var27 + 45.0, var52},
                  new double[]{var27 + 45.0, var52 + 18.0},
                  new double[]{var27 + 5.0, var52 + 18.0}
               );
               var32 = "SeqSelfMessage";
               var33 = var34 = (String)((Object[])var42.get(var50[1]))[0];
            } else {
               double var35 = var29 > var27 ? var29 - 5.0 : var29 + 5.0;
               double var37 = var29 > var27 ? var27 + 5.0 : var27 - 5.0;
               var31 = List.of(new double[]{var35, var52}, new double[]{var37, var52});
               var32 = "SeqMessage";
               var33 = (String)((Object[])var42.get(var50[2]))[0];
               var34 = (String)((Object[])var42.get(var50[1]))[0];
            }

            String[] var63 = var5.label(
                  "MessageSignature", var47 + 1 + ": " + var50[3], (var27 + var29) / 2.0 - (double)((var50[3].length() + 3) * 3), var52 - 15.0, null
               )
               .split("\u0000");
            String var36 = var5.vid();
            var5.use(var50[0]);
            ((List)var44.get(var50[1]))
               .add(
                  "<mdElement elementClass='"
                     + var32
                     + "' xmi:id='"
                     + var36
                     + "'>\n\t<elementID xmi:idref='"
                     + var50[0]
                     + "'/>\n\t<linkFirstEndID xmi:idref='"
                     + var33
                     + "'/>\n\t<linkSecondEndID xmi:idref='"
                     + var34
                     + "'/>\n\t<geometry>"
                     + sixtm.RhpDiagrams.pgeo(var31)
                     + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<compartment compartmentID='CONVEYED_INFORMATION_A' isContentLocked='true'/>\n\t<compartment compartmentID='CONVEYED_INFORMATION_B' isContentLocked='true'/>\n\t<linkNameID xmi:idref='"
                     + var63[0]
                     + "'/>\n\t<nameVisible xmi:value='true'/>\n\t<mdOwnedViews>\n\t\t"
                     + sixtm.RhpDiagrams.ind(var63[1], "\t\t")
                     + "\n\t</mdOwnedViews>\n</mdElement>"
               );
         }

         for (String[] var51 : (Iterable<String[]>)(Iterable)(var3)) {
            double var53 = ((double[])var6.get(var51[0]))[0];
            double var54 = ((double[])var6.get(var51[0]))[1];
            double var55 = var53 + var54 / 2.0;
            var5.use(var51[0]);
            StringBuilder var56 = new StringBuilder();
            if (var42.containsKey(var51[0])) {
               Object[] var57 = (Object[])var42.get(var51[0]);
               var56.append("<mdElement elementClass='Activation' xmi:id='")
                  .append(var57[0])
                  .append("'>\n\t<elementID xmi:idref='")
                  .append(var51[0])
                  .append("'/>\n\t<geometry>")
                  .append(sixtm.RhpDiagrams.geo(var55 - 5.0, (Double)var57[1], 10.0, (Double)var57[2] - (Double)var57[1]))
                  .append("</geometry>\n</mdElement>");
            }

            for (String var60 : (Iterable<String>)(Iterable)((List)var44.get(var51[0]))) {
               var56.append('\n').append(var60);
            }

            String var59 = var5.vid();
            String var61 = var5.vid();
            String var62 = "<mdElement elementClass='LifeLineLine' xmi:id='"
               + var59
               + "'>\n\t<elementID xmi:idref='"
               + var51[0]
               + "'/>\n\t<geometry>"
               + sixtm.RhpDiagrams.geo(var55, var39 + var40, 0.0, var41 - var39 - var40)
               + "</geometry>\n\t<mdOwnedViews>"
               + (var56.length() > 0 ? "\n\t\t" + sixtm.RhpDiagrams.ind(var56.toString().strip(), "\t\t") : "")
               + "\n\t</mdOwnedViews>\n</mdElement>";
            var5.views
               .add(
                  "<mdElement elementClass='SequenceLifeline' xmi:id='"
                     + var61
                     + "'>\n\t<elementID xmi:idref='"
                     + var51[0]
                     + "'/>\n\t<geometry>"
                     + sixtm.RhpDiagrams.geo(var53, var39, var54, var40)
                     + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<mdOwnedViews>\n\t\t"
                     + sixtm.RhpDiagrams.ind(var62, "\t\t")
                     + "\n\t</mdOwnedViews>\n</mdElement>"
               );
            var5.box.put(var51[0], new double[]{var53, var39, var54, var41 - var39});
         }

         this.diagram(
            var5,
            var2,
            "SysML Sequence Diagram",
            "Sequence Diagram",
            "com.nomagic.magicdraw.plugins.impl.sysml#SysML;MD_customization_for_SysML.mdzip;UML_Standard_Profile.mdzip",
            (String)var1[0],
            (String)var1[0],
            "SD-Interactions"
         );
      }
   }

    static int endOfElement(String string, int n) {
        int n2 = string.indexOf(62, n);
        if (string.charAt(n2 - 1) == '/') {
            return n2 + 1;
        }
        int n3 = 1;
        int n4 = n2 + 1;
        Matcher matcher = Pattern.compile("<(/?)([A-Za-z_:][\\w:.\\-]*)[^>]*?(/?)>").matcher(string);
        do {
            if (!matcher.find(n4)) return -1;
            if (matcher.group(1).equals("/")) {
                --n3;
            } else if (!matcher.group(3).equals("/")) {
                ++n3;
            }
            n4 = matcher.end();
        } while (n3 != 0);
        return matcher.end();
    }

    String pkgByName(String string, String ... stringArray) {
        String[] stringArray2 = stringArray;
        int n = stringArray2.length;
        int n2 = 0;
        while (n2 < n) {
            String string2 = stringArray2[n2];
            Matcher matcher = Pattern.compile("<packagedElement xmi:type='uml:Package' xmi:id='([^']+)' name='" + Pattern.quote(RhpConvert.esc(string2)) + "'").matcher(string);
            if (matcher.find()) {
                return matcher.group(1);
            }
            ++n2;
        }
        return null;
    }

   byte[] generate(byte[] var1) throws IOException {
      LinkedHashMap<String, byte[]> var2 = new LinkedHashMap<>();

      ZipEntry var4;
      try (ZipInputStream var3 = new ZipInputStream(new ByteArrayInputStream(var1))) {
         while ((var4 = var3.getNextEntry()) != null) {
            var2.put(var4.getName(), var3.readAllBytes());
         }
      }

      String var26 = new String((byte[])var2.get("com.nomagic.magicdraw.uml_model.model"), StandardCharsets.UTF_8);
      Matcher var29 = Pattern.compile("<packagedElement xmi:type='uml:Stereotype' xmi:id='([^']+)' name='([^']+)'").matcher(var26);

      while (var29.find()) {
         this.ieIds.put(var29.group(2).replace("&#39;", "'"), var29.group(1));
      }

      Matcher varMid0 = Pattern.compile("<uml:Model xmi:type='uml:Model' xmi:id='([^']+)'").matcher(var26);
      if (varMid0.find()) {
         this.modelId = varMid0.group(1);
      }
      this.PKG_DEF = this.pkgByName(var26, "Définir les exigences systèmes");
      this.PKG_REQ = this.pkgByName(var26, "Exigences");
      this.PKG_PP = this.pkgByName(var26, "Parties prenantes");
      this.PKG_EXT = this.pkgByName(var26, "Systèmes externes");
      this.PKG_BES = this.pkgByName(var26, "Besoins");
      this.PKG_TRACE = this.pkgByName(var26, "Tracer les exigences");
      this.baseText = var26;
      if (this.old != null && this.modelId != null) {
         if (this.PKG_DEF == null) this.PKG_DEF = this.newPkg(this.modelId, "Définir les exigences systèmes");
         if (this.PKG_REQ == null) this.PKG_REQ = this.newPkg(this.PKG_DEF, "Exigences");
         if (this.PKG_PP == null) this.PKG_PP = this.newPkg(this.PKG_DEF, "Parties prenantes");
         if (this.PKG_EXT == null) this.PKG_EXT = this.newPkg(this.PKG_DEF, "Systèmes externes");
         if (this.PKG_BES == null) this.PKG_BES = this.newPkg(this.modelId, "Besoins");
         this.preseed();
      }
      if (this.PKG_DEF != null && this.PKG_REQ != null && this.PKG_PP != null && this.PKG_EXT != null && this.PKG_BES != null) {
         if (this.PKG_TRACE == null) {
            this.PKG_TRACE = this.PKG_REQ;
         }

         this.build();
         this.diagrams();
         if (!skipArch && this.modelId != null && (this.rev == null || this.rev.subs.isEmpty())) {
            new ArchGen(this, this.modelId).run();
         }
         if (this.old == null) {
            var26 = var26.replaceFirst(
               "(<uml:Model xmi:type='uml:Model' xmi:id='[^']+' name=')[^']*'", "$1" + Matcher.quoteReplacement(sixtm.RhpConvert.esc(this.sys)) + "'"
            );
         }
         ArrayList<Object[]> var6 = new ArrayList<>();
         for (String var8 : new ArrayList<>(this.holder.keySet())) {
            if (this.el.containsKey(var8) && !this.placeholders.contains(var8)) {
               continue;
            }
            sixtm.RhpConvert.E var47 = this.holder.get(var8);
            if (var47 == null || var47.kids.isEmpty()) {
               continue;
            }
            int st0;
            try {
               st0 = sixtm.Edits.findStart(var26, var8);
            } catch (RuntimeException exNf) {
               this.warn.add("élément " + var8 + " introuvable");
               continue;
            }
            sixtm.Edits.Tag tg = sixtm.Edits.parseTag(var26, st0);
            StringBuilder var10 = new StringBuilder("\n");
            for (sixtm.RhpConvert.E var14 : var47.kids) {
               StringBuilder var15 = new StringBuilder();
               this.xml(var14, var15, "\t\t\t\t");
               var10.append((CharSequence)var15);
            }
            var6.add(new Object[]{st0, tg.end, tg.self, tg.name, var10.toString()});
         }

         var6.sort((var0, var1x) -> Integer.compare((Integer)var1x[0], (Integer)var0[0]));

         for (Object[] var32 : var6) {
            int var35 = (Integer)var32[0];
            int var39 = (Integer)var32[1];
            String var48 = (String)var32[4];
            if ((Boolean)var32[2]) {
               var26 = var26.substring(0, var39 - 2) + ">" + var48 + "</" + var32[3] + ">" + var26.substring(var39);
            } else {
               // après une éventuelle xmi:Extension de tête
               int ins = var39;
               int k0 = ins;
               while (k0 < var26.length() && Character.isWhitespace(var26.charAt(k0))) k0++;
               if (var26.startsWith("<xmi:Extension", k0)) {
                  ins = sixtm.Edits.spanOf(var26, k0)[1];
               }
               var26 = var26.substring(0, ins) + var48 + var26.substring(ins);
            }
         }

         // diagrammes possédés par des éléments déjà présents dans le texte
         for (Map.Entry<String, List<String>> dEnt : new ArrayList<>(this.diaOf.entrySet())) {
            for (String dx : dEnt.getValue()) {
               try {
                  var26 = sixtm.Edits2.addOwnedDiagram(var26, dEnt.getKey(), dx);
               } catch (RuntimeException exD) {
                  this.warn.add("diagramme non rattaché : " + exD.getMessage());
               }
            }
         }
         this.diaOf.clear();

         int var31 = var26.indexOf("</stereotypesHREFS>");
         if (var31 > 0) {
            StringBuilder var33 = new StringBuilder();
            String var36 = null;
            Matcher var40 = Pattern.compile("IE29110:[^']*' stereotypeHREF='local:/PROJECT-([^?]+)\\?").matcher(var26);
            if (var40.find()) {
               var36 = var40.group(1);
            }

            if (var36 == null) {
               for (String var49 : (Iterable<String>)(Iterable)(var2.keySet())) {
                  if (var49.startsWith("PROJECT-")) {
                     var36 = var49.substring(8);
                  }
               }
            }

            for (String var50 : this.ieUsed) {
               String var54 = "IE29110:" + var50.replace('-', '_').replace(' ', '_').replace("'", "");
               if (!var26.contains("<stereotype name='" + sixtm.RhpConvert.esc(var54) + "'")) {
                  var33.append("\t\t\t<stereotype name='")
                     .append(sixtm.RhpConvert.esc(var54))
                     .append("' stereotypeHREF='local:/PROJECT-")
                     .append(var36)
                     .append("?resource=com.nomagic.magicdraw.uml_umodel.model#")
                     .append(this.ieIds.get(var50))
                     .append("'/>\n");
               }
            }

            try (InputStream var45 = sixtm.CdcGen.class.getResourceAsStream("cdc_hrefs.txt")) {
               String var51 = new String(var45.readAllBytes(), StandardCharsets.UTF_8);
               Object var55 = null;
               boolean var59 = false;

               for (String var18 : var51.split("\n")) {
                  if (!var18.isBlank()) {
                     Matcher var19 = Pattern.compile("<stereotype name='([^']+)'").matcher(var18);
                     if (var19.find()) {
                        var55 = var19.group(1);
                        var59 = var26.contains("<stereotype name='" + var55 + "'");
                     }

                     if (!var59) {
                        var33.append("\t\t\t").append(var18.strip()).append('\n');
                     }
                  }
               }
            }

            var26 = var26.substring(0, var31) + var33 + var26.substring(var31);
         }

         int var34 = var26.lastIndexOf("</xmi:XMI>");
         var26 = var26.substring(0, var34) + String.join("\n", this.apps) + "\n" + var26.substring(var34);
         var2.put("com.nomagic.magicdraw.uml_model.model", var26.getBytes(StandardCharsets.UTF_8));
         var2.putAll(this.bins);
         String var37 = new String(var2.getOrDefault("Binaries.properties", new byte[0]), StandardCharsets.ISO_8859_1);
         TreeSet<String> var41 = new TreeSet<>();
         Matcher var46 = Pattern.compile("BINARY-[0-9a-f-]+").matcher(var37);

         while (var46.find()) {
            var41.add(var46.group());
         }

         var41.addAll(this.bins.keySet());
         if (var37.contains("com.nomagic.magicdraw.uml_model.model=")) {
            var37 = var37.replaceAll("(com\\.nomagic\\.magicdraw\\.uml_model\\.model=).*", "$1" + String.join(",", var41));
         } else {
            var37 = var37.replaceAll("\n+$", "") + "\ncom.nomagic.magicdraw.uml_model.model=" + String.join(",", var41) + "\n";
         }

         var2.put("Binaries.properties", var37.getBytes(StandardCharsets.ISO_8859_1));
         StringBuilder var52 = new StringBuilder(new String((byte[])var2.get("Records.properties"), StandardCharsets.ISO_8859_1).replaceAll("\n+$", ""))
            .append('\n');

         for (String var60 : this.bins.keySet()) {
            var52.append(var60).append('=').append(var60).append('\n');
         }

         var2.put("Records.properties", var52.toString().getBytes(StandardCharsets.ISO_8859_1));
         ByteArrayOutputStream var58 = new ByteArrayOutputStream();

         try (ZipOutputStream var61 = new ZipOutputStream(var58)) {
            for (Entry var64 : var2.entrySet()) {
               var61.putNextEntry(new ZipEntry((String)var64.getKey()));
               var61.write((byte[])var64.getValue());
               var61.closeEntry();
            }
         }

         return var58.toByteArray();
      } else {
         throw new IOException("Le modèle de base IE29110 n'a pas la structure attendue.");
      }
   }

   void xml(sixtm.RhpConvert.E var1, StringBuilder var2, String var3) {
      List var4 = var1.id() != null ? this.diaOf.get(var1.id()) : null;
      if (var4 != null && !var4.isEmpty()) {
         sixtm.RhpConvert.E var5 = new sixtm.RhpConvert.E("xmi:Extension", "extender", "MagicDraw UML 19.0");
         sixtm.RhpConvert.E var6 = var5.add(new sixtm.RhpConvert.E("modelExtension"));

         for (String var8 : (Iterable<String>)(Iterable)(var4)) {
            var6.add(sixtm.RhpConvert.E.raw(var8));
         }

         var1.kids.add(0, var5);
         this.diaOf.remove(var1.id());
      }

      for (sixtm.RhpConvert.E var13 : var1.kids) {
         if (var13.tag != null && !var13.tag.equals("xmi:Extension") && var13.id() != null && this.diaOf.containsKey(var13.id())) {
            List var14 = this.diaOf.remove(var13.id());
            sixtm.RhpConvert.E var15 = new sixtm.RhpConvert.E("xmi:Extension", "extender", "MagicDraw UML 19.0");
            sixtm.RhpConvert.E var9 = var15.add(new sixtm.RhpConvert.E("modelExtension"));

            for (String var11 : (Iterable<String>)(Iterable)(var14)) {
               var9.add(sixtm.RhpConvert.E.raw(var11));
            }

            var13.kids.add(0, var15);
         }
      }

      this.deep(var1);
      var1.xml(var2, var3);
   }

    void deep(RhpConvert.E e) {
        Iterator<RhpConvert.E> iterator = e.kids.iterator();
        while (iterator.hasNext()) {
            RhpConvert.E e2 = iterator.next();
            if (e2.tag == null || e2.tag.equals("xmi:Extension")) continue;
            if (e2.id() != null && this.diaOf.containsKey(e2.id())) {
                List<String> list = this.diaOf.remove(e2.id());
                RhpConvert.E e3 = new RhpConvert.E("xmi:Extension", "extender", "MagicDraw UML 19.0");
                RhpConvert.E e4 = e3.add(new RhpConvert.E("modelExtension", new String[0]));
                for (String string : list) {
                    e4.add(RhpConvert.E.raw(string));
                }
                e2.kids.add(0, e3);
            }
            this.deep(e2);
        }
    }

    String report() {
        ArrayList arrayList = new ArrayList();
        this.stats.forEach((string, n) -> arrayList.add(n + " " + string));
        return String.join((CharSequence)", ", arrayList);
    }

   static Object[] fromSpec(Map<String, Object> var0) throws IOException {
      return fromSpec(var0, sixtm.Template.base());
   }

   static Object[] fromSpec(Map<String, Object> var0, byte[] var1) throws IOException {
      sixtm.CdcGen var7 = new sixtm.CdcGen(var0);
      byte[] var3 = var7.generate(var1);
      return new Object[]{var3, var7.sys, var7.report(), var7.warn};
   }







    final class D {
        final List<String> views = new ArrayList<String>();
        final List<String> used = new ArrayList<String>();
        final Map<String, String> view = new HashMap<String, String>();
        final Map<String, double[]> box = new HashMap<String, double[]>();
        List<String> sink = this.views;
        int vn;
        static final String CONV = "\t<compartment compartmentID='CONVEYED_INFORMATION_A' isContentLocked='true'/>\n\t<compartment compartmentID='CONVEYED_INFORMATION_B' isContentLocked='true'/>\n";

        D() {
        }

        String vid() {
            return String.format("_6tmv_%08x_%d", CdcGen.this.rnd.nextInt(), ++this.vn);
        }

        void use(String string) {
            if (string == null) return;
            if (this.used.contains(string)) return;
            this.used.add(string);
        }

        String shape(String string, String string2, double d, double d2, double d3, double d4) {
            String string3 = this.vid();
            this.use(string2);
            this.view.put(string2, string3);
            this.box.put(string2, new double[]{d, d2, d3, d4});
            this.sink.add("<mdElement elementClass='" + string + "' xmi:id='" + string3 + "'>\n\t<elementID xmi:idref='" + string2 + "'/>\n\t<geometry>" + RhpDiagrams.geo(d, d2, d3, d4) + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<mdOwnedViews/>\n</mdElement>");
            return string3;
        }

        String shapeKids(String string, String string2, double d, double d2, double d3, double d4, List<String> list) {
            String string3 = this.vid();
            this.use(string2);
            this.view.put(string2, string3);
            this.box.put(string2, new double[]{d, d2, d3, d4});
            StringBuilder stringBuilder = new StringBuilder();
            Iterator<String> iterator = list.iterator();
            while (true) {
                if (!iterator.hasNext()) {
                    this.sink.add("<mdElement elementClass='" + string + "' xmi:id='" + string3 + "'>\n\t<elementID xmi:idref='" + string2 + "'/>\n\t<geometry>" + RhpDiagrams.geo(d, d2, d3, d4) + "</geometry>\n\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<mdOwnedViews>\n" + String.valueOf(stringBuilder) + "\t</mdOwnedViews>\n</mdElement>");
                    return string3;
                }
                String string4 = iterator.next();
                stringBuilder.append("\t\t").append(RhpDiagrams.ind(string4, "\t\t")).append('\n');
            }
        }

        /** Étiquettes déjà posées sur ce diagramme : une nouvelle étiquette qui en chevaucherait une est décalée vers le bas. */
        final List<double[]> placedLabels = new ArrayList<>();

        /** Étiquette longue : coupée sur plusieurs lignes (180 px de large au plus). */
        static double labW(double full) { return Math.min(full, 180.0); }

        static double labH(double full) { return full <= 180.0 ? 12.0 : 13.0 * Math.ceil(full / 165.0); }

        String label(String string, String string2, double d, double d2, String string3) {
            String string4;
            String string5 = this.vid();
            double full = Math.max(20.0, (double)string2.length() * 6.2);
            double d3 = labW(full), lh = labH(full);
            for (int tries = 0; tries < 8; tries++) {
                boolean hit = false;
                for (double[] r : this.placedLabels) {
                    if (d < r[0] + r[2] + 4 && d + d3 + 4 > r[0] && d2 < r[1] + r[3] + 2 && d2 + lh + 2 > r[1]) { hit = true; break; }
                }
                if (!hit) break;
                d2 += 14.0;
            }
            this.placedLabels.add(new double[]{d, d2, d3, lh});
            String string6 = RhpDiagrams.geo(d, d2, d3, lh > 13 ? lh : 12.0);
            String string7 = RhpConvert.esc(string2);
            if (string3 == null) {
                string4 = "";
                return string5 + "\u0000<mdElement elementClass='" + string + "' xmi:id='" + string5 + "'>\n\t<geometry>" + string6 + "</geometry>\n\t<mdOwnedViews/>\n\t<text>" + string7 + "</text>" + string4 + "\n</mdElement>";
            }
            string4 = string3;
            return string5 + "\u0000<mdElement elementClass='" + string + "' xmi:id='" + string5 + "'>\n\t<geometry>" + string6 + "</geometry>\n\t<mdOwnedViews/>\n\t<text>" + string7 + "</text>" + string4 + "\n</mdElement>";
        }

        List<double[]> pts(String string, String string2, double d) {
            return this.offsetPts(string, string2, d);
        }

        void path(String string, String string2, String string3, String string4, List<double[]> list, String string5) {
            if (!this.view.containsKey(string3)) return;
            if (!this.view.containsKey(string4)) {
                return;
            }
            String string6 = this.vid();
            if (string2 != null) {
                this.use(string2);
            }
            this.sink.add("<mdElement elementClass='" + string + "' xmi:id='" + string6 + "'>\n" + (String)(string2 != null ? "\t<elementID xmi:idref='" + string2 + "'/>\n" : "") + "\t<linkFirstEndID xmi:idref='" + this.view.get(string3) + "'/>\n\t<linkSecondEndID xmi:idref='" + this.view.get(string4) + "'/>\n\t<geometry>" + RhpDiagrams.pgeo(list) + "</geometry>\n" + (string5 == null ? "" : string5) + "</mdElement>");
        }

        double[] mid(List<double[]> list) {
            double[] dArray = list.get(0);
            double[] dArray2 = list.get(list.size() - 1);
            return new double[]{(dArray[0] + dArray2[0]) / 2.0, (dArray[1] + dArray2[1]) / 2.0};
        }

        void stereoLink(String string, String string2, String string3, String string4, String string5) {
            if (string2 == null) return;
            if (!this.box.containsKey(string3)) return;
            if (!this.box.containsKey(string4)) {
                return;
            }
            List<double[]> list = this.pts(string4, string3, 0.0);
            double[] dArray = this.mid(list);
            String[] stringArray = this.label("TextBoxWithIcon", "\u00ab" + string5 + "\u00bb", dArray[0] - (double)(string5.length() + 2) * 3.1, dArray[1] - 16.0, null).split("\u0000");
            this.path(string, string2, string4, string3, list, "\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<compartment compartmentID='CONVEYED_INFORMATION_A' isContentLocked='true'/>\n\t<compartment compartmentID='CONVEYED_INFORMATION_B' isContentLocked='true'/>\n\t<nameVisible xmi:value='true'/>\n\t<mdOwnedViews>\n\t\t" + RhpDiagrams.ind(stringArray[1], "\t\t") + "\n\t</mdOwnedViews>\n\t<linkStereotypeID xmi:idref='" + stringArray[0] + "'/>\n");
        }

      void assoc(String var1, String var2, String var3, String var4, String var5, String var6) {
         if (this.box.containsKey(var4) && this.box.containsKey(var5)) {
            List var7 = this.pts(var4, var5, 0.0);
            String var8 = this.vid();
            String var9 = this.vid();
            this.use(var2);
            this.use(var3);
            double[] var10 = (double[])var7.get(0);
            double[] var11 = (double[])var7.get(1);
            double[] var12 = this.mid(var7);
            String var13 = "";
            String var14 = "";
            if (var6 != null && !var6.isBlank()) {
               String[] var15 = this.label("AssociationTextBox", var6, var12[0] + 4.0, var12[1] - 14.0, null).split("\u0000");
               var13 = "\t\t" + sixtm.RhpDiagrams.ind(var15[1], "\t\t") + "\n";
               var14 = "\t<linkNameID xmi:idref='" + var15[0] + "'/>\n";
            }

            String var16 = "\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<compartment compartmentID='CONVEYED_INFORMATION_A' isContentLocked='true'/>\n\t<compartment compartmentID='CONVEYED_INFORMATION_B' isContentLocked='true'/>\n"
               + var14
               + "\t<nameVisible xmi:value='true'/>\n\t<mdOwnedViews>\n\t\t<mdElement elementClass='Role' xmi:id='"
               + var8
               + "'>\n\t\t\t<elementID xmi:idref='"
               + var2
               + "'/>\n\t\t\t<geometry>"
               + sixtm.RhpDiagrams.geo(var10[0] - 5.0, var10[1] - 5.0, 10.0, 10.0)
               + "</geometry>\n\t\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t\t<mdOwnedViews/>\n\t\t</mdElement>\n\t\t<mdElement elementClass='Role' xmi:id='"
               + var9
               + "'>\n\t\t\t<elementID xmi:idref='"
               + var3
               + "'/>\n\t\t\t<geometry>"
               + sixtm.RhpDiagrams.geo(var11[0] - 5.0, var11[1] - 5.0, 10.0, 10.0)
               + "</geometry>\n\t\t\t<compartment compartmentID='TAGGED_VALUES'/>\n\t\t\t<mdOwnedViews/>\n\t\t</mdElement>\n"
               + var13
               + "\t</mdOwnedViews>\n\t<associationFirstEndID xmi:idref='"
               + var8
               + "'/>\n\t<associationSecondEndID xmi:idref='"
               + var9
               + "'/>\n";
            this.path("Association", var1, var4, var5, var7, var16);
         }
      }

        void anchor(String string, String string2) {
            if (!this.box.containsKey(string)) return;
            if (!this.box.containsKey(string2)) {
                return;
            }
            this.path("NoteAnchor", null, string2, string, this.pts(string2, string, 0.0), null);
        }

      void transition(String var1, String var2, String var3, String var4, double var5) {
         if (this.box.containsKey(var2) && this.box.containsKey(var3)) {
            List var7;
            if (var2.equals(var3)) {
               double[] var8 = this.box.get(var2);
               var7 = List.of(
                  new double[]{var8[0] + var8[2] * 0.75, var8[1]},
                  new double[]{var8[0] + var8[2] * 0.75, var8[1] - 22.0},
                  new double[]{var8[0] + var8[2] * 0.25, var8[1] - 22.0},
                  new double[]{var8[0] + var8[2] * 0.25, var8[1]}
               );
            } else {
               var7 = this.offsetPts(var3, var2, var5);
            }

            String var24 = "\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<nameVisible xmi:value='true'/>\n";
            if (var4 != null && !var4.isEmpty()) {
               double[] var9 = var2.equals(var3) ? new double[]{((double[])var7.get(1))[0] - 20.0, ((double[])var7.get(1))[1] - 2.0} : this.mid(var7);
               double var10 = var9[0] - (double)var4.length() * 3.1;
               double var12 = var9[1] - 14.0;
               if (!var2.equals(var3)) {
                  double[] var14 = (double[])var7.get(0);
                  double[] var15 = (double[])var7.get(var7.size() - 1);
                  double var16 = var15[0] - var14[0];
                  double var18 = var15[1] - var14[1];
                  double var20 = Math.max(1.0, Math.hypot(var16, var18));
                  double var22 = var5 < 0.0 ? -1.0 : 1.0;
                  var10 += -var18 / var20 * 12.0 * var22;
                  var12 += var16 / var20 * 12.0 * var22 + (double)(Math.abs(var18) < Math.abs(var16) ? -2 : 6);
               }

               String[] var25 = this.label("TextBox", var4, var10, var12, null).split("\u0000");
               var24 = "\t<linkNameID xmi:idref='"
                  + var25[0]
                  + "'/>\n"
                  + var24
                  + "\t<mdOwnedViews>\n\t\t"
                  + sixtm.RhpDiagrams.ind(var25[1], "\t\t")
                  + "\n\t</mdOwnedViews>\n";
            }

            this.path("Transition", var1, var3, var2, var7, var24);
         }
      }

        void poly(String string, String string2, String string3, List<double[]> list, String string4, double d, double d2) {
            ArrayList<double[]> arrayList = new ArrayList<double[]>(list);
            Collections.reverse(arrayList);
            Object object = "\t<compartment compartmentID='TAGGED_VALUES'/>\n\t<nameVisible xmi:value='true'/>\n";
            if (string4 != null && !string4.isEmpty()) {
                String[] stringArray = this.label("TextBox", string4, d, d2, null).split("\u0000");
                object = "\t<linkNameID xmi:idref='" + stringArray[0] + "'/>\n" + (String)object + "\t<mdOwnedViews>\n\t\t" + RhpDiagrams.ind(stringArray[1], "\t\t") + "\n\t</mdOwnedViews>\n";
            }
            this.path("Transition", string, string3, string2, arrayList, (String)object);
        }

        List<double[]> offsetPts(String string, String string2, double d) {
            double[] dArray = this.box.get(string);
            double[] dArray2 = this.box.get(string2);
            double d2 = dArray[0] + dArray[2] / 2.0;
            double d3 = dArray[1] + dArray[3] / 2.0;
            double d4 = dArray2[0] + dArray2[2] / 2.0;
            double d5 = dArray2[1] + dArray2[3] / 2.0;
            double d6 = d4 - d2;
            double d7 = d5 - d3;
            double d8 = Math.max(1.0, Math.hypot(d6, d7));
            double d9 = -d7 / d8 * d;
            double d10 = d6 / d8 * d;
            double[] dArray3 = RhpDiagrams.clip(new double[]{dArray[0] - d9, dArray[1] - d10, dArray[2], dArray[3]}, d4, d5);
            double[] dArray4 = RhpDiagrams.clip(new double[]{dArray2[0] - d9, dArray2[1] - d10, dArray2[2], dArray2[3]}, d2, d3);
            return new ArrayList<double[]>(List.of(new double[]{dArray3[0] + d9, dArray3[1] + d10}, new double[]{dArray4[0] + d9, dArray4[1] + d10}));
        }
    }

    final class Router {
        final D d;
        final Map<String, double[]> abs;
        final Map<String, String> parentOf;
        final Map<String, List<String>> bucket;
        final List<double[]> labels = new ArrayList<double[]>();
        final List<double[]> hSeg = new ArrayList<double[]>();
        final List<double[]> vSeg = new ArrayList<double[]>();

        Router(D d, Map<String, double[]> map, Map<String, String> map2, Map<String, List<String>> map3) {
            this.d = d;
            this.abs = map;
            this.parentOf = map2;
            this.bucket = map3;
        }

        String lca(String string, String string2) {
            ArrayList<String> arrayList = new ArrayList<String>();
            String string3 = this.parentOf.get(string);
            while (string3 != null) {
                arrayList.add(string3);
                string3 = this.parentOf.get(string3);
            }
            string3 = this.parentOf.get(string2);
            while (string3 != null) {
                if (arrayList.contains(string3)) {
                    return string3;
                }
                string3 = this.parentOf.get(string3);
            }
            return "";
        }

        void into(String string2, String string3) {
            this.d.sink = this.bucket.computeIfAbsent(this.lca(string2, string3), string -> new ArrayList());
        }

        /** Tracés déjà routés (x1, y1, x2, y2) : les étiquettes évitent de les couper. */
        final List<double[]> segs = new ArrayList<>();

        boolean crossesSeg(double x, double y, double w, double h) {
            for (double[] g : this.segs) {
                double minX = Math.min(g[0], g[2]) - 1, maxX = Math.max(g[0], g[2]) + 1, minY = Math.min(g[1], g[3]) - 1, maxY = Math.max(g[1], g[3]) + 1;
                if (x < maxX && x + w > minX && y < maxY && y + h > minY) return true;
            }
            return false;
        }

        double[] freeLabel(double d, double d2, double full) {
            double d3 = D.labW(full), lh = D.labH(full) + 1;
            // essais proches : petits décalages verticaux, puis de l'autre côté du trait ; on refuse de couper un trait,
            // de chevaucher une étiquette ou un état (hors état composite qui contient l'étiquette), ou de sortir du dessin
            double minX = 1.0E9;
            for (double[] b : this.d.box.values()) minX = Math.min(minX, b[0]);
            for (int pass = 0; pass < 2; pass++) {
                double x = pass == 0 ? d : d - d3 - 12.0;
                if (x < minX - 4.0) continue;
                for (int n = 0; n < 5; n++) {
                    double y = d2 + (double)((n % 2 == 0 ? 1 : -1) * ((n + 1) / 2) * 14);
                    boolean ok = !this.crossesSeg(x, y, d3, lh);
                    for (double[] q : this.labels) if (ok && x < q[0] + q[2] && x + d3 > q[0] && y < q[1] + (q.length > 3 ? q[3] : 13.0) && y + lh > q[1]) ok = false;
                    for (double[] b : this.d.box.values()) {
                        if (!ok) break;
                        boolean inside = x >= b[0] && x + d3 <= b[0] + b[2] && y >= b[1] + 24 && y + lh <= b[1] + b[3];
                        boolean contains = d >= b[0] && d <= b[0] + b[2] && d2 >= b[1] && d2 <= b[1] + b[3];
                        if (!(contains && inside) && x < b[0] + b[2] && x + d3 > b[0] && y < b[1] + b[3] && y + lh > b[1]) ok = false;
                    }
                    if (ok) { this.labels.add(new double[]{x, y, d3, lh}); return new double[]{x, y}; }
                }
            }
            int n = 0;
            while (true) {
                if (n >= 8) {
                    this.labels.add(new double[]{d, d2, d3});
                    return new double[]{d, d2};
                }
                double d4 = d2 + (double)((n % 2 == 0 ? 1 : -1) * ((n + 1) / 2) * 14);
                boolean bl = true;
                for (double[] dArray : this.labels) {
                    if (!(d < dArray[0] + dArray[2]) || !(d + d3 > dArray[0]) || !(d4 < dArray[1] + 13.0) || !(d4 + 13.0 > dArray[1])) continue;
                    bl = false;
                    break;
                }
                if (bl) {
                    this.labels.add(new double[]{d, d4, d3});
                    return new double[]{d, d4};
                }
                ++n;
            }
        }

        boolean ancestor(String string, String string2) {
            String string3 = this.parentOf.get(string2);
            while (string3 != null) {
                if (string3.equals(string)) {
                    return true;
                }
                string3 = this.parentOf.get(string3);
            }
            return false;
        }

        int hits(List<double[]> list, String string, String string2) {
            int n = 0;
            Iterator<Map.Entry<String, double[]>> iterator = this.abs.entrySet().iterator();
            block0: while (iterator.hasNext()) {
                Map.Entry<String, double[]> entry = iterator.next();
                String string3 = entry.getKey();
                if (string3.equals(string) || string3.equals(string2) || this.ancestor(string3, string) || this.ancestor(string3, string2)) continue;
                double[] dArray = entry.getValue();
                int n2 = 0;
                while (true) {
                    if (n2 + 1 >= list.size()) continue block0;
                    if (this.segBox(list.get(n2), list.get(n2 + 1), dArray)) {
                        ++n;
                        continue block0;
                    }
                    ++n2;
                }
            }
            return n;
        }

        boolean segBox(double[] dArray, double[] dArray2, double[] dArray3) {
            double d = Math.min(dArray[0], dArray2[0]);
            double d2 = Math.max(dArray[0], dArray2[0]);
            double d3 = Math.min(dArray[1], dArray2[1]);
            double d4 = Math.max(dArray[1], dArray2[1]);
            if (!(d2 > dArray3[0] + 2.0)) return false;
            if (!(d < dArray3[0] + dArray3[2] - 2.0)) return false;
            if (!(d4 > dArray3[1] + 2.0)) return false;
            if (!(d3 < dArray3[1] + dArray3[3] - 2.0)) return false;
            return true;
        }

        double freeH(double d, double d2, double d3, double d4, double d5) {
            double[] dArray;
            double[] dArray2 = dArray = new double[]{0.0, 14.0, -14.0, 28.0, -28.0, 42.0, -42.0, 56.0, -56.0};
            int n = dArray2.length;
            int n2 = 0;
            while (n2 < n) {
                double d6 = dArray2[n2];
                double d7 = d + d6;
                if (!(d7 < d4) && !(d7 > d5)) {
                    boolean bl = true;
                    for (double[] dArray3 : this.hSeg) {
                        if (!(Math.abs(dArray3[0] - d7) < 9.0) || !(Math.min(d3, dArray3[2]) > Math.max(d2, dArray3[1]) - 6.0)) continue;
                        bl = false;
                        break;
                    }
                    if (bl) {
                        return d7;
                    }
                }
                ++n2;
            }
            return d;
        }

        double freeV(double d, double d2, double d3, double d4) {
            int n = 0;
            while (n < 12) {
                double d5 = d + d4 * (double)n * 16.0;
                boolean bl = true;
                for (double[] dArray : this.vSeg) {
                    if (!(Math.abs(dArray[0] - d5) < 9.0) || !(Math.min(d3, dArray[2]) > Math.max(d2, dArray[1]) - 6.0)) continue;
                    bl = false;
                    break;
                }
                if (bl) {
                    return d5;
                }
                ++n;
            }
            return d;
        }

        List<double[]> build(String string, double[] dArray, double[] dArray2, double d, double d2, boolean bl) {
            double d3 = dArray[0] + dArray[2] / 2.0;
            double d4 = dArray[1] + dArray[3] / 2.0;
            double d5 = dArray2[0] + dArray2[2] / 2.0;
            double d6 = dArray2[1] + dArray2[3] / 2.0;
            ArrayList<double[]> arrayList = new ArrayList<double[]>();
            switch (string) {
                case "VD": 
                case "VU": {
                    boolean bl2 = string.equals("VD");
                    double d7 = bl2 ? dArray[1] + dArray[3] : dArray[1];
                    double d8 = bl2 ? dArray2[1] : dArray2[1] + dArray2[3];
                    double d9 = d3 + d;
                    double d10 = d5 + d2;
                    if (Math.abs(d9 - d10) < 3.0) {
                        arrayList.add(new double[]{d9, d7});
                        arrayList.add(new double[]{d9, d8});
                        break;
                    }
                    double d11 = Math.min(d7, d8) + 12.0;
                    double d12 = Math.max(d7, d8) - 12.0;
                    double d13 = (d7 + d8) / 2.0;
                    if (bl) {
                        d13 = this.freeH(d13, Math.min(d9, d10), Math.max(d9, d10), d11, d12);
                    }
                    arrayList.add(new double[]{d9, d7});
                    arrayList.add(new double[]{d9, d13});
                    arrayList.add(new double[]{d10, d13});
                    arrayList.add(new double[]{d10, d8});
                    break;
                }
                case "HR": 
                case "HL": {
                    boolean bl2 = string.equals("HR");
                    double d7 = bl2 ? dArray[0] + dArray[2] : dArray[0];
                    double d8 = bl2 ? dArray2[0] : dArray2[0] + dArray2[2];
                    double d9 = d4 + d;
                    double d10 = d6 + d2;
                    if (Math.abs(d9 - d10) < 3.0) {
                        arrayList.add(new double[]{d7, d9});
                        arrayList.add(new double[]{d8, d9});
                        break;
                    }
                    double d14 = (d7 + d8) / 2.0;
                    if (bl) {
                        d14 = this.freeV(d14, Math.min(d9, d10), Math.max(d9, d10), bl2 ? 1.0 : -1.0);
                    }
                    arrayList.add(new double[]{d7, d9});
                    arrayList.add(new double[]{d14, d9});
                    arrayList.add(new double[]{d14, d10});
                    arrayList.add(new double[]{d8, d10});
                    break;
                }
                default: {
                    boolean bl2 = string.equals("SR");
                    double d7 = d4 + d;
                    double d8 = d6 + d2;
                    double d9 = bl2 ? Math.max(dArray[0] + dArray[2], dArray2[0] + dArray2[2]) : Math.min(dArray[0], dArray2[0]);
                    for (Map.Entry<String, double[]> entry : this.abs.entrySet()) {
                        double[] dArray3 = entry.getValue();
                        if (!(dArray3[1] + dArray3[3] > Math.min(d7, d8)) || !(dArray3[1] < Math.max(d7, d8)) || !this.ancestor(entry.getKey(), "")) continue;
                    }
                    double d10 = d9 + (double)(bl2 ? 30 : -30);
                    if (bl) {
                        d10 = this.freeV(d10, Math.min(d7, d8), Math.max(d7, d8), bl2 ? 1.0 : -1.0);
                    }
                    arrayList.add(new double[]{bl2 ? dArray[0] + dArray[2] : dArray[0], d7});
                    arrayList.add(new double[]{d10, d7});
                    arrayList.add(new double[]{d10, d8});
                    arrayList.add(new double[]{bl2 ? dArray2[0] + dArray2[2] : dArray2[0], d8});
                }
            }
            if (!bl) return arrayList;
            int n = 0;
            while (n + 1 < arrayList.size()) {
                double[] dArray4;
                double[] dArray5 = (double[])arrayList.get(n);
                if (Math.abs(dArray5[1] - (dArray4 = (double[])arrayList.get(n + 1))[1]) < 0.5) {
                    this.hSeg.add(new double[]{dArray5[1], Math.min(dArray5[0], dArray4[0]), Math.max(dArray5[0], dArray4[0])});
                } else {
                    this.vSeg.add(new double[]{dArray5[0], Math.min(dArray5[1], dArray4[1]), Math.max(dArray5[1], dArray4[1])});
                }
                ++n;
            }
            return arrayList;
        }

        static String sideOut(String string) {
            switch (string) {
                case "VD": {
                    return "B";
                }
                case "VU": {
                    return "T";
                }
                case "HR": 
                case "SR": {
                    return "R";
                }
            }
            return "L";
        }

        static String sideIn(String string) {
            switch (string) {
                case "VD": {
                    return "T";
                }
                case "VU": {
                    return "B";
                }
                case "HR": 
                case "SL": {
                    return "L";
                }
            }
            return "R";
        }

      void route(List<String[]> var1) {
         ArrayList<Object[]> var2 = new ArrayList<>();

         for (String[] var4 : var1) {
            double[] var5 = this.d.box.get(var4[1]);
            double[] var6 = this.d.box.get(var4[2]);
            if (var5 != null && var6 != null) {
               if (var4[1].equals(var4[2])) {
                  this.into(var4[1], var4[2]);
                  this.d.transition(var4[0], var4[1], var4[2], var4[3], 0.0);
                  this.d.sink = this.d.views;
               } else {
                  boolean var7 = false;

                  for (String[] var9 : var1) {
                     if (var9[1].equals(var4[2]) && var9[2].equals(var4[1])) {
                        var7 = true;
                     }
                  }

                  ArrayList var33 = new ArrayList();
                  if (!this.ancestor(var4[1], var4[2]) && !this.ancestor(var4[2], var4[1])) {
                     if (var6[1] >= var5[1] + var5[3] + 8.0) {
                        var33.add("VD");
                     }

                     if (var6[1] + var6[3] <= var5[1] - 8.0) {
                        var33.add("VU");
                     }

                     if (var6[0] >= var5[0] + var5[2] + 8.0) {
                        var33.add("HR");
                     }

                     if (var6[0] + var6[2] <= var5[0] - 8.0) {
                        var33.add("HL");
                     }

                     var33.add("SR");
                     var33.add("SL");
                  } else {
                     var33.add(var6[1] > var5[1] + 20.0 ? "VD" : "SR");
                  }

                  String var37 = (String)var33.get(0);
                  int var10 = Integer.MAX_VALUE;

                  for (String var12 : (Iterable<String>)(Iterable)(var33)) {
                     int var13 = this.hits(this.build(var12, var5, var6, 0.0, 0.0, false), var4[1], var4[2]) * 10
                        + (var12.startsWith("S") ? 3 : 0)
                        + (var7 && var12.equals("VU") ? 5 : 0)
                        + (var7 && var12.equals("HL") && var6[1] + var6[3] <= var5[1] ? 5 : 0);
                     if (var13 < var10) {
                        var10 = var13;
                        var37 = var12;
                     }
                  }

                  var2.add(new Object[]{var4, var37});
               }
            }
         }

         HashMap<String,List<Object[]>> var22 = new HashMap();

         for (Object[] var25 : (Iterable<Object[]>)(Iterable)(var2)) {
            String[] var27 = (String[])var25[0];
            String var30 = (String)var25[1];
            double[] var34 = this.d.box.get(var27[1]);
            double[] var38 = this.d.box.get(var27[2]);
            String var41 = sideOut(var30);
            String var44 = sideIn(var30);
            var22.computeIfAbsent(var27[1] + "|" + var41, var0 -> new ArrayList<>())
               .add(new Object[]{var25, "o", !var41.equals("T") && !var41.equals("B") ? var38[1] + var38[3] / 2.0 : var38[0] + var38[2] / 2.0});
            var22.computeIfAbsent(var27[2] + "|" + var44, var0 -> new ArrayList<>())
               .add(new Object[]{var25, "i", !var44.equals("T") && !var44.equals("B") ? var34[1] + var34[3] / 2.0 : var34[0] + var34[2] / 2.0});
         }

         HashMap<Object[],Double> var24 = new HashMap();
         HashMap<Object[],Double> var26 = new HashMap();

         for (Entry var31 : (Iterable<Entry>)(Iterable)(var22.entrySet())) {
            String var35 = (String)var31.getKey();
            String var39 = var35.substring(var35.lastIndexOf(124) + 1);
            double[] var42 = this.d.box.get(var35.substring(0, var35.lastIndexOf(124)));
            List<Object[]> var45 = (List)var31.getValue();
            var45.sort(Comparator.comparingDouble(var0 -> (Double)var0[2]));
            boolean var47 = var39.equals("L") || var39.equals("R");
            double var49 = var47 ? Math.min(var42[3] * 0.7, (double)(var45.size() - 1) * 14.0) : Math.min(var42[2] * 0.8, (double)(var45.size() - 1) * 24.0);

            for (int var15 = 0; var15 < var45.size(); var15++) {
               double var16 = var45.size() == 1 ? 0.0 : -var49 / 2.0 + var49 * (double)var15 / (double)(var45.size() - 1);
               (((Object[])var45.get(var15))[1].equals("o") ? var24 : var26).put((Object[])((Object[])var45.get(var15))[0], var16);
            }
         }

         var2.sort(Comparator.comparingDouble(var1x -> {
            String[] var2x = (String[])var1x[0];
            double[] var3 = this.d.box.get(var2x[1]);
            double[] var4x = this.d.box.get(var2x[2]);
            return Math.abs(var3[1] - var4x[1]) + Math.abs(var3[0] - var4x[0]);
         }));

         // d'abord tous les tracés, puis les étiquettes, placées là où elles ne coupent aucun trait
         Map<Object[], List> routed = new HashMap<>();
         this.segs.clear();
         for (Object[] var32 : (Iterable<Object[]>)(Iterable)(var2)) {
            String[] r36 = (String[])var32[0];
            List r48 = this.build((String)var32[1], this.d.box.get(r36[1]), this.d.box.get(r36[2]), var24.getOrDefault(var32, 0.0), var26.getOrDefault(var32, 0.0), true);
            routed.put(var32, r48);
            for (int si = 0; si + 1 < r48.size(); si++) this.segs.add(new double[]{((double[])r48.get(si))[0], ((double[])r48.get(si))[1], ((double[])r48.get(si + 1))[0], ((double[])r48.get(si + 1))[1]});
         }
         for (Object[] var32 : (Iterable<Object[]>)(Iterable)(var2)) {
            String[] var36 = (String[])var32[0];
            String var40 = (String)var32[1];
            double[] var43 = this.d.box.get(var36[1]);
            double[] var46 = this.d.box.get(var36[2]);
            List var48 = routed.get(var32);
            String var50 = var36[3] == null ? "" : var36[3];
            double var14 = (double)var50.length() * 6.2;
            double var18;
            double var51;
            if (var48.size() == 2) {
               double[] var20 = (double[])var48.get(0);
               double[] var21 = (double[])var48.get(1);
               if (Math.abs(var20[0] - var21[0]) < 0.5) {
                  var51 = var20[0] + 6.0;
                  var18 = (var20[1] + var21[1]) / 2.0 - 7.0;
               } else {
                  var51 = Math.min(var20[0], var21[0]) + 8.0;
                  var18 = var20[1] - 15.0;
               }
            } else if (var40.startsWith("V")) {
               double[] var52 = (double[])var48.get(1);
               double[] var56 = (double[])var48.get(2);
               if (Math.abs(var52[0] - var56[0]) > var14 + 16.0) {
                  var51 = Math.min(var52[0], var56[0]) + 8.0;
                  var18 = var52[1] - 15.0;
               } else {
                  var51 = ((double[])var48.get(0))[0] + 6.0;
                  var18 = (((double[])var48.get(0))[1] + var52[1]) / 2.0 - 7.0;
               }
            } else if (var40.startsWith("H")) {
               double[] var53 = (double[])var48.get(0);
               double[] var57 = (double[])var48.get(1);
               var51 = Math.min(var53[0], var57[0]) + 6.0;
               var18 = var53[1] - 15.0;
            } else {
               double[] var54 = (double[])var48.get(2);
               double[] var58 = (double[])var48.get(3);
               var51 = Math.min(var54[0], var58[0]) + 8.0;
               var18 = var54[1] - 15.0;
            }

            double[] var55 = this.freeLabel(var51, var18, var14);
            this.into(var36[1], var36[2]);
            this.d.poly(var36[0], var36[1], var36[2], var48, var50, var55[0], var55[1]);
            this.d.sink = this.d.views;
         }
      }
    }

    /** Activités internes des états (entry / do / exit) décrites dans la spécification. */
    @SuppressWarnings("unchecked")
    void internalActs(Object[] sm, List<Object> etats) {
        Map<String, String> ids = (Map<String, String>) sm[2];
        for (Object e : etats) {
            if (!(e instanceof Map)) continue;
            String id = ids.get(norm(Json.str(e, "nom")));
            RhpConvert.E st = id == null ? null : this.stateE.get(id);
            if (st == null) continue;
            List<String> lines = new ArrayList<>();
            String[][] k = {{"entree", "entry", "entry"}, {"activite", "doActivity", "do"}, {"sortie", "exit", "exit"}};
            int pos = 0;
            for (String[] kk : k) {
                String t = Json.str(e, kk[0]).strip();
                if (t.isEmpty()) continue;
                st.kids.add(pos++, new RhpConvert.E(kk[1], "xmi:type", "uml:Activity", "xmi:id", this.id("bh"), "name", t));
                lines.add(kk[2] + " / " + t);
                this.stat("activités internes");
            }
            if (!lines.isEmpty()) this.stateInt.put(id, lines);
        }
    }

    // ================================================================ « Améliorer avec l'IA »

    /** Complète le projet existant (octets .mdzip + modèle chargé) avec la spécification renvoyée par l'IA. */
    /** Ajouts ciblés (ex. un scénario) : pas d'architecture générée d'office. */
    static volatile boolean skipArch;
    /** Scénario demandé depuis un cas d'utilisation : nom du diagramme et propriétaire de l'interaction. */
    static volatile String sdName, sdOwner;

    static Object[] improve(Map<String, Object> spec, byte[] project, Model old) throws IOException {
        CdcGen g = new CdcGen(spec);
        g.old = old;
        byte[] out = g.generate(project);
        return new Object[]{out, g.sys, g.report(), g.warn};
    }

    String newPkg(String owner, String name) {
        String id = this.id("pkg");
        this.put(owner, new RhpConvert.E("packagedElement", "xmi:type", "uml:Package", "xmi:id", id, "name", name));
        this.stat("paquetages");
        return id;
    }

    void ph(String id) {
        if (id == null || this.el.containsKey(id)) return;
        RhpConvert.E h = this.holder.computeIfAbsent(id, k -> new RhpConvert.E("HOLDER"));
        this.el.put(id, h);
        this.placeholders.add(id);
    }

    void preseed() {
        this.rev = new Reverse(this.old);
        this.rev.spec();
        if (this.rev.sysId != null) {
            this.sysId = this.rev.sysId;
            this.sys = this.rev.sysName;
            this.nameOf.put(this.sysId, this.sys);
            this.ph(this.sysId);
        }
        for (Map.Entry<String, String> e : this.rev.actors.entrySet()) {
            this.actor.put(norm(e.getValue()), e.getKey());
            this.nameOf.put(e.getKey(), e.getValue());
            this.ph(e.getKey());
        }
        for (Map.Entry<String, String> e : this.rev.exts.entrySet()) {
            this.ext.put(norm(e.getValue()), e.getKey());
            this.nameOf.put(e.getKey(), e.getValue());
            this.ph(e.getKey());
        }
        for (Model.Req r : this.old.reqs) {
            String k = r.rid == null ? "" : r.rid.strip().toUpperCase(Locale.ROOT).replace(" ", "");
            String nm = this.old.byId.get(r.id).name;
            this.reqName.put(r.id, nm);
            this.reqText.put(r.id, r.text == null ? "" : r.text);
            this.nameOf.put(r.id, nm);
            this.ph(r.id);
            if (k.isEmpty()) continue;
            if (ReportGen.isNeed(this.old, r)) this.bes.putIfAbsent(k, r.id);
            else {
                this.req.putIfAbsent(k, r.id);
                this.reqCat.put(r.id, this.rev.category(r.id));
            }
        }
        for (Map.Entry<String, String> e : this.rev.ucs.entrySet()) {
            this.uc.put(norm(e.getValue()), e.getKey());
            this.nameOf.put(e.getKey(), e.getValue());
            this.ph(e.getKey());
        }
        for (Model.Rel r : this.old.rels)
            if (r.f() != null && r.t() != null && Model.KNOWN.contains(r.kind)) this.relId.putIfAbsent(r.f() + ">" + r.t() + ">" + r.kind, r.id);
        this.problemId = this.rev.problemId;
        for (Model.Rel r : this.old.rels) {
            if (!r.kind.equals("Association") || r.ends == null || r.ends.size() != 2) continue;
            String t0 = this.typeIn(r.ends.get(0)), t1 = this.typeIn(r.ends.get(1));
            boolean a0 = this.rev.actors.containsKey(t0) || this.rev.exts.containsKey(t0), a1 = this.rev.actors.containsKey(t1) || this.rev.exts.containsKey(t1);
            if (a0 && this.rev.ucs.containsKey(t1)) this.ucAssoc.add(new String[]{r.id, r.ends.get(0), r.ends.get(1), t0, t1});
            else if (a1 && this.rev.ucs.containsKey(t0)) this.ucAssoc.add(new String[]{r.id, r.ends.get(1), r.ends.get(0), t1, t0});
        }
        for (Model.Dia d : this.old.diagrams) this.oldDia.add(norm(d.name));
    }

    /** Association existante système ↔ élément : {association, extrémité typée système, extrémité typée élément}. */
    String[] oldAssoc(String sysId, String other) {
        if (this.old == null || !this.placeholders.contains(other)) return null;
        for (Model.Rel r : this.old.rels) {
            if (!r.kind.equals("Association") || r.ends == null || r.ends.size() != 2) continue;
            String t0 = this.typeIn(r.ends.get(0)), t1 = this.typeIn(r.ends.get(1));
            if (sysId.equals(t0) && other.equals(t1)) return new String[]{r.id, r.ends.get(0), r.ends.get(1)};
            if (sysId.equals(t1) && other.equals(t0)) return new String[]{r.id, r.ends.get(1), r.ends.get(0)};
        }
        return null;
    }

    String typeIn(String prop) {
        Model.El e = this.old.byId.get(prop);
        return e == null ? "" : e.el.getAttribute("type");
    }

    boolean oldRel(String kind, String a, String b) {
        if (this.old == null) return false;
        for (Model.Rel r : this.old.rels) if (r.kind.equals(kind) && r.from.contains(a) && r.to.contains(b)) return true;
        return false;
    }

    /** Le projet existant a-t-il déjà la machine à états du cycle de vie (cycle=true) ou des états du système ? */
    boolean oldSm(boolean cycle) {
        if (this.old == null) return false;
        for (Model.El e : this.old.byId.values()) {
            if (!e.type.equals("uml:StateMachine")) continue;
            boolean c = norm(e.name).contains("cycle");
            if (c != cycle) continue;
            for (Model.El x : this.old.byId.values()) if (x.type.equals("uml:State") && Reverse.under(x.el, e.el)) return true;
        }
        return false;
    }

    boolean oldSd(String reqName) {
        if (this.old == null) return false;
        String n = norm(reqName);
        if (n.isEmpty()) return false;
        for (Model.Dia d : this.old.diagrams) if (d.kind != null && d.kind.contains("Sequence") && norm(d.name).contains(n)) return true;
        return false;
    }
}
