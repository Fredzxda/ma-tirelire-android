# Harmonisation visuelle — 0.8.6-fix3-dev

Périmètre demandé par Frédéric le 27 décembre 2026, avant le lot fonctionnel
Exports. Cette étape poursuit la cible du 26 décembre, sans modifier les
maquettes originales, les calculs, le coffre ou les règles comptables.

- Navigation : rectangle de sélection à angles de 6 dp englobant icône et texte,
  dans la barre du bas et le rail paysage.
- Comptes : « Total des comptes » et « Pointé », prévision à droite du total.
  Empilement sous 300 dp utiles ou au-delà de 1,3 de facteur de texte, afin
  de garder les montants complets. Ajout carré légèrement arrondi.
- Statistiques : mois capitalisé et agrandi, commandes mois/comptes/filtres de
  48 dp, chevrons dessinés avec un trait constant. Segments partagés : contour
  et sélection arrondis, sans séparateurs verticaux, cadre visible de 36 dp au
  texte standard dans une cible de 48 dp. Hauteur adaptée aux grands textes.
- Camembert : police du thème partagée avec les montants ; pourcentages blancs
  uniquement si le rectangle complet et sa marge tiennent dans le secteur et
  hors du trou central. Les valeurs restent disponibles dans la légende.
- Détails : retrait et espacements rapprochés, fond sauge sur la ligne de chaque
  catégorie développée ; cibles tactiles de 48 dp préservées.
- Saisie : dialogue Informations hors du thème sombre du bandeau, texte sombre
  sur surface claire. Boutons du bandeau contrastés, y compris Dissocier et
  Supprimer. Compte dans un sélecteur commun aux statistiques, sens dans les
  segments partagés ; date, catégorie et périodicité dans des champs à contour,
  libellé toujours dans l’encoche et chevron commun.
- Les chemins longs des sélecteurs reviennent à la ligne : leur calque tactile
  ne doit pas rendre inaccessible une partie de la valeur.
- Les boutons d’action et boutons à contour de toutes les vues réutilisent
  AppButton et AppOutlinedButton : angles de 6 dp par défaut ; couleurs,
  comportements Material et adaptations spécifiques existantes conservés.
  Les champs et cartes reprennent les formes du thème.

L’accessibilité impose un espacement tactile supérieur à celui de la photo,
notamment dans les lignes des statistiques. Les formes sont communes, mais
les cartes, commandes et champs gardent une hiérarchie visuelle distincte.
La fidélité visuelle demeure progressive ; compilation et tests fonctionnels
ne constituent pas une validation esthétique de Frédéric.

Validation ciblée : VisualFidelity, complétée par AccountProjectionTest et le
parcours Comptes portrait. Les parcours existants de saisie vérifient aussi le
changement de compte/sens et la couleur opaque sombre du texte de l’aide via
son résultat de mise en page, sans désactiver la protection des captures.
Les captures de composants se limitent aux données synthétiques.
Résultats et limites : ../VALIDATION-0.8.6-fix3-dev.md.
