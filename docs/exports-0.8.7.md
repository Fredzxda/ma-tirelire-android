# Exports — 0.8.7-dev

Version 0.8.7-dev, code 71, sur `dev/android-port`.

## Périmètre et adaptation Palm

Le lot Exports de la feuille de route et le cadrage du 8 novembre prévoient
les listes et statistiques, un CSV à séparateur point-virgule et des formats
locaux. Le fichier Android choisi avec le sélecteur système remplace Memo Pad.
Aucune connexion bancaire ou importation n’est ajoutée.

- Opérations > Fonctions > Exporter : compte, période, recherche simple/avancée,
  pointage et filtre des marques actifs, dans l’ordre de la liste complète
  filtrée (y compris les lignes hors écran). Les virements et prévisions visibles
  restent documentés dans cet export de liste.
- Statistiques > Exporter : résultats de la sélection courante, revenus, dépenses,
  net et devise. Le calcul existant reçoit `reportingTransactions()` ; les
  prévisions futures non confirmées et les virements internes liés restent exclus.
  Les catégories exportées sont les agrégats disjoints du calcul et leur total,
  sans les sous-totaux répétés de l’arbre déplié. La présentation de l’arbre et
  son tri ne modifient pas les montants exportés.
- UTF-8 avec BOM, CRLF, séparateur point-virgule, guillemets échappés. Dates et
  séparateur décimal suivent la région Android ; en-têtes français ou anglais.
  Les décimales d’origine et la devise explicite sont conservées.
  Les textes susceptibles de devenir des formules de tableur reçoivent une
  apostrophe ; les nombres typés conservent leur signe.
- Choix CSV chiffré par défaut à chaque ouverture ; mot de passe distinct,
  confirmé, suivant la politique existante (16 caractères minimum).
  Extension `.mtcsv`, primitives Argon2id/AES-GCM déjà utilisées par le projet,
  marqueur de contenu propre à l’export. Aucune clé du coffre ni configuration de
  sauvegarde n’est exportée. Ce format documentaire ne remplace pas une sauvegarde.
- CSV en clair seulement après confirmation explicite pour chaque export.
  Réglages > Sauvegardes > Déchiffrer un export permet de produire un CSV depuis
  un `.mtcsv` et son mot de passe, après le même avertissement. Cette action
  n’importe aucune écriture.
- Emplacement local uniquement (fournisseurs Android stockage externe et
  téléchargements) ; aucun fichier temporaire en clair ni permission générale
  de stockage. Le fichier enregistré est relu et comparé avant le message de succès.
  Taille bornée par la limite existante de 40 Mio, enveloppe comprise.
- État en mémoire seulement, effacé au verrouillage. Une absence de 30 secondes,
  l’écran éteint ou le verrouillage annule l’export en attente, comme la session
  existante. Les lanceurs de fichiers restent enregistrés hors du contenu masqué
  pour supporter la rotation et recevoir proprement un retour après verrouillage.
  Un fichier vide ou incomplet peut rester après une annulation ou une erreur ;
  aucune suppression automatique d’un document fournisseur n’est effectuée.

## Correctif graphique inclus

Les marges verticales des cartes Opérations passent de 8 à 4 dp, soit 8 dp
de moins par carte à contenu identique. Agencement des lignes, polices,
alignements et cible tactile de pointage de 48 dp conservés. Aucune hauteur
totale rigide : les libellés longs et le texte agrandi peuvent toujours grandir.

Références : [contrat Opérations](design/operations-proposition.md) et
[cible visuelle](design/cible-visuelle-2026-12-26.md). Ce correctif local ne
revendique pas une parité complète avec les deux planches.

## Vérification et retour arrière

Lot ciblé `Exports` dans le harnais : CSV, enveloppe chiffrée, calculs statistiques,
tri/recherche/périodes ; parcours synthétiques d’export et régressions des menus.
Les résultats réellement obtenus sont consignés dans
[le bilan de validation](VALIDATION-0.8.7-dev.md).

Aucun format du coffre ni de sauvegarde modifié. Retour arrière : rétablir les
sources précédentes sur la branche de développement dans un correctif à code
croissant, avec le même lot de validation. Les fichiers exportés restent sous
le contrôle de leur propriétaire ; aucune restauration du coffre n’est nécessaire.
