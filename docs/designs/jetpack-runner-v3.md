# Jetpack Runner — itération de conception v3 (version publique 1.2.0)

* **Auteur :** WILFRIED (avec l'assistant DeepSeek Harness)
* **Statut :** Révisé après revue Goldfish (v3.1)
* **Date :** 2026-12-17

> **Numérotation.** « v3 » est le nom de l'itération de conception. La version publique
> affichée par Android passe de `1.0` (itération v2) à `1.2.0` (cette itération), et le
> `versionCode` interne (le numéro qui doit augmenter à chaque mise à jour) passe de 1 à 2.

## Glossaire

| Terme | Sens dans ce document |
|---|---|
| **portail laser** | L'obstacle : deux barres lumineuses verticales, l'une en haut, l'autre en bas, séparées par un espace vide. |
| **ouverture** (ou *passage*) | L'espace vide entre les deux barres du portail. Le héros doit y être entièrement. |
| **héros** | Le personnage bleu avec un réacteur, à gauche de l'écran. |
| **bouton Retour** | Le bouton matériel ou gestuel « Retour » du téléphone (pas un bouton du jeu). |
| **calque** | Un écran superposé au jeu : menu, pause, game over. |
| **bandeau (HUD)** | Les informations dessinées en haut de l'écran (score, meilleur, combo, bouclier). |
| **unité de conception u** | 1 u = largeur de l'écran / 360. Sur l'écran de test (720 px de large), 1 u = 2 px. |
| **run** | Distance parcourue, mesurée en unités de conception : `run = distance / u`. |
| **ADB** | L'outil de commande du téléphone depuis le PC (Android Debug Bridge). |
| **uiautomator** | L'outil Android qui liste les textes et boutons visibles à l'écran (utilisé pour les essais). |
| **écran de jeu (h)** | Hauteur de la zone de jeu en px. En unités : de 640 u (16:9) à 900 u (22,5:9) selon le téléphone. |

Généralités : sur Android, les préférences (`SharedPreferences`) sont un petit fichier de
réglages local à l'application ; `commit()` force une écriture disque immédiate, `apply()` l'écrit
en arrière-plan. Les noms techniques des états sont `MENU`, `PLAYING`, `PAUSED`, `GAME_OVER` ;
les écrans correspondants affichent « MENU », « PAUSE », « GAME OVER ».

--------------------------------------------------------------------------------

## Vue d'ensemble

Jetpack Runner est un runner sans fin de style Jetpack Joyride pour Android, écrit en Kotlin
avec Jetpack Compose. Tout le dessin passe par un `Canvas` Compose : aucune image, aucun moteur
externe. Le joueur maintient l'écran pour monter avec son jetpack et relâche pour descendre ;
des portails laser arrivent de la droite et il faut passer dans l'ouverture. Les pièces d'or et
les orbes de bouclier s'attrapent au passage.

L'itération v2 (« Neon City ») est compilée et jouable : décor néon en parallaxe, portails laser,
pièces avec combo, bouclier, particules, secousse d'écran, pause, game over, meilleur score
persistant, sons courts et vibrations.

Cette itération v3 (version 1.2.0) vise la fiabilité vérifiable : une table de transition d'état
unique et testée, des règles de jeu sorties dans un module pur couvert par des tests JUnit, des
réglages son/vibrations, le bouton Retour qui met en pause, le verrouillage portrait, l'écran
gardé allumé pendant la partie, et une documentation remise à jour.

## Le problème

### Ce qui a été observé pendant les essais (v2, 17/12)

1. **Les essais ADB sont difficiles à interpréter.** Les commandes `input tap` et `input mouse tap`
   n'ont pas toujours déclenché les boutons Compose : un appui simple sur « JOUER » a parfois été
   ignoré, un double appui souris l'a déclenché. Après un game over, des appuis sur « REJOUER » ont
   semblé sans effet alors que le score affiché restait le même (30 puis 57) — ce qui est aussi
   compatible avec un redémarrage suivi d'une mort rapide au premier laser. **On ne sait donc pas
   encore** si les boutons répondent ou non à un doigt réel.
2. **Le téléphone a été interrompu plusieurs fois** par des appels WhatsApp entrants. Le 17/12 vers
   21 h, `uiautomator dump` ne renvoyait plus qu'un arbre vide et la capture montrait WhatsApp, pas le
   jeu. Ces fois-là, l'état de l'application n'a pas pu être conclu.
3. **Des parties se terminaient vers le score 30.** C'est *compatible avec* deux défauts corrigés
   depuis : le bas des ouvertures ne descendait qu'à 87 % de l'écran (impossible de passer près du
   sol) et le premier portail arrivait sans délai d'adaptation. Après correction, un essai a atteint
   57. Le score de 388 montre qu'une longue partie était possible **avant** les corrections ; après
   correction, l'essai disponible est 57.
4. **Le score « BEST 388 » a survécu à un arrêt forcé puis à une mise à jour de l'application**
   (installation par-dessus, `MISE À JOUR` sur le téléphone) : la sauvegarde locale fonctionne pour
   ces deux cas. Une vraie désinstallation suivie d'une réinstallation l'effacerait : ce n'est pas
   ce qui a été testé. Le bouclier, le combo, le bandeau « nouveau record » et la reprise après
   pause n'ont pas encore été vérifiés de façon reproductible.
5. **Le bouton Retour quitte l'application** en pleine partie, et il n'existe aucun chemin vers le
   menu depuis l'écran PAUSE.
6. **Aucun test automatique** n'existe : les nombres de difficulté sont écrits dans la boucle.
7. **Le son et les vibrations ne peuvent pas être coupés.**
8. **La documentation est fausse** : le README parle encore de « tuyaux », de « 100 points » par
   pièce, ou de mort au contact des bords, ce qui ne correspond plus au jeu.
9. **La version reste 1.0** alors que le contenu a changé.

### Défauts de la conception v3.0 relevés par la revue Goldfish (corrigés ici)

* La « preuve de joignabilité » comparait une borne **supérieure** de déplacement (`vitesse max × temps`)
  à la distance à parcourir : une borne supérieure ne prouve pas qu'on peut atteindre. Un contre-exemple
  est : partir du bas de l'ouverture 1 en chute à vitesse maximale, devoir remonter dans l'ouverture 2
  collée en haut → impossible avec les réglages v3.0.
* L'invariant 1 disait « croissants » pour des grandeurs qui décroissent (`gapHeight`, `spacing`).
* L'invariant 6 écrivait la condition « dans l'ouverture » comme condition d'impact.
* Les transitions d'état étaient dispersées dans plusieurs rappels, sans fonction pure ni test.
* Il n'y avait pas de section « Risques et limites », et l'architecture v3 n'était pas décrite avant
  le plan détaillé.

## Objectifs

* **G1 — Transitions fiables.** Une table de transition unique (voir « Modèle d'état »), représentée
  par la fonction pure `GameRules.nextState(état, action)` et couverte par des tests JUnit (12 cas
  valides, actions impossibles ignorées, tout état hors MENU a un chemin de retour au MENU).
  Chaque écran a une sortie : bouton du jeu ou bouton Retour.
* **G2 — Invariants de jeu prouvés par des tests.**
  - `speed` croît puis plafonne à 250 u/s (vers `run = 6875`).
  - `gapHeight` décroît puis plancher à 192 u (vers `run = 4833`).
  - `spacing` décroît puis plancher à 230 u (vers `run = 6250`).
  - Toute ouverture est dans l'écran : `0 ≤ gapTop` et `gapTop + gapH ≤ h` (précondition `h ≥ gapH`).
  - **Joignabilité** : pour tout `run` jusqu'à 20 000 et pour des écrans de hauteur 640 à 900 u,
    **partir de l'arrêt au centre de l'ouverture précédente** permet d'atteindre la suivante dans
    le temps libre entre les deux portails (simulation du déplacement réel, marge ≥ 5 % au pire cas).
  - Un héros au sol passe une ouverture qui touche le sol ; au plafond, une ouverture qui touche le
    plafond ; dans l'ouverture, il n'est pas touché ; sur une barre, il l'est.
  - Le plafond et le sol ne tuent pas : la position verticale est bornée (`clampPlayerY`).
  - Le combo est plafonné à 9 (`nextCombo`, `coinGain`), les points sont `10 × combo`.
  - Le meilleur score n'est enregistré qu'au game over, avec `commit()`.
  - Voir `GameRulesTest` (21 tests JUnit, tous verts).
* **G3 — Meilleur score persistant.** Écrit au game over (nouveau record) avec `commit()` ; relu
  au démarrage. Toutes les lectures de préférences sont protégées contre une valeur de mauvais type
  (`runCatching … getOrDefault`). En cas de meurtre de l'application **pendant** une partie, le
  record non encore validé n'est pas conservé — comportement accepté et écrit.
* **G4 — Confort.** Interrupteurs persistants SON et VIBRATIONS (défaut : activés), présents dans le
  menu et dans la pause ; bouton Retour : PLAYING → PAUSE, PAUSE → MENU, GAME_OVER → MENU ;
  bouton MENU ajouté à l'écran PAUSE ; écran allumé pendant PLAYING et PAUSED seulement ; portrait
  verrouillé (sur les grands écrans, Android 12+ peut ignorer le verrouillage : accepté).
* **G5 — Rendu.** Aucune **nouvelle** allocation lourde par image introduite par la v3 (la Liste
  `Paint` des textes flottants est créée une fois pour toutes ; le reste du rendu v2, qui alloue
  encore des `Path` et des `Brush` par image, est inchangé et signalé comme dette). L'effet
  « étoile filante » est une finition optionnelle sans état. Mesure du rendu : `dumpsys gfxinfo`
  (images ratées) ou observation visuelle ; la file d'affichage (`BufferQueueProducer`, ~60 i/s dans
  logcat) n'est qu'un indice, pas une mesure de fluidité.
* **G6 — Qualité de livraison.** `versionCode = 2`, `versionName = "1.2.0"` ; 21 tests JUnit verts ;
  README réécrit (plus de « tuyaux » ni de « 100 points ») ; `docs/CHANGELOG.md`, cette conception,
  les rapports de revue et le relevé de résolution dans `docs/` ; code poussé sur le dépôt GitHub
  du projet.

## Non-objectifs

* Pas de classement en ligne, de comptes, de publicité ni d'achats.
* Pas de nouveaux modes de jeu ni de nouveaux types d'obstacles.
* Pas de musique de fond ni de fichiers audio : sons courts par `ToneGenerator`.
* Pas de traduction anglaise de l'interface.
* Pas de publication sur un magasin ni de signature de release.
* Pas de modification de l'outil AndroidHarness ni du profil DeepSeek Harness.

## Questions, décisions et reports

* **Q1 (ouverte) — Les appuis ADB représentent-ils un doigt réel ?** Inconnu. Protocole d'essai :
  pour chaque bouton, jusqu'à 3 appuis (simple puis `mouse tap`), relevé `uiautomator` avant/après ;
  si 3 essais restent sans effet alors que le bouton est bien présenté, **ne pas conclure à une panne
  du jeu** : demander une vérification au doigt. Un essai ADB réussi est une preuve ; un échec est
  un doute.
* **Q2 (reportée) — Mode de test déterministe (graine fixe) ?** Aucun crochet de débogage dans
  l'application livrée ; les règles sont testées sur JVM.
* **Q3 (décidée) — Le sol et le plafond sont-ils sans danger ?** Oui : seuls les portails laser tuent.

## Parcours utilisateurs critiques (CUJ)

### CUJ 1 — Première partie

* **Étant donné** l'application ouverte pour la première fois : écran MENU (« JETPACK RUNNER »,
  « NEON CITY », consignes, « MEILLEUR SCORE : 0 », bouton JOUER, interrupteurs SON / VIBRATIONS).
