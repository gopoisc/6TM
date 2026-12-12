package sixtm;

import java.util.stream.Stream;
import java.util.Map.Entry;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

final class RhpReader {
    static final Set<String> PROPS = Set.of("IPropertyContainer", "IPropertySubject", "IPropertyMetaclass", "IProperty", "IColor");
    final Path path;
    final Map<String, RObj> by = new LinkedHashMap<String, RObj>();
    final List<RObj> objs = new ArrayList<RObj>();
    RObj project;
    final boolean xml;

    static String guid(String string) {
        String string2;
        if (string == null) {
            return null;
        }
        if ((string = string.trim()).startsWith("GUID ")) {
            string2 = string.substring(5).trim();
            return string2;
        }
        string2 = string;
        return string2;
    }

    private static List<Element> elems(Node node) {
        ArrayList<Element> arrayList = new ArrayList<Element>();
        Node node2 = node.getFirstChild();
        while (node2 != null) {
            if (node2 instanceof Element) {
                arrayList.add((Element)node2);
            }
            node2 = node2.getNextSibling();
        }
        return arrayList;
    }

    private static String txt(Element element) {
        if (element.getTextContent() == null) {
            return "";
        }
        String string = element.getTextContent();
        return string;
    }

    private static String childText(Element element, String string) {
        Element element2;
        Iterator<Element> iterator = RhpReader.elems(element).iterator();
        do {
            if (!iterator.hasNext()) return null;
        } while (!(element2 = iterator.next()).getTagName().equals(string));
        return RhpReader.txt(element2);
    }

    /*
     * Unable to fully structure code
     */
   private static Object xval(Element var0) {
      String var1 = var0.getAttribute("type");
      if (!var1.isEmpty() && !var1.equals("a") && !var1.equals("s")) {
         ArrayList<Object> var2 = new ArrayList<>();

         for (Element var4 : elems(var0)) {
            if (var4.getTagName().equals("IRPYRawContainer")) {
               for (Element var6 : elems(var4)) {
                  var2.add(var6.getAttribute("type").equals("e") ? xobj(var6) : txt(var6));
               }
            } else if (var4.getAttribute("type").equals("e")) {
               var2.add(xobj(var4));
            } else {
               var2.add(txt(var4));
            }
         }

         return var2;
      } else {
         return txt(var0);
      }
   }

   private static Object xobj(Element var0) {
      String var1 = var0.getTagName();
      if (var1.endsWith("Handle") && !var1.equals("ISubsystemHandle")) {
         Function var9 = var1x -> {
            String var2x = childText(var0, "_h" + var1x);
            return var2x != null ? var2x : childText(var0, "_" + var1x);
         };
         return new sixtm.RhpReader.RHandle(
            (String)var9.apply("m2Class"),
            guid((String)var9.apply("id")),
            (String)var9.apply("name"),
            (String)var9.apply("filename"),
            (String)var9.apply("subsystem")
         );
      } else {
         sixtm.RhpReader.RObj var2 = new sixtm.RhpReader.RObj(var1);

         for (Element var4 : elems(var0)) {
            String var5 = var4.getTagName();
            if (var5.equals("AggregatesList")) {
               ArrayList<String> var11 = new ArrayList<>();

               for (Element var8 : elems(var4)) {
                  if (var8.getTagName().equals("value")) {
                     var11.add(guid(txt(var8)));
                  }
               }

               var2.f.put(var5, var11);
            } else if (var4.getAttribute("type").equals("e") && (var5.charAt(0) == 'I' || var5.charAt(0) == 'C') && !var5.equals("IRPYRawContainer")) {
               List var6 = (List)var2.f.computeIfAbsent("_inline", var0x -> new ArrayList());
               var6.add(xobj(var4));
            } else {
               var2.f.put(var5, xval(var4));
            }
         }

         Object var10 = var2.f.get("_id");
         var2.id = var10 instanceof String ? guid((String)var10) : null;
         return var2;
      }
   }

    static List<Object> readXml(Path path) throws Exception {
        DocumentBuilderFactory documentBuilderFactory = DocumentBuilderFactory.newInstance();
        documentBuilderFactory.setNamespaceAware(false);
        try {
            documentBuilderFactory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        }
        catch (Exception exception) {
            // empty catch block
        }
        Document document = documentBuilderFactory.newDocumentBuilder().parse(path.toFile());
        Element element = null;
        for (Element object2 : RhpReader.elems(document.getDocumentElement())) {
            if (!object2.getTagName().equals("RHAPSODY-MODEL")) continue;
            element = object2;
        }
        ArrayList arrayList = new ArrayList();
        if (element == null) return arrayList;
        Iterator<Element> iterator = RhpReader.elems(element).iterator();
        while (iterator.hasNext()) {
            Element element2 = iterator.next();
            if (!element2.getAttribute("type").equals("e")) continue;
            arrayList.add(RhpReader.xobj(element2));
        }
        return arrayList;
    }

