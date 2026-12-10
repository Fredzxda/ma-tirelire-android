# Validation 0.7.25-dev — 10 décembre 2026

## Cause et correction

La création d’un chéquier ne créait pas le moyen de paiement Chèque. Les anciens
tests ajoutaient ce moyen dans leur préparation et ne couvraient pas le cas
signalé. Le correctif valide et enregistre le chéquier, le moyen nécessaire et
sa disponibilité dans un seul changement, sans état intermédiaire persisté.

Une variante Chèque/Cheque/Check existante est réutilisée. Créer un chéquier rend
ce moyen utilisable pour les dépenses du compte : démasquage et extension des
restrictions de compte/sens si nécessaire, sans retirer les autres comptes.
Si aucun moyen ne peut être créé (limite 500), aucun chéquier partiel n’est ajouté.

À l’ouverture de l’interface déverrouillée, les anciens coffres ayant un chéquier
sans aucun moyen Chèque sont réparés une seule fois. Cette réparation respecte un
masquage explicite si un moyen Chèque existe déjà. Seules les références nécessaires
sont ajoutées : opérations, dates, montants, numéros et curseurs sont conservés.
Format de sauvegarde inchangé (21 au plus), aucune clé ou primitive modifiée.

Parcours : choisir Chèque dans Moyen, puis le chéquier dans Informations bancaires.
Les noms des chéquiers ne sont pas ajoutés comme des moyens indépendants.

## Vérification ciblée

Suite ChequePayment : ChequebooksTest uniquement ; 9 scénarios existants et
5 régressions (création sans Chèque, alias/restrictions, ancien coffre,
respect du masquage, échec sans ajout partiel).
Un test téléphone : création sans moyen préparé, ouverture du vrai menu Moyen,
choix de Chèque et contrôle du numéro proposé, annulation puis sauvegarde.
Activité synthétique, jamais le coffre personnel. Aucun Full ni test de stockage
appareil ; aucun changement de l’agencement du formulaire.

Résultats : compilation des deux APK et lint réussis ; 14 tests unitaires ciblés
réussis et 13 plans de validation vérifiés. Installation contrôlée 0.7.25-dev
(code 55) sur ASUS ; un test téléphone réussi, application relancée.
Le coffre personnel n’a pas été ouvert par le test. CI non observée.

## Essai utilisateur

Après déverrouillage dans la nouvelle version, créer une dépense sur le compte
du chéquier : Chèque doit être proposé dans Moyen. Le choisir, ouvrir les
informations bancaires et vérifier le chéquier et son prochain numéro.