* **Quand** l'utilisateur appuie sur JOUER, puis, une fois l'écran de jeu affiché, maintient le doigt
  appuyé sur l'écran.
* **Alors** le score part de 0 et monte, le héros décolle. Le message d'aide « Maintiens l'écran pour
  voler / Relâche pour tomber » reste affiché **jusqu'au premier appui sur l'écran de jeu** (il est
  écrit une fois : `tutorial_seen`) ; il disparaît à ce premier appui. Relâcher fait retomber le
  héros jusqu'au sol sans mourir.

### CUJ 2 — Pièce et combo

* **Étant donné** une partie en cours.
* **Quand** le héros touche une pièce.
* **Alors** la pièce disparaît, des étincelles dorées apparaissent, un texte « +10 » (puis +20, +30…
  selon le combo) flotte, « COMBO xN » s'affiche au-dessus de 1, et le score augmente d'autant.
  Sans nouvelle pièce pendant 2,2 s, le combo retombe à 0. Combo plafonné à 9 → gain maximal 90.

### CUJ 3 — Bouclier

* **Étant donné** une partie où le héros a touché un orbe cyan : « BOUCLIER 7s » s'affiche et une
  aura entoure le héros.
* **Quand** il heurte un portail laser pendant que le bouclier est actif.
* **Alors** le portail est détruit dans une explosion cyan, le bouclier disparaît, le héros survit,
  « BOUCLIER ! » apparaît. Une collision suivante sans bouclier déclenche le game over.

