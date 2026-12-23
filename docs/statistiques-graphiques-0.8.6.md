# Statistiques et graphiques — 0.8.6-dev

Lot de la feuille de route et de la ligne Statistiques du cadrage Palm
(périodes, catégories/moyens/intervalles, revenus/dépenses, comptes,
dates de valeur, zéros et paramètres mémorisés). Le tiers est la dimension
Android ajoutée à la demande de Frédéric. Cette livraison adapte la présentation
à Android ; elle ne revendique pas une comparaison comportementale exhaustive
avec le logiciel Palm.

## Parcours et règles

Depuis Comptes, ouvrir Statistiques et graphiques. Choisir les comptes,
les dates inclusives ou Ce mois/Cette année, puis le regroupement :
période, catégorie, moyen, tiers ou compte. Chaque ligne affiche revenus,
dépenses et deux barres à échelle commune. Les totaux affichent aussi leur
différence. Aucun solde initial n’est compté comme revenu.

Les périodes peuvent être quotidiennes, hebdomadaires (lundi), mensuelles,
trimestrielles ou annuelles. La première et la dernière peuvent être partielles.
La période choisie est bornée à 3660 jours ; le calcul refuse aussi plus de
3661 intervalles inclusifs. Aucun résultat partiel n’est affiché sur erreur.

Les catégories sont regroupées par chemin complet, catégorie principale ou
deux niveaux. Une ventilation contribue par ses parts ; les autres regroupements
comptent l’écriture entière une fois. Le tiers vide possède une ligne Sans tiers.
Les lignes à zéro ajoutent les catalogues catégories/moyens, les comptes
sélectionnés, les intervalles ou les tiers connus des comptes sélectionnés.

Les données proviennent de reportingTransactions() : les deux côtés des
virements internes liés et les occurrences futures non confirmées sont exclus.
Un virement externe sans lien reste inclus. Aucun curseur de série, montant,
état de confirmation/pointage/marquage ou horizon d’anticipation n’est modifié.
Les dates de valeur renseignées remplacent la date d’opération si l’option est
activée ; sinon cette dernière est utilisée.

Un compte seul conserve sa devise. Plusieurs comptes sont consolidés en EUR
aux taux locaux actuels, arrondis par écriture. Les parts converties utilisent
un arrondi cumulatif pour conserver exactement le total converti de l’écriture.
Un taux manquant empêche tout résultat, même si d’autres comptes sont calculables.
Ces statistiques ne reconstruisent pas les taux historiques.

## Préférences et protection

Mémoriser conserve comptes, période et options dans le snapshot chiffré et
les sauvegardes existantes. Sans action explicite, le brouillon reste seulement
dans le ViewModel. Les paramètres et résultats ne passent pas dans un Bundle ;
le verrouillage efface le brouillon et les préférences en mémoire.
Les dialogues et calendriers restent protégés contre les captures.

Le schéma 25 n’est écrit que si des préférences sont mémorisées ; les schémas
1 à 24 restent lus. Supprimer un compte réindexe la sélection ; si elle devient
vide, les préférences sont retirées. L’archivage conserve les données historiques
et n’empêche pas leur sélection explicite.

Retour arrière : conserver une sauvegarde chiffrée antérieure à la mise à jour.
Une version antérieure ne peut pas ouvrir le schéma 25. Ne pas rétrograder le
coffre en service ; restaurer une archive compatible dans un environnement
approprié en cas de besoin.

## Validation ciblée

Suite Statistics : calculs, périmètre des rapports, ventilations, devises,
hiérarchie, dates, zéros, bornes/annulation, codec et suppression de comptes.
Deux parcours synthétiques vérifient portrait et paysage avec texte agrandi,
40 comptes et tiers, dernier résultat, paramètres mémorisés et fermeture du coffre.
Tous les contrôles sont indépendants du coffre personnel.
Le formulaire ne contient pas de champ de texte libre : les dates passent
par le calendrier, le reste par des sélecteurs.

Validation du 23 décembre 2026 :
- compilation application et APK de tests, lint sans erreur ;
- 31 tests JVM ciblés réussis (9 calculs, 6 préférences, 6 codec, 10 anticipation) ;
- 2 parcours ASUS réussis, version 0.8.6-dev (code 66) installée et relancée ;
- 23 plans du harnais vérifiés, couverture Full et reçu de validation contrôlés.

La première exécution a détecté deux comparaisons de fixture à précision
décimale non normalisée ; la fixture a été alignée sur le codec existant.
La revue a aussi fait ajouter des régressions pour les noms de catégorie
contenant le séparateur de chemin et la borne inclusive des intervalles.
La seconde validation locale et la phase appareil ont réussi.

La CI GitHub est distincte de ces résultats locaux.
La rotation réelle, le rendu tablette et une restauration de sauvegarde
personnelle ne sont pas revendiqués par ces deux parcours.
