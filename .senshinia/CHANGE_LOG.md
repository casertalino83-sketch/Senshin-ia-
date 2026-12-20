# Senshinia — journal détaillé des développements

Dernière mise à jour : 20 décembre 2026.

## Règle de continuité pour chaque session de développement

Ce journal est la trace de référence des modifications techniques. Après chaque intervention qui change le code :
1. relire le dernier commit de la branche `android-native` et les parties concernées des fichiers ;
2. noter la demande utilisateur et le diagnostic observé ;
3. inscrire chaque fichier créé/modifié et les changements précis ;
4. noter les choix d'architecture, les permissions, les effets de bord à surveiller et les limites Android ;
5. incrémenter `versionName` / `versionCode` si l'application change ;
6. compiler, lire les logs, corriger les échecs et vérifier l'APK ;
7. inscrire commit, CI, artefact, SHA-256, ainsi que les tests physiques restants ;
8. ne jamais prétendre qu'un test sur le téléphone est réussi s'il n'a pas été effectué.

Le dépôt GitHub est public. Ce journal n'est pas secret et ne doit contenir aucune clé, mot de passe, numéro personnel, note opérationnelle réelle ni donnée sensible. Il est hors du source-set Android et n'est pas embarqué dans l'APK.

## Version 1.5.0 — socle assistant personnel

### Fonctions ajoutées
- Conversation vocale multi-tours : après le TTS, une nouvelle capture SpeechRecognizer est ouverte tant que la session est active.
- Vosk est mis en pause pendant la capture et la réponse de Senshin, puis reprend en veille si la préférence wake-word est active.
- Expressions de fin de session et limites de tentatives de silence ; confirmation d'appel intégrée à la gestion de session.
- Spotify : ouverture, lecture/pause, précédent/suivant et lecture des métadonnées via MediaSessionManager / NotificationListenerService.
- GPS : transmission de la destination à Google Maps via Intent.
- Agenda : ouverture Agenda, préremplissage d'un événement avec ACTION_INSERT, lecture du jour après permission READ_CALENDAR.
- Rappels ponctuels avec date/heure absolues et tâches chiffrées localement.
- Raccourcis vocaux d'ouverture d'applications usuelles.

### Fichiers principaux
- `MainActivity.kt` : orchestration des sessions vocales et traitement des commandes, rappels, tâches, agenda, applications.
- `SenshinDeviceActions.kt` : intents Android vers les applications et actions média.
- `SenshinMediaNotificationListener.kt` : NotificationListenerService utilisé pour l'accès aux sessions média.
- `AndroidManifest.xml` : déclaration service de notification et permissions nécessaires.
- `app/build.gradle.kts` : version 1.5.0 / versionCode 26.

