# Réglages — 0.8.8-fix1-dev

Implémentation des huit [maquettes validées](design/reglages-categories-2026-12-30.md),
autorisée explicitement par Frédéric après la livraison 0.8.8.
Validation achevée le 31 décembre 2026. Branche dev/android-port.
Version 0.8.8-fix1-dev, code 74.

## Changements

Les huit catégories ont le même en-tête avec retour et Informations, les mêmes
panneaux et des lignes extensibles. Les contrôles simples restent dans la page.
Catégories, Moyens, Devises, Chéquiers, Séries, Seuils, Calendrier, Exclusions,
configuration de sauvegarde, restauration, lecture d’export, notes et licences
s’ouvrent dans des sous-pages, sans fenêtre de gestion superposée.

L’arbre et les propriétés défilent indépendamment ; la création revient au
catalogue en sélectionnant la référence créée. Les calendriers, sélecteurs
Android et confirmations conservent leur rôle. Les textes explicatifs généraux
passent par Informations ; valeurs courantes, erreurs et avertissements
nécessaires restent visibles.

Les valeurs fictives des maquettes ne deviennent pas des valeurs par défaut.
Les libellés existants sont conservés lorsqu’ils précisent le fonctionnement réel.
Aucune gestion nouvelle des codes, purge ou préférence du lot 0.8.12 n’est ajoutée.
Les formats du coffre et des sauvegardes restent ceux de 0.8.8.

La navigation et les brouillons de référence restent dans le ViewModel
authentifié ; le verrouillage les efface. Les secrets des formulaires ne sont
pas sauvegardés dans un Bundle et sont effacés à la sortie en arrière-plan.
La demande de fichier d’export est remise au host permanent, hors de la zone
masquée par le coffre : elle survit à la disparition de la page lors du sélecteur
Android. Sortie explicite de la sous-page et verrouillage annulent cette demande.

## Validation locale et ASUS

Lot SettingsPages choisi explicitement. Compilation application et APK de tests,
lint et **53 tests JVM réussis**, aucun échec ni test ignoré. Dernière validation
locale : 107 secondes. Métadonnées APK vérifiées : versionName 0.8.8-fix1-dev,
versionCode 74. Contrôle du harnais : 29 plans ciblés, refus d’une suite omise,
couverture Full et reprise sur empreintes des APK/sources.

**13 tests ASUS réussis** au dernier passage, sur données synthétiques :
navigation/Informations des huit catégories, création et retour au catalogue,
40 catégories avec arbre et propriétés indépendants, dates de valeur et calendrier,
seuils/Affichage, configuration de sauvegarde, conservation d’une demande d’export
après disparition de sa page, régressions catégories, chéquiers et confirmation
du CSV en clair. Portrait, paysage, clavier et texte agrandi couverts selon les
scénarios. Installation de la version vérifiée et application relancée.

Le premier passage a détecté un blocage de mesure dans l’ancien dialogue
Chéquiers en paysage avec clavier. La disposition dépendait de la hauteur
réduite par l’IME et pouvait recréer les champs pendant la saisie.
Le choix de disposition est maintenant stable selon l’orientation ; le
conteneur devenu inutile est remplacé par Box. Le lot complet ciblé a ensuite
réussi. Le processus de test bloqué a été arrêté, sans redémarrage de l’appareil.

Deux aperçus du contenu réel (Référentiels et Prévisions/rappels), sous AppTheme
et sur données fictives, ont été rendus et comparés à la proposition. Ils
confirment palette, panneaux, séparateurs et contrôles ; ce ne sont pas des
captures exhaustives des huit écrans sur téléphone.

## Portée et limites

Le test des huit catégories vérifie la navigation et les en-têtes avec un corps
synthétique. Les tests de références, règles de date, seuils et formulaires
montent les composants réels séparément, sans ouvrir de coffre personnel.
Le test d’export simule le masquage de page et vérifie que le retour d’un
fournisseur refusé atteint encore la validation ; aucun fichier personnel lu.

Les opérations réelles de sauvegarde/restauration, l’authentification et le
sélecteur de documents Android ne constituent pas un parcours bout en bout
automatisé dans ce lot. Les formulaires réutilisent leurs contrôles existants.
Une revue visuelle utilisateur des huit pages et un essai du fournisseur local
restent utiles. Aucune parité pixel par pixel ni validation multiappareils n’est
revendiquée.

Retour arrière : pas de nouveau schéma dans ce correctif. La version 0.8.8-dev
peut relire les mêmes données ; conserver une sauvegarde chiffrée vérifiée.
Aucune rétrogradation ni restauration n’a été exécutée dans le coffre personnel.

La CI GitHub reste distincte des validations locale et ASUS ; consulter les
Actions du commit livré. Aucun résultat CI n’est déduit des tests locaux.
