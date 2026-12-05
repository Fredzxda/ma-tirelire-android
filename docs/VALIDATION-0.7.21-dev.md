# Validation 0.7.21-dev — 5 décembre 2026

## Périmètre

Vendeur facultatif (100 caractères) dans la fiche d’opération. Reprise depuis
la dernière description correspondante selon le périmètre existant des suggestions
(compte, sens, opérations confirmées). Une saisie explicite, même effacée, prévaut.
La valeur appartient au coffre chiffré, jamais au Bundle Android. Les opérations
existantes restent sans vendeur ; aucune déduction rétroactive.

Opération seule ou modèle futur : mêmes règles de portée que les autres champs,
sans réécriture des autres occurrences enregistrées. Les contreparties internes
partagent le vendeur. Les échéances différées le conservent.

Format de sauvegarde 19 seulement lorsqu’un vendeur ou son choix explicite de
brouillon est présent. Lecture conservée des formats 1 à 18. Une ancienne version
ne pourra pas ouvrir le format 19 : conserver une sauvegarde antérieure avant
un éventuel retour arrière. Le chiffrement et les clés ne changent pas.
Les statistiques par vendeur restent à implémenter dans le lot de rapports.

## Vérification ciblée

Suite Merchant : MerchantTest, SnapshotCodecTest et DescriptionSuggestionsTest.
Un test téléphone sur activité isolée : choix de description, préremplissage,
modification et effacement, accès au champ et à l’action finale en portrait puis
paysage. Le formulaire de test est remonté après rotation sur le même modèle ;
ce contrôle ne prouve pas tous les cas de recréation de l’application réelle.
Ni coffre personnel ni suite Full. Le chiffrement n’étant pas modifié, aucun
test appareil SQLCipher/Keystore n’est rejoué.

Résultats : compilation et lint réussis. 20 tests unitaires ciblés réussis
(Merchant : 5, SnapshotCodec : 6, DescriptionSuggestions : 9). Neuf plans de
validation vérifiés. Un test téléphone Merchant réussi ; installation vérifiée
0.7.21-dev (code 51) sur ASUS et application relancée. CI non observée.

## Essais utilisateur

1. Renseigner un vendeur, enregistrer puis rouvrir l’opération.
2. Créer une autre opération dans le même compte et le même sens ; sélectionner
   sa description suggérée et vérifier la reprise du vendeur.
3. Changer ou effacer le vendeur : la valeur choisie doit être conservée.
4. Sur une série, modifier le vendeur et choisir la portée ; vérifier qu’une
   autre occurrence déjà enregistrée n’a pas été modifiée.
