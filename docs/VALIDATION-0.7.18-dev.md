# Validation 0.7.18-dev — 29 novembre 2026

## Correction

En 0.7.17-dev, les prévisions déjà enregistrées imposaient une date minimum trop
lointaine. Le calendrier replanifie maintenant toutes les prévisions futures de
la série, qu’elles soient visibles ou différées par l’anticipation. L’affichage
indique la première de ces prévisions et non le curseur après la dernière générée.

- Dates seules modifiées ; identifiants, montants, descriptions et catégories
  conservés. Les deux côtés d’un virement restent ensemble.
- Les opérations passées ou du jour, À confirmer, confirmées, pointées, en cours
  d’édition ou liées à un compte archivé sont protégées.
- La date minimum devient aujourd’hui ou le lendemain de la dernière écriture
  protégée de la série. Une écriture validée dans le futur peut donc encore
  imposer une limite ; une simple prévision ne l’impose plus.
- Les fréquences, limites et l’arrêt éventuel de la série sont conservés.
  Le curseur ne recule pas et les suppressions manuelles ne sont pas restaurées.
- Les prévisions déplacées sont visibles ou différées selon l’horizon actuel.
  Une limite de fin qui empêcherait toute la replanification provoque un refus
  avant mutation. Les autres séries restent inchangées.
- Validation d’une date inchangée : ancrage des fins de mois conservé.

## Contrôles ciblés

Lot NextDate uniquement : tests SeriesNextDateTest, SeriesRevisionTest et
RecurrencesTest ; un seul test téléphone SeriesNextDateDeviceTest. Aucun
rejeu des tests d’icônes, de recherche ou SQLCipher/Keystore.
Compilation de l’application et de son APK de tests réussie, lint réussi.
25 tests unitaires ciblés réussis, aucun échec ni test ignoré. Métadonnées APK
vérifiées : 0.7.18-dev, versionCode 48.

Installation 0.7.18-dev vérifiée sur ASUS après reconnexion.
Le seul test téléphone du lot NextDate a réussi : sélection d’une date plus
proche alors que des prévisions différées existent, confirmation puis annulation
sans modification. Application relancée. Les tests utilisent uniquement une
activité isolée ; aucune ouverture du coffre personnel.

Format du coffre inchangé. Les tests font un aller-retour SnapshotCodec ;
aucune restauration du coffre personnel n’est effectuée. CI non observée.

## À vérifier

Sur la série hebdomadaire qui était bloquée au 16 décembre, ouvrir Modifier
la prochaine échéance et choisir une date plus proche. Vérifier le déplacement
des prévisions, la conservation des opérations validées et l’absence de doublons.
Si une restriction subsiste, vérifier la dernière opération protégée de la série.
