# Stage 7 — Critic Review (Goldfish `egm-design`, `egm-structural`, `egm-style`)

Cible : `docs/designs/jetpack-runner-v3.md`, lignes 1–257 (FeatureRange, version v3.0).
Standards : `feature-spec-standard.md` (design, structure) ; aucun pour le style.
Trois subagents à contexte neuf, lecture seule (outil `subagent`, l'outil `egm_reviewer` échouant
dans ce Harness). Les constats sont regroupés ci-dessous par thème ; les numéros renvoient aux
rapports d'origine (D = egm-design, S = egm-structural, Y = egm-style).

## egm-design — 1 Blocker, 7 Major, 8 Nit

### D-1 [Blocker] La preuve de joignabilité est mathématiquement fausse
La preuve comparait une **borne supérieure** de déplacement (`900 × t`, `1250 × t`) à la distance
requise (608 u). Contre-exemple : partir du bas de l'ouverture 1 en chute à +1250 u/s, devoir
remonter dans l'ouverture 2 collée en haut → seulement ≈ 208 u de montée en 0,873 s. Le test prévu
(`MAX_RISE × t ≥ h − gapH`) répétait la même erreur et serait vert par construction.
→ **Résolu** : invariant restreint à un départ à l'arrêt au centre de l'ouverture précédente ;
simulation du déplacement réel (poussée 4000, plafond 900, gravité 2100, plafond 1250) ; calcul du
temps libre `(spacing + 1 u) / speed` ; réglages durcis : vitesse max 250 u/s (au lieu de 275),
espacement plancher 230 u (au lieu de 200) → marge ≥ 5 % au pire cas pour h ≤ 900 u. Tests :
`reachableFromRestAtCentreForPhoneHeights`, `reachableFromRestKeepsAtLeastFivePercentMarginAtWorstCase`.

### D-2 [Major] Pas de section Risques et mitigations
→ **Résolu** : section « Risques et limites » (table Risque / Probabilité-Impact / Mitigation / Vérification)
+ rollback déplacé là.

### D-3 [Major] Les alternatives n'évaluent pas l'architecture choisie
→ **Résolu** : ajout de C (tests instrumentés vs JUnit pur), D (DataStore vs SharedPreferences),
E (réécriture par l'agent du téléphone) ; les alternatives A, B, C (modes de jeu) restent.

### D-4 [Major] G1 n'a pas de propriétaire testable ; transitions éparpillées
→ **Résolu** : `GameRules.nextState(state, action)` + `GameAction`, utilisée par `BackHandler` et
`ON_STOP` ; 5 tests de transition (12 cas valides, actions impossibles ignorées, sortie vers MENU).

### D-5 [Major] Plusieurs invariants G2 restent hors du module pur ; `coinGain` ne prouve pas le plafond
→ **Résolu** : `clampPlayerY`, `nextCombo`, `coinGain` borné (`coerceIn(0, COMBO_MAX)`), `hitsObstacle`
dans `GameRules` ; tests correspondants.

### D-6 [Major] G5 « aucune allocation lourde par image » est déjà faux en v2
`drawFloatTexts` crée un `Paint` et un `Typeface` par image ; `drawCoin` un `Path` ; `drawSky` un
`Brush`. → **Résolu** : G5 reformulé « aucune nouvelle allocation lourde introduite par la v3 » ;
`Paint` des textes flottants hissé en constante de fichier ; `dumpsys gfxinfo` comme mesure, la
cadence `BufferQueueProducer` n'est qu'un indice.

### D-7 [Major] Back depuis PAUSED reprend la partie ; aucune sortie de PAUSE
→ **Résolu** : PAUSED + BACK → MENU ; bouton MENU ajouté à l'écran PAUSE.

### D-8 [Major] `apply()` ne garantit pas le record après force-stop ; G3 dit deux choses ; booléens non protégés
→ **Résolu** : `commit()` pour `best` ; G3 aligné avec l'invariant 8 (écrit au game over) ;
`runCatching` sur toutes les lectures (dont booléens).

### Nits D
N-1 invariant 1 inversé ; N-2 invariant 6 inversé ; N-3 « pour tout h » sans précondition ;
N-4 `allowBackup=true` contredit « aucune donnée envoyée » ; N-5 rollback sans `-d` ;
N-6 écran allumé / portrait sans sémantique ; N-7 version 1.2.0 vs v3 ; N-8 étoile filante hors sujet.
→ tous traités dans v3.1 (`allowBackup=false`, `-d` documenté, etc.).

## egm-structural — 4 Major, 4 Nit

* **S-1** [Major] « Risques et limites » requis par le standard absent → ajouté.
* **S-2** [Major] titres de fin en H3 sans parent H2 → promus en `##`.
* **S-3** [Major] « Plan technique » ne contient pas l'architecture v3 (seulement l'état v2) → ajout
  de la section « Architecture proposée (v3) » avec schéma et rôles.
* **S-4** [Major] invariant 6 contraire à G2 → corrigé.
* **S-5** [Nit] « Detailed Implementation Plan » en anglais → titre français conservé en fin
  (`## Plan d'implémentation détaillé`) ; statut en français.
* **S-6** [Nit] chemins de ressources non cliquables / README décrit à tort → liens relatifs.
* **S-7** [Nit] questions ouvertes contenant des décisions → section « Questions, décisions et reports ».
* **S-8** [Nit] transition dupliquée dans G1, étiquettes du diagramme en retard → table canonique unique.

## egm-style — 1 Blocker, 7 Major, 5 Nit

* **Y-1** [Blocker] la spécification d'état se contredit (G1 vs CUJ 4/5 vs diagramme vs Entrées) →
  table canonique + suppression du diagramme ambigu.
* **Y-2** [Major] architecture illisible pour un non-programmeur → glossaire + résumés en langage
  simple avant les sous-sections techniques.
* **Y-3** [Major] explication des unités fausse, `run` utilisé avant définition, `gapTop`/`gapH`
  non définis → glossaire, exemple travaillé, tableau complet.
* **Y-4** [Major] preuve de joignabilité non probante (déplacement depuis l'arrêt, largeur des
  ouvertures) → voir D-1.
* **Y-5** [Major] « version 2 / version 3 / 1.0 / 1.2.0 » collent → paragraphe de numérotation.
* **Y-6** [Major] « réinstallation » non calibrée → reformulé : arrêt forcé + mise à jour ;
  désinstallation = perte des préférences.
* **Y-7** [Major] vocabulaire flottant (portail/barre/obstacle, ouverture/passage, Retour) → glossaire,
  un terme par concept.
* **Y-8** [Major] README contredit la base → README réécrit.
* **Y-9..Y-13** [Nits] « tap then hold », Q3 décidé dans Questions ouvertes, causalité affirmée,
  mots d'acceptation subjectifs, restatements normatifs dupliqués → corrigés par la table unique,
  le glossaire et des critères observables.

## Synthèse

| Sévérité | egm-design | egm-structural | egm-style | egm-comp | egm-zoom-out |
|---|---|---|---|---|---|
| Blocker | 1 (joignabilité) | 0 | 1 (contradictions d'état) | 0 | 0 |
| Major | 7 | 4 | 7 | 8 | 4 |
| Nit | 8 | 4 | 5 | 6 | 5 |

Tous les Blockers et Majors ont une réponse dans la révision v3.1 (`resolution_report.md`).
