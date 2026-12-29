# Corrections 0.8.7-fix1-dev — 29 décembre 2026

Version 0.8.7-fix1-dev, code 72, sur dev/android-port.
Les retours de Frédéric du 29 décembre actualisent la cible visuelle et le
contrat des fiches, sans remplacer les maquettes versionnées.

- Cartes Opérations : hauteur de la 0.8.7 conservée. Le vide de la rangée de
  pointage est réparti dans les marges haute/basse, sans changer l’espacement
  entre les éléments visibles. Les métadonnées longues réduisent automatiquement
  cette compensation. La cible de pointage est agrandie nativement par Compose
  à 48 dp ; le montant et la description gardent leur action directe d’édition.
- Exports distincts : « Exporter les opérations » dans Fonctions reprend la
  liste filtrée (y compris les prévisions/virements qui y figurent).
  « Exporter les statistiques » exporte seulement les agrégats du rapport
  sélectionné et leurs totaux, sans lignes d’opérations. Les colonnes et le
  chiffrement décrits dans [le lot Exports](exports-0.8.7.md) sont inchangés.
- Net en camembert : chaque secteur représente la valeur absolue du net de son
  groupe ; les pourcentages utilisent la somme de ces valeurs absolues.
  Cette base est indiquée. La légende garde les montants signés et le centre
  affiche le net réel signé, jamais la somme absolue. Un net global nul peut
  ainsi garder des secteurs de groupes opposés ; des groupes tous nuls donnent
  un anneau vide. Les calculs comptables et l’export ne sont pas modifiés.
- Totaux statistiques : marges verticales 8 → 4 dp, sans changer les distances
  entre libellé et montant ; contenu centré.
- AppControlFrame harmonise mois, comptes, filtres, regroupement et tri avec les
  segments : cadre visible 36 dp dans une cible de 48 dp au texte standard.
  AppRectangle applique cette géométrie à toutes les vues qui l’utilisent.
  Les champs de formulaire à libellé fixe restent distincts : leur hauteur suit
  les champs Montant et Description. Les contrôles grandissent avec le texte.
- Création et modification : Montant/Devise ; Moyen avec Autre compte à droite
  seulement pour un virement ; Description/Tiers. Pas de tiers pour un virement
  interne lié. Les champs s’empilent quand la largeur ou le grand texte l’exige.
  Moyen occupe désormais la largeur utile et les libellés exceptionnellement
  longs peuvent encore revenir à la ligne pour leur lisibilité.
- Nouvelle opération : dernier moyen de l’opération enregistrée au plus grand
  identifiant, du même compte et du même sens, encore autorisé dans les
  référentiels. Prévisions non confirmées et paires de virements internes exclues.
  Aucun autre champ n’est recopié ; une édition reste respectée. Lors d’un changement
  de compte/sens en création, une proposition restée inchangée suit le nouveau
  contexte ; un choix distinct encore autorisé est conservé.
  La proposition de chéquier habituelle s’applique sans réserver de numéro.
- Modèles/macros : icône vectorielle à gauche de l’aide dans la barre de titre,
  avec description accessible et cible de 48 dp ; même catalogue et actions.

Aucun format du coffre ou des sauvegardes modifié.
Validation ciblée : lot Visual087, données fictives uniquement.
[Résultats et limites](VALIDATION-0.8.7-fix1-dev.md).
Retour arrière : correctif de version/code croissants reprenant les sources
précédentes, après validation ; aucune restauration de données nécessaire.
