# Validation 0.8.6-fix4-dev — 27 décembre 2026

Version 0.8.6-fix4-dev, code 70, sur dev/android-port.
[Corrections et adaptations](design/corrections-graphiques-0.8.6-fix4.md).

- Compilation application/tests, lint et 54 tests JVM réussis : 75 secondes.
  Les recompilations des seuls tests de devise ont réutilisé les tâches inchangées
  (9 puis 8 secondes), avec le reçu final du harnais vérifié avant livraison.
- ASUS configuré : version installée vérifiée. 16 parcours validés au total :
  14 réussis dans VisualFidelity, puis les deux parcours de modification
  portrait/paysage rejoués seuls après correction du repérage de leur assertion.
  Aucun changement applicatif entre ces exécutions.
- Le nouveau test graphique vérifie des pixels blancs dans les secteurs 50 %
  et 25 % d’un camembert de largeur contrainte, en texte normal et à 1,5 ;
  il vérifie aussi la couleur rouge et le côté gauche de la barre de dépense.
- Les parcours statistiques vérifient l’absence des séparateurs internes.
  Le test JVM protège les signes des dépenses, revenus et nets, sans changer
  les montants des rapports.
- La devise est vérifiée dans une opération existante en portrait/paysage :
  hauteur identique au montant sur une ligne et libellé accessible complet.
  Les premiers contrôles cherchaient à tort le texte interne masqué par la
  sémantique du sélecteur ; les assertions portent désormais sur le cadre et
  son descendant bouton, sans modifier la protection ou supprimer le contrôle.
- Captures synthétiques extraites dans .pr-work/visual-fidelity/fix4/ :
  pourcentages blancs 50/25/15/10, absence des traits entre Loyer et Énergie,
  code EUR complet sur une ligne, vérifiés visuellement.
- Application relancée après les tests. Aucun redémarrage, aucune
  désinstallation, aucun changement des réglages Android ou du coffre personnel.

Limites : contrôles sur le seul ASUS autorisé et sur données synthétiques.
Les très petits secteurs peuvent toujours manquer de place ; leurs valeurs
restent lisibles dans la légende. L’arrondi entier du libellé du camembert est
visuel ; la légende conserve une décimale et les calculs restent inchangés.

Aucun format de coffre ou de sauvegarde modifié. Retour arrière : rétablir les
sources précédentes sur dev/android-port dans un correctif à code croissant,
puis appliquer la même validation avant livraison. Pas de restauration de données
requise par ce correctif visuel.

CI distante : résultat à consulter sur le commit publié, distinct des contrôles
locaux et ASUS ci-dessus.