    static String unesc(String string) {
        return string.replaceAll("\\\\([^\\x00-\\x7f])", "$1").replace("\\\"", "\"").replace("\\\\", "\\");
    }

   private static Object tconv(String var0, Map<String, List<Object[]>> var1) {
      if (var0.endsWith("Handle") && !var0.equals("ISubsystemHandle")) {
         Function var17 = var1x -> tscalar((List<Object[]>)var1.get("_" + var1x));
         return new sixtm.RhpReader.RHandle(
            (String)var17.apply("m2Class"),
            guid((String)var17.apply("id")),
            (String)var17.apply("name"),
            (String)var17.apply("filename"),
            (String)var17.apply("subsystem")
         );
      } else {
         sixtm.RhpReader.RObj var2 = new sixtm.RhpReader.RObj(var0);

         for (Entry var4 : var1.entrySet()) {
            List<Object[]> var5 = (List<Object[]>)var4.getValue();
            List<Object[]> var6 = var5.stream().filter(var0x -> var0x[0].equals("obj")).collect(Collectors.toList());
            if (!var6.isEmpty()) {
               ArrayList<Object> var7 = new ArrayList<>();

               for (Object[] var9 : (Iterable<Object[]>)(Iterable)(var6)) {
                  Object[] var10 = (Object[])var9[1];
                  String var11 = (String)var10[0];
                  Map var12 = (Map)var10[1];
                  if (var11.equals("IRPYRawContainer")) {
                     List var13 = (List)var12.getOrDefault("value", List.of());

                     for (Object[] var15 : (Iterable<Object[]>)(Iterable)(var13)) {
                        if (var15[0].equals("obj")) {
                           Object[] var16 = (Object[])var15[1];
                           var7.add(tconv((String)var16[0], (Map<String, List<Object[]>>)var16[1]));
                        }
                     }

                     if (var7.isEmpty()) {
                        for (Object[] var19 : (Iterable<Object[]>)(Iterable)(var13)) {
                           if (!var19[0].equals("obj")) {
                              var7.add(unesc((String)var19[1]));
                           }
                        }
                     }
                  } else {
                     var7.add(tconv(var11, var12));
                  }
               }

               var2.f.put((String)var4.getKey(), var7);
            } else {
               var2.f.put((String)var4.getKey(), tscalar(var5));
            }
         }

         var2.id = guid(var2.str("_id"));
         return var2;
      }
   }

    private static String tscalar(List<Object[]> list) {
        if (list == null) {
            return null;
        }
        ArrayList<String> arrayList = new ArrayList<String>();
        for (Object[] objectArray : list) {
            if (objectArray[0].equals("str")) {
                arrayList.add(RhpReader.unesc((String)objectArray[1]));
                continue;
            }
            if (!objectArray[0].equals("tok")) continue;
            arrayList.add((String)objectArray[1]);
        }
        if (arrayList.isEmpty()) {
            return "";
        }
        if (!((String)arrayList.get(0)).equals("GUID")) return String.join((CharSequence)" ", arrayList);
        if (arrayList.size() <= 1) return String.join((CharSequence)" ", arrayList);
        return "GUID " + (String)arrayList.get(1);
    }

    static List<Object> readText(Path path) throws IOException {
        String string = new String(Files.readAllBytes(path), Charset.forName("windows-1252"));
        int n = string.indexOf(123);
        if (n < 0) {
            return List.of();
        }
        TP tP = new TP(string.substring(n));
        Object[] objectArray = tP.obj();
        return List.of(RhpReader.tconv((String)objectArray[0], (Map)objectArray[1]));
    }

