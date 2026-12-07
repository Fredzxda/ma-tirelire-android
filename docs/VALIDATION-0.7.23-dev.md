# Validation 0.7.23-dev — 7 décembre 2026

## Chéquiers

Réglages → Chéquiers : compte, nom, premier et dernier numéro ; ajout activant le
nouveau chéquier pour ce compte, changement possible sans modifier les écritures.
Plages sans chevauchement sur le même compte, au plus 10 000 numéros par chéquier,
12 chiffres et 500 chéquiers par coffre. Les zéros du premier numéro déterminent
la présentation proposée. Chéquiers, curseurs et associations chèque/chéquier
appartiennent au coffre et aux sauvegardes chiffrées.

Pour une dépense par Chèque, la fiche propose le prochain numéro du chéquier actif.
Annuler ne consomme rien. Le numéro et le curseur sont validés dans un même
snapshot, avant publication dans le modèle ; supprimer une écriture ne rembobine
jamais le curseur. Un saut de numérotation réserve aussi les numéros sautés.
Les numéros manuels déjà présents dans la plage sont réservés dès la création
du chéquier : le curseur démarre après le plus élevé. Leur suppression ultérieure
ne permet pas de les réutiliser ; un numéro saisi dans une plage
connue est rattaché à ce chéquier, même en saisie libre. Le numéro original d’une
écriture reste modifiable sans consommer à nouveau ce même numéro ; changer pour
un autre numéro déjà réservé est refusé. Les autres écritures ne sont pas modifiées.
Sans chéquier, les références manuelles existantes restent possibles. Un numéro
manuel hors plage supprimé sans chéquier associé ne possède pas de curseur de
réservation ; la garantie de non-réutilisation après suppression porte sur les
numéros gérés par un chéquier.

Chèques reçus : numéro libre, pas de consommation du chéquier personnel.
Échéances périodiques : génération sans numéro ; choix d’un chéquier possible lors
de la saisie/confirmation de l’échéance. Archivage conservant les chéquiers ;
suppression d’un compte retirant ses chéquiers et réindexant ceux des autres comptes.

Format 20 dès qu’un chéquier est présent ; lecture conservée des formats 1 à 19.
Une ancienne version ne lira pas le format 20 : conserver une sauvegarde antérieure
si un retour arrière est envisagé. Clés et primitives de chiffrement inchangées.

## Authentification

Cause du message contradictoire : le message d’annulation restait dans feedback,
tandis que seule error était effacée. Une nouvelle tentative vide ces deux états.
Un ticket propre à chaque prompt empêche les callbacks obsolètes ou répétés de
modifier la nouvelle tentative. Lock invalide le ticket avant l’annulation du
prompt. CryptoObject et contrôle effectif de la clé Android sont conservés.

## Vérification ciblée

Lot Chequebooks : ChequebooksTest, AuthenticationAttemptsTest, SnapshotCodecTest,
BankDetailsTest ; deux tests téléphone sur activité isolée : création/changement
en paysage et numéro proposé/annulation/enregistrement. Aucun coffre réel
dans les tests, pas de suite Full ni de tests SQLCipher/Keystore appareil rejoués.
Les tests JVM de tickets ne reproduisent pas la biométrie ou le retour du système
Android ; le parcours réel d’annulation puis succès reste à vérifier par Frédéric.
Le montage synthétique en paysage est distinct d’une vérification de rotation
de l’application réelle ; cette dernière reste manuelle.

Résultats locaux : 24 tests ciblés réussis (chéquiers : 9, tentatives Android : 2,
snapshot : 6, métadonnées bancaires : 7). Les tests du domaine chéquiers ont été
rejoués après les ajustements de réservation ; les autres résultats inchangés sont
réutilisés. Compilation des deux APK et lint réussis ; onze plans vérifiés.
Installation vérifiée 0.7.23-dev (code 53). Test téléphone de proposition/annulation/
consommation réussi. Le test de réglages a détecté le manque de hauteur en paysage ;
dialogue corrigé par rail latéral et suppression du double retrait de la hauteur
du clavier. Le remontage du formulaire de test après rotation a échoué dans le
cycle de destruction Compose (runDetachLifecycle). Le scénario est désormais
ouvert directement en paysage ; ce dernier montage n’a pas été exécuté, Android
s’étant reverrouillé. Ne pas considérer le paysage final ni la rotation réelle
du dialogue comme validés sur téléphone. Ils restent à vérifier manuellement,
ainsi que le parcours natif annulation puis empreinte. CI non observée.

## Essais utilisateur

1. Réglages → Chéquiers : créer un petit chéquier, par exemple 0001 à 0003.
2. Créer une dépense par Chèque : contrôler le numéro, annuler puis recommencer.
   Enregistrer ; la saisie suivante doit proposer le prochain numéro.
3. Supprimer un chèque enregistré : son numéro ne doit pas être proposé à nouveau.
   Vérifier le message d’épuisement et le choix d’un autre chéquier.
4. Annuler l’authentification Android ou revenir sans la faire ; cliquer sur
   Déverrouiller avec Android puis réussir l’empreinte : aucun ancien message
   d’annulation ne doit apparaître dans le coffre déverrouillé. Aucun secret à envoyer.
