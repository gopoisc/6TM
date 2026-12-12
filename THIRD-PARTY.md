# Composants tiers, marques et données

## Composants livrés avec 6TM

| Composant | Rôle | Licence | Où |
|---|---|---|---|
| [FlatLaf](https://www.formdev.com/flatlaf/) (FormDev Software GmbH) | Apparence de l'interface Swing | Apache 2.0 — texte dans `LICENSES/Apache-2.0.txt` | `lib/flatlaf.jar`, intégré à `6TM.jar` |
| Eclipse Temurin (OpenJDK) | Java fourni dans la version Windows (`runtime/`) | GPLv2 avec *Classpath Exception* — textes dans `runtime/legal/` | Version Windows seulement |

Le code de 6TM lui-même est sous licence MIT (fichier `LICENSE`).

## Ce que 6TM ne contient pas

6TM ne contient **aucun fichier, profil, modèle ni code** de Cameo Systems Modeler, MagicDraw
(Dassault Systèmes / No Magic) ou IBM Engineering Rhapsody.

- Il lit et écrit les formats `.mdzip` et `.rpyx` pour l'**interopérabilité** : il ne s'appuie que
  sur l'observation de fichiers enregistrés par ces logiciels.
- Les projets qu'il crée partent d'un **projet vide que l'utilisateur fabrique avec son propre
  Cameo** (voir le README). Les profils SysML de Cameo restent donc chez l'utilisateur.
- `res/sixtm/cdc_hrefs.txt` ne contient que des **références** (identifiants) vers des stéréotypes
  des profils standard, comme en écrit tout fichier Cameo : pas leur contenu.
- Le profil de stéréotypes que 6TM ajoute aux projets (« IE29110 », d'après la norme ISO/IEC 29110
  qui décrit la démarche suivie) est **écrit par 6TM**.
- Le modèle Word du rapport (`res/sixtm/report_template.zip`) est produit par
  `tools/make_report_template.py`, sans partir d'un document existant.

## Marques

Cameo Systems Modeler, MagicDraw et No Magic sont des marques de Dassault Systèmes.
IBM et Rhapsody sont des marques d'IBM Corp.
SysML est une marque de l'Object Management Group. Windows est une marque de Microsoft.

6TM est un projet indépendant : il n'est ni affilié à ces sociétés, ni approuvé ou soutenu par elles.
Ces noms ne sont cités que pour indiquer la compatibilité.

## Données envoyées aux services d'IA

Les fonctions d'IA (générer, compléter, vérifier) envoient le cahier des charges et/ou le contenu
du projet au service choisi par l'utilisateur (Google Gemini, Anthropic Claude ou OpenAI ChatGPT),
avec **sa propre clé**. Ces données sont alors traitées selon les conditions de ce service.
N'utilisez pas ces fonctions sur des documents confidentiels sans l'accord de leur propriétaire.
Le reste de 6TM fonctionne entièrement hors ligne.
