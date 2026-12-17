# Tests ciblés — règle corrigée le 24 novembre 2026

La règle précédente « une suite complète à chaque livraison » est supprimée.
Le harnais exige maintenant un choix explicite ; une omission échoue avant
toute connexion ADB. Les commandes -PlanOnly permettent de relire le périmètre.

| Changement | Suite | Tests sur téléphone |
|---|---|---|
| Rappels et alertes | Alerts | 1 scénario synthétique de réglages et de confidentialité ; domaine, codec et cycle de vie en JVM |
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
| Stockage et clés Android | Storage | 3 tests SQLCipher/Keystore |
| Texte/documentation sans comportement | None | Aucun |
| Régression transversale identifiée | Full | Suite complète, justification écrite |

Les tests unitaires sont également filtrés par lot. Adapter ces sélections aux
fichiers réellement touchés ; ne pas utiliser un lot voisin par commodité.
Un nouvel écran ou comportement reçoit sa suite ciblée. Un échec ne déclenche
pas automatiquement Full : diagnostiquer puis rejouer seulement ce qui change.

Exemples :

```powershell
powershell -NoProfile -File tools/play.ps1 -Suite NextDate -PlanOnly
powershell -NoProfile -File tools/play.ps1 -Suite NextDate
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
