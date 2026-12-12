package sixtm;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

final class RhpConvert {
   static final String UMLX = "http://www.omg.org/spec/UML/20131001/UML.xmi#";
   static final String PRIM = "http://www.omg.org/spec/UML/20131001/PrimitiveTypes.xmi#";
   static final Map<String, String> PRIMS = new HashMap<>();
   static final Map<String, String> TRACE;
   static final Set<String> SKIP_DEP;
   static final Set<String> SKIP_CLS;
   static final Map<String, String> SYS;
   static final String MODEL = "com.nomagic.magicdraw.uml_model.model";
   final sixtm.RhpReader P;
   final Map<String, String> map = new HashMap<>();
   final Map<String, sixtm.RhpConvert.E> el = new HashMap<>();
   final Map<String, String> ownerPkg = new HashMap<>();
   final List<String> apps = new ArrayList<>();
   final Map<String, Integer> stats = new TreeMap<>();
   final Map<String, String> signalEvent = new HashMap<>();
   final List<Runnable> pending = new ArrayList<>();
   final List<String> dropped = new ArrayList<>();
   final List<String> diaSkipped = new ArrayList<>();
   final Map<String, byte[]> extraFiles = new LinkedHashMap<>();
   final Map<String, String> endAssoc = new HashMap<>();
   final Map<String, String> initOf = new HashMap<>();
   final Map<String, List<String>> regionsOf = new HashMap<>();
   final List<Object[]> matrices = new ArrayList<>();
   final Random rnd = new Random();
   sixtm.RhpConvert.E root;
   final String rootId = "eee_1045467100313_135436_1";
   boolean sysml;
   int n;
   Object[] sc;
   static final String CRIT = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<callExpressionSpecification xmlns=\"http://www.nomagic.com/schemas/MagicDraw/StructuredExpression/2013\">\n    <taggedValues>\n        <entry key=\"name\">\n            <value>%s</value>\n        </entry>\n    </taggedValues>\n    <argument xsi:type=\"lookupExpressionSpecification\" symbol=\"THIS\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"/>\n    <expression xsi:type=\"dslRelationExpressionSpecification\" stereotype=\"%s\" includeSubtypes=\"true\" direction=\"DIRECT\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"/>\n</callExpressionSpecification>\n";

