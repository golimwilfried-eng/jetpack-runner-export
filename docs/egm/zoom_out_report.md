# Zoom-Out Review — Jetpack Runner v3 (« fiabilité, règles vérifiables et finition »)

**Mode :** REVIEW · Initial Zoom Out, Stage 5
**Standard :** `zoom-out-standard.md`
**Cible :** `docs/designs/jetpack-runner-v3.md` (fichier complet)
**Lecture de référence :** `MainActivity.kt`, `GameRender.kt`, `GameModel.kt`, `app/build.gradle.kts`, `README.md`
**Reviewer :** Goldfish `egm-zoom-out` (contexte neuf, lecture seule) — lancé via l'outil `subagent` (l'outil `egm_reviewer` du greffon dsh-egm échoue dans ce Harness : `ctx.subagents.list is not a function`).

**Verdict global :** passe la suffisance du contexte (§0). Aucun Blocker. 4 Major, 5 Nit. La conception est bien ancrée, les non-objectifs sont clairs, et la plupart des « nouveautés » réutilisent à juste titre les API Android/Compose existantes. Le principal écart : la seconde moitié devient une spécification d'implémentation alors que l'objectif central de fiabilité (G1) n'a aucun pendant structurel testable, et la frontière `GameRules` couvre des formules plutôt que les invariants qu'elle prétend prouver.

---

### ZO-1 — G1 (« transitions fiables ») n'a ni mécanisme pur ni test

- **Sévérité :** Major
- **Portée :** Objectifs G1, « Modèle d'état », « Invariants à prouver », plan §1 `GameRules.kt` et §6 `GameRulesTest.kt`.
- **Raison de simplicité :** G1 promet que chaque transition est déclenchée par une action précise et qu'« aucun de ces chemins ne doit laisser l'application coincée », alors que le module pur proposé ne contient que des aide-numériques et que la liste de tests ne contient aucun test de transition. Les transitions restent des affectations `gameState = …` dispersées entre les rappels des nappes, `pauseGame()`/`endGame()`, le `BackHandler` et l'observateur `ON_STOP` de `MainActivity.kt` (l. 583–597). La seule preuve offerte est le scénario ADB/UI, que le document dit lui-même peu fiable (Q1). Le problème le plus fragile reste donc non vérifié, alors que l'arithmétique triviale reçoit dix tests.
- **Simplification suggérée :** (a) ajouter une petite fonction pure de transition `(GameState, Action) -> GameState` (ou `GameState?`) couvrant les sept actions de G1, utilisée par les boutons, `BackHandler` et `ON_STOP`, avec 5–8 tests JVM ; ou (b) abandonner explicitement la prétention « prouvé » pour G1 et dire que les transitions sont vérifiées à la main. L'option (a) est petite (4 états, ~7 événements) et supprime la logique de transition dupliquée.

### ZO-2 — La frontière `GameRules` coupe les invariants qu'elle prétend prouver

- **Sévérité :** Major
- **Portée :** G2, « Invariants à prouver » §2–§8, plan §1, §6, et `MainActivity.kt` (l. 183–187, 254–264, 388–396, 412–414).
- **Raison de simplicité :** Plusieurs invariants de G2 restent dans la boucle Compose et hors du module pur ; les tests peuvent être verts pendant qu'un invariant régresse :
  - « Le plafond et le sol ne tuent pas » est réalisé par les bornes de `MainActivity.kt:254–264` ; aucune fonction `GameRules` n'en est propriétaire et aucun test listé ne le couvre.
  - « Le combo culmine à 9 » est le `min(9, combo + 1)` de `MainActivity.kt:412` ; `coinGain(combo) = 10 * combo` ne plafonne pas, donc `coinGainFollowsCombo` ne peut pas vraiment vérifier le plafond. L'expiration du combo et l'absorption par le bouclier sont aussi dans la boucle.
  - L'invariant 2 dit « pour tout h d'écran », mais `gapTop` utilise `max(0f, screenH − gapH)` ; il ne tient que si `h ≥ gapH`. `gapTopStaysOnScreen` ne teste qu'un seul `h = 800u`, `gapH = 192u`. L'invariant 3 (« toujours joignables ») n'est testé que pour `h = 800u` ; des écrans de ratio > 24:9 casseraient déjà la marge 786u > 808u. « Toujours » exige une précondition écrite ou une grille de tests sur plusieurs ratios.
  - G2 promet aussi « un héros dans l'ouverture ne l'est pas [touché] » : aucun test listé ne l'affirme (seuls les extrêmes sol/plafond le font).
