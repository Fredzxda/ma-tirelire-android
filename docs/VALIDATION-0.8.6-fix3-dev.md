# Validation 0.8.6-fix3-dev — 27 décembre 2026

Version de développement 0.8.6-fix3-dev, code 69, sur dev/android-port.
Les métadonnées de l’APK et la version installée confirment ce numéro.
Périmètre et adaptations : [harmonisation visuelle](design/harmonisation-0.8.6-fix3.md).

## Résultats locaux

- Play VisualFidelity, phase Validate : compilation application et tests,
  lint et 53 tests JVM réussis (0 échec). Gradle final : 81 secondes.
- Phase Device : 15 tests ASUS réussis, en 61 secondes environ avec
  installation. Mise à jour vérifiée puis application relancée.
- Tests sur données synthétiques : statistiques portrait/paysage grand texte,
  comptes/projection et réglages avec 40 comptes, saisie complète et actions
  clavier ouvert, suggestions, menus et interactions Opérations.
- Régressions ajoutées dans les parcours existants : même hauteur des commandes
  statistiques, cible des segments de 48 dp, changement de compte et de sens,
  couleur sombre et opaque du texte Informations. Captures des composants
  Opérations, Recherche, Statistiques, suggestions et Comptes.
- Plan ciblé étendu au calcul de projection et au parcours Comptes portrait ;
  contrôle du plan et diff sans erreur.
- Revue indépendante des composants partagés et corrections de contraste du
  bandeau ainsi que des chemins de catégories longs.

Une première compilation a réussi (176 secondes), mais son reçu a été refusé
car les derniers correctifs de revue étaient intervenus pendant Gradle.
La validation finale a été rejouée sur les sources figées avant toute installation.
Les tests réussis ci-dessus portent sur cet ensemble final.

## Portée et limites

L’ASUS configuré est le seul appareil utilisé. Aucune désinstallation,
aucun redémarrage ni modification des réglages Android. Le coffre personnel
n’est jamais utilisé par les tests. Les protections des dialogues sont conservées.

Les captures synthétiques Comptes et Statistiques ont été extraites et relues :
sélection de navigation englobant icône et texte, projection à droite, bouton
d’ajout carré, mois capitalisé, segments sans séparateurs, quatre pourcentages
blancs lisibles et catégorie développée sur fond sauge. Elles restent localement
dans .pr-work/visual-fidelity/fix3/, hors du commit. Le rendu conserve davantage
de hauteur tactile que la maquette ; les descendants restent défilants.

Les deux maquettes originales du 26 décembre restent la cible.
Les adaptations d’accessibilité (cibles tactiles, empilement en grand texte)
sont documentées ; les tests ne remplacent pas l’appréciation esthétique de
Frédéric. Pas de validation sur tablette, Samsung ou autre version Android.
Aucun format de coffre ou de sauvegarde modifié. Les calculs et règles métier
ne changent pas.

Retour arrière : conserver une sauvegarde chiffrée avant toute mise à jour ;
si nécessaire, rétablir les sources de 0.8.6-fix2-dev sur la branche de
développement puis livrer un correctif avec code de version croissant après
la même validation ciblée. Aucune restauration ou suppression de données n’est
requise par ce changement d’interface.

CI distante : à consulter sur le commit publié ; elle reste distincte des
preuves locales et ASUS ci-dessus.
