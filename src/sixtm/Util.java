package sixtm;

import java.awt.Color;
import java.awt.FontMetrics;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Util {
   static final Comparator<String> NAT = Comparator.comparing(sixtm.Util::natKey);

   private Util() {
   }

   static String natKey(String var0) {
      if (var0 == null) {
         return "";
      } else {
         Matcher var1 = Pattern.compile("\\d+").matcher(var0);
         StringBuilder var2 = new StringBuilder();

         while (var1.find()) {
            String var3 = var1.group();
            StringBuilder var4 = new StringBuilder();

            for (int var5 = var3.length(); var5 < 6; var5++) {
               var4.append('0');
            }

            var1.appendReplacement(var2, Matcher.quoteReplacement(var4 + var3));
         }

         var1.appendTail(var2);
         return var2.toString().toLowerCase(Locale.ROOT);
      }
   }

   static String shortType(String var0) {
      if (var0 == null) {
         return "";
      } else {
         return var0.startsWith("uml:") ? var0.substring(4) : var0;
      }
   }

   static String stripHtml(String var0) {
      if (var0 == null) {
         return "";
      } else if (var0.indexOf(60) < 0 && var0.indexOf(38) < 0) {
         return var0;
      } else {
         String var1 = var0.replaceAll("(?s)<[^>]*>", " ");
         var1 = var1.replace("&nbsp;", " ")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&amp;", "&");
         return var1.replaceAll("\\s+", " ").trim();
      }
   }

   static String xesc(String var0) {
      return var0 == null
         ? ""
         : var0.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("'", "&#39;")
            .replace("\"", "&quot;")
            .replace("\r\n", "&#10;")
            .replace("\n", "&#10;");
   }

   static String reEsc(String var0) {
      return Pattern.quote(var0);
   }

   static List<String> wrap(String var0, double var1, FontMetrics var3) {
      ArrayList var4 = new ArrayList();
      if (var0 == null) {
         return var4;
      } else {
         for (String var8 : var0.split("\n", -1)) {
            String var9 = "";

            for (String var13 : var8.split("\\s+")) {
               if (!var13.isEmpty()) {
                  String var14 = var9.isEmpty() ? var13 : var9 + " " + var13;
                  if (!((double)var3.stringWidth(var14) <= var1) && !var9.isEmpty()) {
                     var4.add(var9);
                     var9 = var13;
                  } else {
                     var9 = var14;
                  }
               }
            }

            var4.add(var9);
         }

         return var4;
      }
   }

   static Color hex(String var0) {
      return Color.decode(var0);
   }

   static String truncate(String var0, int var1) {
      return var0 == null ? "" : (var0.length() > var1 ? var0.substring(0, var1) + "…" : var0);
   }
}
