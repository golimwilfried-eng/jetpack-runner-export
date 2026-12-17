# Jetpack Runner

Jeu endless runner style Jetpack Joyride construit entièrement avec Jetpack Compose Canvas.

## Gameplay

- **Contrôle** : Maintenez n'importe où sur l'écran pour activer le jetpack et monter. Relâchez pour laisser la gravité vous faire descendre.
- **Joueur** : Reste près du côté gauche, avance automatiquement.
- **Obstacles** : Tuyaux qui défilent de droite à gauche. La vitesse augmente progressivement.
- **Pièces d'or** : Donnent 100 points bonus quand collectées.
- **Score** : Augmente avec la distance parcourue et les pièces collectées.
- **Collision** : Toucher un obstacle ou les bords de l'écran termine la partie.

## Structure

- `settings.gradle.kts` — paramètres et modules du projet racine.
- `build.gradle.kts` — build racine (plugins Android et Kotlin).
- `app/build.gradle.kts` — module application (Compose, dépendances).
- `app/src/main/AndroidManifest.xml` — manifeste Android.
- `app/src/main/java/com/example/jetpackrunner/MainActivity.kt` — jeu complet (Canvas, game loop, physique, collision).
- `app/src/main/java/com/example/jetpackrunner/ui/theme/Theme.kt` — thème Material 3 (clair / sombre).
- `app/src/main/res/values/strings.xml` — nom de l'application.
- `app/src/main/res/values/themes.xml` — thème Android.
- `app/src/main/res/drawable/ic_launcher.xml` — icône vectorielle.
- `app/src/main/res/drawable/ic_launcher_round.xml` — icône vectorielle ronde.
- `gradle.properties` — configuration AndroidX.
- `README.md` — ce fichier.

## Prérequis

- Android Studio (Giraffe ou plus récent recommandé)
- JDK 17
- SDK Android 34 (compileSdk 34, minSdk 24)

## Utilisation

Ouvrez le dossier `jetpack-runner` dans Android Studio, puis lancez l'application sur un émulateur ou un appareil physique.

Ce projet n'est pas compilé ici : il contient uniquement les fichiers sources.

## Détails techniques

Le jeu utilise :
- **Canvas Compose** pour le rendu 2D (background parallax, joueur, obstacles, pièces)
- **InfiniteTransition** pour les animations continues (flammes du jetpack, pulsation des pièces, scrolling)
- **Game loop** via `LaunchedEffect` à ~60 FPS
- **Physique simple** : gravité + force jetpack constante
- **Détection de collision** : rectangles pour obstacles, distance circulaire pour pièces
- **États de jeu** : MENU → PLAYING → GAME_OVER → RETRY
- **Difficulté progressive** : vitesse, gravité et force du jetpack augmentent avec la distance