   RhpReader(Path var1) throws Exception {
      this.path = var1;
      String var2 = var1.getFileName().toString();
      this.xml = var2.toLowerCase().endsWith("x");
      Path var3 = var1.toAbsolutePath().getParent();
      String var4 = var2.replaceAll("\\.[^.]+$", "");
      ArrayList<Path> var5 = new ArrayList<>();
      var5.add(var1);
      Path var6 = var3.resolve(var4 + "_rpy");
      if (Files.isDirectory(var6)) {
         String var7 = this.xml ? ".sbsx" : ".sbs";
         String var8 = this.xml ? ".cmpx" : ".cmp";

         try (Stream<Path> var9 = Files.walk(var6)) {
            List var10 = var9.filter(var0 -> Files.isRegularFile(var0)).sorted().collect(Collectors.toList());

            for (Path var12 : (Iterable<Path>)(Iterable)(var10)) {
               if (var12.toString().toLowerCase().endsWith(var7)) {
                  var5.add(var12);
               }
            }

            for (Path var37 : (Iterable<Path>)(Iterable)(var10)) {
               if (var37.toString().toLowerCase().endsWith(var8)) {
                  var5.add(var37);
               }
            }
         }
      }

      for (Path var21 : (Iterable<Path>)(Iterable)(var5)) {
         for (Object var34 : this.xml ? readXml(var21) : readText(var21)) {
            this.reg(var34, var21.toString(), null);
         }
      }

      if (this.xml) {
         for (sixtm.RhpReader.RObj var22 : new ArrayList<>(this.by.values())) {
            for (Object var31 : var22.list("AggregatesList")) {
               sixtm.RhpReader.RObj var35 = this.by.get((String)var31);
               if (var35 != null && var35 != var22 && var35.parent == null) {
                  var35.parent = var22;
                  var22.kids.add(var35);
               }
            }
         }
      }

      for (sixtm.RhpReader.RObj var23 : this.objs) {
         if (var23.cls.equals("IProject") && this.by.get(var23.id) == var23) {
            this.project = var23;
            break;
         }
      }

      if (this.project == null) {
         throw new IOException("Projet Rhapsody illisible (objet IProject introuvable).");
      } else {
         for (sixtm.RhpReader.RObj var24 : new ArrayList<>(this.by.values())) {
            HashSet var28 = new HashSet();
            ArrayList<RObj> var32 = new ArrayList<>();

            for (sixtm.RhpReader.RObj var38 : var24.kids) {
               sixtm.RhpReader.RObj var13 = var38.id != null ? this.by.getOrDefault(var38.id, var38) : var38;
               if ((var13.id == null || !var28.contains(var13.id)) && !stub(var13)) {
                  if (var13.id != null) {
                     var28.add(var13.id);
                  }

                  var32.add(var13);
                  var13.parent = var24;
               }
            }

            var24.kids.clear();
            var24.kids.addAll(var32);
         }

         if (!this.xml) {
            for (sixtm.RhpReader.RObj var25 : new ArrayList<>(this.by.values())) {
               if (var25.parent == null && var25 != this.project && !var25.cls.startsWith("CGI") && !stub(var25)) {
                  sixtm.RhpReader.RObj var29 = this.resolve(var25.get("_ownerHandle"));
                  if (var29 == null && var25.cls.equals("ISubsystem")) {
                     var29 = this.project;
                  }

                  if (var29 != null && !var29.kids.contains(var25)) {
                     var25.parent = var29;
                     var29.kids.add(var25);
                  }
               }
            }
         }
      }
   }

    static boolean stub(RObj rObj) {
        if (!rObj.f.containsKey("fileName")) return false;
        if (rObj.f.containsKey("_name")) return false;
        return true;
    }

    /*
     * Unable to fully structure code
     */
   private void reg(Object var1, String var2, sixtm.RhpReader.RObj var3) {
      if (var1 instanceof sixtm.RhpReader.RObj var4) {
         var4.file = var2;
         if (var4.id != null) {
            sixtm.RhpReader.RObj var5 = this.by.get(var4.id);
            if (var5 == null || stub(var5) && var4 != var5) {
               this.by.put(var4.id, var4);
            }
         }

         this.objs.add(var4);
         if (var3 != null && var4.parent == null && !var4.cls.startsWith("CGI") && !PROPS.contains(var4.cls)) {
            var4.parent = var3;
            var3.kids.add(var4);
         }

         for (Entry var6 : new ArrayList<>(var4.f.entrySet())) {
            if (!((String)var6.getKey()).equals("_properties") && var6.getValue() instanceof List) {
               for (Object var8 : (List)var6.getValue()) {
                  if (var8 instanceof sixtm.RhpReader.RObj) {
                     this.reg(var8, var2, this.xml && !((String)var6.getKey()).equals("_inline") ? null : var4);
                  }
               }
            }
         }
      }
   }

    RObj resolve(Object object) {
        if (object instanceof List) {
            Object object2 = object = ((List)object).isEmpty() ? null : (Object)((List)object).get(0);
        }
        if (object instanceof RHandle) {
            if (((RHandle)object).id == null) {
                return null;
            }
            RObj rObj = this.by.get(((RHandle)object).id);
            return rObj;
        }
        if (object instanceof String) {
            String string = RhpReader.guid((String)object);
            if (string == null) return null;
            if (string.isEmpty()) return null;
            RObj rObj = this.by.get(string);
            return rObj;
        }
        if (!(object instanceof RObj)) return null;
        RObj rObj = (RObj)object;
        return rObj;
    }

    static final class RHandle {
        final String m2;
        final String id;
        final String name;
        final String file;
        final String sub;

        RHandle(String string, String string2, String string3, String string4, String string5) {
            this.m2 = string;
            this.id = string2;
            this.name = string3;
            this.file = string4;
            this.sub = string5;
        }