- **Simplification suggérée :** Mettre dans des fonctions pures la logique que nomment les invariants (`clampPlayer`, `comboAfterPickup` / plafonnement dans `coinGain`, `absorbsShield`, etc.), ou réduire G2 à ce que les tests listés prouvent réellement. Paramétrer les tests de taille d'écran sur quelques couples `(w, h)` réalistes et écrire la précondition `h ≥ gapH`. Sans cela, l'objectif « règles vérifiables » n'est qu'un exercice d'extraction de formules.

### ZO-3 — « Detailed Implementation Plan » est une spécification d'implémentation : détail prématuré et duplication de code

- **Sévérité :** Major
- **Portée :** « Detailed Implementation Plan » (l. 258–354) : bloc de code `GameRules` complet, corps de `hitsObstacle`, extrait `BackHandler`, signature `drawShootingStar`, noms et pas des tests. Aussi la liste des champs de `resetGame()` et les constantes dupliquées entre le tableau « Règles de jeu » et les invariants.
- **Raison de simplicité :** À l'étape 5, la conception doit fixer les frontières, la propriété, les flux et les critères d'acceptation. Spécifier treize noms de constantes, des signatures, un prédicat à sept arguments, une lambda `BackHandler` littérale et chaque nom de test descend dans les mauvaises herbes ; cela duplique le code et les nombres déjà dans `MainActivity.kt` et dérivera silencieusement à la première retouche.
- **Simplification suggérée :** Garder le contrat : module JVM pur avec aléa injecté, quelles formules/invariants il possède, quels sites de la boucle doivent l'appeler, critères d'acceptation. Déplacer le Kotlin concret, les noms et la liste des tests vers la phase d'implémentation ou un fichier de plan séparé.

### ZO-4 — Le plan README (« ajouter la section v3 ») laisse du contenu déjà faux, donc G6 ne peut pas être atteint

- **Sévérité :** Major (correction peu coûteuse)
- **Portée :** G6, plan §7, `README.md` (l. 7–49).
- **Raison de simplicité :** Le README courant est factuellement périmé par rapport à la base v2 : « Pièces d'or : Donnent 100 points bonus » vs 10 × combo ; « Toucher un obstacle ou les bords de l'écran termine la partie » vs seuls les lasers tuent et sol/plafond sont sûrs ; « InfiniteTransition » vs boucle `withFrameNanos` ; « MENU → PLAYING → GAME_OVER → RETRY » omet PAUSED ; « Ce projet n'est pas compilé ici » contredit le plan de build/installation ; la section Structure omet `GameModel.kt`, `GameRender.kt` et les tests.
- **Simplification suggérée :** Planifier une réécriture ciblée des puces périmées et de la structure (une passe), puis ajouter la v3. Garder l'entrée CHANGELOG.

### ZO-5 — Décisions ouvertes et cible d'accessibilité contradictoire au §2

- **Sévérité :** Nit
- **Portée :** G4, CUJ 6, plan §2 (« Réglages / Pause / Écran allumé / Accessibilité »).
- **Raison de simplicité :** Les interrupteurs dans PAUSE sont « optionnels… au minimum le menu » : décider. Si les deux, créer un petit composable partagé. Pour l'écran allumé : choisir une seule méthode. Zones tactiles : le plan dit « ≥ 48 dp » puis « puces 36–40 dp à vérifier » et le bouton pause icône fait ~40 dp : trancher pour 48 dp minimum (inclure la pause dans l'audit). Étiquettes : le texte visible fournit déjà la sémantique ; réserver `contentDescription` au bouton pause sans texte (« Pause » / « Reprendre »).

### ZO-6 — L'étoile filante est un ajout de périmètre (scope creep) connexe au problème racine

