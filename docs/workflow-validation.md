# Tests ciblés — règle corrigée le 24 novembre 2026

La règle précédente « une suite complète à chaque livraison » est supprimée.
Le harnais exige maintenant un choix explicite ; une omission échoue avant
toute connexion ADB. Les commandes -PlanOnly permettent de relire le périmètre.

| Changement | Suite | Tests sur téléphone |
|---|---|---|
| Rappels de pointage | ReminderClearing | Vérification ASUS séparée : lot lié à la notification et dépointage manuel dans la fiche. JVM : lot mixte, lot entièrement pointé et pointage après envoi, avec invariance des autres alertes. |
| Rappels et alertes | Alerts | 2 scénarios synthétiques : réglages/confidentialité et liste liée à la notification ; domaine, liens persistés et codec en JVM |
| Recherche et champs de mémorisation des modèles | TemplateInput | 1 scénario existant étendu, tests JVM EntryTemplatesTest uniquement |
| Modèles de saisie et macros | Templates | 1 scénario de création, recherche, réutilisation et paysage |
| Dates de valeur et reprise de session | ValueDates | 2 tests de composants synthétiques ; délai en tests JVM |
| Moyen Chèque et lien aux chéquiers | ChequePayment | 1 test du sélecteur de paiement puis du numéro |
| Chéquiers et nouvelle tentative Android | Chequebooks | 2 tests de chéquiers ; authentification réelle par Frédéric |
| Tiers, formulaire compact, pointage et nettoyage après sauvegarde | Parties | 2 tests de composants ciblés |
| Vendeur, suggestions et compatibilité sauvegarde | Merchant | 1 test de formulaire portrait/paysage |
| Recherche, fiche et reprise de navigation | Usability | 2 tests de composants ciblés |
| Informations bancaires | BankFields | 1 test des champs et calendriers |
| Date suivante des séries | NextDate | 1 test du calendrier |
| Icônes des catégories | Icons | 3 tests des icônes |
| Agencement de saisie | Forms | 5 tests de formulaire |
| Recherche/menus des opérations | Operations | 3 méthodes ciblées |
| Corrections visuelles et saisie 0.8.7-fix1 | Visual087 | Cartes/contrôles compacts et clics distincts, statistiques portrait/paysage grand texte et camembert Net, création/modification, moyen long, compte cible et icône des modèles ; formulaires avec clavier. JVM : net, préférences, dernier moyen, saisie, suggestions et macros. |
| Huit pages Réglages 0.8.8-fix1 | SettingsPages | Navigation et Informations des huit catégories, création et retour au catalogue, arbre/propriétés sur 40 catégories, règles/calendrier et seuils, configuration de sauvegarde et demande d’export conservée après masquage ; portrait, paysage, clavier et texte agrandi. Régressions catégories, chéquiers et confirmation du clair. JVM : navigation en mémoire, références, chéquiers, règles de dates, alertes, codec et checkpoint. |
| Import bancaire CSV 0.8.8 et corrections graphiques | Imports | Import synthétique portrait/paysage grand texte, paramètres/période/décisions, réimportation et annulation ; saisie en création/modification, clavier, aide du titre et axe commun des barres. JVM : analyse CSV, rapprochement, profils/références et sauvegardes, modèle de saisie, virements et statistiques. |
| Exports 0.8.7 et cartes compactes | Exports | 6 parcours synthétiques : chiffrement par défaut, confirmation du clair à chaque export, annulation, paysage/grand texte/clavier, sélection filtrée, rapport sans virements et déchiffrement ; 3 régressions menus/pointage. JVM : CSV régional/échappement/précision, archive chiffrée, statistiques, recherche, tri et période. |
| Recherche avancée | AdvancedSearch | 2 scénarios portrait/paysage (dates, critères, grands textes, clavier visible), 3 régressions du menu et le sélecteur Catégories partagé ; JVM : critères, recherche, période, tri et reprise chiffrée |
| Marquage et corrections 0.8.3 | BatchActions | 4 parcours : actions/icônes/pointage, suggestions portrait, suggestions paysage et Informations ; JVM : marquage, pointage, codec, séries, rapprochement, virements, liens |
| Rapprochement avancé et interface 0.8.4 | Reconciliation | 4 parcours : rapprochement/en-tête portrait et paysage, suggestions extensibles portrait et paysage ; JVM : combinaisons bornées, sélection, références, pointage, codec et suggestions |
| Soldes prévisionnels 0.8.5 | ForecastBalances | 2 parcours synthétiques : portrait et paysage avec grand texte, comptes, jours, états, clavier, résultats et fermeture du coffre ; JVM : calculs, anticipation, échéances et devises |
| Statistiques et graphiques 0.8.6 | Statistics | 2 parcours synthétiques : portrait et paysage avec grand texte, 40 comptes/tiers, paramètres, dernier résultat, mémorisation et fermeture ; JVM : agrégats, ventilations, devises, dates, exclusions des rapports et codec des préférences. Écran à sélecteurs sans saisie au clavier. |
| Harmonisation visuelle 0.8.6-fix1 | VisualRefresh | Statistiques (arbre, tris, graphiques), Comptes/projection et Réglages en portrait/paysage grand texte ; suggestions clavier ouvert, menus Opérations et formulaires existants ciblés. JVM : calculs, préférences, projection, navigation, codec, références et anticipation. |
| Fidélité des vues aux maquettes 0.8.6-fix2/fix3 | VisualFidelity | En-tête/cartes/menus Opérations, statistiques et légende indépendante, suggestions, formulaire/clavier ; reprise du contrôle paysage des barres Android. Captures PNG sur données fictives uniquement pour comparaison manuelle. JVM : statistiques, suggestions, tri, recherche et périodes. |
| Fenêtre des suggestions de saisie | Suggestions | 2 parcours existants ciblés : largeur fixe, alignement initial, défilement aller/retour, dernier choix et clavier en portrait/paysage ; JVM : suggestions Description/Tiers |
| Stockage et clés Android | Storage | 3 tests SQLCipher/Keystore |
| Documentation seule | Aucun lancement | Aucun |
| Livraison sans tests supplémentaires (hors documentation seule) | None | Aucun ; build/lint puis installation si demandée |
| Régression transversale identifiée | Full | Suite complète, justification écrite |

