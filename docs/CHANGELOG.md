# Journal des versions — Jetpack Runner

## 1.3.0 — pression du doigt + atelier « mon PNG » — 18/12/2026

### Ajouté

- **Poussée sensible à la pression du doigt** (`PointerInputChange.pressure`) : la poussée et la
  vitesse max de montée sont multipliées par un facteur de 0,5 (appui léger) à 1 (appui fort)
  (`GameRules.usablePressure`, `GameRules.thrustFactor`). Si le capteur ne fournit rien (0 ou NaN),
  facteur 1 : comportement inchangé.
- **Jauge de poussée** en bas de l'écran pendant le maintien (largeur = facteur), flamme et traînée
  proportionnelles à la pression.
- **Atelier « ÉQUIPEMENT & MON PNG »** (menu → atelier) : aperçu, bouton CHOISIR UN PNG
  (sélecteur de photos Android), CHANGER DE PNG, RETIRER, et cinq équipements autour de l'image :
  casque, lunettes, écharpe, réacteur (avec flamme), antenne. Choix et image mémorisés.
- `AvatarStore.kt` : copie du PNG choisi dans le stockage privé (`files/avatar.png`), lecture
  (`BitmapFactory` → `ImageBitmap`), suppression.
- `GameRender.drawPngHero(...)` : dessine le PNG (carré arrondi 2,7 r) avec les équipements cochés
  et l'aura de bouclier ; `drawPlayer(..., power)` pour le héros dessiné.
- 3 nouveaux tests (`usablePressure`, `thrustFactor`, appui léger < appui fort) → **24 tests**.

### Modifié

- `versionCode = 3`, `versionName = "1.3.0"`.
- `drawFloatTexts` réutilise un `Paint` unique (la promesse « pas de nouvelle allocation » est tenue).

### Essais sur le téléphone (18/12, ~07:10–07:25)

- 1.3.0 installée par-dessus 1.2.0 (mêmes préférences : BEST 1522 conservé).
- Atelier : CHOISIR UN PNG → sélecteur de photos → PNG de test choisi → l'aperçu l'affiche
  (pixels verts du test) ; CASQUE : OUI → NON ; RETOUR ; JOUER → le héros est le PNG (pixels verts
  dans la zone du héros, capture).
- Maintien (input swipe ADB, pression 1) : jauge pleine, héros au plafond.
- Arrêt forcé + relance : PNG toujours choisi (CHANGER DE PNG + RETIRER), CASQUE : NON conservé.
- Nettoyage : image de test retirée (RETIRER), CASQUE remis à OUI, PNG de test supprimé de Pictures.
- **Non vérifiable via ADB** : une pression intermédiaire (0,5) — `input swipe` envoie une pression
  pleine ; la modulation fine reste à essayer au doigt. Les tests JVM couvrent la logique.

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
