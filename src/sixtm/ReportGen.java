package sixtm;

import java.util.Map.Entry;
import java.awt.Component;
import java.awt.image.BufferedImage;
import java.awt.image.RenderedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.invoke.CallSite;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;
import org.w3c.dom.Element;
import sixtm.App;
import sixtm.DiagramCanvas;
import sixtm.DiagramData;
import sixtm.Model;

final class ReportGen {
    final App app;
    final Model m;
    final Options o;
    final StringBuilder b = new StringBuilder();
    final List<Object[]> toc = new ArrayList<Object[]>();
    final List<byte[]> images = new ArrayList<byte[]>();
    final Set<String> used = new HashSet<String>();
    int fig;
    int bm = 100;
    int pic = 1;
    String report = "";
    final List<Model.Req> sysReqs = new ArrayList<Model.Req>();
    final List<Model.Req> funcReqs = new ArrayList<Model.Req>();
    final Map<String, List<Model.Req>> nfr = new LinkedHashMap<String, List<Model.Req>>();
    static final String[][] NF_CATS = new String[][]{{"P", "Exigences de performance"}, {"I", "Exigences d'interface"}, {"O", "Exigences op\u00e9rationnelles"}, {"C", "Exigences de contrainte"}, {"V", "Exigences de validation"}, {"X", "Autres exigences"}};
    static final long MAX_W = 7150000L;
    static final long MAX_H = 8300000L;
    static final String HEAD_FILL = "FABF8F";

    ReportGen(App app, Model model, Options options) {
        this.app = app;
        this.m = model;
        this.o = options;
    }

    /*
     * Unable to fully structure code
     */
   static String guessSystem(sixtm.Model var0, String var1) {
      for (sixtm.Model.El var3 : var0.byId.values()) {
         if (var3.type.equals("uml:Class")) {
            for (String var5 : var0.stereoNames(var3.id)) {
               String var6 = norm(var5);
               if (var6.equals("systeme") || var6.equals("system") || var6.equals("systemofinterest")) {
                  return var3.name;
               }
            }
         }
      }

      return var1;
   }

    static String norm(String string) {
        if (string != null) return Normalizer.normalize(string, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return "";
    }

    static String x(String string) {
        if (string == null) {
            return "";
        }
        StringBuilder stringBuilder = new StringBuilder();
        char[] cArray = string.toCharArray();
        int n = cArray.length;
        int n2 = 0;
        while (n2 < n) {
            char c = cArray[n2];
            switch (c) {
                case '&': {
                    stringBuilder.append("&amp;");
                    break;
                }
                case '<': {
                    stringBuilder.append("&lt;");
                    break;
                }
                case '>': {
                    stringBuilder.append("&gt;");
                    break;
                }
                case '\"': {
                    stringBuilder.append("&quot;");
                    break;
                }
                default: {
                    if (c < ' ' && c != '\t' && c != '\n') break;
                    stringBuilder.append(c);
                }
            }
            ++n2;
        }
        return stringBuilder.toString();
    }

    static String run(String string, String string2) {
        StringBuilder stringBuilder = new StringBuilder();
        String[] stringArray = (string == null ? "" : string).replace("\r", "").split("\n", -1);
        int n = 0;
        while (n < stringArray.length) {
            if (n > 0) {
                stringBuilder.append("<w:r>").append((String)(string2.isEmpty() ? "" : "<w:rPr>" + string2 + "</w:rPr>")).append("<w:br/></w:r>");
            }
            stringBuilder.append("<w:r>").append((String)(string2.isEmpty() ? "" : "<w:rPr>" + string2 + "</w:rPr>")).append("<w:t xml:space=\"preserve\">").append(ReportGen.x(stringArray[n])).append("</w:t></w:r>");
            ++n;
        }
        return stringBuilder.toString();
    }

    void p(String string) {
        this.b.append("<w:p>").append(ReportGen.run(string, "")).append("</w:p>");
    }

    void pRaw(String string, String string2) {
        this.b.append("<w:p>").append((String)(string.isEmpty() ? "" : "<w:pPr>" + string + "</w:pPr>")).append(string2).append("</w:p>");
    }

    void note(String string) {
        this.pRaw("", ReportGen.run(string, "<w:i/><w:color w:val=\"7F7F7F\"/>"));
    }

    void bullet(String string) {
        this.pRaw("<w:ind w:left=\"567\" w:hanging=\"284\"/><w:jc w:val=\"left\"/>", ReportGen.run("\u2022\t", "") + ReportGen.run(string, ""));
    }

    void bulletRich(String string, String string2) {
        this.pRaw("<w:tabs><w:tab w:val=\"left\" w:pos=\"567\"/></w:tabs><w:ind w:left=\"567\" w:hanging=\"284\"/><w:jc w:val=\"left\"/>", ReportGen.run("\u2022\t", "") + ReportGen.run(string, "<w:b/>") + ReportGen.run(string2, ""));
    }

    void empty() {
        this.b.append("<w:p/>");
    }

    void pageBreak() {
        this.b.append("<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>");
    }

    void heading(int n, String string) {
        String string2 = "_Toc6TM" + this.bm++;
        this.toc.add(new Object[]{n, string, string2});
        this.b.append("<w:p><w:pPr><w:pStyle w:val=\"Titre").append(n).append("\"/></w:pPr><w:bookmarkStart w:id=\"").append(this.bm).append("\" w:name=\"").append(string2).append("\"/>").append(ReportGen.run(string, "")).append("<w:bookmarkEnd w:id=\"").append(this.bm).append("\"/></w:p>");
    }

    static String join(Collection<String> collection) {
        ArrayList<String> arrayList = new ArrayList<String>(collection);
        if (arrayList.isEmpty()) {
            return "";
        }
        if (arrayList.size() != 1) return String.join((CharSequence)", ", arrayList.subList(0, arrayList.size() - 1)) + " et " + (String)arrayList.get(arrayList.size() - 1);
        return (String)arrayList.get(0);
    }

    boolean figure(Model.Dia dia, String string) {
        BufferedImage bufferedImage;
        Object object;
        if (dia == null) return false;
        if (dia.xml == null && !"matrix".equals(dia.cfgKind)) {
            return false;
        }
        try {
            if ("matrix".equals(dia.cfgKind)) {
                CameoMatrix cmx = new CameoMatrix(this.app);
                cmx.open(this.m, dia);
                if (cmx.rows.isEmpty() || cmx.cols.isEmpty()) return false;
                bufferedImage = cmx.render(2.0);
            } else {
            object = new DiagramCanvas(this.app);
            ((Component)object).setSize(1200, 800);
            ((DiagramCanvas)object).setDiagram(dia, new DiagramData(dia.xml), true);
            bufferedImage = ((DiagramCanvas)object).render(2.0);
            }
        }
        catch (Exception exception) {
            exception.printStackTrace();
            return false;
        }
        if (bufferedImage == null) {
            return false;
        }
        this.used.add(dia.id);
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            ImageIO.write((RenderedImage)bufferedImage, "png", byteArrayOutputStream);
            object = byteArrayOutputStream.toByteArray();
        }
        catch (Exception exception) {
            return false;
        }
        this.images.add((byte[])object);
        int n = this.images.size();
        String string2 = "rIdImg" + n;
        double d = (double)bufferedImage.getWidth() / 2.0;
        double d2 = (double)bufferedImage.getHeight() / 2.0;
        double d3 = d * 9525.0;
        double d4 = d2 * 9525.0;
        double d5 = Math.min(1.0, Math.min(7150000.0 / d3, 8300000.0 / d4));
        long l = Math.round(d3 * d5);
        long l2 = Math.round(d4 * d5);
        int n2 = this.pic++;
        String string3 = "<w:r><w:drawing><wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\"><wp:extent cx=\"" + l + "\" cy=\"" + l2 + "\"/><wp:docPr id=\"" + n2 + "\" name=\"Diagramme " + n2 + "\" descr=\"" + ReportGen.x(dia.name) + "\"/><wp:cNvGraphicFramePr><a:graphicFrameLocks xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" noChangeAspect=\"1\"/></wp:cNvGraphicFramePr><a:graphic xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\"><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\"><pic:pic xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\"><pic:nvPicPr><pic:cNvPr id=\"" + n2 + "\" name=\"diagramme" + n + ".png\"/><pic:cNvPicPr/></pic:nvPicPr><pic:blipFill><a:blip r:embed=\"" + string2 + "\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill><pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"" + l + "\" cy=\"" + l2 + "\"/></a:xfrm><a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r>";
        ++this.fig;
        String string4 = "Figure " + this.fig + " : " + (string != null ? string : dia.name);
        this.b.append("<w:tbl><w:tblPr><w:tblStyle w:val=\"Grilledutableau\"/><w:tblW w:w=\"5000\" w:type=\"pct\"/><w:tblLook w:val=\"04A0\"/></w:tblPr><w:tblGrid><w:gridCol w:w=\"11328\"/></w:tblGrid>").append("<w:tr><w:trPr><w:cantSplit/></w:trPr><w:tc><w:tcPr><w:tcW w:w=\"5000\" w:type=\"pct\"/></w:tcPr><w:p><w:pPr><w:keepNext/><w:jc w:val=\"center\"/></w:pPr>").append(string3).append("</w:p></w:tc></w:tr>").append("<w:tr><w:trPr><w:cantSplit/></w:trPr><w:tc><w:tcPr><w:tcW w:w=\"5000\" w:type=\"pct\"/></w:tcPr><w:p><w:pPr><w:jc w:val=\"center\"/></w:pPr>").append(ReportGen.run(string4, "<w:b/>")).append("</w:p></w:tc></w:tr></w:tbl>");
        this.empty();
        return true;
    }

