# SENSHINIA — À LIRE EN PREMIER AVANT TOUTE REPRISE

> **Règle obligatoire pour chaque conversation de développement :** repartir de ce fichier et du dernier état de la branche `android-native`. Ne jamais supposer qu'un ancien échange décrit encore le code actuel.

## Décision de sécurité la plus récente — 22 décembre 2026

- Senshinia reste l'assistant Android ; l'application Téléphone native redevient l'application par défaut. Ne pas demander le rôle Téléphone à Senshinia.
- Appels ordinaires : TelecomManager.placeCall sans extra haut-parleur. Appels d'urgence : composeur préinstallé, numéro prérempli ; l'utilisateur doit toucher Appeler.
- Si l'ouverture du composeur en arrière-plan est bloquée, afficher une notification avec une action qui ouvre le composeur ; ne pas prétendre qu'un appel a été passé.
- Les annonces TTS pendant les appels sont désactivées. Ne pas forcer le haut-parleur.
- La localisation automatique relève d'Android ELS/AML et dépend de l'appareil, du réseau et du numéro. Les SMS avec GPS aux proches restent un mécanisme distinct.
- Le réveil « Senshin » / reconnaissance assistant reste à valider physiquement sur POCO X7 Pro ; cette livraison ne prétend pas résoudre le problème de déclenchement.

## Source de vérité — ordre de lecture

1. **`PROJECT_STATUS.md`** — état actuel, version, commit et dernière CI connue. C'est la référence pour savoir ce qui est livré ou encore à tester.
2. **`.senshinia/CONTINUITY.md`** — fiche de reprise courte : dernier retour réel de l'utilisateur, blocages et prochaine action.
3. **`.senshinia/CHANGE_LOG.md`** — journal technique chronologique. Ajouter une entrée pour chaque modification, diagnostic, décision ou test nouveau.
4. **`.senshinia/ROADMAP.md`** — idées et travaux prévus. Une idée dans cette feuille de route n'est pas une fonction codée.
5. **`README.md`** — description fonctionnelle destinée aux utilisateurs.

Ne pas recopier tout l'historique dans tous les fichiers. Mettre à jour la fiche de reprise et le statut courant, puis **ajouter uniquement les nouveautés** au journal.

## Procédure obligatoire à chaque session

- Vérifier le HEAD de `android-native` avant toute modification et lire les cinq références ci-dessus (ou les sections directement utiles).
- Inspecter les fichiers réellement présents dans cette branche ; ne pas se fier à un ancien extrait de code ou à une ancienne conversation.
- Modifier exclusivement `android-native` pour l'application Android. **Ne jamais pousser de changement Android sur `main`.**
- Pour chaque changement, noter dans `.senshinia/CHANGE_LOG.md` : demande, diagnostic, fichiers concernés, comportement modifié, permissions, résultat de compilation/CI et tests matériels encore nécessaires.
- Mettre ensuite à jour `PROJECT_STATUS.md` et le bloc de reprise de `.senshinia/CONTINUITY.md` avec le nouvel état réel et la prochaine action précise.
- Modifier `README.md` seulement si la description destinée à l'utilisateur change.
- Distinguer clairement : **codé**, **compilé**, **testé en CI**, **essayé physiquement** et **confirmé par l'utilisateur**. Une compilation ne valide jamais le Bluetooth, le microphone, HyperOS ou un geste physique.
- Ne pas déclarer une fonction opérationnelle si le dernier essai matériel utilisateur dit le contraire. Garder les anciennes entrées historiques ; corriger le statut courant sans effacer l'historique.
- Ne jamais inscrire dans ce dépôt public de clé, mot de passe, numéro personnel, donnée de contact privée ou contenu réel de main courante.

## Rappel à mettre en tête des fichiers source modifiés

Au début de chaque fichier source important modifié, conserver un court commentaire pointant vers ce fichier d'entrée, `PROJECT_STATUS.md`, `.senshinia/CONTINUITY.md` et `.senshinia/CHANGE_LOG.md`. **Le commentaire est un pointeur, pas un deuxième journal** : ne pas y recopier l'historique.

## Point de reprise confirmé — 22 décembre 2026

- Dépôt : `casertalino83-sketch/Senshin-ia-`.
- Branche : `android-native` uniquement ; ne jamais modifier `main`.
- Version actuelle : **1.8.5**, `versionCode 53` ; commit code `664df40bcc02dc6adaa9501bba13d823e2981276` ; CI #50990204544 réussie.
- APK preview : 54 003 734 octets ; SHA-256 `06eb1aecbf6aa59cf0ec0244d37924757be9d59879034dcbfdfdfcd71ffe5202` ; ZIP artifact `17518536233`, 26 556 777 octets ; SHA-256 `aef9a6dfce3b240b11b00ac6761a23e956f6596af84aa759f4d67f515540b513`.
- Run CI : https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50990204544
- APK preview : 53 987 350 octets ; SHA-256 `e227935ac8c5fc216d766d39517c84629b0e0821fa4e78672f189e3c831e4ff3` ; ZIP artifact `17516777148`, 26 556 894 octets ; SHA-256 `ba8119054c1a87f3aaf26361711363afdf1db8cf618ac8a70a60bcbb7147e046`.
- Run CI : https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50986397056

