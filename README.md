# 6TM — modeleur SysML compatible Cameo

6TM ouvre, affiche, modifie et enregistre des projets **SysML** au format **Cameo (`.mdzip`)**,
lit les projets **Rhapsody**, produit un **rapport Word** et peut **générer un projet complet à
partir d'un cahier des charges** avec l'IA de votre choix.

C'est une application de bureau en Java (Swing). Elle tourne sous Windows, macOS et Linux et
n'a besoin ni de Cameo ni d'Internet pour ouvrir et modifier un projet.

![Diagramme de blocs internes dans 6TM](docs/images/ibd.png)

> 6TM est un projet indépendant, sans lien avec Dassault Systèmes (Cameo, MagicDraw) ni IBM
> (Rhapsody). Voir [THIRD-PARTY.md](THIRD-PARTY.md).

---

## Sommaire

- [Ce que fait 6TM](#ce-que-fait-6tm)
- [Installer et lancer](#installer-et-lancer)
- [Ce qu'il faut configurer](#ce-quil-faut-configurer)
- [Prise en main](#prise-en-main)
- [Essayer avec l'exemple](#essayer-avec-lexemple)
- [Raccourcis clavier](#raccourcis-clavier)
- [Compiler depuis les sources](#compiler-depuis-les-sources)
- [Limites connues](#limites-connues)
- [Organisation du code](#organisation-du-code)
- [Licence](#licence)

---

## Ce que fait 6TM

**Lire et naviguer**
- Ouvre les projets Cameo `.mdzip` et Rhapsody (`.rpyx`, `.rpy` ou le `.zip` du projet).
- Affiche tous les diagrammes : définition de blocs (BDD), blocs internes (IBD), exigences,
  cas d'utilisation, séquences, états, activités, paquetages.
- Deux styles de dessin : Cameo et Rhapsody.
- Diagrammes en sombre (*Affichage > Diagrammes en sombre*), pour l'affichage seulement.
- Plein écran pour présenter un diagramme (sans passer en mode modification).
- Un cas d'utilisation qui a un diagramme rattaché (par exemple son diagramme de séquence) porte
  le petit râteau de Cameo : double-clic dessus pour ouvrir ce diagramme.
- Arborescence du modèle, recherche, panneau de propriétés.
- Matrices de traçabilité et tables d'exigences, affichées comme dans Cameo.

**Modifier**
- Palette d'éléments et de relations pour chaque type de diagramme : blocs, parts, ports,
  connecteurs, actions, couloirs, flux, états, exigences, liens « satisfy », « refine »,
  « trace », « allocate »…
- Sélection multiple (Ctrl+clic ou cadre), alignement, répartition, grille magnétique.
- Copier, coller, dupliquer, y compris d'un diagramme à l'autre.
- Rangement automatique d'un diagramme, avec des traits à angles droits.
- Renommage sur place par double-clic (ou F2).
- Textes des traits déplaçables à la souris : nom, multiplicité, «include»…
- « Afficher les éléments liés » : les exigences et blocs reliés à un élément apparaissent autour de lui.
- Tables d'exigences modifiables (Id, nom, texte), création de nouvelles tables.
- Annuler / rétablir sans limite pendant la session ; « Annuler les modifications » quitte le
  mode modification sans rien garder.

**Produire**
- Enregistre au format Cameo : le projet se rouvre dans Cameo.
- Rapport Word (`.docx`) avec sommaire, figures, tableaux d'exigences et de traçabilité.
- Export PNG d'un diagramme ou de tous les diagrammes.
- Export vers Rhapsody (*Fichier > Exporter en projet Rhapsody…*).

**Avec l'IA (facultatif)**
- **Générer** un projet Cameo complet à partir d'un cahier des charges (PDF, Word ou texte) :
  besoins, exigences, contextes, cas d'utilisation, scénarios, cycle de vie, états,
  architecture logique (BDD, IBD avec ports), activités avec couloirs, allocations et matrices.
- **Compléter** un projet existant : l'IA ajoute ce qui manque, rien n'est supprimé.
- **Vérifier** un projet : l'IA liste les problèmes (exigences mal formulées, traçabilité
  manquante…) et propose des corrections à cocher.
- **Demander à l'IA** (Ctrl+J) : décrivez une modification en français (« ajoute un capteur de
  batterie dans l'unité de commande et relie-le à l'exigence d'autonomie »). L'IA prépare la liste
  des opérations, vous cochez celles à appliquer, tout est fait en une étape annulable et les
  nouveaux éléments apparaissent sur le diagramme ouvert. Rien n'est jamais supprimé.
- **Au clic droit** (sur le diagramme, dans l'arborescence ou dans une table) sur une exigence :
  la reformuler, la dériver en sous-exigences, trouver les blocs qui la satisfont. Sur un bloc :
  proposer sa décomposition en sous-blocs, trouver les exigences qu'il satisfait. Sur un cas
  d'utilisation : **proposer le scénario**, dessiné en diagramme de séquence. Tout est proposé dans une liste à cocher avant d'être créé, et
  s'affiche directement sur le diagramme ouvert.
- **Reconstruire le dernier projet généré** (*Outils*) : refait le projet à partir de la dernière
  réponse de l'IA gardée sur le disque, sans nouvelle requête (utile si une génération a échoué).
- **Deux niveaux** : *Économe* (1 requête par génération, idéal avec Gemini gratuit) ou
  *Qualité maximale* (l'IA relit et corrige son propre modèle avant de le livrer : 2 requêtes).

| | |
|---|---|
| ![Exigences](docs/images/exigences.png) | ![Activité avec couloirs](docs/images/activite.png) |
| ![Matrice d'allocation](docs/images/matrice.png) | ![Table d'exigences](docs/images/table.png) |

---

## Installer et lancer

### Windows (le plus simple)

1. Téléchargez `6TM-Windows.zip` dans l'onglet **Releases** de ce dépôt.
2. Décompressez-le où vous voulez (gardez le dossier `6TM` entier).
3. Double-cliquez sur `6TM.exe`. Java est fourni dans le dossier `runtime`, il n'y a rien à installer.

Au premier lancement, Windows peut afficher « Windows a protégé votre ordinateur » (l'application
n'est pas signée) : cliquez sur **Informations complémentaires** puis **Exécuter quand même**.

### macOS et Linux

Installez Java 17 ou plus récent (par exemple [Eclipse Temurin](https://adoptium.net/)), téléchargez
`6TM.jar` dans **Releases**, puis :

```
java -jar 6TM.jar
```

---

## Ce qu'il faut configurer

Pour **ouvrir, lire, modifier et enregistrer** un projet : **rien**.

Le reste dépend de ce que vous voulez faire.

| Pour… | Il faut… | Où |
|---|---|---|
| Ouvrir, modifier, enregistrer un `.mdzip`, faire le rapport Word | rien | — |
| **Générer** un projet avec l'IA, **ouvrir un projet Rhapsody** | un **projet SysML vide** créé avec votre Cameo (une seule fois) | demandé automatiquement, ou *Outils > Modèle de projet Cameo…* |
| Utiliser l'**IA** (générer, compléter, vérifier) | une **clé d'API** (Gemini, Claude ou ChatGPT) | *Outils > Paramètres de l'IA…* |
| Un rapport Word aux **couleurs de votre école ou entreprise** | un document `.docx` modèle (facultatif) | *Outils > Modèle Word du rapport…* |

### 1. Le projet SysML vide (pour générer ou convertir)

6TM ne peut pas fabriquer seul un projet Cameo à partir de rien. Un projet Cameo contient les
profils SysML et UML de Cameo, qui appartiennent à son éditeur et ne peuvent pas être distribués
avec 6TM. 6TM part donc d'un projet vide que **vous** créez avec **votre** Cameo :

1. Dans Cameo : **Fichier > Nouveau projet > SysML Project** (ou *Systems Engineering Project*).
2. Nommez-le par exemple `vide`, cliquez sur **Créer**.
3. Enregistrez-le tout de suite, **sans rien ajouter**.
4. Dans 6TM, choisissez ce fichier quand il vous est demandé.

6TM ne modifie jamais ce fichier. Il en fait une copie, y ajoute son profil de stéréotypes et ses
paquets de départ, puis construit le projet dedans. Le projet produit se rouvre donc dans votre
Cameo avec vos propres profils.

> Si votre école ou votre entreprise fournit déjà un projet de départ (avec son profil), vous
> pouvez le choisir à la place : 6TM réutilise ses stéréotypes s'ils portent les mêmes noms.

### 2. La clé d'IA (pour les fonctions d'IA)

*Outils > Paramètres de l'IA…* : choisissez le service et collez votre clé. La fenêtre explique
comment l'obtenir.

- **Gemini (Google)** : gratuit avec un compte Google, sur [aistudio.google.com/apikey](https://aistudio.google.com/apikey).
- **Claude (Anthropic)** ou **ChatGPT (OpenAI)** : payants à l'usage, clé à créer dans leur console.

La clé est enregistrée dans les préférences de votre session (sur votre ordinateur seulement).
Dans la même fenêtre, choisissez le **niveau** (Économe ou Qualité maximale) et voyez combien de
requêtes 6TM a envoyées aujourd'hui.

**Cahier des charges du projet** : *Outils > Cahier des charges du projet (pour l'IA)…*. Le
document utilisé pour générer un projet y est rattaché automatiquement. Il est envoyé avec chaque
demande à l'IA, qui doit s'appuyer dessus au lieu d'inventer, et citer la phrase d'où vient chaque
proposition (colonne « Source » des listes à cocher).

**Onglet Sources** : pour chaque élément proposé par l'IA (exigences, cas d'utilisation, acteurs,
blocs, messages des scénarios), la phrase du cahier des charges dont il vient. 6TM vérifie lui-même
chaque citation dans le document : ✓ trouvée (avec la page pour un PDF), ≈ approchée, ⚠ introuvable,
ou « déduction » quand l'IA a déduit l'élément. « Voir dans le cahier des charges » affiche le
passage surligné. « Retrouver les sources (IA) » corrige les citations introuvables et complète
les éléments qui n'en ont pas : le cahier des charges est envoyé découpé en phrases numérotées, l'IA
choisit des numéros et 6TM recopie lui-même le texte exact, elle ne peut donc pas inventer de citation.
Les sources sont enregistrées dans le projet (paquetage « Sources IA (6TM) », commentaires UML
lisibles aussi dans Cameo) et s'affichent dans les propriétés de chaque élément.

**Économiser le quota Gemini** : les petites demandes (clic droit, « Demander à l'IA », scénario)
utilisent en priorité Gemini Flash-Lite, dont le quota gratuit est bien plus large ; Flash reste
réservé aux générations complètes. Attention : en version gratuite, Google indique pouvoir utiliser
les données envoyées pour améliorer ses produits (pas en version payante).

**Limites de Gemini gratuit** : le nombre de requêtes par minute et par jour est limité (les
chiffres changent souvent : voir [la page de Google](https://ai.google.dev/gemini-api/docs/rate-limits)).
Quand la limite est atteinte, 6TM essaie un autre modèle Gemini, puis indique à quelle heure le
quota se recharge. Avec Gemini gratuit, préférez le niveau *Économe*.

**Claude** : l'abonnement Claude (Pro…) ne couvre pas l'API ; il faut acheter des crédits dans la
console Anthropic (les offres Max, Ultra et Team incluent des crédits API mensuels).

⚠️ Quand vous utilisez l'IA, le cahier des charges et/ou le contenu du projet sont **envoyés au
service choisi**. Ne le faites pas avec des documents confidentiels sans l'accord de leur propriétaire.

### 3. Le modèle Word (facultatif)

Par défaut, le rapport a une mise en page sobre (Calibri, titres bleus, en-tête et pied de page
numérotés). Pour utiliser votre charte : *Outils > Modèle Word du rapport…* et choisissez un
`.docx`. 6TM reprend ses **styles** (titres, police, tableaux), son **en-tête** et son **pied de
page**. Le texte du document est ignoré. Dans l'en-tête ou le pied de page, `{{SYS}}` est remplacé
par le nom du système et `{{TITLE}}` par le titre du rapport. Les modèles Word en français
(Titre 1…) comme en anglais (Heading 1…) fonctionnent.

---

## Prise en main

### Ouvrir un projet
*Fichier > Ouvrir…* (Ctrl+O), ou glissez le fichier sur la fenêtre. Un projet Rhapsody est
converti à l'ouverture : *Fichier > Enregistrer sous…* le garde au format Cameo.

**Gardez toujours une copie de l'original** avant d'enregistrer par-dessus.

### Modifier un diagramme
Bouton **Modifier le diagramme**. Choisissez un élément ou une relation dans la palette de
gauche, puis cliquez sur le diagramme (pour une relation : cliquez sur la source, puis sur la cible).
Vous pouvez aussi glisser un élément depuis l'arborescence.

![Édition : sélection multiple](docs/images/edition.png)

- **Sélection multiple** : Ctrl+clic, ou cadre tracé dans le vide. Glissez pour déplacer le
  groupe, Suppr pour le retirer du diagramme.
- **Aligner, répartir** : clic droit sur la sélection, ou menu *Diagramme*.
- **Ranger automatiquement** (Ctrl+L) : blocs en arbre, acteurs sur les côtés des cas
  d'utilisation, parts en étoile dans les IBD. Ctrl+Z pour revenir à l'ancienne disposition.
- **Copier / coller** : sur un autre diagramme, Ctrl+V affiche les mêmes éléments ; sur le même
  diagramme (ou avec Ctrl+Maj+V), il crée des copies.
- **Renommer** : double-clic sur la forme (ou F2).
- **Éléments liés** : clic droit sur un bloc ou une exigence, puis *Afficher les éléments liés*.
- **Textes des traits** : glissez le nom, la multiplicité ou le «include» d'un trait pour le déplacer.

**Terminer la modification** garde les changements ; **Annuler les modifications** quitte le mode en annulant tout ce qui a été fait depuis l'entrée (Ctrl+Y pour rétablir).

« Retirer du diagramme » n'enlève que la forme ; « Supprimer du modèle » (Ctrl+D) supprime
l'élément et ses liens partout.

### Matrices et tables
Cliquez sur une matrice ou une table dans l'arborescence. Dans une table d'exigences,
double-cliquez sur une cellule (Id, Nom, Texte) pour la modifier. *Diagramme > Nouvelle table
d'exigences…* crée une table dans le paquet sélectionné.

### Rapport Word
*Fichier > Générer le rapport Word…* : introduction, cycle de vie, parties prenantes, cas d'utilisation,
exigences, traçabilité, architecture, points à vérifier. Le rapport est un point de départ :
relisez-le et complétez-le.

### Générer un projet avec l'IA
Écran d'accueil ou *Outils > Générer un projet Cameo à partir d'un cahier des charges (IA)…*. Choisissez le
document (PDF, Word, texte), ajoutez si besoin des précisions (nom du système, niveau de détail).
L'analyse prend en général de 30 secondes à 2 minutes. Le projet produit est une **proposition** :
un ingénieur doit le relire.

### Compléter ou vérifier avec l'IA
- *Outils > Améliorer le projet avec l'IA* (Ctrl+Maj+I) : ajoute ce qui manque et ouvre le résultat
  comme un nouveau projet. Le fichier d'origine n'est pas touché.
- *Outils > Vérifier le projet avec l'IA* (Ctrl+Maj+K) : liste les problèmes, vous cochez les
  corrections à appliquer (annulables avec Ctrl+Z).

---

## Essayer avec l'exemple

Le dossier [`docs/exemple`](docs/exemple) contient un cahier des charges **fictif** (une station
météo pour un club de voile). Après avoir configuré le projet vide et une clé d'IA :

1. *Générer un projet Cameo à partir d'un cahier des charges*.
2. Choisissez `docs/exemple/cahier_des_charges_meteobox.md`.
3. Ouvrez le résultat dans 6TM, puis dans Cameo.

Les captures de ce README ont été faites à partir de cet exemple.

---

## Raccourcis clavier

| Touches | Action |
|---|---|
| Ctrl+O / Ctrl+S | Ouvrir / enregistrer |
| Ctrl+Z / Ctrl+Y | Annuler / rétablir |
| F2 ou double-clic | Renommer sur place |
| Suppr | Retirer du diagramme |
| Ctrl+D | Supprimer du modèle |
| Ctrl+A | Tout sélectionner (diagramme) |
| Ctrl+C / Ctrl+X / Ctrl+V | Copier / couper du diagramme / coller |
| Ctrl+Maj+V | Coller comme nouveaux éléments |
| Ctrl+Maj+D | Dupliquer |
| Ctrl+L | Ranger le diagramme |
| Ctrl+J | Demander à l'IA |
| Ctrl+G | Grille magnétique (Alt pour s'en affranchir) |
| Flèches | Déplacer la sélection |
| Molette / clic molette | Zoom / déplacer la vue |
| F1 | Liste complète des raccourcis |

---

## Compiler depuis les sources

Il faut un **JDK 17** ou plus récent.

```
./build.sh        # Linux / macOS
build.bat         # Windows
java -jar 6TM.jar
```

`build.sh` compile `src/`, ajoute les ressources de `res/` et FlatLaf (`lib/flatlaf.jar`), et
produit un seul fichier `6TM.jar`.

**Version Windows avec Java intégré** (pour une release) :

```
jlink --add-modules java.base,java.datatransfer,java.desktop,java.prefs,java.xml,jdk.charsets,jdk.crypto.ec,jdk.crypto.cryptoki,jdk.localedata \
      --strip-debug --no-header-files --no-man-pages --compress=2 --output 6TM/runtime
```

Faites-le avec un JDK Windows, puis placez `6TM.jar` dans `6TM/app/` et le lanceur `6TM.exe` à la
racine de `6TM/`. Les sources du lanceur sont dans [`packaging/windows`](packaging/windows). Pour le
compiler avec MinGW :

```
x86_64-w64-mingw32-windres 6TM.rc -O coff -o 6TM.res
x86_64-w64-mingw32-gcc -O2 -municode -mwindows launcher.c 6TM.res -o 6TM.exe
```

Le modèle Word neutre se régénère avec `python3 tools/make_report_template.py`.

---

## Limites connues

- Le format `.mdzip` n'est pas documenté publiquement : 6TM a été vérifié sur des projets
  enregistrés par Cameo 19.0 ; les versions plus récentes n'ont pas toutes été essayées. **Ouvrez toujours le résultat dans Cameo** pour vérifier, et gardez une copie.
- L'export vers Rhapsody ne dessine pas encore les diagrammes de blocs internes ni d'activité.
- Les fonctions d'IA produisent des propositions : relecture humaine indispensable.
- Ce que fait l'IA dépend du service et du modèle choisis.

---

## Organisation du code

| Fichier | Rôle |
|---|---|
| `App.java` | Fenêtre principale, menus, ouverture et enregistrement |
| `Project.java`, `Model.java` | Lecture d'un `.mdzip` et modèle en mémoire, historique d'annulation |
| `DiagramData.java`, `DiagramCanvas.java`, `ArchDraw.java` | Lecture des diagrammes Cameo et dessin |
| `Edits*.java`, `EditorActions.java` | Toutes les modifications du modèle et des diagrammes |
| `CameoMatrix.java`, `MatrixPanel.java`, `CameoTable.java`, `ReqPanel.java` | Matrices et tables |
| `CdcGen.java`, `ArchGen.java`, `Reverse.java` | Construction d'un projet à partir de la description produite par l'IA |
| `Ai.java`, `Gemini.java`, `Checker.java` | Appels aux services d'IA, génération, vérification |
| `Template.java` | Projet vide de l'utilisateur, profil 6TM, modèle Word |
| `ReportGen.java` | Rapport Word |
| `Rhp*.java` | Lecture, conversion et export Rhapsody |

---

## Licence

Le code de 6TM est distribué sous **licence MIT** (voir [LICENSE](LICENSE)).
Composants tiers, marques et données envoyées à l'IA : voir [THIRD-PARTY.md](THIRD-PARTY.md).
