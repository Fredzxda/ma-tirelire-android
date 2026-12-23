# Marquage et actions groupées — 0.8.3-dev

Base livrée 0.8.2-dev, b518639, descendante de dev/android-port.
Lot 0.8.3 de la feuille de route et famille Actions groupées du cadrage Palm
du 8 novembre : marquer/démarquer, inversion, navigation, suppression et passage
des marques au pointage. Adaptation Android : actions limitées aux marques
visibles du compte, de la période et de la recherche ; aperçu explicite des
contreparties incluses. Aucun essai dynamique Palm ni parité exhaustive revendiqué.

## Comportements

Fonctions donne accès au mode Marquage, aux commandes Marquer visibles,
Inverser visibles, Démarquer visibles et au filtre Marquées seulement.
Les cartes ont alors un contrôle de marquage distinct de la case Pointée ;
une étoile indique une marque quand le mode est fermé. Marquage et montants,
pointage ou confirmation sont indépendants. Les marques sont sauvegardées dans
le coffre ; mode d’édition, filtre et aperçu ne sont gardés qu’en mémoire.

Précédente/Suivante parcourt les marques visibles avec retour au début/à la fin.
Pointer ou Supprimer prépare une liste exacte d’écritures, puis exige confirmation.
Un virement lié est marqué, inversé, pointé en lot ou supprimé avec sa contrepartie,
même hors du compte affiché ; l’aperçu indique les comptes concernés. Les marques
hors du périmètre visible restent intactes. Les comptes archivés, brouillons et
rapprochements en cours empêchent une action groupée incompatible. Une modification
des cibles depuis l’aperçu invalide la confirmation, sans application partielle.
Chaque action persistée applique un seul état cohérent du coffre.

Le format passe au schéma 24 seulement lorsqu’une marque existe. Les anciens
schémas restent lisibles et sans marques. Le marquage ne devient jamais un champ
du modèle récurrent et n’est pas propagé aux occurrences futures. Une prévision
déplacée vers les prévisions différées conserve sa marque et la retrouve à sa
réapparition ; aucune régénération en double.

## Nouvelle règle de pointage — décision du 23 décembre 2026

Pointer une occurrence récurrente confirme aussi son montant enregistré,
sans modifier ce montant, le modèle futur ni les autres occurrences.
La confirmation d’une paire est atomique ; ses pointages bancaires restent
propres à chaque compte pour le pointage manuel et le rapprochement. L’action
groupée sur une paire pointe les deux écritures explicitement affichées.

Dépointer ne retire pas la confirmation. Confirmer seul ne pointe jamais ;
hors pointage, Prévision → À confirmer → Confirmée conserve ses deux actions.
Les anciens états Pointée/non confirmée sont normalisés à la lecture/reprise
en conservant les montants, dates et autres occurrences. Le curseur de
confirmation est avancé sans changer le calendrier de génération.

## Corrections d’interface

Les suggestions Description et Tiers sont une ligne défilante du formulaire,
sans popup qui puisse couvrir le clavier ou les champs suivants. La saisie
continue et la sélection restent possibles avec le clavier ouvert.

Recherche affiche, juste après le champ, les icônes Critères avancés et Effacer,
puis le filtre de pointage ; descriptions accessibles FR/EN et cibles 48 dp.
Les explications générales des Réglages passent par les boutons Informations :
les valeurs actuelles, erreurs et confirmations nécessaires restent visibles.
Les skills projet enregistrent ces règles.

## Validation ciblée et retour arrière

Lot BatchActions : domaine du marquage et du pointage, schémas anciens/nouveau,
confirmation, rapprochement, virements et liens de rappel en JVM. Quatre parcours
ASUS seulement : actions groupées/icônes/pointage, suggestions portrait,
suggestions paysage et informations sur demande. Activité vierge et données
synthétiques ; aucun test sur le coffre personnel. Ni Full ni SQLCipher/Keystore.

Validation du 23 décembre 2026 : lot BatchActions réussi, compilation des deux
APK et lint, 44 tests JVM réussis. Les quatre tests ASUS ont réussi ; version
0.8.3-dev (code 63) installée, vérifiée et relancée par le harnais. Les deux
orientations gardent le clavier visible lors de la sélection des suggestions et
permettent de poursuivre la saisie. Le test paysage fait défiler le formulaire
jusqu’à la rangée avant de parcourir les suggestions horizontalement.

Le contrôle statique du harnais valide ses 19 plans. Full n’a pas été exécuté.
La CI, le comportement sur données personnelles et les variantes non exercées
ne sont pas assimilés à cette validation locale et synthétique.

Avant retour à une ancienne application, conserver une sauvegarde chiffrée lisible
par cette version. Démarquer toutes les écritures, y compris les prévisions
différées en les matérialisant avec un horizon adapté, puis produire une nouvelle
sauvegarde retire le besoin du schéma 24 si aucune marque ne reste.
Un dépointage n’annule pas une confirmation ; ne pas prétendre restaurer
l’état métier antérieur sans archive préalable. Pas de désinstallation automatique.