### CUJ 4 — Pause, Retour et reprise

* **Étant donné** une partie en cours avec un score S.
* **Quand** l'utilisateur appuie sur le bouton II, ou sur le bouton Retour du téléphone, ou passe en
  arrière-plan.
* **Alors** l'écran PAUSE apparaît : score S, monde figé. REPRENDRE relance la partie au même
  endroit (score conservé, S). RECOMMENCER repart de zéro. MENU (bouton ajouté) retourne au menu.
  Le bouton Retour du téléphone depuis PAUSE retourne aussi au MENU (il ne reprend pas la partie).
  Depuis PLAYING, le bouton Retour met en pause.

### CUJ 5 — Game over, record, rejouer

* **Étant donné** une partie où le héros heurte un laser sans bouclier : explosion, secousse, flash,
  vibration, son.
* **Quand** l'écran GAME OVER apparaît.
* **Alors** il montre « GAME OVER », le score, le meilleur score ; si le score dépasse l'ancien
  record, « ★ NOUVEAU RECORD ★ » s'affiche et le meilleur score est enregistré immédiatement
  (`commit()`). REJOUER relance une partie à score 0 (le meilleur reste). MENU revient au menu.
  Le bouton Retour depuis GAME OVER revient au MENU.

### CUJ 6 — Réglages son et vibrations

