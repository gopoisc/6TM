package sixtm;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

final class Project {
   static final String MODEL_FILE = "com.nomagic.magicdraw.uml_model.model";
   final String fileName;
   final Path path;
   final boolean isZip;
   final List<sixtm.Project.Entry> entries = new ArrayList<>();
   final Map<String, String> origBins = new LinkedHashMap<>();
   sixtm.Project.State state;
   final Deque<Object[]> hist = new ArrayDeque<>();
   final Deque<Object[]> redo = new ArrayDeque<>();
   final List<String> log = new ArrayList<>();
   boolean imported;
   /** Cahier des charges rattaché au projet (envoyé avec les demandes à l'IA). */
   java.nio.file.Path refDoc;
   String importReport = "";

   private Project(String var1, Path var2, boolean var3) {
      this.fileName = var1;
      this.path = var2;
      this.isZip = var3;
   }

   static sixtm.Project load(Path var0) throws IOException {
      return load(Files.readAllBytes(var0), var0.getFileName().toString(), var0);
   }

   static sixtm.Project load(byte[] var0, String var1, Path var2) throws IOException {
      boolean var3 = var0.length > 2 && var0[0] == 80 && var0[1] == 75;
      sixtm.Project var4 = new sixtm.Project(var1, var2, var3);
      if (var3) {
         String var5 = null;
         LinkedHashMap var6 = new LinkedHashMap();
         ZipInputStream var7 = new ZipInputStream(new ByteArrayInputStream(var0), StandardCharsets.UTF_8);

         ZipEntry var8;
         try {
            while ((var8 = var7.getNextEntry()) != null) {
               byte[] var9 = var7.readAllBytes();
               var4.entries.add(new sixtm.Project.Entry(var8.getName(), var9, var8.getTime()));
               if (var8.getName().equals("com.nomagic.magicdraw.uml_model.model")) {
                  var5 = new String(var9, StandardCharsets.UTF_8);
               } else if (var8.getName().startsWith("BINARY-")) {
                  var6.put(var8.getName(), new String(var9, StandardCharsets.UTF_8));
               }
            }
         } catch (Throwable var11) {
            try {
               var7.close();
            } catch (Throwable var10) {
               var11.addSuppressed(var10);
            }

            throw var11;
         }

         var7.close();
         if (var5 == null) {
            throw new IOException(
               "Ce fichier ne contient pas de modèle Cameo (com.nomagic.magicdraw.uml_model.model introuvable). Vérifie qu'il s'agit bien d'un projet .mdzip enregistré par Cameo ou MagicDraw."
            );
         }

         var4.origBins.putAll(var6);
         var4.state = new sixtm.Project.State(var5, var6);
      } else {
         var4.state = new sixtm.Project.State(new String(var0, StandardCharsets.UTF_8), new LinkedHashMap<>());
      }

      return var4;
   }

   boolean dirty() {
      return !this.log.isEmpty();
   }

   boolean savable() {
      return this.dirty() || this.imported;
   }

   void push(sixtm.Project.State var1, String var2) {
      this.hist.push(new Object[]{this.state, var2});
      this.redo.clear();
      this.log.add(var2);
      this.state = var1;
   }

   String undo() {
      if (this.hist.isEmpty()) {
         return null;
      } else {
         Object[] var1 = this.hist.pop();
         this.redo.push(new Object[]{this.state, var1[1]});
         this.state = (sixtm.Project.State)var1[0];
         if (!this.log.isEmpty()) {
            this.log.remove(this.log.size() - 1);
         }

         return (String)var1[1];
      }
   }

   String redo() {
      if (this.redo.isEmpty()) {
         return null;
      } else {
         Object[] var1 = this.redo.pop();
         this.hist.push(new Object[]{this.state, var1[1]});
         this.log.add((String)var1[1]);
         this.state = (sixtm.Project.State)var1[0];
         return (String)var1[1];
      }
   }

