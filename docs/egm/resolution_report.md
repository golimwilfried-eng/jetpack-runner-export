# Relevé de résolution — revue Goldfish de Jetpack Runner v3

**Date :** 17/12/2026 — **Statut :** révision v3.1 de la conception + code v1.2.0.

Chaque constat Blocker/Major est classé : **CORRIGÉ (conception)**, **CORRIGÉ (code + test)** ou
**ACCEPTÉ** avec justification.

## Blockers

### D-1 — Preuve de joignabilité fausse
**Décision : CORRIGÉ (conception + code + tests).**
- L'invariant n'affirme plus « toujours joignable depuis n'importe quel état » mais : *depuis l'arrêt
  au centre de l'ouverture précédente, l'ouverture suivante est atteignable dans le temps libre*.
- Le temps libre est dérivé : `(spacing + 1 u) / speed` (bord de fuite du portail 1 → bord d'attaque
  du portail 2).
- Le déplacement est **simulé pas à pas** (dt = 1/240 s) avec la poussée 4000, le plafond 900, la
  gravité 2100, le plafond de chute 1250 — plus de « borne supérieure ».
- Réglages durcis : vitesse max **250 u/s** (au lieu de 275) et espacement plancher **230 u** (au
  lieu de 200). Pire cas (h = 900 u, run = 20 000) : requis 623,5 u ; montée simulée ≈ 730 u,
  descente ≈ 783 u → marge ≥ 5 % (vérifiée par test).
- Tests : `reachableFromRestAtCentreForPhoneHeights` (h = 640…900 u),
  `reachableFromRestKeepsAtLeastFivePercentMarginAtWorstCase`.
- Limite écrite : en arrivant à contre-sens à pleine vitesse, l'ouverture n'est pas toujours
  atteignable ; le document le dit et ne le promet pas.

### Y-1 — Spécification d'état contradictoire
**Décision : CORRIGÉ (conception + code + tests).**
- Une **table canonique** remplace les listes divergentes : MENU+START→PLAYING ;
  PLAYING+PAUSE/BACK/BACKGROUND→PAUSED ; PAUSED+RESUME/RESTART→PLAYING ; PAUSED+BACK/MENU→MENU ;
  PLAYING+GAME_OVER→GAME_OVER ; GAME_OVER+RESTART→PLAYING ; GAME_OVER+MENU/BACK→MENU.
- Les transitions sont réalisées par `GameRules.nextState(state, action)` (fonction pure) ; le
  `BackHandler` et l'observateur `ON_STOP` l'appellent. Le mot « réversible » est supprimé.
- Décision UX : **PAUSED + BACK → MENU** (et bouton MENU ajouté dans PAUSE) — un chemin de sortie
  existe depuis chaque écran ; « aucun état n'est un cul-de-sac » est testé
  (`everyStateHasAnExitPathBackToMenu`).
- Tests : `stateTransitionsCoverTheSevenJourneys`, `impossibleActionsAreIgnored`,
  `everyStateHasAnExitPathBackToMenu`.

## Majors

