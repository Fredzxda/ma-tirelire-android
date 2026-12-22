# Recherche avancée — 0.8.2-dev

Base : `dev/android-port`, commit `de3687f`. Périmètre du lot 0.8.2 de
[la feuille de route](feuille-de-route-vers-1.0.0.md), famille Recherche de
[la matrice Palm du cadrage](cadrage-2026-11-08.md#matrice-initiale-de-parité).
Cette matrice identifie dates, catégories, moyens, texte, montants, chèques,
relevés et ET/OU/NON-OU ; les choix ci-dessous précisent leur adaptation Android.
Aucun essai dynamique Palm ni équivalence exhaustive de ses écrans n’est revendiqué.

## Parcours et règles

Dans Opérations, Recherche conserve son champ intégré, le filtre de pointage et
Effacer. « Critères avancés » ouvre un éditeur sécurisé ; les résultats restent
dans la liste. « Dates personnalisées » est aussi accessible depuis Filtre.
Une seule ligne contextuelle, défilante horizontalement, reste ouverte à la fois.
L’indice Active reste visible quand des critères sont appliqués et le panneau fermé.

- Compte sélectionné, période et pointage sont toujours des contraintes communes.
- ET : tous les critères actifs ; OU : au moins un ; NON-OU : aucun. Un jeu vide
  ne filtre rien, y compris en NON-OU. Les dates et le pointage ne deviennent pas
  des alternatives en mode OU. Le texte intégré constitue un critère dont les
  mots et préfixes de montant continuent à se combiner comme auparavant.
- Dates d’opération personnalisées : bornes inclusives, calendriers natifs,
  début inférieur ou égal à la fin. Les dates illisibles sont exclues de cette
  période mais restent accessibles dans À vérifier. Pas de filtre sur date de valeur.
- Montant signé dans la devise du compte : égal, minimum, maximum ou intervalle
  inclusif ; comparaison décimale, sans arrondi ni conversion du montant original.
  Le champ intégré conserve sa recherche de préfixe et de montant original.
- Catégorie exacte, avec sous-catégories facultatives. Une ligne de ventilation
  correspondante suffit ; la catégorie historique masquée n’est pas recherchée.
  Les virements internes n’acquièrent pas de catégorie budgétaire.
- Moyen exact ; références chèque/relevé exactes, zéros initiaux conservés.
  Il s’agit du champ existant de chaque écriture, pas d’une nouvelle gestion des relevés.
- Hors série, récurrente, prévision, à confirmer ou confirmée. Ces états ne
  modifient pas le pointage ; une écriture pointée peut rester non confirmée.
- Appliquer valide tous les champs avant de remplacer les critères ; une erreur
  garde l’éditeur ouvert sans application partielle. Annuler laisse les critères
  précédents. Réinitialiser nécessite Appliquer ; une période personnalisée retirée
  devient Tout l’historique. Effacer le texte conserve les critères avancés.

Aucun filtre ne modifie les soldes globaux, les écritures, l’ordre choisi ou les séries.
La recherche reste limitée au compte sélectionné ; pas de recherche multicomptes.
Marquage et actions groupées restent le lot 0.8.3.

## État sensible et adaptation

Critères appliqués et période sont dans le ViewModel, puis dans la navigation
du coffre chiffré lors du verrouillage. Le format de navigation version 1 accepte
les nouveaux champs facultatifs et reste compatible avec les anciens états.
Le format de sauvegarde comptable ne change pas. Données malformées rejetées avant
application partielle ; buffers temporaires effacés comme auparavant.

L’éditeur en cours reste uniquement en mémoire et est effacé au verrouillage.
Aucune valeur financière n’entre dans Bundle ou rememberSaveable. Le dialogue,
les sélecteurs et les calendriers sont protégés par FLAG_SECURE. Les formulaires
défilent, y compris clavier ouvert et grands textes ; les sélecteurs ont une
zone de résultats distincte. En paysage, les recherches de catégorie et de moyen
ainsi que leurs commandes occupent un rail défilant ; les listes gardent toute
la hauteur disponible au-dessus du clavier. Les dialogues consomment les marges
du clavier une seule fois. Chaque modification de champ s’applique au brouillon
courant pour préserver les choix plus récents, y compris lors des callbacks IME.

## Validation ciblée

Suite `AdvancedSearch` du harnais : domaine, recherche existante, dates, tri et
reprise chiffrée en JVM ; deux scénarios synthétiques portrait/paysage avec
calendriers, références parmi plus de 40 choix, clavier et texte à 160 %, plus
les trois régressions existantes du menu Opérations et le test du sélecteur
Catégories partagé, modifié pour conserver sa hauteur en paysage. Pas de Full.

Commandes : `tools/play.ps1 -Phase Validate -Suite AdvancedSearch`, puis
`tools/play.ps1 -Phase Device -Suite AdvancedSearch` avec les mêmes APK.
Le coffre personnel reste hors des essais.
La CI et les variantes non exercées ne sont pas assimilées à une validation réelle.

Retour arrière : Réinitialiser puis Appliquer retire les critères et les dates
personnalisées sans modifier les écritures. En cas de retour au code précédent,
les champs de navigation facultatifs sont ignorés (une période RANGE inconnue
fait abandonner la restauration de navigation, sans empêcher l’ouverture du coffre).

## Résultat de livraison — 22 décembre 2026

- Dernière validation locale : compilation et lint réussis, 37 tests JVM sans
  échec (0,492 s cumulée dans les rapports ; 62 s pour Gradle). 18 plans ciblés
  du harnais vérifiés, sans exécuter Full.
- Version 0.8.2-dev (code 62) installée et vérifiée sur l’ASUS. Six tests appareil
  réussis en 14 s ; application relancée par le harnais.
- Le passage avec fermeture manuelle du clavier n’est pas retenu comme preuve
  d’autonomie. La validation finale exige le clavier visible lors des choix de
  catégorie, du moyen et d’Appliquer, avec texte 160 % et plus de 40 références.
  Le moyen est vérifié immédiatement après sélection et après la saisie suivante.
- Portrait, calendriers, annulation et réinitialisation, conservation de la
  comptabilité et interactions du menu sont couverts sur données synthétiques.
  La rotation réelle en cours de recherche et le parcours dans le coffre
  personnel ne sont pas vérifiés visuellement. La reprise chiffrée est testée en JVM.
- Le contrôleur des plans charge désormais les modules PowerShell natifs,
  comme les autres points d’entrée du harnais. Aucune dépendance Gradle modifiée.
  CI non exécutée ici ; aucun push, fusion ou publication stable.
