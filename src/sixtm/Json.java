package sixtm;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

final class Json {
   private final String s;
   private int i;

   private Json(String var1) {
      this.s = var1;
   }

   static Object parse(String var0) {
      sixtm.Json var1 = new sixtm.Json(var0);
      var1.ws();
      Object var2 = var1.value();
      var1.ws();
      if (var1.i < var1.s.length()) {
         throw new IllegalArgumentException("JSON : texte en trop à la position " + var1.i);
      } else {
         return var2;
      }
   }

   static Object parseLoose(String var0) {
      String var1 = var0.strip();
      if (var1.startsWith("```")) {
         var1 = var1.replaceFirst("^```[a-zA-Z]*\\s*", "");
         int var2 = var1.lastIndexOf("```");
         if (var2 >= 0) {
            var1 = var1.substring(0, var2);
         }
      }

      int var4 = var1.indexOf(123);
      int var3 = var1.lastIndexOf(125);
      if (var4 >= 0 && var3 > var4) {
         var1 = var1.substring(var4, var3 + 1);
      }

      return parse(var1);
   }

   private void ws() {
      while (this.i < this.s.length() && Character.isWhitespace(this.s.charAt(this.i))) {
         this.i++;
      }
   }

   private Object value() {
      if (this.i >= this.s.length()) {
         throw new IllegalArgumentException("JSON incomplet");
      } else {
         char var1 = this.s.charAt(this.i);
         switch (var1) {
            case '"':
               return this.str();
            case '[':
               return this.arr();
            case 'f':
               this.expect("false");
               return Boolean.FALSE;
            case 'n':
               this.expect("null");
               return null;
            case 't':
               this.expect("true");
               return Boolean.TRUE;
            case '{':
               return this.obj();
            default:
               return this.num();
         }
      }
   }

   private void expect(String var1) {
      if (!this.s.startsWith(var1, this.i)) {
         throw new IllegalArgumentException("JSON : « " + var1 + " » attendu à la position " + this.i);
      } else {
         this.i = this.i + var1.length();
      }
   }

   private Map<String, Object> obj() {
      LinkedHashMap var1 = new LinkedHashMap();
      this.i++;
      this.ws();
      if (this.i < this.s.length() && this.s.charAt(this.i) == '}') {
         this.i++;
         return var1;
      } else {
         do {
            this.ws();
            String var2 = this.str();
            this.ws();
            if (this.s.charAt(this.i) != ':') {
               throw new IllegalArgumentException("JSON : « : » attendu à la position " + this.i);
            }

            this.i++;
            this.ws();
            var1.put(var2, this.value());
            this.ws();
            char var3 = this.s.charAt(this.i++);
            if (var3 == '}') {
               return var1;
            }

            if (var3 != ',') {
               throw new IllegalArgumentException("JSON : « , » ou « } » attendu à la position " + (this.i - 1));
            }

            this.ws();
         } while (this.s.charAt(this.i) != '}');

         this.i++;
         return var1;
      }
   }

   private List<Object> arr() {
      ArrayList var1 = new ArrayList();
      this.i++;
      this.ws();
      if (this.i < this.s.length() && this.s.charAt(this.i) == ']') {
         this.i++;
         return var1;
      } else {
         do {
            this.ws();
            var1.add(this.value());
            this.ws();
            char var2 = this.s.charAt(this.i++);
            if (var2 == ']') {
               return var1;
            }

            if (var2 != ',') {
               throw new IllegalArgumentException("JSON : « , » ou « ] » attendu à la position " + (this.i - 1));
            }

            this.ws();
         } while (this.s.charAt(this.i) != ']');

         this.i++;
         return var1;
      }
   }

