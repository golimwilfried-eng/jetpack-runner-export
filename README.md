# Jetpack Runner — Neon City

Jeu **endless runner** (style Jetpack Joyride) pour Android, entièrement dessiné avec **Jetpack Compose Canvas** — aucune image externe, aucun moteur tiers.

Version **1.3.0** (versionCode 3) — itération de conception v3 + pression du doigt + atelier « mon PNG ».

## Gameplay

- **Contrôle** : maintiens l'écran pour voler avec le jetpack, relâche pour retomber.
- **Pression du doigt** : la poussée s'adapte à la force de l'appui — facteur 0,5 pour un appui
  léger, 1 pour un appui fort (poussée et vitesse max de montée). Une jauge cyan (en bas de
  l'écran) montre la force en cours ; la flamme et la traînée suivent. Si le capteur ne fournit
  aucune pression (0 ou NaN), le jeu se comporte comme avant : pleine poussée.
- **Mon PNG et équipements** : menu → « ÉQUIPEMENT & MON PNG » ouvre l'atelier. On y choisit une
  image PNG de son choix (sélecteur de photos Android), on voit l'aperçu, et on ajoute ou retire
  cinq équipements autour de l'image : **casque, lunettes, écharpe, réacteur, antenne**. Le PNG est
  copié dans le dossier privé de l'application ; les choix sont mémorisés.
- Le héros est borné par le plafond et le sol (**seuls les portails laser tuent**).
- **Portails laser** : deux barres magenta avec une ouverture ; il faut passer dans l'ouverture.
  La vitesse monte de 140 à 250 u/s, l'ouverture rétrécit de 250 à 192 u, l'espacement de 255 à 230 u.
- **Pièces** : rangées ondulées ; chaque pièce enchaînée monte le **combo** (×1 … ×9) et rapporte 10 × combo points ; le combo retombe après 2,2 s sans pièce.
- **Orbe de bouclier** (cyan) : absorbe un impact laser (7 s d'aura, disparaît après l'impact).
- **Score** : distance × 0,1 + points des pièces. Le **meilleur score** est conservé localement.
- **Écrans** : menu, jeu, pause, game over, rejouer / menu.
- **Confort** : réglages SON et VIBRATIONS (mémorisés), bouton Retour → pause, écran allumé pendant la partie, portrait verrouillé.
- **Feel** : flamme animée + traînée de particules, explosions, tremblement d'écran, flash, vibrations, sons courts (ToneGenerator, silencieux si indisponible), aide au premier lancement, étoile filante.

## Direction artistique — Neon City

Ciel nocturne en dégradé, étoiles scintillantes, lune, deux rangées d'immeubles en parallaxe avec fenêtres allumées et arêtes néon cyan/magenta, sol à grille de perspective et marquages défilants, portails laser magenta avec halo et émetteurs, pièces dorées pulsantes, héros bleu (casque, lunettes, antenne, écharpe) avec réacteur et flamme.

## Structure du code

| Fichier | Rôle |
|---|---|
| `app/src/main/java/com/example/jetpackrunner/MainActivity.kt` | activité, état Compose, boucle `withFrameNanos`, entrées, HUD, calques menu/pause/game over, réglages, écran allumé |
| `app/src/main/java/com/example/jetpackrunner/GameRules.kt` | module pur sans Android : formules, collision, combo, bornes, table de transition d'état |
| `app/src/main/java/com/example/jetpackrunner/GameRender.kt` | dessin Canvas (ciel, ville, sol, portails, pièces, héros, héros PNG + équipements, particules, textes, étoile filante) |
| `app/src/main/java/com/example/jetpackrunner/AvatarStore.kt` | copie / lecture / suppression du PNG choisi dans le stockage privé de l'appli |
| `app/src/main/java/com/example/jetpackrunner/GameModel.kt` | types (`GameState`, `Obstacle`, `Coin`, `ShieldOrb`, `Particle`, `FloatText`) |
| `app/src/test/java/com/example/jetpackrunner/GameRulesTest.kt` | 24 tests JUnit 4 des règles (dont simulation de joignabilité et pression du doigt) |
| `app/src/main/java/com/example/jetpackrunner/ui/theme/Theme.kt` | thème Material 3 |
| `app/src/main/res/drawable/ic_launcher*.xml` | icône vectorielle du héros |
| `docs/designs/jetpack-runner-v3.md` | conception v3 (revue Goldfish / EGM) |
| `docs/egm/` | rapports de revue et relevé de résolution |
| `docs/CHANGELOG.md` | historique des versions |

## Compiler et tester

Prérequis : JDK 17, Android SDK platform 34 + build-tools 34.0.0.

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
# APK : app/build/outputs/apk/debug/app-debug.apk
```

Sur le poste de développement (Windows, Gradle 8.2 installé localement, `JAVA_HOME` sur JDK 17) :

```powershell
gradle.bat --console=plain testDebugUnitTest assembleDebug
```

Résultats du 18/12/2026 : BUILD SUCCESSFUL, **24 tests, 0 échec**.

La configuration de signature `debug` pointe sur `debug.keystore` (clé de debug locale, mot de passe `android`) afin que le build fonctionne sans écrire dans `~/.android`.

## Installer sur un téléphone

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Sur le Xiaomi de test, MIUI refusait `adb install` (`INSTALL_FAILED_USER_RESTRICTED`) : l'APK a été installé par le menu « MISE À JOUR » du gestionnaire de paquets, depuis `/sdcard/Download/jetpack-runner.apk`.
Pour revenir à une version précédente : `adb install -r -d ancien.apk` (`-d` autorise la baisse de versionCode) — une désinstallation efface les préférences locales.

## Notes

- `minSdk 24`, `targetSdk 34`, Kotlin 1.9.20, Compose UI 1.6.0 / Material3 1.2.0, AGP 8.2.0.
- Tout le rendu est vectoriel — aucun asset binaire.
- Limites connues : le rendu v2 alloue encore quelques `Path`/`Brush` par image (dette) ; l'invariant de joignabilité suppose un écran de hauteur ≤ 900 u et un héros partant de l'arrêt au centre de l'ouverture précédente ; le verrouillage portrait peut être ignoré par Android 12+ sur grand écran ; `best` est écrit au game over seulement.