- **Sévérité :** Nit
- **Portée :** G5, « Rendu (ajouts v3) », plan §3.
- **Raison de simplicité :** L'énoncé du problème est fiabilité, testabilité, confort et hygiène de livraison ; l'étoile filante ne répond à aucun de ces points et n'a aucun critère mesurable, mais reçoit la même place dans G5. Si conservée, la marquer explicitement comme finition optionnelle à faire après G1–G6 ; réutiliser le motif `hash01` + `tick` de `drawSky` ; pas d'état supplémentaire.

### ZO-7 — Occasions de réemploi et de source unique de vérité dans l'API proposée

- **Sévérité :** Nit
- **Raison de simplicité :** `hitsObstacle(px, py, r, x, gapTop, gapH, width)` décompose le type `Obstacle` existant en sept flottants positionnels ; `Obstacle` est du Kotlin pur (seul `Particle` utilise `Color`) donc testable JVM : passer un `Obstacle` (et une boîte de joueur nommée) plutôt que la géométrie positionnelle. Des membres proposés n'ont ni test ni invariant : `DESIGN_WIDTH` inutilisé, `COIN_RADIUS`/`SHIELD_RADIUS` sont en fait des portées de ramassage, et `nextShieldRun`/`FIRST_SHIELD_RUN` ne sont pas testés : soit couvrir la cadence du bouclier, soit la laisser dans la boucle ; supprimer les constantes inutiles. Déclarer `GameRules` source unique de vérité et garder le tableau du document comme résumé dérivé.

### ZO-8 — L'invariant 6 énonce l'inverse de la règle de collision implémentée

- **Sévérité :** Nit
- **Portée :** « Invariants à prouver » §6, comparer à la formule du plan.
- **Raison de simplicité :** Le texte dit que le héros est touché si « … n'est pas entièrement dans l'ouverture : `pTop > gapTop` **et** `pBottom < gapTop + gapH` ». Cette condition signifie que le héros *est* dans l'ouverture (donc pas touché). Il faut lire : « Le héros est dans l'ouverture si `pTop > gapTop` et `pBottom < gapTop + gapH` ; il est touché si sa boîte croise le portail horizontalement et n'est pas dans l'ouverture » — conforme au `!(…)`. Restater aussi l'invariant 2 avec la précondition `h ≥ gapH`.

### ZO-9 — Artefacts de revue comme livrables versionnés (optionnel)

- **Sévérité :** Nit
- **Raison de simplicité :** Pour un jeu personnel de quatre fichiers sources, versionner chaque rapport Goldfish + rapport consolidé + décisions est de la surcharge de processus. Garder la conception et le CHANGELOG ; au plus un court relevé de décisions. À ignorer si une trace d'audit EGM est explicitement requise.

---

## Points confirmés (pas des constats)

- `BackHandler` : API standard correcte, `androidx.activity:activity-compose:1.8.2` déjà présent.
- Persistance : `SharedPreferences` `"jetpack_runner"` existe déjà ; garder `best`/`tutorial_seen` et ajouter `sound_on`/`haptics_on` par défaut `true` est rétro-compatible ; lectures défensives raisonnables.
- Cycle de vie : l'observateur `ON_STOP` existant est réutilisé, pas dupliqué.
- `LocalView.current` déjà disponible pour les vibrations ; à réutiliser pour l'écran allumé.
- `playTone` / `haptic` : bon point de passage unique pour les interrupteurs.
- Tests JUnit JVM + `GameRules` pur : bien dimensionnés.
- Q2 et Q3 : décisions saines. Non-objectifs et alternatives clairs.
- Aucune optimisation prématurée, abstraction spéculative ou impasse d'architecture trouvée. Aucune dépendance, aucun moteur, aucun asset ajouté.

**Ordre recommandé avant implémentation :** ZO-1 et ZO-2 (aligner la frontière pure/testable avec G1/G2), puis ZO-3 (ramener la conception à son altitude), puis ZO-4 (README), puis les Nits. Aucun Blocker n'empêche de continuer une fois ZO-1/ZO-2 résolus ou les prétentions G1/G2 restreintes à ce que les tests prouvent.