Les tests unitaires sont également filtrés par lot. Adapter ces sélections aux
fichiers réellement touchés ; ne pas utiliser un lot voisin par commodité.
Un nouvel écran ou comportement reçoit sa suite ciblée. Un échec ne déclenche
pas automatiquement Full : diagnostiquer puis rejouer seulement ce qui change.

Exemples :

```powershell
powershell -NoProfile -File tools/play.ps1 -Suite NextDate -PlanOnly
powershell -NoProfile -File tools/play.ps1 -Suite NextDate -Phase Validate
powershell -NoProfile -File tools/play.ps1 -Suite NextDate -Phase Device
powershell -NoProfile -File tools/play.ps1 -Suite None
```

Une modification de format doit couvrir migrations et sauvegardes concernées,
mais ne justifie pas à elle seule de rejouer tous les écrans. Full exige aussi `-FullReason "justification concrète"`. Toute extension
du périmètre est annoncée avec sa raison. Lint et compilation restent locaux.
Les journaux restent sur disque ; bilan et erreurs utiles seulement en chat.
Limiter la délégation, transmettre un contexte minimal et conserver un état
de reprise court. Aucun pourcentage de réduction du quota n’est garanti : le
temps de calcul local et l’usage du modèle sont des coûts distincts.

## Corrections locales — précision du 10 décembre 2026

- Partir du cas signalé et du code réellement appelé ; vérifier les signatures
  et setters avant modification. Ne pas élargir automatiquement le correctif
  à des fonctionnalités ou cas annexes.
- Ajouter la régression qui reproduit le manque ; réutiliser les tests voisins
  existants. Un scénario appareil suffit si lui seul est affecté. Tout élargissement
  doit répondre à un risque concret du changement, expliqué avant son exécution.
- Garder préparation, scripts et compte rendu proportionnés : un correctif local
  ne justifie pas un nouveau protocole détaillé. Une courte note de validation suffit.
- Mesurer séparément le temps de compilation/lint et celui des tests. La réduction
  des tokens passe aussi par moins d’exploration, de code annexe et de relances,
  même lorsque les tests eux-mêmes ne prennent que quelques secondes.

## Reprendre une livraison sans recompiler