| Constat | Décision et preuve |
|---|---|
| D-2 / S-1 risques et limites absents | **CORRIGÉ (conception)** : section « Risques et limites » avec table Risque / Probabilité-Impact / Mitigation / Vérification ; rollback déplacé là. |
| D-3 alternatives n'évaluent pas l'architecture | **CORRIGÉ (conception)** : alternatives C (tests instrumentés vs JUnit), D (DataStore vs SharedPreferences), E (agent du téléphone) ajoutées. |
| D-4 / ZO-1 transitions sans propriétaire testable | **CORRIGÉ (code + tests)** : `GameRules.nextState` + `GameAction` ; utilisée par Retour et ON_STOP ; 5 tests de transition. |
| D-5 / ZO-2 invariants hors module pur | **CORRIGÉ (code + tests)** : `clampPlayerY`, `nextCombo`, `coinGain` borné, `hitsObstacle` vivent dans `GameRules` ; la boucle les appelle. |
| D-6 G5 « aucune allocation lourde » déjà faux | **CORRIGÉ (conception + petit code)** : G5 devient « aucune **nouvelle** allocation lourde introduite par la v3 » ; le `Paint` des textes flottants est créé une fois ; dette v2 (Path/Brush) écrite ; mesure = `dumpsys gfxinfo`, BufferQueue n'est qu'un indice. |
| D-7 Back depuis PAUSED sans sortie | **CORRIGÉ (code)** : PAUSED + BACK → MENU ; bouton MENU ajouté à l'écran PAUSE. |
| D-8 `apply()` vs force-stop ; G3 contradictoire ; booléens non protégés | **CORRIGÉ (code)** : `commit()` pour `best` ; G3 recentré sur « écrit au game over » ; `runCatching` sur **toutes** les lectures (`best`, `tutorial_seen`, `sound_on`, `haptics_on`). Limite « tué en cours de partie = record non conservé » écrite. |
| S-3 architecture v3 absente du plan technique | **CORRIGÉ (conception)** : section « Architecture proposée (v3) » avec schéma (MainActivity ↔ GameRules ↔ tests, SharedPreferences, GameRender). |
| S-4 / ZO-8 / N-1 / N-2 invariants 1 et 6 contradictoires | **CORRIGÉ (conception)** : trois monotonies distinctes ; condition d'ouverture et condition d'impact séparées. |
| ZO-4 / Y-8 README faux | **CORRIGÉ** : README réécrit (portails laser, 10 × combo, sol/plafond sans danger, PAUSE, tests, version 1.2.0). |
| Y-2 / Y-7 jargon, vocabulaire flottant | **CORRIGÉ (conception)** : glossaire (portail laser, ouverture, bouton Retour, calque, HUD, u, run, ADB, uiautomator) ; un terme par concept. |
| Y-3 unités fausses, `run` avant définition | **CORRIGÉ (conception)** : glossaire, exemple travaillé (u = 2 → 250 u = 500 px ; 140 u/s = 280 px/s), tableau complet. |
| Y-5 / N-7 numérotation v3 / 1.2.0 | **CORRIGÉ (conception)** : paragraphe « v3 = itération de conception, version publique 1.2.0, versionCode 2 » ; explication versionCode/versionName. |
| Y-6 « réinstallation » non calibrée | **CORRIGÉ (conception)** : dit « arrêt forcé + mise à jour (installation par-dessus) » ; une désinstallation efface les préférences ; pas de restauration cloud (`allowBackup=false`). |
| comp 3 / 4 / 5 bornes, accélération, naissance | **CORRIGÉ (conception)** : 0,9 r défini et implémenté (`clampPlayerY`) ; simulation réelle ; règle de naissance et temps libre écrits. |
| comp 6 tutoriel / `tutorial_seen` | **CORRIGÉ (conception)** : CUJ 1 — message affiché jusqu'au premier appui sur l'écran de jeu ; clé écrite au premier `resetGame()`. |
| comp 7 / Y-6 lectures booléennes non protégées | **CORRIGÉ (code)** : `runCatching` partout ; valeur de mauvais type attrapée. |
| comp 8 Q1 sans protocole | **CORRIGÉ (conception)** : protocole 3 essais, relevé uiautomator avant/après, ne pas conclure d'un échec isolé. |
| S-2 titres de fin en H3 | **CORRIGÉ (conception)** : passés en `##`. |
| ZO-3 / S-5 détails d'implémentation, titre anglais | **PARTIELLEMENT ACCEPTÉ** : le plan détaillé reste en fin de document (titre français « Plan d'implémentation détaillé ») pour garder la traçabilité ; la partie haute (1–257) reste au niveau architecture. |
| ZO-5 / N-6 zones tactiles, écran allumé, descriptions | **CORRIGÉ (code)** : pause et puces ≥ 48 dp ; `contentDescription` seulement sur le bouton pause iconique (« Pause » / « Reprendre ») ; écran allumé = PLAYING ou PAUSED seulement ; portrait verrouillé, limite grand écran écrite. |
| ZO-6 / N-8 / Y-12 étoile filante, mots subjectifs | **ACCEPTÉ** : finition optionnelle sans état, marquée comme telle ; critères G5 rendus observables. |
| N-4 `allowBackup=true` | **CORRIGÉ (code)** : `android:allowBackup="false"`. |
| N-5 / comp 14 rollback incomplet | **CORRIGÉ (conception)** : `adb install -r -d`, perte des préférences si désinstallation. |
| comp 9 reprise / MENU non décrits | **CORRIGÉ (conception)** : table canonique ; la reprise ne réinitialise rien, MENU ne réinitialise rien. |
| comp 10 largeur / portées absentes | **CORRIGÉ (conception)** : ajoutées au tableau (16 u ; rayon + 18 u ; rayon + 20 u). |
| comp 11 unités px vs u | **CORRIGÉ (conception)** : convention écrite ; les symboles de la boucle sont en px, les formules de `GameRules` prennent `u`. |
| comp 12 / G3 double énoncé | **CORRIGÉ (conception)** : écrit au game over uniquement. |
| comp 13 / EGM non défini | **PARTIELLEMENT ACCEPTÉ** : glossaire complété ; le détail EGM est dans `docs/egm/` et le README du paquet. |
| ZO-7 / N-3 `hitsObstacle` 7 flottants ; « pour tout h » | **CORRIGÉ** : surcharge prenant l'`Obstacle` utilisée par la boucle (`hitsObstacle(px, py, r, o)`) ; précondition `h ≥ gapH` écrite ; tests sur h = 640…900 u. |
| ZO-9 / artefacts de revue | **ACCEPTÉ** : rapport consolidé + relevé de résolution conservés (trace demandée par l'utilisateur). |

## Nits

Tous les Nits sans ligne ci-dessus sont traités dans la révision (table unique, glossaire, numérotation,
`allowBackup`, `-d`, etc.) ou explicitement acceptés (étoile filante optionnelle, plan détaillé gardé).

## Vérifications exécutées après résolution

* `gradlew testDebugUnitTest assembleDebug` → **BUILD SUCCESSFUL** (17/12/2026 21:52).
* **21 tests JUnit, 0 échec, 0 erreur** (`app/build/test-results/testDebugUnitTest/TEST-com.example.jetpackrunner.GameRulesTest.xml`).
* APK : `app/build/outputs/apk/debug/app-debug.apk`, 8 748 560 octets, `versionCode=2`, `versionName=1.2.0`.

## Vérifications sur le téléphone (18/12/2026, ~06:00–06:30)

* **Installation réussie** de la version 1.2.0 (versionCode 2) : d'abord un conflit de signature
  (un petit paquet de 21 Ko, signé par une autre clé, avait remplacé l'appli le 17/12 à 21:44) →
  désinstallation puis installation. Mise à jour du build 06:24 par-dessus, sans perte des
  préférences (BEST 57 conservé).
* **Écrans relevés par `uiautomator`** : MENU (titre, MEILLEUR SCORE 57, JOUER, SON : OUI,
  VIBRATIONS : OUI) ; PLAYING (SCORE qui monte, bouton décrit « Pause ») ; PAUSE (score conservé,
  REPRENDRE / RECOMMENCER / MENU, puces) ; GAME OVER (score 57, ★ NOUVEAU RECORD ★, REJOUER, MENU).
* **Essais** : SON → NON persiste après arrêt forcé puis relance ; JOUER démarre la partie ;
  maintenir fait monter le héros (capture : pixels bleus du héros à y ≈ 68–86 px, plafond) ;
  Pause → PAUSE ; REPRENDRE → la partie repart au score conservé ; **Retour depuis PLAYING → PAUSE** ;
  **Retour depuis PAUSE → MENU** ; REJOUER relance ; MENU revient au menu ; BEST 57 persiste après
  arrêt forcé.
* **Non vérifié** : bouclier, combo (pas de relevé reproductible) ; vibration coupée ; écran allumé.
* **Aléa ADB confirmé** : un même appui `input tap` sur un bouton Compose est parfois ignoré
  (REJOUER a échoué 4 fois puis réussi) → protocole Q1.

## Non vérifié / limites de la passe

* Bouclier, combo, bandeau de bouclier : non observés de façon reproductible sur le téléphone
  (couverts seulement par les tests de règles pour le combo).
* Pas de re-revue Goldfish de la v3.1 : les corrections sont vérifiées par les tests et la lecture
  du document, pas par un nouveau reviewer à contexte neuf.
* Pas d'étape 8 (Intermediate Zoom Out) ni 9 (Implementation Readiness) exécutée formellement ; le
  reviewer design a couvert une partie de la readiness.