* **Étant donné** l'écran MENU (ou PAUSE).
* **Quand** l'utilisateur appuie sur « SON : OUI » ou « VIBRATIONS : OUI ».
* **Alors** l'étiquette passe à NON, plus aucun son (ou vibration) n'est produit, et le choix est
  conservé au prochain lancement. Défaut : tout activé. Les puces font au moins 48 dp de haut.

## Architecture proposée (v3)

Le jeu reste un seul écran Compose. La nouveauté v3 est un **module de règles pur**, sans Android,
testable sur la JVM :

```text
                 ┌──────────────────────────────────────────────┐
                 │ MainActivity.kt (interface + boucle)         │
                 │  états Compose, LaunchedEffect, Canvas, HUD  │
                 └───────┬─────────────────────────┬────────────┘
             lit/écrit   │                         │ appelle
                         ▼                         ▼
       ┌──────────────────────────┐     ┌────────────────────────────┐
       │ SharedPreferences        │     │ GameRules.kt (JVM pur)     │
       │ jetpack_runner : best,   │     │ speed, gapHeight, spacing, │
       │ tutorial_seen, sound_on, │     │ gapTop, score, coinGain,   │
       │ haptics_on               │     │ nextCombo, clampPlayerY,   │
       └──────────────────────────┘     │ hitsObstacle, nextState,   │
                                        │ nextShieldRun, constantes  │
                                        └──────────┬─────────────────┘
                                                   │ testé par
                                                   ▼
                                        ┌────────────────────────────┐
                                        │ GameRulesTest (JUnit, JVM) │
                                        └────────────────────────────┘

       GameRender.kt : dessin Canvas (ciel, ville, sol, portails, pièces, héros, particules)
       GameModel.kt  : types de données purs (GameState, Obstacle, Coin, ShieldOrb, Particle…)
```

Rôles :

* **`GameRules.kt`** (nouveau) possède toutes les formules, les constantes, la collision et la table
  de transition. Source unique de vérité ; les tests ne testent que lui.
* **`MainActivity.kt`** garde la boucle (`withFrameNanos`), l'état Compose, le dessin d'interface et
  les effets (mise en pause, réinitialisation, enregistrement du record). Il **appelle** `GameRules`.
* **`GameRender.kt`** : ajout de l'étoile filante, sans état ajouté.
* **`SharedPreferences`** : mêmes clés historiques (`best`, `tutorial_seen`) + `sound_on`,
  `haptics_on`, toutes lues via `runCatching`.

### Modèle d'état (table canonique)

Toute transition passe par `GameRules.nextState(state, action)` ; `null` = action ignorée.

