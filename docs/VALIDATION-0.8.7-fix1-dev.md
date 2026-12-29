# Validation 0.8.7-fix1-dev — 29 décembre 2026

Version 0.8.7-fix1-dev, code 72, sur dev/android-port.
[Périmètre et décisions](corrections-0.8.7-fix1.md).

## Validation locale

- Application et APK de tests compilés, lint et 93 tests JVM ciblés réussis.
  Le lot Visual087 couvre statistiques/préférences, dernier moyen, saisie,
  virements/devises, suggestions, tiers, modèles et référentiels.
- La CI du commit 3ae9b04 a exécuté 374 tests JVM et relevé deux attentes
  supplémentaires supposant un moyen initial vide (PartiesTest et
  ReferenceCatalogTest). Adaptées sans changer le comportement applicatif ; les
  contrôles d’indépendance des tiers et de références interdites sont conservés.
  Ces deux classes sont ajoutées au lot ciblé (93 JVM réussis localement).
- Première passe : trois attentes des suggestions supposaient encore un moyen
  vide à la création. Adaptées au nouveau défaut ; les tests de remplissage d’un
  champ vide le vident explicitement et conservent leurs contrôles de références.
- Revue indépendante : prise en compte du dernier moyen lors d’un changement
  de compte/sens, sans écraser un choix distinct ni une édition. Régression dédiée.
  Chéquier proposé sans réservation, aucune cible de virement recopiée.
- Dernière validation complète après corrections : 68 s, puis recompilation
  ciblée des tests (9 s) après précision du repérage du montant de carte.
- Contrôle du harnais : 27 plans ciblés, inventaire Full et versions validés.
  Aucun lancement de Full.
- Trois aperçus Android Studio en mémoire, à partir des composants réels et de
  données fictives : cartes recentrées, camembert Net (+2 600 / −800 / −400,
  centre +1 400 et parts 68,4 / 21,1 / 10,5 %), Moyen sur ligne pleine largeur.
  Comparaison de structure à la cible versionnée ; pas de parité complète
  revendiquée. Le fond transparent des aperçus isolés n’est pas le fond de l’application.

## Vérification ASUS

Après reconnexion, installation de la 0.8.7-fix1-dev vérifiée ; 17 parcours
synthétiques validés au total, puis application relancée. Le coffre personnel
n’a pas été ouvert par les tests. Aucun changement de code applicatif entre
l’installation et les reprises ciblées des tests.

- Première passe : 14 parcours réussis. L’assertion de centrage mesurait le bas
  du seul texte de pointage au lieu du bas de la case, plus haute ; corrigée
  pour mesurer tout le contenu visible, sans relâcher la tolérance. Clic montant
  ouvrant la fiche sans pointer, pointage séparé et cible tactile native de
  48 dp validés après reprise.
- Deux parcours statistiques ont expiré dans la capture Compose multi-fenêtres.
  Les assertions du Net ont ensuite réussi ; la capture système du dialogue
  de compatibilité était noire, conformément à sa protection. Ces tests suivent
  désormais StatisticsScreen, comme la destination de production, dans leur
  activité fictive, sans modifier aucune protection de l’application.
  Portrait et paysage à texte 1,5 ont été rejoués avec succès.
- Fiches : création/modification, moyen long sur sa ligne, Autre compte
  conditionnel, icône des modèles, clavier et texte agrandi validés.
- Cinq captures fictives extraites dans .pr-work/visual-fix087/ et relues :
  carte centrée, champs portrait/paysage, camembert Net −40,00 et légende signée.
  Les captures de composants n’incluent pas toujours le cadre extérieur,
  les insets et le thème de l’application ; elles ne certifient pas une parité
  visuelle exhaustive avec les maquettes.
- Recompilations des seuls tests réutilisant les tâches inchangées : 14 puis
  10 secondes. Validation finale des 93 JVM et lint : 15 secondes.

Les noms exceptionnellement longs et le texte agrandi peuvent faire grandir
les champs afin de rester lisibles. Aucun nouvel appairage, redémarrage,
flashage ou changement des réglages Android n’a été tenté.

## Portée

Aucun format du coffre ou des sauvegardes modifié ; aucune donnée personnelle
manipulée. L’export des statistiques reste limité aux agrégats du rapport, celui
des opérations à la liste filtrée. Le choix réel du fournisseur de documents,
déjà non validé de bout en bout en 0.8.7-dev, n’est pas revendiqué ici.

Retour arrière : correctif de version/code croissants reprenant les sources
précédentes, après validation ; aucune restauration de données nécessaire.
CI distante : résultat à vérifier séparément sur le commit publié.
