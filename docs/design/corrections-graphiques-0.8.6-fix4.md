# Corrections de saisie et graphiques — 0.8.6-fix4-dev

Retours de Frédéric du 27 décembre 2026 après 0.8.6-fix3-dev.

- Le code devise compact reste sur une ligne. Son chevron est retiré pour
  rendre au code les 48 dp utiles dans la colonne de 80 dp ; le contour
  et la cible du sélecteur restent inchangés. Les catégories longues
  conservent leur retour à la ligne.
- Le camembert utilise des pourcentages entiers compacts sur un anneau un peu
  plus épais, avec deux tailles de libellé du thème essayées et trois positions
  radiales. En grand texte, le graphe reçoit davantage de largeur, tout en
  conservant la légende indépendante à droite. Les libellés restent blancs
  et ne sont omis que si leur rectangle ne tient pas dans le secteur.
  Les valeurs à une décimale restent dans la légende et les détails.
- Les traits séparent les groupes principaux, jamais les descendants d’une
  catégorie développée. Le fond de sélection reste inchangé.
- Les dépenses des barres utilisent une valeur de présentation négative :
  rouge à gauche. Les revenus restent positifs à droite ; le net conserve
  son signe. Les montants comptables, totaux, tris et calculs ne changent pas.

Régressions couvertes dans les parcours existants : modification d’opération
et code devise complet sur une ligne, pixels blancs réellement dessinés dans
le camembert à deux échelles de texte, pixels rouges des dépenses à gauche,
absence de séparateurs internes et test JVM des signes de présentation.
Suite ciblée : VisualFidelity. Validation : ../VALIDATION-0.8.6-fix4-dev.md.
