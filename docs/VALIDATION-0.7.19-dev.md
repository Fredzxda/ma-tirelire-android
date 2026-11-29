# Validation 0.7.19-dev — 29 novembre 2026

## Fonctionnement

Créer ou modifier une opération puis ouvrir Informations bancaires : heure par
sélecteur natif, date de valeur par calendrier, numéro de chèque et référence
de relevé (40 caractères maximum chacun). Les quatre champs sont facultatifs.
Le bouton Effacer des sélecteurs permet de retirer heure/date de valeur.

Ces données n’affectent ni les soldes ni les filtres de dates actuels. Elles
restent propres à l’opération et ne sont pas répétées par les séries. Pour un
virement interne, l’heure est partagée, mais chaque compte garde sa propre date
de valeur et ses références. Une modification bancaire seule ne demande pas
de choix de portée de série. Une limite de série modifiée en même temps est
également conservée. La numérotation automatique des chéquiers viendra ensuite.

## Persistance

Format 18 si ces métadonnées sont présentes ; lecture des formats 1–17 avec
champs vides. Les métadonnées vides sont omises pour ne pas alourdir les coffres
existants. Données dans le coffre et les sauvegardes chiffrées, pas dans un
Bundle Android. Précision heure à la minute, références normalisées en bordure
sans perdre les zéros initiaux. Avant retour à une ancienne version, conserver
une sauvegarde compatible avec celle-ci.

## Vérifications ciblées

Lot BankFields : BankDetailsTest, SnapshotCodecTest, TransferWorkflowTest et
SeriesRevisionTest. Un seul test téléphone BankFieldsDeviceTest vérifie les
sélecteurs natifs, la saisie des références, l’enregistrement et la réouverture
dans une activité vierge à données de test. Aucun accès au coffre personnel.

26 tests unitaires ciblés réussis, compilation et lint réussis. Installation
0.7.19-dev (versionCode 49) vérifiée sur ASUS. Le seul test téléphone BankFields
a réussi et l’application a été relancée. Une assertion de texte du test a été
corrigée puis seule sa compilation et sa classe téléphone ont été rejouées.
CI GitHub non observée.
La fiche complète en paysage, le texte agrandi et les restaurations physiques
sur un autre téléphone ne sont pas prouvés par ce test de composants.

## Essais manuels

1. Saisir une heure, une date de valeur et deux références, enregistrer et rouvrir.
2. Vérifier un numéro avec zéros initiaux, par exemple 0073.
3. Sur un virement, modifier les références d’un compte : celles de l’autre
   doivent rester inchangées ; l’heure reste commune.
4. Modifier seulement ces champs sur une occurrence périodique : aucune portée
   de série ne doit être demandée et les prochaines références restent vides.