| État de départ | Action (source) | État d'arrivée | Effet sur le score |
|---|---|---|---|
| MENU | `START` (bouton JOUER) | PLAYING | repart de 0 |
| PLAYING | `PAUSE` (bouton II) | PAUSED | conservé |
| PLAYING | `BACK` (bouton Retour), `BACKGROUND` (arrière-plan) | PAUSED | conservé |
| PAUSED | `RESUME` (REPRENDRE) | PLAYING | conservé |
| PAUSED | `RESTART` (RECOMMENCER) | PLAYING | repart de 0 |
| PAUSED | `BACK` (Retour) ou `MENU` (bouton MENU) | MENU | — |
| PLAYING | `GAME_OVER` (collision laser sans bouclier) | GAME_OVER | figé, record éventuel |
| GAME_OVER | `RESTART` (REJOUER) | PLAYING | repart de 0 |
| GAME_OVER | `MENU` (bouton MENU) ou `BACK` (Retour) | MENU | — |

Aucun état n'est un cul-de-sac : depuis PLAYING, BACK → PAUSED, puis BACK → MENU. Un test le vérifie.

### Valeurs des règles (v3.1)

`u = largeurEcran / 360` (px par unité) ; `run = distance / u`. Les longueurs, vitesses et
accélérations sont en unités de conception et multipliées par `u` ; le temps (s), le score, le combo
et le bouclier ne le sont pas. Exemple : sur 720 px de large (u = 2), une ouverture de 250 u = 500 px
et une vitesse de 140 u/s = 280 px/s.

| Grandeur | Formule | Début | Fin |
|---|---|---|---|
| Vitesse d'avance | `140 + min(110, run × 0,016)` | 140 u/s | 250 u/s (dès run ≈ 6875) |
| Hauteur d'ouverture `gapH` | `250 − min(58, run × 0,012)` | 250 u | 192 u (dès run ≈ 4833) |
| Espacement `spacing` | `255 − min(25, run × 0,004)` | 255 u | 230 u (dès run ≈ 6250) |
| Position du haut de l'ouverture `gapTop` | tirage uniforme sur `[0, h − gapH]` | | |
| Gravité / poussée | 2100 / 4000 u/s² | | |
| Vitesse max de chute / montée | 1250 / 900 u/s | | |
| Rayon du héros `r` | 16 u | | |
| Position x du héros | `0,22 × largeur` | | |
| Boîte de collision | ±0,72 r autour du centre | | |
| Bornes plafond / sol | centre entre `0,9 r` et `h − 0,9 r` | | |
| Largeur d'un portail | 16 u | | |
| Premier portail | après `run > 260` | | |
| Naissance d'un portail | à `largeur + 40 u` quand le précédent est à `largeur − spacing` | | |
| Score de distance | `(run × 0,1).toInt()` | | |
| Pièce : gain, combo, fenêtre | `10 × combo`, max 9, retombe après 2,2 s | | |
| Portée de ramassage | rayon + 18 u (pièce), rayon + 20 u (orbe) | | |
| Bouclier | 7 s, absorbe un impact puis disparaît | | |
| Orbe de bouclier | après `run > 700`, puis +650 à +1050 u | | |
| Nombre maximal de particules | 260 | | |

### Invariants et comment ils sont prouvés

1. **Monotonies.** `speed` ne diminue jamais et plafonne à 250 u/s ; `gapHeight` et `spacing` ne
   remontent jamais et plancher respectivement à 192 u et 230 u. Test : balayage de `run` de 0 à
   20 000 par pas de 100.
2. **Ouvertures dans l'écran** (précondition `h ≥ gapH`, vrai pour h ≥ 640 u et gapH ≤ 250 u).
   Test : 2 000 tirages `gapTop ∈ [0, h − gapH]`.
