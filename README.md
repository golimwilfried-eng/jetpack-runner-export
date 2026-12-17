# Jetpack Runner — Neon City

Jeu **endless runner** (style Jetpack Joyride) pour Android, entièrement dessiné avec **Jetpack Compose Canvas** — aucune image externe, aucun moteur tiers.

## Gameplay

- **Contrôle** : maintiens l'écran pour voler avec le jetpack, relâche pour retomber.
- **Le héros** est borné par le plafond et le sol ; seuls les **portails laser** sont mortels.
- **Pièces** : rangées ondulées à attraper ; chaque pièce enchaînée monte le **combo** (×2 … ×9) et rapporte 10 × combo points.
- **Orbe de bouclier** (cyan) : absorbe un impact laser.
- **Difficulté progressive** : la vitesse augmente, les portails se rapprochent et leur passage se réduit.
- **Score** : distance × 0,1 + points des pièces. Le **meilleur score** est conservé (SharedPreferences).
- **Écrans** : menu, jeu, pause (bouton II ou mise en pause automatique en arrière-plan), game over, rejouer / menu.
- **Feel** : flamme animée + traînée de particules, explosions, tremblement d'écran, flash, vibrations, sons courts (ToneGenerator, silencieux si indisponible), aide au premier lancement.

## Direction artistique — Neon City

Ciel nocturne en dégradé, étoiles scintillantes, lune, deux rangées d'immeubles en parallaxe avec fenêtres allumées et arêtes néon cyan/magenta, sol à grille de perspective et marquages défilants, portails laser magenta avec halo et émetteurs, pièces dorées pulsantes, héros bleu (casque, lunettes, antenne, écharpe) avec réacteur et flamme.

## Structure du code

| Fichier | Rôle |
|---|---|
| `MainActivity.kt` | activité, état du jeu, boucle `withFrameNanos`, physique, collisions, entrées, HUD, menus |
| `GameModel.kt` | types (`GameState`, `Obstacle`, `Coin`, `ShieldOrb`, `Particle`, `FloatText`) |
| `GameRender.kt` | fonctions de dessin Canvas (ciel, ville, sol, portails, pièces, héros, particules, textes) |
| `ui/theme/Theme.kt` | thème Material 3 |
| `res/drawable/ic_launcher*.xml` | icône vectorielle du héros |

## Compiler

Prérequis : JDK 17, Android SDK platform 34 + build-tools 34.0.0.

```bash
./gradlew :app:assembleDebug
# APK : app/build/outputs/apk/debug/app-debug.apk
```

La configuration de signature `debug` pointe sur `debug.keystore` (clé de debug locale, mot de passe `android`) afin que le build fonctionne sans écrire dans `~/.android`.

## Notes

- `minSdk 24`, `targetSdk 34`, Kotlin 1.9.20, Compose BOM implicite (ui/material3 1.6.0 / 1.2.0), AGP 8.2.0.
- Tout le rendu est vectoriel — aucun asset binaire.