        public String toString() {
            return "H(" + this.m2 + "," + this.name + "," + this.id + ")";
        }
    }

    static final class RObj {
        final String cls;
        String id;
        final Map<String, Object> f = new LinkedHashMap<String, Object>();
        final List<RObj> kids = new ArrayList<RObj>();
        RObj parent;
        String file;

        RObj(String string) {
            this.cls = string;
        }

        Object get(String string) {
            return this.f.get(string);
        }

        String str(String string) {
            Object object = this.f.get(string);
            if (!(object instanceof String)) return "";
            String string2 = (String)object;
            return string2;
        }

        String name() {
            return this.str("_name");
        }

        List<Object> list(String string) {
            List list;
            Object object = this.f.get(string);
            if (object instanceof List) {
                list = (List)object;
                return list;
            }
            list = List.of();
            return list;
        }

        public String toString() {
            return "<" + this.cls + " " + this.name() + ">";
        }
    }

    private static final class TP {
        final String s;
        int pos;
        final int n;

        TP(String string) {
            this.s = string;
            this.n = string.length();
        }

        void ws() {
            while (this.pos < this.n) {
                if (" \t\r\n".indexOf(this.s.charAt(this.pos)) < 0) return;
                ++this.pos;
            }
        }

        boolean negNum(int n) {
            if (n + 1 >= this.n) return false;
            if (Character.isDigit(this.s.charAt(n + 1))) return true;
            if (this.s.charAt(n + 1) != '.') return false;
            return true;
        }

        String ident() {
            int n = this.pos;
            while (this.pos < this.n) {
                if (!Character.isLetterOrDigit(this.s.charAt(this.pos)) && this.s.charAt(this.pos) != '_') {
                    if (this.s.charAt(this.pos) != '.') return this.s.substring(n, this.pos);
                }
                ++this.pos;
            }
            return this.s.substring(n, this.pos);
        }

        Object[] obj() {
            ++this.pos;
            this.ws();
            String string = this.ident();
            LinkedHashMap<String, List<Object[]>> linkedHashMap = new LinkedHashMap<String, List<Object[]>>();
            while (true) {
                this.ws();
                if (this.pos >= this.n) return new Object[]{string, linkedHashMap};
                if (this.s.charAt(this.pos) == '}') {
                    ++this.pos;
                    return new Object[]{string, linkedHashMap};
                }
                if (this.s.charAt(this.pos) != '-') throw new IllegalStateException("Format Rhapsody inattendu pr\u00e8s de : " + this.s.substring(this.pos, Math.min(this.n, this.pos + 60)));
                ++this.pos;
                this.ws();
                String string2 = this.ident();
                this.ws();
                if (this.pos < this.n && this.s.charAt(this.pos) == '=') {
                    ++this.pos;
                }
                linkedHashMap.put(string2, this.values());
            }
        }

        List<Object[]> values() {
            ArrayList<Object[]> arrayList = new ArrayList<Object[]>();
            while (true) {
                int n;
                int n2;
                this.ws();
                if (this.pos >= this.n) {
                    return arrayList;
                }
                char c = this.s.charAt(this.pos);
                if (c == ';') {
                    ++this.pos;
                    this.ws();
                    if (this.pos >= this.n) return arrayList;
                    if (this.s.charAt(this.pos) == '}') return arrayList;
                    if (this.s.charAt(this.pos) != '-' || this.negNum(this.pos)) continue;
                    return arrayList;
                }
                if (c == '{') {
                    arrayList.add(new Object[]{"obj", this.obj()});
                    this.ws();
                    if (this.pos >= this.n) continue;
                    if (this.s.charAt(this.pos) == '}') return arrayList;
                    if (this.s.charAt(this.pos) != '-' || this.negNum(this.pos)) continue;
                    return arrayList;
                }
                if (c != '\"') {
                    if (c == '}') return arrayList;
                    if (c == '-' && !this.negNum(this.pos)) {
                        return arrayList;
                    }
                    n2 = this.pos;
                    while (this.pos < this.n && " \t\r\n;{}\"".indexOf(this.s.charAt(this.pos)) < 0) {
                        ++this.pos;
                    }
                    arrayList.add(new Object[]{"tok", this.s.substring(n2, this.pos)});
                    continue;
                }
                n2 = this.pos + 1;
                while (true) {
                    if ((n = this.s.indexOf(34, n2)) < 0) {
                        n = this.n;
                        break;
                    }
                    int n3 = 0;
                    for (int i = n - 1; i >= 0 && this.s.charAt(i) == '\\'; --i) {
                        ++n3;
                    }
                    if (n3 % 2 == 0) break;
                    n2 = n + 1;
                }
                arrayList.add(new Object[]{"str", this.s.substring(this.pos + 1, Math.min(n, this.n))});
                this.pos = Math.min(this.n, n + 1);
            }
        }
    }
}