3. **Joignabilité depuis l'arrêt.** Le temps libre entre le portail précédent qui sort de la boîte du
   héros et le suivant qui y entre vaut `(spacing + 1 u) / speed`. Pire cas à `run = 20 000` :
   `t ≈ 0,924 s`. Pire écart : ouverture 1 collée en bas, ouverture 2 collée en haut → distance à
   parcourir `h − 1,5 × gapH + 0,72 r` = 623,5 u pour h = 900 u. Le déplacement réel du héros
   (intégration pas à pas : poussée 4000 puis plafond 900 ; gravité 2100 puis plafond 1250) depuis
   l'arrêt donne ≈ 730 u vers le haut et ≈ 783 u vers le bas → marge ≥ 5 %. Test :
   `reachableFromRestAtCentreForPhoneHeights` pour h ∈ {640, 720, 800, 840, 900} u et
   `reachableFromRestKeepsAtLeastFivePercentMarginAtWorstCase`.
   *Limite assumée :* si le héros arrive déjà lancé à contre-sens (ex. chute maximale au bas de
   l'ouverture 1, ouverture 2 en haut), il ne peut pas toujours remonter. L'invariant ne promet donc
   pas « depuis n'importe quelle vitesse » ; il promet qu'en passant par le centre de l'ouverture
   précédente à l'arrêt, la suivante est atteignable.
4. **Passage au sol / au plafond.** Avec `gapTop = h − gapH`, un héros posé au sol (centre à
   `h − 0,9 r`) a son bord haut `h − 1,62 r > h − gapH` dès que `gapH > 1,62 r` (26 u) — vrai avec
   192 u. Avec `gapTop = 0`, un héros au plafond (centre 0,9 r) a son bord bas `1,62 r < gapH`.
   Tests `groundGapIsPassable`, `ceilingGapIsPassable`.
5. **Collision.** Le héros est dans l'ouverture si `pTop > gapTop` **et** `pBottom < gapTop + gapH`.
   Il est touché si sa boîte croise horizontalement le portail **et** qu'il n'est pas dans
   l'ouverture : `pRight > x && pLeft < x + width && !(pTop > gapTop && pBottom < gapTop + gapH)`.
   Tests : barre au milieu = touché ; centre de l'ouverture = non touché ; portail lointain = non.
6. **Sol et plafond sans danger.** `clampPlayerY(py, r, h) = py.coerceIn(0,9 r, h − 0,9 r)` ; quand
   la borne est atteinte la vitesse verticale est remise à zéro. Test `clampKeepsTheHeroBetweenCeilingAndFloor`.
7. **Combo.** `nextCombo(c) = min(9, c + 1)` ; `coinGain(c) = 10 × min(9, c)` (borné même si on
   passe 12) ; fenêtre 2,2 s pilotée par la boucle. Tests `nextComboIncrementsAndStopsAtNine`,
   `coinGainFollowsTheComboAndIsCappedAtNine`.
8. **Record.** Écrit seulement dans `endGame()` quand `score > best`, avec `commit()` immédiat.

### Entrées

* **Voler** : `pointerInput(gameState)` sur le `Canvas` ; quand `gameState == PLAYING`,
  `awaitEachGesture { awaitFirstDown(requireUnconsumed = false); pressed = true; waitForUpOrCancellation(); pressed = false }`.
* **Boutons du jeu** : `Button`, `TextButton`, `Box.clickable` dans les calques.
* **Bouton Retour** : `BackHandler(enabled = gameState != MENU)` → `GameRules.nextState(gameState, BACK)`
  puis applique : PAUSED → `pauseGame()` ; MENU → `gameState = MENU`.
* **Arrière-plan** : `LifecycleEventObserver` sur `ON_STOP` → si `nextState(gameState, BACKGROUND)`
  vaut PAUSED, met en pause.
* **Écran allumé** : `DisposableEffect(keepAwake)` où `keepAwake = gameState == PLAYING || PAUSED`,
  qui pose `view.keepScreenOn = keepAwake` et le retire à la sortie de l'effet.

### Réglages persistants (`SharedPreferences` « jetpack_runner »)

| Clé | Type | Défaut | Écrit quand |
|---|---|---|---|
| `best` | Int | 0 | game over avec nouveau record (`commit()`) |
| `tutorial_seen` | Boolean | false | au premier `resetGame()` (première partie) |
| `sound_on` | Boolean | true | puce SON |
| `haptics_on` | Boolean | true | puce VIBRATIONS |

Toutes les lectures : `runCatching { prefs.getX(...) }.getOrDefault(...)` (une valeur de mauvais type
lève `ClassCastException` même avec un défaut — elle est donc attrapée).

## Alternatives envisagées

### A — Réécrire dans un moteur de jeu (Unity, Godot, libGDX)
* **Pour** : outils de particules et d'animation prêts.
* **Contre** : dépendance lourde, export hors de portée du téléphone, APK plusieurs dizaines de Mo.
* **Rejet** : le jeu tient déjà dans Compose Canvas sans asset ; le coût n'est pas justifié.

### B — Corriger seulement les nombres de difficulté, sans tests
* **Pour** : rapide.
* **Contre** : rien ne prouve que les invariants tiennent ; les défauts déjà vus reviendraient.
* **Rejet** : la v3 met l'accent sur des règles vérifiables.

### C — Tests d'interface instrumentés (Compose UI test / Robolectric) plutôt que JUnit pur
* **Pour** : testeraient aussi les boutons et la composition.
* **Contre** : un émulateur ou Robolectric à télécharger, des tests lents, un appareil parfois
  occupé par des appels ; le harnais Android n'est pas disponible sur ce poste.
* **Rejet** : on met la logique dans `GameRules` et on la teste sur JVM (rapide, hors ligne) ; les
  transitions d'interface restent vérifiées par ADB quand le téléphone coopère (Q1).

### D — DataStore à la place de SharedPreferences
* **Pour** : API asynchrone, sûr en cas de corruption.
* **Contre** : dépendance supplémentaire, migration à écrire, surcoût pour quatre valeurs.
* **Rejet** : SharedPreferences suffit avec `commit()` et `runCatching` ; pas de nouvelle dépendance.

### E — Laisser l'agent du téléphone (AndroidHarness) réécrire le jeu
* **Pour** : conforme à la demande initiale « tout faire depuis le téléphone ».
* **Contre** : le code produit ne compilait pas (API inventées), a dû être réécrit ; les essais sont
  interrompus par les appels entrants.
* **Rejet** : code modifié et compilé sur PC ; AndroidHarness reste l'outil de premier jet.

## Risques et limites

| Risque | Probabilité / impact | Mitigation | Vérification |
|---|---|---|---|
| Un chemin d'état oublié ou dupliqué | moyenne / élevée | table unique `GameRules.nextState` utilisée par Retour, arrière-plan, pause ; tests de transition | 21 tests JUnit ; essais ADB |
| Les essais ADB ne déclenchent pas un bouton Compose | élevée / moyenne | protocole Q1 (3 essais, `uiautomator` avant/après) ; ne pas conclure d'un échec isolé | relevés d'écran ; vérification au doigt demandée |
| Les tests deviennent verts alors qu'une règle reste dans la boucle | moyenne / élevée | `GameRules` possède formules, collision, bornes, combo, transition ; la boucle ne fait qu'appeler | relecture du code ; tests nommés d'après l'invariant |
| Perte du record si l'application est tuée pendant la partie | faible / faible | record écrit seulement au game over, `commit()` immédiat ; limite écrite dans G3 | force-stop puis relance après un game over |
| Préférence corrompue (mauvais type) | faible / moyenne | `runCatching` + valeur par défaut sur toutes les lectures | non testé sur appareil ; revue de code |
| Étoile filante : coût de dessin | faible / faible | quelques lignes et cercles, sans état ; pas de nouvelle allocation | observation ; `dumpsys gfxinfo` |
| Écran très haut (> 900 u) ou très large : invariant de joignabilité hors domaine | faible / faible | précondition écrite (h ≤ 900 u) ; listes de tests 640–900 u | test paramétré |
| Le verrouillage portrait est ignoré sur grand écran Android 12+ | faible / faible | accepté ; le jeu s'adapte de toute façon à la taille | non vérifié |
| Le téléphone se déconnecte / appels entrants pendant les essais | élevée / moyenne | refaire les essais quand il est disponible ; ne pas déclarer non vérifié ce qui n'a pas été vu | rapport final |
| Rétrograder v3 → v2 échoue ou efface les réglages | moyenne / faible | `adb install -r -d` (downgrade autorisé) ; une désinstallation efface les préférences | noté dans le CHANGELOG |
| Écritures de préférences bloquantes (`commit()` sur le fil principal) | faible / faible | une seule écriture par record ; volume minuscule | — |

## Exigences non fonctionnelles

* **Performance** : boucle `withFrameNanos`, `dt` borné à 0,05 s, particules ≤ 260. Les allocations
  restantes du rendu v2 (`Path`, `Brush` par image) sont une dette connue, pas une régression v3.
  Mesure : `dumpsys gfxinfo` ou observation visuelle ; la cadence de `BufferQueueProducer` (~60 i/s)
  est un indice.
* **Sécurité et vie privée** : aucune permission réseau ; aucune donnée envoyée ; préférences
  locales uniquement ; `android:allowBackup="false"` (pas de sauvegarde cloud des préférences).
* **Taille** : APK de debug ≈ 8,75 Mo, aucun asset ajouté.
* **Compatibilité** : `minSdk 24`, `targetSdk 34`, portrait, écran de 720 × 1600 testé.
* **Retour arrière** : réinstaller l'APK v2 conservé (`androidharness/jetpack-runner-debug.apk`
  ancienne copie ou dépôt GitHub, commit précédent) avec
  `adb install -r -d jetpack-runner-debug.apk` (`-d` autorise la baisse de versionCode). Une
  désinstallation efface les préférences ; une mise à jour ne les efface pas.

