# Modèles et macros — 0.8.0-dev

## Origine et adaptation

La structure Palm [Desc.h, lignes 30–58](https://github.com/maxatome/ma-tirelire/blob/master/Desc.h#L30-L58)
définit description, compte, signe/montant, catégorie, moyen, compte cible,
raccourci, numéro de chèque automatique et validation automatique. Le formulaire
[EditDescForm.m](https://github.com/maxatome/ma-tirelire/blob/master/EditDescForm.m#L77-L150)
confirme ces paramètres. Preuve statique dans les sources, sans exécution Palm.

Android ajoute un nom lisible, le tiers, la devise et la ventilation. Le raccourci
est un code alphanumérique facultatif de huit caractères maximum, recherché dans
le sélecteur : pas un raccourci clavier Palm ni un widget Android. Les restrictions
Palm de visibilité par nom de compte ne sont pas reproduites : chaque modèle
conserve ici un compte précis et suit les restrictions actuelles des références.
Le choix automatique du chèque utilise le chéquier actif selon le comportement
actuel de la saisie ; aucun ancien numéro n’est recopié.

## Parcours

Dans une fiche nouvelle ou existante, « Modèles et macros » puis « Mémoriser la
fiche ». Saisir un nom et éventuellement un code court. Un nom déjà utilisé
demande une seconde validation pour remplacer son modèle. Les champs peuvent
être partiels ; la validation automatique exige les champs principaux.

Réutiliser un modèle remplace la fiche de nouvelle opération et reprend son
compte, son sens, ses champs et sa ventilation. La date devient celle du jour.
Les séries, le pointage, les identifiants et les informations bancaires ne sont
jamais copiés. L’application sur une opération existante est désactivée.
Pour modifier un modèle, le réutiliser, ajuster la fiche et le mémoriser sous le
même nom. Supprimer un modèle exige une confirmation et préserve l’historique.

La validation automatique passe par l’enregistrement habituel : contrôles de
montant, devise, références et chéquier, paire de virement atomique. Un échec
laisse la fiche ouverte. Aucun pointage ni nouvelle série ne sont implicites.

## Conservation

Catalogue limité à 256 modèles, stocké uniquement dans le coffre chiffré et ses
sauvegardes (schéma 22 si catalogue non vide). Lecture des anciens schémas
conservée. Montants et ventilations en décimales canoniques, puis localisés à
l’utilisation. Aucun nom de modèle ni brouillon sensible dans un Bundle Android.
Le verrouillage efface le catalogue et le dialogue de la mémoire applicative.

Le renommage/remplacement d’une catégorie ou d’un moyen réécrit les modèles.
Un compte archivé rend ses modèles et les modèles le ciblant indisponibles.
La désarchivation rétablit leur utilisation. La suppression d’un compte retire
les modèles qui l’utilisent ou le ciblent et renumérote les autres références.
La devise d’un compte utilisé par un modèle ne peut pas être changée implicitement.

## Vérification ciblée

Lot `Templates` : nouveaux tests JVM et tests existants du codec, des références,
du cycle de vie des comptes et des chéquiers. Un seul scénario d’interface
synthétique couvre mémorisation, recherche par code, réutilisation et accès aux
commandes en paysage. Aucune suite complète ni modification du coffre personnel.
La restauration d’une vraie archive et l’authentification restent des vérifications
manuelles ; les variantes tablette et texte agrandi ne sont pas revendiquées.

## Résultat de livraison — 14 décembre 2026

- APK application et APK de tests compilés ; version installée vérifiée :
  `0.8.0-dev`, code 56. Application relancée sur l’ASUS configuré.
- 54 tests JVM réussis : 10 modèles, 6 codec, 10 références, 14 comptes et
  14 chéquiers. Lint : aucune erreur. Les avertissements existants ne sont pas
  assimilés à un audit de sécurité.
- Un scénario appareil réussi en 3,951 s : mémoriser une fiche, rechercher son
  code, réutiliser le modèle et atteindre les commandes en paysage. Le premier
  essai avait échoué dans le montage de rotation de l’activité synthétique ; le
  scénario démarre maintenant en paysage avant installation de sa composition.
  Seul l’APK de tests et ce scénario ont été rejoués pour cette correction.
- Les tests unitaires ont corrigé deux erreurs de préparation de leurs fixtures
  (nom de fréquence et état de modèle invalide) ; aucune suite complète exécutée.
- 14 plans de validation du harnais vérifiés, sans accès ADB pendant ce contrôle.
- Le `build.gradle.kts` local préexistant a été conservé hors du commit ; la
  compilation utilise cette configuration locale. CI non exécutée ici.
- Portrait réel, grands textes, tablette et restauration d’une vraie archive
  restent à observer par l’utilisateur. Le test de sauvegarde est un aller-retour
  du codec, pas une restauration d’archive sur appareil.

## Correctif 0.8.0-fix1-dev — 17 décembre 2026

La recherche possède son propre état. Ouvrir « Mémoriser la fiche » reprend
la recherche dans le nom du modèle (60 caractères maximum), sans la copier dans
le code court. Un nom déjà saisi reste conservé. Les codes courts de plus de huit
caractères, avec des caractères interdits ou déjà utilisés par un autre modèle
affichent une erreur précise dans le champ et bloquent son enregistrement.
Le format du coffre et les modèles existants restent inchangés.

Validation ciblée : compilation des deux APK, lint sans erreur et 11 tests JVM
EntryTemplatesTest réussis. Installation de la version (code 57) confirmée.
Le scénario ASUS ciblé reste en attente du déverrouillage demandé ; il n’a pas
été exécuté. Pas de suite complète ; CI non exécutée ici. build.gradle.kts local
préexistant préservé hors du commit. Les skills versionnés et installés autorisent
désormais une délégation selon la difficulté et le coût total estimé.
