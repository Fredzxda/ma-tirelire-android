# Feuille de route vers 1.0.0

État au 26 décembre 2026 : 0.8.4-dev validée localement et sur ASUS (40 tests JVM, 4 parcours appareil ciblés). Rapprochement avancé, suggestions extensibles et en-tête Opérations harmonisé avec Comptes livrés. Voir [le périmètre et les limites](rapprochement-avance-0.8.4.md). 0.8.5-dev validée localement et sur ASUS (39 tests JVM, 2 parcours ciblés) : consultation des soldes prévisionnels réutilisant l’anticipation existante, sans nouveau réglage de génération. Voir [le périmètre et les adaptations](soldes-previsionnels-0.8.5.md). 0.8.6-dev validée localement et sur ASUS (31 tests JVM, 2 parcours ciblés) : statistiques et graphiques, ventilations et hiérarchie, tiers, périodes et préférences chiffrées. Voir [le périmètre et les limites](statistiques-graphiques-0.8.6.md). 0.8.6-fix1-dev intègre les maquettes validées : navigation et interface harmonisées, camemberts/barres/tableaux, hiérarchie et tris, projection des comptes à date mémorisée et contraste des barres Android. Validation locale fix1 : 73 JVM et build/lint réussis. La 0.8.6-fix2-dev rapproche le rendu des maquettes : séparateurs, typographie, boutons et panneaux Opérations, suggestions et disposition des statistiques. Compilation, lint, 47 JVM et 14 tests ASUS réussis ; version installée et relancée. Voir [la validation du correctif](VALIDATION-0.8.6-fix2-dev.md). Voir [la conception et les limites](design/harmonisation-0.8.6-fix1.md). Prochain lot proposé : exports en 0.8.7-dev.
0.8.6-fix2-dev clôturée le 26 décembre à la demande de Frédéric ; CI applicative réussie. La fidélité visuelle reste à poursuivre vers les [maquettes désormais versionnées](design/cible-visuelle-2026-12-26.md). Voir [le point de reprise du prochain chat](REPRISE-APRES-0.8.6.md).

**Découpage proposé : ordre et numéros ajustables, sans dates promises.**
Ce document actualise les lots initiaux du cadrage du 8 novembre ; leur numéro
ne prouve pas leur achèvement. Les fonctions manquantes des anciens lots sont
reprises ici. Chaque lot pourra être fractionné selon sa taille et les essais.

Le 27 décembre, les retours visuels de Frédéric sont intégrés dans
0.8.6-fix3-dev avant les exports : navigation, comptes, statistiques et saisie
réutilisent les mêmes composants. Voir les [décisions et adaptations](design/harmonisation-0.8.6-fix3.md)
et la [validation](VALIDATION-0.8.6-fix3-dev.md). Le lot Exports reste en 0.8.7-dev.

Le 28 décembre, la 0.8.7-dev intègre les exports et le correctif de hauteur des
cartes Opérations. Validation locale : 47 tests JVM, compilation et lint ; neuf
parcours synthétiques ASUS validés au total, version installée et relancée.
Le choix réel du fournisseur de documents reste à vérifier ; voir le
[bilan et ses limites](VALIDATION-0.8.7-dev.md). Prochain lot proposé : import
bancaire CSV en 0.8.8-dev.

Le 29 décembre, la 0.8.7-fix1-dev corrige le centrage des cartes, harmonise les
contrôles, ajoute le camembert Net et réorganise création/modification avec le
dernier moyen proposé et une icône des modèles. Voir les [décisions](corrections-0.8.7-fix1.md)
et la [validation](VALIDATION-0.8.7-fix1-dev.md). Le prochain lot reste 0.8.8-dev.

Le 30 décembre, 0.8.8-dev intègre l’import bancaire CSV local, l’aperçu et le rapprochement avant validation, avec corrections des champs de saisie et des statistiques. Validation locale : compilation, lint et 63 tests JVM ; 14 tests synthétiques ASUS réussis, version installée et relancée. Le parcours réel du fournisseur de documents et la restauration restent à vérifier. Les catégories internes des Réglages sont proposées en maquettes uniquement, avant validation de Frédéric. Voir le [périmètre du lot](import-csv-0.8.8.md) et la [validation et ses limites](VALIDATION-0.8.8-dev.md). Prochain lot fonctionnel : OFX/QIF en 0.8.9-dev.

Le 31 décembre, 0.8.8-fix1-dev intègre les huit pages internes des Réglages après validation des maquettes par Frédéric : contrôles directs, sous-pages de gestion et navigation commune. Compilation, lint, 53 tests JVM et 13 tests ASUS ciblés réussis ; version installée et relancée. Voir [le bilan et ses limites](VALIDATION-0.8.8-fix1-dev.md). Le prochain lot fonctionnel reste OFX/QIF en 0.8.9-dev ; les préférences supplémentaires de 0.8.12 ne sont pas ajoutées.

