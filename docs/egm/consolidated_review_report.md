# Revue Goldfish consolidée — Jetpack Runner v3

**Date :** 17/12/2026
**Cible :** `docs/designs/jetpack-runner-v3.md` (v3.0, avant révision)
**Méthode :** Elephant-Goldfish Model (greffon `dsh-egm`, 0.3.1, installé dans le profil desktop).
L'outil `egm_reviewer` du greffon échoue sur ce Harness (`ctx.subagents.list is not a function`) ;
les reviewers ont été lancés avec l'outil `subagent` (contexte neuf, consigne stricte de lecture
seule, persona et standard lus depuis le paquet `dsh-egm`). Ce n'est donc pas l'isolation imposée
par le hôte (`egm-reviewer` preset) : limite à connaître.

**Reviewers (6 activations) :**

| Étape | Persona | Fichier |
|---|---|---|
| 5 — Initial Zoom Out | `egm-zoom-out` | `zoom_out_report.md` |
| 6 — Comprehension | `egm-comprehension` | `comprehension_report.md` |
| 7 — Critic | `egm-design`, `egm-structural`, `egm-style` | `critic_report.md` |

Pas d'étape 8 (Intermediate Zoom Out) ni 9 (Implementation Readiness) dans cette passe.

## Verdict

La conception de départ (v3.0) était lisible et bien ancrée dans le code v2, mais **deux Blockers**
et une trentaine de constats majeurs ont été relevés :

* **Blocker D-1 (design) — preuve de joignabilité fausse.** Une borne supérieure de déplacement
  était comparée à la distance à parcourir. Contre-exemple : partir du bas de l'ouverture 1 en
  chute maximale et devoir remonter dans l'ouverture 2 collée en haut.
* **Blocker Y-1 (style) — spécification d'état contradictoire.** G1, CUJ 4/5, le diagramme et
  « Entrées » ne disaient pas la même chose (transitions dupliquées, Retour absent par endroits,
  « réversible » faux).

Constats majeurs récurrents (recoupés entre reviewers) :

| Thème | Origine | Traitement |
|---|---|---|
| Transitions dispersées, sans propriétaire testable | ZO-1, D-4, Y-1 | `GameRules.nextState` + `GameAction` + tests, utilisée par Retour et ON_STOP |
| Invariants hors module pur (bornes, combo, bouclier) | ZO-2, D-5 | `clampPlayerY`, `nextCombo`, `coinGain` borné, `hitsObstacle` dans `GameRules` |
| Preuve de joignabilité | D-1, Y-4 | invariant restreint (départ à l'arrêt au centre), simulation pas à pas, réglages durcis, marge ≥ 5 % |
| Invariants 1 et 6 écrits à l'envers | ZO-8, S-4, Y-1, comp 1-2, N-1/N-2 | formule unique, texte corrigé |
| Pas de section Risques et limites | D-2, S-1 | ajoutée (table risque/mitigation/vérification) |
| Alternatives n'évaluent pas l'architecture | D-3 | alternatives C (tests), D (DataStore), E (agent du téléphone) |
| Architecture v3 absente du plan technique | S-3 | section « Architecture proposée (v3) » + schéma |
| README faux | ZO-4, Y-8 | README réécrit |
| Unités / glossaire / versions | Y-3, Y-5, Y-7, comp 3/5/10/11 | glossaire, exemple travaillé, numérotation |
| Persistance : `apply()` vs force-stop ; booléens non protégés | D-8, comp 7, Y-6 | `commit()` ; `runCatching` partout ; G3 recalibré |
| Back depuis PAUSED sans sortie | D-7 | PAUSED + BACK → MENU ; bouton MENU dans PAUSE |
| G5 « aucune allocation » déjà faux | D-6 | promesse restreinte « aucune nouvelle » ; `Paint` hissé |
| Tutoriel / `tutorial_seen` orphelin | comp 6 | cycle défini (CUJ 1) |
| `allowBackup=true` | N-4 | passé à `false` |
| Étoile filante = scope creep | ZO-6, N-8 | marquée finition optionnelle, sans état |

## Ce qui a été validé (pas de constat)

Usage correct de `BackHandler`, `SharedPreferences` rétro-compatible, `ON_STOP` existant,
`LocalView`, `playTone`/`haptic` comme point unique, JUnit JVM sans Robolectric, non-objectifs
clairs, aucune optimisation prématurée, aucun moteur ni dépendance ajoutés.

## Priorités de correction (ordre recommandé par les reviewers)

1. D-1 / Y-4 (joignabilité) et Y-1 (transitions) — **Blockers**.
2. D-2/D-3/S-1 (risques, alternatives), D-4 (transitions), D-5 (invariants), D-8 (persistance), D-7 (Retour).
3. D-6 (G5), S-2/S-3, README, puis les Nits.

## État

Tous les Blockers et tous les Majors ont une réponse dans la révision **v3.1** du document et/ou
dans le code livré ; voir `resolution_report.md`.
