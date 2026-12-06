# Validation 0.7.22-dev — 6 décembre 2026

## Comportements

- Vendeur devient Tiers, facultatif pour dépenses et recettes. Suggestions locales
  de tiers confirmés, sans distinction compte/sens, sans toucher aux autres champs.
  Les suggestions de description gardent leur fonctionnement existant.
- Nouveaux virements internes : tiers vide, champ masqué, pas de suggestion ni de
  recherche sur un ancien tiers interne. Les transferts externes acceptent un tiers.
- Anciens tiers internes : nettoyage autorisé par Frédéric après sauvegarde.
  Au déverrouillage, si une sauvegarde est configurée, un fichier chiffré manuel
  est créé et relu pour vérifier ses octets avant nettoyage. Sans configuration,
  message demandant une sauvegarde ; une sauvegarde ultérieure déclenche le
  nettoyage. Aucun effacement en cas d’échec ; si le coffre change pendant
  l’écriture, nettoyage reporté. Écritures, pointage, dates, catégories et montants
  conservés. Une restauration d’une ancienne archive peut redéclencher ce contrôle.
- Montant / Devise / Moyen puis Description / Tiers ; pour les virements,
  Autre compte sous Moyen. En faible largeur/texte agrandi : champs empilés.
  Pour un transfert externe en faible largeur, Tiers reste sur une ligne séparée
  afin de conserver des champs utilisables avec le compte cible.
- Recherche : 25 retrouve 25,75 et 250,00 ; signe facultatif, virgule/point et
  groupements de milliers conservés. Toutes/Pointées/Non pointées se combine au
  texte et au mois et reste actif après fermeture du panneau et déverrouillage.
- Explications générales dans Informations ; les erreurs restent visibles.

Le format de sauvegarde reste 19 ; aucune clé ni primitive de chiffrement changée.
La sauvegarde avant nettoyage conserve les anciennes valeurs et permet un retour
arrière. Le remplacement de la base précède les mises à jour ciblées du modèle,
sans réinitialiser la navigation ni provoquer une seconde sauvegarde automatique.

## Contrôles ciblés

Suite Parties : PartiesTest, InternalPartyCleanupTest, MerchantTest,
TransactionSearchTest et NavigationResumeTest. Aucun Full ni SQLCipher/Keystore
sur appareil. Deux tests téléphone, sur activité isolée : formulaire/suggestions/
information/compte cible portrait-paysage, et recherche montant/pointage combinés.
Le formulaire synthétique est remonté après rotation sur le même modèle ; ce n’est
pas une vérification de tous les cas de recréation de l’application réelle.
Le nettoyage utilise le chemin de sauvegarde existant ; ses garanties d’échec et
de concurrence sont vérifiées par doubles en tests locaux, pas sur le coffre réel.

Résultats locaux : compilation des deux APK et lint réussis. 27 tests unitaires
ciblés réussis (Parties : 4, nettoyage : 4, Merchant : 5, recherche : 8,
navigation : 6). Dix plans du harnais vérifiés et les deux skills validés.
APK produit : 0.7.22-dev, code 52.
Installation vérifiée sur ASUS : 0.7.22-dev (code 52). Les deux scénarios
téléphone sont réussis et l’application a été relancée. Le scénario formulaire
a passé lors du lancement du lot. Le scénario recherche a ensuite été rejoué
seul après corrections du test : arbre sémantique non fusionné pour l’indicateur,
défilement de l’option en paysage/clavier ouvert et attente du rendu filtré.
Aucune modification du code applicatif après validation locale, aucun rejeu des
tests unitaires inchangés ni du formulaire déjà passé. CI non observée.

## Vérifications utilisateur

1. Taper un tiers puis choisir sa suggestion : les autres champs restent identiques.
2. Saisir une recette avec employeur/organisme, enregistrer et rouvrir.
3. Vérifier les deux lignes, le compte cible sous Moyen et le masquage du tiers
   interne en portrait et paysage. Les règles du virement sont dans Informations.
4. Rechercher 25 puis filtrer Pointées, Non pointées et Toutes ; changer de mois,
   fermer le panneau puis passer en arrière-plan et déverrouiller.
5. Si des anciens tiers internes existent, vérifier le message de sauvegarde et
   nettoyage ; conserver l’archive créée avant nettoyage.
