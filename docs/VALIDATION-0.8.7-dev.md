# Validation 0.8.7-dev — 28 décembre 2026

Version 0.8.7-dev, code 71, sur dev/android-port.
[Périmètre et adaptations](exports-0.8.7.md).

- Compilation application et APK de tests, lint et 47 tests JVM ciblés réussis :
  10 CSV, 3 enveloppe chiffrée, 15 statistiques, 19 tri/recherche/périodes.
  Première exécution Gradle : 90 secondes ; contrôle final du reçu : 3 secondes.
  Les documents ajoutés pendant la première exécution avaient invalidé son
  empreinte : validation reprise sans contourner le contrôle.
- Contrôle du harnais : 26 plans ciblés, suffixes de versions, inventaire Full
  et reçu de livraison vérifiés. La classe ExportDeviceTest a été ajoutée à
  l’inventaire Full sans exécuter cette suite complète.
- ASUS configuré : installation de 0.8.7-dev vérifiée, 9 parcours ciblés validés
  au total sur données synthétiques, application relancée.
  Huit réussis lors de la première exécution, puis le seul scénario Opérations
  rejoué avec succès après correction de sa fixture (noms des comptes omis).
  Recompilation des tests : 10 secondes ; aucun changement applicatif entre
  les deux exécutions. Le reçu a été vérifié avant la reprise ciblée.
- Parcours : chiffrement par défaut, deux mots de passe concordants,
  confirmation du clair à chaque ouverture et annulation, déchiffrement soumis
  au même avertissement, paysage avec texte à 1,5 et clavier, lignes réellement
  filtrées, agrégats statistiques sans virements internes, menus et pointage.
  Le pointage conserve sa hauteur tactile minimale de 48 dp.
- Revue indépendante de génération CSV et du coordinateur : aucune modification
  des écritures, pas d’état sensible sauvegardé, buffers effacés au verrouillage,
  retours de fichiers reçus hors de l’interface masquée. Les anciennes tâches
  ne réinitialisent pas l’état occupé d’une nouvelle demande.

## Limites

Les tests de composants ne valident pas encore de bout en bout le choix réel
d’un fournisseur Android de documents, ses permissions, le retour après rotation
ou une écriture physique en CSV/chiffré. Le chiffrement et son déchiffrement sont
testés en JVM ; l’écriture et sa relecture sont implémentées mais restent à
observer avec le sélecteur système. Aucun résultat CI n’est assimilé à un essai
physique sur ASUS.

Les marges verticales des cartes sont réduites de 8 à 4 dp sans changer
l’agencement ni la hauteur du pointage. Les essais ne certifient pas une parité
visuelle complète avec les deux maquettes, ni tous les libellés et échelles.

Le contrôle automatique d’approbation a refusé la suppression proposée d’un
document après expiration de session, faute de preuve qu’il appartient à l’export.
Cette suppression a été abandonnée. Aucun nettoyage automatique de documents :
une annulation ou une erreur peut laisser un fichier vide ou incomplet, signalé
dans l’interface. Aucun blocage d’approbation ne reste sur la solution livrée.

Aucun format du coffre ou de sauvegarde modifié, aucun redémarrage, aucune
désinstallation et aucun changement des réglages Android ou du coffre personnel.
Retour arrière : rétablir les sources précédentes dans un correctif à code
croissant et valider avant livraison. Aucune restauration du coffre nécessaire.

CI distante : consulter le commit publié, séparément des résultats locaux ci-dessus.
