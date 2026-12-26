# Ma Tirelire — Android

Portage Android libre inspiré de [Ma Tirelire Palm de Maxime Soulé](https://github.com/maxatome/ma-tirelire).

**Version de développement : 0.8.6-fix1-dev.** Compilation, lint et 73 tests JVM ciblés réussis ; installation et essais ASUS en attente de connexion. La dernière version validée sur ASUS reste 0.8.6-dev. Le projet est en développement ; la parité
fonctionnelle Palm et les validations de la version stable restent en cours.
Android 12 minimum, téléphone et tablette, portrait/paysage, français et anglais.

## Fonctionnalités disponibles

- Coffre local chiffré avec SQLCipher, authentification Android par empreinte
  forte ou code du téléphone, code supplémentaire facultatif.
- Masquage immédiat, reprise sans authentification avant 30 secondes ; fermeture à expiration ou écran éteint. Aperçu et captures protégés.
- Sauvegardes chiffrées locales, manuelles et hebdomadaires à la prochaine
  ouverture déverrouillée ; restauration et normalisation des anciennes dates.
- Plusieurs comptes avec devise propre, soldes total et pointé, saisie/modification/suppression.
- Archivage et suppression de comptes par glissement confirmé ; désarchivage direct dans les comptes archivés.
- Catégories hiérarchisées et moyens de paiement configurables, virements internes liés.
- Taux locaux, montants d’origine et convertis, virements entre devises et dissociation.
- Opérations périodiques : limites, anticipation, prévision/à confirmer/confirmée,
  édition de l'occurrence ou du modèle futur, sans modifier les autres écritures.
- Ventilation entre catégories/descriptions, résumé des catégories et somme exacte dans la devise du compte.
- Suggestions locales de descriptions avec reprise des références et du tiers encore vides.
- Tiers facultatif pour dépenses et recettes, suggestions indépendantes et exclusion des virements internes.
- Prévisions hors horizon différées lors de la réduction de l’anticipation, retour sans doublon.
- Informations bancaires facultatives : date de valeur et numéro pour les paiements par chèque.
- Règles locales de date de valeur et calendrier personnalisable, avec proposition explicite.
- Chéquiers par compte : paiement Chèque disponible, numéros proposés, réservation à la sauvegarde, changement et épuisement.
- Pointage manuel et rapprochement guidé par solde cible, échéances à venir.
- Recherche textuelle, par début de montant et pointage combinée à la période, tri, navigation mensuelle et historique.
- Interface compacte avec menus contextuels, indépendante du pointage des séries.
- Modèles de saisie et macros locales ; rappels configurables, seuils par compte et accès ciblé aux opérations après déverrouillage.
- Recherche avancée, marquage et actions groupées ; rapprochement avancé par combinaisons bornées.
- Soldes prévisionnels : aujourd’hui, date choisie et minimum quotidien, comptes et états sélectionnés.
- Statistiques par période, catégorie, tiers, moyen ou compte : camemberts, barres divergentes, tableaux, branches dépliables et tris ; filtres et paramètres mémorisés.
- Interface harmonisée, navigation dédiée aux statistiques, Réglages regroupés et suggestions de saisie contrastées ; projection des comptes à une date mémorisée, fin du mois par défaut.

L'application ne demande pas d'accès réseau. Les données financières ne sont pas
envoyées à un serveur. Une sauvegarde reste un fichier chiffré que l'utilisateur
peut copier ailleurs volontairement. Les clés Android propres à l'appareil ne
remplacent pas une sauvegarde restaurable et son mot de passe.

## Ce qui reste à réaliser

Exports, imports bancaires, plusieurs bases, maintenance, personnalisation et
validation transversale font partie des lots restants avant 1.0.0.

- [Ventilation et anticipation](docs/ventilation-et-anticipation-0.7.13.md)
- [Archivage et suppression de comptes](docs/gestion-comptes-0.7.12.md)
- [Devises : fonctionnement, sauvegardes et essais](docs/devises-0.7.10.md)
- [Feuille de route et traçabilité Palm jusqu'à 1.0.0](docs/feuille-de-route-vers-1.0.0.md)
- [Import bancaire prévu : CSV puis OFX/QIF et prévention des doublons](docs/import-releves-bancaires.md)
- [Modèle visuel de la vue Opérations](docs/design/operations-proposition.md)
- [Validation et limites des rappels](docs/rappels-alertes-0.8.1.md)
- [Statistiques et graphiques : règles, préférences et validation](docs/statistiques-graphiques-0.8.6.md)
- [Harmonisation visuelle validée : décisions et limites de livraison](docs/design/harmonisation-0.8.6-fix1.md)

La connexion bancaire directe et iOS sont des chantiers ultérieurs distincts.
Les numéros de versions de la feuille de route sont un découpage proposé,
sans dates de livraison promises.

## Ouvrir et compiler le projet

Ouvrir **la racine du dépôt** dans Android Studio, et non le sous-dossier `app`.
Utiliser un JDK 25 compatible pour Gradle ; le build local utilise celui de Studio.
SDK Android 37 (`platforms;android-37.0`) et Build Tools 36.0.0 nécessaires.
Gradle 9.6.0 et Android Gradle Plugin 9.5.3 sont définis dans le dépôt.

Avec `JAVA_HOME` et le SDK Android configurés :

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest
./gradlew -q :app:printAppVersion
```

Sous Windows, remplacer `./gradlew` par `./gradlew.bat`, ou utiliser le wrapper
local si Android Studio est installé dans son emplacement standard :

```powershell
& ./tools/build.ps1 -Tasks @('assembleDebug','testDebugUnitTest','lintDebug','assembleDebugAndroidTest')
```

L'APK de développement est produit dans `app/build/outputs/apk/debug/`.
L'identifiant actuel est `org.matirelire.android.demo` : la migration vers une
future application stable ne doit pas être supposée automatique.

## Versions et vérifications

La version est centralisée dans `gradle.properties`. Les builds portent `-dev`
par défaut, y compris release. L'option `-PstableRelease=true` prépare un numéro
stable mais n'autorise ni publication ni distribution.

La CI compile les APK et exécute les tests unitaires, lint et le contrôle de version.
Elle n'ouvre aucun coffre utilisateur et ne déploie sur aucun téléphone.
Les tests Android matériels et d'interface sont exécutés séparément sur appareil :
La validation de référence 0.7.17-dev a réussi avec 197 tests unitaires et 27
tests ASUS. Ces totaux historiques ne constituent plus le périmètre par défaut.
Cela ne constitue pas une certification de sécurité ni une validation de toutes
les fonctions prévues pour 1.0.0.

Le workflow local `tools/play.ps1 -Suite <lot>` exécute uniquement les tests
choisis pour le changement, compile, installe et lance sur l'ASUS
personnel explicitement autorisé. Son identité est dans `tools/device.local.json`,
ignoré par Git et non fourni. Ce workflow ne choisit aucun autre téléphone et
nécessite Android déverrouillé pour les tests d'interface. Les autres contributeurs
peuvent compiler sans appareil ou employer leur procédure Android Studio/ADB.

## Contribuer

Les contributions sont bienvenues : corrections, tests à données fictives,
traductions et discussions sur les fonctions Palm. Le développement reste sur
des branches `dev/` ; les propositions peuvent être préparées en PR brouillon.

Décrire le comportement attendu, la version, le téléphone/Android concernés et
les étapes de reproduction. **Ne pas publier de relevé bancaire, archive de coffre,
code, mot de passe, clé de signature ou capture contenant des données réelles.**
Les chaînes traduisibles se trouvent dans `app/src/main/res/values*/`.
Les règles de travail et le harnais local sont documentés dans [AGENTS.md](AGENTS.md).
La branche de développement publiée est `dev/android-port`. Le [suivi de publication](docs/publication-github.md)
explique la préservation de l'historique et la confidentialité des e-mails.

## Origine et licence

Projet nouveau sous **GPL-3.0-or-later**, voir [LICENSE](LICENSE).
Inspiré des fonctionnalités de Ma Tirelire Palm. Aucun code, logo ou exécutable
Palm n'est repris dans cette version Android. Le dépôt historique annonce une
GPL sans numéro ; toute reprise future doit être examinée séparément.

Les bibliothèques Android/Kotlin, SQLCipher, Bouncy Castle et les outils Gradle
restent soumis à leurs licences respectives ; voir notamment les notices dans
`app/src/main/assets/licenses.txt`. La licence du projet ne remplace pas les leurs.

Le [cadrage initial](docs/cadrage-2026-11-08.md) et les audits dans `docs/`
distinguent sources historiques, exigences validées et adaptations Android.