    String cell(int n, String string, String string2, boolean bl) {
        return this.cell(n, string, string2, bl, false);
    }

    String cell(int n, String string, String string2, boolean bl, boolean bl2) {
        String string3;
        Object object = string != null ? "<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"" + string + "\"/>" : "";
        String string4 = bl2 ? "<w:keepNext/>" : "";
        if (bl) {
            string3 = "center";
            return "<w:tc><w:tcPr><w:tcW w:w=\"" + n + "\" w:type=\"dxa\"/>" + (String)object + "</w:tcPr><w:p><w:pPr>" + string4 + "<w:jc w:val=\"" + string3 + "\"/></w:pPr>" + string2 + "</w:p></w:tc>";
        }
        string3 = "left";
        return "<w:tc><w:tcPr><w:tcW w:w=\"" + n + "\" w:type=\"dxa\"/>" + (String)object + "</w:tcPr><w:p><w:pPr>" + string4 + "<w:jc w:val=\"" + string3 + "\"/></w:pPr>" + string2 + "</w:p></w:tc>";
    }

   void table(int[] var1, String[] var2, List<String[]> var3) {
      this.b
         .append("<w:tbl><w:tblPr><w:tblStyle w:val=\"Grilledutableau\"/><w:tblW w:w=\"0\" w:type=\"auto\"/><w:tblLook w:val=\"04A0\"/></w:tblPr><w:tblGrid>");

      for (int var7 : var1) {
         this.b.append("<w:gridCol w:w=\"").append(var7).append("\"/>");
      }

      this.b.append("</w:tblGrid>");
      if (var2 != null) {
         this.b.append("<w:tr><w:trPr><w:tblHeader/></w:trPr>");

         for (int var8 = 0; var8 < var2.length; var8++) {
            this.b.append(this.cell(var1[var8], "FABF8F", run(var2[var8], "<w:b/>"), true));
         }

         this.b.append("</w:tr>");
      }

      for (String[] var10 : var3) {
         this.b.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>");

         for (int var11 = 0; var11 < var10.length; var11++) {
            this.b.append(this.cell(var1[var11], null, run(var10[var11], ""), false));
         }

         this.b.append("</w:tr>");
      }

      this.b.append("</w:tbl>");
      this.empty();
   }

    String rid(String string) {
        Model.Req req = this.m.reqById.get(string);
        if (req != null && req.rid != null && !req.rid.isEmpty()) {
            return req.rid;
        }
        Model.El el = this.m.byId.get(string);
        if (el == null) {
            return "?";
        }
        String string2 = el.name;
        return string2;
    }

    List<String> outs(String string, String string2) {
        ArrayList<String> arrayList = new ArrayList<String>();
        Iterator<Model.Rel> iterator = this.m.rels.iterator();
        while (iterator.hasNext()) {
            Model.Rel rel = iterator.next();
            if (!rel.kind.equals(string2) || !string.equals(rel.f()) || rel.t() == null) continue;
            arrayList.add(rel.t());
        }
        return arrayList;
    }

    List<String> ins(String string, String string2) {
        ArrayList<String> arrayList = new ArrayList<String>();
        Iterator<Model.Rel> iterator = this.m.rels.iterator();
        while (iterator.hasNext()) {
            Model.Rel rel = iterator.next();
            if (!rel.kind.equals(string2) || !string.equals(rel.t()) || rel.f() == null) continue;
            arrayList.add(rel.f());
        }
        return arrayList;
    }

    String name(String string) {
        Model.El el = this.m.byId.get(string);
        if (el == null) {
            return "?";
        }
        String string2 = el.name;
        return string2;
    }

    static boolean isNeed(Model model, Model.Req req) {
        for (String string : model.stereoNames(req.id)) {
            if (!ReportGen.norm(string).startsWith("besoin")) continue;
            return true;
        }
        if (req.rid == null) return false;
        if (!req.rid.matches("B[A-Z]+\\d.*")) return false;
        return true;
    }

   String cat(sixtm.Model.Req var1) {
      StringBuilder var2 = new StringBuilder(norm(var1.type));

      for (String var4 : this.m.stereoNames(var1.id)) {
         var2.append(' ').append(norm(var4));
      }

      String var6 = var2.toString();
      if (var6.contains("fonctionnel") || var6.contains("functional")) {
         return "F";
      } else if (var6.contains("perform")) {
         return "P";
      } else if (var6.contains("interface")) {
         return "I";
      } else if (var6.contains("operation")) {
         return "O";
      } else if (var6.contains("contrainte") || var6.contains("constraint") || var6.contains("constrainte")) {
         return "C";
      } else if (!var6.contains("valid") && !var6.contains("verif")) {
         String var7 = var1.rid == null ? "" : var1.rid;
         if (var7.length() > 1 && var7.charAt(0) == 'E') {
            char var5 = var7.charAt(1);
            if ("FPIOCV".indexOf(var5) >= 0) {
               return String.valueOf(var5);
            }
         }

         return "X";
      } else {
         return "V";
      }
   }

   void classify() {
      for (sixtm.Model.Req var2 : this.m.reqs) {
         if (!isNeed(this.m, var2)) {
            this.sysReqs.add(var2);
         }
      }

      Comparator<sixtm.Model.Req> var6 = Comparator.comparing((sixtm.Model.Req var0) -> var0.rid != null && !var0.rid.isEmpty() ? var0.rid : "~" + var0.name, sixtm.ReportGen::natural);
      this.sysReqs.sort(var6);

      for (String[] var5 : NF_CATS) {
         this.nfr.put(var5[0], new ArrayList<>());
      }

      for (sixtm.Model.Req var9 : this.sysReqs) {
         String var10 = this.cat(var9);
         if (var10.equals("F")) {
            this.funcReqs.add(var9);
         } else {
            this.nfr.get(var10).add(var9);
         }
      }
   }

   static int natural(String var0, String var1) {
      String[] var2 = var0.split("(?<=\\D)(?=\\d)|(?<=\\d)(?=\\D)");
      String[] var3 = var1.split("(?<=\\D)(?=\\d)|(?<=\\d)(?=\\D)");

      for (int var4 = 0; var4 < Math.min(var2.length, var3.length); var4++) {
         int var5 = var2[var4].matches("\\d+") && var3[var4].matches("\\d+")
            ? Long.compare(Long.parseLong(var2[var4].length() > 18 ? "0" : var2[var4]), Long.parseLong(var3[var4].length() > 18 ? "0" : var3[var4]))
            : var2[var4].compareToIgnoreCase(var3[var4]);
         if (var5 != 0) {
            return var5;
         }
      }

      return Integer.compare(var2.length, var3.length);
   }

