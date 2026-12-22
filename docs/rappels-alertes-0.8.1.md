# Rappels et alertes — 0.8.1-dev

Depuis Réglages, ouvrir « Rappels et alertes ». L’activation est facultative et
désactivée par défaut. Autoriser les notifications Android si demandé. Les réglages
comprennent les séries à confirmer, les opérations ordinaires futures non
pointées, une anticipation de 0/1/3/7/14/30 jours, une heure choisie au sélecteur
Android et un seuil signé par compte actif, dans sa devise. Retirer un seuil
n’affecte aucune opération. La liste « À surveiller » permet d’ouvrir les fiches
déjà enregistrées ; les occurrences seulement projetées restent en lecture seule.
Le bouton « Tester une notification » émet volontairement un message générique.

## Calcul et comptabilité

- Les occurrences des séries actives sont rappelées seulement si elles ne sont
  ni confirmées ni pointées. Les occurrences en retard non pointées restent à
  surveiller. Le rappel ne modifie ni la confirmation ni le pointage.
  Les opérations ordinaires passées non pointées ne déclenchent pas de rappel
  quotidien. Les écritures et les occurrences projetées ne sont jamais générées
  ou confirmées par le planificateur.
- Les virements liés et les occurrences déjà matérialisées sont dédoublonnés.
  Comptes archivés et séries inactives sont exclus des rappels ; les seuils
  archivés restent mémorisés pour une éventuelle désarchivation.
- Les seuils utilisent l’ouverture et les écritures à la date d’opération
  considérée ; les prévisions périodiques non confirmées sont exclues. Une date
  illisible suspend l’alerte de seuil du compte pour éviter de présenter un
  solde incomplet comme certain. Comparaison strictement inférieure au seuil.
  Pas de conversion ou total multidevise.
- Supprimer un compte retire et renumérote ses seuils. Changer la devise d’un
  compte avec seuil exige d’abord de retirer le seuil. Une restauration ou une
  normalisation recalcule les alarmes sans changer l’historique.

## Confidentialité et fonctionnement Android

Les paramètres sont stockés uniquement dans le coffre chiffré, inclus dans les
archives (schéma 23 si différents des valeurs par défaut). Les anciens schémas
restent lisibles. Aucun fichier de préférences en clair ni clé de déchiffrement
de fond n’est ajouté. Brouillons et seuils sensibles restent dans le ViewModel,
pas dans un Bundle ou rememberSaveable ; verrouillage et captures restent protégés.

À l’ouverture du coffre et après une modification, le calcul prépare jusqu’à
30 jours civils. Une notification regroupe les rappels d’une journée. Modifier
l’heure ne réémet pas une journée déjà livrée dans l’usage ordinaire : un repère
générique détenu par Android expire après 48 heures. Il ne contient aucun compte,
montant, libellé, identifiant d’opération ou état du coffre. Le receiver ne lit
aucune donnée financière et ne déchiffre rien. Les PendingIntents sont immuables
et le receiver n’est pas exporté. Seuls horaires et jour générique de livraison
sont confiés à Android ; aucun identifiant financier n’y est encodé.

Le texte est identique pour toutes les causes, avec visibilité SECRET sur écran
verrouillé. Toucher la notification ouvre Ma Tirelire selon sa protection normale,
y compris sa reprise de session de 30 secondes ; aucune confirmation ou action
comptable n’est exécutée. Le test manuel volontaire peut être répété.

Le calcul est regroupé après les modifications, annulable au verrouillage et
finalisé avant fermeture si une mise à jour est encore due. Un échec annule les
anciens horaires ; une désactivation annule immédiatement les rappels. Un plan
devenu vide efface aussi la notification générique encore affichée.

Android peut retarder les alarmes et l’économie d’énergie dépend du constructeur.
Si l’heure du jour est déjà passée, la liste reste consultable mais aucun rappel
rétroactif n’est réémis. Après redémarrage, arrêt forcé, changement de fuseau ou
plus de 30 jours sans ouverture, ouvrir le coffre pour préparer un nouveau plan.
Les permissions de notification doivent être accordées sur chaque appareil,
y compris après restauration. Aucune permission d’alarme exacte, accès réseau
ou service permanent n’est ajouté.

