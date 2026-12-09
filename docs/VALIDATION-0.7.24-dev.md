# Validation 0.7.24-dev — 9 décembre 2026

## Dates de valeur

Réglages → règles de date de valeur : moyen, dépense/recette, activation, délai
de −365 à +365 jours calendaires ou ouvrés. Calendrier commun au coffre : jours
de semaine fermés (six au plus), dates exclues choisies par calendrier natif.
Aucune règle bancaire ou fête nationale n’est supposée. Sans règle, aucune date
n’est proposée ; le jour de départ ne compte pas, délai zéro = jour de l’opération.
Le bouton bancaire affiche la date proposée selon la région et exige un clic.
Il n’est disponible que si la date de valeur est vide ; une date manuelle ou déjà
acceptée reste prioritaire, même si les réglages, le montant ou la date changent.
Les virements internes ne proposent pas de date automatique.

Le calendrier et les règles font partie du coffre et des sauvegardes. Format 21
si ces réglages diffèrent de leur valeur initiale, lecture des formats 1 à 20.
Une ancienne version ne pourra pas lire le format 21 ; conserver une ancienne
sauvegarde si un retour arrière est nécessaire. Renommage/remplacement d’un moyen
répercute ses règles sans rendre une archive incohérente. Aucun changement de
date des écritures enregistrées ni de solde lors d’un changement des règles.

## Délai de reprise

Décision de Frédéric : grâce de 30 s. ON_PAUSE retire l’interface financière,
y compris ses dialogues ; les lanceurs des sélecteurs Android restent enregistrés.
La pause démarre un délai monotone, même sans ON_STOP en multifenêtre ; les
événements PAUSE/STOP répétés ne le prolongent pas.
La position « top resumed » de l’activité pilote le retour effectif, car plusieurs
activités peuvent rester RESUMED en multifenêtre. Une authentification finissant
alors que l’app n’est plus au premier plan reste masquée et démarre sa grâce.
Référence : [Activity.onTopResumedActivityChanged](https://developer.android.com/reference/android/app/Activity#onTopResumedActivityChanged(boolean)).
À moins de 30 s, la session ouverte est reprise sans empreinte/code supplémentaire.
À 30 s exactement ou après, fermeture, nettoyage du modèle et authentification.
Événement écran éteint/allumé ou téléphone verrouillé : fermeture, sans grâce. Un nouveau processus
n’a aucun droit de reprise. FLAG_SECURE et le chiffrement disque sont inchangés.
Les secrets tapés dans la porte d’entrée disparaissent avec sa composition ;
aucune session encore verrouillée n’est ouverte grâce au délai.

Pendant cette fenêtre, données déchiffrées et connexion SQLCipher restent en
mémoire, pas sur disque en clair. Android peut suspendre le processus et retarder
le minuteur ; le temps est donc systématiquement revérifié avant réaffichage.
Les broadcasts écran peuvent aussi être différés/fusionnés par Android ; ON et
OFF, ainsi que USER_PRESENT, sont écoutés pour éviter de perdre une extinction
fusionnée avec l’allumage. Le masque ne reste pas bloqué si ce retour est notifié
alors que l’activité est déjà au premier plan.
L’état courant interactif/verrouillé est vérifié au retour, sans permission
supplémentaire. Une fermeture mémoire instantanée sous suspension OS ne peut pas
être garantie ; le retour sur appareil réel reste une validation manuelle.
Référence : [Android broadcasts](https://developer.android.com/develop/background-work/background-tasks/broadcasts),
[AOSP Notifier](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/android14-release/services/core/java/com/android/server/power/Notifier.java).
Le verrouillage explicite et onCleared annulent la grâce et ferment le coffre.
Le brouillon, compte et filtres restent dans le modèle durant la courte absence ;
la position de liste est capturée avant masquage. Quelques menus éphémères peuvent
se refermer ; une restauration complète d’état reste celle du coffre après fermeture.

## Contrôles ciblés

Suite ValueDates : calculs, compatibilité snapshot, références bancaires, garde
de session et demandes d’authentification. Aucun Full ni SQLCipher/Keystore
appareil. Deux scénarios sur activité synthétique : réglages de calendrier/délai
avec hauteurs bornées portrait/paysage simulées, et masquage sans perte de brouillon.
Ils ne vérifient pas la biométrie réelle, la rotation réelle, le broadcast écran
éteint ou l’arrière-plan du coffre personnel. Les cinq tests JVM du délai utilisent
une horloge simulée, sans attente de 30 s sur téléphone.

Résultats locaux : 39 tests ciblés réussis (dates : 6, délai : 5, tentatives
Android : 2, demande automatique : 3, snapshots : 6, références : 10, banque : 7).
Les dix tests de garde/authentification ont été rejoués après la correction de la
pause sans STOP. Après les hooks top-resumed, compilation des deux APK et lint
réussis ; aucune logique de calcul ni test de garde modifiés ensuite. Douze plans
du harnais vérifiés, relecture indépendante de la reprise effectuée.
APK produit et installation vérifiée sur ASUS : 0.7.24-dev, code 54.
Deux tests d’interface synthétiques réussis : réglages de date de valeur et masque
avec conservation du brouillon. Application relancée ; résultats locaux inchangés
réutilisés sans rejeu des tests unitaires. Les parcours natifs de reprise à 5/30 s,
d’extinction de l’écran et de multifenêtre restent manuels. CI non observée.

## Essais utilisateur

1. Configurer un délai ouvré pour un moyen ; depuis une opération sans date de
   valeur, ouvrir ses informations bancaires et accepter la date proposée.
2. Saisir une date manuelle, changer la règle : vérifier qu’elle reste inchangée.
3. Sur un autre compte avec un brouillon, changer d’application puis revenir après
   environ 5 s : pas d’authentification, même compte et saisie conservés.
4. Recommencer en attendant plus de 30 s : authentification de nouveau requise.
5. Éteindre puis rallumer l’écran immédiatement : déverrouillage du coffre requis,
   même avant 30 s. Fermer le processus puis relancer impose aussi l’authentification.