    String label(Model.Req req) {
        Object object;
        if (req.rid != null && !req.rid.isEmpty()) {
            object = req.rid + " \u2013 ";
            return (String)object + req.name;
        }
        object = "";
        return (String)object + req.name;
    }

    List<Model.El> shown(Model.Dia dia, String ... stringArray) {
        ArrayList<Model.El> arrayList = new ArrayList<Model.El>();
        HashSet<String> hashSet = new HashSet<String>();
        Set<String> set = Set.of(stringArray);
        try {
            DiagramData diagramData = new DiagramData(dia.xml);
            Iterator<DiagramData.View> iterator = diagramData.shapes.iterator();
            while (iterator.hasNext()) {
                DiagramData.View view = iterator.next();
                if (!set.contains(view.cls) || view.ref == null || !this.m.byId.containsKey(view.ref) || !hashSet.add(view.ref)) continue;
                arrayList.add(this.m.byId.get(view.ref));
            }
            return arrayList;
        }
        catch (Exception exception) {
            // empty catch block
        }
        return arrayList;
    }

    boolean hasSt(String string, String string2) {
        String string3;
        Iterator<String> iterator = this.m.stereoNames(string).iterator();
        do {
            if (!iterator.hasNext()) return false;
        } while (!ReportGen.norm(string3 = iterator.next()).contains(string2));
        return true;
    }

    Model.Dia sdFor(Model.Req req, List<Model.Dia> list) {
        Model.Dia dia;
        Object object;
        HashSet<String> hashSet = new HashSet<String>(this.ins(req.id, "Refine"));
        for (Model.Dia iterator2 : list) {
            if (this.used.contains(iterator2.id)) continue;
            Model.El el = this.m.byId.get(iterator2.owner);
            if (hashSet.contains(iterator2.owner)) {
                return iterator2;
            }
            if (el == null || !((object = el.el.getParentNode()) instanceof Element) || !hashSet.contains(((Element)object).getAttribute("xmi:id"))) continue;
            return iterator2;
        }
        String string = ReportGen.norm(req.name);
        for (Model.Dia dia2 : list) {
            if (this.used.contains(dia2.id)) continue;
            object = dia2.name.replaceFirst("(?i)^\\s*(ds|sd|dseq|seq)\\s*[-:]?\\s*", "");
            if (string.isEmpty() || !ReportGen.norm((String)object).equals(string)) continue;
            return dia2;
        }
        Iterator<Model.Dia> iterator = list.iterator();
        do {
            if (!iterator.hasNext()) return null;
            dia = iterator.next();
        } while (this.used.contains(dia.id) || req.rid == null || req.rid.isEmpty() || !dia.name.matches(".*\\b" + Pattern.quote(req.rid) + "\\b.*"));
        return dia;
    }

    static String phase(String string, String string2) {
        String string3;
        String string4 = string.replaceFirst("(?i)^\\s*" + string2 + "\\s*", "").trim();
        if (string4.isEmpty()) {
            string3 = string;
            return string3;
        }
        string3 = string4;
        return string3;
    }

