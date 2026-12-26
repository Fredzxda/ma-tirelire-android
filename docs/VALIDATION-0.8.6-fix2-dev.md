# 0.8.6-fix2-dev — fidélité aux maquettes

Correctif demandé après observation de la 0.8.6-fix1-dev sur ASUS.
Les maquettes du 26 décembre restent la référence ; aucune règle comptable
ni aucun format de coffre ou de sauvegarde n’est changé dans ce correctif.

- Opérations : séparateurs blancs, titre et soldes plus lisibles, ajout carré
  compact dans une cible de 48 dp, sélection de menu en bouton et panneau sauge.
  Recherche et sélecteurs partagent la même hauteur de base et le même contour.
- Cartes : lignes resserrées, description et montant renforcés ; pointage toujours
  indépendant, sans réduire sa cible tactile. Prévision bleue, À confirmer ambre,
  Confirmée sauge avec textes foncés explicites.
- Statistiques : rectangles et segments cohérents avec la maquette, trois totaux
  alignés ; graphe à gauche et groupes principaux défilants à droite, détail
  arborescent dessous avec pourcentages calculés sur un total fixe. Pas de
  camembert ni de pourcentage de répartition du net signé.
- Suggestions : fond opaque fixe, contours de 2 dp, angles de 8 dp ; largeur,
  défilement et alignement initial sur le champ actif conservés.

Le journal de la tentative précédente confirme 14 tests exécutés, 13 réussis.
L’échec paysage concernait la configuration des barres Android dans l’activité
fictive recréée par la rotation ; le test configure maintenant la nouvelle
fenêtre après reprise, sans supprimer les assertions de contraste et de marges.

Validation ciblée VisualFidelity : statistiques, suggestions, tri/recherche/périodes
en JVM ; composants et menus touchés, clavier, grand texte, reprise du test
paysage et quatre captures PNG des vrais composants sur données fictives.
Les captures sont enregistrées localement dans .pr-work/visual-fidelity/fix2,
hors Git. Aucun test ni capture du coffre personnel.

Validation finale du 26 décembre 2026 : compilation, lint et 47 tests JVM ciblés
réussis ; les 25 plans du harnais passent. Les 14 tests ASUS VisualFidelity
réussissent. Version 0.8.6-fix2-dev (code 68) installée, vérifiée et relancée.
Une assertion d’icône dans une liste paysage attend maintenant le défilement
vers le compte concerné, sans supprimer le contrôle d’affichage.

Les quatre captures réelles ont été relues : séparateurs et sélection Recherche,
totaux sans débordement, camembert à gauche, légende à droite sans groupes à zéro,
détails avec pourcentages et bandeau de suggestions. Les parcours vérifient
également le défilement indépendant de la légende et la hauteur stable du menu.
La [CI GitHub du commit applicatif 5adc824](https://github.com/Fredzxda/ma-tirelire-android/actions/runs/51983730837)
a réussi ; elle reste une preuve distincte de ces résultats locaux.

Version clôturée à la demande de Frédéric le 26 décembre 2026. Des écarts
visuels subsistent : les [maquettes versionnées](design/cible-visuelle-2026-12-26.md)
restent la cible, sans déclaration de parité. Le prochain chat dispose d’un
[point de reprise](REPRISE-APRES-0.8.6.md).
Retour arrière : sauvegarde chiffrée compatible avec le schéma 26 de fix1 ;
aucun nouveau schéma n’est introduit ici. Pas de désinstallation automatique.