Références : [alarmes Android](https://developer.android.com/develop/background-work/services/alarms),
[permission de notification](https://developer.android.com/develop/ui/views/notifications/notification-permission).

## Validation proportionnée

Lot Alerts : règles de calcul, limites et annulation en JVM, intégration codec
et cycle de vie des seuils, tests existants du codec. Un seul scénario synthétique
sur ASUS couvre les réglages en paysage, le champ invalide, le seuil, les commandes
atteignables, le contenu de notification et le repère quotidien générique.
Il ne poste pas de notification et ne manipule pas le coffre personnel. Son seul
repère Android porte une date fictive de 2000 et est nettoyé dans finally.

Restent manuels : autorisation réelle, test volontaire d’une notification,
réception différée selon économie d’énergie, redémarrage physique, portrait et
texte agrandi, restauration d’une vraie archive. Aucun redémarrage automatique,
attente prolongée ou suite complète n’est nécessaire à ce lot.

## Résultat de livraison — 17 décembre 2026

- Application et APK de tests compilés ; lint sans erreur. 18 tests JVM réussis :
  10 domaine Alerts, 2 intégration et 6 tests existants du codec.
- Un seul scénario ASUS réussi en 3,815 s ; version installée vérifiée :
  0.8.1-dev, code 58. Application relancée par le harnais.
- 16 plans de validation vérifiés sans ADB. Aucune suite complète ni attente
  d’alarme réelle ; les tâches inchangées ont été réutilisées.
- Domaine et revue de livraison délégués avec contexte limité ; la revue ciblée
  a entraîné les corrections de déduplication quotidienne, annulation et
  suppression des plans périmés. Cette revue ne constitue pas un audit complet.
- CI non exécutée ici. build.gradle.kts local préexistant conservé hors du commit ;
  compilation effectuée avec cette configuration locale.

Retour arrière : conserver une archive chiffrée antérieure à l’activation.
Le schéma 23 est nécessaire seulement si les réglages diffèrent des valeurs par
défaut. Les rétablir (désactivé, deux types cochés, 3 jours, 09:00, aucun seuil)
permet de produire à nouveau un format antérieur sans modifier les écritures.
Une ancienne application ne doit pas être présentée comme capable de lire
directement une archive 23. Toute réinstallation doit préserver le coffre et
respecter les protections et signatures habituelles.

## Correctif 0.8.1-fix3-dev — 22 décembre 2026

Les occurrences récurrentes pointées sont exclues de la planification, y compris
les prévisions différées. Les liens enregistrés avant pointage sont revérifiés à
la capture et à l’ouverture ; aucune confirmation ni aucun dépointage automatique.
Les occurrences futures et les autres alertes restent disponibles.

Validation locale par `tools/play.ps1 -Phase Validate -Suite Alerts` :
compilation et lint réussis, 30 tests JVM sans échec (7,069 s cumulées dans les
rapports, 89 s pour Gradle). Régressions synthétiques : occurrence vieille de
plusieurs semaines, pointage après programmation, ancien lien avec ou sans
identifiant, prévision différée pointée, maintien des alertes pertinentes.

Reprise avec `-Phase Device -Suite Alerts`, sans recompilation ni nouveaux tests
locaux : version installée vérifiée sur l’ASUS, 3 tests appareil réussis en
5,218 s et relancement confirmé. Le coffre personnel reste hors des tests.
La réception d’une alarme réelle et l’interface après déverrouillage du coffre
ne sont pas validées visuellement ici. CI non exécutée.

Les notes FR/EN sont actualisées, versionCode 61. La compilation utilise les
mises à jour locales Android Studio de `build.gradle.kts` et du wrapper Gradle ;
ces deux fichiers restent hors du commit du correctif. Aucune publication stable.

En cas de régression en service, désactiver les rappels dans les réglages pour
annuler la programmation, sans modifier les écritures ni le coffre. Un retour
de code peut ensuite être préparé sur la branche de développement, sans
désinstallation automatique.