   byte[] build() throws Exception {
      this.classify();
      ArrayList<Model.Dia> var1 = new ArrayList<>();

      for (sixtm.Model.Dia var3 : this.m.diagrams) {
         if (var3.xml != null && var3.cfgKind == null) {
            var1.add(var3);
         }
      }

      ArrayList var27 = new ArrayList();
      ArrayList<Object> var28 = new ArrayList<>();
      ArrayList<Object> var4 = new ArrayList<>();
      ArrayList<Object> var5 = new ArrayList<>();
      ArrayList<Object> var6 = new ArrayList<>();
      ArrayList<Object> var7 = new ArrayList<>();
      ArrayList<Object> var8 = new ArrayList<>();
      ArrayList<Model.Dia> var9 = new ArrayList<>();

      for (sixtm.Model.Dia var11 : (Iterable<sixtm.Model.Dia>)(Iterable)(var1)) {
         String var12 = var11.kind == null ? "" : var11.kind;
         String var13 = norm(var11.name);
         if (!var12.contains("Requirement")
            || !var13.contains("pfms") && !var13.contains("synthese") && !var13.contains("finalite") && !var13.contains("mission")) {
            if (var12.contains("State Machine") && var13.contains("cycledevie")) {
               var28.add(var11);
            } else if (var12.contains("Block Definition") && var13.startsWith("contexte")) {
               var4.add(var11);
            } else if (var12.contains("Block Definition") && var13.contains("concept")) {
               var5.add(var11);
            } else if (var12.contains("Use Case")) {
               var6.add(var11);
            } else if (var12.contains("State Machine")) {
               var7.add(var11);
            } else if (var12.contains("Requirement")) {
               var8.add(var11);
            } else if (var12.contains("Sequence")) {
               var9.add(var11);
            }
         } else {
            var27.add(var11);
         }
      }

      if (this.o.sys.isEmpty()) {
         String var10000 = "le système";
      }

      String var29 = "<w:pBdr><w:top w:val=\"single\" w:sz=\"18\" w:space=\"1\" w:color=\"1F497D\"/><w:left w:val=\"single\" w:sz=\"18\" w:space=\"4\" w:color=\"1F497D\"/><w:bottom w:val=\"single\" w:sz=\"18\" w:space=\"1\" w:color=\"1F497D\"/><w:right w:val=\"single\" w:sz=\"18\" w:space=\"4\" w:color=\"1F497D\"/></w:pBdr><w:jc w:val=\"center\"/>";
      this.empty();
      this.pRaw(var29, run("Système " + this.o.sys, "<w:b/><w:sz w:val=\"56\"/><w:szCs w:val=\"56\"/>"));
      this.pRaw(var29, run(this.o.title, "<w:sz w:val=\"48\"/><w:szCs w:val=\"48\"/>"));
      this.empty();
      this.pRaw(
         "<w:jc w:val=\"center\"/>",
         run(
            "Généré par 6TM à partir de " + this.o.project + " le " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
            "<w:i/><w:color w:val=\"7F7F7F\"/><w:sz w:val=\"18\"/>"
         )
      );
      this.empty();
      int var30 = this.b.length();
      this.pageBreak();
      this.heading(1, "1. Introduction");
      this.heading(2, "1.1. Objet");
      this.p("Le contexte de l'étude porte sur le système " + this.o.sys + ".");
      this.p(
         "L'objet de ce document est d'établir l'ensemble des exigences système auxquelles doit répondre le système "
            + this.o.sys
            + " en réponse aux besoins exprimés dans le document de définition des besoins des parties prenantes."
      );
      this.heading(2, "1.2. Documents de référence");
      this.bullet("Modèle SysML du projet : " + this.o.project + ".");
      this.heading(2, "1.3. Terminologie");
      this.p("Dans ce document, le système étudié est nommé indifféremment « Système " + this.o.sys + " » ou « " + this.o.sys + " ».");
      int var31 = this.m.reqs.size() - this.sysReqs.size();
      this.p(
         "Le modèle contient "
            + this.sysReqs.size()
            + " exigences système (dont "
            + this.funcReqs.size()
            + " fonctionnelles)"
            + (var31 > 0 ? " et " + var31 + " besoins des parties prenantes" : "")
            + ", ainsi que "
            + var1.size()
            + " diagrammes."
      );
      this.heading(1, "2. Analyse du périmètre du système");
      this.p(
         "Dans un premier temps le contexte du système est revu à partir de celui identifié par la MOA. En particulier les phases de vie et les parties prenantes impliquées sont amendées si nécessaire."
      );
      this.heading(2, "2.1. Finalité et mission");
      if (var27.isEmpty()) {
         this.note("Aucun diagramme de synthèse Problème – Finalité – Mission – Système trouvé dans le modèle.");
      }

      for (sixtm.Model.Dia var15 : (Iterable<sixtm.Model.Dia>)(Iterable)(var27)) {
         this.figure(var15, "Synthèse : Problème – Finalité – Mission – Système");

         for (sixtm.Model.El var17 : this.shown(var15, "Comment")) {
            if (this.hasSt(var17.id, "problem")) {
               this.bulletRich("Problème : ", this.m.label(var17.id).replaceAll("\\s+", " ").trim());
            }
         }

         for (sixtm.Model.El var55 : this.shown(var15, "Class", "Requirement")) {
            sixtm.Model.Req var18 = this.m.reqById.get(var55.id);
            if (var18 != null && this.hasSt(var55.id, "finalite")) {
               this.bulletRich("Finalité : ", this.label(var18));
            } else if (var18 != null && this.hasSt(var55.id, "mission")) {
               this.bulletRich("Mission : ", this.label(var18));
            } else if (var18 == null && (this.hasSt(var55.id, "systeme") || this.hasSt(var55.id, "system")) && !this.hasSt(var55.id, "externe")) {
               this.bulletRich("Système : ", var55.name);
            }
         }
      }

      this.heading(2, "2.2. Cycle de vie");
      if (var28.isEmpty()) {
         this.note("Aucun diagramme de cycle de vie trouvé dans le modèle.");
      }

      for (sixtm.Model.Dia var37 : (Iterable<sixtm.Model.Dia>)(Iterable)(var28)) {
         this.figure(var37, "Cycle de vie");
         ArrayList<String> var47 = new ArrayList<>();

         for (sixtm.Model.El var63 : this.shown(var37, "State")) {
            if (!var63.name.isEmpty()) {
               var47.add(var63.name);
            }
         }

         if (!var47.isEmpty()) {
            this.p("Le système " + this.o.sys + " comporte " + var47.size() + " phase" + (var47.size() > 1 ? "s" : "") + " de vie : " + join(var47) + ".");
         }
      }

      this.heading(2, "2.3. Parties prenantes impliquées dans chaque phase de vie");
      if (var4.isEmpty()) {
         this.note("Aucun diagramme de contexte trouvé dans le modèle.");
      }

      for (sixtm.Model.Dia var38 : (Iterable<sixtm.Model.Dia>)(Iterable)(var4)) {
         String var48 = phase(var38.name, "contexte");
         this.figure(var38, "Contexte " + var48);
         ArrayList<String> var57 = new ArrayList<>();
         ArrayList<String> var64 = new ArrayList<>();

         for (sixtm.Model.El var20 : this.shown(var38, "Actor")) {
            var57.add(var20.name);
         }

         for (sixtm.Model.El var79 : this.shown(var38, "Class", "Block")) {
            if (this.hasSt(var79.id, "externe") || this.hasSt(var79.id, "external")) {
               var64.add(var79.name);
            }
         }

         StringBuilder var71 = new StringBuilder();
         if (!var57.isEmpty()) {
            var71.append(var57.size() > 1 ? "Les parties prenantes impliquées " : "La partie prenante impliquée ")
               .append(var48)
               .append(var57.size() > 1 ? " sont : " : " est : ")
               .append(join(var57))
               .append(". ");
         }

         if (!var64.isEmpty()) {
            var71.append(var64.size() > 1 ? "Les systèmes externes en interaction avec " : "Le système externe en interaction avec ")
               .append(this.o.sys)
               .append(var64.size() > 1 ? " sont : " : " est : ")
               .append(join(var64))
               .append(".");
         }

         if (var71.length() > 0) {
            this.p(var71.toString().trim());
         }
      }

      this.heading(1, "3. Définition des concepts système");
      if (var5.isEmpty()) {
         this.note("Aucun diagramme de concepts trouvé dans le modèle.");
      }

      for (sixtm.Model.Dia var39 : (Iterable<sixtm.Model.Dia>)(Iterable)(var5)) {
         this.figure(var39, "Concepts système");

         for (sixtm.Model.El var58 : this.shown(var39, "Comment")) {
            String var65 = this.m.label(var58.id).replaceAll("\\s+", " ").trim();
            if (!var65.isEmpty()) {
               this.bullet(var65);
            }
         }
      }

      this.heading(1, "4. Utilisations du système");
      int var35 = 1;
      if (var6.isEmpty()) {
         this.note("Aucun diagramme de cas d'utilisation trouvé dans le modèle.");
      }

      for (sixtm.Model.Dia var50 : (Iterable<sixtm.Model.Dia>)(Iterable)(var6)) {
         String var59 = phase(var50.name, "(cu|uc|cas d'utilisation|dcu)");
         this.heading(2, "4." + var35++ + ". Services rendus " + (var59.matches("(?i)^(en|de|du|lors).*") ? var59 : "– " + var59));
         this.figure(var50, "Cas d'utilisation " + var59);

         for (sixtm.Model.El var72 : this.shown(var50, "UseCase")) {
            LinkedHashSet<String> var80 = new LinkedHashSet<>();

            for (sixtm.Model.Rel var22 : this.m.rels) {
               if (var22.kind.equals("Association") && (var72.id.equals(var22.f()) || var72.id.equals(var22.t()))) {
                  String var23 = var72.id.equals(var22.f()) ? var22.t() : var22.f();
                  if (var23 != null) {
                     var80.add(this.name(var23));
                  }
               }
            }

            ArrayList<String> var87 = new ArrayList<>();

            for (String var101 : this.outs(var72.id, "Refine")) {
               var87.add(this.rid(var101));
            }

            String var95 = (var80.isEmpty() ? "" : " — acteurs : " + join(var80)) + (var87.isEmpty() ? "" : " — raffine " + join(var87));
            this.bulletRich(var72.name, var95);
         }
      }

      if (!var7.isEmpty()) {
         this.heading(2, "4." + var35++ + ". Comportement du système");

         for (sixtm.Model.Dia var51 : (Iterable<sixtm.Model.Dia>)(Iterable)(var7)) {
            this.figure(var51, var51.name.replaceFirst("(?i)^\\s*(dstm|stm)\\s*", "").trim());
            ArrayList<String> var60 = new ArrayList<>();

            for (sixtm.Model.El var73 : this.shown(var51, "State")) {
               if (!var73.name.isEmpty()) {
                  var60.add(var73.name);
               }
            }

            if (!var60.isEmpty()) {
               this.p("États représentés : " + join(var60) + ".");
            }
         }
      }

      this.heading(1, "5. Exigences système");
      this.heading(2, "5.1. Exigences fonctionnelles");

      for (sixtm.Model.Dia var52 : (Iterable<sixtm.Model.Dia>)(Iterable)(var8)) {
         this.figure(var52, var52.name.replaceFirst("(?i)^\\s*(de|dex|req)\\s+", "").trim());
      }

      if (this.funcReqs.isEmpty()) {
         this.note("Aucune exigence fonctionnelle trouvée dans le modèle.");
      } else {
         this.heading(3, "5.1.1. Détail des exigences fonctionnelles");

         for (sixtm.Model.Req var53 : this.funcReqs) {
            this.b
               .append(
                  "<w:tbl><w:tblPr><w:tblStyle w:val=\"Grilledutableau\"/><w:tblW w:w=\"5000\" w:type=\"pct\"/><w:tblLook w:val=\"04A0\"/></w:tblPr><w:tblGrid><w:gridCol w:w=\"1500\"/><w:gridCol w:w=\"3600\"/><w:gridCol w:w=\"6228\"/></w:tblGrid><w:tr><w:trPr><w:cantSplit/></w:trPr>"
               )
               .append(this.cell(1500, null, run(var53.rid == null ? "" : var53.rid, "<w:b/>"), false, true))
               .append(this.cell(3600, "FBD4B4", run(var53.name, "<w:color w:val=\"C00000\"/>"), false, true))
               .append(this.cell(6228, null, run(var53.text == null ? "" : var53.text.trim(), ""), false, true))
               .append("</w:tr></w:tbl>");
            ArrayList<String> var61 = new ArrayList<>();
            ArrayList<String> var68 = new ArrayList<>();

            for (String var81 : this.outs(var53.id, "DeriveReqt")) {
               var68.add(this.rid(var81));
            }

            if (!var68.isEmpty()) {
               var61.add("dérive de " + join(var68));
            }

            ArrayList<String> var75 = new ArrayList<>();

            for (String var88 : this.ins(var53.id, "Refine")) {
               var75.add(this.name(var88));
            }

            if (!var75.isEmpty()) {
               var61.add("raffinée par " + join(var75));
            }

            ArrayList<String> var83 = new ArrayList<>();

            for (String var96 : this.ins(var53.id, "Satisfy")) {
               var83.add(this.name(var96));
            }

            if (!var83.isEmpty()) {
               var61.add("satisfaite par " + join(var83));
            }

            sixtm.Model.Dia var90 = this.sdFor(var53, var9);
            if (!var61.isEmpty()) {
               this.pRaw(
                  (var90 != null ? "<w:keepNext/>" : "") + "<w:jc w:val=\"left\"/>",
                  run("Traçabilité : ", "<w:i/><w:color w:val=\"595959\"/><w:sz w:val=\"18\"/>")
                     + run(String.join(" ; ", var61) + ".", "<w:color w:val=\"595959\"/><w:sz w:val=\"18\"/>")
               );
            }

            sixtm.Model.Dia var97 = this.sdFor(var53, var9);
            if (var97 == null) {
               this.empty();
            } else {
               this.figure(var97, "Interactions " + (var53.rid != null && !var53.rid.isEmpty() ? var53.rid : var53.name));
            }
         }
      }

      this.heading(2, "5.2. Exigences non fonctionnelles");
      int var44 = 1;
      String[] var54 = new String[]{"Identifiant", "Nom de l'exigence", "Description", "Traçabilité"};
      int[] var62 = new int[]{1300, 2500, 4900, 2628};
      boolean var69 = false;

      for (String[] var98 : NF_CATS) {
         List var102 = this.nfr.get(var98[0]);
         if (!var102.isEmpty()) {
            var69 = true;
            this.heading(3, "5.2." + var44++ + ". " + var98[1]);
            ArrayList<String[]> var24 = new ArrayList<>();

            for (sixtm.Model.Req var26 : (Iterable<sixtm.Model.Req>)(Iterable)(var102)) {
               var24.add(new String[]{var26.rid == null ? "" : var26.rid, var26.name, var26.text == null ? "" : var26.text.trim(), this.traceText(var26)});
            }

            this.table(var62, var54, var24);
         }
      }

      if (!var69) {
         this.note("Aucune exigence non fonctionnelle trouvée dans le modèle.");
      }

      this.heading(3, "5.2." + var44++ + ". Lien entre les exigences fonctionnelles et celles non fonctionnelles");
      this.matrixFvsNF();
      this.heading(2, "5.3. Traçabilité vers les besoins des parties prenantes");
      this.traceToNeeds();
      int var77 = 6;
      if (this.architecture(var77)) {
         var77++;
      }
      if (this.o.checks) {
         this.heading(1, var77++ + ". Points à vérifier");
         this.checks(var9);
      }

      if (this.o.tree) {
         this.heading(1, var77++ + ". Structure du projet");
         this.p("Arborescence des paquetages du modèle " + this.o.project + " (nombre d'exigences et diagrammes contenus) :");
         this.tree(this.m.modelEl, 0);
      }

      if (this.o.annex) {
         ArrayList<Model.Dia> var85 = new ArrayList<>();

         for (sixtm.Model.Dia var99 : (Iterable<sixtm.Model.Dia>)(Iterable)(var1)) {
            if (!this.used.contains(var99.id)) {
               var85.add(var99);
            }
         }

         if (!var85.isEmpty()) {
            this.heading(1, "Annexe – Autres diagrammes du modèle");

            for (sixtm.Model.Dia var100 : (Iterable<sixtm.Model.Dia>)(Iterable)(var85)) {
               this.figure(var100, var100.name + " (" + (var100.kind == null ? "" : var100.kind.replace("SysML ", "")) + ")");
            }
         }
      }

      this.empty();
      String var86 = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
      this.table(
         new int[]{5664, 5664},
         null,
         List.<String[]>of(new String[]{"Mis à jour par " + (this.o.author.isEmpty() ? "…………" : this.o.author) + " le " + var86, "Vérifié par ………… le …/…/20…"})
      );
      this.b.insert(var30, this.tocXml());
      this.report = this.images.size() + " diagrammes, " + this.sysReqs.size() + " exigences, " + this.toc.size() + " titres";
      return this.pack();
   }

