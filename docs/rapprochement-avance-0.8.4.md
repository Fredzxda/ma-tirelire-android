# Rapprochement avancé — 0.8.4-dev

Base : dev/android-port, 8d3cacf. Lot de la feuille de route et famille
Rapprochement avancé du cadrage Palm du 8 novembre 2026.

## Parcours et adaptations Android

Fonctions → Pointer avec un relevé conserve le pointage manuel et ajoute une
recherche de combinaisons par solde cible, dates comptables incluses et nombre
minimum/maximum d’écritures supplémentaires. Le solde initial et les écritures
déjà sélectionnées constituent la base ; seules les autres écritures du compte
entrent dans la recherche. Les dates illisibles sont exclues de la recherche
automatique, tout en restant accessibles au pointage manuel.

Une proposition ne prouve ni l’unicité ni la correspondance avec le relevé.
La choisir remplit seulement la sélection provisoire. Les écritures et le solde
restent inchangés jusqu’à la confirmation explicite, après affichage du nombre
de nouveaux pointages, de dépointages et de la référence. Annuler ou verrouiller
abandonne le brouillon. Une modification des écritures ou du solde initial depuis
l’ouverture, ou un compte archivé, interdit la validation.

L’ancienne limite Palm de 48 candidats est remplacée par une borne explicite de
128 candidats, avec un nombre ajouté réglable de 1 à 128 (48 par défaut).
La recherche utilise une énumération bornée, hors du thread d’interface, avec
arithmétique décimale exacte : au plus 100 000 étapes et 8 propositions.
Au-delà de 128 candidats, elle demande de réduire les dates sans tronquer
silencieusement la liste. Si une borne de calcul ou de résultats est atteinte,
le message indique des résultats partiels et ne prétend pas démontrer une absence.
L’annulation du dialogue ou un changement des critères annule la tâche en cours.

La référence de relevé est facultative, 40 caractères maximum, sans caractères
de contrôle. Elle s’applique seulement aux nouvelles écritures pointées du compte.
Les références des écritures déjà pointées et des contreparties restent intactes.
Une référence existante différente bloque la confirmation ; une référence vide
conserve les métadonnées existantes. Le schéma bancaire existant conserve ces
références, sans nouveau format de sauvegarde. Les confirmations récurrentes
restent atomiques pour une paire ; le pointage bancaire reste propre au compte.

Aucun nouvel essai dynamique Palm ni parité exhaustive revendiqué.

## Ajustements d’interface demandés

Les suggestions Description/Tiers restent dans une rangée réservée du formulaire.
Après le correctif de la même version, leur fenêtre occupe toute la largeur utile
du formulaire dès l’ouverture et ne se redimensionne plus au glissement. La
première proposition est alignée sur le champ actif grâce à un retrait initial
qui défile avec les choix. Une modification de la liste de choix remet le
défilement au début.
Le rail Comptes reste disponible en paysage. Aucun popup ne couvre le clavier
ni un champ voisin. Les choix sont rectangulaires, angles de 4 dp, cibles de 48 dp ;
les longs libellés défilent sans ellipse imposée à 260 dp.

La zone fixe Opérations reprend la palette Comptes : soldes sur vert #206859,
texte blanc/pâle, commandes sur bleu #142D36 et panneau #29434A. Le thème est
limité à cette zone ; les cartes et dialogues conservent leur thème. La structure
compacte et les interactions des menus sont conservées.

## Validation et retour arrière

Lot Reconciliation : tests JVM du moteur, de la sélection provisoire, des
références, du pointage, du codec et des suggestions. Quatre parcours ASUS
sur activité vierge et données fictives : rapprochement/en-tête portrait et
paysage, suggestions extensibles portrait et paysage. Aucun coffre personnel,
aucune suite Full ni tests SQLCipher/Keystore.

Validation du 23 décembre 2026 : compilation des deux APK et lint réussis,
40 tests JVM réussis (7 classes ciblées), puis 4/4 tests ASUS réussis. Version
0.8.4-dev, code 64, installée, vérifiée et relancée par le harnais. Le contrôle
statique du harnais valide ses 20 plans ; Full n’a pas été exécuté.

Les tests appareil vérifient l’expansion, les limites de la bande, le retour en
sens inverse, la sélection et la poursuite de saisie avec le clavier visible.
Ils ont permis de corriger les mesures rognées lorsqu’un champ sort du viewport :
les ancres utilisent désormais position et taille non rognées. Les parcours de
rapprochement vérifient la sélection provisoire puis la référence après confirmation,
ainsi que la recherche sur le nouvel en-tête, dans les deux orientations.

La connexion/déverrouillage ASUS a nécessité une reprise sans recompilation.
Le reçu a aussi été rafraîchi après les modifications documentaires (Gradle 2 s,
tâches inchangées réutilisées). CI, autres appareils, grandes polices et usage
sur coffre personnel non validés par cette livraison.

Retour arrière : conserver une sauvegarde chiffrée avant installation.
La version ne change pas le format du coffre ; les références utilisent le champ
bancaire existant. Un dépointage ne retire pas la confirmation d’une récurrence.
Aucune désinstallation automatique.

## Correctif local de la même 0.8.4-dev — fenêtre fixe

L’essai Compose local montre Description, Tiers au départ et Tiers après glissement :
mêmes limites de fenêtre, seul le contenu se décale. Le lot Suggestions reprend
uniquement les deux parcours de saisie portrait/paysage, plus les 14 tests JVM
DescriptionSuggestionsTest et MerchantTest. Version et code restent 0.8.4-dev / 64.
Correctif validé : compilation/lint et 14 tests JVM réussis (Gradle 70 s),
puis 2/2 tests ASUS réussis (phase appareil environ 18 s). Largeur constante sur
les deux glissements, alignement initial sur Description/Tiers, accès au dernier
choix, sélection et poursuite de saisie clavier ouvert vérifiés dans les deux
orientations. 0.8.4-dev installée, version vérifiée et application relancée.
Contrôle statique : 21 plans valides. Aucun Full exécuté ; CI non vérifiée.
Ces résultats sont ceux du correctif ; le bilan initial ci-dessus reste historique.
