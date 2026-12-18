# Journal des versions — Jetpack Runner

## 1.2.0 — itération de conception v3 — 17/12/2026

### Ajouté

- `GameRules.kt` : module pur (sans Android) propriétaire des constantes, des formules de difficulté,
  du tirage des ouvertures, du score, du combo, des bornes plafond/sol, de la collision et de la
  **table de transition d'état** `nextState(state, action)`.
- `GameRulesTest.kt` : 21 tests JUnit 4 (courbes, ouvertures dans l'écran, joignabilité par
  simulation du déplacement réel depuis l'arrêt, collisions, plafond/sol, combo, transitions).
- Réglages persistants **SON** et **VIBRATIONS** (par défaut activés), présents dans le menu et
  l'écran pause.
- Bouton **Retour** : PLAYING → PAUSE ; PAUSE → MENU ; GAME_OVER → MENU.
- Bouton **MENU** sur l'écran PAUSE.
- Écran gardé allumé pendant la partie (PLAYING / PAUSED).
- Verrouillage portrait ; `allowBackup="false"`.
- Étoile filante (finition) ; `Paint` des textes flottants créé une seule fois.
- Documentation : conception v3, rapports Goldfish (EGM), relevé de résolution, ce journal.

### Modifié

- Équilibrage : vitesse max **250 u/s** (au lieu de 275), espacement plancher **230 u** (au lieu de
  200) — pour que l'ouverture suivante soit toujours joignable depuis l'arrêt au centre de la
  précédente, même sur un écran 21:9.
- `gapTop` tiré uniformément sur `[0, h − gapH]` (passage possible près du sol ou du plafond) ;
  premier portail après `run > 260`.
- Le plafond et le sol ne tuent plus (bornes `clampPlayerY`, vitesse remise à zéro à la borne).
- Combo plafonné à 9 (`nextCombo`, `coinGain` borné).
- Meilleur score écrit avec `commit()` (écriture immédiate) ; lectures de préférences protégées
  (`runCatching`).
- `versionCode = 2`, `versionName = "1.2.0"`.
- README réécrit (tuyaux → portails laser ; 100 points → 10 × combo ; bords → seuls les lasers tuent…).
- HUD : le bandeau SCORE / BEST est masqué sur l'écran MENU (le score de la dernière partie ne reste
  plus affiché en haut à gauche ; le menu affiche déjà « MEILLEUR SCORE »).

### Corrigé

- Impossible de passer au ras du sol (ouvertures limitées à 87 % de l'écran).
- Premier portail arrivant sans délai d'adaptation.
- Retour qui quittait l'application en pleine partie ; aucun chemin vers le menu depuis PAUSE.
- Son/vibrations impossibles à couper.

### Limites connues

- Le rendu v2 alloue encore des `Path` et des `Brush` par image (dette, non régressée).
- L'invariant de joignabilité suppose un écran de hauteur ≤ 900 u et un départ à l'arrêt au centre
  de l'ouverture précédente ; en arrivant à contre-sens à pleine vitesse, il ne tient pas toujours.
- `best` n'est enregistré qu'au game over : une application tuée en pleine partie ne conserve pas
  le record en cours.
- Le verrouillage portrait peut être ignoré par Android 12+ sur grand écran.

## 1.0.0 — itération de conception v2 « Neon City » — 17/12/2026

- Réécriture complète du jeu en Compose Canvas : décor néon en parallaxe, portails laser, pièces
  avec combo, orbe de bouclier, particules, secousse d'écran, flash.
- Écrans MENU / PAUSE / GAME OVER, meilleur score persistant, sons (ToneGenerator), vibrations.
- Build reproductible sur PC (Gradle 8.2, JDK 17), APK installé et essayé sur le Xiaomi de test.

## 1.0.0 — premier jet — 17/12/2026

- Jeu créé par l'agent AndroidHarness (modèle Harness) puis corrigé/compilé sur PC : ciel étoilé,
  collines, tuyaux, pièces, héros, game over, rejouer.