   void save(Path var1) throws IOException {
      if (this.isZip) this.state = this.state.with(fixAssocNav(this.state.text));
      if (!this.isZip) {
         throw new IOException("L'enregistrement n'est possible que pour un projet .mdzip.");
      } else {
         try (ZipOutputStream var2 = new ZipOutputStream(Files.newOutputStream(var1), StandardCharsets.UTF_8)) {
            var2.setLevel(6);
            HashSet var3 = new HashSet();

            for (sixtm.Project.Entry var5 : this.entries) {
               var3.add(var5.name);
            }

            ArrayList var14 = new ArrayList();

            for (String var6 : this.state.bins.keySet()) {
               if (!var3.contains(var6)) {
                  var14.add(var6);
               }
            }

            for (sixtm.Project.Entry var18 : this.entries) {
               byte[] var7 = var18.data;
               if (var18.name.equals("com.nomagic.magicdraw.uml_model.model")) {
                  var7 = this.state.text.getBytes(StandardCharsets.UTF_8);
               } else if (!var14.isEmpty() && var18.name.equals("Binaries.properties")) {
                  String var20 = new String(var7, StandardCharsets.ISO_8859_1);
                  Matcher var23 = Pattern.compile("(?m)^com\\.nomagic\\.magicdraw\\.uml_model\\.model=(.*)$").matcher(var20);
                  if (var23.find()) {
                     String var24 = var23.group(1).trim();
                     String var11 = var24 + (var24.isEmpty() ? "" : ",") + String.join(",", var14);
                     var20 = var20.substring(0, var23.start(1)) + var11 + var20.substring(var23.end(1));
                  } else {
                     var20 = var20.replaceAll("\n+$", "") + "\ncom.nomagic.magicdraw.uml_model.model=" + String.join(",", var14) + "\n";
                  }

                  var7 = var20.getBytes(StandardCharsets.ISO_8859_1);
               } else if (!var14.isEmpty() && var18.name.equals("Records.properties")) {
                  StringBuilder var8 = new StringBuilder(new String(var7, StandardCharsets.ISO_8859_1).replaceAll("\n+$", "")).append('\n');

                  for (String var10 : (Iterable<String>)(Iterable)(var14)) {
                     var8.append(var10).append('=').append(var10).append('\n');
                  }

                  var7 = var8.toString().getBytes(StandardCharsets.ISO_8859_1);
               } else if (this.state.bins.containsKey(var18.name) && !Objects.equals(this.state.bins.get(var18.name), this.origBins.get(var18.name))) {
                  var7 = this.state.bins.get(var18.name).getBytes(StandardCharsets.UTF_8);
               }

               ZipEntry var22 = new ZipEntry(var18.name);
               if (var18.time > 0L) {
                  var22.setTime(var18.time);
               }

               var2.putNextEntry(var22);
               var2.write(var7);
               var2.closeEntry();
            }

            for (String var19 : (Iterable<String>)(Iterable)(var14)) {
               var2.putNextEntry(new ZipEntry(var19));
               var2.write(this.state.bins.get(var19).getBytes(StandardCharsets.UTF_8));
               var2.closeEntry();
            }
         }
      }
   }

   static final class Entry {
      final String name;
      final byte[] data;
      final long time;

      Entry(String var1, byte[] var2, long var3) {
         this.name = var1;
         this.data = var2;
         this.time = var3;
      }
   }

   static final class State {
      final String text;
      final Map<String, String> bins;

      State(String var1, Map<String, String> var2) {
         this.text = var1;
         this.bins = var2;
      }

      sixtm.Project.State with(String var1) {
         return new sixtm.Project.State(var1, this.bins);
      }

      sixtm.Project.State withBin(String var1, String var2) {
         LinkedHashMap var3 = new LinkedHashMap<>(this.bins);
         var3.put(var1, var2);
         return new sixtm.Project.State(this.text, var3);
      }
   }

   private static final Pattern ASSOC = Pattern.compile("(<packagedElement xmi:type=['\"]uml:Association['\"][^>]*[^/]>)(.*?)(</packagedElement>)", Pattern.DOTALL);
   private static final Pattern OWNED_END = Pattern.compile("<ownedEnd\\b[^>]*?xmi:id=['\"]([^'\"]+)['\"]");

   /** Association simple dont les deux bouts appartiennent à l'association : Cameo les marque « non navigables » (×)
    *  si navigableOwnedEnd manque. On les déclare navigables, comme Cameo le fait pour une association tracée à la main. */
   static String fixAssocNav(String t) {
      Matcher m = ASSOC.matcher(t);
      StringBuilder out = new StringBuilder();
      int last = 0;
      while (m.find()) {
         String body = m.group(2);
         if (body.contains("navigableOwnedEnd")) continue;
         List<String> ids = new ArrayList<>();
         Matcher oe = OWNED_END.matcher(body);
         while (oe.find()) ids.add(oe.group(1));
         if (ids.size() != 2) continue;
         int lm = body.lastIndexOf("<memberEnd");
         if (lm < 0) continue;
         int ins = body.indexOf('>', lm) + 1;
         int ls = body.lastIndexOf('\n', lm);
         String ind = ls >= 0 ? body.substring(ls + 1, lm) : "\t";
         String add = "\n" + ind + "<navigableOwnedEnd xmi:idref='" + ids.get(0) + "'/>\n" + ind + "<navigableOwnedEnd xmi:idref='" + ids.get(1) + "'/>";
         out.append(t, last, m.start(2)).append(body, 0, ins).append(add).append(body.substring(ins));
         last = m.end(2);
      }
      if (last == 0) return t;
      return out.append(t.substring(last)).toString();
   }
}
