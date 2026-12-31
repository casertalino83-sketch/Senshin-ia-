## SenshinIA 1.10.28 — fiabilisation du réveil micro et retour GPS (31 décembre 2026)

- **Version source :** 1.10.28 / `versionCode 96`, branche `android-native` uniquement.
- **Mot de réveil :** les transcriptions partielles françaises courantes « une chine » et « scène chine » sont reconnues comme variantes de « Senshin », avec deux lectures partielles stables pour éviter une activation sur une seule hypothèse fluctuante.
- **Veille Vosk / AudioRecord :** si AudioRecord ne fournit plus aucune trame pendant 6 secondes, le worker libère le micro et se relance avec temporisation progressive. Le délai de reprise ne revient à une seconde qu'après réception réelle de trames PCM, pas uniquement parce que `startRecording()` a réussi.
- **Micro de conversation :** ajout d'un watchdog pour détecter les moteurs SpeechRecognizer qui ne répondent plus au démarrage, pendant une phrase ou après la fin de parole. Le moteur est recréé en cas de blocage/état BUSY. Deux reprises automatiques maximum sont permises pour une capture normale ; les démarrages de micro du transfert Assistant gardent jusqu'à cinq tentatives bornées.
- **Délais du watchdog :** 9 secondes pour confirmer le premier démarrage d'une capture issue du mot de réveil, 22 secondes pour une capture ordinaire/sans parole, 45 secondes pendant une phrase en cours et 8 secondes pour attendre le résultat après la fin de parole. Un nouveau callback invalide le watchdog précédent.
- **Retour GPS :** l'intention de revenir à l'application qui était déjà affichée reste conservée après un échec et une nouvelle détection de « Senshin » tant que l'activité Senshinia reste ouverte. Une activation manuelle du micro ou un arrêt manuel annule cette intention ; après la réponse vocale finale, Senshinia se ferme et rend la main au GPS.
- **Transfert Assistant :** le délai global de démarrage du micro est porté à 28 secondes côté VoiceInteractionService et 32 secondes côté veille, afin de laisser finir les reprises bornées.
- **Préservation :** le moteur Vosk et ses modèles, les commandes vocales, le TTS, la veille, les alertes de ronde, les bibliothèques Spotify, OAuth PKCE, le cache chiffré et les commandes média ne sont pas remplacés.
- **Build CI vérifié :** GitHub Actions #604, run `52894989919`, conclusion **success**, source `83013d4e345b2f4bf54657093963376c36847968`, branche `android-native`. `assembleDebug` et téléversement d'artefact réussis.
- **Artefact Preview :** ID `18301271261`, `senshin-ia-preview-debug-apk`, ZIP 26 835 872 octets ; SHA-256 ZIP `822c54617730a8d69ceae580d838f6d57e5cede8601fa801a85a54e6b94b8e59`.
- **APK extraite et vérifiée :** `SenshinIA-1.10.28-preview.apk`, 54 282 886 octets ; SHA-256 `c5e5817556cb65ddb4a55c8e198d7bb7ca618de840f28b597a2d2bfb7418b5b8`. Le ZIP et l'APK passent `unzip -t`, sans erreur ; le fichier extrait est reconnu comme APK Android.
- **Signature / installation :** APK Preview/debug du package `fr.senshin.ia.preview`, avec la clé de test Preview stable du projet ; conçue pour mettre à jour la Preview existante. La release signée a été ignorée, les secrets privés de signature de production n'étant pas configurés.
- **Limite de validation :** aucun test du micro physique ni du retour Waze sur le POCO X7 Pro/HyperOS n'est revendiqué à ce stade.

---

## SenshinIA 1.10.27 — garder Waze au premier plan pendant Spotify (31 décembre 2026)

