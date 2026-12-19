# Ma Tirelire Android

- Livraison spécifique à Ma Tirelire : ce dépôt suffit. Ne pas lire ni utiliser HA, son harnais ou son dossier `.pr-work`. Pour ce dépôt, la procédure ci-dessous remplace le skill global `dev-delivery`.
- Une analyse ou un changement de documentation seul ne lance ni Gradle, ni ADB. Pour le code : `tools/play.ps1 -Phase Validate -Suite <lot>` (build, lint et tests JVM ciblés). Livrer ensuite les mêmes APK avec `-Phase Device -Suite <lot>` ; `-Phase All` (par défaut) combine les deux phases.
- Avant un commit de livraison, sélectionner les chemins liés à la tâche, relire l'index sans afficher de secrets et lancer `python tools/check-staged.py` depuis la racine. C'est un contrôle heuristique, pas une preuve d'absence de secrets. Ne pas engager d'artefacts ni de données locales.
- Formes de version de développement : `X.Y.Z-dev` et correctifs `X.Y.Z-fixN-dev`. Main, merge, tag ou publication stable seulement sur demande explicite.
- Frederic a autorise le 9 novembre 2026 l'installation et le lancement sur cet
  ASUS apres chaque nouvelle compilation validee. Ne pas redemander cet accord.
- Identite physique dans `tools/device.local.json`, local et ignore de Git.
  Aucun appareil de remplacement si la cible est absente ou ambigue.
- Conserver `tools/build.ps1` pour les compilations sans appareil et la CI.
  Si l'ASUS est deconnecte, signaler que l'installation/lancement n'a pas ete fait.
- Cette autorisation ne couvre ni redemarrage du telephone, flashage, desinstallation,
  publication stable, ni installation sur un autre appareil.
- Verifier la version installee et le resultat du lancement ; ne pas confondre
  ouverture reussie et validation visuelle de l'interface.

- Play execute uniquement la suite explicitement choisie. SQLCipher/Keystore
  seulement avec Storage ou Full ; None installe et lance sans tests appareil.
  Le coffre utilisateur reste intact.

- Chaque nouvelle version doit actualiser les ressources FR/EN release_notes_changes
  et release_notes_tests : nouveautes et scenarios manuels realisables. Le dialogue
  apparait apres deverrouillage et se retrouve dans les reglages.

- Statistiques de revenus/depenses et par categorie : utiliser le perimetre
  reportingTransactions(), qui exclut les deux cotes des virements internes
  via peerId. Un virement externe sans lien reste une operation ordinaire.

- Edition de serie : choix au moment de sauvegarder, operation courante seule
  ou modele futur. Ne jamais propager sur les autres ecritures deja enregistrees,
  meme non confirmees. Une paire de virement reste atomique. Tester dates,
  frequence, limites et preservation de l'historique lors des changements.

- Exception au dialogue de portee : si seuls les parametres propres a la serie
  (frequence, fin, nombre restant) changent, enregistrer directement la serie,
  sans confirmer ni modifier cette ecriture ni remplacer les champs du modele.

- Anticipation : les previsions generees entrent dans le solde total mais pas
  dans les rapports revenus/depenses tant que futures et non confirmees.
  Confirmation et pointage restent independants. Reduire un horizon retire seulement les previsions futures non confirmees
  et non pointees au-dela de la limite, avec regeneration sans doublons.
  Conserver les ecritures confirmees, pointees ou preparees pour confirmation. Le reglage reste chiffre/sauvegarde.

- Statut de recurrence seul : aucun dialogue de portee. Prevision -> A confirmer
  -> Confirmee en deux actions distinctes, etat intermediaire persiste avant
  echeance. Aucun pointage automatique ; une paire change ses deux etats ensemble.

- Avant de modifier la presentation de la vue Operations, lire le skill projet
  .agents/skills/ma-tirelire-operations-ui/SKILL.md et la reference de conception
  docs/design/operations-proposition.md. La proposition du 11 novembre 2026
  a ete validee par Frederic avec autorisation explicite d implementation.

- Les tests Operations sont choisis seulement si cette vue change. Ils utilisent
  une activite vierge, jamais le coffre personnel.

- Les tests interface necessitent Android deverrouille ; le harnais le verifie.
  Seule l activite fictive garde son ecran allume pendant les tests, sans modifier
  les reglages Android de veille/verrouillage.

- Publication GitHub sur dev/android-port : utiliser cette branche comme filiation
  courante et ne pas pousser --all. Les anciennes branches locales conservent
  l historique d origine avec e-mail prive ; la copie publique utilise noreply.
  Details et correspondance locale : docs/publication-github.md.

- Formulaires et selecteurs : appliquer .agents/skills/ma-tirelire-adaptive-forms/SKILL.md pour les adaptations portrait/paysage, clavier et grands textes.

- Efficacité : lire docs/workflow-validation.md. Tests cibles uniquement, y compris a la livraison. Full est exceptionnel
  et doit avoir une justification concrete documentee. Réutiliser
  les résultats de tâches Gradle inchangées, ne pas relancer après documentation
  seule. Logs sur disque, ne remonter que bilan et erreurs pertinentes.
  Pour un build qui tourne, attendre le résultat de la même commande par blocs de 90 s si disponibles.
  Ne pas sonder le journal en parallèle ni relancer Gradle tant que le premier processus tourne.
  Si l’outil impose un délai plus court, utiliser son attente la plus longue disponible.
  En cas d’échec, lire uniquement la fin du journal une fois avant de décider d’une correction. Pas de sous-agent par défaut ; déléguer seulement une tâche autonome si le gain justifie son contexte séparé. Transmettre le minimum et vérifier le résultat.

- Reprise courte décidée le 9 décembre 2026 : masque immédiat de l’interface,
  session authentifiée gardée seulement en mémoire pour une absence strictement
  inférieure à 30 s. Horloge monotone, contrôle avant réaffichage, fermeture sur
  écran éteint/verrouillage du téléphone et après expiration. Aucun droit de
  reprise persisté après mort du processus. Les tests de délai utilisent une
  horloge simulée ; ne pas multiplier les attentes sur téléphone.
