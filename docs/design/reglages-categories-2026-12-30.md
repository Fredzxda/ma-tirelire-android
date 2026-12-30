# Catégories des Réglages — proposition du 30 décembre 2026

**Statut : huit maquettes validées par Frédéric dans cet échange, implémentation autorisée.** Intégrées dans 0.8.8-fix1-dev ; voir [le bilan d’implémentation et de validation](../VALIDATION-0.8.8-fix1-dev.md).
[Ouvrir les huit maquettes interactives](reglages-categories-2026-12-30.html).
Données et états fictifs ; aucun accès au coffre, au réseau ou au stockage navigateur.

## Principe commun

Conserver la page d’accueil des catégories validée. Chaque catégorie devient une
page dédiée : retour et Informations en en-tête, valeurs visibles, groupes à
contour fin et fond ivoire. Les changements simples (interrupteur, ordre, choix
court) se font dans la page. Les catalogues et formulaires structurés s’ouvrent
dans une sous-page de la même navigation, avec retour et Informations, au lieu
d’une fenêtre de gestion superposée. Une flèche identifie ces destinations.

Les calendriers et sélecteurs Android, les erreurs, les confirmations nécessaires
et les avertissements avant restauration restent des dialogues. Les explications
générales passent par Informations ; une valeur courante n’est jamais cachée
dans l’aide. La navigation inférieure reste identique aux autres vues.

## Les huit pages

| Catégorie | Présentation proposée |
|---|---|
| Référentiels | Quatre lignes de navigation cohérentes : Catégories, Moyens, Devises/taux, Chéquiers. Chaque gestion devient une sous-page, pas une fenêtre sur la catégorie. |
| Prévisions et rappels | Anticipation et options simples des rappels directement visibles. Séries et seuils par compte dans des sous-pages ; disponibilité Android visible. |
| Dates de valeur | Moyen, sens, activation et délai directement dans la page. Calendrier partagé et dates exclues dans des sous-pages. |
| Affichage | Ordre d’origine, plus récentes, plus anciennes et interrupteur des icônes directement accessibles. |
| Sécurité | État de la protection et règle de reprise visibles ; Verrouiller maintenant comme action. Aucun changement de code/protection ajouté : ces parcours restent au lot 0.8.14. |
| Sauvegardes | Dossier, configuration du mot de passe, dernière sauvegarde et action Sauvegarder. Configuration/restauration dans des sous-pages ; sélecteurs de documents Android conservés. |
| Maintenance | Nombre de dates à vérifier et préparation de la normalisation. Sauvegarde vérifiée et aperçu conservés ; aucune nouvelle purge. |
| À propos | Version visible, notes et licences dans des sous-pages dédiées au texte long. |

Les valeurs illustrées (30 jours, 09:00, délai de deux jours, etc.) sont des
exemples, pas des valeurs par défaut proposées. Le mot de passe n’est pas montré.

## Adaptation et périmètre

Le prototype fournit une vue de l’ensemble, un accès isolé à chaque page, un mode
paysage avec navigation latérale et un bouton de texte agrandi. Corps défilant
indépendamment du titre ; lignes extensibles, cibles principales de 48 px CSS.
L’implémentation Compose devra réutiliser AppTheme, AppScreenHeader,
AppControlShape et les contrôles partagés, avec cibles de 48 dp Android.
L’HTML est une maquette, pas une preuve de mesure sur appareil.

Pour Catégories : conserver l’arbre au-dessus des propriétés sur téléphone,
deux panneaux indépendants en grande largeur, et le comportement de la flèche
séparé du nom. Pour les formulaires : clavier, portrait/paysage et grand texte
restent à vérifier au moment de l’implémentation.

## Validation demandée

Frédéric a validé les huit maquettes et autorisé leur implémentation. Le principe
« changement simple sur place ; gestion structurée dans une sous-page » est retenu.
Cette validation n’ajoute pas de nouvelles fonctionnalités au périmètre.

## Vérification de cette proposition

Contrôle de cohérence avec SettingsScreen, SettingsOverview, VaultSettings,
AlertsDialog, ValueDateSettingsDialog et AnticipationSettings. Maquette autonome
sans dépendance externe ; seulement les deux fichiers de conception ajoutés.
Contrôle structurel réussi : huit pages et huit liens internes valides, aucune
ressource externe ni stockage navigateur. Les styles et interactions radio ciblent
button.radio ; les lignes conservent leur largeur et leur disposition.

Les huit aperçus Compose portrait ont été rendus et présentés dans le chat.
Le moteur d’aperçu gardant une ancienne signature compilée, seul l’en-tête
modifié a été repris à l’identique dans le prototype en mémoire ; thème,
navigation et boutons utilisent les composants existants. Aucun fichier
applicatif n’a été modifié pour ces propositions. Le HTML permet également
d’examiner paysage et texte agrandi ; ces variantes ne constituent pas une
validation Android sur appareil. Les tests de la version 0.8.8 concernent les
corrections et l’import, pas une implémentation de ces pages Réglages.