- **Version source :** 1.10.27 / `versionCode 95`, branche `android-native` uniquement.
- **Correction centrale :** les commandes de lancement de playlist Spotify utilisent App Remote pour démarrer la lecture, mais ne lancent plus l'interface Spotify au premier plan. Après la confirmation vocale, SenshinIA termine son tour et rend l'écran à l'application qui était déjà ouverte (notamment Waze).
- **Cas visé :** Waze affiché → réveil Senshin → demande de lecture d'une playlist → lecture Spotify en arrière-plan via App Remote → fin de la réponse vocale → retour à Waze. Spotify ne doit plus remplacer Waze à l'écran.
- **Préservation :** le lancement distant des playlists, le cache et la bibliothèque Spotify, OAuth PKCE, la reconnaissance vocale, le mot de réveil, les commandes existantes, le TTS et les alertes de ronde restent conservés.
- **Limite :** la compilation ne prouve pas le comportement sur POCO X7 Pro/HyperOS. Vérifier en conditions réelles que le retour d'activité rend bien Waze au premier plan et que la lecture continue.
- **Build CI vérifié :** GitHub Actions #600, run `52890930791`, tentative 2, conclusion **success**, source `5422aa9f9e66141dc6e28133588d6f4e6abb1ba5`, branche `android-native`. Les étapes `Build preview APK` et `Upload artifact` ont réussi.
- **Artefact Preview :** ID `18299506095`, `senshin-ia-preview-debug-apk`, ZIP 26 838 001 octets ; SHA-256 ZIP `43bfb0c82e7b732766ae23b1ab87d5431984b5b3a0094b22ba70e36981a7f0fc`.
- **APK extraite et vérifiée :** `SenshinIA-1.10.27-preview.apk`, 54 282 886 octets ; SHA-256 `1d2b265f980a82fc00faeffe83a9e638beb3c61a030c746c9a6feb26499f2f92`. Le ZIP et l'APK passent `unzip -t`, sans erreur ; le fichier extrait est reconnu comme APK Android.
- **Signature / installation :** APK Preview/debug du package `fr.senshin.ia.preview`, avec la clé de test Preview stable du projet ; conçue pour mettre à jour la Preview existante. La release signée n'a pas été produite, les secrets privés de signature de production n'étant pas configurés.
- **Validation matérielle restante :** aucun essai réel du retour à Waze et de la lecture Spotify en arrière-plan n'a été effectué sur le POCO X7 Pro/HyperOS. Vérifier ce scénario sur le téléphone après installation.
- **Commits code/configuration :** `680702a3b3e6a40842269240e4ab9c0f73a43bfe` (correction Spotify sans ouverture de l'interface) et `ac68960e7597964501a9d57326d0684a24a4ed5a` (version 1.10.27 / versionCode 95).

---

## SenshinIA 1.10.26 — retour application et tolérance de dictée (31 décembre 2026)

- **Version source :** 1.10.26 / `versionCode 94`, package Preview `fr.senshin.ia.preview`, branche `android-native` uniquement.
- **Retour automatique à l'application précédente :** le marqueur `pendingWakeCommandShouldReturn` est désormais conservé dans MainActivity au lieu d'être consommé puis ignoré. Après la dernière réponse TTS et uniquement lorsqu'aucune précision/confirmation n'est attendue, l'activité se termine pour rendre l'écran à l'application qui était au premier plan avant le réveil (par exemple Waze ou Spotify). Les réponses multi-tours conservent l'écran jusqu'à la fin de la conversation.
- **Spotify :** après confirmation réussie du lancement d'une playlist par App Remote, Senshin prononce son résultat, ouvre explicitement l'application Spotify, puis libère son activité. Les échecs Spotify ne provoquent pas un faux succès.
- **Navigation :** l'action de navigation différée reste exécutée après l'annonce de Senshin ; la réponse vocale de résultat se termine avant le retour à l'application de navigation.
- **Reconnaissance française :** durée de silence complète portée à 15 s et silence partiel à 12 s (valeurs demandées au moteur Android, qui peut les limiter), longueur minimale de capture 1 s, jusqu'à 7 hypothèses, vocabulaire contextuel enrichi pour Waze, Google Maps, Spotify, playlists, volume, commandes de sécurité et lieux.
- **Limite de validation :** ces réglages ne garantissent pas que le moteur SpeechRecognizer ou HyperOS respectera chaque délai. Il faut tester le microphone réel et le retour Waze/Spotify sur le POCO X7 Pro. Aucun test matériel n'est revendiqué.
- **Préservation :** le service Vosk de mot de réveil, la limite de relance unique, le gardien de notification à 5 s, le TTS, les confirmations d'appel, les flux multi-tours, les sons d'alerte de ronde, Spotify OAuth PKCE, le cache chiffré et les bibliothèques restent en place.
- **Build CI :** à compléter après compilation.

---

## SenshinIA 1.10.25 — conversation persistante, relances limitées et veille séparée (28 décembre 2026)

- **Version source :** 1.10.25 / `versionCode 93`, package Preview `fr.senshin.ia.preview`, branche `android-native` uniquement.
- **Interface persistante :** après le mot de réveil « Senshin », MainActivity ne se ferme plus automatiquement après une commande. Les commandes finies ramènent uniquement le microphone à la veille du mot de réveil ; Senshinia reste à l'écran.
- **Microphone de conversation distinct du réveil :** le bouton de l'écran d'accueil arrête la conversation en cours, invalide les relances différées et rend la main au service qui écoute « Senshin ». Il ne désactive ni ne réécrit le réglage permanent du mode réveil. Seul l'interrupteur « Écoute du mot Senshin » dans les paramètres désactive ce mode.
- **Anti-boucle SpeechRecognizer :** les erreurs de silence, absence de résultat, moteur occupé et échec de démarrage n'entraînent plus une boucle infinie. Une seule relance automatique est autorisée par capture ; en cas de nouvel échec, l'application conserve son écran, préserve les précisions en attente et revient à la veille du mot « Senshin ».
- **Conversations multi-tours :** une demande nécessitant une réponse garde son état. Si l'écoute expire malgré l'unique reprise, dire « Senshin » permet de reprendre la réponse sans perdre la demande en attente.
- **Notification :** surveillance de présence et tentative de restauration maintenues toutes les 5 secondes dans `WakeWordService`, y compris quand le détecteur est temporairement en pause pour transférer le micro à la conversation. La restauration reste soumise aux notifications/canal autorisés par Android.
- **Préservation :** Vosk, alias du mot de réveil, services Assistant Android, sons d'alerte de ronde, Spotify App Remote, OAuth PKCE, cache chiffré, bibliothèques et commandes existantes sont conservés.
- **Build vérifié :** GitHub Actions #593, run `52261484586`, conclusion **success**, source `73bc5236a8fc0ab4f60d3e96f0605672db8c8b74`, branche `android-native`. `assembleDebug` et téléversement de l'artefact réussis.
- **Artefact Preview :** ID `18035738229`, `senshin-ia-preview-debug-apk`, ZIP 26 836 864 octets ; SHA-256 ZIP `f4946e32f1e72b38a60688a3a722985f24904c03bd4ae69451be100c44945be7`.
- **APK extraite et vérifiée :** `SenshinIA-1.10.25-preview.apk`, 54 282 886 octets ; SHA-256 `4e59fcf3a6be9afd34ffa9de4cfa1b8e9c8a0914cb4e4567787b4c72939e5e17`. Le ZIP et l'APK passent `unzip -t`, sans erreur ; fichier reconnu comme APK Android.
- **Release signée :** non produite, les secrets privés de signature de production ne sont pas configurés. La livraison est l'APK Preview/debug.
- **Validation matérielle restante :** aucun essai réel du maintien de l'interface, de la limitation des relances micro, du maintien du réveil après arrêt de la conversation ou de la notification sur POCO X7 Pro/HyperOS n'est revendiqué.

---

## SenshinIA 1.10.24 — conversations vocales multi-tours et surveillance notification (28 décembre 2026)

- **Version source :** 1.10.24 / `versionCode 92`, package Preview `fr.senshin.ia.preview`, branche `android-native` uniquement.
- **Questions de précision :** lorsqu'une réponse vocale de Senshinia se termine par une question, le dialogue reste explicitement en attente. Le microphone de conversation est réarmé après le TTS ; la réponse suivante est traitée avant toute fermeture ou retour à Waze. Cela couvre les questions génériques comme « oui, quelle musique ? », en plus des flux dédiés déjà suivis (appel, agenda, contact).
- **Bouton d'arrêt de la voix :** arrêter le TTS n'est plus interprété comme une commande de fermeture. Si une réponse est encore attendue, l'écoute reprend ; sinon Senshinia reste affichée et remet le mot de réveil en veille.
- **Notification de réveil :** le service vérifie sa présence toutes les 5 secondes. Si elle a disparu, il la republie comme notification persistante du service micro. La restauration respecte les notifications et le canal activés par Android ; elle ne peut pas forcer une notification si l'utilisateur les a désactivées.
- **Préservation :** le moteur Vosk et ses alias, SpeechRecognizer, les services Assistant Android, les sons d'alerte de ronde, Spotify App Remote, OAuth PKCE, la bibliothèque et le cache chiffré sont conservés.
- **Build vérifié :** GitHub Actions #590, run `52247716703`, conclusion **success**, source `4f2c88ae09ab1a273204b6236f36a09617aa2ad2`, branche `android-native`. `assembleDebug` et téléversement de l'artefact réussis.
- **Artefact Preview :** ID `18030292701`, `senshin-ia-preview-debug-apk`, ZIP 26 837 810 octets ; SHA-256 ZIP `a6a1dfe427b5647169c0c126cc8981904c503a75f3fdecc3b00646830a3cf508`.
- **APK extraite et vérifiée :** `SenshinIA-1.10.24-preview.apk`, 54 282 886 octets ; SHA-256 `6d0b9a04c99f6811e07abc722e83ec8327fe3f0aea3c10270b0038441e663c89`. Le ZIP et l'APK passent `unzip -t`, sans erreur ; fichier reconnu comme APK Android.
- **Release signée :** non produite, les secrets privés de signature de production ne sont pas configurés. La livraison est l'APK Preview/debug.
- **Validation matérielle restante :** aucun essai réel du dialogue vocal multi-tours, du bouton d'arrêt de la voix, de la notification toutes les 5 secondes ou du retour Waze sur POCO X7 Pro/HyperOS n'est revendiqué.
- **Retour navigation :** une fois la dernière réponse terminée et aucune question/confirmation en attente, le mécanisme de retour automatique à l'application précédente (Waze typiquement) reste actif.

---

## 1.10.23 — contrôle vocal du volume et GPS

- [x] Reconnaître la hausse et la baisse du volume musical en trois intensités avec plusieurs formulations naturelles.
- [x] Modifier uniquement le flux `STREAM_MUSIC` et afficher l'indicateur natif Android.
- [x] Faire suivre la réponse média par le retour automatique à l'application précédente après TTS, via le mécanisme de réveil à usage unique déjà présent.
- **Build validé :** GitHub Actions #588 / run `52243726774`, conclusion **success**, commit source `232bf30a6bee455f29d9e6fe6f872482dc6616bc`.
- **APK Preview :** artifact ID `18030040637`, ZIP SHA-256 `8965e1d50def5cbc9dd250901d7c8ee6bf7d737a8a9c045e079f7fdba9fd1601`, APK SHA-256 `908f7bbb5f9d81d716a08a58a8c4a24677b751fd858d3c46427e4aba676b0156`. Les archives passent `unzip -t`.
- [ ] Tester sur POCO X7 Pro/HyperOS : niveau léger/moyen/fort à la hausse et à la baisse, bornes minimum/maximum, volume sur haut-parleur et Bluetooth.
- [ ] Tester depuis Waze : réveil Senshin, commande volume, « morceau suivant », lancement d'une playlist, puis retour effectif à Waze sans manipulation.
- [ ] Continuer séparément l'étude d'une vraie fenêtre flottante/Picture-in-Picture ; elle n'est pas livrée dans 1.10.23. Le premier consentement Spotify App Remote peut afficher l'écran Spotify si l'autorisation n'a pas encore été donnée.

---

## SenshinIA 1.10.22 — APK Preview compilée et vérifiée (28 décembre 2026)

- **Version :** 1.10.22 / `versionCode 90`, package `fr.senshin.ia.preview`.
- **Correctif livré :** `SpotifyRemotePlayback` conserve maintenant l'Activity visible de SenshinIA jusqu'à `SpotifyAppRemote.connect(activity, ...)`. Le pont ne convertit plus le contexte en `applicationContext` avant la connexion. Le retour au Looper principal est conservé et la fenêtre doit avoir le focus avant le lancement du flux d'autorisation Spotify.
- **Commit contenant le code compilé :** `1746feb5c4526c94e868f482d6de675cc4de39f3`, branche `android-native`.
- **GitHub Actions #585 :** run `52239129602`, conclusion `success`; SDK Spotify téléchargé, certificat Preview contrôlé, `assembleDebug` réussi et artefact téléversé.
- **Artefact :** ID `18026059225`, `senshin-ia-preview-debug-apk`, ZIP de 26 827 243 octets ; SHA-256 ZIP `139106a1a8a24403308103574f45da20eea7a566d24a6ed47cce7a7676b6961e`.
- **APK extraite :** `SenshinIA-1.10.22-preview.apk`, 54 266 502 octets ; SHA-256 `c2d661a511216b8c551c21e6b75712b252cc26400ec51d98d508ca3a12ee0494`. Archive et APK contrôlées avec `unzip -t`, aucune erreur d'intégrité ; fichier reconnu comme APK Android.
- **Signature Preview :** SHA-1 `9B:DD:9F:E5:4C:97:F8:5D:9C:E6:76:9D:B3:1D:38:14:2A:42:AA:4E`, SHA-256 `DF:05:2C:43:B4:1E:4E:30:C0:03:1B:58:16:68:75:FE:12:97:BA:E9:D9:7B:FB:0C:EC:2D:64:E8:E2:C8:51:78`. Package et certificat Preview inchangés : mise à jour par-dessus la Preview existante.
- **Release signée :** non produite, secrets privés de signature absents ; cette livraison est l'APK Preview/debug.
- **Limite de validation :** compilation et intégrité vérifiées ; le lancement réel de la playlist reste à confirmer par essai vocal sur le POCO X7 Pro. La reconnaissance vocale, le mot de réveil, les sons et les alertes de ronde n'ont pas été modifiés.
- **Test utilisateur :** installer par-dessus la Preview existante sans la désinstaller, ouvrir SenshinIA au premier plan puis dire : « Calme, lance ma playlist [nom de la playlist] ». Accepter un éventuel écran d'autorisation Spotify.
- **Source de vérité :** dépôt `casertalino83-sketch/Senshin-ia-`, branche `android-native` uniquement ; ne jamais modifier `main`.

---

## Correction de compilation 1.10.22 — garde-fou Activity

- La première CI (#584) a signalé un accès `lifecycle` indisponible sur le type générique Android `Activity`.
- Contrôle remplacé par `Activity.hasWindowFocus()`, qui vérifie que la fenêtre de SenshinIA possède bien le focus sans introduire de dépendance.
- Le correctif essentiel est inchangé : ne plus remplacer l'Activity par `applicationContext` et appeler `SpotifyAppRemote.connect(activity, ...)` sur le Looper principal.
- Nouvelle compilation CI en attente ; aucun APK n'est déclaré disponible à ce stade.

---

## Correctif demandé — lancement playlist Spotify par App Remote (28 décembre 2026)

- Retour utilisateur sur SenshinIA 1.10.21 : synchronisation OK (27 playlists), lecture toujours bloquée au timeout App Remote de 25 secondes.
- Cause trouvée : perte du contexte Activity au profit de `applicationContext` au moment de `SpotifyAppRemote.connect`, ce qui peut faire échouer le lancement de l'écran d'autorisation interne sur Android récent.
- Correctif 1.10.22 : conserver l'Activity réelle, exiger son état RESUMED avant l'appel SDK, appeler App Remote depuis le Looper principal et garder `showAuthView(true)` pour le consentement `app-remote-control`.
- Test physique obligatoire restant : lancer « Calme, lance ma playlist » sur POCO X7 Pro ; observer qu'un écran d'autorisation Spotify apparaît si nécessaire, puis que la lecture démarre. Ne pas déclarer la lecture validée sur la seule compilation.
- Reconnaissance vocale, mot de réveil et sons hors périmètre, inchangés.

---

## Validation CI 1.10.14 — APK preview compilée et vérifiée (28 décembre 2026)

- Commit source : `10df6d6cfa6cbbcba59c4d8fb0136b3ea0b3e24a`.
- GitHub Actions #496, run `52216717897` : conclusion `success` ; étape `Build preview APK` réussie et artefact téléversé. [Voir la CI](https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/52216717897).
- Artefact `senshin-ia-preview-debug-apk`, ID `18018417881`, archive ZIP `26 658 312` octets.
- SHA-256 de l'archive ZIP : `04dbc91f4c1e8000482f5fe18303fc5c2ffe3f2ea6d313223b1ce59fc75af955`.
- APK extraite : `app-debug.apk`, taille `54 102 390` octets ; SHA-256 `75ff58b8d371c42f9716beeff2886b005f503ffb63858c2089e077d859e74cc8`.
- Contrôle `unzip -t` réussi ; aucun défaut d'intégrité détecté. Le fichier extrait est reconnu comme paquet Android.
- Préversion/debug uniquement ; le build Release signé et son téléversement ont été ignorés dans ce workflow. Ne pas confondre cette APK preview avec une version Release signée.
- Limite : la compilation et l'intégrité de l'APK sont vérifiées ; le routage des contacts, les négations vocales, la confirmation et les appels réels restent à essayer sur le POCO X7 Pro/HyperOS. Aucun test matériel n'est revendiqué.
- `SENSHINIA_START_HERE.md` reste le fichier canonique au même nom et au même chemin.

---

## Appels — priorité aux contacts et protection des négations (28 décembre 2026)

- Corriger l'ordre de routage : rechercher d'abord une correspondance dans les contacts enregistrés, avant de classer les mots « police », « gendarmerie », « forces de l'ordre » et autres termes comme appels d'urgence.
- Ne pas déclencher ni proposer un appel à partir d'une phrase négative (« je ne peux pas appeler X », « je ne veux pas appeler X », « je n'aime pas les forces de l'ordre »).
- Reconnaître des formulations positives naturelles supplémentaires sans convertir les négations en commandes.
- Conserver la reprise automatique de la commande quand l'autorisation READ_CONTACTS vient d'être accordée.
- Critères de test : contact nommé « Police municipale » ou « Gendarmerie » ; contact ordinaire ; « appelle les forces de l'ordre » sans contact correspondant ; « je n'aime pas les forces de l'ordre » ; « je ne peux pas appeler Anna » ; « est-ce que tu peux appeler Anna » ; accord/refus de l'autorisation Contacts ; confirmation oui/non.
- L'appel reste soumis à confirmation vocale et les numéros de secours sont confiés au composeur Android.
- Version source 1.10.14 / code 82 ; CI #496 réussie et APK preview vérifiée. Essai POCO X7 Pro encore requis.

---

## Validation CI 1.10.13 — APK preview compilée et vérifiée (28 décembre 2026)

- Commit source : `b9477ef41f84627ce9104a9fb4d5f20cf4870a10`.
- GitHub Actions #494, run `52214434041` : conclusion `success`; `assembleDebug` et téléversement de l'artefact réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `18017697401`, archive ZIP `26 656 923` octets.
- SHA-256 de l'archive ZIP : `0f92628bd3de48908c2bdd670cc604bf3edc4a6e4c944d610be15c2ec41618e9`.
- APK extraite : `app-debug.apk`, taille `54 102 390` octets ; SHA-256 `a2d061f4d8370b6b69f1811e2b947ea100fa0e38128ad25f9a0d67442ba12a61`.
- Contrôle `unzip -t` réussi ; aucune erreur d'intégrité dans l'archive.
- Préversion/debug uniquement ; build release signée ignorée, secrets privés de signature non disponibles.
- Limite : la compilation et l'intégrité de l'APK sont vérifiées ; le nouveau parcours « Senshin » → annonce TTS « Je t'écoute » → commande fraîche et la résolution du contact Shenzhen doivent encore être testés physiquement sur le POCO X7 Pro. Le mot de réveil écran éteint sous HyperOS reste non garanti ; le double appui de l'écouteur est le repli.
- `SENSHINIA_START_HERE.md` reste le fichier de reprise fixe et canonique, au même nom et au même chemin.

---

## Senshinia 1.10.13 — réveil isolé, annonce vocale avant la commande, correction d'appel Shenzhen (28 décembre 2026)

- **Problème de fond corrigé :** Vosk pouvait détecter le début de « Senshin », puis transcrire la phrase complète avec un autre texte. L'ancien code mélangeait alors le marqueur de réveil et cette transcription, puis pouvait transmettre la phrase parasite à `processMessage()` et à l'IA. C'est la cause du message non sollicité « Scène chinoise. Que souhaites-tu savoir ? ».
- **Nouvelle frontière entre les deux moteurs :** `WakeWordService` est maintenant un détecteur de mot de réveil uniquement. Dès qu'il reconnaît « Senshin » dans une hypothèse partielle, il arrête/libère son `AudioRecord` et demande l'ouverture de l'assistant avec une chaîne de commande vide. Si le mot n'est reconnu qu'au résultat final, le même transfert à commande vide est utilisé. Aucune transcription Vosk n'est transmise comme question, commande ou alternative IA.
- **Capture à deux temps :** après le transfert du micro, `MainActivity` attend la libération confirmée du microphone Vosk, prononce à voix haute **« Je t'écoute. »**, puis démarre seulement ensuite `SpeechRecognizer`. La voix d'annonce de Senshinia ne peut donc pas être enregistrée comme commande. Même séquence pour le bouton/écouteur, les reprises de reconnaissance et les vrais dialogues multi-étapes.
- **Signal sonore :** le signal court d'acquittement n'est qu'un secours si le moteur TTS ne peut pas prononcer l'annonce ou ne termine pas son utterance. Il n'y a pas de bip téléphonique à chaque transfert : le retour principal attendu est la voix « Je t'écoute. ». Le statut visuel passe à « MICRO ACTIF — PARLE MAINTENANT » quand Android confirme `onReadyForSpeech`.
- **Commande simple :** une demande reconnue est traitée une seule fois ; après sa réponse, la capture de commande s'arrête. Le détecteur Vosk peut reprendre séparément si le mode réveil a été explicitement activé. Les confirmations d'appel et les flux multi-étapes conservent une nouvelle annonce « Je t'écoute » avant la réponse attendue.
- **Appel de Shenzhen :** les formulations « je veux appeler… », « je voudrais appeler… », « appelle… » et leurs variantes sont normalisées vers l'intention d'appel. Dans ce seul contexte d'appel, si l'ASR écrit « scène chinoise », « la scène chinoise » ou « une scène chinoise », Senshinia peut rechercher le contact enregistré exactement comme **Shenzhen** dans le répertoire. Cette correction n'est ajoutée à aucune liste de mots de réveil et ne sert jamais de sujet pour l'IA. Le contact doit réellement exister ; `requestCall()` demande encore une confirmation vocale « oui/non » avant l'appel. Aucun appel n'est lancé sans confirmation.
- **Verrouillage et arrière-plan :** le code PIN/schéma Android n'est ni retiré ni contourné. Le fonctionnement du mot de réveil écran éteint sur POCO X7 Pro/HyperOS reste non garanti sans essai physique ; le double appui de l'écouteur est le repli si HyperOS suspend le service.
- **Règle d'utilisation :** dire **« Senshin »**, attendre l'annonce **« Je t'écoute »**, puis donner la commande, par exemple **« Appelle Shenzhen »**. Le modèle de réveil et le modèle de commande ne doivent pas écouter le même audio.
- **Point de reprise permanent :** `SENSHINIA_START_HERE.md` garde strictement son nom et son chemin. L'historique est ajouté au même fichier et aux journaux déjà existants.
- **Version 1.10.13 / versionCode 81**, branche `android-native`. GitHub Actions #494 réussie, APK preview compilée et vérifiée. Le fonctionnement réel du nouveau parcours vocal doit encore être essayé sur POCO X7 Pro/HyperOS ; aucun test matériel n'est revendiqué.

---

## Senshinia 1.10.12 — correction de la régression « scène chinoise » et restauration du bip (28 décembre 2026)

- **Régression reconnue et cause précise :** la version 1.10.11 avait ajouté explicitement « scène chinoise » dans `fastPartialWakeAliases`, `observedMisrecognitions`, `extractCommandAfterWake()` et le filtre de MainActivity. C'était une erreur : l'ASR interprète « Senshin » comme « scène chinoise », la variante était alors acceptée comme mot de réveil et les mots parasites qui suivaient pouvaient être transmis à l'IA comme commande. Cette variante est maintenant supprimée de tous les fichiers exécutables.
- **Retour au comportement antérieur :** les listes de réveil reviennent au jeu d'alias qui existait avant le patch 1.10.11 ; aucun alias « scène chinoise » n'est accepté. Les noms directs « Senshin », « Senshine », « Senshinia » et les variantes phonétiques précédemment présentes restent inchangés.
- **Protection de la commande :** le filtre de MainActivity n'interprète plus « scène chinoise » comme un mot de réveil isolé. Le préfixe correspondant a également été retiré du coupe-préfixe Vosk. L'expression n'est ni transmise artificiellement ni retirée d'une vraie commande.
- **Bip micro manuel :** remplacement du flux `STREAM_SYSTEM` (non audible avec certains réglages HyperOS) par `STREAM_MUSIC`, volume relatif 55 ; un seul bip de 95 ms est joué après `SpeechRecognizer.onReadyForSpeech`, donc après confirmation d'ouverture du microphone.
- **Bip micro après « Senshin » :** restauration d'un seul bip de même type depuis `WakeWordService` au moment où Vosk détecte le mot et ouvre la fenêtre où il attend la commande. Le chemin Vosk capture ensuite la première commande lui-même ; il ne redémarre pas SpeechRecognizer pour cette première phrase, donc pas de double bip.
- **Corrections précédentes conservées :** fenêtre Assistant système masquée au profit de l'interface Senshinia ; verrouillage PIN Android conservé ; capture de commande à un tour ; arrêt de SpeechRecognizer après une réponse simple ; veille Vosk uniquement lorsque le mode réveil est activé ; dialogues multi-étapes inchangés.
- **Écran éteint :** la limite POCO X7 Pro/HyperOS reste non garantie. Le double appui de l'écouteur reste la méthode de repli quand l'écran est noir. Ne pas annoncer le mot de réveil écran éteint comme fiable avant essai matériel.
- **Point de reprise permanent :** `SENSHINIA_START_HERE.md` garde exactement le même chemin et le même nom. Ne pas le renommer, le remplacer ou créer un nouveau point de reprise.
- **Version 1.10.12 / versionCode 80**, branche `android-native`. Build CI à venir. Aucun test matériel POCO X7 Pro/HyperOS n'est revendiqué.

---

## Validation CI 1.10.11 — APK preview compilée et vérifiée (28 décembre 2026)

- Commit source : `db42d6b51eeaa6ff791de6f4d942caa46f053376`.
- GitHub Actions #491, run `52210487945` : conclusion `success`; `assembleDebug` et téléversement de l'artefact réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `18015607501`, archive ZIP `26 656 069` octets.
- SHA-256 de l'archive ZIP : `4256a577d65d8b6df0b7821d73311fdeaf02a345d0943d6bfcb6cf0e2f6783d4`.
- APK extraite : `app-debug.apk`, taille `54 102 390` octets ; SHA-256 `5536b0b86414d086e5269dd3225c4fd1e6b6f08a316efbeda31c4551ea906605`.
- Contrôle `unzip -t` réussi ; aucune erreur d'intégrité dans l'archive ZIP.
- Preview/debug uniquement ; build release signé ignoré.
- Limite : la compilation et l'intégrité de l'APK sont vérifiées ; le filtrage réel de « scène chinoise », le signal sonore et la reconnaissance après réveil doivent encore être essayés sur le POCO X7 Pro. Le réveil écran éteint avec le mot « Senshin » n'est pas garanti sur HyperOS ; le double appui des écouteurs est le chemin recommandé.
- `SENSHINIA_START_HERE.md` reste le fichier de reprise fixe et canonique, au même nom et au même chemin.

---

## Senshinia 1.10.11 — correction de « scène chinoise », un seul bip et vraie attente de commande (28 décembre 2026)

- **Cause racine observée :** lorsque l'utilisateur prononce « Senshin », la reconnaissance Vosk ou SpeechRecognizer peut transcrire le mot en « scène chinoise ». Cette graphie était acceptée dans certains cas phonétiques mais n'était pas systématiquement retirée par `extractCommandAfterWake()`. Elle pouvait être transmise à `MainActivity` comme première commande, puis traitée par l'IA comme une question réelle.
- **Correction Vosk :** « scène chinoise », « la scène chinoise » et « une scène chinoise » font maintenant partie des transcriptions de réveil reconnues. Le préfixe est supprimé avant l'extraction de la commande ; si aucun mot ne suit, la commande reste vide. Vosk attend alors la vraie demande dans la fenêtre déjà prévue, au lieu de demander à l'IA ce que signifie « scène chinoise ».
- **Garde-fou conversation :** si SpeechRecognizer récupère encore le résidu phonétique isolé du mot de réveil après le transfert du micro, MainActivity le filtre et ne l'envoie jamais à `latestProcessMessage()`. Elle relance une capture courte, avec un nombre de reprises limité, pour laisser l'utilisateur prononcer sa commande. Une vraie phrase qui suit le mot de réveil n'est pas filtrée.
- **Son :** retrait des deux bips ajoutés dans le service Vosk. Il ne reste qu'un bip système bref (110 ms), de type signal de dictée, émis par MainActivity uniquement après `SpeechRecognizer.onReadyForSpeech`, donc après confirmation que le microphone conversationnel est effectivement prêt. Ce n'est pas une copie du son propriétaire de Gboard ; c'est un bip système Android simple et unique.
- **Écran éteint / HyperOS :** aucun correctif logiciel ne peut garantir que le firmware POCO/HyperOS conserve le service microphone en permanence ou autorise chaque réveil lorsque l'écran est noir. Android impose des prérequis aux services microphone et HyperOS ajoute sa propre gestion d'autostart/arrière-plan. Le service existant reste disponible au mieux, mais le mot « Senshin » écran éteint est explicitement **non garanti / non validé**. Le double appui de l'écouteur reste le chemin recommandé et le repli fiable lorsque l'écran est éteint. Ne pas annoncer que l'écran éteint est corrigé sans essai réel.
- **Verrouillage :** aucun accès au code PIN, schéma ou mot de passe n'est ajouté. Aucun contournement du verrou Android.
- **Point de reprise permanent :** `SENSHINIA_START_HERE.md` garde exactement le même nom et le même chemin. L'historique est ajouté au même fichier ; ne pas créer un fichier de reprise de remplacement.
- **Version 1.10.11 / versionCode 79**, branche `android-native`. GitHub Actions #491 réussie, APK preview compilée et vérifiée. Le fonctionnement réel du mot de réveil reste à tester sur POCO X7 Pro/HyperOS ; écran éteint non garanti, double appui écouteur recommandé.

---

## Validation CI 1.10.10 — APK preview compilée et vérifiée (28 décembre 2026)

- Commit source compilé : `2f8b75ffb30d6db3823a0e6c1cad16f8974fcab6`.
- GitHub Actions #489, run `52209241633` : conclusion `success`; `assembleDebug` et téléversement de l'artefact réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `18015920997`, taille de l'archive `26 656 063` octets.
- SHA-256 de l'archive ZIP : `40e7d98b1c99e97410aa741e87d9ebd699d6a187d72a277dd6840534ba366c35`.
- APK extraite : `app-debug.apk`, taille `54 102 386` octets ; SHA-256 `0303f73135d4b3c94e5aa59de6b6ba2a1d614fc31d6ae7530c8d6b15ccb2a1c8`.
- Contrôle `unzip -t` réussi ; aucune erreur d'intégrité dans l'archive.
- Préversion debug uniquement. Build release signée ignoré car les secrets privés de signature ne sont pas configurés.
- Limite : la compilation et l'intégrité de l'APK sont vérifiées ; l'ouverture écran éteint/verrouillé, la vraie sortie des deux bips et le comportement micro doivent encore être testés physiquement sur POCO X7 Pro/HyperOS. Aucun test matériel n'est revendiqué.
- `SENSHINIA_START_HERE.md` reste le fichier de reprise fixe et canonique ; son nom et son chemin sont inchangés.

---

## Senshinia 1.10.10 — écran Assistant normal, signal micro et capture à un tour (28 décembre 2026)

- **Point de reprise permanent :** `SENSHINIA_START_HERE.md` reste le fichier d'entrée canonique du dépôt. Son chemin et son nom ne doivent jamais être modifiés ou remplacés. Tous les nouveaux historiques sont ajoutés en tête de ce même fichier et des journaux existants. Ne pas créer un nouveau fichier de continuité pour contourner cette règle.
- **Panneau écran verrouillé supprimé :** le faux panneau personnalisé « SENSHINIA — Écran verrouillé • Senshinia s'ouvre… » a été retiré de `SenshinVoiceInteractionSessionService`. La session Android reste seulement la passerelle officielle vers `MainActivity`, mais désactive sa propre fenêtre avec `setUiEnabled(false)` dans `onPrepareShow()`, exactement comme recommandé lorsque l'on utilise `startAssistantActivity()`.
- **Écran normal et verrouillage conservé :** `MainActivity` continue d'utiliser `showWhenLocked=true` et `turnScreenOn=true`. Le code PIN, le schéma ou le mot de passe de l'appareil ne sont pas supprimés, contournés ni validés par Senshinia. Android reste propriétaire du verrouillage ; l'activité de l'assistant est affichée au-dessus de l'écran verrouillé.
- **Deux bips au bon moment :** un double bip court est joué quand Vosk a réellement détecté « Senshin » et ouvre la fenêtre de capture de la première commande. Pour les démarrages manuels/Assistant où `SpeechRecognizer` prend le micro, le double bip n'est joué qu'à `onReadyForSpeech`, donc après confirmation du moteur que le microphone est prêt. L'écran d'accueil affiche « MICRO ACTIF — PARLE MAINTENANT » et le service met à jour sa notification.
- **Question-réponse à un tour :** dès qu'une phrase complète a été reçue, le moteur complet de commande n'est plus réactivé par défaut après la réponse TTS. Les erreurs de silence/résultat vide arrêtent également la capture simple au lieu de recommencer à l'infini.
- **Vrais dialogues conservés :** les confirmations d'appel oui/non, les étapes de l'agenda, les contacts/permissions en attente et la préparation du test physique continuent d'écouter uniquement lorsqu'une réponse est réellement attendue.
- **Veille distincte :** si le mode réveil a été activé par l'utilisateur, le petit service Vosk reprend après la réponse pour attendre le prochain « Senshin ». Cela n'est pas la boucle SpeechRecognizer qui écoute sans arrêt après chaque question ; si le mode réveil est désactivé, aucun de ces deux moteurs ne reste en veille.
- **Retour après réveil en arrière-plan :** après une commande simple déclenchée depuis une autre application ou l'écran verrouillé, Senshinia répond puis ferme son activité Assistant pour rendre la main à l'application précédente. Lorsqu'elle était déjà au premier plan, elle reste ouverte.
- **Version 1.10.10 / versionCode 78**, branche `android-native`. GitHub Actions #489 réussie, APK preview compilée et vérifiée. Le test physique de l'écran éteint, du son et de la reprise du micro reste à effectuer sur le POCO X7 Pro/HyperOS ; aucun résultat matériel n'est revendiqué.

---

## Validation CI 1.10.2 — APK preview compilée (27 décembre 2026)

- Commit source : `286789065e2f83ba0a4b24ffe7f591146ead6334`.
- GitHub Actions #464, run `52070126023` : conclusion build `success`; `assembleDebug` et téléversement d'artefact réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `17960446681`, archive `senshinia-1.10.2-preview.zip`.
- APK extraite : 54 036 774 octets ; SHA-256 `4627d89ff821b660a37cd98bbe4714c1ee6775291eda4505a6957f3899fb3d7b`.
- Archive ZIP SHA-256 : `97fd5291c1ce07b297aa320f5982cc6786f66cb165d1137f514cffd1b8370038`.
- Release signée ignorée (secrets privés de signature non configurés).
- Limite : compilation vérifiée ; réveil écran éteint, insertion agenda et gestion réelle de fichiers restent à essayer sur POCO X7 Pro/HyperOS.

---

## 1.10.2 — correction du build

- [x] Restaurer `pauseAllActiveMedia` uniquement pour `EmergencySupport` (urgence/test physique).
- [x] Garder la pause vocale automatique supprimée de tous les chemins normaux.
- [ ] Relancer `assembleDebug` et tester sur POCO X7 Pro.

## Lot 1.10.2 — changements source (27 décembre 2026)

- [x] Forcer le compte Google Agenda `casertalino83@gmail.com`, supprimer le sélecteur vocal multi-comptes et filtrer aussi la lecture d'agenda du jour.
- [x] Supprimer la pause automatique liée à la détection vocale, au début de la parole et à la fin de la voix TTS.
- [x] Découpler le service de réveil des profils/événements de route Bluetooth ; micro de téléphone dédié, RMS uniquement comme diagnostic écran éteint.
- [x] Ajouter l'écran intégré de gestion des enregistrements.
- [ ] Compiler via GitHub Actions.
- [ ] Tester sur POCO X7 Pro : écran éteint, mot « Senshin », dictaphone démarrage/arrêt, liste/lecture/suppression, rendez-vous dans le compte demandé.

## CI 1.10.1 — compilation preview réussie (27 décembre 2026)

- Commit source compilé : `eb416147fc8b041507b069f2d04a7302a3a8b22a`.
- GitHub Actions : exécution #461, run ID `52067802250`, conclusion `success`.
- `assembleDebug` et téléversement de l'APK preview réussis.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17958588495`, 26 591 921 octets (archive ZIP).
- APK extraite : 54 036 774 octets ; SHA-256 `376b8d4312ec07f0c45f25a279463e6303e2475150d567efccfcd5f3999f0e04`.
- Release signée ignorée : secrets privés de signature non configurés.
- Limite : compilation vérifiée ; aucun essai physique POCO X7 Pro/HyperOS n'est revendiqué.

---

## Lot 1.10.1 — modifications source (27 décembre 2026)

- [x] Brancher le service MediaRecorder interne sur « Senshin, enregistre » et déclarer le service microphone au premier plan.
- [x] Corriger la séquence MediaRecorder ; sauvegarder sous Musique/Senshinia et fournir Arrêter dans la notification.
- [x] Le double appui des écouteurs arrête maintenant l'enregistrement interne.
- [x] Conserver AudioRecord lors des transitions écran OFF/ON et lire en non-bloquant.
- [x] Corriger le contrôle Bluetooth lorsque HyperOS omet le sink A2DP d'AudioManager ; VAD PCM plus sensible.
- [x] Ajouter liste/sélection persistante des calendriers Google pour éviter le compte/calendrier choisi arbitrairement.
- [ ] Examiner la photo de l'agenda cible annoncée par l'utilisateur.
- [ ] Compiler via CI et tester sur le POCO X7 Pro ; compilation seule ne valide pas les comportements matériels.

## Signalement terrain — 27 décembre 2026 (à traiter en priorité)

Retour utilisateur :
- L'agenda ne fonctionne toujours pas ; capture de l'agenda cible à venir.
- La pause automatique à la voix ne se déclenche toujours pas.
- Le mot de réveil marche écran allumé, mais plus écran éteint.
- Le Dictaphone OEM s'ouvre, mais l'enregistrement ne démarre pas.

Diagnostic source :
- Agenda : insertion dans un calendrier Google filtré par visibilité, droits et synchronisation. Ne pas retoucher le calendrier cible avant d'avoir examiné la capture.
- Pause : validation Bluetooth stricte sur l'alias exact « écouteurs sport » et unicité de la sortie audio ; aucun MEDIA_PAUSE en cas d'échec.
- Réveil : chemin VoiceInteraction + service micro au premier plan + PARTIAL_WAKE_LOCK + recréation d'AudioRecord aux transitions écran. Le résultat écran éteint est négatif sur l'appareil réel ; exploiter le RMS et les logs.
- Dictaphone : MainActivity lance l'application OEM avec RECORD_SOUND_ACTION et l'accessibilité tente de cliquer Enregistrer. Le service interne SenshinRecorderService existe mais n'est pas déclaré dans le manifeste et n'est pas appelé.

Actions suivantes : analyser la capture d'agenda, identifier l'étape exacte de chaque échec depuis les notifications/journaux, corriger les quatre flux, puis livrer uniquement après demande explicite et test POCO X7 Pro. La compilation seule ne valide aucun de ces comportements.

---

## Senshinia 1.10.0 — agenda Google ciblé, Dictaphone Xiaomi auto-démarré, veille écran éteint (27 décembre 2026)

- **Version :** 1.10.0 / `versionCode 68`, branche exclusive `android-native`.
- **Google Agenda :** sélection limitée aux calendriers Google visibles, modifiables et synchronisés (`SYNC_EVENTS=1`). Le nom du compte Google est journalisé et affiché dans le résultat. Après insertion, Senshinia relit l'événement (identifiant, calendrier, titre, début et fin), demande la synchronisation du compte Google, puis recherche l'occurrence dans `CalendarContract.Instances` — la vue étendue utilisée par les écrans de calendrier jour/semaine. Le message distingue désormais « vérifié et visible » et « enregistré mais pas encore visible ». Le compte doit fournir un `ACCOUNT_NAME` pour demander explicitement sa synchronisation.
- **Dictaphone Xiaomi :** l'application Xiaomi native reste l'enregistreur. Senshinia résout le paquet précis qui répond à `RECORD_SOUND_ACTION`, le mémorise et l'utilise pour filtrer les événements d'accessibilité. Le service d'accessibilité recherche le bouton Enregistrer par texte, description, identifiant de ressource et nœuds non importants ; il gère également les contrôles Pause/Arrêter pour savoir si la capture a commencé. Jusqu'à 12 tentatives sont effectuées. Si l'interface Xiaomi ne rend aucun bouton accessible, une notification demande un seul appui manuel sur le bouton rouge plutôt que de prétendre enregistrer.
- **Conflit de microphones :** Vosk ne redémarre jamais 900 ms après l'ouverture du Dictaphone. Le service de veille reste arrêté jusqu'au retour de l'activité Dictaphone ; la confirmation vocale est prononcée avant reprise. Le double appui des écouteurs pendant l'enregistrement demande l'action Arrêter au lieu de créer une seconde session micro.
- **Réveil écran éteint :** la session VoiceInteraction reste éveillée jusqu'à l'accusé de réception réel de MainActivity. Le délai fixe de 500 ms qui masquait la session avant la confirmation est supprimé ; un watchdog de 6 secondes évite de la laisser affichée indéfiniment. Le service de veille surveille les transitions écran éteint/allumé et recrée AudioRecord à chaque transition ; écran éteint, la notification affiche périodiquement le niveau RMS réellement lu pour diagnostiquer si le microphone reçoit du signal.
- **Pause à la voix :** l'identification Bluetooth accepte maintenant un repli HyperOS strict : une seule sortie audio Bluetooth exposée, nom exact `écouteurs sport`, et un seul appareil appairé ayant cet alias et la même empreinte. Les sorties multiples (voiture/enceinte et écouteurs simultanément) restent refusées. Le détecteur PCM réagit après deux trames vocales avec un seuil abaissé ; la pause reste une commande `MEDIA_PAUSE` idempotente.
- **Validation :** CI = compilation seulement. Aucun test matériel POCO X7 Pro/HyperOS n'est revendiqué ; le démarrage effectif du Dictaphone, le routage écran éteint, l'écriture/synchronisation Google, et la pause Spotify restent à vérifier sur l'appareil.
- **APK :** preview/debug uniquement tant que les secrets privés de signature release ne sont pas configurés.
- **Branches :** seul `android-native` est modifiée ; `main` reste inchangée.

## Senshinia 1.9.9 — agenda vérifié, Dictaphone sans double capture et réveil/pause renforcés (27 décembre 2026)

- **Version :** 1.9.9 / `versionCode 67`, branche exclusive `android-native`.
- **Google Agenda :** sélection prioritaire d'un calendrier Google visible, modifiable et dont la synchronisation est activée ; contrôle explicite des autorisations READ/WRITE ; validation titre/horaire ; après `insert()`, relecture de l'URI retournée et comparaison de l'identifiant, du calendrier, du titre, du début et de la fin. Senshinia ne confirme plus l'enregistrement tant que la ligne n'a pas été relue avec les valeurs attendues. Alerte explicite si la synchronisation Google du calendrier choisi est désactivée.
- **Dictaphone Xiaomi :** suppression de la reprise du micro Vosk 900 ms après l'ouverture du Dictaphone. Arrêt de la capture de commande Senshinia avant de lancer l'application Xiaomi native. Le micro de veille reste libéré tant que l'écran Dictaphone est ouvert ; après fermeture, la confirmation vocale est prononcée avant reprise de la veille. Le Dictaphone Xiaomi reste l'enregistreur utilisé.
- **Double appui pendant un enregistrement :** le double appui des écouteurs demande l'action Arrêter à la notification du Dictaphone ou, à défaut, clique le bouton Arrêter visible via le service d'accessibilité. Il ne lance pas une deuxième session micro pendant que le Dictaphone détient l'entrée audio. Si aucune action Arrêter n'est exposée, l'utilisateur doit arrêter depuis l'interface Xiaomi.
- **Mot « Senshin » au premier plan :** si MainActivity est déjà visible, le service transmet directement la demande à l'activité existante au lieu de créer une nouvelle session Assistant et une seconde tâche Android.
- **Mot « Senshin » en arrière-plan :** conservation du chemin système `VoiceInteractionService.showSession()` puis `VoiceInteractionSession.startAssistantActivity()`. L'ouverture écran verrouillé doit encore être confirmée sur le POCO/HyperOS.
- **Bluetooth :** seuls A2DP et HEADSET sont des profils obligatoires pour initialiser la validation. HEARING_AID et LE_AUDIO sont demandés en option et ne peuvent plus bloquer indéfiniment la détection si HyperOS ne renvoie pas leur proxy. Plusieurs sorties audio Bluetooth distinctes restent refusées, afin d'éviter la voiture ou une enceinte.
- **Pause à la voix :** l'analyse PCM et l'indice de reconnaissance Vosk restent actifs ; l'identification des écouteurs bénéficie du correctif de disponibilité des profils. La commande MEDIA_PAUSE est envoyée uniquement si l'alias exact `écouteurs sport` est confirmé et si un autre appareil Bluetooth n'est pas connecté.
- **Validation :** la CI confirme uniquement la compilation. L'insertion réelle dans le compte Google, la durée de l'enregistrement Xiaomi, l'ouverture écran verrouillé, la pause effective Spotify et le routage Bluetooth doivent être testés sur le POCO X7 Pro/HyperOS. Aucun test matériel n'est revendiqué.
- **APK :** preview/debug uniquement tant que les secrets privés de signature release ne sont pas configurés.
- **Branches :** seul `android-native` est modifiée ; `main` doit rester inchangée.

## Senshinia 1.9.8 — pause vocale renforcée et transfert Assistant instrumenté (27 décembre 2026)

- **Version :** 1.9.8 / `versionCode 66`, branche exclusive `android-native`.
- **Pause vocale en veille :** seuil VAD PCM abaissé pour les microphones moins sensibles ; détection de secours basée sur deux hypothèses partielles Vosk stables (au moins 250 ms), en plus de l'analyse d'énergie et de passages par zéro.
- **Validation des écouteurs :** l'identification ne dépend plus du seul `AudioDeviceInfo.productName`. Senshinia récupère les appareils réellement connectés aux profils Bluetooth A2DP, HEADSET, HEARING_AID et LE_AUDIO, les déduplique par adresse, vérifie l'alias Android exact `écouteurs sport` et compare l'empreinte SHA-256 persistée. Si plusieurs appareils physiques Bluetooth sont connectés, aucune pause n'est envoyée.
- **Diagnostic visible :** la notification indique l'entrée micro utilisée et si les écouteurs autorisés sont confirmés. Lorsqu'une voix est détectée, elle indique si la commande `MEDIA_PAUSE` a été envoyée ou si la sortie Bluetooth n'a pas été validée. Les journaux consignent également les sessions média et la commande globale.
- **Transfert de réveil :** le service de veille reçoit désormais un état distinct quand l'écran Senshin a été ouvert, puis un second état quand le moteur de conversation a effectivement démarré. Le message de notification suit ces étapes.
- **Lancement arrière-plan :** suppression du lancement direct de `MainActivity` depuis un service en arrière-plan comme prétendu secours. Le code utilise uniquement le chemin système `VoiceInteractionService.showSession()` puis `VoiceInteractionSession.startAssistantActivity()`, prévu pour l'activité de l'assistant ; si Android n'a pas activé le service Assistant, l'échec est signalé au lieu de laisser une attente muette.
- **Micro conversation :** en cas d'erreur de démarrage avant `onReadyForSpeech`, Senshinia détruit et recrée le `SpeechRecognizer` puis réessaie jusqu'à cinq fois. Lors d'un réveil, le service de veille a déjà libéré son `AudioRecord` ; l'activité évite donc un deuxième ordre PAUSE concurrent et laisse 400 ms au serveur audio.
- **Reprise automatique :** la demande de réveil expire après 7 secondes côté VoiceInteractionService et 8 secondes côté service de veille. Un échec redémarre Vosk et met à jour la notification ; une arrivée tardive de `onReadyForSpeech` arrête à nouveau proprement la veille.
- **Modèle vocal :** le modèle Vosk reste chargé en mémoire entre les cycles pour éviter un rechargement complet.
- **Validation :** la CI confirme uniquement la compilation. La pause réelle dans Spotify, le profil Bluetooth retourné par HyperOS et l'affichage de l'activité depuis l'écran verrouillé doivent encore être confirmés sur le POCO X7 Pro ; la notification de diagnostic doit aider à localiser une étape précise.
- **APK :** preview/debug uniquement tant que les secrets privés de signature release ne sont pas configurés.
- **Branches :** seul `android-native` est modifiée ; `main` reste inchangée.

## Senshinia 1.9.7 — correction du transfert micro, pause vocale réelle et diagnostic de route (27 décembre 2026)

- **Version :** 1.9.7 / `versionCode 65`, branche exclusive `android-native`.
- **Pause musicale réelle :** retrait de la pause artificielle exécutée à chaque ouverture de conversation. La musique ne doit plus être mise en pause simplement parce que Senshinia se lance.
- **Détection vocale indépendante :** l'analyse PCM de la veille conserve son rôle de détection locale ; le filtre `AudioManager.MODE_NORMAL` est retiré, car le mode `MODE_IN_COMMUNICATION` peut être utilisé lorsqu'un microphone Bluetooth est routé. Seuls les appels téléphoniques actifs sont exclus.
- **Deuxième déclencheur :** `SpeechRecognizer.onBeginningOfSpeech` envoie également une commande `MEDIA_PAUSE` lorsque la sortie correspond aux écouteurs autorisés. Le véhicule ou toute autre sortie Bluetooth reste exclu.
- **Commande média plus fiable :** après la demande de pause aux sessions externes, Senshinia envoie aussi un événement `MEDIA_PAUSE` explicite. Il ne s'agit jamais de `PLAY_PAUSE` ou `TOGGLE`, donc le repli ne redémarre pas la lecture.
- **Micro Bluetooth :** surveillance des changements d'entrées audio. Lorsque le micro SCO/BLE des écouteurs apparaît ou disparaît, l'`AudioRecord` est recréé pour reconsidérer le routage. La notification affiche l'entrée réellement utilisée : nom de l'entrée Bluetooth ou `micro Android par défaut`.
- **Transfert vers la conversation :** l'ouverture de l'assistant attend la libération de l'entrée de veille avant de lancer `SpeechRecognizer`. Les réponses `ERROR_RECOGNIZER_BUSY` et `ERROR_CLIENT` temporaires déclenchent jusqu'à cinq nouvelles tentatives espacées, au lieu d'abandonner immédiatement.
- **Récupération du réveil :** le VoiceInteractionService dispose d'un délai plus réaliste pour démarrer à froid. Les échecs de lancement sont signalés au service de veille. Un watchdog de 10 secondes reprend automatiquement Vosk si le microphone de conversation ne confirme jamais son démarrage.
- **Latence après une conversation :** le modèle Vosk reste chargé en mémoire pendant la vie du service au lieu d'être rechargé à chaque reprise. Le service libère le modèle à sa destruction.
- **Protection Bluetooth :** la pause demeure liée à l'empreinte de l'appareil configuré sous le nom `écouteurs sport`. Les profils de sortie multiples ne sont acceptés que lorsqu'ils correspondent au même appareil physique ; une voiture/enceinte/autre casque bloque la fonction.
- **Notification :** le contrôle de republication reste actif. Android peut toujours arrêter le service ou retirer certaines notifications ; l'application ne peut pas empêcher l'arrêt forcé par le système ou l'utilisateur.
- **Validation :** la CI confirme uniquement la compilation. Le fonctionnement du micro Bluetooth, la pause effective Spotify, le transfert conversationnel et le verrouillage écran doivent encore être validés sur le POCO X7 Pro / HyperOS. La notification indiquera la route micro utilisée pour éviter toute supposition.
- **APK :** preview/debug uniquement tant que les secrets privés de signature release ne sont pas configurés.
- **Branches :** seul `android-native` est modifiée ; `main` reste inchangée.

## Senshinia 1.9.6 — détection vocale PCM, micro des écouteurs et réveil accéléré (27 décembre 2026)

- **Version :** 1.9.6 / `versionCode 64`, branche exclusive `android-native`.
- **Détection de voix pour la musique :** analyse acoustique locale des trames PCM (RMS + taux de passages par zéro), indépendante des transcriptions Vosk. Tampon de 1 024 octets (32 ms à 16 kHz), déclenchement après plusieurs trames vocales cohérentes et réarmement après silence.
- **Pause média :** envoie `MEDIA_PAUSE` (commande pause explicite, jamais `PLAY_PAUSE`) sans dépendre de `AudioManager.isMusicActive`. Les sessions média externes sont ciblées lorsqu'elles sont accessibles ; sinon la touche MEDIA_PAUSE globale est utilisée.
- **Micro des écouteurs :** Senshinia demande à `AudioRecord` le micro Bluetooth correspondant à l'appareil exact `écouteurs sport` si Android l'expose déjà parmi les entrées disponibles. Aucun SCO ni mode communication n'est forcé pour éviter de dégrader la musique. Si Android n'expose pas cette entrée, le micro Android par défaut est conservé. Le journal de diagnostic indique la route réellement utilisée, sans enregistrer le son.
- **Sécurité Bluetooth :** la pause reste limitée à l'empreinte du périphérique appairé ayant l'alias exact `écouteurs sport`. Plusieurs profils audio du même casque sont acceptés uniquement s'ils correspondent au même appareil physique ; une voiture/enceinte/autre casque entraîne un refus.
- **Réveil plus rapide :** reconnaissance partielle exacte de « Senshin » dès une hypothèse stable ; alias phonétiques avec deux lectures stables ; lecture audio en blocs de 32 ms ; attente du VoiceInteractionService réduite à 350 ms et repli direct après 200 ms.
- **Notification :** surveillance renforcée toutes les 2 secondes avec nouvelle tentative de publication si la notification est simplement écartée. Android 13+ conserve la possibilité de retirer certaines notifications de service au premier plan ; aucune application ordinaire ne peut empêcher l'utilisateur d'arrêter l'application depuis les applications actives, de forcer son arrêt ou de désactiver les notifications.
- **POCO / HyperOS :** activer `Paramètres > Applications > Démarrage automatique en arrière-plan > Senshinia`, puis régler la batterie de Senshinia sur `Aucune restriction`. Garder le mode réveil activé, Senshinia comme assistant Android et l'autorisation micro accordée.
- **Validation :** la CI confirme uniquement la compilation. Le micro réellement sélectionné, la détection de la voix, la sortie Bluetooth et la veille écran éteint doivent encore être confirmés sur le POCO X7 Pro. Si Android n'expose pas le micro Bluetooth des écouteurs, la détection repose sur le micro du téléphone.
- **APK :** preview/debug uniquement tant que les secrets privés de signature release ne sont pas configurés.
- **Branches :** seul `android-native` est modifiée ; `main` reste inchangée.

## Senshinia 1.9.5 — pause vocale réservée aux écouteurs et veille renforcée (27 décembre 2026)

- **Version :** 1.9.5 / `versionCode 63`, branche exclusive `android-native`.
- **Nom Bluetooth autorisé :** `écouteurs sport`, d'après le nom exact affiché dans les paramètres Bluetooth du téléphone.
- **Pause à la voix :** écoute des hypothèses Vosk partielles et finales ; pause uniquement lorsqu'un média externe est en lecture, que la sortie Bluetooth correspond à l'appareil autorisé, que le mode communication/appel n'est pas actif et que la détection vocale dépasse le seuil prévu.
- **Protection voiture :** aucun autre appareil Bluetooth n'est accepté. En cas de plusieurs sorties Bluetooth simultanées, d'identité ambiguë ou de nom différent, la fonction échoue volontairement sans mettre la musique en pause.
- **Association :** le nom configuré sert à retrouver un seul périphérique appairé ; Senshinia ne conserve que l'empreinte SHA-256 de son adresse Bluetooth, jamais l'adresse brute.
- **Commandes musicales :** lecture, pause, piste suivante/précédente et ouverture de playlist utilisent une réponse vocale ponctuelle. Elles n'ouvrent pas de session de dictée prolongée et ne doivent pas déclencher une nouvelle pause de la musique par la voix de Senshinia. La veille ne reprend que si elle était activée et si le micro n'a pas été coupé manuellement.
- **Notification de veille :** notification persistante et contrôle périodique toutes les 5 secondes pour la republier si elle est simplement écartée. Android garde toutefois le contrôle : désactivation des notifications, arrêt de l'application par le système, « Arrêter » dans les applications actives ou forçage d'arrêt peuvent interrompre le service ; aucune application ne peut neutraliser ces actions.
- **Validation :** la CI vérifie la compilation ; l'efficacité réelle de la pause à la voix, la détection du nom Bluetooth sur HyperOS/POCO X7 Pro et la notification en arrière-plan doivent encore être testées sur le téléphone. La CI ne constitue pas un test matériel.
- **APK :** preview/debug uniquement tant que les secrets privés de signature release ne sont pas configurés.
- **Branches :** seul `android-native` est modifiée ; `main` reste inchangée.

## Correctif demandé — Dictaphone OEM, auto-démarrage et arrêt vocal (27 décembre 2026)

- Préférence confirmée : utiliser le Dictaphone natif Xiaomi, conserver sa transcription, éviter un deuxième enregistreur séparé.
- Implémenté dans la source 1.9.4 sur `android-native` : ouverture native via l'action Android officielle ; tentative de cliquer le bouton Record/Enregistrer visible par AccessibilityService ; la veille Vosk est relancée après l'ouverture du Dictaphone si elle était configurée (elle est suspendue pendant le message vocal pour éviter l'auto-détection de la voix de Senshinia).
- Commande d'arrêt : « Senshin, arrête l'enregistrement » dans une phrase, ou « Senshin » puis la commande d'arrêt dans les 8 secondes. Le moteur ne doit pas ouvrir la conversation Senshinia pendant l'enregistrement.
- Arrêt via notification : envoi de l'action Arrêter/Stop du Dictaphone si exposée. Repli : clic sur le bouton Arrêter visible via Accessibilité quand l'application est au premier plan.
- Aucun intent privé Xiaomi non documenté ni commande faussement annoncée comme terminée. « Action envoyée » ne veut pas dire que le fichier est déjà sauvegardé.
- Si Accessibilité est désactivée, si le bouton Record n'est pas exposé, ou si HyperOS refuse la capture simultanée, un geste manuel peut encore être nécessaire. Vérifier les intitulés en français sur POCO X7 Pro.
- À tester avec l'application Dictaphone habituelle : démarrage sans toucher l'écran, durée qui avance, commande d'arrêt avec et sans deuxième énoncé, fichier final et transcription encore disponibles, puis reprise normale du réveil.
- Cette demande passe dans le lot 1.9.4 ; accord utilisateur donné pour la livraison et la compilation.

# Senshinia — backlog regroupé des améliorations vocales et quotidiennes

## Durcissement de l'autorisation Bluetooth — 26 décembre 2026

- Source : `SenshinBluetoothProfile.kt` et déclaration de permission dans le manifeste.
- Ne pas utiliser `AudioDeviceInfo.address` comme identité : cette adresse peut être anonymisée par le native audio server.
- Utiliser le nom de sortie audio uniquement pour retrouver un seul appareil appairé dans `BluetoothAdapter.bondedDevices`, puis conserver uniquement le hash SHA-256 de l'adresse matérielle fournie par `BluetoothDevice`.
- Refuser la configuration si le nom est ambigu, si aucun appareil appairé correspondant n'est trouvé, ou si plusieurs sorties audio Bluetooth sont connectées.
- Pendant l'utilisation, désactiver la pause vocale si une seconde sortie Bluetooth est connectée ou si l'identité n'est plus unique.
- L'adresse matérielle brute ne doit jamais être enregistrée, journalisée ou ajoutée au dépôt.
- Dernier changement source : `9d480d007ac6bd77e4916092dc572b90cfcb72d6`. CI GitHub Actions #435 réussie (`assembleDebug` + upload preview), artefact `17935477298`. Test réel POCO X7 Pro encore requis.


## Senshinia 1.9.1 — corrections micro, réveil, agenda et navigation (26 décembre 2026)

- **Version :** 1.9.1 / `versionCode 59`, source sur `android-native`.
- **Build :** GitHub Actions #414 réussi (`assembleDebug` et upload de l'artefact). [Voir la CI](https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/52006161416). Release signée non produite : les secrets de signature privée ne sont pas configurés.
- **APK preview :** artefact `senshin-ia-preview-debug-apk`, ID `17934268659`, ZIP 26 540 445 octets, SHA-256 `520096e0d99345ee3441d3cefc1bcf43a43b253de24e6f51f98c2123031c77fe`. APK extraite : 53 987 134 octets, SHA-256 `55d3b12533620a56589d37211e30461e0223db8462ec4e42560f0ac0c3e98274`.
- **Reconnaissance vocale :** priorité au service Google Speech Recognition s'il est installé, sinon moteur vocal configuré par Android. Français fr-FR, délai de fin de phrase allongé, termes de Senshinia/agenda/navigateur/playlist ajoutés au biais lexical Android 13+, et sélection du meilleur résultat sans surclasser une phrase complète par une alternative contenant juste un mot-clé.
- **Mot de réveil :** reconnaissance directe de « Senshin » ou « hey Senshin » au début de la phrase, même si d'autres mots suivent ; fenêtre de détection partielle abaissée et lancement direct de secours de MainActivity si VoiceInteractionService n'est pas prêt. Le succès réel reste à vérifier sur le POCO X7 Pro.
- **Google Agenda :** les préavis multiples acceptent « 5 minutes et 10 minutes avant » ou « 5 minutes, 10 minutes avant ». Les alertes natives sont insérées dans la limite de Google Agenda ; les préavis restants sont programmés individuellement par AlarmManager et restaurés après redémarrage ou autorisation des alarmes. Sans accès aux alarmes exactes, Android peut différer leur livraison ; si les notifications sont désactivées, elles ne seront pas visibles.
- **Dictaphone :** « Senshin, enregistre » ouvre maintenant l'application SoundRecorder/Dictaphone Android avec `MediaStore.Audio.Media.RECORD_SOUND_ACTION`. Android décrit cette action comme l'ouverture de l'application d'enregistrement et peut renvoyer l'URI du fichier, mais ne garantit pas que chaque enregistreur OEM démarre la capture automatiquement. Si le compteur n'avance pas, appuyer sur le bouton rouge du Dictaphone reste nécessaire. La capture automatique sans toucher l'écran n'est donc pas validée.
- **Waze :** lien profond officiel HTTPS `https://waze.com/ul` avec destination et `navigate=yes`, ciblé vers Waze si installé, puis repli sur `waze://` et navigateur. Le démarrage réel de l'itinéraire reste à essayer sur le téléphone.
- **Spotify :** reconnaissance de phrases de playlist élargie et tentative d'intention Android `MEDIA_PLAY_FROM_SEARCH`. Une demande envoyée à Spotify ne prouve pas que la lecture a commencé. La lecture fiable d'une playlist par nom nécessite Spotify App Remote, un Client ID, un URI de redirection et l'autorisation de l'utilisateur ; ces identifiants ne sont pas encore configurés.
- **Identification des appels :** retirée de Senshinia à la demande de l'utilisateur. Aucun service CallScreening/annonce d'appel n'est déclaré dans le manifeste ; le nom du correspondant et les options de réponse restent dans les réglages de l'application Téléphone Android.
- **Validation :** CI et intégrité ZIP/APK contrôlées ; aucun essai matériel POCO X7 Pro, HyperOS, Dictaphone, Google Agenda, Waze, Spotify ou wake-word n'est revendiqué.
- **Branches :** seul `android-native` est modifiée ; `main` est restée à `f3597ed4daebb8866c05679fe4790ec7d1055314`.
- **Commit source livré :** `93d39b1b66adf3a71fe3ff6c3969bda0d983bdcd`.


Dernière mise à jour : 26 décembre 2026  
Branche de travail : android-native uniquement  
Version de développement : 1.9.1 / versionCode 59  
Dernier commit source compilé : 93d39b1b66adf3a71fe3ff6c3969bda0d983bdcd  
Artefact CI #414 : 17934268659 ; SHA-256 APK : 55d3b12533620a56589d37211e30461e0223db8462ec4e42560f0ac0c3e98274

## État du lot A — source intégrée, vérifications à faire

- A1 Réveil : repli MainActivity ajouté ; ouverture et écoute réelles à tester.
- A2 Google Agenda : dialogue vocal et ciblage Google uniquement ajoutés ; tests de création et préavis à faire.
- A3 Dictaphone : enregistreur natif visible ajouté ; démarrage/arrêt/fichier et restrictions de service microphone à tester.
- A4 Pause vocale : liaison Vosk/écouteurs autorisés ajoutée ; faux positifs et absence de reprise automatique à tester.
- A5 Appels : annonce des contacts retirée de Senshinia ; l'identification des appelants est gérée uniquement dans les paramètres de l'application Téléphone Android.
- CI #405 réussie : APK preview 1.9.0 compilée, artefact téléchargé et archive/APK contrôlées. Aucune fonctionnalité n'est encore validée matériellement sur POCO X7 Pro ; seule la compilation/CI et l'intégrité de l'APK sont confirmées.
- Waze et Spotify sont reportés à un lot séparé.


## Règle de développement progressif

Chaque idée doit être immédiatement inscrite dans le dépôt. Quand elle est claire, modifier directement le code source sur `android-native` sans attendre la prochaine APK. Si la solution reste incertaine, noter les questions techniques dans ce backlog, puis reprendre le code dès qu'elles sont résolues. Les compilations et APK sont regroupées par lots ; `main` reste intouchée.

## Règle de travail — regrouper avant de produire une APK

Ce fichier est la mémoire de travail persistante des demandes formulées en conversation. À chaque nouvelle idée ou anomalie Senshinia, ajouter ou mettre à jour une entrée ici et dans le journal technique, puis actualiser la fiche de continuité.

- Ne pas produire une nouvelle APK pour chaque petite demande.
- Regrouper les demandes, corrections et tests dans un lot cohérent.
- Quand le lot devient suffisamment complet, le proposer à l'utilisateur et attendre son accord explicite (« vas-y, lance le lot »).
- Après accord, repartir du dernier HEAD de android-native, implémenter le lot, incrémenter la version une seule fois, compiler, lancer la CI, examiner les résultats et vérifier l'intégrité de l'APK.
- Ne jamais confondre code écrit, compilation, réussite CI, test sur le POCO X7 Pro et validation par l'utilisateur.
- Ne jamais modifier main.

## Lot A — assistant vocal et utilité au travail

Statut global : **code source 1.9.1 intégré et CI réussie ; tests sur POCO X7 Pro encore requis**. Les fonctions ne sont pas considérées comme validées avant les essais.

### A1. Réparer le réveil « Senshin »

Priorité : haute.

- Vérifier toute la chaîne : détection du mot, réveil de l'assistant, ouverture réelle de l'interface, disponibilité du microphone de commande, compréhension puis exécution de la commande.
- Ne pas considérer une simple transcription du mot « Senshin » comme un succès si l'application ne s'ouvre pas et n'écoute pas la commande suivante.
- Conserver les diagnostics de réveil et tester écran allumé, écran verrouillé et application en arrière-plan sur le POCO X7 Pro.

Critère d'acceptation : dire « Senshin » ouvre effectivement Senshinia et permet de dicter une commande, de façon répétable, sur le téléphone réel.

### A2. Agenda : utiliser Google Agenda et mener une clarification vocale

Priorité : haute.

- La phrase « Senshin, mets-moi un rappel pour faire les courses » doit être comprise comme une demande de création dans Google Agenda, pas comme un rappel local isolé de Senshinia.
- Si le jour manque, demander le jour. Si l'heure manque, demander l'heure. Exemple : « Quel jour ? » puis « À quelle heure ? ».
- Si l'utilisateur dit « mercredi matin » sans heure, demander une heure précise plutôt que d'inventer une heure.
- Une fois les informations suffisantes, récapituler le titre, le jour, l'heure et les notifications, puis créer l'entrée dans le calendrier Google choisi.
- Cibler un calendrier Google réellement associé à un compte Google ; ne pas choisir silencieusement le premier calendrier local ou modifiable. Si aucun calendrier Google approprié n'est accessible, le dire et ouvrir Google Agenda pour finaliser.
- Prévoir les préavis : à l'heure prévue, 5/10/15/30 minutes, 1/2 heures, 1/2 jours et 1 semaine avant, ainsi que des durées personnalisées raisonnables.
- Permettre plusieurs notifications pour un même événement lorsque le fournisseur Google Agenda les accepte. Respecter les limites renvoyées par le fournisseur.
- Ne confirmer la création qu'après retour positif du fournisseur et vérification de l'événement. Ne pas annoncer un rappel programmé si seul un formulaire a été ouvert.
- Conserver les fuseaux horaires et gérer « demain », les jours de semaine et les expressions relatives sans confondre l'heure de l'événement et le préavis.

Critères d'acceptation : scénarios vocaux avec date et heure complètes, jour manquant, heure manquante, « mercredi matin », plusieurs préavis et calendrier Google absent/refusé ; vérifier ensuite la présence de chaque événement dans l'application Google Agenda.

### A3. Dictaphone : démarrer réellement l'enregistrement

Priorité : haute.

Commande cible : **« Senshin, enregistre »**. Implémentation 1.9.1 : ouvre l'enregistreur Android via `MediaStore.Audio.Media.RECORD_SOUND_ACTION` et récupère le résultat de l'activité. Cette action ouvre l'application ; elle ne garantit pas l'auto-démarrage sur tous les enregistreurs OEM. Test POCO nécessaire ; si le compteur reste arrêté, l'utilisateur appuie sur Enregistrer ou il faudra une API Xiaomi publique.

Exigence non négociable : la commande doit démarrer la capture audio, pas seulement ouvrir l'application Dictaphone ou afficher son écran d'accueil. L'utilisateur pourra ensuite gérer l'enregistrement depuis l'interface de l'enregistreur.

Ordre d'investigation :
1. Le premier essai d'utilisation de l'application tierce n'étant pas garanti sans API constructeur, 1.9.0 inclut un enregistreur natif Senshinia ; le tester de bout en bout sur POCO avant de le considérer validé.
2. Tester cette action sur l'appareil. L'action Android générique MediaStore.Audio.Media.RECORD_SOUND_ACTION lance une application SoundRecorder et peut renvoyer l'URI du fichier, mais la documentation Android ne promet pas que toute application tierce commence immédiatement à enregistrer. Ne pas la présenter comme une garantie.
3. Si l'application existante ne permet pas de lancer l'enregistrement sans toucher l'écran, étudier un enregistreur natif intégré à Senshinia avec démarrage réel par la commande, indicateur d'enregistrement visible, notification persistante, stockage local et action d'arrêt accessible à l'utilisateur.
4. Valider les permissions micro, le service de premier plan de type microphone, les restrictions de démarrage depuis l'arrière-plan des versions Android récentes, le verrouillage écran et le comportement HyperOS. Une commande issue du service de réveil ne suffit pas à prouver que le passage au nouvel enregistreur est autorisé.
5. L'enregistrement doit être visible et volontaire ; ne pas créer de capture dissimulée ni d'envoi automatique vers un serveur.

Décision : privilégier l'application existante seulement si elle sait commencer réellement l'enregistrement par une action documentée et testée. Sinon, proposer l'enregistreur Senshinia plutôt que livrer une simple ouverture d'application.

Critère d'acceptation : prononcer la commande, constater que le compteur d'enregistrement avance et qu'un fichier audio lisible est sauvegardé. Vérifier également l'arrêt et l'absence de capture lorsqu'aucun ordre n'a été donné.

Référence Android : https://developer.android.com/reference/android/provider/MediaStore.Audio.Media#RECORD_SOUND_ACTION  
Restrictions microphone Android 14+ : https://developer.android.com/about/versions/14/changes/fgs-types-required

### A4. Pause automatique de musique uniquement avec les écouteurs sélectionnés

Priorité : moyenne/haute. Implémentation source 1.9.0 expérimentale ; tests anti-faux-positifs requis.

- Activer cette fonction uniquement lorsque le modèle Bluetooth d'écouteurs expressément sélectionné/autorisé par l'utilisateur est connecté.
- Ne pas se baser uniquement sur le type Bluetooth A2DP : Android documente ce type comme pouvant représenter aussi bien un haut-parleur Bluetooth que des écouteurs.
- Préférer une autorisation explicite du périphérique précis et un comportement « aucun appareil reconnu = aucune action ».
- Détecter une voix humaine extérieure, que l'utilisateur parle ou qu'une autre personne lui parle ; il ne s'agit pas de reconnaître le seul mot « Senshin » et il n'est pas nécessaire de transcrire la conversation.
- À la détection : mettre en pause la lecture multimédia active.
- **Ne jamais relancer automatiquement la musique.** Seul l'utilisateur la reprend, notamment depuis les commandes des écouteurs.
- N'agir ni sur l'application Téléphone, ni sur Telecom, ni sur le raccrochage ou la réponse aux appels.
- Ne rien faire avec le Bluetooth de la voiture, une barre de son, une enceinte ou un périphérique inconnu.
- Évaluer les faux positifs dus aux voix présentes dans la musique, aux annonces et à la télévision. Tester le microphone du téléphone et celui des écouteurs ; ne pas supposer que le son diffusé dans les écouteurs est isolé du micro.
- Toute détection doit rester locale, sans enregistrer ni transcrire les conversations pour cette seule fonction.

Critères d'acceptation : voix proche avec musique active = pause ; musique contenant des voix = pas de faux déclenchement excessif ; reprise uniquement manuelle ; écouteurs autorisés = fonction active ; voiture/enceinte/barre de son/autre casque = fonction inactive ; appel téléphonique = aucune commande de raccrochage ni de contrôle d'appel.

Référence Android sur les types de périphériques : https://developer.android.com/reference/android/media/AudioDeviceInfo

### A5. Identification des appels — gérée par Android

Statut : **retirée du périmètre Senshinia à la demande de l'utilisateur le 26 décembre 2026**.

- Ne pas annoncer le nom des appelants depuis Senshinia.
- Ne pas demander le rôle Android `ROLE_CALL_SCREENING`.
- Ne pas déclarer de `CallScreeningService` ni de service de lecture vocale lié aux appels dans le manifeste.
- L'utilisateur configure l'identification des appelants dans les paramètres de l'application Téléphone Android.
- Senshinia ne répond, ne refuse ni ne raccroche aucun appel.


## Lot A — ordre de réalisation proposé

1. Tester le réveil « Senshin » (écran allumé, verrouillé et écran éteint) et corriger toute anomalie restante.
2. Tester Google Agenda avec un événement et deux préavis distincts, vérifier les deux notifications et l'absence de doublons.
3. Tester le Dictaphone natif Xiaomi : vérifier si RECORD_SOUND_ACTION démarre directement l'enregistrement et si un fichier audio lisible revient.
4. Tester la pause vocale sur les écouteurs autorisés, y compris les paroles de musique.
5. Tester le deep link Waze avec une vraie adresse et un itinéraire calculé.
6. Pour Spotify, obtenir Client ID, redirect URI et autorisation App Remote avant d'implémenter la lecture automatique garantie.
7. Exécuter tous les tests sur POCO X7 Pro avant de déclarer les fonctions opérationnelles.

## Suivi de validation

| Fonction | Code | Compilation/CI | Test POCO X7 Pro | Confirmation utilisateur |
|---|---|---|---|---|
| Réveil « Senshin » | Vosk tolère commandes après nom + fallback Activity | CI #414 OK | À faire | Non validé |
| Google Agenda | Multi-offsets natifs + alarmes locales supplémentaires | CI #414 OK | À faire | Non validé |
| Dictaphone natif | RECORD_SOUND_ACTION ouvre l'enregistreur ; auto-start OEM à vérifier | CI #414 OK | À faire | Non validé |
| Pause vocale écouteurs | Vosk local + identité Bluetooth appairée par empreinte, refus si route multiple | CI #435 OK | À faire | Non validé |
| Identification des appels | Gérée par les paramètres Téléphone Android, pas par Senshinia | Hors périmètre | Réglage utilisateur | Non applicable |