    String traceText(Model.Req req) {
        ArrayList<String> arrayList = new ArrayList<String>();
        for (String string : this.outs(req.id, "DeriveReqt")) {
            arrayList.add(this.rid(string));
        }
        for (String string : this.outs(req.id, "Trace")) {
            arrayList.add(this.rid(string));
        }
        Iterator<String> iterator = this.outs(req.id, "Refine").iterator();
        while (iterator.hasNext()) {
            String string;
            string = iterator.next();
            arrayList.add(this.rid(string));
        }
        return String.join((CharSequence)", ", new LinkedHashSet(arrayList));
    }

    boolean linked(String string, String string2) {
        Iterator<Model.Rel> iterator = this.m.rels.iterator();
        while (iterator.hasNext()) {
            Model.Rel rel = iterator.next();
            if (!rel.kind.equals("DeriveReqt") && !rel.kind.equals("Trace") && !rel.kind.equals("Refine") && !rel.kind.equals("Copy")) continue;
            if (string.equals(rel.f())) {
                if (string2.equals(rel.t())) return true;
            }
            if (string2.equals(rel.f()) && string.equals(rel.t())) return true;
        }
        return false;
    }

   void matrixFvsNF() {
      ArrayList<Model.Req> var1 = new ArrayList<>();

      for (List var3 : this.nfr.values()) {
         var1.addAll(var3);
      }

      if (!this.funcReqs.isEmpty() && !var1.isEmpty()) {
         this.p("Une croix indique une relation de dérivation (ou de trace) entre l'exigence fonctionnelle (ligne) et l'exigence non fonctionnelle (colonne).");
         byte var12 = 22;

         for (byte var13 = 0; var13 < var1.size(); var13 += var12) {
            List var4 = var1.subList(var13, Math.min(var1.size(), var13 + var12));
            short var5 = 1700;
            int var6 = Math.max(330, (11328 - var5) / var4.size());
            if (var6 > 700) {
               var6 = 700;
            }

            this.b
               .append(
                  "<w:tbl><w:tblPr><w:tblStyle w:val=\"Grilledutableau\"/><w:tblW w:w=\"0\" w:type=\"auto\"/><w:tblLayout w:type=\"fixed\"/><w:tblLook w:val=\"04A0\"/></w:tblPr><w:tblGrid><w:gridCol w:w=\""
                     + var5
                     + "\"/>"
               );

            for (int var7 = 0; var7 < var4.size(); var7++) {
               this.b.append("<w:gridCol w:w=\"").append(var6).append("\"/>");
            }

            this.b
               .append("</w:tblGrid><w:tr><w:trPr><w:trHeight w:val=\"900\"/><w:tblHeader/></w:trPr>")
               .append(this.cell(var5, "FABF8F", run("EF \\ ENF", "<w:b/><w:sz w:val=\"16\"/>"), true));

            for (sixtm.Model.Req var8 : (Iterable<sixtm.Model.Req>)(Iterable)(var4)) {
               this.b
                  .append("<w:tc><w:tcPr><w:tcW w:w=\"")
                  .append(var6)
                  .append("\" w:type=\"dxa\"/><w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"")
                  .append("FABF8F")
                  .append("\"/><w:textDirection w:val=\"btLr\"/><w:vAlign w:val=\"center\"/></w:tcPr><w:p><w:pPr><w:jc w:val=\"left\"/></w:pPr>")
                  .append(run(var8.rid != null && !var8.rid.isEmpty() ? var8.rid : var8.name, "<w:b/><w:sz w:val=\"16\"/>"))
                  .append("</w:p></w:tc>");
            }

            this.b.append("</w:tr>");

            for (sixtm.Model.Req var21 : this.funcReqs) {
               this.b
                  .append("<w:tr><w:trPr><w:cantSplit/></w:trPr>")
                  .append(this.cell(var5, null, run(var21.rid != null && !var21.rid.isEmpty() ? var21.rid : var21.name, "<w:sz w:val=\"16\"/>"), false));

               for (sixtm.Model.Req var10 : (Iterable<sixtm.Model.Req>)(Iterable)(var4)) {
                  boolean var11 = this.linked(var21.id, var10.id);
                  this.b.append(this.cell(var6, var11 ? "DCE6F1" : null, var11 ? run("X", "<w:b/><w:color w:val=\"1F497D\"/><w:sz w:val=\"16\"/>") : "", true));
               }

               this.b.append("</w:tr>");
            }

            this.b.append("</w:tbl>");
            this.empty();
         }

         ArrayList<String> var14 = new ArrayList<>();

         for (sixtm.Model.Req var16 : (Iterable<sixtm.Model.Req>)(Iterable)(var1)) {
            boolean var17 = false;

            for (sixtm.Model.Req var22 : this.funcReqs) {
               if (this.linked(var22.id, var16.id)) {
                  var17 = true;
                  break;
               }
            }

            if (!var17) {
               var14.add(var16.rid != null && !var16.rid.isEmpty() ? var16.rid : var16.name);
            }
         }

         if (!var14.isEmpty()) {
            this.p("Exigences non fonctionnelles sans lien direct avec une exigence fonctionnelle : " + join(var14) + ".");
         }
      } else {
         this.note("Pas assez d'exigences pour construire la matrice.");
      }
   }

   void traceToNeeds() {
      ArrayList<String[]> var1 = new ArrayList<>();

      for (sixtm.Model.Req var3 : this.sysReqs) {
         LinkedHashSet<String> var4 = new LinkedHashSet<>();

         for (sixtm.Model.Rel var6 : this.m.rels) {
            if (var6.kind.equals("Trace") || var6.kind.equals("DeriveReqt") || var6.kind.equals("Refine") || var6.kind.equals("Copy")) {
               String var7 = var3.id.equals(var6.f()) ? var6.t() : (var3.id.equals(var6.t()) ? var6.f() : null);
               if (var7 != null) {
                  sixtm.Model.Req var8 = this.m.reqById.get(var7);
                  if (var8 != null && isNeed(this.m, var8)) {
                     var4.add(var8.rid != null && !var8.rid.isEmpty() ? var8.rid : var8.name);
                  }
               }
            }
         }

         ArrayList var9 = new ArrayList();

         for (String var12 : this.ins(var3.id, "Satisfy")) {
            var9.add(this.name(var12));
         }

         ArrayList<String> var11 = new ArrayList<>();

         for (String var14 : this.ins(var3.id, "Verify")) {
            var11.add(this.name(var14));
         }

         var1.add(new String[]{var3.rid == null ? "" : var3.rid, var3.name, String.join(", ", var4), String.join(", ", var9), String.join(", ", var11)});
      }

      if (var1.isEmpty()) {
         this.note("Aucune exigence système trouvée.");
      } else {
         this.table(new int[]{1300, 4100, 2300, 2100, 1528}, new String[]{"Identifiant", "Exigence", "Besoins tracés", "Satisfaite par", "Vérifiée par"}, var1);
      }
   }

    void checks(List<Model.Dia> list) {
        this.p("Contr\u00f4les automatiques r\u00e9alis\u00e9s par 6TM sur le mod\u00e8le au moment de la g\u00e9n\u00e9ration :");
        ArrayList<String[]> arrayList3 = new ArrayList<String[]>();
        TreeMap<String, Integer> treeMap = new TreeMap<String, Integer>(ReportGen::natural);
        for (Model.Req object42 : this.sysReqs) {
            if (object42.rid == null || object42.rid.isEmpty()) continue;
            treeMap.merge(object42.rid, 1, Integer::sum);
        }
        ArrayList arrayList4 = new ArrayList();
        treeMap.forEach((string, n) -> {
            if (n <= 1) return;
            arrayList4.add(string + " (\u00d7" + n + ")");
        });
        arrayList3.add(ReportGen.row("Identifiants d'exigence en double", arrayList4));
        ArrayList<String> arrayList = new ArrayList<String>();
        for (Model.Req req : this.sysReqs) {
            if (req.rid != null && !req.rid.isEmpty()) continue;
            arrayList.add(req.name);
        }
        arrayList3.add(ReportGen.row("Exigences sans identifiant", arrayList));
        ArrayList arrayList2 = new ArrayList();
        for (Model.Req req : this.sysReqs) {
            if (req.text != null && !req.text.isBlank()) continue;
            arrayList2.add(req.rid == null || req.rid.isEmpty() ? req.name : req.rid);
        }
        arrayList3.add(ReportGen.row("Exigences sans texte", arrayList2));
        ArrayList<String> arrayList5 = new ArrayList<String>();
        for (Model.Req req : this.sysReqs) {
            boolean bl = false;
            for (Model.Rel rel : this.m.rels) {
                if (!Model.KNOWN.contains(rel.kind) || !req.id.equals(rel.f()) && !req.id.equals(rel.t())) continue;
                bl = true;
                break;
            }
            if (bl) continue;
            arrayList5.add(req.rid == null || req.rid.isEmpty() ? req.name : req.rid);
        }
        arrayList3.add(ReportGen.row("Exigences sans aucun lien de tra\u00e7abilit\u00e9", arrayList5));
        ArrayList<String> arrayList6 = new ArrayList<String>();
        HashSet<String> hashSet = new HashSet<String>(this.used);
        for (Model.Req req : this.funcReqs) {
            if (this.sdFor(req, list) != null || this.hasSd(req, list)) continue;
            arrayList6.add(req.rid == null || req.rid.isEmpty() ? req.name : req.rid);
        }
        this.used.clear();
        this.used.addAll(hashSet);
        arrayList3.add(ReportGen.row("Exigences fonctionnelles sans diagramme de s\u00e9quence", arrayList6));
        ArrayList arrayList7 = new ArrayList();
        for (Model.Req req : this.sysReqs) {
            if (!this.ins(req.id, "Satisfy").isEmpty()) continue;
            arrayList7.add(req.rid == null || req.rid.isEmpty() ? req.name : req.rid);
        }
        arrayList3.add(ReportGen.row("Exigences non satisfaites par un bloc (\u00ab satisfy \u00bb)", arrayList7));
        ArrayList<String> arrayList8 = new ArrayList<String>();
        for (Model.Req req : this.funcReqs) {
            if (!this.ins(req.id, "Refine").isEmpty()) continue;
            arrayList8.add(req.rid == null || req.rid.isEmpty() ? req.name : req.rid);
        }
        arrayList3.add(ReportGen.row("Exigences fonctionnelles non raffin\u00e9es par un cas d'utilisation", arrayList8));
        ArrayList<String> arrayList9 = new ArrayList<String>();
        for (Model.Dia dia : this.m.diagrams) {
            if (dia.xml == null || dia.cfgKind != null) continue;
            try {
                if (new DiagramData((String)dia.xml).shapes.size() > 1) continue;
                arrayList9.add(dia.name);
            }
            catch (Exception exception) {}
        }
        arrayList3.add(ReportGen.row("Diagrammes vides", arrayList9));
        this.b.append("<w:tbl><w:tblPr><w:tblStyle w:val=\"Grilledutableau\"/><w:tblW w:w=\"0\" w:type=\"auto\"/><w:tblLook w:val=\"04A0\"/></w:tblPr><w:tblGrid><w:gridCol w:w=\"4200\"/><w:gridCol w:w=\"1500\"/><w:gridCol w:w=\"5628\"/></w:tblGrid><w:tr><w:trPr><w:tblHeader/></w:trPr>").append(this.cell(4200, HEAD_FILL, ReportGen.run("Contr\u00f4le", "<w:b/>"), true)).append(this.cell(1500, HEAD_FILL, ReportGen.run("R\u00e9sultat", "<w:b/>"), true)).append(this.cell(5628, HEAD_FILL, ReportGen.run("D\u00e9tail", "<w:b/>"), true)).append("</w:tr>");
        Iterator iterator = arrayList3.iterator();
        while (true) {
            if (!iterator.hasNext()) {
                this.b.append("</w:tbl>");
                this.empty();
                return;
            }
            String[] stringArray = (String[])iterator.next();
            boolean bl = stringArray[1].equals("OK");
            this.b.append("<w:tr><w:trPr><w:cantSplit/></w:trPr>").append(this.cell(4200, null, ReportGen.run(stringArray[0], ""), false)).append(this.cell(1500, bl ? "D8E4BC" : "FCD5B4", ReportGen.run(bl ? "\u2714 OK" : stringArray[1], "<w:b/><w:color w:val=\"" + (bl ? "4F6228" : "974706") + "\"/>"), true)).append(this.cell(5628, null, ReportGen.run(stringArray[2], "<w:sz w:val=\"18\"/>"), false)).append("</w:tr>");
        }
    }

    boolean hasSd(Model.Req req, List<Model.Dia> list) {
        HashSet<String> hashSet = new HashSet<String>(this.used);
        this.used.clear();
        boolean bl = this.sdFor(req, list) != null;
        this.used.addAll(hashSet);
        return bl;
    }

    static String[] row(String string, List<String> list) {
        if (list.isEmpty()) {
            return new String[]{string, "OK", ""};
        }
        String string2 = list.size() > 40 ? String.join((CharSequence)", ", list.subList(0, 40)) + "\u2026 (+" + (list.size() - 40) + ")" : String.join((CharSequence)", ", list);
        return new String[]{string, list.size() + " \u00e0 revoir", string2};
    }

    int countReqs(Element element) {
        int n = 0;
        Iterator<Element> iterator = Model.children(element).iterator();
        while (iterator.hasNext()) {
            Element element2 = iterator.next();
            String string = element2.getAttribute("xmi:id");
            if (this.m.reqById.containsKey(string)) {
                ++n;
            }
            if (ReportGen.isPkgEl(element2)) continue;
            n += this.countReqsDeep(element2);
        }
        return n;
    }

    int countReqsDeep(Element element) {
        int n = 0;
        Iterator<Element> iterator = Model.children(element).iterator();
        while (iterator.hasNext()) {
            Element element2 = iterator.next();
            if (this.m.reqById.containsKey(element2.getAttribute("xmi:id"))) {
                ++n;
            }
            n += this.countReqsDeep(element2);
        }
        return n;
    }

    static boolean isPkgEl(Element element) {
        String string = element.getAttribute("xmi:type");
        if (string.equals("uml:Package")) return true;
        if (string.equals("uml:Model")) return true;
        if (string.equals("uml:Profile")) return true;
        return false;
    }

    void tree(Element element, int n) {
        if (n > 6) {
            return;
        }
        Iterator<Element> iterator = Model.children(element).iterator();
        while (iterator.hasNext()) {
            String string;
            Element element2 = iterator.next();
            if (!ReportGen.isPkgEl(element2) || element2.getAttribute("xmi:type").equals("uml:Profile") || (string = element2.getAttribute("name")).isEmpty() || string.equals("Unit Imports") || element2.hasAttribute("href")) continue;
            String string2 = element2.getAttribute("xmi:id");
            int n2 = this.countReqs(element2);
            ArrayList<String> arrayList = new ArrayList<String>();
            for (Model.Dia dia : this.m.diagrams) {
                if (!string2.equals(dia.owner)) continue;
                arrayList.add(dia.name);
            }
            Object object = n2 > 0 ? "  \u2014  " + n2 + " exigence" + (n2 > 1 ? "s" : "") : "";
            int n3 = 284 + n * 425;
            this.pRaw("<w:spacing w:before=\"0\" w:after=\"0\"/><w:ind w:left=\"" + n3 + "\"/><w:jc w:val=\"left\"/>", ReportGen.run("\ud83d\udcc1 ", "") + ReportGen.run(string, "<w:b/>") + ReportGen.run((String)object, "<w:color w:val=\"7F7F7F\"/><w:sz w:val=\"18\"/>"));
            for (String string3 : arrayList) {
                this.pRaw("<w:spacing w:before=\"0\" w:after=\"0\"/><w:ind w:left=\"" + (n3 + 425) + "\"/><w:jc w:val=\"left\"/>", ReportGen.run("\u25ab " + string3, "<w:i/><w:color w:val=\"4F81BD\"/><w:sz w:val=\"18\"/>"));
            }
            this.tree(element2, n + 1);
        }
    }

    String tocXml() {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("<w:p><w:pPr><w:pStyle w:val=\"En-ttedetabledesmatires\"/></w:pPr>").append(ReportGen.run("Table des mati\u00e8res", "")).append("</w:p>");
        int n = 0;
        while (n < this.toc.size()) {
            Object[] objectArray = this.toc.get(n);
            int n2 = (Integer)objectArray[0];
            stringBuilder.append("<w:p><w:pPr><w:pStyle w:val=\"TM").append(n2).append("\"/><w:tabs><w:tab w:val=\"right\" w:leader=\"dot\" w:pos=\"11328\"/></w:tabs></w:pPr>");
            if (n == 0) {
                stringBuilder.append("<w:r><w:fldChar w:fldCharType=\"begin\" w:dirty=\"true\"/></w:r><w:r><w:instrText xml:space=\"preserve\"> TOC \\o \"1-3\" \\h \\z \\u </w:instrText></w:r><w:r><w:fldChar w:fldCharType=\"separate\"/></w:r>");
            }
            stringBuilder.append("<w:hyperlink w:anchor=\"").append(objectArray[2]).append("\" w:history=\"1\">").append(ReportGen.run((String)objectArray[1], "<w:noProof/>")).append("<w:r><w:rPr><w:noProof/><w:webHidden/></w:rPr><w:tab/></w:r>").append("<w:r><w:rPr><w:noProof/><w:webHidden/></w:rPr><w:fldChar w:fldCharType=\"begin\"/></w:r><w:r><w:rPr><w:noProof/><w:webHidden/></w:rPr><w:instrText xml:space=\"preserve\"> PAGEREF ").append(objectArray[2]).append(" \\h </w:instrText></w:r><w:r><w:rPr><w:noProof/><w:webHidden/></w:rPr><w:fldChar w:fldCharType=\"separate\"/></w:r><w:r><w:rPr><w:noProof/><w:webHidden/></w:rPr><w:t>\u2026</w:t></w:r><w:r><w:rPr><w:noProof/><w:webHidden/></w:rPr><w:fldChar w:fldCharType=\"end\"/></w:r></w:hyperlink>");
            if (n == this.toc.size() - 1) {
                stringBuilder.append("<w:r><w:fldChar w:fldCharType=\"end\"/></w:r>");
            }
            stringBuilder.append("</w:p>");
            ++n;
        }
        return stringBuilder.toString();
    }

   byte[] pack() throws Exception {
      LinkedHashMap<String, byte[]> var1 = sixtm.Template.wordParts();

      String var22;
      try (InputStream var23 = sixtm.ReportGen.class.getResourceAsStream("doc_head.txt")) {
         var22 = new String(var23.readAllBytes(), StandardCharsets.UTF_8);
      }

      String var24 = "<w:sectPr>" + (var1.containsKey("word/header1.xml") ? "<w:headerReference w:type=\"default\" r:id=\"rIdHdr\"/>" : "") + (var1.containsKey("word/footer1.xml") ? "<w:footerReference w:type=\"default\" r:id=\"rIdFtr\"/>" : "") + "<w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"284\" w:right=\"284\" w:bottom=\"284\" w:left=\"284\" w:header=\"709\" w:footer=\"709\" w:gutter=\"0\"/><w:cols w:space=\"708\"/><w:titlePg/><w:docGrid w:linePitch=\"360\"/></w:sectPr>";
      String var25 = sixtm.Template.mapStyles(var1, var22 + "<w:body>" + this.b + var24 + "</w:body></w:document>");
      StringBuilder var5 = new StringBuilder(
         "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
      );
      String var6 = "http://schemas.openxmlformats.org/officeDocument/2006/relationships/";
      String[][] var7 = new String[][]{
         {"rIdSty", "styles", "styles.xml"},
         {"rIdNum", "numbering", "numbering.xml"},
         {"rIdSet", "settings", "settings.xml"},
         {"rIdWeb", "webSettings", "webSettings.xml"},
         {"rIdFn", "footnotes", "footnotes.xml"},
         {"rIdEn", "endnotes", "endnotes.xml"},
         {"rIdHdr", "header", "header1.xml"},
         {"rIdFtr", "footer", "footer1.xml"},
         {"rIdFont", "fontTable", "fontTable.xml"},
         {"rIdTheme", "theme", "theme/theme1.xml"}
      };

      for (String[] var11 : var7) {
         if (!var1.containsKey("word/" + var11[2])) continue;
         var5.append("<Relationship Id=\"")
            .append(var11[0])
            .append("\" Type=\"")
            .append(var6)
            .append(var11[1])
            .append("\" Target=\"")
            .append(var11[2])
            .append("\"/>");
      }

      for (int var26 = 1; var26 <= this.images.size(); var26++) {
         var5.append("<Relationship Id=\"rIdImg")
            .append(var26)
            .append("\" Type=\"")
            .append(var6)
            .append("image\" Target=\"media/diagramme")
            .append(var26)
            .append(".png\"/>");
      }

      var5.append("</Relationships>");
      String var27 = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
      ByteArrayOutputStream var28 = new ByteArrayOutputStream();

      try (ZipOutputStream var29 = new ZipOutputStream(var28)) {
         put(var29, "[Content_Types].xml", sixtm.Template.contentTypes(var1));

         for (Entry var12 : var1.entrySet()) {
            if (!((String)var12.getKey()).equals("[Content_Types].xml")) {
               byte[] var13 = (byte[])var12.getValue();
               if (((String)var12.getKey()).equals("word/header1.xml") || ((String)var12.getKey()).equals("word/footer1.xml") || ((String)var12.getKey()).equals("docProps/core.xml")) {
                  var13 = new String(var13, StandardCharsets.UTF_8)
                     .replace("{{SYS}}", x(this.o.sys))
                     .replace("{{TITLE}}", x(this.o.title))
                     .replace("{{AUTHOR}}", x(this.o.author))
                     .replace("{{DATE}}", var27)
                     .getBytes(StandardCharsets.UTF_8);
               }

               put(var29, (String)var12.getKey(), var13);
            }
         }

         put(var29, "word/document.xml", var25.getBytes(StandardCharsets.UTF_8));
         put(var29, "word/_rels/document.xml.rels", var5.toString().replace("</Relationships>", sixtm.Template.extraRels(var1) + "</Relationships>").getBytes(StandardCharsets.UTF_8));

         for (int var31 = 0; var31 < this.images.size(); var31++) {
            put(var29, "word/media/diagramme" + (var31 + 1) + ".png", this.images.get(var31));
         }
      }

      return var28.toByteArray();
   }

    static void put(ZipOutputStream zipOutputStream, String string, byte[] byArray) throws Exception {
        zipOutputStream.putNextEntry(new ZipEntry(string));
        zipOutputStream.write(byArray);
        zipOutputStream.closeEntry();
    }

    static final class Options {
        String sys = "";
        String title = "Exigences syst\u00e8me";
        String author = "";
        String project = "";
        boolean checks = true;
        boolean tree = true;
        boolean annex = true;

        Options() {
        }
    }

    // ------------------------------------------------------------ architecture

    String docOf(Model.El e) {
        for (org.w3c.dom.Node n = e.el.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof org.w3c.dom.Element && ((org.w3c.dom.Element) n).getTagName().equals("ownedComment")) {
                String b = ((org.w3c.dom.Element) n).getAttribute("body");
                if (!b.isEmpty() && !b.startsWith(Sources.TAG)) return Util.stripHtml(b);
            }
        }
        return "";
    }