   private String str() {
      if (this.s.charAt(this.i) != '"') {
         throw new IllegalArgumentException("JSON : chaîne attendue à la position " + this.i);
      } else {
         this.i++;
         StringBuilder var1 = new StringBuilder();

         while (true) {
            char var2 = this.s.charAt(this.i++);
            if (var2 == '"') {
               return var1.toString();
            }

            if (var2 != '\\') {
               var1.append(var2);
            } else {
               char var3 = this.s.charAt(this.i++);
               switch (var3) {
                  case 'b':
                     var1.append('\b');
                     break;
                  case 'c':
                  case 'd':
                  case 'e':
                  case 'g':
                  case 'h':
                  case 'i':
                  case 'j':
                  case 'k':
                  case 'l':
                  case 'm':
                  case 'o':
                  case 'p':
                  case 'q':
                  case 's':
                  default:
                     var1.append(var3);
                     break;
                  case 'f':
                     var1.append('\f');
                     break;
                  case 'n':
                     var1.append('\n');
                     break;
                  case 'r':
                     var1.append('\r');
                     break;
                  case 't':
                     var1.append('\t');
                     break;
                  case 'u':
                     var1.append((char)Integer.parseInt(this.s.substring(this.i, this.i + 4), 16));
                     this.i += 4;
               }
            }
         }
      }
   }

   private Double num() {
      int var1 = this.i;

      while (this.i < this.s.length() && "+-0123456789.eE".indexOf(this.s.charAt(this.i)) >= 0) {
         this.i++;
      }

      if (var1 == this.i) {
         throw new IllegalArgumentException("JSON : valeur inattendue à la position " + this.i);
      } else {
         return Double.parseDouble(this.s.substring(var1, this.i));
      }
   }

   static String write(Object var0) {
      StringBuilder var1 = new StringBuilder();
      w(var1, var0);
      return var1.toString();
   }

   private static void w(StringBuilder var0, Object var1) {
      if (var1 == null) {
         var0.append("null");
      } else if (var1 instanceof String) {
         q(var0, (String)var1);
      } else if (!(var1 instanceof Number) && !(var1 instanceof Boolean)) {
         if (var1 instanceof Map) {
            var0.append('{');
            boolean var2 = true;

            for (Entry var4 : (Iterable<Entry>)(Iterable)(((Map)var1).entrySet())) {
               if (!var2) {
                  var0.append(',');
               }

               var2 = false;
               q(var0, (String)var4.getKey());
               var0.append(':');
               w(var0, var4.getValue());
            }

            var0.append('}');
         } else if (var1 instanceof Collection) {
            var0.append('[');
            boolean var5 = true;

            for (Object var7 : (Collection)var1) {
               if (!var5) {
                  var0.append(',');
               }

               var5 = false;
               w(var0, var7);
            }

            var0.append(']');
         } else {
            q(var0, var1.toString());
         }
      } else if (var1 instanceof Double && (Double)var1 == Math.rint((Double)var1) && !((Double)var1).isInfinite()) {
         var0.append(((Double)var1).longValue());
      } else {
         var0.append(var1);
      }
   }

   private static void q(StringBuilder var0, String var1) {
      var0.append('"');

      for (char var5 : var1.toCharArray()) {
         switch (var5) {
            case '\t':
               var0.append("\\t");
               break;
            case '\n':
               var0.append("\\n");
               break;
            case '\r':
               var0.append("\\r");
               break;
            case '"':
               var0.append("\\\"");
               break;
            case '\\':
               var0.append("\\\\");
               break;
            default:
               if (var5 < ' ') {
                  var0.append(String.format("\\u%04x", Integer.valueOf(var5)));
               } else {
                  var0.append(var5);
               }
         }
      }

      var0.append('"');
   }

   static Map<String, Object> map(Object var0, String var1) {
      Object var2 = var0 instanceof Map ? ((Map)var0).get(var1) : null;
      return (Map<String, Object>)(var2 instanceof Map ? (Map)var2 : new LinkedHashMap<>());
   }

   static List<Object> list(Object var0, String var1) {
      Object var2 = var0 instanceof Map ? ((Map)var0).get(var1) : null;
      return (List<Object>)(var2 instanceof List ? (List)var2 : new ArrayList<>());
   }

   static String str(Object var0, String var1) {
      Object var2 = var0 instanceof Map ? ((Map)var0).get(var1) : null;
      return var2 == null
         ? ""
         : (var2 instanceof Double && (Double)var2 == Math.rint((Double)var2) ? String.valueOf(((Double)var2).longValue()) : var2.toString()).strip();
   }

   static List<String> strs(Object var0, String var1) {
      ArrayList var2 = new ArrayList();

      for (Object var4 : list(var0, var1)) {
         if (var4 != null && !var4.toString().isBlank()) {
            var2.add(var4.toString().strip());
         }
      }

      return var2;
   }
}