## Déjà disponible

- Coffre local chiffré, authentification Android automatique, code supplémentaire
  facultatif, verrouillage en arrière-plan, aperçu et captures protégés.
- Sauvegardes chiffrées locales manuelles et hebdomadaires dues à l'ouverture,
  restauration et normalisation des dates avec sauvegarde distincte vérifiée.
- Comptes multidevises : création, nom, solde initial, soldes total et pointé.
- Saisie, modification, suppression, catégories/moyens simples réutilisables,
  dates, virements internes liés, y compris entre devises et conversion d'une écriture simple.
- Catégories hiérarchiques, types et visibilité par compte ; remplacement et retrait.
- Taux locaux, montants d’origine, arrondis et consolidation en EUR, dissociation
  des liens de virement. Voir [le lot Devises livré](devises-0.7.10.md).
- Séries : fréquences, limites, génération/anticipation, prévision/à confirmer/
  confirmée, portée des modifications et préservation des écritures enregistrées.
- Pointage manuel et rapprochement guidé par solde cible, échéances à venir.
- Tri, recherche textuelle, navigation mensuelle/historique, interface adaptative,
  FR/EN et formats suivant la locale du téléphone.

Ces fonctions sont implémentées ; elles restent incluses dans les essais de
non-régression et les validations finales de sécurité/récupération.

## Prochains lots proposés

| Version | Lot | Résultat attendu |
|---|---|---|
| 0.8.0-dev | Modèles de saisie et macros | Implémentation : champs réutilisables, codes courts dans le sélecteur, validation automatique facultative. Voir [le périmètre et les adaptations](modeles-macros-0.8.0.md). Validation de livraison ci-dessous. |
| 0.8.1-dev | Rappels et alertes | Implémentés : opérations futures, échéances à confirmer, seuils par compte, notifications génériques et accès ciblé aux opérations. Correctifs de filtrage validés sur ASUS. Voir [le périmètre et les limites](rappels-alertes-0.8.1.md). |
| 0.8.2-dev | Recherche avancée | Implémentée : dates personnalisées, montants signés, catégories/moyens exacts, chèques, relevés, états et ET/OU/NON-OU. Voir [le périmètre et les validations](recherche-avancee-0.8.2.md). |
| 0.8.3-dev | Marquage et actions groupées | Marquage sauvegardé, sélection/inversion, navigation et actions sur les marques visibles avec confirmation. Voir [le périmètre et les corrections](marquage-actions-0.8.3.md). |
| 0.8.4-dev | Rapprochement avancé | Implémenté : propositions par solde cible, critères dates/nombre, références et confirmation explicite ; recherche bornée et limites visibles. Voir [le périmètre et les validations](rapprochement-avance-0.8.4.md). |
| 0.8.5-dev | Soldes prévisionnels complets | Implémenté et validé localement/ASUS : aujourd’hui, date/aujourd’hui+N, minimum quotidien, modes pointé/marqué et sélection temporaire des comptes ; réutilisation de l’anticipation et de sa réserve sans doublon. Voir [le périmètre et les adaptations](soldes-previsionnels-0.8.5.md). |
| 0.8.6-dev | Statistiques et graphiques | Implémentés et validés localement/ASUS : revenus/dépenses par période, catégorie, tiers, moyen ou compte ; ventilations, hiérarchie, dates de valeur, intervalles, zéros et paramètres chiffrés. Voir [le périmètre et les adaptations](statistiques-graphiques-0.8.6.md). |
| 0.8.7-dev | Exports | Implémentation : liste filtrée et statistiques en CSV régional, chiffrement par défaut, confirmation du clair à chaque export et déchiffrement documentaire. Cartes Opérations compactées sans réagencement. Voir [le périmètre et les adaptations](exports-0.8.7.md) et [la validation](VALIDATION-0.8.7-dev.md). |
| 0.8.8-dev | Import bancaire CSV | Choix du compte et des colonnes, date de début incluse et fin facultative, aperçu des écritures existantes et rapprochement anti-doublon avant validation atomique. Traitement local. |
| 0.8.9-dev | Import OFX/QIF | Formats supplémentaires, références bancaires et anti-doublon entre relevés chevauchants ; association aux saisies, séries et virements existants. |
| 0.8.10-dev | Plusieurs bases et propriétés complètes | Créer/ouvrir/cloner/supprimer des bases distinctes, propriétés et notes ; compléter les propriétés des comptes (numéro, notes, sélection pour consolidation) et leurs parcours de gestion. |
| 0.8.11-dev | Maintenance et purge | Contrôles de cohérence et outils de réparation maîtrisés ; purge avec report des soldes ou agrégation, toujours précédée d'une sauvegarde vérifiée. |
| 0.8.12-dev | Personnalisation, préférences et refonte des Réglages | Organisation des Réglages maquettée et validée le 26 décembre, intégrée dès 0.8.6-fix1-dev (validation appareil en attente). Restent écran initial, champs visibles, présentation selon les types ; langue/région/formats configurables dans l'application et réglages fonctionnels inclus dans les sauvegardes. |
| 0.8.13-dev | Widgets et raccourcis Android | Accès rapide à la saisie et aux fonctions utiles ; actions sensibles après déverrouillage, aucune information financière exposée par défaut. |
| 0.8.14-dev | Gestion complète du coffre | Modification du code supplémentaire, parcours de changement de protection Android, clés invalidées, récupération depuis archive et réglages de sécurité clairement gérés. |
| 0.8.15-dev | Rapports de plantage locaux | Collecte limitée et expurgée, consultation et partage volontaire depuis l'application ; aucun envoi automatique. Les journaux techniques actuels ne constituent pas encore ce dispositif. |
| 0.9.x-dev | Bêta de parité et préparation de distribution | Audit exhaustif, corrections, migrations, récupération, tests multiappareils, accessibilité, documentation, licences, dépôt public/CI et signature de distribution. Pas de nouvelles grandes familles de fonctions pendant la stabilisation. |
| 1.0.0 | Version stable | Fonctions Palm retenues couvertes ou adaptations explicitement acceptées, critères de stabilité/sécurité/récupération satisfaits et accord de publication. |

