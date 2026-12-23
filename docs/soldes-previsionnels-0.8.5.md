# Soldes prévisionnels — 0.8.5-dev

## Intégration et décisions

La consultation « Soldes prévisionnels » rejoint Fonctions dans Opérations.
L’en-tête total/pointé reste inchangé. Le réglage existant d’anticipation demeure
l’unique réglage de génération : échéance, fin de mois, 15 ou 30 jours.
La nouvelle consultation ne génère rien et ne change ni ce réglage, ni les
écritures, ni les curseurs. Les aides FR/EN de l’anticipation et des échéances
ont été corrigées pour expliquer la réserve des prévisions.

Choix en mémoire seulement, conservés par le ViewModel à la rotation et effacés
à la fermeture du dialogue ou du coffre : comptes inclus, nombre de jours/date,
mode Toutes, Pointées, Marquées ou Pointées ou marquées. Aucun nouveau format
de coffre ou de sauvegarde. La sélection des comptes est propre à cette
consultation ; les propriétés permanentes de consolidation restent au lot 0.8.10.
Pas de deuxième préférence de génération dans Réglages.

## Calculs

- Solde initial toujours compris ; les filtres de période/recherche d’Opérations
  ne limitent pas ces calculs.
- Aujourd’hui : écritures datées jusqu’à aujourd’hui inclus, plus les échéances
  dues encore non générées. Une ligne distincte exclut les récurrences non
  confirmées ; elle n’est pas présentée comme un solde bancaire certifié.
- Date choisie et aujourd’hui + N : aujourd’hui jusqu’à 3 650 jours.
  Les dates passées et les dates illisibles sont refusées explicitement.
- Mode Toutes : écritures visibles, prévisions exactes en réserve et échéances
  restantes des séries actives depuis leur curseur. Clé série/occurrence/compte
  pour ne pas additionner deux fois une occurrence. Une suppression déjà
  consommée n’est jamais reconstituée. Un modèle modifié ne remplace jamais
  le montant d’une prévision enregistrée ou différée.
- Pointées, Marquées et leur union : seulement les écritures ayant ces états,
  aucune nouvelle échéance virtuelle. L’union ne compte chaque écriture qu’une fois.
- Minimum : solde en fin de journée, d’aujourd’hui à la date choisie incluse,
  après groupement des flux de la journée ; première date en cas d’égalité.
- Un compte : devise native. Plusieurs comptes : EUR, taux locaux actuels,
  conversion des soldes natifs par compte et arrondis habituels.
  Aucun taux futur supposé. Les virements participent aux soldes, avec le montant
  natif de chaque côté ; leur exclusion des rapports de flux ne s’applique pas.
- Les séries arrêtées/archivées n’ajoutent aucune occurrence virtuelle.
  Leurs écritures déjà présentes ou différées restent prises en compte.
- Budget global de 100 000 occurrences examinées, arriéré compris, et curseur
  borné comme les séries existantes. Dépassement, date illisible dans le
  périmètre, taux absent ou sélection vide : aucun résultat partiel trompeur.
  Calcul sur snapshot immuable, hors du thread UI, annulable.

## Référence et adaptation Palm

Le cadrage du 8 novembre et la matrice de la feuille de route retiennent
aujourd’hui, futur, minimum, date, aujourd’hui+N, modes pointé/marqué et consolidation.
L’audit d’anticipation distingue déjà génération et projection virtuelle :
ces deux fonctions restent distinctes dans Android. Il n’est pas revendiqué
d’essai comportemental sur Palm.

La limite de dix ans, le minimum de fin de journée, la sélection temporaire des
comptes et la distinction des récurrences non confirmées sont les adaptations
Android explicites de ce lot. La consolidation permanente des propriétés de
comptes reste en 0.8.10 ; aucun doublon de préférence n’est ajouté.

## Validation et retour arrière

Suite ciblée ForecastBalances : moteur, anticipation, échéances, devises ;
deux parcours appareil synthétiques portrait et paysage avec grand texte,
sélection de comptes, clavier, états et invariance des données.
Validation du 23 décembre 2026 : 39 tests JVM réussis (9 ForecastBalances,
10 Anticipation, 6 UpcomingOccurrences, 14 Currencies), compilation application
et APK de tests réussie, lint sans erreur (82 avertissements ; aucun ne vise les
nouveaux fichiers ForecastBalances). Temps des tests JVM : environ 0,87 s ;
validation Gradle finale : 19 s après réutilisation des tâches inchangées.
La première passe (130 s) a détecté une fixture sans référentiels ni identifiant
de série UUID ; elle a été corrigée en conservant la validation stricte du codec.

Après déverrouillage de l’ASUS, les deux parcours ont réussi sans recompilation :
portrait puis paysage à texte 1,5, 40 comptes, clavier, sélection, modes,
fermeture et effacement au verrouillage simulé. La fixture combine occurrence
visible, réserve et modèle futur : solde/minimum 1 920 EUR, mode marqué 1 980 EUR.
Invariance des données et de l’anticipation vérifiée. Installation 0.8.5-dev
(versionCode 65) et lancement confirmés par le harnais.
Aucun test dans le coffre personnel.

Limites : parcours sur activité synthétique ; rotation avec dialogue ouvert,
authentification réelle et revue visuelle utilisateur restent à observer.
La cohérence de la reprise à la rotation repose ici sur l’état du ViewModel,
pas sur un essai de recréation de l’activité. Pas d’essai Palm ni multiappareil.
Ces résultats sont locaux et ASUS ; la CI est vérifiée séparément après push.

Pas de migration : le retour au binaire 0.8.4-dev reste compatible avec ces
données ; conserver la sauvegarde chiffrée habituelle avant mise à jour.
Aucune restauration, désinstallation ou manipulation du coffre personnel
n’est nécessaire à la validation de ce lot.
