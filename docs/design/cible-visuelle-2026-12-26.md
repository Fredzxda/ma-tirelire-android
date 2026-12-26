# Cible visuelle validée — 26 décembre 2026

Ces deux images générées ont été présentées à Frédéric et validées dans le chat
de conception. Elles sont conservées ici, sans transformation, comme cible
à atteindre progressivement. Ce sont des maquettes, pas des captures Android
ni une preuve de conformité de la version livrée. Ne pas les remplacer par
le rendu courant pour faire disparaître les écarts.

## Comptes, statistiques et saisie

![Maquette validée Comptes, Statistiques et saisie](references-2026-12-26/statistiques-proposition-2026-12-26.png)

## Opérations, recherche et réglages

![Maquette validée Opérations, Recherche et Réglages](references-2026-12-26/operations-reglages-proposition-2026-12-26.png)

## Décisions complémentaires aux images

- Comptes : conserver le total pointé et ajouter le total projeté à une date
  choisie et mémorisée, avec fin du mois par défaut.
- Statistiques : graphe à gauche, groupes principaux dans une légende défilante
  à droite, détail dépliable dessous avec pourcentages. Tris ascendants et
  descendants par nom, dépenses, revenus ou net ; camembert réservé aux
  revenus et dépenses. Les règles comptables priment sur les nombres fictifs.
- Palette, hiérarchie des cartes, polices, séparateurs, formes et positions des
  boutons, informations, ajout, pictogrammes et navigation sont des références
  pour toutes les vues, y compris les nouvelles opérations et les réglages.
- Lisibilité des notifications Android, cibles tactiles de 48 dp, portrait,
  paysage, clavier et texte agrandi restent des contraintes réelles. Un écart
  nécessaire pour l’accessibilité doit être expliqué et documenté.
- Conserver le contrat d’interaction Opérations décrit dans
  [operations-proposition.md](operations-proposition.md) et les décisions de
  [l’harmonisation](harmonisation-0.8.6-fix1.md). La référence de décembre
  actualise l’habillage visuel des anciennes maquettes de novembre.

## État à la clôture de 0.8.6-fix2-dev

Frédéric confirme le 26 décembre qu’il reste des écarts. La version est close
comme étape de développement ; la fidélité aux maquettes reste un travail
ouvert. Les tests fonctionnels réussis ne valent pas validation de parité visuelle.

Au prochain travail d’interface, comparer les écrans réels à ces planches,
à données, orientation et échelle de texte comparables. Relever les écarts
restants avant de choisir les corrections : typographie, densité et interlignes,
géométrie des boutons et cartes, séparateurs, couleurs, panneaux contextuels,
sélecteurs et bandeau des suggestions. Cette liste indique les axes de revue,
pas un constat détaillé de défauts encore présents dans chaque composant.
Consigner les écarts corrigés, différés et les adaptations nécessaires ;
préserver les maquettes originales même si une nouvelle proposition est validée.

Les captures de contrôle fix2 sur données synthétiques restent localement dans
`.pr-work/visual-fidelity/fix2/` ; elles montrent l’implémentation, pas la cible.
La reprise ne doit pas dépendre de leur présence ni de l’ancien chat.

## Intégrité des originaux

Copies identiques aux PNG de conception de `.pr-work`, vérifiées par SHA-256 :

| Image | SHA-256 |
|---|---|
| statistiques-proposition-2026-12-26.png | BA8A503E06F0F7FC163B9AB4F37971117EED93F902952781A673F8D1DAC4558E |
| operations-reglages-proposition-2026-12-26.png | 3BC2B504E5FD2D11039D977CA0D5AEF804553B1379807A28FA25D0E669FF3844 |