    /** Section « Architecture du système » : sous-systèmes, IBD, activités, allocations. */
    boolean architecture(int num) {
        List<Model.El> subs = new ArrayList<>();
        for (Model.El e : this.m.byId.values())
            if (e.type.equals("uml:Class") && !this.m.reqById.containsKey(e.id) && this.hasSt(e.id, "soussysteme")) subs.add(e);
        List<Model.Rel> allocs = new ArrayList<>();
        for (Model.Rel r : this.m.rels) if (r.kind.equals("Allocate") && r.f() != null && r.t() != null) allocs.add(r);
        List<Model.Dia> ibd = new ArrayList<>(), act = new ArrayList<>(), bdd = new ArrayList<>();
        for (Model.Dia d : this.m.diagrams) {
            if (d.xml == null || this.used.contains(d.id) || d.kind == null) continue;
            if (d.kind.contains("Internal Block")) ibd.add(d);
            else if (d.kind.contains("Activity")) act.add(d);
            else if (d.kind.contains("Block Definition") && (this.hasSt(d.id, "bddarchitecture") || norm(d.name).contains("architecture"))) bdd.add(d);
        }
        if (subs.isEmpty() && allocs.isEmpty() && ibd.isEmpty() && act.isEmpty()) return false;
        this.heading(1, num + ". Architecture du système");
        int k = 1;
        if (!subs.isEmpty() || !bdd.isEmpty() || !ibd.isEmpty()) {
            this.heading(2, num + "." + k++ + ". Architecture logique");
            this.p("Le système est décomposé en " + subs.size() + " sous-système" + (subs.size() > 1 ? "s" : "") + ", reliés par des ports et des connecteurs qui portent les flux échangés.");
            for (Model.Dia d : bdd) this.figure(d, d.name);
            if (!subs.isEmpty()) {
                List<String[]> rows = new ArrayList<>();
                for (Model.El e : subs) {
                    List<String> ports = new ArrayList<>();
                    for (org.w3c.dom.Node n = e.el.getFirstChild(); n != null; n = n.getNextSibling())
                        if (n instanceof org.w3c.dom.Element && "uml:Port".equals(((org.w3c.dom.Element) n).getAttribute("xmi:type")))
                            ports.add(((org.w3c.dom.Element) n).getAttribute("name"));
                    List<String> sat = new ArrayList<>();
                    for (String r : this.outs(e.id, "Satisfy")) sat.add(this.rid(r));
                    rows.add(new String[]{e.name, docOf(e), String.join(", ", ports), String.join(", ", sat)});
                }
                rows.sort(Comparator.comparing(r -> r[0].toLowerCase()));
                this.table(new int[]{2300, 3900, 2600, 2500}, new String[]{"Sous-système", "Rôle", "Ports", "Exigences satisfaites"}, rows);
                this.empty();
            }
            for (Model.Dia d : ibd) this.figure(d, d.name);
        }
        if (!act.isEmpty()) {
            this.heading(2, num + "." + k++ + ". Architecture fonctionnelle");
            this.p("Chaque fonction de service est décrite par une activité ; les couloirs indiquent le sous-système qui réalise chaque action.");
            for (Model.Dia d : act) this.figure(d, d.name);
        }
        if (!allocs.isEmpty()) {
            this.heading(2, num + "." + k++ + ". Allocation des fonctions aux sous-systèmes");
            List<String> fns = new ArrayList<>(), cs = new ArrayList<>();
            for (Model.Rel r : allocs) {
                if (!fns.contains(r.f())) fns.add(r.f());
                if (!cs.contains(r.t())) cs.add(r.t());
            }
            fns.sort(Comparator.comparing(x -> this.m.label(x).toLowerCase()));
            cs.sort(Comparator.comparing(x -> this.m.label(x).toLowerCase()));
            int fw = 3400, cw = Math.max(700, (11328 - fw) / Math.max(1, cs.size()));
            int[] w = new int[cs.size() + 1];
            w[0] = fw;
            String[] head = new String[cs.size() + 1];
            head[0] = "Fonction";
            for (int i = 0; i < cs.size(); i++) { w[i + 1] = cw; head[i + 1] = this.m.label(cs.get(i)); }
            List<String[]> rows = new ArrayList<>();
            for (String f : fns) {
                String[] r = new String[cs.size() + 1];
                r[0] = this.m.label(f);
                for (int i = 0; i < cs.size(); i++) {
                    boolean on = false;
                    for (Model.Rel a : allocs) if (a.f().equals(f) && a.t().equals(cs.get(i))) on = true;
                    r[i + 1] = on ? "X" : "";
                }
                rows.add(r);
            }
            for (Model.Dia d : this.m.diagrams) if ("matrix".equals(d.cfgKind) && !this.used.contains(d.id)) this.figure(d, d.name);
            this.p("Matrice d'allocation (une croix = la fonction est réalisée par le sous-système) :");
            this.table(w, head, rows);
            this.empty();
        }
        return true;
    }
}
