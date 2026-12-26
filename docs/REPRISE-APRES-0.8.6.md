# Reprise après clôture de 0.8.6-fix2-dev

Version clôturée à la demande de Frédéric le 26 décembre 2026.
Le prochain développement commencera dans un nouveau chat.

## Point de départ

- Dépôt permanent : `C:/Dev/ma-tirelire-android`.
- Branche unique : `dev/android-port`, à conserver pour la prochaine version.
- Version applicative : `0.8.6-fix2-dev`, code 68 ; commit `5adc824`.
- Compilation, lint, 47 tests JVM ciblés et 14 tests ASUS réussis ; application
  installée, version vérifiée et relancée. Tests sur données synthétiques.
- [CI du commit applicatif réussie](https://github.com/Fredzxda/ma-tirelire-android/actions/runs/51983730837).
- [Bilan et limites de validation](VALIDATION-0.8.6-fix2-dev.md).
- Clôture documentaire uniquement : aucune nouvelle compilation ni installation,
  aucun changement de numéro de version, aucune fusion ou publication stable.

## Références à retrouver dès le prochain chat

Lire les consignes `AGENTS.md`, le lot concerné dans
[la feuille de route](feuille-de-route-vers-1.0.0.md) et
[la cible visuelle versionnée](design/cible-visuelle-2026-12-26.md).
Les deux PNG validés sont désormais dans le dépôt, avec leurs empreintes ;
la reprise ne dépend plus des pièces jointes de la conversation ou de `.pr-work`.

La clôture de cette version ne signifie pas que le rendu égale les images.
Frédéric signale encore des écarts. Conserver cette cible pour les améliorations
progressives, comparer le rendu réel et consigner les différences restantes.
Ne pas déduire une parité visuelle de tests fonctionnels réussis.

La feuille de route propose les exports en `0.8.7-dev` comme prochain lot.
Le périmètre sera confirmé dans le nouveau chat ; aucun développement de ce lot
n’a été commencé lors de la clôture. Les évolutions d’interface conservent les
maquettes comme référence et les contraintes d’accessibilité réelles.
