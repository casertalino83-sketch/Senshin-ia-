# Senshinia — journal de continuité technique

Dernière mise à jour : 2026-12-19

Ce fichier est hors du source-set Android et ne sera pas embarqué dans l'APK. Il sert de journal de reprise de l'assistant entre les conversations. Attention : le dépôt GitHub est public, donc ce fichier n'est pas secret et toute personne consultant le dépôt peut le lire. Ne jamais y placer de clé API, mot de passe, note de service réelle, numéro privé ou donnée sensible.

## Reprise
- Dépôt : https://github.com/casertalino83-sketch/Senshin-ia-
- Branche : `android-native`
- Version du chantier : 1.3.0 / versionCode 22
- Objectif prioritaire : piloter Senshinia entièrement à la voix, téléphone en poche.
- Journal de référence : `PROJECT_STATUS.md`
- Android : toujours modifier `android-native`, jamais `main`.

## Fonctionnalités ciblées
- Mot de réveil « Senshin » via Vosk et service micro en premier plan.
- Préférence d'écoute persistante entre les lancements.
- Dictée française via moteur SpeechRecognizer Android configuré, alternatives et transcription partielle.
- Gemini Nano / AICore sur l'appareil, sans clé API ni facturation par requête.
- Rappels de ronde et rappels ponctuels à la voix.
- Appels strictement différenciés : forces de l'ordre 17, police municipale via contact enregistré, pompiers 18, SAMU 15, urgences 112.
- Interface d'appel dédiée.
- L'IA ne déclenche jamais directement les appels ou actions de service.

## Tests réels POCO X7 Pro
1. Autoriser microphone et notifications, sélectionner Senshinia comme assistant Android.
2. Télécharger le modèle Vosk et activer « Écoute locale » ; fermer/réouvrir l'application et vérifier que le mode reste actif.
3. Écran éteint : dire « Senshin », vérifier ouverture accueil, prise de commande et reprise de l'écoute.
4. Essayer commandes rondes avec nombres en chiffres et nombres parlés ; tester les rappels ponctuels.
5. Contrôler AICore/Gemini Nano, téléchargement Wi-Fi et questions de suivi.
6. Tester confirmation « oui » / « non » sans appeler un numéro d'urgence réel.
7. Tester double appui des écouteurs. Un raccourci double appui du bouton Marche/Arrêt peut être réservé par HyperOS et n'est pas interceptable par une application normale.

## Règles de livraison
- Vérifier le head exact avant chaque modification.
- Incrémenter versionCode/versionName.
- Mettre à jour README et PROJECT_STATUS.md.
- Lancer la CI, lire les logs, corriger les échecs et vérifier l'APK avant de le partager.
- Ne pas prétendre avoir testé le micro ou un geste physique sans accès au téléphone.


## Version 1.3.1 — suivi
- Réactive le service Bluetooth/commandes des écouteurs quand Android appelle SenshinVoiceInteractionService.onReady().
- Ajoute les formulations naturelles « démarre/active mes rondes » et « arrête/stoppe mes rondes ».
- Tout « appelle la police » non qualifié de municipale cible le 17, même avec des mots de politesse supplémentaires.
- Build 1.3.0 CI réussi : run 50471472766.
- Version cible : 1.3.1 / versionCode 23.


## Dernière validation connue
- Version 1.3.1, commit testé `a841ff55e1172056084f462cae3ca25214ac0493`.
- GitHub Actions run `50471817172` : succès.
- Artefact `senshin-ia-preview-debug-apk`, ID `17303351989`.
- APK contrôlé : `app-debug.apk`, SHA-256 `b8f2b88e16be59089cf2b42b2b6020c3925b8fb4231c1cf15e3c5e7bc25b4080`.


