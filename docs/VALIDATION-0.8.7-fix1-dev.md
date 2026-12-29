# Validation 0.8.7-fix1-dev — 29 décembre 2026

Version 0.8.7-fix1-dev, code 72, sur dev/android-port.
[Périmètre et décisions](corrections-0.8.7-fix1.md).

## Validation locale

- Application et APK de tests compilés, lint et 79 tests JVM ciblés réussis.
  Le lot Visual087 couvre statistiques/préférences, dernier moyen, saisie,
  virements/devises, suggestions, tiers et modèles.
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

## Vérification ASUS en attente

Le harnais n’a pas trouvé l’ASUS configuré (absent ou non autorisé).
Aucune installation de cette version, aucun test appareil ni relancement n’a
donc été réalisé. Les 17 parcours synthétiques du lot Visual087 sont préparés :
centrage/clics/pointage, contrôles partagés, camembert Net et graphique, fiches
création/modification/moyen long/compte cible, modèles, clavier et grand texte.

Les captures à générer par ces tests restent à relire sur le rendu ASUS.
Les aperçus ne remplacent ni les mesures des cibles tactiles ni les essais clavier
et rotation. Les noms exceptionnellement longs et le texte agrandi peuvent
faire grandir les champs afin de rester lisibles.

Après reconnexion et déverrouillage, reprendre le harnais avec le même lot et
un reçu correspondant aux sources courantes. Aucun nouvel appairage,
redémarrage, flashage ou changement des réglages Android n’a été tenté.

## Portée

Aucun format du coffre ou des sauvegardes modifié ; aucune donnée personnelle
manipulée. L’export des statistiques reste limité aux agrégats du rapport, celui
des opérations à la liste filtrée. Le choix réel du fournisseur de documents,
déjà non validé de bout en bout en 0.8.7-dev, n’est pas revendiqué ici.

Retour arrière : correctif de version/code croissants reprenant les sources
précédentes, après validation ; aucune restauration de données nécessaire.
CI distante : résultat à vérifier séparément sur le commit publié.