   static String esc(String var0) {
      if (var0 == null) {
         return "";
      } else {
         StringBuilder var1 = new StringBuilder();

         for (char var5 : var0.toCharArray()) {
            switch (var5) {
               case '\n':
                  var1.append("&#10;");
               case '\r':
                  break;
               case '"':
                  var1.append("&quot;");
                  break;
               case '&':
                  var1.append("&amp;");
                  break;
               case '\'':
                  var1.append("&apos;");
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

   static String rtf(String var0) {
      if (var0 != null && var0.stripLeading().startsWith("{\\rtf")) {
         var0 = var0.replace("\\\\", "\\");
         StringBuilder var1 = new StringBuilder();
         int var2 = 0;
         int var3 = 0;
         Integer var4 = null;
         int var5 = var0.length();
         Pattern var6 = Pattern.compile("\\\\([a-zA-Z]+)(-?\\d+)? ?");

         while (var2 < var5) {
            char var7 = var0.charAt(var2);
            if (var7 == '{') {
               var3++;
               var2++;
            } else if (var7 == '}') {
               if (var4 != null && var3 <= var4) {
                  var4 = null;
               }

               var3--;
               var2++;
            } else if (var7 == '\\') {
               if (var2 + 1 < var5 && var0.charAt(var2 + 1) == '\'') {
                  try {
                     byte[] var12 = new byte[]{(byte)Integer.parseInt(var0.substring(var2 + 2, var2 + 4), 16)};
                     if (var4 == null) {
                        var1.append(new String(var12, "windows-1252"));
                     }
                  } catch (Exception var10) {
                  }

                  var2 += 4;
               } else {
                  Matcher var8 = var6.matcher(var0);
                  var8.region(var2, var5);
                  if (var8.lookingAt()) {
                     String var9 = var8.group(1);
                     if (Set.of("fonttbl", "colortbl", "stylesheet", "info", "pict", "generator").contains(var9)) {
                        var4 = var3;
                     }

                     if (var4 == null && (var9.equals("par") || var9.equals("line"))) {
                        var1.append('\n');
                     }

                     if (var4 == null && var9.equals("tab")) {
                        var1.append('\t');
                     }

                     var2 = var8.end();
                  } else if (var2 + 1 < var5 && "\\{}".indexOf(var0.charAt(var2 + 1)) >= 0) {
                     if (var4 == null) {
                        var1.append(var0.charAt(var2 + 1));
                     }

                     var2 += 2;
                  } else {
                     var2 += 2;
                  }
               }
            } else {
               if (var4 == null && var7 != '\r' && var7 != '\n') {
                  var1.append(var7);
               }

               var2++;
            }
         }

         return var1.toString().replaceAll("\n{3,}", "\n\n").strip();
      } else {
         return var0 == null ? "" : var0;
      }
   }

   static String code(String var0) {
      return var0 == null ? "" : var0.replace("%0D\n", "\n").replace("%0D", "").strip();
   }

   RhpConvert(sixtm.RhpReader var1) {
      this.P = var1;
   }

   String nid(String var1) {
      return String.format("_rhp_%s_%05d", var1, ++this.n);
   }

   String cid(sixtm.RhpReader.RObj var1) {
      return var1 == null ? null : this.map.computeIfAbsent(var1.id, var0 -> "_rhp_" + var0.replace('-', '_'));
   }

   boolean known(sixtm.RhpReader.RObj var1) {
      return var1 != null && var1.id != null && this.map.get(var1.id) != null && this.el.containsKey(this.map.get(var1.id));
   }

   String mid(sixtm.RhpReader.RObj var1) {
      return this.known(var1) ? this.map.get(var1.id) : null;
   }

   void stat(String var1) {
      this.stats.merge(var1, 1, Integer::sum);
   }

   List<String> stereos(sixtm.RhpReader.RObj var1) {
      ArrayList<String> var2 = new ArrayList<>();

      for (Object var4 : var1.list("Stereotypes")) {
         if (var4 instanceof sixtm.RhpReader.RHandle) {
            sixtm.RhpReader.RHandle var5 = (sixtm.RhpReader.RHandle)var4;
            if (var5.name != null && !var5.name.isEmpty()) {
               var2.add(var5.name);
            } else {
               sixtm.RhpReader.RObj var6 = this.P.resolve(var5);
               var2.add(var6 != null ? var6.name() : "");
            }
         }
      }

      return var2;
   }

   void app(String var1, String var2, String var3, String... var4) {
      StringBuilder var5 = new StringBuilder("\t<" + var1 + " xmi:id='" + this.nid("app") + "' " + var2 + "='" + var3 + "'");

      for (byte var6 = 0; var6 + 1 < var4.length; var6 += 2) {
         if (var4[var6 + 1] != null && !var4[var6 + 1].isEmpty()) {
            var5.append(' ').append(var4[var6]).append("='").append(esc(var4[var6 + 1])).append('\'');
         }
      }

      this.apps.add(var5.append("/>").toString());
   }

   static boolean isPkg(sixtm.RhpConvert.E var0) {
      return var0.tag.equals("ROOT") || "uml:Package".equals(var0.type());
   }

   String reg(sixtm.RhpConvert.E var1, String var2) {
      this.el.put(var1.id(), var1);
      this.ownerPkg.put(var1.id(), var2);
      return var1.id();
   }

   String pkgOf(String var1) {
      return this.ownerPkg.getOrDefault(var1, "eee_1045467100313_135436_1");
   }

   void run() {
      this.root = new sixtm.RhpConvert.E("ROOT");

      for (sixtm.RhpReader.RObj var2 : this.P.by.values()) {
         for (Object var4 : var2.list("Stereotypes")) {
            if (var4 instanceof sixtm.RhpReader.RHandle
               && ("Block".equals(((sixtm.RhpReader.RHandle)var4).name) || "block".equals(((sixtm.RhpReader.RHandle)var4).name))) {
               this.sysml = true;
            }
         }
      }

      for (sixtm.RhpReader.RObj var7 : this.P.project.kids) {
         this.visit(var7, this.root, "eee_1045467100313_135436_1");
      }

      for (int var6 = 0; var6 < this.pending.size(); var6++) {
         this.pending.get(var6).run();
      }
   }

   void visit(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      String var4 = var1.cls;
      if (!SKIP_CLS.contains(var4) && !var4.startsWith("CGI")) {
         switch (var4) {
            case "ISubsystem":
               this.vSubsystem(var1, var2, var3);
               break;
            case "IRequirement":
               this.vRequirement(var1, var2, var3);
               break;
            case "IActor":
               this.vActor(var1, var2, var3);
               break;
            case "IUseCase":
               this.vUseCase(var1, var2, var3);
               break;
            case "IClass":
               this.vClass(var1, var2, var3);
               break;
            case "IEvent":
               this.vEvent(var1, var2, var3);
               break;
            case "IAttribute":
               this.attrLike(var1, var2);
               this.ownerPkg.put(this.cid(var1), var3);
               this.stat("propriétés");
               this.kids(var1, this.el.get(this.cid(var1)), var3);
               break;
            case "IPart":
               this.vPart(var1, var2, var3);
               break;
            case "IPort":
               this.vPort(var1, var2, var3);
               break;
            case "IPrimitiveOperation":
               this.vOperation(var1, var2, var3);
               break;
            case "IReception":
               this.vReception(var1, var2, var3);
               break;
            case "IType":
               this.vType(var1, var2, var3);
               break;
            case "IStateChart":
               this.vStateChart(var1, var2, var3);
               break;
            case "IActivityGraph":
               this.vActivity(var1, var2, var3);
               break;
            case "IMSC":
               this.vMsc(var1, var2, var3);
               break;
            case "IMatrixInstance":
               this.matrices.add(new Object[]{var1, var2, var3});
               break;
            case "ITableInstance":
               this.dropped.add("tableau Rhapsody");
               break;
            case "IComment":
               sixtm.RhpConvert.E var7 = var2.add(
                  new sixtm.RhpConvert.E(
                     "ownedComment",
                     "xmi:type",
                     "uml:Comment",
                     "xmi:id",
                     this.cid(var1),
                     "body",
                     rtf(var1.str("_body").isEmpty() ? (var1.str("_description").isEmpty() ? var1.name() : var1.str("_description")) : var1.str("_body"))
                  )
               );
               this.el.put(var7.id(), var7);
         }
      }
   }

   void kids(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3, String... var4) {
      Set var5 = Set.of(var4);

      for (sixtm.RhpReader.RObj var7 : var1.kids) {
         if (!var5.contains(var7.cls)) {
            this.visit(var7, var2, var3);
         }
      }

      for (sixtm.RhpReader.RObj var9 : var1.kids) {
         if (var9.cls.equals("IDependency")) {
            this.pending.add(() -> this.dependency(var9, var1));
         } else if (var9.cls.equals("IAssociationEnd")) {
            this.pending.add(() -> this.assocEnd(var9, var1));
         } else if (var9.cls.equals("IObjectLink")) {
            this.pending.add(() -> this.connector(var9, var1, var2));
         }
      }
   }

   String tagIn(sixtm.RhpConvert.E var1, String var2, String var3) {
      return isPkg(var1) ? var2 : var3;
   }

   void vSubsystem(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      boolean var4 = false;

      for (sixtm.RhpReader.RObj var6 : var1.kids) {
         if ((!var6.cls.equals("IClass") || !var6.name().equals("TopLevel") || !var6.kids.isEmpty())
            && !SKIP_CLS.contains(var6.cls)
            && !var6.cls.startsWith("CGI")) {
            var4 = true;
         }
      }

      if (var4 || !var1.name().equals("Default")) {
         sixtm.RhpConvert.E var7 = var2.add(new sixtm.RhpConvert.E("packagedElement", "xmi:type", "uml:Package", "xmi:id", this.cid(var1), "name", var1.name()));
         this.reg(var7, var3);
         this.stat("paquetages");
         this.kids(var1, var7, this.cid(var1));
      }
   }

   void vRequirement(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      sixtm.RhpConvert.E var4 = var2.add(
         new sixtm.RhpConvert.E(this.tagIn(var2, "packagedElement", "nestedClassifier"), "xmi:type", "uml:Class", "xmi:id", this.cid(var1), "name", var1.name())
      );
      this.reg(var4, var3);
      this.stat("exigences");
      String var5 = rtf(var1.str("_body"));
      if (var5.isEmpty()) {
         var5 = rtf(var1.str("_specification"));
      }

      this.app("sysml:Requirement", "base_Class", this.cid(var1), "Id", var1.str("reqID"), "Text", var5);
      this.kids(var1, var4, var3);
   }

   void vActor(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      sixtm.RhpConvert.E var4 = var2.add(
         new sixtm.RhpConvert.E(this.tagIn(var2, "packagedElement", "nestedClassifier"), "xmi:type", "uml:Actor", "xmi:id", this.cid(var1), "name", var1.name())
      );
      this.reg(var4, var3);
      this.stat("acteurs");

      for (sixtm.RhpReader.RObj var6 : var1.kids) {
         if (var6.cls.equals("IPort")) {
            this.dropped.add("port sur un acteur");
         }
      }

      this.kids(var1, var4, var3, "IPort", "IReception");
      this.behaviourOwner(var1, var4);
   }

   void vUseCase(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      sixtm.RhpConvert.E var4 = var2.add(new sixtm.RhpConvert.E("packagedElement", "xmi:type", "uml:UseCase", "xmi:id", this.cid(var1), "name", var1.name()));
      this.reg(var4, var3);
      this.stat("cas d'utilisation");
      this.kids(var1, var4, var3);
   }

   void vClass(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      List var4 = this.stereos(var1);
      if (var1.name().equals("TopLevel")) {
         boolean var5 = false;

         for (sixtm.RhpReader.RObj var7 : var1.kids) {
            if (Set.of("IPart", "IObjectLink", "IAttribute", "IPort").contains(var7.cls)) {
               var5 = true;
            }
         }

         if (!var5) {
            return;
         }
      }

      sixtm.RhpConvert.E var8 = var2.add(
         new sixtm.RhpConvert.E(this.tagIn(var2, "packagedElement", "nestedClassifier"), "xmi:type", "uml:Class", "xmi:id", this.cid(var1), "name", var1.name())
      );
      this.reg(var8, var3);
      if (var4.contains("interfaceBlock") || var4.contains("InterfaceBlock")) {
         this.app("sysml:InterfaceBlock", "base_Class", this.cid(var1));
         this.stat("blocs d'interface");
      } else if (!var4.contains("Block") && !var4.contains("block") && !this.sysml) {
         this.stat("classes");
      } else {
         this.app("sysml:Block", "base_Class", this.cid(var1));
         this.stat("blocs");
      }

      this.kids(var1, var8, var3);
      this.behaviourOwner(var1, var8);
   }

   void behaviourOwner(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2) {
      sixtm.RhpReader.RObj var3 = this.P.resolve(var1.get("_itsStateChart"));
      if (var3 != null) {
         this.pending.add(() -> {
            String var3x = this.map.get(var3.id);
            if (var3x != null && this.el.containsKey(var3x)) {
               var2.a.put("classifierBehavior", var3x);
            }
         });
      }
   }

   void vEvent(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      sixtm.RhpConvert.E var4 = var2.add(
         new sixtm.RhpConvert.E(
            this.tagIn(var2, "packagedElement", "nestedClassifier"), "xmi:type", "uml:Signal", "xmi:id", this.cid(var1), "name", var1.name()
         )
      );
      this.reg(var4, var3);
      this.stat("signaux");

      for (Object var6 : var1.list("Args")) {
         if (var6 instanceof sixtm.RhpReader.RObj) {
            this.attrLike((sixtm.RhpReader.RObj)var6, var4);
         }
      }
   }

   String signalEv(String var1, String var2, String var3) {
      String var4 = var1 != null ? var1 : "name:" + var2;
      if (this.signalEvent.containsKey(var4)) {
         return this.signalEvent.get(var4);
      } else {
         String var5 = var1 != null ? this.pkgOf(var1) : (var3 != null ? var3 : "eee_1045467100313_135436_1");
         sixtm.RhpConvert.E var6 = this.el.getOrDefault(var5, this.root);
         String var7 = this.nid("ev");
         sixtm.RhpConvert.E var8 = var6.add(
            new sixtm.RhpConvert.E(
               "packagedElement", "xmi:type", "uml:SignalEvent", "xmi:id", var7, "name", var1 != null ? this.el.get(var1).a.get("name") : var2, "signal", var1
            )
         );
         this.el.put(var7, var8);
         this.ownerPkg.put(var7, var5);
         this.signalEvent.put(var4, var7);
         return var7;
      }
   }

   void typeRef(sixtm.RhpConvert.E var1, Object var2) {
      sixtm.RhpReader.RObj var3 = this.P.resolve(var2);
      if (this.known(var3)) {
         var1.a.put("type", this.map.get(var3.id));
      } else {
         String var4 = var3 != null
            ? var3.name()
            : (
               var2 instanceof List && !((List)var2).isEmpty() && ((List)var2).get(0) instanceof sixtm.RhpReader.RHandle
                  ? ((sixtm.RhpReader.RHandle)((List)var2).get(0)).name
                  : ""
            );
         if (var4 == null) {
            var4 = "";
         }

         if (var3 != null && var3.cls.equals("IType") && var4.isEmpty()) {
            var4 = var3.str("_declaration");
         }

         String var5 = PRIMS.get(var4.strip().toLowerCase());
         if (var5 != null) {
            var1.add(new sixtm.RhpConvert.E("type", "href", "http://www.omg.org/spec/UML/20131001/PrimitiveTypes.xmi#" + var5));
         }
      }
   }

   sixtm.RhpConvert.E attrLike(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2) {
      sixtm.RhpConvert.E var3 = var2.add(
         new sixtm.RhpConvert.E("ownedAttribute", "xmi:type", "uml:Property", "xmi:id", this.cid(var1), "name", var1.name(), "visibility", "public")
      );
      this.el.put(this.cid(var1), var3);
      Object var4 = var1.get("_typeOf");
      if (var4 != null) {
         this.pending.add(() -> this.typeRef(var3, var4));
      }

      return var3;
   }

   void vPart(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      sixtm.RhpConvert.E var4 = var2.add(
         new sixtm.RhpConvert.E(
            "ownedAttribute", "xmi:type", "uml:Property", "xmi:id", this.cid(var1), "name", var1.name(), "visibility", "public", "aggregation", "composite"
         )
      );
      this.reg(var4, var3);
      this.stat("parts");
      Object var5 = var1.get("_otherClass");
      this.pending.add(() -> this.typeRef(var4, var5));
      if ("uml:Class".equals(var2.type()) && var1.parent != null) {
         this.pending.add(() -> this.partAssoc(var1, var4));
      }
   }

   void partAssoc(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2) {
      String var3 = var2.a.get("type");
      String var4 = this.map.get(var1.parent.id);
      if (var3 != null && var4 != null && this.el.containsKey(var4) && !var2.a.containsKey("association")) {
         sixtm.RhpConvert.E var5 = this.el.getOrDefault(this.pkgOf(var4), this.root);
         String var6 = this.nid("ac");
         String var7 = this.nid("ae");
         sixtm.RhpConvert.E var8 = var5.add(new sixtm.RhpConvert.E("packagedElement", "xmi:type", "uml:Association", "xmi:id", var6));
         var8.add(new sixtm.RhpConvert.E("memberEnd", "xmi:idref", var2.id()));
         var8.add(new sixtm.RhpConvert.E("memberEnd", "xmi:idref", var7));
         sixtm.RhpConvert.E var9 = var8.add(
            new sixtm.RhpConvert.E("ownedEnd", "xmi:type", "uml:Property", "xmi:id", var7, "visibility", "public", "type", var4, "association", var6)
         );
         var2.a.put("association", var6);
         this.el.put(var6, var8);
         this.el.put(var7, var9);
         this.ownerPkg.put(var6, this.pkgOf(var4));
         this.endAssoc.put(var2.id(), var6);
         this.endAssoc.put(var7, var6);
      }
   }

   void vPort(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      if (!"uml:Actor".equals(var2.type())) {
         List var4 = this.stereos(var1);
         sixtm.RhpConvert.E var5 = var2.add(
            new sixtm.RhpConvert.E(
               "ownedAttribute",
               "xmi:type",
               "uml:Port",
               "xmi:id",
               this.cid(var1),
               "name",
               var1.name(),
               "visibility",
               "public",
               "aggregation",
               "composite",
               "isConjugated",
               "1".equals(var1.str("_reversed")) ? "true" : null,
               "isBehavior",
               "1".equals(var1.str("_behavioral")) ? "true" : null
            )
         );
         this.reg(var5, var3);
         this.stat("ports");
         if (var4.contains("proxyPort") || var4.contains("ProxyPort")) {
            this.app("sysml:ProxyPort", "base_Port", this.cid(var1));
         } else if (var4.contains("fullPort") || var4.contains("FullPort")) {
            this.app("sysml:FullPort", "base_Port", this.cid(var1));
         }

         Object var6 = var1.get("_otherClass");
         this.pending.add(() -> this.typeRef(var5, var6));
         this.kids(var1, var5, var3);
      }
   }

   void vOperation(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      if (!"uml:Actor".equals(var2.type()) && !"uml:UseCase".equals(var2.type())) {
         sixtm.RhpConvert.E var4 = var2.add(
            new sixtm.RhpConvert.E("ownedOperation", "xmi:type", "uml:Operation", "xmi:id", this.cid(var1), "name", var1.name(), "visibility", "public")
         );
         this.reg(var4, var3);
         this.stat("opérations");

         for (Object var6 : var1.list("Args")) {
            if (var6 instanceof sixtm.RhpReader.RObj) {
               sixtm.RhpReader.RObj var7 = (sixtm.RhpReader.RObj)var6;
               String var9 = var7.str("_argumentDirection");

               String var8 = switch (var9) {
                  case "Out" -> "out";
                  case "InOut" -> "inout";
                  default -> "in";
               };
               sixtm.RhpConvert.E var15 = var4.add(
                  new sixtm.RhpConvert.E("ownedParameter", "xmi:type", "uml:Parameter", "xmi:id", this.cid(var7), "name", var7.name(), "direction", var8)
               );
               this.el.put(this.cid(var7), var15);
               Object var16 = var7.get("_typeOf");
               this.pending.add(() -> this.typeRef(var15, var16));
            }
         }

         List var11 = var1.list("_itsBody");
         if (!var11.isEmpty() && var11.get(0) instanceof sixtm.RhpReader.RObj) {
            String var12 = code(((sixtm.RhpReader.RObj)var11.get(0)).str("_bodyData"));
            if (!var12.isEmpty()) {
               String var13 = this.nid("ob");
               sixtm.RhpConvert.E var14 = var2.add(
                  new sixtm.RhpConvert.E(
                     "ownedBehavior", "xmi:type", "uml:OpaqueBehavior", "xmi:id", var13, "name", var1.name(), "specification", this.cid(var1)
                  )
               );
               var14.add(new sixtm.RhpConvert.E("body")).text = var12;
               var14.add(new sixtm.RhpConvert.E("language")).text = "C++";
               var4.a.put("method", var13);
            }
         }

         this.kids(var1, var4, var3);
      }
   }

   void vReception(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      if ("uml:Class".equals(var2.type())) {
         sixtm.RhpReader.RObj var4 = this.P.resolve(var1.get("_event"));
         sixtm.RhpConvert.E var5 = var2.add(
            new sixtm.RhpConvert.E(
               "ownedReception",
               "xmi:type",
               "uml:Reception",
               "xmi:id",
               this.cid(var1),
               "name",
               !var1.name().isEmpty() ? var1.name() : (var4 != null ? var4.name() : ""),
               "visibility",
               "public"
            )
         );
         this.reg(var5, var3);
         this.stat("réceptions");
         if (var4 != null) {
            this.pending.add(() -> {
               if (this.known(var4)) {
                  var5.a.put("signal", this.map.get(var4.id));
               }
            });
         }

         this.kids(var1, var5, var3);
      }
   }

   void vType(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      boolean var4 = var1.str("_kind").equals("Enumeration");

      for (sixtm.RhpReader.RObj var6 : var1.kids) {
         if (var6.cls.equals("IEnumerationLiteral")) {
            var4 = true;
         }
      }

      if (var4) {
         sixtm.RhpConvert.E var9 = var2.add(
            new sixtm.RhpConvert.E(
               this.tagIn(var2, "packagedElement", "nestedClassifier"), "xmi:type", "uml:Enumeration", "xmi:id", this.cid(var1), "name", var1.name()
            )
         );
         this.reg(var9, var3);
         this.stat("énumérations");

         for (sixtm.RhpReader.RObj var7 : var1.kids) {
            if (var7.cls.equals("IEnumerationLiteral")) {
               sixtm.RhpConvert.E var8 = var9.add(
                  new sixtm.RhpConvert.E("ownedLiteral", "xmi:type", "uml:EnumerationLiteral", "xmi:id", this.cid(var7), "name", var7.name())
               );
               this.el.put(this.cid(var7), var8);
            }
         }
      } else if ((var1.str("_kind").equals("Structure") || var1.str("_kind").equals("Typedef")) && !var1.name().isEmpty()) {
         sixtm.RhpConvert.E var10 = var2.add(
            new sixtm.RhpConvert.E(
               this.tagIn(var2, "packagedElement", "nestedClassifier"), "xmi:type", "uml:DataType", "xmi:id", this.cid(var1), "name", var1.name()
            )
         );
         this.reg(var10, var3);
         this.stat("types");
      }
   }

   void dependency(sixtm.RhpReader.RObj var1, sixtm.RhpReader.RObj var2) {
      List var3 = this.stereos(var1);
      String var4 = null;

      for (String var6 : (Iterable<String>)(Iterable)(var3)) {
         if (TRACE.containsKey(var6.toLowerCase())) {
            var4 = TRACE.get(var6.toLowerCase());
         }
      }

      if (var4 == null) {
         for (String var15 : (Iterable<String>)(Iterable)(var3)) {
            if (SKIP_DEP.contains(var15)) {
               return;
            }
         }
      }

      sixtm.RhpReader.RObj var14 = this.P.resolve(var1.get("_dependent"));
      if (var14 == null) {
         var14 = var2;
      }

      sixtm.RhpReader.RObj var16 = this.P.resolve(var1.get("_dependsOn"));
      if (!this.known(var14) || !this.known(var16)) {
         this.dropped.add("lien vers un élément non converti");
      } else if (var14 != var16) {
         String var7 = this.map.get(var14.id);
         String var8 = this.map.get(var16.id);
         String var9 = this.pkgOf(var7);
         sixtm.RhpConvert.E var10 = this.el.getOrDefault(var9, this.root);
         String var11 = this.cid(var1);
         sixtm.RhpConvert.E var12 = var10.add(
            new sixtm.RhpConvert.E(
               "packagedElement",
               "xmi:type",
               var4 != null ? "uml:Abstraction" : "uml:Dependency",
               "xmi:id",
               var11,
               "name",
               var4 != null ? null : (var3.isEmpty() ? var1.name() : null)
            )
         );
         var12.add(new sixtm.RhpConvert.E("client", "xmi:idref", var7));
         var12.add(new sixtm.RhpConvert.E("supplier", "xmi:idref", var8));
         this.el.put(var11, var12);
         this.ownerPkg.put(var11, var9);
         if (var4 != null) {
            this.app("sysml:" + var4, "base_Abstraction", var11);
            this.stat("liens " + var4);
         } else {
            this.stat("dépendances");
         }
      }
   }

   void assocEnd(sixtm.RhpReader.RObj var1, sixtm.RhpReader.RObj var2) {
      if (var1.id == null || this.map.get(var1.id) == null || !this.el.containsKey(this.map.get(var1.id))) {
         sixtm.RhpReader.RObj var3 = this.P.resolve(var1.get("_inverse"));
         sixtm.RhpReader.RObj var4 = this.P.resolve(var1.get("_otherClass"));
         if (this.known(var2) && this.known(var4)) {
            String var5 = this.pkgOf(this.map.get(var2.id));
            sixtm.RhpConvert.E var6 = this.el.getOrDefault(var5, this.root);
            String var7 = this.nid("as");
            sixtm.RhpConvert.E var8 = var6.add(new sixtm.RhpConvert.E("packagedElement", "xmi:type", "uml:Association", "xmi:id", var7));
            this.el.put(var7, var8);
            this.ownerPkg.put(var7, var5);
            ArrayList<String[]> var9 = new ArrayList<>();
            var9.add(new String[]{this.cid(var1), this.map.get(var4.id), var1.name(), String.valueOf(!var1.str("_navigability").equals("NonNavigable"))});
            if (var3 != null && var3.parent != null && this.known(var3.parent)) {
               sixtm.RhpReader.RObj var10 = this.P.resolve(var3.get("_otherClass"));
               var9.add(
                  new String[]{
                     this.cid(var3),
                     this.known(var10) ? this.map.get(var10.id) : this.map.get(var2.id),
                     var3.name(),
                     String.valueOf(!var3.str("_navigability").equals("NonNavigable"))
                  }
               );
            } else {
               var9.add(new String[]{this.nid("ae"), this.map.get(var2.id), "", "false"});
            }

            for (String[] var11 : (Iterable<String[]>)(Iterable)(var9)) {
               var8.add(new sixtm.RhpConvert.E("memberEnd", "xmi:idref", var11[0]));
            }

            for (String[] var16 : (Iterable<String[]>)(Iterable)(var9)) {
               if (var16[3].equals("true")) {
                  var8.add(new sixtm.RhpConvert.E("navigableOwnedEnd", "xmi:idref", var16[0]));
               }
            }

            for (String[] var17 : (Iterable<String[]>)(Iterable)(var9)) {
               sixtm.RhpConvert.E var12 = var8.add(
                  new sixtm.RhpConvert.E(
                     "ownedEnd",
                     "xmi:type",
                     "uml:Property",
                     "xmi:id",
                     var17[0],
                     "name",
                     var17[2].isEmpty() ? null : var17[2],
                     "visibility",
                     "public",
                     "type",
                     var17[1],
                     "association",
                     var7
                  )
               );
               this.el.put(var17[0], var12);
               this.endAssoc.put(var17[0], var7);
            }

            this.stat("associations");
         }
      }
   }

   void connector(sixtm.RhpReader.RObj var1, sixtm.RhpReader.RObj var2, sixtm.RhpConvert.E var3) {
      if (this.known(var2)) {
         String[] var4 = this.cend(var1.get("_fromLink"), var1.get("_fromPort"));
         String[] var5 = this.cend(var1.get("_toLink"), var1.get("_toPort"));
         if (var4[0] != null && var5[0] != null) {
            String var6 = this.cid(var1);
            sixtm.RhpConvert.E var7 = var3.add(
               new sixtm.RhpConvert.E("ownedConnector", "xmi:type", "uml:Connector", "xmi:id", var6, "name", var1.name(), "visibility", "public")
            );
            this.el.put(var6, var7);

            for (String[] var11 : new String[][]{var4, var5}) {
               var7.add(new sixtm.RhpConvert.E("end", "xmi:type", "uml:ConnectorEnd", "xmi:id", this.nid("ce"), "role", var11[0], "partWithPort", var11[1]));
            }

            this.stat("connecteurs");
         } else {
            this.dropped.add("connecteur incomplet");
         }
      }
   }

   String[] cend(Object var1, Object var2) {
      sixtm.RhpReader.RObj var3 = this.P.resolve(var1);
      sixtm.RhpReader.RObj var4 = this.P.resolve(var2);
      String var5 = var4 != null ? this.map.get(var4.id) : null;
      String var6 = var3 != null ? this.map.get(var3.id) : null;
      if (var5 != null && this.el.containsKey(var5)) {
         return new String[]{var5, var6 != null && this.el.containsKey(var6) ? var6 : null};
      } else {
         return var6 != null && this.el.containsKey(var6) ? new String[]{var6, null} : new String[]{null, null};
      }
   }

   static boolean behavOwner(sixtm.RhpConvert.E var0) {
      return Set.of("uml:Class", "uml:Actor", "uml:UseCase").contains(var0.type());
   }

   void vStateChart(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      sixtm.RhpConvert.E var4 = var2.add(
         new sixtm.RhpConvert.E(
            behavOwner(var2) ? "ownedBehavior" : "packagedElement", "xmi:type", "uml:StateMachine", "xmi:id", this.cid(var1), "name", var1.name()
         )
      );
      this.reg(var4, var3);
      this.stat("machines à états");
      this.pending.add(() -> this.fillStatechart(var1, var4, var3));
   }

   String[] labelParts(sixtm.RhpReader.RObj var1) {
      String var2 = null;
      String var3 = null;
      String var4 = null;
      String var5 = null;

      for (sixtm.RhpReader.RObj var7 : var1.kids) {
         if (var7.cls.equals("ILabel")) {
            for (sixtm.RhpReader.RObj var9 : var7.kids) {
               if (Set.of("IInterfaceItemTrigger", "IEventTrigger", "ITrigger", "ITimeoutTrigger").contains(var9.cls)) {
                  var2 = var9.str("_body").isEmpty() ? var9.name() : var9.str("_body");
                  sixtm.RhpReader.RObj var10 = this.P.resolve(var9.get("_itsInterfaceItem"));
                  var3 = var10 != null ? var10.id : null;
               } else if (var9.cls.equals("IGuard")) {
                  var4 = var9.str("_body");
               } else if (var9.cls.equals("IAction")) {
                  var5 = code(var9.str("_body"));
               }
            }
         }
      }

      return new String[]{var2, var3, var4, var5};
   }

   String evFor(String var1, String var2, String var3) {
      sixtm.RhpReader.RObj var4 = var2 == null ? null : this.P.by.get(var2);
      if (this.known(var4) && "uml:Signal".equals(this.el.get(this.map.get(var4.id)).type())) {
         return this.signalEv(this.map.get(var4.id), null, null);
      } else if (var1 != null && !var1.isEmpty()) {
         String var5 = var1.split("\\(")[0].strip();

         for (sixtm.RhpReader.RObj var7 : this.P.by.values()) {
            if (var7.cls.equals("IEvent") && var7.name().equals(var5) && this.known(var7)) {
               return this.signalEv(this.map.get(var7.id), null, null);
            }
         }

         return this.signalEv(null, var1, var3);
      } else {
         return null;
      }
   }

   void fillStatechart(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      ArrayList<RhpReader.RObj> var4 = new ArrayList<>();

      for (sixtm.RhpReader.RObj var6 : var1.kids) {
         if (Set.of("IState", "IBranch", "IConnector", "IAcceptEventAction", "ICallOperation").contains(var6.cls)) {
            var4.add(var6);
         }
      }

      HashMap<String,List<sixtm.RhpReader.RObj>> var13 = new HashMap();
      sixtm.RhpReader.RObj var14 = null;

      for (sixtm.RhpReader.RObj var8 : (Iterable<sixtm.RhpReader.RObj>)(Iterable)(var4)) {
         String var9 = sixtm.RhpReader.guid(var8.str("_parent"));
         if ((var9 == null || var9.isEmpty()) && var8.cls.equals("IState")) {
            var14 = var8;
         }

         var13.computeIfAbsent(var9 == null ? "" : var9, var0 -> new ArrayList<>()).add(var8);
      }

      if (var14 != null) {
         HashMap<String,sixtm.RhpConvert.E> var15 = new HashMap();
         sixtm.RhpConvert.E var16 = var2.add(new sixtm.RhpConvert.E("region", "xmi:type", "uml:Region", "xmi:id", this.nid("rg"), "visibility", "public"));
         this.sc = new Object[]{var1, var15, var16};
         this.fillState(var14, var16, var13, var15);
         this.initial(var14, var16);

         for (sixtm.RhpReader.RObj var10 : var1.kids) {
            if (var10.cls.equals("ITransition")) {
               String var11 = sixtm.RhpReader.guid(var10.str("_itsSource"));
               String var12 = sixtm.RhpReader.guid(var10.str("_itsTarget"));
               if (this.map.get(var11) != null
                  && this.map.get(var12) != null
                  && this.el.containsKey(this.map.get(var11))
                  && this.el.containsKey(this.map.get(var12))) {
                  this.transition(var10, var15.getOrDefault(var11, var16), this.map.get(var11), this.map.get(var12), var3);
               }
            }
         }
      }
   }

   void fillState(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, Map<String, List<sixtm.RhpReader.RObj>> var3, Map<String, sixtm.RhpConvert.E> var4) {
      for (sixtm.RhpReader.RObj var6 : var3.getOrDefault(var1.id, List.of())) {
         if (var6.cls.equals("IState")) {
            String var13 = var6.str("_stateType");
            sixtm.RhpConvert.E var15;
            if (Set.of("Termination", "TerminationState", "Final", "FinalState").contains(var13)) {
               var15 = var2.add(
                  new sixtm.RhpConvert.E(
                     "subvertex",
                     "xmi:type",
                     "uml:FinalState",
                     "xmi:id",
                     this.cid(var6),
                     "name",
                     var6.name().isEmpty() ? null : var6.name(),
                     "visibility",
                     "public"
                  )
               );
            } else {
               var15 = var2.add(
                  new sixtm.RhpConvert.E("subvertex", "xmi:type", "uml:State", "xmi:id", this.cid(var6), "name", var6.name(), "visibility", "public")
               );
               this.stateActions(var6, var15);
            }

            this.el.put(this.cid(var6), var15);
            var4.put(var6.id, var2);
            List var16 = var3.getOrDefault(var6.id, List.of());
            if (!var16.isEmpty()) {
               if (var13.equals("And")) {
                  for (sixtm.RhpReader.RObj var11 : (Iterable<sixtm.RhpReader.RObj>)(Iterable)(var16)) {
                     sixtm.RhpConvert.E var12 = var15.add(
                        new sixtm.RhpConvert.E(
                           "region",
                           "xmi:type",
                           "uml:Region",
                           "xmi:id",
                           this.cid(var11),
                           "name",
                           var11.name().isEmpty() ? null : var11.name(),
                           "visibility",
                           "public"
                        )
                     );
                     this.regionsOf.computeIfAbsent(var6.id, var0 -> new ArrayList<>()).add(var12.id());
                     this.el.put(this.cid(var11), var12);
                     var4.put(var11.id, var12);
                     this.fillState(var11, var12, var3, var4);
                     this.initial(var11, var12);
                  }
               } else {
                  sixtm.RhpConvert.E var10 = var15.add(
                     new sixtm.RhpConvert.E("region", "xmi:type", "uml:Region", "xmi:id", this.nid("rg"), "visibility", "public")
                  );
                  this.regionsOf.computeIfAbsent(var6.id, var0 -> new ArrayList<>()).add(var10.id());
                  this.fillState(var6, var10, var3, var4);
                  this.initial(var6, var10);
               }
            }
         } else {
            String var8 = var6.str("_connectorType");

            String var7 = switch (var8) {
               case "Condition" -> "choice";
               case "History" -> "shallowHistory";
               case "DeepHistory" -> "deepHistory";
               case "Termination" -> "terminate";
               case "Fork" -> "fork";
               case "Join" -> "join";
               case "EntryPoint" -> "entryPoint";
               case "ExitPoint" -> "exitPoint";
               default -> "junction";
            };
            sixtm.RhpConvert.E var14 = var2.add(
               new sixtm.RhpConvert.E(
                  "subvertex",
                  "xmi:type",
                  "uml:Pseudostate",
                  "xmi:id",
                  this.cid(var6),
                  "name",
                  var6.name().isEmpty() ? null : var6.name(),
                  "visibility",
                  "public",
                  "kind",
                  var7
               )
            );
            this.el.put(this.cid(var6), var14);
            var4.put(var6.id, var2);
         }
      }
   }

   void initial(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2) {
      String var3 = sixtm.RhpReader.guid(var1.str("_defaultTrans"));
      sixtm.RhpReader.RObj var4 = (sixtm.RhpReader.RObj)this.sc[0];

      for (sixtm.RhpReader.RObj var6 : var4.kids) {
         if (var6.cls.equals("IDefaultDrvdTrans") && (var6.id.equals(var3) || var1.id.equals(sixtm.RhpReader.guid(var6.str("_ofState"))))) {
            String var7 = sixtm.RhpReader.guid(var6.str("_itsTarget"));
            if (this.map.get(var7) != null) {
               String var8 = this.nid("ini");
               sixtm.RhpConvert.E var9 = new sixtm.RhpConvert.E("subvertex", "xmi:type", "uml:Pseudostate", "xmi:id", var8, "visibility", "public");
               var2.kids.add(0, var9);
               this.el.put(var8, var9);
               this.initOf.put(var6.id, var8);
               this.pending.add(() -> {
                  if (this.el.containsKey(this.map.get(var7))) {
                     this.transition(var6, var2, var8, this.map.get(var7), "eee_1045467100313_135436_1");
                  }
               });
               break;
            }
         }
      }
   }

   void transition(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3, String var4, String var5) {
      String[] var6 = this.labelParts(var1);
      String var7 = this.cid(var1);
      sixtm.RhpConvert.E var8 = var2.add(
         new sixtm.RhpConvert.E("transition", "xmi:type", "uml:Transition", "xmi:id", var7, "visibility", "public", "source", var3, "target", var4)
      );
      this.el.put(var7, var8);
      this.stat("transitions");
      String var9 = this.evFor(var6[0], var6[1], var5);
      if (var9 != null) {
         var8.add(new sixtm.RhpConvert.E("trigger", "xmi:type", "uml:Trigger", "xmi:id", this.nid("tr"), "visibility", "public", "event", var9));
      }

      if (var6[2] != null && !var6[2].isEmpty()) {
         String var10 = this.nid("gd");
         var8.a.put("guard", var10);
         sixtm.RhpConvert.E var11 = var8.add(new sixtm.RhpConvert.E("ownedRule", "xmi:type", "uml:Constraint", "xmi:id", var10));
         sixtm.RhpConvert.E var12 = var11.add(new sixtm.RhpConvert.E("specification", "xmi:type", "uml:OpaqueExpression", "xmi:id", this.nid("ex")));
         var12.add(new sixtm.RhpConvert.E("body")).text = var6[2];
         var12.add(new sixtm.RhpConvert.E("language")).text = "C++";
      }

      if (var6[3] != null && !var6[3].isEmpty()) {
         String var13 = var6[3].replace('\n', ' ');
         if (var13.length() > 60) {
            var13 = var13.substring(0, 60);
         }

         sixtm.RhpConvert.E var14 = var8.add(new sixtm.RhpConvert.E("effect", "xmi:type", "uml:OpaqueBehavior", "xmi:id", this.nid("ef"), "name", var13));
         var14.add(new sixtm.RhpConvert.E("body")).text = var6[3];
         var14.add(new sixtm.RhpConvert.E("language")).text = "C++";
      }
   }

   String sendText(sixtm.RhpReader.RObj var1) {
      sixtm.RhpReader.RObj var2 = this.P.resolve(var1.get("m_hEvent"));
      sixtm.RhpReader.RObj var3 = this.P.resolve(var1.get("m_hTarget"));
      return "send " + (var2 != null ? var2.name() : "?") + (var3 != null && !var3.name().isEmpty() ? " to " + var3.name() : "");
   }

   void stateActions(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2) {
      for (String[] var6 : new String[][]{{"_entryAction", "entry"}, {"_exitAction", "exit"}}) {
         ArrayList<String> var7 = new ArrayList<>();
         Object var8 = var1.get(var6[0]);
         if (var8 instanceof List) {
            for (Object var10 : (List)var8) {
               if (var10 instanceof sixtm.RhpReader.RObj && ((sixtm.RhpReader.RObj)var10).cls.equals("ISendAction")) {
                  var7.add(this.sendText((sixtm.RhpReader.RObj)var10));
               } else if (var10 instanceof sixtm.RhpReader.RObj && ((sixtm.RhpReader.RObj)var10).cls.equals("IAction")) {
                  var7.add(code(((sixtm.RhpReader.RObj)var10).str("_body")));
               }
            }
         }

         if (var8 instanceof String && !((String)var8).isBlank()) {
            var7.add(code((String)var8));
         }

         var7.removeIf(String::isEmpty);
         if (!var7.isEmpty()) {
            String var11 = ((String)var7.get(0)).length() > 60 ? ((String)var7.get(0)).substring(0, 60) : (String)var7.get(0);
            sixtm.RhpConvert.E var12 = var2.add(new sixtm.RhpConvert.E(var6[1], "xmi:type", "uml:OpaqueBehavior", "xmi:id", this.nid("en"), "name", var11));
            var12.add(new sixtm.RhpConvert.E("body")).text = String.join("\n", var7);
            var12.add(new sixtm.RhpConvert.E("language")).text = "C++";
         }
      }
   }

   void vActivity(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      sixtm.RhpConvert.E var4 = var2.add(
         new sixtm.RhpConvert.E(
            behavOwner(var2) ? "ownedBehavior" : "packagedElement", "xmi:type", "uml:Activity", "xmi:id", this.cid(var1), "name", var1.name()
         )
      );
      this.reg(var4, var3);
      this.stat("activités");
      this.pending.add(() -> this.fillActivity(var1, var4, var3));
   }

   void fillActivity(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      LinkedHashMap<String, Object> var4 = new LinkedHashMap<>();

      for (sixtm.RhpReader.RObj var6 : var1.kids) {
         if (var6.cls.equals("ISwimlane")) {
            sixtm.RhpReader.RObj var7 = this.P.resolve(var6.get("_represents"));
            sixtm.RhpConvert.E var8 = new sixtm.RhpConvert.E(
               "group",
               "xmi:type",
               "uml:ActivityPartition",
               "xmi:id",
               this.cid(var6),
               "name",
               var7 != null ? var7.name() : var6.name(),
               "represents",
               this.known(var7) ? this.map.get(var7.id) : null
            );
            var4.put(var6.id, var8);
            this.el.put(var8.id(), var8);
         }
      }

      for (sixtm.RhpReader.RObj var19 : var1.kids) {
         if (Set.of("IState", "IBranch", "IConnector", "IAcceptEventAction", "ICallOperation").contains(var19.cls)) {
            String var23 = var19.str("_stateType");
            if (!var19.cls.equals("IState") || !sixtm.RhpReader.guid(var19.str("_parent")).isEmpty()) {
               String var26 = this.cid(var19);
               sixtm.RhpReader.RObj var9 = this.P.resolve(var19.get("_swimlane"));
               String var10 = var9 != null && var4.containsKey(var9.id) ? this.map.get(var9.id) : null;
               sixtm.RhpConvert.E var11;
               if (var19.cls.equals("IAcceptEventAction")) {
                  var11 = new sixtm.RhpConvert.E("node", "xmi:type", "uml:AcceptEventAction", "xmi:id", var26, "name", var19.name(), "inPartition", var10);
                  sixtm.RhpReader.RObj var36 = this.P.resolve(var19.get("_event"));
                  String var40 = this.evFor(var36 != null ? var36.name() : null, var36 != null ? var36.id : null, var3);
                  if (var40 != null) {
                     var11.add(new sixtm.RhpConvert.E("trigger", "xmi:type", "uml:Trigger", "xmi:id", this.nid("tr"), "event", var40));
                  }
               } else if (var19.cls.equals("ICallOperation")) {
                  sixtm.RhpReader.RObj var35 = this.P.resolve(var19.get("_operation"));
                  var11 = new sixtm.RhpConvert.E(
                     "node",
                     "xmi:type",
                     "uml:CallOperationAction",
                     "xmi:id",
                     var26,
                     "name",
                     var35 != null ? var35.name() : var19.name(),
                     "inPartition",
                     var10,
                     "operation",
                     this.known(var35) ? this.map.get(var35.id) : null
                  );
               } else if (var19.cls.equals("IBranch")) {
                  var11 = new sixtm.RhpConvert.E("node", "xmi:type", "uml:DecisionNode", "xmi:id", var26, "inPartition", var10);
               } else if (var19.cls.equals("IConnector")) {
                  List var34 = this.stereos(var19);
                  String var39 = var19.str("_connectorType");
                  String var42 = !var39.contains("Fork") && !var34.contains("ForkNode")
                     ? (!var39.contains("Join") && !var34.contains("JoinNode") ? "uml:MergeNode" : "uml:JoinNode")
                     : "uml:ForkNode";
                  var11 = new sixtm.RhpConvert.E("node", "xmi:type", var42, "xmi:id", var26, "inPartition", var10);
               } else if (var23.equals("FlowFinal")) {
                  var11 = new sixtm.RhpConvert.E("node", "xmi:type", "uml:FlowFinalNode", "xmi:id", var26, "inPartition", var10);
               } else if (Set.of("Termination", "ActivityFinal", "Final").contains(var23)) {
                  var11 = new sixtm.RhpConvert.E("node", "xmi:type", "uml:ActivityFinalNode", "xmi:id", var26, "inPartition", var10);
               } else if (var23.equals("EventState")) {
                  sixtm.RhpReader.RObj var33 = null;

                  for (Object var41 : var19.list("_entryAction")) {
                     if (var41 instanceof sixtm.RhpReader.RObj && ((sixtm.RhpReader.RObj)var41).cls.equals("ISendAction")) {
                        var33 = (sixtm.RhpReader.RObj)var41;
                        break;
                     }
                  }

                  if (var33 != null) {
                     sixtm.RhpReader.RObj var38 = this.P.resolve(var33.get("m_hEvent"));
                     var11 = new sixtm.RhpConvert.E(
                        "node",
                        "xmi:type",
                        "uml:SendSignalAction",
                        "xmi:id",
                        var26,
                        "name",
                        var38 != null ? var38.name() : var19.name(),
                        "inPartition",
                        var10,
                        "signal",
                        this.known(var38) ? this.map.get(var38.id) : null
                     );
                  } else {
                     var11 = new sixtm.RhpConvert.E("node", "xmi:type", "uml:OpaqueAction", "xmi:id", var26, "name", var19.name(), "inPartition", var10);
                  }
               } else {
                  ArrayList var12 = new ArrayList();

                  for (Object var14 : var19.list("_entryAction")) {
                     if (var14 instanceof sixtm.RhpReader.RObj && ((sixtm.RhpReader.RObj)var14).cls.equals("IAction")) {
                        var12.add(code(((sixtm.RhpReader.RObj)var14).str("_body")));
                     }
                  }

                  var11 = new sixtm.RhpConvert.E("node", "xmi:type", "uml:OpaqueAction", "xmi:id", var26, "name", var19.name(), "inPartition", var10);
                  if (!var12.isEmpty()) {
                     var11.add(new sixtm.RhpConvert.E("body")).text = String.join("\n", var12);
                     var11.add(new sixtm.RhpConvert.E("language")).text = "C++";
                  }
               }

               var2.add(var11);
               this.el.put(var26, var11);
               this.stat("actions");
            }
         }
      }

      for (sixtm.RhpReader.RObj var20 : var1.kids) {
         if (var20.cls.equals("IDefaultDrvdTrans")) {
            String var24 = sixtm.RhpReader.guid(var20.str("_itsTarget"));
            if (this.map.get(var24) != null && this.el.containsKey(this.map.get(var24))) {
               String var27 = this.nid("in");
               sixtm.RhpConvert.E var29 = new sixtm.RhpConvert.E("node", "xmi:type", "uml:InitialNode", "xmi:id", var27);
               var2.kids.add(0, var29);
               this.el.put(var27, var29);
               this.initOf.put(var20.id, var27);
               var2.add(
                  new sixtm.RhpConvert.E("edge", "xmi:type", "uml:ControlFlow", "xmi:id", this.cid(var20), "source", var27, "target", this.map.get(var24))
               );
            }
         }
      }

      for (sixtm.RhpReader.RObj var21 : var1.kids) {
         if (var21.cls.equals("ITransition")) {
            String var25 = sixtm.RhpReader.guid(var21.str("_itsSource"));
            String var28 = sixtm.RhpReader.guid(var21.str("_itsTarget"));
            if (this.map.get(var25) != null
               && this.map.get(var28) != null
               && this.el.containsKey(this.map.get(var25))
               && this.el.containsKey(this.map.get(var28))) {
               String[] var30 = this.labelParts(var21);
               sixtm.RhpConvert.E var31 = var2.add(
                  new sixtm.RhpConvert.E(
                     "edge", "xmi:type", "uml:ControlFlow", "xmi:id", this.cid(var21), "source", this.map.get(var25), "target", this.map.get(var28)
                  )
               );
               this.el.put(this.cid(var21), var31);
               if (var30[2] != null && !var30[2].isEmpty()) {
                  sixtm.RhpConvert.E var32 = var31.add(new sixtm.RhpConvert.E("guard", "xmi:type", "uml:OpaqueExpression", "xmi:id", this.nid("gd")));
                  var32.add(new sixtm.RhpConvert.E("body")).text = var30[2];
                  var32.add(new sixtm.RhpConvert.E("language")).text = "English";
               }

               this.stat("flux");
            }
         }
      }

      for (sixtm.RhpConvert.E var22 : (Iterable<sixtm.RhpConvert.E>)(Iterable)(var4.values())) {
         var2.add(var22);
      }
   }

   void vMsc(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2, String var3) {
      sixtm.RhpConvert.E var4 = var2.add(
         new sixtm.RhpConvert.E(
            Set.of("uml:Class", "uml:UseCase", "uml:Actor").contains(var2.type()) ? "ownedBehavior" : "packagedElement",
            "xmi:type",
            "uml:Interaction",
            "xmi:id",
            this.cid(var1),
            "name",
            var1.name()
         )
      );
      this.reg(var4, var3);
      this.stat("interactions");
      this.pending.add(() -> this.fillInteraction(var1, var4));

      for (sixtm.RhpReader.RObj var6 : var1.kids) {
         if (var6.cls.equals("IDependency")) {
            this.pending.add(() -> this.dependency(var6, var1));
         }
      }
   }

   static double num(String var0, int var1) {
      String[] var2 = var0.trim().split("\\s+");

      try {
         return Double.parseDouble(var2[var1]);
      } catch (Exception var4) {
         return Double.NaN;
      }
   }

   void fillInteraction(sixtm.RhpReader.RObj var1, sixtm.RhpConvert.E var2) {
      ArrayList<RhpReader.RObj> var3 = new ArrayList<>();
      ArrayList<RhpReader.RObj> var4 = new ArrayList<>();

      for (Object var6 : var1.list("m_pICollaboration")) {
         if (var6 instanceof sixtm.RhpReader.RObj) {
            sixtm.RhpReader.RObj var7 = (sixtm.RhpReader.RObj)var6;
            if (var7.cls.equals("IClassifierRole")) {
               var3.add(var7);
            } else if (var7.cls.equals("IMessage")) {
               var4.add(var7);
            }
         }
      }

      HashMap<String,Double> var23 = new HashMap();

      for (sixtm.RhpReader.RObj var26 : this.P.objs) {
         if (var26.cls.equals("CGIMscMessage")) {
            sixtm.RhpReader.RObj var8 = this.P.resolve(var26.get("m_pModelObject"));
            double var9 = num(var26.str("m_SourcePort"), 1);
            if (var8 != null && !Double.isNaN(var9)) {
               var23.put(var8.id, var9);
            }
         }
      }

      var4.sort(Comparator.<sixtm.RhpReader.RObj>comparingDouble(var1x -> var23.getOrDefault(var1x.id, 1.0E12)).thenComparingInt(var0 -> {
         Matcher var1x = Pattern.compile("\\d+").matcher(var0.str("m_szSequence"));
         return var1x.find() ? Integer.parseInt(var1x.group()) : 9999;
      }));
      LinkedHashMap<String, Object> var25 = new LinkedHashMap<>();
      ArrayList<Object> var27 = new ArrayList<>();

      for (sixtm.RhpReader.RObj var31 : (Iterable<sixtm.RhpReader.RObj>)(Iterable)(var3)) {
         sixtm.RhpReader.RObj var10 = this.P.resolve(var31.get("m_pBase"));
         String var11 = this.nid("lp");
         sixtm.RhpConvert.E var12 = new sixtm.RhpConvert.E(
            "ownedAttribute",
            "xmi:type",
            "uml:Property",
            "xmi:id",
            var11,
            "name",
            var31.name().isEmpty() || var10 != null && var31.name().equals(var10.name()) ? null : var31.name(),
            "visibility",
            "public",
            "type",
            this.known(var10) ? this.map.get(var10.id) : null
         );
         var27.add(var12);
         this.el.put(var11, var12);
         String var13 = this.cid(var31);
         sixtm.RhpConvert.E var14 = new sixtm.RhpConvert.E(
            "lifeline",
            "xmi:type",
            "uml:Lifeline",
            "xmi:id",
            var13,
            "name",
            var10 == null && !var31.name().isEmpty() ? var31.name() : null,
            "visibility",
            "public",
            "represents",
            var11
         );
         var25.put(var31.id, var14);
         this.el.put(var13, var14);
      }

      for (sixtm.RhpConvert.E var32 : (Iterable<sixtm.RhpConvert.E>)(Iterable)(var27)) {
         var2.add(var32);
      }

      ArrayList var30 = new ArrayList();
      ArrayList<Object> var33 = new ArrayList<>();

      for (sixtm.RhpReader.RObj var38 : (Iterable<sixtm.RhpReader.RObj>)(Iterable)(var4)) {
         sixtm.RhpReader.RObj var42 = this.P.resolve(var38.get("m_pSender"));
         sixtm.RhpReader.RObj var43 = this.P.resolve(var38.get("m_pReceiver"));
         if (var42 != null && var43 != null && var25.containsKey(var42.id) && var25.containsKey(var43.id)) {
            String var44 = this.cid(var38);
            String var15 = this.nid("ms");
            String var16 = this.nid("mr");
            sixtm.RhpConvert.E var17 = new sixtm.RhpConvert.E(
               "fragment", "xmi:type", "uml:MessageOccurrenceSpecification", "xmi:id", var15, "visibility", "public", "message", var44
            );
            var17.add(new sixtm.RhpConvert.E("covered", "xmi:idref", ((sixtm.RhpConvert.E)var25.get(var42.id)).id()));
            sixtm.RhpConvert.E var18 = new sixtm.RhpConvert.E(
               "fragment", "xmi:type", "uml:MessageOccurrenceSpecification", "xmi:id", var16, "visibility", "public", "message", var44
            );
            var18.add(new sixtm.RhpConvert.E("covered", "xmi:idref", ((sixtm.RhpConvert.E)var25.get(var43.id)).id()));
            var30.add(var17);
            var30.add(var18);
            ((sixtm.RhpConvert.E)var25.get(var42.id)).add(new sixtm.RhpConvert.E("coveredBy", "xmi:idref", var15));
            ((sixtm.RhpConvert.E)var25.get(var43.id)).add(new sixtm.RhpConvert.E("coveredBy", "xmi:idref", var16));
            sixtm.RhpReader.RObj var19 = this.P.resolve(var38.get("m_pFormalMessage"));
            String var21 = var38.str("m_eType");

            String var20 = switch (var21) {
               case "OPERATION", "TRIGGERED_OPERATION" -> "synchCall";
               case "REPLY" -> "reply";
               case "CTOR" -> "createMessage";
               case "DTOR" -> "deleteMessage";
               default -> "asynchSignal";
            };
            sixtm.RhpConvert.E var45 = new sixtm.RhpConvert.E(
               "message",
               "xmi:type",
               "uml:Message",
               "xmi:id",
               var44,
               "name",
               !var38.name().isEmpty() ? var38.name() : (var19 != null ? var19.name() : ""),
               "visibility",
               "public",
               "messageSort",
               var20,
               "receiveEvent",
               var16,
               "sendEvent",
               var15,
               "signature",
               this.known(var19) ? this.map.get(var19.id) : null
            );
            var33.add(var45);
            this.el.put(var44, var45);
            this.stat("messages");
         }
      }

      for (sixtm.RhpConvert.E var39 : (Iterable<sixtm.RhpConvert.E>)(Iterable)(var25.values())) {
         var2.add(var39);
      }

      for (sixtm.RhpConvert.E var40 : (Iterable<sixtm.RhpConvert.E>)(Iterable)(var30)) {
         var2.add(var40);
      }

      for (sixtm.RhpConvert.E var41 : (Iterable<sixtm.RhpConvert.E>)(Iterable)(var33)) {
         var2.add(var41);
      }
   }

   String rid64() {
      return String.format("_%016x", this.rnd.nextLong());
   }

   void matrices() {
      TreeSet<String> var1 = new TreeSet<>();

      for (String var3 : this.stats.keySet()) {
         if (var3.startsWith("liens ")) {
            var1.add(var3.substring(6));
         }
      }

      for (Object[] var16 : this.matrices) {
         sixtm.RhpReader.RObj var4 = (sixtm.RhpReader.RObj)var16[0];
         String var5 = (String)var16[2];
         sixtm.RhpReader.RObj var6 = this.P.resolve(var4.get("LayoutHandle"));
         String var7 = var6 != null ? var6.name() : "";
         if (var7.isEmpty() && !var4.list("LayoutHandle").isEmpty() && var4.list("LayoutHandle").get(0) instanceof sixtm.RhpReader.RHandle) {
            var7 = String.valueOf(((sixtm.RhpReader.RHandle)var4.list("LayoutHandle").get(0)).name);
         }

         if (var7.isEmpty() || var7.equals("null")) {
            var7 = var4.name();
         }

         String var8 = var7.contains("Scenario")
            ? "Refine"
            : (
               !var7.contains("Use Case") && !var7.contains("Operation") && !var7.contains("Value Property") && !var7.contains("Event Reception")
                  ? "Satisfy"
                  : "Trace"
            );
         if (!var1.contains(var8) && !var1.isEmpty()) {
            var8 = (String)var1.iterator().next();
         }

         String var9 = this.scope(var4.list("FromScopeHandles"));
         String var10 = this.scope(var4.list("ToScopeHandles"));
         String var11 = this.nid("mx");
         String var12 = this.nid("ma");
         String var13 = "<ownedDiagram xmi:type='uml:Diagram' xmi:id='"
            + var11
            + "' name='"
            + esc(var4.name())
            + "' visibility='public' ownerOfDiagram='"
            + var5
            + "'>\n\t<xmi:Extension extender='MagicDraw UML 19.0'>\n\t\t<diagramRepresentation>\n\t\t\t<diagram:DiagramRepresentationObject ID='"
            + this.nid("mr")
            + "' initialFrameSizeSet='true' requiredFeature='DependencyMatrixPlugin#Dependency Matrix;UML_Standard_Profile.mdzip' type='Dependency Matrix' umlType='Class Diagram' xmi:id='"
            + this.rid64()
            + "' xmi:version='2.0' xmlns:binary='http://www.nomagic.com/ns/cameo/client/binary/1.0' xmlns:diagram='http://www.nomagic.com/ns/magicdraw/core/diagram/1.0' xmlns:xmi='http://www.omg.org/XMI' xmlns:xsi='http://www.w3.org/2001/XMLSchema-instance'>\n\t\t\t\t<diagramContents xmi:id='"
            + this.rid64()
            + "'>\n\t\t\t\t\t<binaryObject xmi:id='"
            + this.rid64()
            + "' xsi:type='binary:StreamIdentityBinaryObject'/>\n\t\t\t\t</diagramContents>\n\t\t\t</diagram:DiagramRepresentationObject>\n\t\t</diagramRepresentation>\n\t</xmi:Extension>\n</ownedDiagram>";
         this.addDiagram(var5, var13);
         String var14 = esc(
            String.format(
               "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<callExpressionSpecification xmlns=\"http://www.nomagic.com/schemas/MagicDraw/StructuredExpression/2013\">\n    <taggedValues>\n        <entry key=\"name\">\n            <value>%s</value>\n        </entry>\n    </taggedValues>\n    <argument xsi:type=\"lookupExpressionSpecification\" symbol=\"THIS\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"/>\n    <expression xsi:type=\"dslRelationExpressionSpecification\" stereotype=\"%s\" includeSubtypes=\"true\" direction=\"DIRECT\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"/>\n</callExpressionSpecification>\n",
               var8,
               SYS.get(var8)
            )
         );
         this.apps
            .add(
               "\t<Dependency_Matrix_Profile:DependencyMatrix xmi:id='"
                  + var12
                  + "' base_Diagram='"
                  + var11
                  + "' columnTextDirection='Vertical' columnOwnerDisplayMode='Compact tree' showInnerDependencies='true' showElements='With relations' columnHeaderHeight='220' rowHeaderWidth='330' rowOwnerDisplayMode='Compact tree' direction='Row to column' suppressCriteriaArea='false' hideTypes='false' hideScope='false' hideDependencyCriteria='false' rowSortingMode='Ascending' columnSortingMode='Ascending' readOnly='false' takeWholeModelAsScope='false' legendLocation='Top-Left Corner'>\n\t\t<dependencyCriteria>"
                  + var14
                  + "</dependencyCriteria>\n\t</Dependency_Matrix_Profile:DependencyMatrix>\n\t<Dependency_Matrix_Profile:MatrixFilter xmi:id='"
                  + var12
                  + "_f' base_Diagram='"
                  + var11
                  + "' rowTypesIncludeSubtypes='true' columnTypesIncludeSubtypes='true' columnScopeDefined='true' rowScopeDefined='true' rowScope='"
                  + var9
                  + "' columnScope='"
                  + var10
                  + "'>\n\t\t<rowElementType href='http://www.omg.org/spec/UML/20131001/UML.xmi#NamedElement'/>\n\t\t<columnElementType href='SysML Profile.mdzip#"
                  + SYS.get("Requirement")
                  + "'/>\n\t</Dependency_Matrix_Profile:MatrixFilter>\n\t<MagicDraw_Profile:DiagramInfo xmi:id='"
                  + var12
                  + "_i' base_Diagram='"
                  + var11
                  + "' Author='6TM' Last_modified_by='6TM'/>"
            );
         this.stat("matrices");
      }
   }

   String scope(List<Object> var1) {
      ArrayList<String> var2 = new ArrayList<>();

      for (Object var4 : var1) {
         sixtm.RhpReader.RObj var5 = this.P.resolve(var4);
         if (var5 != null && var5.cls.equals("IProject")) {
            var2.add("eee_1045467100313_135436_1");
         } else if (this.known(var5)) {
            var2.add(this.map.get(var5.id));
         }
      }

      return var2.isEmpty() ? "eee_1045467100313_135436_1" : String.join(" ", var2);
   }

   void addDiagram(String var1, String var2) {
      sixtm.RhpConvert.E var3 = this.el.get(var1);
      if (var3 == null) {
         var3 = this.root;
      }

      sixtm.RhpConvert.E var4 = null;

      for (sixtm.RhpConvert.E var6 : var3.kids) {
         if ("xmi:Extension".equals(var6.tag)) {
            var4 = var6;
         }
      }

      if (var4 == null) {
         var4 = new sixtm.RhpConvert.E("xmi:Extension", "extender", "MagicDraw UML 19.0");
         var3.kids.add(0, var4);
         var4.add(new sixtm.RhpConvert.E("modelExtension"));
      }

      var4.kids.get(0).add(sixtm.RhpConvert.E.raw(var2));
   }

   byte[] build(byte[] var1, String var2) throws IOException {
      this.matrices();

      try {
         new sixtm.RhpDiagrams(this).convertAll();
      } catch (Exception var16) {
         var16.printStackTrace();
         this.diaSkipped.add("diagrammes : " + var16.getMessage());
      }

      LinkedHashMap<String, byte[]> var3 = new LinkedHashMap<>();

      ZipEntry var5;
      try (ZipInputStream var4 = new ZipInputStream(new ByteArrayInputStream(var1))) {
         while ((var5 = var4.getNextEntry()) != null) {
            var3.put(var5.getName(), var4.readAllBytes());
         }
      }

      String var19 = new String((byte[])var3.get("com.nomagic.magicdraw.uml_model.model"), StandardCharsets.UTF_8);
      var19 = var19.replaceFirst("name='Modele'", "name='" + Matcher.quoteReplacement(esc(var2)) + "'");
      sixtm.RhpConvert.E var23 = null;
      StringBuilder var6 = new StringBuilder();

      for (sixtm.RhpConvert.E var8 : this.root.kids) {
         if ("xmi:Extension".equals(var8.tag)) {
            var23 = var8;
         } else {
            var8.xml(var6, "\t\t");
         }
      }

      int var24 = var19.indexOf("<profileApplication");
      var24 = var19.lastIndexOf(10, var24) + 1;
      var19 = var19.substring(0, var24) + var6 + var19.substring(var24);
      if (var23 != null) {
         StringBuilder var27 = new StringBuilder();

         for (sixtm.RhpConvert.E var10 : var23.kids.get(0).kids) {
            var10.xml(var27, "\t\t\t\t");
         }

         int var31 = var19.indexOf("<uml:Model");
         int var34 = var19.indexOf(62, var31) + 1;
         int var11 = var19.indexOf("<modelExtension>", var34);
         if (var11 >= 0 && var11 < var34 + 400) {
            int var12 = var11 + "<modelExtension>".length();
            var19 = var19.substring(0, var12) + "\n" + var27 + var19.substring(var12);
         } else {
            var19 = var19.substring(0, var34)
               + "\n\t\t<xmi:Extension extender='MagicDraw UML 19.0'>\n\t\t\t<modelExtension>\n"
               + var27
               + "\t\t\t</modelExtension>\n\t\t</xmi:Extension>"
               + var19.substring(var34);
         }
      }

      var24 = var19.lastIndexOf("</xmi:XMI>");
      var19 = var19.substring(0, var24) + String.join("\n", this.apps) + "\n" + var19.substring(var24);
      var3.put("com.nomagic.magicdraw.uml_model.model", var19.getBytes(StandardCharsets.UTF_8));
      if (!this.extraFiles.isEmpty()) {
         var3.putAll(this.extraFiles);
         String var28 = new String((byte[])var3.get("Binaries.properties"), StandardCharsets.ISO_8859_1);
         TreeSet<String> var32 = new TreeSet<>();
         Matcher var35 = Pattern.compile("BINARY-[0-9a-f-]+").matcher(var28);

         while (var35.find()) {
            var32.add(var35.group());
         }

         var32.addAll(this.extraFiles.keySet());
         if (var28.contains("com.nomagic.magicdraw.uml_model.model=")) {
            var28 = var28.replaceAll("(com\\.nomagic\\.magicdraw\\.uml_model\\.model=).*", "$1" + String.join(",", var32));
         } else {
            var28 = var28 + "\ncom.nomagic.magicdraw.uml_model.model=" + String.join(",", var32) + "\n";
         }

         var3.put("Binaries.properties", var28.getBytes(StandardCharsets.ISO_8859_1));
         StringBuilder var37 = new StringBuilder(new String((byte[])var3.get("Records.properties"), StandardCharsets.ISO_8859_1).replaceAll("\n+$", ""))
            .append('\n');

         for (String var13 : this.extraFiles.keySet()) {
            var37.append(var13).append('=').append(var13).append('\n');
         }

         var3.put("Records.properties", var37.toString().getBytes(StandardCharsets.ISO_8859_1));
      }

      ByteArrayOutputStream var30 = new ByteArrayOutputStream();

      try (ZipOutputStream var33 = new ZipOutputStream(var30)) {
         for (Entry var38 : (Iterable<Entry>)(Iterable)(var3.entrySet())) {
            var33.putNextEntry(new ZipEntry((String)var38.getKey()));
            var33.write((byte[])var38.getValue());
            var33.closeEntry();
         }
      }

      return var30.toByteArray();
   }

   String report() {
      StringBuilder var1 = new StringBuilder();
      TreeMap<String, Integer> var2 = new TreeMap<>();

      for (String var4 : this.dropped) {
         var2.merge(var4, 1, Integer::sum);
      }

      if (!var2.isEmpty()) {
         var1.append("Non converti : ");
         ArrayList var5 = new ArrayList();
         var2.forEach((var1x, var2x) -> var5.add(var2x + " × " + var1x));
         var1.append(String.join(", ", var5)).append(". ");
      }

      if (!this.diaSkipped.isEmpty()) {
         var1.append("Diagrammes non convertis : ").append(String.join(", ", this.diaSkipped)).append('.');
      }

      return var1.toString().strip();
   }

   static Object[] convert(Path var0) throws Exception {
      Path var1 = var0;
      Path var2 = null;
      if (var0.getFileName().toString().toLowerCase().endsWith(".zip")) {
         var2 = Files.createTempDirectory("6tm_rhp");

         ZipEntry var4;
         try (ZipInputStream var3 = new ZipInputStream(Files.newInputStream(var0))) {
            while ((var4 = var3.getNextEntry()) != null) {
               Path var5 = var2.resolve(var4.getName()).normalize();
               if (var5.startsWith(var2)) {
                  if (var4.isDirectory()) {
                     Files.createDirectories(var5);
                  } else {
                     Files.createDirectories(var5.getParent());
                     Files.copy(var3, var5, StandardCopyOption.REPLACE_EXISTING);
                  }
               }
            }
         }

         try (Stream<Path> var19 = Files.walk(var2)) {
            var1 = var19.filter(var0x -> {
               String var1x = var0x.getFileName().toString().toLowerCase();
               return var1x.endsWith(".rpyx") || var1x.endsWith(".rpy");
            }).sorted(Comparator.comparingInt(var0x -> var0x.getNameCount())).findFirst().orElse(null);
         }

         if (var1 == null) {
            throw new IOException("Ce .zip ne contient ni projet Rhapsody (.rpy / .rpyx) ni projet Cameo.");
         }
      }

      sixtm.RhpReader var20 = new sixtm.RhpReader(var1);
      sixtm.RhpConvert var21 = new sixtm.RhpConvert(var20);
      var21.run();

      byte[] var22 = sixtm.Template.blank();

      byte[] var23 = var21.build(var22, var20.project.name());
      if (var2 != null) {
         try (Stream<Path> var7 = Files.walk(var2)) {
            var7.sorted(Comparator.reverseOrder()).forEach(var0x -> var0x.toFile().delete());
         } catch (Exception var16) {
         }
      }

      return new Object[]{var23, var21.report(), var20.project.name()};
   }

   static boolean isRhapsody(Path var0) {
      String var1 = var0.getFileName().toString().toLowerCase();
      if (var1.endsWith(".rpy") || var1.endsWith(".rpyx")) {
         return true;
      } else {
         if (var1.endsWith(".zip")) {
            ZipEntry var3;
            try (ZipInputStream var2 = new ZipInputStream(Files.newInputStream(var0))) {
               while ((var3 = var2.getNextEntry()) != null) {
                  String var4 = var3.getName().toLowerCase();
                  if (!var4.endsWith(".rpy") && !var4.endsWith(".rpyx")) {
                     if (!var4.equals("com.nomagic.magicdraw.uml_model.model")) {
                        continue;
                     }

                     return false;
                  }

                  return true;
               }
            } catch (Exception var8) {
            }
         }

         return false;
      }
   }

   static {
      for (String var3 : new String[]{"boolean", "bool", "rhpboolean", "omboolean"}) {
         PRIMS.put(var3, "Boolean");
      }

      for (String var13 : new String[]{"int", "integer", "long", "short", "rhpinteger", "unsigned int"}) {
         PRIMS.put(var13, "Integer");
      }

      PRIMS.put("rhpunlimitednatural", "UnlimitedNatural");

      for (String var14 : new String[]{"double", "float", "real", "rhpreal"}) {
         PRIMS.put(var14, "Real");
      }

      for (String var15 : new String[]{"string", "char*", "rhpstring", "omstring", "char"}) {
         PRIMS.put(var15, "String");
      }

      TRACE = Map.of(
         "satisfy",
         "Satisfy",
         "trace",
         "Trace",
         "refine",
         "Refine",
         "derive",
         "DeriveReqt",
         "derivereqt",
         "DeriveReqt",
         "verify",
         "Verify",
         "allocate",
         "Allocate",
         "copy",
         "Copy"
      );
      SKIP_DEP = Set.of(
         "portTarget",
         "source",
         "target",
         "inferred",
         "ActorPkg",
         "InterfacesPkg",
         "rootBlock",
         "executionScopePkg",
         "SDGenerationTarget",
         "transformScenariosFrom",
         "sourceLayer",
         "allocationSource",
         "HideInBrowser",
         "elaborate"
      );
      SKIP_CLS = Set.of(
         "IComponent",
         "IFolder",
         "ICodeGenConfigInfo",
         "IPanelDiagram",
         "IEmbededFile",
         "ITableLayout",
         "IMatrixLayout",
         "ITag",
         "IStereotype",
         "IProfile",
         "IMultiplicityItem",
         "ISubsystemHandle",
         "IMHyperLink",
         "IFile",
         "IInstanceValue",
         "ILiteralSpecification"
      );
      SYS = Map.of(
         "Requirement",
         "_11_5EAPbeta_be00301_1147873190330_159934_2220",
         "DeriveReqt",
         "_11_5EAPbeta_be00301_1147872860786_209724_1848",
         "Satisfy",
         "_11_5EAPbeta_be00301_1147873165274_736484_2128",
         "Refine",
         "_17_0_5beta_17530432_1382584914591_39608_11809",
         "Trace",
         "_17_0_5beta_17530432_1382584906245_122734_11803",
         "Verify",
         "_11_5EAPbeta_be00301_1147873114711_445574_2026",
         "Allocate",
         "_11_5EAPbeta_be00301_1147866646230_488749_1541",
         "Copy",
         "_11_5EAPbeta_be00301_1147873127229_923575_2046"
      );
   }

   static class E {
      final String tag;
      final LinkedHashMap<String, String> a = new LinkedHashMap<>();
      final List<sixtm.RhpConvert.E> kids = new ArrayList<>();
      String text;
      String raw;

      E(String var1, String... var2) {
         this.tag = var1;

         for (byte var3 = 0; var3 + 1 < var2.length; var3 += 2) {
            if (var2[var3 + 1] != null) {
               this.a.put(var2[var3], var2[var3 + 1]);
            }
         }
      }

      static sixtm.RhpConvert.E raw(String var0) {
         sixtm.RhpConvert.E var1 = new sixtm.RhpConvert.E(null);
         var1.raw = var0;
         return var1;
      }

      sixtm.RhpConvert.E add(sixtm.RhpConvert.E var1) {
         this.kids.add(var1);
         return var1;
      }

      String id() {
         return this.a.get("xmi:id");
      }

      sixtm.RhpConvert.E text(String t) {
         this.text = t;
         return this;
      }

      String type() {
         return this.a.get("xmi:type");
      }

      void xml(StringBuilder var1, String var2) {
         if (this.raw != null) {
            for (String var6 : this.raw.strip().split("\n")) {
               var1.append(var2).append(var6).append('\n');
            }
         } else {
            var1.append(var2).append('<').append(this.tag);

            for (Entry var4 : this.a.entrySet()) {
               if (var4.getValue() != null) {
                  var1.append(' ').append((String)var4.getKey()).append("='").append(sixtm.RhpConvert.esc((String)var4.getValue())).append('\'');
               }
            }

            if (this.kids.isEmpty() && this.text == null) {
               var1.append("/>\n");
            } else if (this.kids.isEmpty()) {
               var1.append('>').append(sixtm.RhpConvert.esc(this.text)).append("</").append(this.tag).append(">\n");
            } else {
               var1.append(">\n");

               for (sixtm.RhpConvert.E var9 : this.kids) {
                  var9.xml(var1, var2 + "\t");
               }

               var1.append(var2).append("</").append(this.tag).append(">\n");
            }
         }
      }
   }
}
