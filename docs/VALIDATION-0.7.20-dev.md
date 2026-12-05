# Validation 0.7.20-dev — 5 décembre 2026

## Comportements

- Recherche : montant exact avec virgule ou point, espaces de milliers,
  combinaison texte/montant. Sans signe : débit ou crédit ; signe -/+ explicite
  pour choisir le sens. Montant natif et montant d’origine converti recherchables.
- Fiche bancaire : date de valeur conservée ; numéro visible pour Chèque/Cheque/
  Check et leurs variantes accentuées/plurielles. Heure et référence de relevé
  retirées de l’interface. Les anciennes données chiffrées ne sont pas effacées
  et un numéro existant n’est pas perdu en changeant de moyen de paiement.
- Retour d’arrière-plan : conservation du compte, destination, filtre, recherche,
  menu et défilement, restaurés seulement après authentification. Un brouillon
  conserve son compte. Échec d’écriture et navigation invalide ne doivent pas
  conduire à reprendre un ancien compte à la place du compte courant.

La navigation est stockée dans une entrée SQLCipher distincte du contenu du
coffre. Les chaînes de recherche ne sont pas conservées en clair pendant le
verrouillage ni placées dans un Bundle Android. Les buffers sont effacés après
usage. Une restauration de sauvegarde invalide la navigation de l’ancienne base.
Le format LedgerData/sauvegarde reste 18 ; aucune conversion destructive.

## Vérifications ciblées

Suite Usability : TransactionSearchTest, BankDetailsTest, NavigationResumeTest.
Deux tests téléphone : champs visibles selon paiement, et compte 2/recherche par
montant après une reprise simulée, suivis du contrôle du compte de nouvelle saisie.
Ces tests n’ouvrent pas le coffre personnel. Ils ne constituent pas une vérification
automatisée du dialogue biométrique réel ni de tous les cas de mort du processus.

Résultats locaux : compilation des deux APK et lint réussis ; 21 tests unitaires
ciblés réussis (recherche : 8, champs bancaires : 7, navigation : 6).
Les huit plans du harnais passent leur contrôle statique.
Sur ASUS : installation vérifiée 0.7.20-dev (code 50), deux tests Usability
réussis et application relancée. Aucun test Storage ou Full exécuté.
CI GitHub non observée. Le retour après authentification réelle reste à vérifier
manuellement selon les étapes ci-dessous.

## Essais manuels

1. Sur le deuxième compte, rechercher un montant (ex. 12,34) puis montant et texte.
2. Changer le filtre mensuel, défiler, passer à une autre application, revenir et
   déverrouiller : vérifier compte, recherche, filtre et position.
3. Créer une opération juste après ce retour : contrôler le compte de saisie.
4. Ouvrir la fiche bancaire avec Carte puis Chèque : seul le second présente le
   numéro de chèque. La date de valeur reste disponible dans les deux cas.