--------------------------------------------------------------------------------

## Ressources additionnelles

* [MainActivity.kt](../../app/src/main/java/com/example/jetpackrunner/MainActivity.kt) — état, boucle, interface.
* [GameRules.kt](../../app/src/main/java/com/example/jetpackrunner/GameRules.kt) — règles pures + transitions.
* [GameRulesTest.kt](../../app/src/test/java/com/example/jetpackrunner/GameRulesTest.kt) — 21 tests JUnit.
* [GameRender.kt](../../app/src/main/java/com/example/jetpackrunner/GameRender.kt) — dessin Canvas.
* [GameModel.kt](../../app/src/main/java/com/example/jetpackrunner/GameModel.kt) — types.
* [README.md](../../README.md) — description du jeu, build, tests.
* [CHANGELOG.md](../CHANGELOG.md) — historique 1.2.0.
* [Rapports de revue](../egm/) — zoom-out, compréhension, critique (design, structure, style), synthèse, résolution.
* Captures : [menu](../../../evidence/jetpack-menu-v2.png), [jeu](../../../evidence/jetpack-play-v2.png),
  [game over](../../../evidence/jetpack-gameover.png).
* Journal de build : `androidharness/jp-build10.log` (BUILD SUCCESSFUL, 21 tests).

## Améliorations futures

