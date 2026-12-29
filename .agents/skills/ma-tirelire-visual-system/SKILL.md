---
name: ma-tirelire-visual-system
description: Concevoir ou modifier la présentation de Ma Tirelire Android en réutilisant ses composants visuels communs, notamment navigation, comptes, statistiques, boutons et sélecteurs.
---

# Socle visuel de Ma Tirelire

Appliquer dans ce dépôt pour toute évolution de présentation, y compris les
vues nouvelles. Les règles ci-dessous décrivent les décisions intégrées jusqu’à
0.8.7-fix1-dev ; elles ne certifient pas une parité complète avec les maquettes.

Lire la [cible visuelle et ses deux PNG](../../../docs/design/cible-visuelle-2026-12-26.md).
Pour les interactions Opérations, lire le [skill dédié](../ma-tirelire-operations-ui/SKILL.md) ;
pour la saisie et les sélecteurs, lire les [règles adaptatives](../ma-tirelire-adaptive-forms/SKILL.md).

## Composants à réutiliser

Les fichiers cités sont dans app/src/main/java/org/matirelire/android/.

| Besoin | Implémentation existante |
|---|---|
| Palette, typographie et formes | AppTheme et AppPalette dans AppVisuals.kt |
| Actions et boutons à contour | AppButton et AppOutlinedButton dans AppButtons.kt |
| Navigation, boutons de sélection, segments, chevrons | AppNavigationItem, AppRectangle, AppSegments, AppDropdownChevron dans AppControls.kt |
| Champs à libellé fixe et sélecteurs de saisie | PinnedLabelField et EntryCompactSelector dans leurs fichiers homonymes |
| Camembert et barres | StatisticsDonut et StatisticsDivergingBar dans StatisticsCharts.kt ; lignes et groupes dans StatisticsScreen.kt |

Adapter ces composants partagés lorsqu’un besoin est commun. Éviter les copies
locales et les boutons Material par défaut qui réintroduisent des formes en
pilule. Conserver les adaptations spécifiques déjà nécessaires à une vue.

- Palette de référence : vert #206859, encre #142D36, ivoire #F7F7F0,
  sauge #DAEBDF. Utiliser les rôles du thème plutôt que multiplier ces valeurs.
- Police sans serif et styles MaterialTheme.typography ; même rôle typographique
  pour les informations de même niveau. Le centre du camembert reprend ces styles.
- Angles des contrôles : AppControlShape, 6 dp. Les cartes et panneaux gardent
  la hiérarchie des formes du thème ; les pastilles de légende peuvent être rondes.
- Chevrons des sélecteurs dessinés par AppDropdownChevron, avec trait constant ;
  ne pas les remplacer par des caractères « ▾ » ou « ⌄ » dépendants de la police.
- AppRectangle et les contrôles mois/tri réutilisent AppControlFrame : même cadre
  visible de 36 dp dans une cible de 48 dp que les segments au texte standard.
  Préserver la hauteur des champs à libellé fixe, distincts de ces contrôles.
- AppSegments : cadre visible compact de 36 dp au texte standard dans une cible
  tactile de 48 dp, sélection verte arrondie alignée sur le cadre, sans traits
  verticaux entre options. Agrandir ensemble les options si le texte le demande.
- AppNavigationItem : un seul rectangle sauge englobe icône ET texte sélectionnés,
  dans la barre du bas comme dans le rail paysage.

## Comptes et saisie

- Comptes : libellés « Total des comptes » et « Pointé », prévision à droite
  du total ; empiler si la largeur ou le grand texte l’exige. Ajout carré à
  angles légèrement arrondis.
- Compte de saisie : AppRectangle ; Dépense/Revenu : AppSegments, comme les
  choix des statistiques. Date, catégorie, moyen et périodicité :
  EntryCompactSelector avec libellé toujours dans l’encoche du contour.
  Les dates ouvrent un calendrier, comme Date de fin.
- Code devise compact : une seule ligne complète. Dans la colonne de 80 dp,
  CurrencySelector utilise singleLine = true et showChevron = false.
  Ne pas appliquer cette exception aux chemins de catégories longs :
  ceux-ci doivent pouvoir revenir à la ligne.
- Informations : dialogue clair avec texte sombre et opaque, hors du thème
  sombre du bandeau. Vérifier aussi Dissocier et Supprimer sur le fond vert.

## Statistiques

- Mois capitalisé et lisible ; mois, Comptes, Filtres, regroupement et tri ont
  le même cadre visible de 36 dp et la même cible de 48 dp que les segments. Les deux rangées de choix utilisent AppSegments.
- Camembert à gauche, légende défilante indépendante à droite, détail dépliable
  dessous. Donner davantage de largeur au graphe en grand texte.
- Pourcentages blancs réellement dessinés dans les secteurs : libellés entiers
  compacts sur le graphe, valeurs à une décimale dans la légende et les détails.
  Essayer les styles de libellé du thème et les positions radiales disponibles.
  Omettre seulement les libellés dont le rectangle ne tient pas dans le secteur,
  en respectant le trou central et le bord extérieur (percentageFits).
- Catégorie développée sur fond sauge ; détails rapprochés. Séparateurs entre
  groupes principaux uniquement, jamais entre leurs sous-catégories dépliées.
- Net en camembert : secteurs proportionnels aux valeurs absolues des nets par
  groupe ; montants signés conservés dans la légende, net signé réel au centre,
  base des pourcentages explicitement visible. Jamais de secteur négatif ni de
  confusion entre somme absolue et net comptable.
- Barres : dépenses rouges vers la gauche, revenus verts vers la droite,
  net selon son signe. Utiliser StatisticsDisplayRow.barValue pour le dessin ;
  metricValue et les montants comptables restent inchangés.

## Vérification d’un changement visuel

Comparer des captures synthétiques aux PNG cibles, à orientation et échelle
de texte comparables. Un succès fonctionnel ou de compilation ne prouve pas
la fidélité visuelle. Consigner les adaptations nécessaires à l’accessibilité.

Vérifier la devise en création ET modification, les chemins longs, portrait,
paysage, clavier et grand texte. Pour les pourcentages, contrôler le graphe
lui-même, pas seulement la légende : StatisticsDeviceTest vérifie des pixels
blancs à largeur contrainte en texte normal et à 1,5, ainsi que les barres rouges
à gauche. EntryLayoutDeviceTest couvre la hauteur et le code devise en édition.
Choisir le lot adapté dans docs/workflow-validation.md, sans relancer Android
pour une modification documentaire seule.