### Diagnostic assistant Android — version 1.8.3
### Correctifs 1.8.5 — code poussé, vérifications à faire
- Préavis limité à 0/5/10/15/20/25/30 minutes ; les anciennes valeurs 45/60 sont normalisées vers le dernier preset autorisé selon l'intervalle de ronde.
- Suppression du nettoyage des préférences chiffrées de contacts exécuté à chaque ouverture ; la configuration ne doit plus disparaître au démarrage.
- Démarrage plus défensif : échec du service écouteurs ou de la restauration de rappel logué sans fermer l'écran principal ; erreur de restauration des rondes signalée.
- Bouton direct pour armer le test physique vers le numéro de grand-mère, après confirmation ; un seul maintien Volume + de cinq secondes déclenche l'appel personnel et un SMS TEST. Nécessite Senshinia comme application Téléphone par défaut et le service Accessibilité activé.
- Réactivation de ROLE_DIALER proposée dans le panneau Urgences si Android/HyperOS a remplacé le téléphone par défaut.
- Les statuts d'annonce précisent que la voix est lue localement sur le haut-parleur. L'audibilité distante n'est pas garantie par les API publiques Android.
- ChatGPT reste une application tierce : le rapport de crash Senshinia ne peut pas diagnostiquer ses fermetures. L'ouverture de ChatGPT dispose d'un repli navigateur.
- CI 1.8.5 réussie, APK preview extraite et vérifiée ; test POCO X7 Pro obligatoire.

### Correctifs 1.8.4 — à tester sur POCO X7 Pro
- L'écran Rondes propose les avances 0/5/10/15/20/25/30/45/60 min ; le préavis doit rester inférieur à l'intervalle et la vraie cadence reste inchangée. À 45 minutes d'intervalle, le préavis maximal possible est 30 minutes.
- « Fais une ronde dans deux minutes » crée un seul rappel ponctuel et ne touche pas aux rondes répétitives.
- Le formulaire d'urgence comprend le numéro de grand-mère ; les noms Mamie/Mémé/Grand-mère sont résolus. Senshinia doit être l'application Téléphone par défaut pour armer un test physique ou lancer le test d'annonce.
- Appels entrants : canal CallStyle haute priorité et intention plein écran ; l'activité d'appel est présentée par Telecom (onBringToForeground) avec notification en secours. Android peut remplacer Senshinia par son téléphone préinstallé si ROLE_DIALER n'est pas valide ou si l'InCallService ne remplit pas ses exigences.
- Annonce TTS : attend la confirmation de la route haut-parleur. Cela ne prouve pas que le destinataire entend le message ; le test physique est obligatoire. L'API Android tierce ne peut pas injecter directement un flux audio dans l'uplink de l'appel.
- Rapport local des plantages non interceptés Senshinia disponible dans Paramètres > Stabilité. Ce rapport ne concerne pas ChatGPT.

- La capture utilisateur confirme que Senshinia apparaît comme application d'assistant numérique, mais le mot de réveil échoue au moment d'ouvrir l'assistant.
- Cause identifiée dans le dépôt : `voice_interaction_service.xml` omettait `android:recognitionService`. AOSP exige cet attribut ; sans lui, Android peut réinitialiser l'assistant courant. La correction ajoute `SenshinRecognitionService` et son relais vers le moteur vocal externe configuré.
- Le réveil attend maintenant le signal réel `VoiceInteractionService.onReady()` pendant un maximum de huit secondes ; il ne confond plus un service en cours de rattachement avec une absence de rôle.
- Cette correction reste à valider physiquement sur POCO X7 Pro après installation de 1.8.3.

### Notifications sonores — version 1.8.3
- Les alertes audibles utilisent `AudioAttributes.USAGE_NOTIFICATION` et le son système des notifications. Elles doivent être contrôlées par le curseur cloche « Notifications », indépendamment du volume des médias.
- Les rappels ponctuels et notifications d'alerte casque ont de nouveaux identifiants de canal pour permettre à Android de recréer leur réglage de son. Les canaux permanents de veille et d'appel restent silencieux.

### Décision d'urgence physique
- **Seul geste d'urgence physique pris en charge : Volume + du téléphone maintenu cinq secondes**, via `EmergencyKeyAccessibilityService`.
- Le service d'accessibilité doit être activé manuellement dans Android. Il ne consomme pas Volume + (le contrôle de volume reste actif). Android n'autorise qu'un seul filtre d'accessibilité des touches à la fois ; une autre application qui filtre les touches peut empêcher Senshinia de les recevoir.
- Le maintien long des écouteurs est retiré du scénario d'urgence car HyperOS/firmware ne fournissait pas de durée fiable sur cet appareil. Le double-appui écouteurs reste dédié à l'ouverture de Senshin.
- Le mode test ponctuel doit être armé vers un numéro personnel avant tout essai. Sans le mode test armé, Volume + cinq secondes lance le vrai scénario d'urgence. Ne jamais tester avec 15/17/18/112/114.

