# Harmonisation visuelle — 0.8.6-fix1-dev

Référence : les deux planches de maquettes présentées et validées par Frédéric
le 26 décembre 2026 (Comptes/Statistiques/Saisie, puis Opérations/Recherche/Réglages).
Les originaux sont désormais [versionnés comme cible durable](cible-visuelle-2026-12-26.md).
Des écarts restent à réduire après fix2 ; la clôture ne vaut pas parité visuelle. Palette vert
#206859, encre #142D36, ivoire #F7F7F0, sauge #DAEBDF ; cartes claires bordées,
typographie sans-serif, commandes et pictogrammes cohérents, cibles de 48 dp.

## Décisions validées

- Navigation Comptes, Opérations, Statistiques, Réglages ; rail en paysage.
  L’ancien accès Statistiques isolé de Comptes est remplacé par cet onglet.
- Comptes : pictogramme bancaire, total et pointé conservés ; ajout du projeté
  à une date choisie et mémorisée, fin du mois par défaut. Le retour au mode
  fin de mois est explicite. Aucun changement de la définition des soldes.
- Statistiques : résultats immédiats, paramètres à la demande, camembert pour
  revenus/dépenses, barres divergentes pour net et tableau numérique.
  Les catégories se déplient par branche ; le parent garde son sous-total.
  Les descendants ne sont jamais ajoutés une deuxième fois au camembert.
  Tri par nom, dépenses, revenus ou net, dans les deux sens, entre frères.
  Net = revenus moins dépenses. Les montants directs du parent sont distincts.
- Filtres : dates inclusives, comptes, catégorie et descendants, moyen, tiers,
  marquées, dates de valeur et zéros. Les ventilations filtrées contribuent par
  leurs parts, dans tous les regroupements. La quinzaine Palm est reprise comme
  intervalle de 14 jours, ancré au lundi ; elle ne désigne pas les demi-mois.
- Opérations : contrat compact préservé, soldes fixes, cinq commandes, une seule
  ligne contextuelle, cartes et pointages indépendants. Aucun statut récurrent
  inventé pour une écriture ordinaire.
- Saisie : formulaire et géométrie des suggestions conservés, fond sauge,
  contour vert et texte sombre ; actions du portrait en bas, au-dessus du
  clavier. Les commandes paysage restent dans l’en-tête.
- Réglages : Utilisation (référentiels, prévisions/rappels, dates de valeur,
  affichage), Coffre (sécurité, sauvegardes, maintenance), À propos.
  Fonctions existantes réorganisées, sans ajouter les fonctions des lots futurs.
- Android : icônes de statut claires sur fond sombre opaque, application
  explicite des marges système ; pas de voile clair derrière les notifications.

## Protection et compatibilité

Brouillons, branches ouvertes et sélection graphique restent en mémoire, effacés
au verrouillage. Aucun libellé financier n’est enregistré dans un Bundle.
Paramètres mémorisés et date projetée passent par le snapshot chiffré existant.
Schéma 26 lorsqu’ils sont présents ; lecture des anciens schémas conservée.
La navigation chiffrée v1 conserve son ancien onglet Réglages via migration
vers l’index 3 ; la v2 reconnaît les quatre destinations.

Les filtres catégorie/moyen suivent les renommages et remplacements ; ils sont
vidés si leur référence est retirée sans remplaçant. La projection réutilise
ForecastBalances sur les comptes actifs, sans avancer les curseurs ni générer
de lignes. Un résultat n’est affiché que pour sa requête exacte.

Retour arrière : conserver une sauvegarde chiffrée antérieure à la mise à jour.
Une version antérieure ne peut pas lire le schéma 26 ; ne pas rétrograder le
coffre en service. Les maquettes ne constituent pas une preuve de parité Palm.
Les constats historiques et leurs sources figurent dans la conversation de
conception ; ni tris par montant ni camemberts n’ont été attribués à Palm.

## Validation

Suite VisualRefresh : calculs, préférences, projection, navigation, codec,
références, anticipation ; parcours synthétiques des graphiques, comptes,
réglages et barres Android, suggestions clavier ouvert, menus Opérations et
formulaires ciblés. Aucun accès automatique au coffre personnel.
Validation locale du 26 décembre 2026 : compilation application et APK de tests,
lint sans erreur, 73 tests JVM ciblés réussis. Les 24 plans du harnais passent.
À la rédaction initiale, les 14 parcours appareil étaient compilés mais en attente
de connexion ASUS. Après reconnexion, fix1 a été installée et les 14 tests ont
été exécutés : 13 réussis, un échec de configuration de fenêtre dans la fixture
paysage après rotation. Cette fixture et les écarts visuels observés sont repris
dans [0.8.6-fix2-dev](../VALIDATION-0.8.6-fix2-dev.md), validée par 14 tests ASUS.
La CI GitHub reste distincte de ces preuves locales.
