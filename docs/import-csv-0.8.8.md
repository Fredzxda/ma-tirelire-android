# Import bancaire CSV — 0.8.8-dev

Lot demandé le 30 décembre 2026 et confirmé explicitement dans le même échange.
Références : [roadmap](feuille-de-route-vers-1.0.0.md) et
[parcours d’import](import-releves-bancaires.md). L’import bancaire est un ajout
Android demandé ; sa présence dans le Palm historique n’est pas démontrée.

## Parcours et conservation

Depuis Fonctions dans Opérations, ouvrir Importer un relevé. Choisir un fichier
local, un compte actif et le profil de colonnes : date, libellé, montant signé
ou débit/crédit, date de valeur et référence facultatives. Séparateur, encodage,
séparateur décimal et format des dates sont explicites. La période utilise une
date de début incluse et une fin facultative ; aucune écriture avant l’aperçu.

Les décisions portent sur chaque ligne valide : ajouter, ignorer ou associer
à une écriture existante candidate. Chaque ajout demande explicitement une
catégorie et un moyen autorisés pour le compte et le sens ; aucun premier élément
du catalogue n’est imposé. L’association conserve l’écriture existante,
ses montants, dates, catégories, pointage et état de série ; seule la provenance
de l’import est enregistrée. L’import ne crée pas implicitement de virement lié
et ne pointe aucune écriture. Une même écriture ne peut absorber plusieurs lignes
du relevé dans un même lot.

Avant validation, une sauvegarde chiffrée distincte du contenu courant doit être
vérifiée. Si le coffre a changé depuis l’aperçu, le lot doit être recalculé.
L’enregistrement remplace atomiquement le snapshot du coffre avant d’actualiser
l’interface ; un échec ne doit pas appliquer une partie des écritures.

## Données et limites

Les profils et références d’import sont dans le snapshot chiffré et les
sauvegardes, schéma 27 lorsqu’ils sont présents. Les anciens formats restent
lisibles ; une ancienne application ne sait pas ouvrir le nouveau format.
Conserver une sauvegarde antérieure à l’import pour revenir à une version
précédente. Un retour arrière ne consiste pas à installer une ancienne version
sur un coffre de schéma inconnu.

Traitement local sans permission réseau, contenu financier en mémoire de session,
sans copie temporaire en clair ni journal du relevé. Le verrouillage efface
l’aperçu et les octets. Le fichier source reste à son emplacement choisi.

CSV borné à 4 Mio, 10 000 lignes de données et 100 colonnes ; guillemets échappés
et champs contenant séparateurs ou sauts de ligne sont analysés. Encodages :
UTF-8, Windows-1252 et ISO-8859-1. Formats de date proposés explicitement :
jour/mois/année, mois/jour/année, ISO et jour.mois.année. Les montants utilisent
la précision de la devise du compte, sans conversion implicite.

La validation reste propre au lot Imports ; les résultats exécutés et les limites
d’observation sont consignés dans VALIDATION-0.8.8-dev.md.

## Corrections graphiques associées

Les champs partagés à libellé fixe utilisent des marges verticales réduites,
avec un cadre d’environ 48 dp et une hauteur totale d’environ 56 dp au texte
standard. Le segment Dépense/Revenu garde son cadre de 36 dp ; la différence
préserve le libellé dans l’encoche et la saisie sans superposition.
Les champs peuvent grandir et les rangées adaptatives restent empilables.

L’aide de périodicité rejoint Informations dans le titre en création et
modification. L’export des statistiques devient une icône du titre ; les barres
ont un axe commun à toutes les profondeurs, seuls les libellés sont indentés.
Les [huit catégories Réglages](design/reglages-categories-2026-12-30.html)
restent des propositions ; aucune refonte des pages Réglages n’est intégrée.
