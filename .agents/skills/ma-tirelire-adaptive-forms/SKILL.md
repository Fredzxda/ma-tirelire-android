---
name: ma-tirelire-adaptive-forms
description: Concevoir ou modifier les formulaires et sélecteurs de Ma Tirelire Android en conservant le portrait validé et un défilement utilisable en paysage, clavier ouvert et texte agrandi.
---

# Formulaires Ma Tirelire : portrait et paysage

Appliquer aux fiches de saisie, réglages et sélecteurs du projet
`C:/Dev/ma-tirelire-android`. Lire le [socle visuel partagé](../ma-tirelire-visual-system/SKILL.md)
pour les composants, formes, couleurs et corrections de rendu ; ne pas recréer
localement les contrôles de saisie ou les segments.
Pour la liste Opérations, conserver aussi le contrat
`.agents/skills/ma-tirelire-operations-ui/SKILL.md`.

## Portrait validé

- Garder une colonne principale lisible. Pour la saisie d’opération, disposition
  actualisée le 29 décembre 2026 : Montant / Devise sur une ligne,
  Moyen sur la suivante, avec Autre compte à sa droite uniquement pour un virement,
  puis Description / Tiers. Même organisation en création et modification.
  Pas de tiers si un compte interne est choisi. Modèles/macros : icône à gauche
  du i dans la barre de titre. Empiler si la largeur
  ou le texte agrandi empêchent de garder des champs lisibles et atteignables.
- Dans les réglages de catégories, arbre au-dessus des propriétés sur téléphone,
  avec défilements distincts et hauteur utile pour les deux. Sur tablette large,
  deux panneaux sont possibles. L'en-tête ne doit pas évincer le contenu.
- Libellés visibles dans l'encoche des champs même vides. Même typographie et
  hauteur de base pour les contrôles voisins ; texte long autorisé à revenir
  à la ligne. Ne pas remplacer les sélecteurs de date par du texte libre.
- Conserver le point décoratif des catégories sans enfant et les flèches sur
  celles avec enfants. Flèche et nom restent deux actions tactiles distinctes.

## Implémentation des champs et sélecteurs

- Réutiliser PinnedLabelField pour le libellé fixe, EntryCompactSelector pour
  date/catégorie/périodicité et les autres champs de sélection.
- Les valeurs longues en lecture seule peuvent revenir à la ligne. Exception :
  le code devise compact reste complet sur une ligne ; CurrencySelector retire
  son chevron dans la colonne étroite. Garder la hauteur du champ Montant.
- Le compte et le sens de l’opération réutilisent respectivement AppRectangle
  et AppSegments. Ces derniers sont partagés avec les statistiques.
- Ne pas envelopper le dialogue Informations dans OperationsHeaderTheme :
  garder son thème clair et son texte sombre, même depuis un bandeau vert.
- Vérifier les mêmes contraintes à la modification d’une opération existante,
  et pas seulement à sa création.

## Paysage et hauteur disponible

- Ne pas déduire une disposition utilisable uniquement d'un seuil de largeur.
  Tenir compte de l'orientation, de la hauteur, du clavier et des grands textes.
- Lorsque titre, onglets et boutons ne laissent qu'une ligne de liste, déplacer
  les commandes dans un rail latéral défilant. Arbre et formulaire disposent
  alors de toute la hauteur et défilent indépendamment.
- Un sélecteur avec recherche garde une véritable zone de résultats défilante ;
  les commandes Fermer/Créer/Aucune ne doivent pas occuper tout le bas de l'écran.
- Tous les champs et actions de fin de formulaire doivent rester atteignables.
  Des cibles de 48 dp et des caractères lisibles priment sur le « tout sans scroll ».

## Vérifications concrètes

- Sur données fictives : portrait puis paysage, au moins 40 lignes, noms longs,
  plusieurs niveaux, clavier ouvert/fermé, texte Android agrandi.
- Atteindre la dernière ligne de l'arbre ET la dernière action des propriétés ;
  sélectionner une ligne, rechercher un enfant et effacer la recherche.
- Vérifier la conservation à la rotation. Garder les libellés, recherches et
  brouillons sensibles dans le ViewModel ou le coffre chiffré ; pas dans un
  Bundle Android/rememberSaveable. Les clés de listes sauvegardables ne doivent
  pas être des libellés financiers.
- Réutiliser le harnais Play. Le test
  `landscapeCategoryPanesKeepHeightAndScrollToLastItems` démontre la hauteur et
  le défilement des panneaux ; l'étendre si leur organisation change. Un succès
  de compilation ne vaut pas observation sur téléphone. Signaler les variantes
  non essayées et ne pas déclarer un test exécuté lorsqu'ADB est absent.

## Explications

Dans les Réglages aussi, les explications sous les boutons passent par Informations.
Garder visibles les valeurs courantes, les erreurs et les confirmations nécessaires.
Les suggestions de saisie restent dans le formulaire défilant, sans recouvrir le
clavier ni les champs suivants. Vérifier la saisie clavier ouvert en portrait/paysage.
Depuis le correctif de la 0.8.4, la fenêtre des suggestions occupe dès son
ouverture toute la largeur utile du formulaire et garde cette largeur au défilement.
La première proposition est initialement alignée sur le bord gauche du champ actif :
le retrait initial fait partie du contenu défilant. Réserver sa rangée sous les
champs ; réutiliser les arrondis légers du composant EntrySuggestions,
cibles de 48 dp, texte complet défilant.
Mesurer les positions et tailles non rognées des champs, même hors du viewport.



Toute explication générale du fonctionnement appartient à un bouton Informations
et à son dialogue, comme dans la vue Opérations. Aucun paragraphe pédagogique
permanent dans les formulaires (y compris les règles de virement). Garder visibles
les libellés, erreurs, résultats et confirmations nécessaires à l’action.
