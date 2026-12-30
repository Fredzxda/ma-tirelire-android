# Validation 0.8.8-dev — 30 décembre 2026

Branche : dev/android-port. Version 0.8.8-dev, code 73.
[Périmètre et adaptations](import-csv-0.8.8.md).

## Résultats locaux

Lot Imports choisi explicitement dans le harnais, sans Full.
Compilation application et APK de tests, lint et **63 tests JVM réussis**, aucun
échec ni test ignoré. Gradle : 166 secondes avec le JDK d’Android Studio.
Métadonnées de l’APK : versionName 0.8.8-dev et versionCode 73.

Les sept classes JVM retenues couvrent CsvImportTest (10 méthodes), codec,
checkpoint de sauvegarde, suppression/remappage des comptes, saisie, virements et
statistiques. CSV : guillemets, encodage invalide, dates inclusives, précision,
débit/crédit, achats identiques, réimport après codec, référence stable sur
chevauchement, association un-à-un, aperçu périmé, restrictions catégorie/moyen
et absence de choix implicite.

Le contrôle du harnais valide 28 plans ciblés, la couverture Full, le refus
d’une suite omise et les empreintes des APK/sources. Relecture indépendante du
CSV : cas d’annulation pendant lecture de sauvegarde corrigé par jeton de session,
plan et snapshot revalidés avant stockage ; aucun autre bloqueur dans la relecture
statique ciblée. Cette revue ne remplace pas un audit complet.

## ASUS

Phase Device exécutée sur le seul appareil identifié par device.local.json :
installation vérifiée **0.8.8-dev**, **14 tests synthétiques réussis**, application
relancée avec succès. Aucun redémarrage, flashage ou désinstallation.

Deux parcours CSV portrait et paysage à texte agrandi : période incluse, aperçu,
association, choix explicites des nouveaux ajouts, bilan et effacement de l’état
de composant. Régressions saisie en création/modification, hauteur des champs et
devise, aide de périodicité dans Informations du titre, grandes polices, clavier
portrait/paysage, barres de catégories sur trois niveaux, export dans le titre et
clics distincts de carte/pointage.

Les captures synthétiques entry-portrait.png et entry-landscape.png ont été
récupérées sous .pr-work/imports-088 et inspectées. Elles vérifient la géométrie
des composants sous MaterialTheme de test ; elles ne certifient pas la fidélité
de toute l’application à la maquette. Les aperçus de conception utilisent AppTheme.

## Portée et limites

Les tests CSV appareil sont des tests de composant : callback de sauvegarde
simulé, CsvImport.apply appelé sur un snapshot fictif, c.clear simulant
l’effacement de session. Ils ne constituent pas une preuve d’import réel via
fournisseur de documents, de restauration complète, de verrouillage Android ni
d’annulation effective d’une lecture lente de sauvegarde dans VaultController.
Le stockage transactionnel réutilise VaultStore.put ; les tests SQLCipher/Keystore
restent réservés à Storage/Full et n’ont pas été relancés.

À vérifier par Frédéric sur relevés fictifs : choix réel du fournisseur local,
configuration et sauvegarde chiffrée distincte, validation puis réimportation,
restauration et conservation des références. Les associations conservent
l’écriture existante entière, même si sa date ou son libellé diffèrent. Aucune
correction de montant/date/état n’est proposée dans ce premier import.

Les correspondances proposées portent sur le même montant/sens et une date
à ±7 jours, dans tout le compte, y compris les prévisions différées. Les 100
premières sont affichées, avec indication du total si ce plafond est atteint.
Sans référence bancaire, seule la réimportation du même fichier est reconnue
automatiquement ; un fichier différent demande des décisions explicites.
Une référence doit être stable et unique dans le compte/profil choisi ; ses
répétitions dans le fichier sont rejetées explicitement. Les lignes ignorées
sont également mémorisées comme traitées pour la réimportation.

Les profils et références utilisent le schéma 27. Retour arrière : conserver une
sauvegarde antérieure à l’import, lisible par l’ancienne version ; aucune rétrogradation
du coffre de schéma 27. Aucun coffre personnel n’a servi aux tests.

## Réglages et CI

Les huit catégories ont été proposées et rendues en maquettes uniquement :
[propositions interactives](design/reglages-categories-2026-12-30.html).
Leur implémentation attend la validation de Frédéric.

La CI GitHub est distincte de ces validations locales et appareil ; consulter
les Actions du commit livré. Aucun résultat CI n’est déduit des tests locaux.