### Validation connue
- Source compilée : `2edd14578444b22d42d782602408f116046af074`.
- GitHub Actions : run `50511537851`, succès.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17318548338`.
- APK contrôlé : 53 879 759 octets, SHA-256 `b3f955390476e35776c5adc88951f657b47dd86dc48b7b9a94805133a888be72`.
- Package aperçu : `fr.senshin.ia.preview`. La release production signée n'est pas disponible dans cette CI faute de secrets de signature privés.
- Les fonctions Bluetooth, micro, Spotify, GPS et agenda restaient à tester physiquement sur POCO X7 Pro.

## Version 1.5.1 — bascule micro et double appui écouteurs

### Demande / problème
- L'utilisateur veut pouvoir couper et réactiver le microphone en touchant une nouvelle fois le bouton central.
- Les écouteurs doivent ouvrir directement la conversation Senshin par double appui sur le bouton lecture/pause ; un nouvel appui lorsque Senshin écoute doit permettre de fermer la session.
- Le raccourci doit pouvoir servir à dicter un compte rendu ou une main courante de sécurité, sans devoir tenir le téléphone.

### Diagnostic avant correction
- `HeadsetButtonService.kt` possédait déjà une MediaSession active de premier plan et détectait les doubles événements bruts `HEADSETHOOK` / `MEDIA_PLAY_PAUSE`, ainsi que `MEDIA_NEXT` / `onSkipToNext`.
- Les callbacks de transport `onPlay()` et `onPause()` transmettaient immédiatement l'action au lecteur. Certains appareils peuvent appeler ces méthodes plutôt que fournir une paire brute PLAY_PAUSE ; cette voie ne bénéficiait donc pas du regroupement double appui.
- Dans `MainActivity.kt`, la session pouvait durer plusieurs tours vocaux ; le clic de l'œil appelait seulement `startListening()` et ne savait pas fermer la session. L'absence de bouton d'arrêt était la raison directe pour laquelle il n'existait pas de bascule manuelle fiable.

### Changements exacts
1. `app/src/main/java/fr/senshin/ia/MainActivity.kt`
   - Ajout de `stopVoiceSession()`.
   - À l'arrêt : `voiceSessionActive=false`, compteur d'échecs remis à zéro, capture `SpeechRecognizer.cancel()`, état `isListening=false`, mode micro réinitialisé à `command`.
   - Une confirmation d'appel encore en attente est supprimée ; aucun appel n'est exécuté par fermeture du micro.
   - Vosk reprend si `wakeWordEnabled` est vrai et qu'aucun appel n'est actif.
   - `onError`, `onResults` et `onPartialResults` ignorent les callbacks après fermeture de session ; une capture annulée ne doit pas être interprétée comme commande.
   - La fonction `LaunchedEffect(voiceRequestToken)` bascule entre ouverture et fermeture de la session. Un second geste casque / Assistant en cours de conversation coupe l'écoute.
   - Le grand œil d'accueil appelle désormais la bascule ; son libellé indique l'action possible (« parler » ou « arrêter l'écoute »).
2. `app/src/main/java/fr/senshin/ia/HeadsetButtonService.kt`
   - `registerPlayPauseTap` accepte désormais le code de touche à rejouer après un appui simple.
   - `onPlay()` et `onPause()` attendent la fenêtre de 500 ms via le même détecteur ; un second appui dans cette fenêtre ouvre Senshin.
   - L'appui simple est conservé comme contrôle musical et transmis après la fenêtre anti-double-tap.
   - Les événements bruts `HEADSETHOOK`, `PLAY_PAUSE`, `MEDIA_NEXT` et `onSkipToNext()` sont conservés.
3. `app/build.gradle.kts`
   - `versionCode=27`, `versionName=1.5.1`.
4. Documentation de projet
   - Mise à jour demandée de README, état projet, continuité et feuille de route.
   - Le présent fichier fixe le format de suivi à utiliser pour toutes les modifications suivantes.

### Permissions / confidentialité
- Aucune nouvelle permission Android.
- Service écouteurs déjà déclaré dans le manifeste comme foreground service de type `mediaPlayback`.
- Le double appui ne donne accès qu'aux événements médias acheminés à la MediaSession de Senshin.
- Pas de capture micro permanente ajoutée par cette correction ; le micro de conversation doit être ouvert explicitement par un geste ou le wake-word déjà activé.
- Une confirmation d'appel en attente est annulée lors de la fermeture manuelle de session.

### Validation
- Commit source : `fbf38101bd5f157c311545e0a5f04c93b3a9a389`.
- GitHub Actions run `50606027168` : succès ; tâche Build preview APK = `BUILD SUCCESSFUL in 42s`; Upload artifact réussi.
- Artefact `senshin-ia-preview-debug-apk`, ID `17357683104`, ZIP de 26 440 521 octets.
- APK `Senshinia-1.5.1-preview.apk`, 53 879 763 octets ; reconnue comme Android package et archive contrôlée par `unzip -t` sans erreur.
- SHA-256 APK : `4e64a1fa0e1c37144c23e161aa2062b0c460b2f7fe5b4cf35e7454468e2f00a6`.
- Variante debug preview signée avec la clé de test stable ; release de production ignorée car secrets privés non configurés.
- Test physique POCO X7 Pro / double appui Bluetooth / arrêt micro : non réalisé ; ne pas présenter cette validation comme un test matériel réussi.
- Test physique POCO X7 Pro / écouteurs Bluetooth : non réalisé par l'environnement de développement ; résultat à compléter après retour utilisateur.

### Points à poursuivre / ne pas confondre
- Spotify : lecture par nom de titre/artiste/playlist non présente ; seulement ouverture, contrôle simple et métadonnées du morceau actuel.
- GPS : Senshin ouvre Maps et lui passe une destination ; Maps réalise le calcul et la navigation.
- Agenda : le formulaire Android doit être confirmé/sauvegardé par l'utilisateur ; la lecture agenda est conditionnée à READ_CALENDAR.
- Main courante : une note vocale est déjà possible, mais un modèle structuré de main courante n'est pas encore développé. Besoin à concevoir : date/heure, lieu, faits, actions, éléments à suivre, relecture et sauvegarde contrôlée.
- Si le double appui ne fonctionne pas sur le casque, demander le modèle d'écouteur, version Android/HyperOS, si Spotify est ouvert, et distinguer un appui Play/Pause, MEDIA_NEXT ou raccourci assistant. Ne pas affirmer que le code peut capter un geste propriétaire non exposé à Android.


## 20 décembre 2026 — validation effective 1.5.1
- Le code 1.5.1 compile dans GitHub Actions run `50606027168`.
- Artefact CI `17357683104`; archive ZIP téléchargée, APK extraite et inspectée.
- Fichier vérifié : `Senshinia-1.5.1-preview.apk` (53 879 763 octets), SHA-256 `4e64a1fa0e1c37144c23e161aa2062b0c460b2f7fe5b4cf35e7454468e2f00a6`.
- Contrôles effectués : identification du type Android APK et test complet de l'archive sans erreur.
- Pas de test réel du micro, du casque Bluetooth ou d'HyperOS. La release signée de production n'est pas produite car les secrets de signature privés ne sont pas configurés.
