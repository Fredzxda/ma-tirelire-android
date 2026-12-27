# Ma Tirelire Android

## Périmètre et efficacité
- Travailler exclusivement dans ce dépôt. Son harnais prévaut sur les procédures globales.
- Pour toute évolution fonctionnelle, consulter le lot concerné dans `docs/feuille-de-route-vers-1.0.0.md` et ses références Palm/cadrage ; consigner les adaptations et décisions, sans relire tout l'historique pour un correctif local.
- Lire `docs/workflow-validation.md` pour choisir le lot de tests et suivre la procédure de validation. Documentation ou analyse seule : ni Gradle ni ADB.
- Limiter l'exploration, les relances et le contexte aux besoins de la tâche. Pas de sous-agent par défaut ; déléguer seulement si le gain justifie son coût.

## Livraison et sécurité
- Travailler directement et exclusivement sur `dev/android-port`, unique branche de développement et de publication. Ne pas créer de branche par version ou correctif. Vérifier la branche, le statut et les modifications préexistantes ; suivre `docs/publication-github.md`, utiliser une identité Git noreply et ne pousser que `dev/android-port`.
- Versions : X.Y.Z-dev ou X.Y.Z-fixN-dev. Main, fusion, tag ou publication stable uniquement sur demande explicite.
- Actualiser les notes de version FR/EN (release_notes_changes et release_notes_tests) lors de chaque nouvelle version.
- Avant commit, sélectionner les fichiers concernés, vérifier l'index et exécuter `python tools/check-staged.py`. Ne jamais inclure secrets, artefacts ou données locales ; le contrôle est heuristique.
- Frédéric autorise l'installation et le lancement sur son seul ASUS après validation, sauf demande contraire. Identifier l'appareil via `tools/device.local.json`. Aucun remplacement, redémarrage, flashage ou désinstallation. Vérifier version et lancement ; si indisponible, signaler la limite.
- Tests appareil sur données synthétiques, jamais dans le coffre personnel. Conserver chiffrement, sauvegardes et protections existantes.

## Règles métier
- Rapports : utiliser reportingTransactions(), excluant les deux écritures des virements internes liés par peerId. Un virement externe sans lien reste ordinaire.
- Séries : choisir à la sauvegarde entre occurrence courante et modèle futur ; ne jamais propager sur des écritures existantes, même non confirmées. Si seuls fréquence, fin ou nombre restant changent, modifier la série directement sans toucher à l'écriture ni aux autres champs du modèle.
- Anticipation : inclure les prévisions générées dans le solde total, exclure les futures non confirmées des rapports. Réduire l'horizon ne retire que les futures non confirmées, non pointées et non préparées pour confirmation ; régénérer sans doublon. Paramètre chiffré et sauvegardé.
- Depuis la décision du 23 décembre 2026, pointer une occurrence récurrente la confirme aussi, sans changer ses montants, le modèle futur ni les autres occurrences. Dépointer ne retire pas sa confirmation. La confirmation seule ne pointe jamais : Prévision → À confirmer → Confirmée reste en deux actions hors pointage. La confirmation des deux côtés d’un virement reste atomique ; leurs pointages bancaires restent propres à chaque compte.
- Rappels : exclure les occurrences pointées des rappels programmés et de la liste à l'ouverture, sans modifier leur confirmation ni les autres alertes.
- Reprise courte : masquer immédiatement l'interface ; session authentifiée conservée en mémoire seulement pour une absence strictement inférieure à 30 s. Horloge monotone, contrôle avant réaffichage, fermeture sur écran éteint, verrouillage ou expiration. Pas de reprise persistée après mort du processus.

## Interface
- Socle visuel commun : lire `.agents/skills/ma-tirelire-visual-system/SKILL.md` avant toute évolution de présentation, notamment Comptes et Statistiques ; réutiliser les composants qu’il désigne et préserver les corrections de devise, pourcentages, séparateurs et sens des barres.
- Cible visuelle durable : lire `docs/design/cible-visuelle-2026-12-26.md` et ses deux PNG versionnés avant toute évolution de présentation. Les maquettes validées restent la cible à atteindre progressivement ; la clôture de 0.8.6-fix2-dev ne vaut pas parité visuelle. Reprise du prochain chat : `docs/REPRISE-APRES-0.8.6.md`.
- Vue Opérations : lire `.agents/skills/ma-tirelire-operations-ui/SKILL.md` et `docs/design/operations-proposition.md`.
- Formulaires et sélecteurs : lire `.agents/skills/ma-tirelire-adaptive-forms/SKILL.md` (portrait, paysage, clavier et texte agrandi). Les explications générales des Réglages passent par Informations ; valeurs, erreurs et confirmations nécessaires restent visibles.