* Missions et boutique (style Jetpack Joyride).
* Mode déterministe pour les tests d'écran.
* Traduction anglaise.
* Musique de fond.
* Supprimer les allocations par image du rendu v2 (`Path`, `Brush`).

--------------------------------------------------------------------------------

## Detailed Implementation Plan (état réalisé)

Cette section garde le plan initial ; les écarts sont notés dans le relevé de résolution.

### Fichiers créés ou modifiés

1. `GameRules.kt` (créé) — objet pur, 14 constantes, 14 fonctions : courbes, tirage d'ouverture,
   score, combo, bornes, collision (deux formes), cadence de bouclier, transitions d'état.
2. `GameRulesTest.kt` (créé) — 21 tests JUnit 4, dont les tests de simulation de joignabilité.
3. `MainActivity.kt` (modifié) — appels à `GameRules`, `BackHandler` + `nextState`, calques avec
   puces SON / VIBRATIONS (menu et pause), bouton MENU dans PAUSE, écran allumé, lectures
   défensives, `commit()` du record, descriptions d'accessibilité du bouton pause (« Pause » /
   « Reprendre »), zones tactiles ≥ 48 dp pour la pause et les puces.
4. `GameRender.kt` (modifié) — `drawShootingStar` (finition optionnelle) ; `Paint` des textes
   flottants créé une seule fois.
5. `AndroidManifest.xml` (modifié) — `android:screenOrientation="portrait"`, `allowBackup="false"`.
6. `app/build.gradle.kts` (modifié) — `versionCode = 2`, `versionName = "1.2.0"`,
   `testImplementation("junit:junit:4.13.2")`.
7. `README.md` (réécrit), `docs/CHANGELOG.md`, `docs/designs/jetpack-runner-v3.md`, `docs/egm/*.md`.
8. `androidharness/jetpack-runner-debug.apk` (copie de l'APK construit).

### Vérification

* **Compilation** : `gradlew testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL (17/12 21:52).
  APK : `app/build/outputs/apk/debug/app-debug.apk`, 8 748 560 octets.
* **Tests** : 21 tests, 0 échec, 0 erreur (`TEST-com.example.jetpackrunner.GameRulesTest.xml`).
* **Installation / essais d'écran** : voir le rapport final ; dépend de la connexion du téléphone
  et des interruptions (appels entrants).
* **Critère d'acceptation** : G1–G6 écrits ci-dessus ; ce qui n'a pas pu être vérifié sur le
  téléphone est nommé comme tel.

--------------------------------------------------------------------------------

*Drafted with EGM — révisé après revue Goldfish (v3.1)*