## Ajustements demandés après cette proposition

- Pas de livraison utilisateur 0.7.5-dev dédiée au stockage : intégration dans
  0.7.6-dev avec les catégories/moyens avancés. Les contrôles de migration et
  de non-régression restent automatisés ; pas de séance de test technique séparée.
- L'import de relevés bancaires est requis avant 1.0.0 : CSV en 0.8.8-dev puis
  OFX/QIF en 0.8.9-dev. Les lots suivants de 0.8 sont décalés de deux numéros.
  Voir [le parcours et les preuves historiques](import-releves-bancaires.md).
- Présence historique d'un import direct non confirmée dans les sources Palm
  examinées ; ne pas présenter cet ajout comme une parité historiquement prouvée.

## Traçabilité de la parité Palm — point du 22 décembre 2026

Référence historique vérifiée : [Ma Tirelire Palm 2.1.2 de Maxime Soulé, commit 8b462ab](https://github.com/maxatome/ma-tirelire/tree/8b462ab719827950b468a9b19e52106817e73ba8). Les preuves sont les deux audits statiques des [workflows](audit-workflows-palm-2026-11-08.md) et de [l'anticipation](audit-anticipation-palm-2026-11-10.md), ainsi que la matrice fonctionnelle du [cadrage intégrant les décisions de Frédéric](cadrage-2026-11-08.md), les décisions utilisateur et les validations des lots ci-dessous.

Le portage vise la parité fonctionnelle avec cette référence, enrichie des décisions Android de Frédéric, et non une copie de l'interface Palm. Frédéric a confirmé que ses amendements portent sur la feuille de route, pas sur le code Palm : cette version historique est donc la référence unique. L'examen documentaire ne constitue pas encore une vérification comportementale exhaustive.

| Famille du cadrage Palm | État de couverture / lot restant |
|---|---|
| Bases | Coffre unique actuel ; création, ouverture, clonage, suppression, propriétés et notes : 0.8.10. |
| Comptes | Comptes, soldes, devises, archivage et seuils présents ; numéro, notes et sélection explicite pour consolidation : 0.8.10. |
| Écritures | Saisie, modification, suppression, date de valeur, chèque, pointage présents ; marquage : 0.8.3. Heure et référence de relevé retirées de la fiche en 0.7.20 : adaptation à vérifier ; références utiles au rapprochement : 0.8.4 / imports. |
| Catégories | Arbre, types et visibilité : 0.7.6–0.7.7 ; vérification transversale 0.9. |
| Moyens de paiement | Restrictions, chéquiers, règles de date de valeur : 0.7.6, 0.7.23–0.7.25. |
| Virements | Liens, atomisation des paires, devises et dissociation : lots 0.4 et 0.7.10 ; vérification transversale 0.9. |
| Ventilation | Catégories et descriptions ventilées, somme exacte : 0.7.13 ; vérifier les interactions dans rapports et virements. |
| Devises | Taux locaux, montants d'origine, conversion, consolidation EUR : 0.7.10 ; vérifier la couverture du changement de devise de compte et de la sélection de consolidation, sans présumer la parité. |
| Chéquiers | 0.7.23–0.7.25 ; adaptation Android des limites historiques documentée à vérifier. |
| Macros | 0.8.0, saisie réutilisable, codes courts, validation automatique facultative ; voir le périmètre et les limites du lot. |
| Répétitions | 0.5–0.7.18 : fréquences, limites, anticipation, éditions ; vérifier chaque fréquence et limite historique en 0.9. Confirmation Android distincte du marquage ; depuis 0.8.3, pointer confirme aussi l’occurrence, sans déconfirmation au dépointage. |
| Rappels | 0.8.1 et correctifs : notifications génériques, navigation ciblée, opérations à traiter ; essais réels en cours. |
| Pointage | Pointage manuel et solde cible présents ; référence de relevé et parcours avancé : 0.8.4. |
| Rapprochement avancé | 0.8.4, combinaisons par solde cible et critères date/nombre ; traiter explicitement l'ancienne limite Palm de 48 candidats. |
| Recherche | 0.8.2, filtres combinés, montants, références ; évaluer explicitement ET/OU/NON-OU. |
| Actions groupées | 0.8.3, marquage indépendant, inversion, navigation, suppression et passage des marquées en pointées. |
| Soldes | Total et pointé présents ; 0.8.5 ajoute aujourd’hui, date/aujourd’hui+N, minimum quotidien, modes marqué/pointé ou marqué et consolidation des comptes choisis. Voir les adaptations et limites du lot ; propriétés permanentes en 0.8.10. |
| Statistiques | 0.8.6 : périodes, catégories/moyens, tiers, comptes, dates de valeur, intervalles, zéros et préférences ; exclure les virements internes. |
| Exports | 0.8.7 : listes et statistiques, CSV et formats locaux ; chiffrement par défaut, avertissement à chaque CSV en clair. |
| Maintenance | 0.8.11 : cohérence, purge avec agrégation/report des soldes, sauvegarde vérifiée préalable. |
| Personnalisation | 0.8.12 : écran initial, tri, champs, présentation selon le type et formats régionaux. |

Compléments Android demandés, distincts de la parité Palm : protection du coffre et reprise courte (décision du 9 décembre), sauvegardes chiffrées, import bancaire CSV puis OFX/QIF (présence historique non prouvée), widgets et rapports locaux. Les lots 0.8.8–0.8.15 les conservent. Les adaptations ou exclusions non explicitement confirmées restent ouvertes ; vérifier ligne par ligne avant 1.0.0, pas seulement le numéro du lot.

État de développement : la base intégrée `1e255d1` correspond à 0.8.1-fix2-dev. Les deux tests ASUS de rappel/pointage du 21 décembre et la CI de cette base sont passés. Le correctif supplémentaire des occurrences récurrentes pointées du 22 décembre a passé la validation locale Alerts (30 JVM, build/lint) puis les trois tests ASUS de la suite Alerts ont réussi (version 0.8.1-fix3-dev, commit 323960d). Depuis cette base, 0.8.2 a livré la recherche avancée (37 JVM, 6 ASUS), puis 0.8.3 le marquage et les actions groupées (44 JVM, 4 ASUS ciblés). Le lot 0.8.4 ajoute le rapprochement avancé (40 JVM, 4 ASUS ciblés). Le lot 0.8.5 complète les soldes prévisionnels sans doubler l’anticipation (39 JVM, 2 ASUS ciblés). Le lot 0.8.6 ajoute les statistiques et graphiques (31 JVM, 2 ASUS ciblés). Le prochain lot proposé est 0.8.7 ; les résultats détaillés restent propres à chaque lot.

## Critères de passage de la série 0.9 à 1.0.0

- **Parité** : reprendre chaque ligne de la matrice Palm et ses workflows,
  préciser les comportements encore seulement identifiés statiquement, tester
  les fonctions et consigner les adaptations ou exclusions acceptées. Un numéro
  0.9 ne vaut pas certification d'exhaustivité.
- **Comptabilité** : cohérence des montants/soldes, arrondis de devises, ventilation,
  paires de virements, séries, projections, rapports et imports. Réimportations,
  relevés chevauchants et rapprochements avec l’existant sans doublons ni
  suppression arbitraire de deux dépenses légitimes. Historique jamais modifié
  implicitement lors d'une édition de série.
- **Récupération** : restaurations réelles ASUS et Samsung A36, notamment après
  perte/invalidation des clés ; archives anciennes, mauvais mot de passe,
  altérations, stockage plein, arrêt de processus et migrations interrompues.
  Vérifier le contenu fonctionnel des sauvegardes, les réglages liés à l'appareil
  à reconfigurer et la rotation des huit archives hebdomadaires.
- **Sécurité** : revue du chiffrement/authentification, verrouillage, captures,
  aperçu, sauvegardes Android exclues, temporaires/journaux/rapports expurgés,
  notifications/widgets et dépendances. Les tests actuels ne remplacent pas cette
  revue complète. Aucun audit externe payant n'est présupposé par ce plan.
- **Ergonomie** : ASUS, Samsung, tablette et Android minimum pris en charge ;
  portrait/paysage, clavier, grand texte, accessibilité, FR/EN et formats régionaux.
  Appliquer le skill visuel Opérations pour toutes les extensions de cette vue.
- **Distribution** : préparer la clé de signature stable et sa sauvegarde,
  une procédure de mise à jour/récupération, l'APK signé, documentation utilisateur,
  licences/attributions et chaîne de build reproductible. Dépôt GitHub public
  et CI initiale préparés le 11 novembre ; compléter les contrôles de distribution
  stable. Voir [publication-github.md](publication-github.md).
  Publication stable, tags et mise sur une boutique restent sur instruction explicite.

Les tests et la sécurité accompagnent chaque lot : la série 0.9 est une validation
transversale finale, pas le début de ces travaux. Chaque lot comprend FR/EN,
migrations compatibles, sauvegardes adaptées, tests ciblés, nouveautés et essais
utilisateur. Les 115 tests unitaires et 7 tests ASUS de 0.7.4 sont un point de
départ, pas la totalité des preuves nécessaires à 1.0.0.

## Après 1.0 / hors de ce portage initial

Connexion bancaire facultative à étudier après parité (conditions de sécurité,
fournisseurs et gratuité à vérifier), version iOS sans implémentation actuelle,
et diffusion Google Play comme chantier distinct. Aucun budget, objectif, OCR,
pièce jointe ou partage n'est ajouté à la parité sans décision explicite.

## Sources et portée de l'inventaire

Basé sur `cadrage-2026-11-08.md`, `audit-workflows-palm-2026-11-08.md`, les validations
0.1 à 0.7.4 et le code courant (commit de référence `ad98724`). Les noms de lots
restent proposés ; ce document n'implémente aucune fonctionnalité et ne déclenche
ni nouvelle compilation ni installation. Le dernier message de Frédéric valide
le fonctionnement de 0.7.4 et demande l'affichage de ce qui reste jusqu'à 1.0.0.

Actualisation : regroupement de 0.7.5 dans 0.7.6 et import bancaire ajouté avant
1.0.0 à la demande de Frédéric. Application en 0.7.7-dev.

## Livraison 0.7.6-dev

Gestion des catégories et moyens dans Réglages : renommage global, remplacement avant retrait des références utilisées, parents sans cycles, type dépenses/revenus, masquage et visibilité par compte. Les écritures, brouillons et modèles de séries suivent les renommages ; montants et états restent inchangés. Le moyen dédié aux virements est renommable mais ne peut être retiré ni restreint.

Les nouvelles saisies suivent les restrictions ; les écritures historiques restent éditables avec leurs anciennes références. Les sauvegardes incluent les options (schéma 12) et les anciens schémas 1 à 11 restent lisibles. Une version antérieure ne sait pas ouvrir un coffre ou une archive contenant ces options : conserver une sauvegarde avant mise à jour pour un éventuel retour arrière.

Capacité portée à 50 000 écritures, snapshot limité à 32 Mio et archive à 40 Mio. Les listes sont déjà affichées à la demande via LazyColumn, mais la base contient encore un snapshot complet chargé en mémoire et enregistré à chaque modification. Ce plafond de capacité ne garantit pas une latence constante ; le stockage par lignes et le chargement paginé restent une optimisation à mesurer avant 1.0. Les tests volumineux sont synthétiques.

Validation locale du 11 novembre : compilation et lint sans erreur, 129 tests unitaires et 8 tests ASUS sur donnees fictives reussis. Installation 0.7.6-dev et relancement confirmes par le harnais. Validation fonctionnelle utilisateur a venir.

## Évolution ergonomique 0.7.7-dev

Maquette catégories validée et intégrée : même arbre dans la saisie et les réglages, branches repliables, recherche avec ascendance, chemin complet, création de catégories principales/filles et de moyens depuis les réglages. Les parents hors filtre restent un contexte non sélectionnable ; aucun masquage implicite des descendants. États sensibles en mémoire uniquement et effacés au verrouillage. Schéma de sauvegarde 12 inchangé. Les lots ventilation, devises et champs bancaires passent à 0.7.8, 0.7.9 et 0.7.10-dev.

Validation locale 0.7.7-dev : 134 tests unitaires et lint réussis ; 9 tests ASUS sur données fictives réussis, installation et relancement confirmés. Validation utilisateur de la nouvelle hiérarchie à venir.

## Icône 0.7.8-dev — 12 novembre 2026

Intégration des ressources fournies par Frédéric dans MaTirelire_Android_Complet.zip : variantes classiques, adaptatives et monochromes ; original conservé dans docs/design/branding. Aucun changement du coffre. Les lots ventilation, devises et champs bancaires sont désormais prévus en 0.7.9, 0.7.10 et 0.7.11-dev.

## Correctif ergonomique 0.7.9-dev

Catégories en paysage : commandes sur le côté, hauteur rendue à l’arbre et au formulaire ; repère par un point pour les catégories sans enfant. Aucun lot Devises ou Ventilation n’est livré dans ce correctif. Les numéros des lots fonctionnels restent prévisionnels et doivent être réévalués explicitement avant leur livraison.

Validation locale du correctif : compilation application et APK de tests, 134 tests unitaires et lint reussis. Installation 0.7.9-dev confirmee sur ASUS ; les 10 tests instrumentes ont reussi, dont le controle de hauteur et de defilement en paysage dans les reglages et le selecteur de saisie. Application relancee. Une premiere execution a ete interrompue par une perte ADB ; la suite complete a reussi apres reconnexion.

## Livraison 0.7.10-dev — 13 novembre 2026

Le lot Devises est implémenté : devise par compte, précision propre à chaque
devise, taux locaux et quotes par opération, conservation des montants d’origine,
virements entre devises, séries associées, dissociation de liens et consolidation
cohérente en EUR (total indisponible si un taux manque). Schéma de sauvegarde 13,
lecture conservée des anciens schémas. Les règles de récupération et les cas
utilisateur sont dans [devises-0.7.10.md](devises-0.7.10.md).

Skill portrait/paysage créé, installé et validé :
`.agents/skills/ma-tirelire-adaptive-forms/SKILL.md`, référencé par AGENTS.md.
Il conserve le portrait validé et impose des contrôles concrets de hauteur,
défilement, clavier, grands textes et états sensibles à la rotation.

Validation : compilation application et APK de tests, 148 tests unitaires,
lint et 11 tests isolés sur ASUS réussis ; installation 0.7.10-dev et relancement
confirmés. Les tests instrumentés incluent une saisie en devise et la conservation
du montant d’origine ; une sauvegarde/restauration multidevise réelle et la
revue visuelle restent à valider par Frédéric. Aucun audit externe n’est revendiqué.

Les ajouts ergonomiques ont décalé les lots précédents ; le prochain contenu
fonctionnel restant est la ventilation. Son numéro et celui des champs bancaires
seront fixés explicitement, plutôt que de présenter un numéro ancien comme une
fonctionnalité déjà livrée.

## Livraison 0.7.11-dev — comptes archivés/supprimés

Demande complémentaire de Frédéric : gestes gauche/droite sur les cartes des comptes,
avec confirmation après le geste. Archivage sans perte d’historique et suspension
des séries, désarchivage en configuration. Suppression de l’historique du compte,
contreparties dissociées conservées dans les autres comptes, sans changement de
leurs soldes ni pointages. Les statuts prévisionnels des écritures survivantes restent.
Schéma 14 pour l’archivage ; compatibilité de lecture des schémas précédents.

Le dernier compte reste non supprimable, mais archivable. Les règles et les essais
sont dans [gestion-comptes-0.7.11.md](gestion-comptes-0.7.11.md). Cette livraison ne
comprend pas la ventilation ni les champs bancaires. Validation locale : 157 tests
unitaires, lint et 12 tests ASUS réussis, installation et relancement confirmés.
Les essais utilisent des données fictives, jamais une suppression automatique
dans le coffre personnel. Validation utilisateur de la nouvelle version à venir.

## Retours utilisateur intégrés en 0.7.12-dev

Virements périodiques : conversion du modèle futur en virement externe sur le
compte actif conservé, à l’archivage ou à la suppression de l’autre. Conservation
du montant courant, de la devise, de l’activité et du curseur ; aucun changement
des écritures historiques à l’archivage. Désarchivage direct dans Comptes archivés.
Coins arrondis conservés au repos, fonds vert/rouge et icônes vectorielles.
Les séries déjà suspendues par 0.7.11 ne sont pas réactivées sans action explicite.
Voir [gestion-comptes-0.7.12.md](gestion-comptes-0.7.12.md).

**Exigence avant 1.0.0 : refondre entièrement l’organisation des Réglages.**
Le lot 0.8.12 reprend cette exigence ; préparer une maquette avant implémentation,
avec rubriques compréhensibles (comptes/référentiels, sécurité, sauvegardes,
prévisions, affichage/formats, maintenance) et vérifier portrait/paysage, clavier
et grand texte. Cette liste est une piste de conception, pas une interface validée.

État de validation 0.7.12 au 15 novembre : compilation et APK de tests, lint et 162 tests unitaires réussis. Installation et tests ASUS encore en attente de connexion ADB ; voir VALIDATION-0.7.12-dev.md.

## Livraison 0.7.13-dev — ventilation et anticipation

Ventilation facultative avec catégories hiérarchiques, descriptions et somme
exacte dans la devise du compte. Modèles périodiques, édition, recherche et
sauvegardes adaptés. Les virements internes liés restent indivisibles.

Réduction de l’anticipation : prévisions futures non confirmées/non pointées
différées hors des soldes, puis réintroduites sans doublon à l’échéance ou quand
l’horizon augmente. Les occurrences « À confirmer » sont conservées aussi.
Les écritures déjà générées restent inchangées lors des modifications du modèle.
Les catégories et le cycle de vie des comptes prennent en compte cette réserve.

Formats de coffre/sauvegarde : schéma 15 pour les ventilations, 16 pour les
prévisions différées ; anciens formats conservés en lecture. Détails et limites
des vérifications : [VALIDATION-0.7.13-dev.md](VALIDATION-0.7.13-dev.md).

## 0.7.14-dev — améliorations de saisie

Résumé des catégories ventilées dans la liste et la fiche, sans catégorie principale supplémentaire. Suggestions locales de descriptions avec reprise des références vides. Les suppressions manuelles de récurrences restent consommées par le curseur ; le réglage d’anticipation ne les annule pas. Ce lot améliore la saisie, les champs bancaires et chéquiers restent à venir.

## 0.7.15-dev — ergonomie des cartes et de la saisie

Cartes allégées, champs montant/devise et description/moyen regroupés,
catégorie suivie de la ventilation, aide de périodicité dans Informations et
suppression des anciens libellés de démonstration dans l’interface.
Le catalogue et la proposition de placement des icônes de catégories sont
préparés dans docs/design ; leur association persistée aux catégories et leur
affichage Android restent à intégrer. Placement validé le 22 novembre : avant le statut, trois pictogrammes distincts puis +N au maximum. Les champs
bancaires et chéquiers restent au prochain lot fonctionnel.

## 0.7.16-dev — icônes des catégories

64 pictogrammes intégrés, choix explicite ou héritage du parent, sauvegardes et masquage global. Affichage avant le statut, trois icônes distinctes puis +N. Les champs bancaires et chéquiers restent au prochain lot fonctionnel.

## 0.7.17-dev — prochaine date des séries

Modification au calendrier de la prochaine échéance à générer, sans changer les écritures enregistrées ou différées. Les dates suivantes suivent la même fréquence. Série arrêtée conservée arrêtée, limites conservées et reprise du calendrier lors d’une édition ultérieure du montant vérifiée.

## 0.7.18-dev — replanifier les prévisions

La prochaine échéance correspond à la première prévision future, y compris différée. Replanifier décale ces prévisions sans changer leurs montants, identifiants ou pointages. Les écritures passées, À confirmer, confirmées et pointées restent protégées ; les paires sont atomiques et les limites conservées. Validation limitée au lot NextDate.

## 0.7.19-dev — informations bancaires

Heure, date de valeur et références de chèque/relevé facultatives dans la fiche. Données par opération, sauvegardées chiffrées ; références propres aux contreparties et non propagées aux séries. Aucun changement des soldes ou des filtres de dates. Gestion automatique des chéquiers et règles de dates de valeur restent aux lots suivants.

## 0.7.20-dev — recherche et reprise de session

Recherche exacte par montants, fiche bancaire réduite à date de valeur/numéro de chèque conditionnel, reprise chiffrée du compte, filtre, recherche, menu et position après authentification. Les anciens champs heure/référence de relevé restent lisibles dans les anciennes données sans être proposés dans la fiche. Les chéquiers sont décalés en 0.7.21-dev.

## 0.7.21-dev — vendeur facultatif

Champ distinct de la description, prérempli depuis la dernière opération confirmée
de même description, dans le même compte et le même sens, comme les références.
Une valeur saisie ou effacée explicitement est respectée. Conservation dans le
coffre, les brouillons, les sauvegardes et les séries ; choix de portée habituel
pour une modification de série. Donnée structurée utilisable par les futures
statistiques par vendeur ; pas de nouveau graphique dans ce lot.
Les chéquiers passent en 0.7.22-dev et les règles de date de valeur en 0.7.23-dev.

## 0.7.22-dev — tiers et saisie compacte

Vendeur devient Tiers (dépenses et recettes), avec suggestions indépendantes des
autres champs. Pas de tiers sur les nouveaux virements internes. Suppression des
anciennes valeurs autorisée le 6 décembre 2026 uniquement après sauvegarde
chiffrée vérifiée ; sans sauvegarde, elles restent masquées. Recherche par début
de montant et pointage combinés au texte et à la période. Formulaire compact et
explications dans Informations. Chéquiers décalés en 0.7.23-dev, dates de valeur
en 0.7.24-dev. Les statistiques utiliseront le tiers comme dimension en 0.8.6-dev.

## 0.7.23-dev — chéquiers et reprise de l’authentification

Chéquiers par compte, plage et zéros initiaux, chéquier actif, prochain numéro
proposé, réservation seulement lors de l’enregistrement et épuisement. Les
numéros réservés ne sont jamais libérés par suppression. Numéros des chèques
reçus distincts des chéquiers personnels ; prévisions sans numéro automatique.
Conservation chiffrée et sauvegarde versionnée (format 20 lorsqu’un chéquier existe).
Le message d’une authentification annulée est effacé au nouvel essai ; un retour
d’un ancien prompt ne peut pas modifier la tentative courante.
La prochaine évolution fonctionnelle reste la 0.7.24-dev : règles de date de valeur.

## 0.7.24-dev — dates de valeur et reprise rapide

Règles locales par moyen de paiement et sens, délai calendaire ou ouvré, jours
hebdomadaires et dates exclues personnalisables. Proposition explicite seulement
sur date de valeur vide ; aucune réécriture de l’historique ni des dates manuelles.
Calendrier partagé dans le coffre, aucune règle bancaire prédéfinie.

Reprise sans nouvelle authentification avant 30 s d’absence, en conservant la
session en mémoire et l’interface masquée. Écran éteint ou délai expiré ferme le
coffre ; contrôle de l’horloge monotone avant tout réaffichage. Prochain lot :
0.8.0-dev, modèles de saisie et macros.

## 0.7.25-dev — correctif du moyen Chèque

Créer un chéquier ajoute le moyen Chèque si nécessaire, ou réutilise une variante
existante reconnue et la rend disponible pour les dépenses du compte choisi.
Le chéquier et son moyen sont validés et enregistrés ensemble. Les coffres issus
des versions précédentes avec un chéquier mais aucun moyen Chèque sont réparés
à l’ouverture, sans changer l’historique ni les curseurs. Le nom du chéquier reste
un choix distinct dans Informations bancaires, après sélection du moyen Chèque.
Le prochain lot fonctionnel reste 0.8.0-dev, modèles de saisie et macros.

## 0.8.0-dev — modèles de saisie et macros

Modèles locaux chiffrés, champs partiels et ventilation, compte/sens/devise,
virements, tiers, codes courts et validation automatique facultative. Réutilisation
à la date du jour, sans série ni pointage recopiés. Remplacement et suppression
confirmés, références et cycle de vie des comptes intégrés. Schéma 22 si catalogue
non vide ; anciens schémas conservés en lecture. Validation ciblée : 54 tests JVM,
lint sans erreur, un scénario ASUS en paysage réussi et relancement confirmé.
Voir [le périmètre, les adaptations et les limites](modeles-macros-0.8.0.md).
Le prochain lot proposé est 0.8.1-dev : rappels et alertes.

## 0.8.1-dev — rappels et alertes

Rappels configurables d’opérations futures et d’échéances des séries actives,
anticipation et heure locale, seuil dans la devise de chaque compte actif.
Réglages chiffrés et sauvegardés (schéma 23). Le receiver Android ne déchiffre
rien : messages génériques et ouverture par la protection habituelle.
Préparation des 30 prochains jours au déverrouillage et après modification,
notifications regroupées par jour. Après redémarrage/arrêt forcé, ouvrir le coffre
pour reprogrammer les rappels. Validation et limites :
[rappels-alertes-0.8.1.md](rappels-alertes-0.8.1.md).
Le lot suivant est décrit dans [recherche-avancee-0.8.2.md](recherche-avancee-0.8.2.md).

## 0.8.2-dev — recherche avancée

Éditeur sécurisé de critères depuis la ligne Recherche ou Filtre ; résultats dans
la liste Opérations. Dates inclusives, montants signés, catégories ventilées et
sous-catégories facultatives, moyens, références exactes et états de série.
ET/OU/NON-OU ne contournent ni le compte, ni la période, ni le pointage.
Critères appliqués repris via la navigation chiffrée, brouillon seulement en mémoire.
Périmètre, adaptations Palm et résultats : [recherche-avancee-0.8.2.md](recherche-avancee-0.8.2.md).
Le prochain lot proposé est 0.8.3-dev : marquage et actions groupées.