- `Validate` ne parle pas à ADB. Il valide le lot choisi et garde une empreinte
  des sources, du plan et des APK sous `.gradle/`.
- `Device` refuse de livrer si le lot, les sources ou les APK ont changé. Si
  l'ASUS est absent ou verrouillé, reconnecter ou déverrouiller puis reprendre
  avec cette même phase, sans relancer Gradle. `All` vérifie le téléphone
  avant de lancer le build et de nouveau juste avant l'installation.
- Les chemins utiles en cas d'échec sont `.gradle/ma-tirelire-build.log` et
  `.gradle/ma-tirelire-device.log`. Ne communiquer que les erreurs utiles.
- Avant un commit de livraison : `python tools/check-staged.py`, qui lit
  uniquement l'index Git et n'imprime jamais de valeur détectée. Aucune
  dépendance au dépôt HA. Examiner aussi les changements indexés.


## Java et attente pendant la validation

Sous Windows, le harnais exige un JDK avec `java.exe`, `javac.exe` et
`jlink.exe` avant de lancer Gradle. Il préfère le JDK d’Android Studio à
`JAVA_HOME` ; pour une installation non standard, définir
`MA_TIRELIRE_JDK_HOME` dans le terminal vers le dossier du JDK. Un chemin
explicite incomplet échoue immédiatement. Le JDK choisi est passé au lanceur
et à Gradle sans modifier la configuration Windows, VS Code ou Gradle.

Le contrôle dans le daemon Gradle vérifie également le JDK effectivement
utilisé et la présence de jlink avant la configuration du projet. Les critères
locaux de daemon peuvent primer sur org.gradle.java.home : en cas de divergence,
corriger uniquement la configuration Gradle du projet dans Android Studio.
Le harnais charge les modules PowerShell natifs depuis son propre PSHOME,
même si le terminal de l'IDE a transmis un PSModulePath d'une autre version ;
aucune modification des variables Windows persistantes.

Lancer `Validate` une fois. Si la commande rend une session en cours, attendre
cette même session par blocs de 90 secondes quand possible. Ne pas ouvrir le
journal pendant qu’elle tourne, sauf blocage concret. Le harnais donne le JDK
retenu, la durée de Gradle et son résultat ; en cas d’échec, lire les dernières
lignes utiles du journal, pas le fichier entier. Ne pas relancer un build
réussi : la phase `Device` réutilise le reçu et les APK.


## Reconnexion ADB sans fil

Avant installation et tests appareil, le harnais conserve une connexion ASUS
déjà valide. Si elle manque, il attend brièvement les annonces mDNS et ne
tente une reconnexion qu'au service TLS de l'identité physique configurée,
avec son adresse et son port actuels. Aucun nouvel appairage, redémarrage du
serveur, changement des réglages Android ni recherche d'un autre appareil.
Plusieurs annonces correspondantes ou plusieurs connexions sont refusées ;
l'identité physique et l'état ADB sont revérifiés après la connexion.
En cas d'échec, vérifier le débogage sans fil et l'appairage existant.
Validate et PlanOnly n'utilisent toujours pas ADB.

## Précisions d'exécution transférées depuis AGENTS.md

- `tools/build.ps1` reste le point d'entrée de compilation sans appareil et de la CI.
- Seuls Storage ou Full exécutent les tests SQLCipher/Keystore. None installe et lance sans tests appareil.
- Choisir Operations uniquement si cette vue est affectée. Les tests emploient des données synthétiques, jamais le coffre personnel.
- Les tests d'interface exigent Android déverrouillé ; seule l'activité fictive garde l'écran allumé. Ne pas modifier les réglages de veille ni de verrouillage.
- Tester la reprise de session avec une horloge simulée, sans multiplier les délais réels.
- Pour chaque nouvelle version, conserver l'affichage des notes FR/EN après déverrouillage et leur accès dans les réglages.
- Pour Git et les anciennes branches locales, appliquer [publication-github.md](publication-github.md).
- Réutiliser les résultats des tâches Gradle inchangées ; ne pas relancer après documentation seule. En cas d'échec, lire une seule fois les dernières lignes pertinentes avant de décider d'une correction ; éviter la consultation parallèle du journal et prendre l'attente maximale offerte par l'outil.