## Version 1.4.0 — simplification UI / contacts unifiés
- Contacts personnalisés professionnels/personnels retirés de la page Paramètres et anciennes copies chiffrées supprimées lors de l'ouverture de l'application. Le carnet de contacts Android du téléphone n'est pas touché.
- Recherche vocale des contacts, du PC et de la police municipale effectuée dans le carnet Android uniquement.
- L'autorisation Contacts est demandée lorsque la première commande d'appel par nom en a besoin.
- Contacts manuels et pavé numérique conservés dans le Téléphone Senshin.
- Paramètres essentiels uniquement : mains libres, rôle téléphone, numéros d'urgence, partage de position.
- Accueil visuel sombre futuriste avec œil Senshin rouge comme bouton vocal.
- Version cible : 1.4.0 / versionCode 24.


## Correctifs de livraison 1.4.0
- Répare le doublon de déclaration startRounds() avant compilation.
- Supprime les anciennes fonctions de contacts professionnels/personnels spécifiques à Senshinia.
- Les commandes d'appel par nom sont sauvegardées pendant la demande READ_CONTACTS et rejouées automatiquement après autorisation.
- ROLE_DIALER est requis pour que les appels lancés depuis l'application Contacts native utilisent l'interface d'appel Senshinia.


## Validation de livraison — 1.4.0
- Commit source Android compilé : `735c185b6b4a67342a0d3ca1f354d7a6f708623b`.
- GitHub Actions run : `50474403123`, terminé avec succès le 19 décembre 2026.
- Étapes Build preview APK et Upload artifact : succès.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17304262270`.
- APK contrôlé : archive ZIP valide, APK Android présente, SHA-256 `1d2adac8e3915e433ebf74b3871dcf455fcfb016cb7f48a532c23d895f543a51`.
- Variante test : `fr.senshin.ia.preview`. La release signée a été ignorée par le workflow car aucune clé privée de production n'est configurée.
- À tester sur POCO X7 Pro : écran d'accueil, contacts, appel vocal vers un contact, demande READ_CONTACTS, appel depuis l'application Contacts avec ROLE_DIALER, urgences, écoute mains libres et gestes écouteurs.


## Version 1.4.1 — carnet Android unique
- Retrait de la seconde liste Contacts dans SenshinDialerActivity.
- Le composeur garde clavier, numéro manuel, appel et ouvre à présent l'application Contacts Android par un bouton dédié.
- ROLE_DIALER est nécessaire pour que l'appel sélectionné dans Contacts utilise l'écran Senshinia.
- PhoneLookup conserve l'affichage du nom pour un numéro saisi manuellement si READ_CONTACTS est accordé.
- Version cible : 1.4.1 / versionCode 25.


## Validation CI — 1.4.1
- Commit compilé : `abeda57c70940da0a04d6d2392825b6397c6d1cf`.
- GitHub Actions run `50474771740` terminé avec succès.
- Artefact `senshin-ia-preview-debug-apk`, ID `17304801338`.
- APK contrôlé : `Senshinia-1.4.1-preview.apk`, SHA-256 `00f80472d98b21edd3f5e4b63632c94d3ed8f7c2d6ebfc8493cbef0520d04443`.
- Tests matériels à faire : ouverture Contacts Android, appel repris par Senshinia avec ROLE_DIALER, micro mains libres et raccourci écouteurs.


## Session de travail suivante — feuille de route
- Dernière version installable : 1.4.1 / versionCode 25.
- Commit source de l'APK : `abeda57c70940da0a04d6d2392825b6397c6d1cf`; commit de validation documentaire actuel : `c911843925eb5dd82254765de6b9344b7774e6d1`.
- CI de la 1.4.1 : run `50474771740`, succès. Artefact `17304801338`; SHA-256 APK `00f80472d98b21edd3f5e4b63632c94d3ed8f7c2d6ebfc8493cbef0520d04443`.
- APK de cette session : `/mnt/data/Senshinia-1.4.1-preview.apk` (variante debug preview, package `fr.senshin.ia.preview`; pas de release signée de production).
- Diagnostic microphone : `UtteranceProgressListener.onDone/onError` ne fait que `WakeWordService.resume` si `wakeWordEnabled`; aucun redémarrage systématique de `SpeechRecognizer`. Avec hotword activé, chaque réponse revient à l'attente de « Senshin » ; sans hotword, l'écoute peut s'arrêter. L'effet séparé de confirmation d'appel peut créer des doubles démarrages.
- Prochaine priorité code : gestionnaire unique de session vocale (veille, écoute, traitement, TTS, confirmation, fin), captures SpeechRecognizer successives après chaque TTS, pause du micro pendant TTS, délai de session, phrase de clôture, erreur/timeout sans boucle sonore, et coordination Vosk/Android SpeechRecognizer.
- Propositions, non encore développées : Spotify via App Remote après autorisation, GPS via Google Maps intents, création d'événements avec ACTION_INSERT, lecture agenda seulement après permission, rappels et tâches, ouverture d'applications, compte rendus de service.
- Consulter `.senshinia/ROADMAP.md` avant de coder. L'utilisateur veut discuter/valider le périmètre au réveil ; ne pas lancer toutes les intégrations automatiquement.
- Politique coût/confidentialité : pas de nouvelle API générative payante ni clé distante sans accord ; privilégier IA locale et intents Android ; demandes de permissions au moment d'utiliser la fonction.


## Version 1.5.0 — assistant et conversation continue
- Conversation multi-tours : reprise vocale après chaque réponse TTS, pause de Vosk pendant l'écoute de commande, fin de session explicite et relances silencieuses limitées.
- Confirmation d'appel fusionnée dans le gestionnaire de session partagé ; le microphone est arrêté avant l'appel et le réveil ne reprend pas pendant un appel actif.
- Spotify par MediaSessionManager / NotificationListenerService ; autorisation utilisateur « Accès aux notifications » nécessaire. Aucun SDK payant ni Web API Spotify.
- GPS Google Maps par intents.
- Agenda : pré-remplissage Android ACTION_INSERT, lecture du jour après permission READ_CALENDAR.
- Rappels absolus à date/heure et tâches locales chiffrées.
- Ouverture vocale applications usuelles.
- Voir `README.md`, `SenshinDeviceActions.kt` et `SenshinMediaNotificationListener.kt`.
- Version cible : 1.5.0 / versionCode 26.


## Correctifs 1.5.0 — durcissement
- Le contrôle média pilote uniquement Spotify, pas un autre lecteur média actif.
- Les actions lecture/reprise et pause sont distinctes.
- La session vocale se ferme si le moteur speech manque ou si l'autorisation micro est refusée.
- La confirmation d'appel a un nombre limité de tentatives et expire sans composer.
- Expressions régulières Kotlin des dates/horaires corrigées.


## Correctifs de compilation 1.5.0
- Build initial 50511296912 échoué : requestedDuration dupliqué et références anticipées à listenNow depuis RecognitionListener.
- Correction : callback retrySpeechCapture déclaré avant le listener puis affecté après listenNow.
- Relancer Gradle et inspecter les éventuelles erreurs restantes avant de livrer l'APK.


## Validation APK 1.5.0
- Commit source compilé : `2edd14578444b22d42d782602408f116046af074`.
- GitHub Actions : run `50511537851`, conclusion `success`; étape Build preview APK et Upload artifact réussies.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17318548338`.
- APK contrôlé : `Senshinia-1.5.0-preview.apk`, 53 879 759 octets, SHA-256 `b3f955390476e35776c5adc88951f657b47dd86dc48b7b9a94805133a888be72`.
- Package de test : `fr.senshin.ia.preview`. Release signée non produite car les secrets de signature de production ne sont pas configurés.
- Tests matériels obligatoires sur POCO X7 Pro : micro multi-tours, écran éteint / HyperOS, Bluetooth, commande Spotify après autorisation Notifications, navigation Maps, agenda et rappels.
