package sixtm;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class Gemini {
   static final String[] MODELS = new String[]{"gemini-flash-latest", "gemini-2.5-flash", "gemini-flash-lite-latest", "gemini-2.5-flash-lite"};
   static final String API = "https://generativelanguage.googleapis.com/v1beta/";

   static List<String> models(String var0) {
      ArrayList<String[]> var1 = new ArrayList();

      try {
         String var2 = "";

         for (int var3 = 0; var3 < 5; var3++) {
            int[] var4 = new int[1];
            String var5 = get(
               "https://generativelanguage.googleapis.com/v1beta/models?pageSize=200"
                  + (var2.isEmpty() ? "" : "&pageToken=" + URLEncoder.encode(var2, StandardCharsets.UTF_8)),
               var0,
               var4
            );
            if (var4[0] == 401) {
               var5 = get(
                  "https://generativelanguage.googleapis.com/v1beta/models?pageSize=200&key="
                     + URLEncoder.encode(var0, StandardCharsets.UTF_8)
                     + (var2.isEmpty() ? "" : "&pageToken=" + URLEncoder.encode(var2, StandardCharsets.UTF_8)),
                  null,
                  var4
               );
            }

            if (var4[0] != 200) {
               break;
            }

            Object var6 = sixtm.Json.parse(var5);

            for (Object var8 : sixtm.Json.list(var6, "models")) {
               String var9 = sixtm.Json.str(var8, "name").replaceFirst("^models/", "");
               if (sixtm.Json.strs(var8, "supportedGenerationMethods").contains("generateContent")) {
                  String var10 = var9.toLowerCase(Locale.ROOT);
                  if (var10.startsWith("gemini") && !var10.matches(".*(image|tts|audio|live|embedding|vision|thinking-exp|robotics|computer|native).*")) {
                     double var11 = score(var10);
                     var1.add(new String[]{var9, String.valueOf(var11)});
                  }
               }
            }

            var2 = sixtm.Json.str(var6, "nextPageToken");
            if (var2.isEmpty()) {
               break;
            }
         }
      } catch (Exception var13) {
      }

      var1.sort((var0x, var1x) -> Double.compare(Double.parseDouble(var1x[1]), Double.parseDouble(var0x[1])));
      if (preferLite) {
         // petites demandes : Flash-Lite d'abord (quota gratuit bien plus large), les autres en secours
         var1.sort((x, y) -> Boolean.compare(!x[0].toLowerCase(Locale.ROOT).contains("flash-lite"), !y[0].toLowerCase(Locale.ROOT).contains("flash-lite")));
      }
      ArrayList var14 = new ArrayList();

      for (String[] var17 : (Iterable<String[]>)(Iterable)(var1)) {
         if (var14.size() < 6) {
            var14.add(var17[0]);
         }
      }

      for (String var20 : MODELS) {
         if (!var14.contains(var20)) {
            var14.add(var20);
         }
      }
      if (preferLite) {
         ((List<String>)var14).sort((x, y) -> Boolean.compare(!x.contains("lite"), !y.contains("lite")));
      }

      return var14;
   }

   static double score(String var0) {
      double var1 = 0.0;
      Matcher var3 = Pattern.compile("gemini-(\\d+(?:\\.\\d+)?)").matcher(var0);
      if (var3.find()) {
         var1 += Double.parseDouble(var3.group(1)) * 10.0;
      }

      if (var0.contains("flash")) {
         var1 += 100.0;
      } else if (var0.contains("pro")) {
         var1 += 40.0;
      }

      if (var0.contains("lite")) {
         var1 -= 60.0;
      }

      if (var0.contains("preview") || var0.contains("exp")) {
         var1 -= 25.0;
      }

      if (var0.contains("latest")) {
         var1 += 5.0;
      }

      if (var0.matches(".*-\\d{3}$") || var0.matches(".*-\\d{2}-\\d{2,4}$")) {
         var1 -= 3.0;
      }

      return var1;
   }

   static String get(String var0, String var1, int[] var2) throws IOException {
      HttpURLConnection var3 = (HttpURLConnection)new URL(var0).openConnection();
      var3.setConnectTimeout(20000);
      var3.setReadTimeout(60000);
      if (var1 != null) {
         var3.setRequestProperty("x-goog-api-key", var1.strip());
      }

      var2[0] = var3.getResponseCode();
      InputStream var4 = var2[0] >= 400 ? var3.getErrorStream() : var3.getInputStream();
      if (var4 == null) {
         return "";
      } else {
         InputStream var5 = var4;

         String var6;
         try {
            var6 = new String(var4.readAllBytes(), StandardCharsets.UTF_8);
         } catch (Throwable var9) {
            if (var4 != null) {
               try {
                  var5.close();
               } catch (Throwable var8) {
                  var9.addSuppressed(var8);
               }
            }

            throw var9;
         }

         if (var4 != null) {
            var4.close();
         }

         return var6;
      }
   }

   /** Modèle existant (JSON) quand on « améliore » un projet ; null pour une génération à partir d'un cahier des charges. */
   static volatile String existing;
   /** Requête particulière (vérification…) : consigne et schéma de réponse remplaçant ceux de la génération. */
   static volatile String customPrompt;
   /** Petites demandes (clic droit, « Demander à l'IA ») : privilégier Flash-Lite. */
   static volatile boolean preferLite;
   static volatile Map<String, Object> customSchema;

   static String[] readDocument(Path var0) throws IOException {
      if (var0 == null) {
         return new String[]{"text", customPrompt != null ? "(Pas de cahier des charges joint.)" : "(Aucun cahier des charges fourni : complète le modèle à partir de ce qu'il contient déjà et des bonnes pratiques SysML.)"};
      }
      String var1 = var0.getFileName().toString().toLowerCase(Locale.ROOT);
      byte[] var2 = Files.readAllBytes(var0);
      if (var1.endsWith(".pdf")) {
         if (var2.length > 19000000) {
            throw new IOException("Le PDF dépasse 19 Mo : réduis-le ou exporte-le en .docx.");
         } else {
            return new String[]{"application/pdf", Base64.getEncoder().encodeToString(var2)};
         }
      } else {
         String var3;
         if (var1.endsWith(".docx") || var1.endsWith(".docm")) {
            var3 = officeText(var2, "word/document.xml", "w:p", "w:tab");
         } else if (var1.endsWith(".odt")) {
            var3 = officeText(var2, "content.xml", "text:p", "text:tab");
         } else if (var1.endsWith(".pptx")) {
            var3 = pptxText(var2);
         } else {
            var3 = new String(var2, StandardCharsets.UTF_8);
         }

         var3 = var3.replace("\r", "").replaceAll("[ \t]+\n", "\n").replaceAll("\n{3,}", "\n\n").strip();
         if (var3.length() < 40) {
            throw new IOException("Je n'ai pas trouvé de texte dans ce document.");
         } else {
            if (var3.length() > 400000) {
               var3 = var3.substring(0, 400000);
            }

            return new String[]{"text", var3};
         }
      }
   }

   static String officeText(byte[] var0, String var1, String var2, String var3) throws IOException {
      String var4 = null;
      ZipInputStream var5 = new ZipInputStream(new ByteArrayInputStream(var0));

      ZipEntry var6;
      try {
         while ((var6 = var5.getNextEntry()) != null) {
            if (var6.getName().equals(var1)) {
               var4 = new String(var5.readAllBytes(), StandardCharsets.UTF_8);
               break;
            }
         }
      } catch (Throwable var9) {
         try {
            var5.close();
         } catch (Throwable var8) {
            var9.addSuppressed(var8);
         }

         throw var9;
      }

      var5.close();
      if (var4 == null) {
         throw new IOException("Document illisible (" + var1 + " absent).");
      } else {
         return xmlText(var4, var2, var3);
      }
   }

   static String pptxText(byte[] var0) throws IOException {
      TreeMap var1 = new TreeMap();

      ZipEntry var3;
      try (ZipInputStream var2 = new ZipInputStream(new ByteArrayInputStream(var0))) {
         while ((var3 = var2.getNextEntry()) != null) {
            Matcher var4 = Pattern.compile("ppt/slides/slide(\\d+)\\.xml").matcher(var3.getName());
            if (var4.matches()) {
               var1.put(Integer.parseInt(var4.group(1)), xmlText(new String(var2.readAllBytes(), StandardCharsets.UTF_8), "a:p", "a:tab"));
            }
         }
      }

      return String.join("\n\n", var1.values());
   }

   static String xmlText(String var0, String var1, String var2) {
      String var3 = var0.replaceAll("(?s)<w:instrText[^>]*>.*?</w:instrText>", "")
         .replaceAll("</" + var1 + ">", "\n")
         .replaceAll("<" + var2 + "/>", "\t")
         .replaceAll("<w:br/>|<text:line-break/>", "\n")
         .replaceAll("<[^>]+>", "");
      return var3.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&#39;", "'").replace("&amp;", "&");
   }

   static String prompt(String var0) {
      String cp = customPrompt;
      if (cp != null) {
         return cp + (var0 != null && !var0.isBlank() ? "\nPrécisions de l'utilisateur : " + var0.strip() + "\n" : "");
      }
      String ex = existing;
      if (ex != null) {
         return "MODE AMÉLIORATION D'UN PROJET EXISTANT.\nLe projet SysML ci-dessous (JSON, même format que celui demandé) est INCOMPLET. Renvoie le modèle COMPLET au format demandé :\n- recopie à l'identique tous les éléments existants (mêmes noms exacts, mêmes identifiants d'exigences et de besoins) ; ne renomme, ne fusionne et ne supprime rien ;\n- complète les champs vides des éléments existants (phases et relation des acteurs, catégories, liens derive_de / trace_besoins, acteurs des cas d'utilisation…) ;\n- ajoute tout ce qui manque pour un projet complet : besoins et exigences manquants, cas d'utilisation, scénarios (pas pour les exigences qui ont déjà un diagramme_existant), états du système, concepts, architecture logique et fonctions ;\n- si un cahier des charges est fourni, appuie-toi dessus ; sinon reste cohérent avec le modèle existant.\n\nPROJET EXISTANT :\n" + ex + "\n\n" + basePrompt(var0);
      }
      return basePrompt(var0);
   }

   static String basePrompt(String var0) {
      return "Tu es un ingénieur système expert en SysML et en ingénierie des exigences (démarche ISO/IEC 29110, étape « Définir et analyser les exigences système »).\nOn te fournit le cahier des charges (CdC) d'un système. Analyse-le et produis la description complète du modèle SysML, en français, au format JSON demandé.\n\nRègles générales :\n- Base-toi uniquement sur le CdC. N'invente pas de valeurs chiffrées : si une valeur manque, écris « [à préciser] » dans le texte.\n- Utilise EXACTEMENT les mêmes noms partout (un acteur cité dans un cas d'utilisation ou un scénario doit exister dans parties_prenantes ou systemes_externes ; le système s'appelle toujours systeme.nom).\n- Noms courts (2 à 6 mots). Les noms d'exigences, de besoins et de cas d'utilisation commencent par un verbe à l'infinitif (« Mesurer la température »).\n- Textes des exigences : une phrase « Le <nom du système> doit … », vérifiable, une seule exigence par phrase.\n\nContenu attendu :\n1. systeme : nom court du système (ex. « Station météo ») et description en une phrase.\n2. probleme : le problème à l'origine du projet, en une ou deux phrases.\n3. phases : les phases de vie PROPRES à ce système, tirées du CdC (2 à 6) : les grandes périodes que le CdC décrit (préparation, mise en œuvre, utilisation, campagne d'essais, intervention…), avec les mots du CdC. Ne plaque pas un cycle de vie générique. N'ajoute une phase que le CdC ne décrit pas (conception, maintenance, fin de vie…) que si elle est indispensable pour placer un acteur ou une exigence, et indique alors dans sa source « déduction : … ». Pour chaque phase : nom, description et source. transitions_phases : enchaînements entre phases avec l'évènement déclencheur.\n4. parties_prenantes : personnes ou organisations concernées (utilisateurs, exploitant, mainteneur, client, organisme de normalisation…) ; systemes_externes : autres systèmes ou objets physiques en interaction (énergie, réseau, produits manipulés, autres machines…). Pour chacun : description, phases où il intervient (noms exacts des phases), et relation : verbe court décrivant son lien avec le système (« exploite », « maintient », « alimente »).\n5. besoins : besoins des parties prenantes, identifiants BS00 (finalité), BS01 (mission), BS02, BS03… (services attendus, catégorie « Service attendu »), BP01… (performance), BI01… (interface), BO01… (opérationnel), BC01… (contrainte). Texte « Le système doit … ».\n6. exigences : exigences système déduites des besoins :\n   - EF00 : exigence de finalité (catégorie « Finalité ») ; EF01 : exigence de mission (catégorie « Mission »), dérivée de EF00 ;\n   - EF01.01, EF01.02… : exigences fonctionnelles détaillant la mission (dérivées de EF01) ; EF02, EF03… : autres fonctions (dérivées de EF00) ;\n   - EP01… performance, EI01… interface, EO01… opérationnelles, EC01… contraintes, EV01… validation : chacune dérivée d'une exigence fonctionnelle (EF…) quand c'est pertinent.\n   derive_de : identifiants des exigences parentes ; trace_besoins : identifiants des besoins couverts. Couvre tous les besoins.\n7. cas_utilisation : un cas d'utilisation par exigence fonctionnelle de service (EF01.xx, EF02…) et un pour la mission EF01 qui inclut les autres (inclut). Pour chacun : nom (identique au nom de l'exigence), phase (nom exact), acteurs (noms exacts), exigence (identifiant raffiné). Les acteurs et systèmes externes sont reliés au cas d'utilisation principal (mission) ; ne les relie à un cas inclus que s'ils interviennent spécifiquement dans celui-ci (pas de répétition sur tous les cas).\n8. scenarios : pour chaque exigence fonctionnelle EF01.xx et EF02…, un scénario nominal de 3 à 8 messages ordonnés entre participants (le système et des acteurs ou systèmes externes) ; message : action courte (« Demander une mesure »).\n9. etats_systeme : états de fonctionnement du système, tirés du fonctionnement décrit dans le CdC, organisés en états composites quand c'est pertinent (un état composite regroupe des sous-états ; les noms sont propres à ce système, pas des états génériques). Pour chaque état : nom et parent (nom de l'état composite qui le contient, ou \"\" pour un état de premier niveau). Les transitions relient des états de n'importe quel niveau (un état composite peut être source, ex. « En exploitation » → « En maintenance » sur « Anomalie détectée »), avec l'évènement déclencheur. etat_initial = état de premier niveau de départ. 5 à 15 états au total. Pour les états de fonctionnement importants, indique si pertinent l'action d'entrée (entree), l'activité réalisée pendant l'état (activite, ex. « Surveiller la batterie ») et l'action de sortie (sortie) ; laisse vide sinon.\n10. concepts : 2 à 5 concepts de solution importants imposés ou suggérés par le CdC, avec leur justification.\n11. architecture : architecture logique du système, découpé en 3 à 7 sous-systèmes (composants) cohérents avec les concepts, les exigences et les constituants imposés ou cités par le CdC (nomme-les d'après leur rôle dans CE système, pas d'après une liste type). Pour chaque composant : nom, description, exigences qu'il satisfait (identifiants), et ports : points d'échange avec nom court (« p_energie »), flux échangé (« Énergie électrique », « Consigne », « Mesure de position »…) et direction (entree, sortie ou bidirectionnel). liaisons : connexions entre ports ; de et vers sont des noms exacts de composants, ou d'un système externe pour les échanges avec l'environnement (le système reçoit ou fournit alors le flux via ce composant) ; port_de et port_vers : noms exacts des ports ; flux : ce qui circule. Chaque composant doit être relié à au moins un autre composant ou système externe.\n12. fonctions : pour chaque exigence fonctionnelle de service (EF01.xx, EF02…), l'activité qui la réalise : nom (identique au nom de l'exigence), exigence (identifiant), et actions ordonnées (3 à 8) : nom (verbe à l'infinitif, « Acquérir la position »), composant (nom exact du composant qui réalise l'action), objet_sortie (optionnel : objet ou donnée transmis à l'action suivante, ex. « Position mesurée »), condition (optionnel : garde à vérifier après l'action pour passer à l'action suivante, ex. « Obstacle détecté ») et sinon (si condition : nom exact de l'action à exécuter sinon, ou « fin »). Toutes les actions doivent être allouées à un composant de l'architecture.\n\nSources : pour chaque phase, partie prenante, système externe, besoin, exigence, cas d'utilisation et composant, renseigne « source » : la courte citation EXACTE du CdC qui le justifie, copiée mot pour mot (une phrase ou un morceau de phrase, 25 mots au plus ; « … » pour couper), ou « déduction : … » en quelques mots si l'élément se déduit du CdC sans y être écrit. La source n'est PAS le texte de l'exigence que tu rédiges (« Le système doit… ») : c'est la phrase telle qu'elle est écrite dans le CdC. N'invente jamais de citation.\n"
         + (var0 != null && !var0.isBlank() ? "\nPrécisions de l'utilisateur : " + var0.strip() + "\n" : "");
   }

   static Map<String, Object> o(Object... var0) {
      LinkedHashMap var1 = new LinkedHashMap();

      for (byte var2 = 0; var2 + 1 < var0.length; var2 += 2) {
         var1.put((String)var0[var2], var0[var2 + 1]);
      }

      return var1;
   }

   static Map<String, Object> S() {
      return o("type", "STRING");
   }

   static Map<String, Object> S(String... var0) {
      return o("type", "STRING", "enum", List.of(var0));
   }

   static Map<String, Object> A(Object var0) {
      return o("type", "ARRAY", "items", var0);
   }

   static Map<String, Object> O(List<String> var0, Object... var1) {
      return o("type", "OBJECT", "properties", o(var1), "required", var0);
   }

   static Map<String, Object> schema() {
      Map<String, Object> cs = customSchema;
      if (cs != null) {
         return cs;
      }
      Map var0 = O(List.of("nom", "description", "phases", "relation", "source"), "nom", S(), "description", S(), "phases", A(S()), "relation", S(), "source", S());
      return O(
         List.of(
            "systeme",
            "probleme",
            "phases",
            "transitions_phases",
            "parties_prenantes",
            "systemes_externes",
            "besoins",
            "exigences",
            "cas_utilisation",
            "scenarios",
            "etats_systeme",
            "concepts",
            "architecture",
            "fonctions"
         ),
         "systeme",
         O(List.of("nom", "description"), "nom", S(), "description", S()),
         "probleme",
         S(),
         "phases",
         A(O(List.of("nom", "source"), "nom", S(), "description", S(), "source", S())),
         "transitions_phases",
         A(O(List.of("de", "vers"), "de", S(), "vers", S(), "evenement", S())),
         "parties_prenantes",
         A(var0),
         "systemes_externes",
         A(var0),
         "besoins",
         A(
            O(
               List.of("id", "nom", "texte", "categorie", "source"),
               "source",
               S(),
               "id",
               S(),
               "nom",
               S(),
               "texte",
               S(),
               "categorie",
               S("Finalité", "Mission", "Service attendu", "Performance", "Interface", "Opérationnel", "Contrainte")
            )
         ),
         "exigences",
         A(
            O(
               List.of("id", "nom", "texte", "categorie", "derive_de", "trace_besoins", "source"),
               "source",
               S(),
               "id",
               S(),
               "nom",
               S(),
               "texte",
               S(),
               "categorie",
               S("Finalité", "Mission", "Fonctionnelle", "Performance", "Interface", "Opérationnelle", "Contrainte", "Validation"),
               "derive_de",
               A(S()),
               "trace_besoins",
               A(S())
            )
         ),
         "cas_utilisation",
         A(O(List.of("nom", "phase", "acteurs", "exigence", "source"), "nom", S(), "phase", S(), "acteurs", A(S()), "exigence", S(), "inclut", A(S()), "etend", S(), "source", S())),
         "scenarios",
         A(
            O(
               List.of("exigence", "participants", "messages"),
               "exigence",
               S(),
               "participants",
               A(S()),
               "messages",
               A(O(List.of("de", "vers", "message"), "de", S(), "vers", S(), "message", S()))
            )
         ),
         "etats_systeme",
         O(
            List.of("etats", "transitions"),
            "etat_initial",
            S(),
            "etats",
            A(O(List.of("nom", "parent"), "nom", S(), "parent", S(), "entree", S(), "activite", S(), "sortie", S())),
            "transitions",
            A(O(List.of("de", "vers", "evenement"), "de", S(), "vers", S(), "evenement", S()))
         ),
         "concepts",
         A(O(List.of("nom", "justification"), "nom", S(), "justification", S())),
         "architecture",
         O(
            List.of("composants", "liaisons"),
            "composants",
            A(
               O(
                  List.of("nom", "description", "ports", "source"),
                  "nom", S(), "description", S(), "exigences", A(S()), "source", S(),
                  "ports", A(O(List.of("nom", "flux", "direction"), "nom", S(), "flux", S(), "direction", S("entree", "sortie", "bidirectionnel")))
               )
            ),
            "liaisons",
            A(O(List.of("de", "vers", "flux"), "de", S(), "port_de", S(), "vers", S(), "port_vers", S(), "flux", S()))
         ),
         "fonctions",
         A(
            O(
               List.of("nom", "exigence", "actions"),
               "nom", S(), "exigence", S(),
               "actions", A(O(List.of("nom", "composant"), "nom", S(), "composant", S(), "objet_sortie", S(), "condition", S(), "sinon", S()))
            )
         )
      );
   }

   static Map<String, Object> analyse(String var0, Path var1, String var2, sixtm.Gemini.Progress var3) throws Exception {
      String[] var4 = readDocument(var1);
      ArrayList var5 = new ArrayList();
      var5.add(o("text", prompt(var2)));
      if (var4[0].equals("text")) {
         var5.add(o("text", "CAHIER DES CHARGES :\n\n" + var4[1]));
      } else {
         var5.add(o("inline_data", o("mime_type", var4[0], "data", var4[1])));
      }

      IOException var6 = null;
      var3.step("Recherche des modèles Gemini disponibles…");
      ArrayList var7 = new ArrayList<>(models(var0));
      ArrayList var8 = new ArrayList();
      HashSet var9 = new HashSet();

      for (int var10 = 0; var10 < var7.size() && var9.size() < 6; var10++) {
         String var11 = (String)var7.get(var10);
         if (var9.add(var11)) {
            for (boolean var15 : new boolean[]{true, false}) {
               Map var16 = o("temperature", 0.3, "responseMimeType", "application/json");
               if (var15) {
                  var16.put("responseSchema", schema());
               }

               String var17 = sixtm.Json.write(o("contents", List.of(o("role", "user", "parts", var5)), "generationConfig", var16));
               var3.step("Analyse du cahier des charges par Gemini (" + var11 + ")…");
               int[] var18 = new int[1];

               String var19;
               try {
                  var19 = post("https://generativelanguage.googleapis.com/v1beta/models/" + var11 + ":generateContent", var0, var17, var18);
                  if (var18[0] == 401) {
                     var19 = post(
                        "https://generativelanguage.googleapis.com/v1beta/models/"
                           + var11
                           + ":generateContent?key="
                           + URLEncoder.encode(var0, StandardCharsets.UTF_8),
                        null,
                        var17,
                        var18
                     );
                  }
               } catch (IOException var27) {
                  throw new IOException("Impossible de joindre Gemini. Vérifie la connexion internet.\n(" + var27.getMessage() + ")");
               }

               if (var18[0] != 200) {
                  String var28 = sixtm.Json.str(sixtm.Json.map(safeParse(var19), "error"), "message");
                  if (var18[0] == 400 && (var28.toLowerCase().contains("api key") || var28.toLowerCase().contains("api_key"))) {
                     throw new IOException("Clé Gemini refusée : vérifie-la (Outils > Clé Gemini).\n" + var28);
                  }

                  if (var18[0] == 401) {
                     throw new IOException("Clé Gemini refusée (401) : vérifie-la ou recrée-la sur aistudio.google.com (Outils > Clé Gemini).\n" + var28);
                  }

                  if (var18[0] == 403) {
                     throw new IOException("Accès refusé par Gemini (clé invalide ou API non activée).\n" + var28);
                  }

                  var6 = new IOException("Gemini (" + var11 + ") : erreur " + var18[0] + " — " + var28);
                  var8.add(var11 + " : " + var18[0]);
                  Matcher var29 = Pattern.compile("models/(gemini-[\\w.\\-]+)").matcher(var28);

                  while (var29.find()) {
                     String var32 = var29.group(1).replaceAll("[.]$", "");
                     if (!var9.contains(var32) && !var7.contains(var32)) {
                        var7.add(var10 + 1, var32);
                     }
                  }

                  if (var18[0] == 429) {
                     var6 = new IOException("Quota " + sixtm.AiTools.geminiQuota(var19, var11));
                     var3.step("Gemini " + var11 + " saturé, essai d'un autre modèle…");
                  }

                  if (var18[0] != 400 || !var15 || !var28.toLowerCase().contains("schema")) {
                     break;
                  }
               } else {
                  Object var20 = sixtm.Json.parse(var19);
                  StringBuilder var21 = new StringBuilder();

                  for (Object var23 : sixtm.Json.list(var20, "candidates")) {
                     for (Object var25 : sixtm.Json.list(sixtm.Json.map(var23, "content"), "parts")) {
                        var21.append(sixtm.Json.str(var25, "text"));
                     }
                  }

                  if (var21.length() == 0) {
                     String var30 = sixtm.Json.str(sixtm.Json.map(var20, "promptFeedback"), "blockReason");
                     if (!sixtm.Json.list(var20, "candidates").isEmpty()) {
                        var30 = sixtm.Json.str(sixtm.Json.list(var20, "candidates").get(0), "finishReason");
                     }

                     var6 = new IOException("Gemini n'a rien renvoyé (" + var30 + ").");
                  } else {
                     try {
                        Object var31 = sixtm.Json.parseLoose(var21.toString());
                        if (var31 instanceof Map) {
                           return (Map<String, Object>)var31;
                        }
                     } catch (Exception var26) {
                        var6 = new IOException("Réponse de Gemini illisible (" + var26.getMessage() + ").");
                     }
                  }
               }
            }
         }
      }

      if (var6 != null && var6.getMessage().startsWith("Quota ")) {
         throw new IOException(var6.getMessage().substring(6) + "\n\nModèles essayés : " + String.join(", ", var8));
      }
      if (var6 != null && !var8.isEmpty()) {
         throw new IOException(var6.getMessage() + "\n\nModèles essayés : " + String.join(", ", var8));
      } else {
         throw var6 != null ? var6 : new IOException("Gemini n'a pas répondu.");
      }
   }

   static Object safeParse(String var0) {
      try {
         return sixtm.Json.parse(var0);
      } catch (Exception var2) {
         return new LinkedHashMap();
      }
   }

   static String post(String var0, String var1, String var2, int[] var3) throws IOException {
      HttpURLConnection var4 = (HttpURLConnection)new URL(var0).openConnection();
      var4.setRequestMethod("POST");
      var4.setDoOutput(true);
      var4.setConnectTimeout(20000);
      var4.setReadTimeout(600000);
      var4.setRequestProperty("Content-Type", "application/json; charset=utf-8");
      sixtm.AiTools.count();
      if (var1 != null) {
         var4.setRequestProperty("x-goog-api-key", var1.strip());
      }

      try (OutputStream var5 = var4.getOutputStream()) {
         var5.write(var2.getBytes(StandardCharsets.UTF_8));
      }

      var3[0] = var4.getResponseCode();
      InputStream var13 = var3[0] >= 400 ? var4.getErrorStream() : var4.getInputStream();
      if (var13 == null) {
         return "";
      } else {
         InputStream var6 = var13;

         String var7;
         try {
            var7 = new String(var13.readAllBytes(), StandardCharsets.UTF_8);
         } catch (Throwable var11) {
            if (var13 != null) {
               try {
                  var6.close();
               } catch (Throwable var9) {
                  var11.addSuppressed(var9);
               }
            }

            throw var11;
         }

         if (var13 != null) {
            var13.close();
         }

         return var7;
      }
   }

   interface Progress {
      void step(String var1);
   }
}