### Appel au 17 et SMS au 114
- En urgence silencieuse, Senshinia tente séparément un appel au 17, des SMS aux contacts configurés et un SMS au 114.
- Le SMS 114 précise : personne en danger ; impossible d'utiliser son téléphone ou de répondre aux messages/questions ; tentative d'appel au 17 ; position GPS ajoutée si disponible.
- La notification « SMS 114 remis à Android » signifie seulement que `SmsManager` a accepté la demande d'envoi. Cela ne confirme ni la réception par le 114 ni une intervention.
- Le 114 est le service d'urgence par écrit destiné notamment aux personnes sourdes, malentendantes ou aphasiques. Les agents peuvent poser des questions complémentaires ; le message automatique ne garantit pas une prise en charge si personne ne peut répondre.
- L'appel au 17 passe par le composeur d'urgence Android : Senshinia ne voit pas nécessairement le décroché et ne peut pas injecter une annonce ni détecter le « bonjour ». Aucun délai fixe ni TTS automatique n'est utilisé.
- Autorisations à vérifier avant de compter sur le système : `CALL_PHONE`, `SEND_SMS`, localisation si souhaitée et service d'accessibilité Senshinia.

### Réveil « Senshin » 1.8.1/1.8.2
- `WakeWordService.kt` : détection sur transcriptions partielles stables (deux lectures identiques), 20 alternatives Vosk, plus de 500 graphies phonétiques générées à partir de syllabes initiales/finales.
- Les formes exactes vues dans les captures (`sunshine`, `la sunshine`, `scene chine`, `une chine`, etc.) sont tolérées sans score minimal uniquement comme transcription complète et courte. Les autres graphies générées demandent un score N-best Vosk d'au moins 0,38.
- `MainActivity.kt` : un écran affiché ne suffit plus à annoncer « conversation ouverte ». L'ouverture est confirmée uniquement quand `SpeechRecognizer.onReadyForSpeech` confirme que le micro de commande est prêt. En cas d'erreur, la veille Vosk reprend.
- Cette logique n'a pas encore été testée physiquement sur le POCO X7 Pro ; la CI prouve la compilation, pas que le micro comprend bien le mot ni qu'HyperOS autorise le réveil en arrière-plan.

### Livraison 1.8.2
- CI #347 : succès ; https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50970281652
- Commit code : `0b33c7b623cf5d5e10ba6077f0380286561f9d3c`.
- APK preview : 53 970 385 octets ; SHA-256 `cb2c6b77d1390c578ff1c034342844c68f609aec38efdf6e6b20ad846899092e`.
- ZIP artefact ID `17510201986`, 26 527 574 octets ; SHA-256 `81f64c47a6d09314e56645b6f84509ba6f9143e3a895b10ee0772d88ec78986b`.
- Release signée ignorée faute de secrets privés.

### Essais sur POCO X7 Pro
1. Activer `Senshinia — bouton d'urgence` dans Accessibilité. Vérifier que le statut de Senshinia indique le filtre actif.
2. Armer le test ponctuel vers un numéro personnel ; vérifier vocalement qu'il est armé ; faire un seul maintien Volume + de cinq secondes ; vérifier que seul le numéro personnel reçoit l'appel/SMS TEST.
3. Ne jamais faire le test de maintien sans test ponctuel armé ; sinon le 17 et le SMS au 114 sont déclenchés réellement.
4. Tester le double-appui écouteurs séparément : il doit ouvrir Senshin, sans déclencher le mode urgence.
5. Tester le mot « Senshin » au calme. Vérifier que la conversation s'ouvre et que le micro est réellement prêt ; l'état « conversation ouverte » n'apparaît qu'après `onReadyForSpeech`.
6. Après toute anomalie, lire Paramètres > Urgences > Historique des signaux physiques ; l'historique contient les événements Volume + et Bluetooth.

Dernière mise à jour : 22 décembre 2026.
## Fichiers source centraux

- `HeadsetButtonService.kt` — session média Bluetooth, appuis courts/double-appui pour ouvrir Senshin ; aucun maintien casque d'urgence.
- `EmergencySupport.kt` — appel au 17, SMS 114/contacts en urgence silencieuse, test ponctuel à usage unique et historique des signaux physiques téléphone/écouteurs.
- `EmergencyKeyAccessibilityService.kt` — seul raccourci d'urgence physique pris en charge : Volume + du téléphone pendant cinq secondes.
- `WakeWordService.kt` et `WakeWordModel.kt` — veille micro locale et détection « Senshin ».
- `MainActivity.kt` — commandes vocales, réglages et interfaces principales.

---
Dernière mise à jour de cette fiche : 22 décembre 2026.
