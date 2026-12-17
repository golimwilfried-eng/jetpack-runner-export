# Stage 6 — Comprehension Test (Goldfish `egm-comprehension`)

Cible : `docs/designs/jetpack-runner-v3.md`, lignes 1–257 (version v3.0, avant révision).
Mode : REVIEW. Contexte : **aucun autre fichier lu** (test d'autonomie du document).
Reviewer : subagent à contexte neuf ; l'outil `egm_reviewer` du greffon dsh-egm échoue ici
(`ctx.subagents.list is not a function`), le lancement a donc été fait avec l'outil `subagent`.

## What this proposes

Jetpack Runner v3 is a reliability-and-polish release for the existing Android/Jetpack Compose
endless runner "Jetpack Runner — Neon City" (v2, still labelled version 1.0): same hold-to-thrust,
release-to-fall gameplay and Canvas-only rendering, but with explicit, dead-end-free state
transitions, rule invariants proven by JUnit tests, persistent sound and vibration settings,
Back-button pause, portrait lock, screen-on during play, a shooting-star flourish under a 60 fps /
260-particle budget, and clean delivery (versionCode 2, versionName 1.2.0, README, changelog,
design and review docs in `docs/`). It also closes defects observed in testing: unreachable
ground-touching laser gaps and an unadapted first portal, unreliable ADB-driven button taps, and
the inability to silence sound or vibration. It explicitly excludes new modes or obstacle types,
background music or audio files, English UI, store release and signing, and changes to
AndroidHarness or the GitHub repository.

## How the existing system works, per this document

The v2 game is a full-screen Compose `Box` containing a `Canvas` that reads Compose state (`tick`,
`distance`, `playerY`, lists) and redraws each frame, with a HUD column (score, best, combo, shield,
pause button) and menu / pause / game-over overlays stacked above it. `GameScreen` runs two
`LaunchedEffect`s: a permanent animation clock that increments `tick` and decays `shake`/`flash`,
and a game loop keyed on `gameState` that is active only in PLAYING; each frame (`withFrameNanos`,
`dt` capped at 0.05 s) it applies gravity/thrust physics, scrolls the world, spawns portals, coins
and shield orbs, tests collisions, and updates score and combo. Play is hold-on-screen to climb and
release to fall; states are MENU, PLAYING, PAUSED and GAME_OVER, with `resetGame()`, `endGame()`
and `pauseGame()` as the only described state helpers. Difficulty numbers are hard-coded in the
loop (speed 140→275 u/s, gap height 250→192 u, spacing 255→200 u, where `u = screen width / 360`),
best score and a tutorial flag live in `SharedPreferences`, v2 has no automated tests, and pressing
the phone Back button currently exits the app even mid-run while `ON_STOP` already pauses.

## Findings (aucun Blocker)

1. **Invariant 1 énonce l'inverse du tableau des règles** (Major). « speed, gapHeight, spacing sont
   croissants » alors que gapHeight et spacing décroissent. → Corrigé : trois énoncés distincts.
2. **Invariant 6 : négation inversée** (Major). La condition citée est celle « dans l'ouverture ». →
   Corrigé : « dans l'ouverture si … ; touché si croisement horizontal ET pas dans l'ouverture ».
3. **La borne 0,9 × rayon (position au sol / au plafond) n'est jamais définie** (Major). → Corrigé :
   ajoutée au tableau + invariant « sol et plafond sans danger » (`clampPlayerY`).
4. **La « majoration prudente » de joignabilité ne prouve rien** (Major). → Corrigé : invariant
   restreint « depuis l'arrêt au centre de l'ouverture », simulation du déplacement réel, marge ≥ 5 %.
5. **Le budget de temps de joignabilité repose sur une règle de naissance non écrite** (Major). →
   Corrigé : règle écrite (naissance à `largeur + 40 u` quand le précédent est à `largeur − spacing`),
   temps libre `(spacing + 1 u) / speed` dérivé dans le document.
6. **Cycle de vie du tutoriel absent ; clé `tutorial_seen` orpheline** (Major). → Corrigé : CUJ 1
   définit le message (affiché jusqu'au premier appui sur l'écran de jeu ; clé écrite au premier
   `resetGame()`).
7. **Lectures « défensives » : les booléens ne sont pas protégés** (Major). → Corrigé : `runCatching`
   sur toutes les lectures ; promesse de G3 recalibrée (valeur de mauvais type attrapée).
8. **La réponse de Q1 n'est pas un protocole actionnable** (Major). → Corrigé : protocole 3 essais,
   relevé uiautomator avant/après, ne pas conclure d'un échec isolé.
9. **Règles d'état : reprise et nettoyage de MENU non décrits ; G1 redondant** (Nit). → Corrigé :
   table canonique (PAUSED + RESUME → PLAYING sans remise à zéro ; MENU ne réinitialise rien).
10. **Largeur de portail et portées de ramassage absentes du tableau** (Nit). → Corrigé : ajoutées.
11. **Unités px vs unités de conception jamais dites** (Nit). → Corrigé : convention écrite dans le
    glossaire (`u = largeur/360`, `run = distance/u`), exemple travaillé.
12. **G3 « écrit à chaque nouveau record » vs invariant 8 « jamais en cours de partie »** (Nit). →
    Corrigé : écrit au game over, `commit()` ; perte si tué en partie écrite comme acceptée.
13. **Jargon Goldfish/EGM et « dépôt GitHub » non identifié** (Nit). → Corrigé : glossaire + lien
    vers le dépôt dans les ressources.
14. **Retour arrière sans chemin d'APK** (Nit). → Corrigé : chemin et commande `adb install -r -d`.

Tous ces points sont traités dans la révision v3.1 ; le détail figure dans
`resolution_report.md`.
