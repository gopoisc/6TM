package sixtm;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.ToDoubleFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Ai {
   static Map<String, Object> analyse(sixtm.Ai.Provider var0, String var1, Path var2, String var3, sixtm.Gemini.Progress var4) throws Exception {
      return switch (var0) {
         case GEMINI -> sixtm.Gemini.analyse(var1, var2, var3, var4);
         case CLAUDE -> claude(var1, var2, var3, var4);
         case OPENAI -> openai(var1, var2, var3, var4);
      };
   }

   static Object jsonSchema(Object var0) {
      if (var0 instanceof Map) {
         LinkedHashMap var7 = new LinkedHashMap();

         for (Entry var9 : (Iterable<Entry>)(Iterable)(((Map)var0).entrySet())) {
            if (((String)var9.getKey()).equals("type")) {
               var7.put("type", var9.getValue().toString().toLowerCase(Locale.ROOT));
            } else if (!((String)var9.getKey()).equals("properties")) {
               var7.put((String)var9.getKey(), jsonSchema(var9.getValue()));
            } else {
               LinkedHashMap var4 = new LinkedHashMap();

               for (Entry var6 : (Iterable<Entry>)(Iterable)(((Map)var9.getValue()).entrySet())) {
                  var4.put((String)var6.getKey(), jsonSchema(var6.getValue()));
               }

               var7.put("properties", var4);
            }
         }

         return var7;
      } else if (!(var0 instanceof List)) {
         return var0;
      } else {
         ArrayList var1 = new ArrayList();

         for (Object var3 : (List)var0) {
            var1.add(jsonSchema(var3));
         }

         return var1;
      }
   }

   static String http(String var0, String var1, Map<String, String> var2, String var3, int[] var4) throws IOException {
      HttpURLConnection var5 = (HttpURLConnection)new URL(var1).openConnection();
      var5.setRequestMethod(var0);
      var5.setConnectTimeout(20000);
      var5.setReadTimeout(var3 == null ? '\uea60' : 600000);

      for (Entry var7 : var2.entrySet()) {
         var5.setRequestProperty((String)var7.getKey(), (String)var7.getValue());
      }

      if (var3 != null) {
         sixtm.AiTools.count();
         var5.setDoOutput(true);
         var5.setRequestProperty("Content-Type", "application/json; charset=utf-8");

         try (OutputStream var14 = var5.getOutputStream()) {
            var14.write(var3.getBytes(StandardCharsets.UTF_8));
         }
      }

      var4[0] = var5.getResponseCode();
      InputStream var15 = var4[0] >= 400 ? var5.getErrorStream() : var5.getInputStream();
      if (var15 == null) {
         return "";
      } else {
         InputStream var16 = var15;

         String var8;
         try {
            var8 = new String(var15.readAllBytes(), StandardCharsets.UTF_8);
         } catch (Throwable var12) {
            if (var15 != null) {
               try {
                  var16.close();
               } catch (Throwable var10) {
                  var12.addSuppressed(var10);
               }
            }

            throw var12;
         }

         if (var15 != null) {
            var15.close();
         }

         return var8;
      }
   }

   static String errMsg(String var0) {
      Map var1 = sixtm.Json.map(sixtm.Gemini.safeParse(var0), "error");
      String var2 = sixtm.Json.str(var1, "message");
      return var2.isEmpty() ? var0.substring(0, Math.min(300, var0.length())) : var2;
   }

   static List<String> listModels(String var0, Map<String, String> var1, ToDoubleFunction<String> var2) {
      ArrayList<String> var3 = new ArrayList();

      try {
         int[] var4 = new int[1];
         String var5 = http("GET", var0, var1, null, var4);
         if (var4[0] == 200) {
            for (Object var7 : sixtm.Json.list(sixtm.Gemini.safeParse(var5), "data")) {
               String var8 = sixtm.Json.str(var7, "id");
               if (!var8.isEmpty() && var2.applyAsDouble(var8) > -1.0E8) {
                  var3.add(var8);
               }
            }
         }
      } catch (Exception var9) {
      }

      var3.sort((var1x, var2x) -> Double.compare(var2.applyAsDouble(var2x), var2.applyAsDouble(var1x)));
      return var3;
   }

   static double version(String var0) {
      Matcher var1 = Pattern.compile("(\\d+)(?:[.-](\\d))?(?![\\d])").matcher(var0);
      double var2 = 0.0;

      while (var1.find()) {
         if (var1.group(1).length() <= 2) {
            double var4 = (double)Integer.parseInt(var1.group(1)) + (var1.group(2) != null ? (double)Integer.parseInt(var1.group(2)) / 10.0 : 0.0);
            var2 = Math.max(var2, var4);
         }
      }

      return var2;
   }

   static double claudeScore(String var0) {
      String var1 = var0.toLowerCase(Locale.ROOT);
      if (!var1.startsWith("claude")) {
         return -1.0E9;
      } else {
         double var2 = version(var1) * 10.0;
         if (var1.contains("sonnet")) {
            var2 += 100.0;
         } else if (var1.contains("opus")) {
            var2 += 80.0;
         } else if (var1.contains("haiku")) {
            var2 += 40.0;
         }

         if (var1.matches(".*\\d{8}$")) {
            var2--;
         }

         return var2;
      }
   }

   static Map<String, Object> claude(String var0, Path var1, String var2, sixtm.Gemini.Progress var3) throws Exception {
      String[] var4 = sixtm.Gemini.readDocument(var1);
      LinkedHashMap var5 = new LinkedHashMap();
      var5.put("x-api-key", var0.strip());
      var5.put("anthropic-version", "2023-06-01");
      var3.step("Recherche des modèles Claude disponibles…");
      ArrayList var6 = new ArrayList<>(listModels("https://api.anthropic.com/v1/models?limit=100", var5, sixtm.Ai::claudeScore));

      for (String var10 : new String[]{"claude-sonnet-5-5", "claude-opus-5-5", "claude-sonnet-4-5"}) {
         if (!var6.contains(var10)) {
            var6.add(var10);
         }
      }

      ArrayList var23 = new ArrayList();
      if (var4[0].equals("text")) {
         var23.add(sixtm.Gemini.o("type", "text", "text", "CAHIER DES CHARGES :\n\n" + var4[1]));
      } else {
         var23.add(sixtm.Gemini.o("type", "document", "source", sixtm.Gemini.o("type", "base64", "media_type", var4[0], "data", var4[1])));
      }

      var23.add(sixtm.Gemini.o("type", "text", "text", sixtm.Gemini.prompt(var2) + "\nRenvoie le résultat en appelant l'outil enregistrer_modele."));
      Map var24 = sixtm.Gemini.o(
         "name", "enregistrer_modele", "description", "Enregistre la description complète du modèle SysML.", "input_schema", jsonSchema(sixtm.Gemini.schema())
      );
      IOException var25 = null;
      ArrayList var26 = new ArrayList();

      for (String var12 : (Iterable<String>)(Iterable)(var6.subList(0, Math.min(4, var6.size())))) {
         var3.step("Analyse du cahier des charges par Claude (" + var12 + ")…");
         String var13 = sixtm.Json.write(
            sixtm.Gemini.o(
               "model",
               var12,
               "max_tokens",
               32000,
               "tools",
               List.of(var24),
               "tool_choice",
               sixtm.Gemini.o("type", "tool", "name", "enregistrer_modele"),
               "messages",
               List.of(sixtm.Gemini.o("role", "user", "content", var23))
            )
         );
         int[] var14 = new int[1];

         String var15;
         try {
            var15 = http("POST", "https://api.anthropic.com/v1/messages", var5, var13, var14);
         } catch (IOException var22) {
            throw new IOException("Impossible de joindre Claude. Vérifie la connexion internet.\n(" + var22.getMessage() + ")");
         }

         if (var14[0] != 200) {
            String var27 = errMsg(var15);
            if (var14[0] == 401) {
               throw new IOException("Clé Claude refusée : vérifie-la (Outils > Paramètres de l'IA).\n" + var27);
            }

            if (var14[0] == 400 && var27.toLowerCase().contains("credit")) {
               throw new IOException("Crédit Anthropic insuffisant : ajoute du crédit sur console.anthropic.com.\n" + var27);
            }

            if (var14[0] == 429) {
               var25 = new IOException("Limite de requêtes Claude atteinte (429). Réessaie dans une minute.\n" + var27);
            } else {
               var25 = new IOException("Claude (" + var12 + ") : erreur " + var14[0] + " — " + var27);
            }

            var26.add(var12 + " : " + var14[0]);
         } else {
            Object var16 = sixtm.Json.parse(var15);

            for (Object var18 : sixtm.Json.list(var16, "content")) {
               if ("tool_use".equals(sixtm.Json.str(var18, "type"))) {
                  Map var19 = sixtm.Json.map(var18, "input");
                  if (!var19.isEmpty()) {
                     return var19;
                  }
               }

               if ("text".equals(sixtm.Json.str(var18, "type"))) {
                  try {
                     Object var28 = sixtm.Json.parseLoose(sixtm.Json.str(var18, "text"));
                     if (var28 instanceof Map) {
                        return (Map<String, Object>)var28;
                     }
                  } catch (Exception var21) {
                  }
               }
            }

            var25 = new IOException("Claude n'a pas renvoyé de modèle (" + sixtm.Json.str(var16, "stop_reason") + ").");
         }
      }

      throw var25 != null
         ? new IOException(var25.getMessage() + (var26.isEmpty() ? "" : "\n\nModèles essayés : " + String.join(", ", var26)))
         : new IOException("Claude n'a pas répondu.");
   }

   static double openaiScore(String var0) {
      String var1 = var0.toLowerCase(Locale.ROOT);
      if (var1.startsWith("gpt-") && !var1.matches(".*(audio|realtime|image|tts|transcribe|search|codex|embedding|instruct|oss|chat-latest|nano).*")) {
         double var2 = version(var1) * 10.0;
         if (var1.contains("mini")) {
            var2 -= 15.0;
         }

         if (var1.contains("pro")) {
            var2 -= 30.0;
         }

         if (var1.matches(".*\\d{4}-\\d{2}-\\d{2}$")) {
            var2--;
         }

         if (var1.contains("preview")) {
            var2 -= 10.0;
         }

         return var2;
      } else {
         return -1.0E9;
      }
   }

   static Map<String, Object> openai(String var0, Path var1, String var2, sixtm.Gemini.Progress var3) throws Exception {
      String[] var4 = sixtm.Gemini.readDocument(var1);
      LinkedHashMap var5 = new LinkedHashMap();
      var5.put("Authorization", "Bearer " + var0.strip());
      var3.step("Recherche des modèles OpenAI disponibles…");
      ArrayList var6 = new ArrayList<>(listModels("https://api.openai.com/v1/models", var5, sixtm.Ai::openaiScore));

      for (String var10 : new String[]{"gpt-5.1", "gpt-5", "gpt-4.1"}) {
         if (!var6.contains(var10)) {
            var6.add(var10);
         }
      }

      ArrayList var27 = new ArrayList();
      var27.add(sixtm.Gemini.o("type", "text", "text", sixtm.Gemini.prompt(var2)));
      if (var4[0].equals("text")) {
         var27.add(sixtm.Gemini.o("type", "text", "text", "CAHIER DES CHARGES :\n\n" + var4[1]));
      } else {
         var27.add(
            sixtm.Gemini.o(
               "type", "file", "file", sixtm.Gemini.o("filename", var1.getFileName().toString(), "file_data", "data:" + var4[0] + ";base64," + var4[1])
            )
         );
      }

      IOException var28 = null;
      ArrayList var29 = new ArrayList();

      for (String var11 : (Iterable<String>)(Iterable)(var6.subList(0, Math.min(4, var6.size())))) {
         for (boolean var15 : new boolean[]{true, false}) {
            var3.step("Analyse du cahier des charges par ChatGPT (" + var11 + ")…");
            Map var16 = var15
               ? sixtm.Gemini.o(
                  "type", "json_schema", "json_schema", sixtm.Gemini.o("name", "modele_sysml", "strict", false, "schema", jsonSchema(sixtm.Gemini.schema()))
               )
               : sixtm.Gemini.o("type", "json_object");
            String var17 = sixtm.Json.write(
               sixtm.Gemini.o(
                  "model",
                  var11,
                  "response_format",
                  var16,
                  "messages",
                  List.of(
                     sixtm.Gemini.o("role", "system", "content", "Tu réponds uniquement par un objet JSON."), sixtm.Gemini.o("role", "user", "content", var27)
                  )
               )
            );
            int[] var18 = new int[1];

            String var19;
            try {
               var19 = http("POST", "https://api.openai.com/v1/chat/completions", var5, var17, var18);
            } catch (IOException var26) {
               throw new IOException("Impossible de joindre OpenAI. Vérifie la connexion internet.\n(" + var26.getMessage() + ")");
            }

            if (var18[0] == 200) {
               Object var31 = sixtm.Json.parse(var19);

               for (Object var22 : sixtm.Json.list(var31, "choices")) {
                  try {
                     Object var23 = sixtm.Json.parseLoose(sixtm.Json.str(sixtm.Json.map(var22, "message"), "content"));
                     if (var23 instanceof Map) {
                        return (Map<String, Object>)var23;
                     }
                  } catch (Exception var25) {
                  }
               }

               var28 = new IOException("ChatGPT n'a pas renvoyé de modèle lisible.");
               break;
            }

            String var20 = errMsg(var19);
            if (var18[0] == 401) {
               throw new IOException("Clé OpenAI refusée : vérifie-la (Outils > Paramètres de l'IA).\n" + var20);
            }

            if (var18[0] == 429 && var20.toLowerCase().contains("quota")) {
               throw new IOException("Crédit OpenAI insuffisant : ajoute du crédit sur platform.openai.com (l'abonnement ChatGPT ne compte pas).\n" + var20);
            }

            var28 = new IOException("ChatGPT (" + var11 + ") : erreur " + var18[0] + " — " + var20);
            if (var18[0] != 400 || !var15 || !var20.contains("response_format") && !var20.contains("schema")) {
               var29.add(var11 + " : " + var18[0]);
               break;
            }
         }
      }

      throw var28 != null
         ? new IOException(var28.getMessage() + (var29.isEmpty() ? "" : "\n\nModèles essayés : " + String.join(", ", var29)))
         : new IOException("ChatGPT n'a pas répondu.");
   }

   static enum Provider {
      GEMINI(
         "Gemini (Google)",
         "gratuit",
         "aistudio.google.com/apikey",
         "AQ.",
         "https://aistudio.google.com/apikey",
         "aistudio.google.com → connecte-toi avec un compte Google → <b>Get API key</b> → <b>Create API key</b>."
      ),
      CLAUDE(
         "Claude (Anthropic)",
         "payant",
         "console.anthropic.com",
         "sk-ant-",
         "https://console.anthropic.com/settings/keys",
         "console.anthropic.com → crée un compte, ajoute du crédit (quelques euros suffisent) → <b>API Keys</b> → <b>Create Key</b>."
      ),
      OPENAI(
         "ChatGPT (OpenAI)",
         "payant",
         "platform.openai.com",
         "sk-",
         "https://platform.openai.com/api-keys",
         "platform.openai.com → crée un compte, ajoute du crédit → <b>API keys</b> → <b>Create new secret key</b>.<br>Attention : l'abonnement ChatGPT Plus ne donne pas accès à l'API."
      );

      final String label;
      final String price;
      final String site;
      final String prefix;
      final String url;
      final String help;

      private Provider(String nullxx, String nullxxx, String nullxxxx, String nullxxxxx, String nullxxxxxx, String nullxxxxxxx) {
         this.label = nullxx;
         this.price = nullxxx;
         this.site = nullxxxx;
         this.prefix = nullxxxxx;
         this.url = nullxxxxxx;
         this.help = nullxxxxxxx;
      }

      String pref() {
         return this == GEMINI ? "geminiKey" : (this == CLAUDE ? "claudeKey" : "openaiKey");
      }

      @Override
      public String toString() {
         return this.label + " — " + this.price;
      }
   }
}
