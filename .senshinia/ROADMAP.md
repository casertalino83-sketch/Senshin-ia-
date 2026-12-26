# Senshinia — feuille de route proposée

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


## Senshinia 1.9.0 — assistant vocal quotidien (26 décembre 2026)

- **Build preview 1.9.0 :** GitHub Actions run **#405**, ID `52001234098`, conclusion **success**. Étapes `assembleDebug` et upload de l'artefact réussies. Release signée ignorée, les secrets de signature privée ne sont pas configurés.
- **Artefact :** `senshin-ia-preview-debug-apk`, ID `17931918209`, ZIP de 26 523 946 octets ; SHA-256 `9e800b6e619a98427c92143277c67521bfa6fd201db1d713972fb8d1545a90e5`.
- **APK extraite :** `app-debug.apk`, 53 970 766 octets ; archive APK vérifiée sans erreur ; SHA-256 `bf557bbd553e21b9905f558d6acaf18d9b7b7b7b09332fcb6ba796eff5244c05`.
- **Limite de validation :** compilation, assemblage APK et intégrité ZIP/APK vérifiés ; aucun essai physique POCO X7 Pro/HyperOS/écouteurs n'a été exécuté. Les fonctions micro, agenda, Bluetooth, annonce d'appel et le réveil restent à tester sur téléphone réel.
- **Branche :** `android-native` uniquement ; `main` est restée inchangée (`f3597ed4daebb8866c05679fe4790ec7d1055314`).
- **Waze et Spotify :** reportés au lot suivant, car le lancement d'une application sans itinéraire/playlist effectivement commencé ne satisfait pas le besoin.

- **Version de développement :** 1.9.0 / `versionCode 58`, branche `android-native`.
- **Réveil « Senshin » :** ajout d'un chemin de lancement de secours vers MainActivity lorsque le service VoiceInteraction Android ne devient pas prêt à temps. L'ouverture réelle et l'écoute après réveil restent à confirmer sur POCO X7 Pro.
- **Google Agenda :** flux conversationnel pour les demandes « mets-moi un rappel » : demander le jour et l'heure manquants, puis le préavis. L'écriture directe ne sélectionne que les calendriers visibles/modifiables associés à un compte Google (`ACCOUNT_TYPE=com.google`). Préavis en minutes, heures, jours et semaines ; plusieurs alertes si le fournisseur les accepte.
- **Dictaphone :** intégration d'un enregistreur Senshinia qui démarre réellement la capture audio après « Senshin, enregistre », sauvegarde localement dans `Musique/Senshinia` et garde une notification persistante avec action Arrêter. L'autorisation micro et les restrictions de démarrage d'un service microphone Android restent à tester sur l'appareil.
- **Pause vocale :** le décodeur Vosk local sert d'indice d'activité vocale uniquement quand les écouteurs Bluetooth explicitement enregistrés sont connectés et qu'un média est en lecture. La pause ne relance jamais automatiquement la musique. Il s'agit d'une détection expérimentale à tester contre les paroles chantées et les voix de la musique.
- **Appels entrants :** ajout du rôle facultatif `ROLE_CALL_SCREENING` pour identifier les appels et annoncer le nom du contact uniquement dans les écouteurs enregistrés. L'application Téléphone Android reste la gestionnaire d'appel. Répondre avec le bouton physique des écouteurs ; aucune réponse ou fin d'appel automatique par Senshinia.
- **Configuration écouteurs :** nécessite de connecter uniquement les écouteurs à enregistrer, d'autoriser « Appareils à proximité » sur Android 12+, l'accès aux contacts et le rôle d'identification des appels.
- **Périmètre reporté :** Waze et Spotify restent hors de ce lot. Les commandes existantes qui ne font qu'ouvrir l'application ne sont pas considérées comme corrigées.
- **État validation :** CI #405 réussie, APK preview compilée et intégrité contrôlée ; tests matériels POCO X7 Pro encore nécessaires.

Dernier commit source de Senshinia 1.9.0 : `91e2c483fda5d475b25c55bae0ac3974df0778b4`.

## Prochain lot — Waze et Spotify

- Corriger les parcours de bout en bout : Waze doit ouvrir la destination et construire l'itinéraire, pas seulement démarrer l'application ; Spotify doit sélectionner et démarrer réellement la playlist, pas seulement ouvrir les résultats ou l'accueil.
- Distinguer une tentative d'ouverture, une recherche affichée et une lecture/navigation effectivement démarrée.
- Le lot suivant devra être essayé sur POCO X7 Pro avec une destination concrète et une playlist test.



## Demandes regroupées du 26 décembre 2026 — lot assistant quotidien

Les demandes vocales, agenda, dictaphone et écouteurs sont regroupées dans `.senshinia/VOICE_ASSISTANT_BACKLOG.md`. Ce backlog devient la référence détaillée pour reprendre le travail dans une nouvelle conversation.

Décisions enregistrées :
- Ne pas compiler ni produire une APK pour chaque petite demande. Regrouper les améliorations, proposer un lot cohérent, puis attendre l'accord explicite de l'utilisateur avant de lancer son implémentation et sa livraison.
- Réparer en priorité le réveil « Senshin » et l'ouverture réelle de l'assistant.
- Google Agenda doit être la destination des demandes « mets-moi un rappel ». Senshinia doit demander les informations manquantes (jour, heure), cibler un calendrier Google, proposer des préavis de quelques minutes jusqu'à une semaine et vérifier l'écriture réelle.
- La commande « Senshin, enregistre » doit démarrer réellement l'audio. Ouvrir seulement l'application Dictaphone ne répond pas au besoin. Tester d'abord l'action du dictaphone installé ; si elle ne démarre pas l'enregistrement, étudier un enregistreur natif Senshinia sous réserve des restrictions Android du microphone en arrière-plan.
- Pause vocale uniquement avec les écouteurs Bluetooth explicitement autorisés ; pause sans reprise automatique ; aucune action avec voiture, barre de son, enceinte ou appareil inconnu ; aucun contrôle de raccrochage ou d'appel téléphonique.
- Aucun des éléments ci-dessus n'est déclaré codé ou validé dans la version 1.8.9.

## Senshinia 1.8.9 — corrections Spotify, Waze et rappels (22 décembre 2026)

- **Spotify :** commande vocale élargie pour « lance ma playlist [nom] ». Senshinia vérifie d'abord si Spotify accepte l'intention Android de recherche/lecture, puis tente le lien de recherche Spotify et enfin ouvre l'application si nécessaire. Si Spotify ne prend pas en charge la lecture par recherche, la playlist ne démarre pas automatiquement ; un lien/URI exact peut être ouvert. La lecture fiable d'un nom libre nécessite l'intégration Spotify App Remote et une application Spotify Developer autorisée (Client ID).
- **Waze :** lancement direct par schéma `waze://`, puis repli sur le lien profond HTTPS officiel, sans forcer le package Android dans le premier choix. Commandes vocales étendues et retrait du suffixe « avec Waze » de la destination.
- **Rappels personnels :** prise en charge vocale de « rappelle-moi dans 10 minutes », « dans une heure » ou « dans 1 jour », avec annulation du rappel en attente. L'app vérifie que l'alarme est programmée et prévient si les notifications sont désactivées.
- **Rappels d'agenda :** offsets multiples conservés ; la durée « 1 heure avant » est exclue de l'extraction de l'heure du rendez-vous pour éviter une heure de début erronée.
- **Limite :** les chemins Waze/Spotify et l'exécution réelle des notifications doivent encore être validés sur le POCO X7 Pro. La compilation seule ne prouve pas le fonctionnement sur le téléphone.
- **Version :** 1.8.9 / versionCode 57.


## Senshinia 1.8.8 — intégrations vocales et agenda (22 décembre 2026)

- Spotify : commande vocale par nom ouvre les résultats Spotify ; lien/URI exact ouvre la playlist. La commande par nom transmet l'intention Android MEDIA_PLAY_FROM_SEARCH à Spotify ; si l'application ne la gère pas, Senshinia ouvre ses résultats de recherche. Un URI/lien exact ouvre la playlist.
- Waze : commandes explicites Waze transmettent directement la destination avec les liens profonds Waze ; Google Maps reste le défaut si Waze n'est pas demandé.
- Agenda : insertion directe d'événements dans le calendrier Android modifiable et ajout de plusieurs alertes, dont 10/15/30/45 minutes, 1 heure et 1 jour avant. Défaut : 15 minutes ; « sans rappel » retire l'alerte.
- Autorisations : READ_CALENDAR et WRITE_CALENDAR ; fallback vers le formulaire Android si l'accès direct est refusé ou impossible. Aucun succès d'écriture n'est annoncé sans confirmation du fournisseur.
- Version 1.8.8 / versionCode 56. Build CI et test POCO X7 Pro en attente.


Statut : feuille de route vivante ; distinguer les fonctions codées, compilées, testées et validées sur appareil.
Date : 22 décembre 2026.
Branche Android native : `android-native`.
Version de travail : 1.8.7 / versionCode 55 ; CI en attente ; essais matériels POCO X7 Pro requis.

Cette feuille de route privilégie l'assistant mains libres, une interface minimaliste et des fonctions qui apportent une utilité quotidienne réelle. Elle n'autorise pas à elle seule l'implémentation des nouvelles fonctions : discuter et valider le périmètre avec l'utilisateur d'abord.

## Décision 1.8.7 — retrait du téléphone Senshinia

- Retirer le composeur et l'écran d'appel Senshinia ; conserver les appels vocaux ordinaires par Android Telecom.
- Les appels d'urgence demandent « oui » dans Senshinia, puis une validation finale dans le composeur Android préinstallé.
- Le mode urgence et ses SMS/GPS, contacts et déclencheurs restent conservés.

## Historique 1.8.6 — retour au composeur natif

- Senshinia reste l'assistant Android ; elle ne demande plus le rôle Téléphone par défaut.
- L'application Téléphone préinstallée doit être sélectionnée dans Paramètres Android > Applications par défaut > Application téléphone.
- Les appels ordinaires à un contact restent lancés par TelecomManager.placeCall avec CALL_PHONE ; Android affiche l'appel avec l'application Téléphone choisie. Aucun haut-parleur n'est forcé.
- Pour 17/112/15/18 et les autres numéros d'urgence, Senshinia ouvre le composeur Android prérempli. L'utilisateur doit toucher Appeler. Une application tierce qui n'est pas le composeur par défaut ne doit pas prétendre avoir effectué directement un appel d'urgence.
- Si Android bloque l'ouverture du composeur depuis l'arrière-plan, Senshinia affiche une notification permettant de l'ouvrir ; si les notifications sont refusées, l'utilisateur doit ouvrir manuellement le Téléphone.
- Les annonces TTS automatiques pendant les appels sont retirées. La route audio appartient au téléphone natif ; Senshinia ne force ni haut-parleur ni Bluetooth.
- Les SMS/GPS Senshinia vers les proches et le 114 restent séparés de la localisation automatique des secours Android.
- ELS/AML peut transmettre la position pendant un vrai appel d'urgence si le téléphone, le réseau et le numéro sont compatibles. Ne jamais promettre une localisation garantie dans tous les cas.
- À tester sur POCO X7 Pro : appel personnel depuis écran verrouillé, appel personnel avec casque, ouverture du composeur 17 depuis l'assistant, repli notification depuis le raccourci Volume +. Aucun numéro d'urgence ne doit être utilisé pour les essais.

## Correctifs 1.8.5 — code poussé, CI et validation matérielle en attente
- Préavis de ronde réduit aux presets 0/5/10/15/20/25/30 ; le temps de ronde reste identique et le rappel se déclenche à cible−préavis.
- Anciennes valeurs 45/60 normalisées vers un préavis maximum 30 min et toujours inférieur à la fréquence.
- Suppression du nettoyage destructif des préférences de contacts chiffrés exécuté à chaque démarrage.
- Démarrage plus défensif des services écouteurs / rappel unique et gestion visible des erreurs de restauration du planning.
- Bouton direct pour armer un seul test Volume + vers le numéro enregistré de Mamie après dialogue de confirmation ; rôle Téléphone requis et re-demande proposée.
- Les statuts du message TTS identifient la lecture locale, sans prétendre que la personne distante l'a reçue. Le routage haut-parleur doit être testé physiquement.
- openChatGpt retente par le navigateur si le package Android ne peut pas être démarré ; les crashs propres à ChatGPT restent hors de portée.
- CI #50990204544 réussie ; APK 1.8.5 extraite, archive valide et classes requises retrouvées dans les DEX. Aucun test matériel POCO revendiqué.

## Correctifs 1.8.4 — implémentés, validations matérielles en attente
- Préavis de ronde en presets 0/5/10/15/20/25/30/45/60, inférieur à l'intervalle réel ; une ronde unique dans X minutes n'affecte pas le planning répétitif.
- Sélection Mamie pour un test physique via configuration chiffrée ou contacts ; test uniquement sur numéro personnel, avec rôle Téléphone Senshinia vérifié.
- UI d'appel entrant CallStyle prioritaire, plein écran et onBringToForeground.
- Annonce TTS attend confirmation de l'endpoint haut-parleur ; sinon elle est annulée. La captation acoustique par micro reste un test matériel ; pas d'injection numérique dans l'uplink via API publique tierce.
- Rapport local partageable du dernier crash JVM Senshinia ; les crashs ChatGPT restent hors de portée.
- CI #50986397056 réussie ; APK 1.8.4 extraite et vérifiée. Restent tests POCO/HyperOS et retour du contact destinataire.



## Correctifs assistant et notifications — version 1.8.3
1. `voice_interaction_service.xml` déclare maintenant `android:recognitionService` via `SenshinRecognitionService`, requis par Android. Le service relaie vers un recognizer externe configuré ; il ne s'auto-résout pas.
2. Le réveil attend `VoiceInteractionService.onReady()` jusqu'à huit secondes au lieu de refuser immédiatement l'ouverture si le service est encore en cours de rattachement. Build #50976233735 réussi ; test matériel POCO obligatoire.
3. Les alertes audibles utilisent `AudioAttributes.USAGE_NOTIFICATION` et le son système Notifications ; rappels ponctuels et alertes ponctuelles écouteurs possèdent des canaux neufs. Les notifications permanentes restent silencieuses.

## Urgences confirmées — version 1.8.2
1. **Urgence physique :** Volume + du téléphone cinq secondes via Accessibilité uniquement. Le maintien long écouteurs est retiré du scénario d'urgence ; double-appui écouteurs ouvre Senshin.
2. **SMS 114 :** message silencieux automatique avec danger, impossibilité d'utiliser le téléphone/répondre, tentative d'appel 17 et position GPS disponible. Retour d'envoi indique uniquement l'acceptation par Android ; pas de garantie de réception ou d'intervention.
3. **Réveil Senshin :** partial stable, 20 alternatives Vosk, 512 graphies générées ; variantes observées exactes sans score, autres variantes score N-best >=0,38. Conversation déclarée prête après `onReadyForSpeech` uniquement.
4. **Appel au 17 :** tentative indépendante ; pas de délai arbitraire ni TTS dans le composeur d'urgence. Les tests physiques restent obligatoires.

## Urgences confirmées — version 1.8.0
1. **Réveil et ouverture directe :** requête Vosk identifiée par un ID unique ; MainActivity doit confirmer son ouverture ; si la session Assistant tarde, lancement de secours après 900 ms ; après 5 s sans confirmation, notification d'échec et reprise de la veille. Le réveil est START forcé et ne doit jamais arrêter une conversation déjà ouverte.
2. **Reconnaissance « Senshin » :** les alias observés (« sunshine », « la sunshine », « scène chine », « une Chine ») de 1.7.9 restent en place. La variabilité du modèle Vosk et l'ouverture réelle de la conversation nécessitent un test sur POCO/HyperOS.
3. **Maintien de deux secondes :** `KEYCODE_VOICE_ASSIST`, MediaSession et Accessibilité restent des pistes code ; toujours non validés physiquement. Tester uniquement avec le mode test ponctuel personnel armé.
4. **Appel au 17 :** ne jamais utiliser une minuterie 10/15 s ni parler avant la réponse réelle. Android utilise le composeur d'urgence préinstallé ; Senshinia ne peut pas observer son `Call.STATE_ACTIVE` ni entendre le « bonjour » distant. Les SMS 114/contacts restent séparés de l'appel.

## Urgences confirmées — version 1.7.9
1. **Réveil « Senshin » :** transcriptions réelles « sunshine », « la sunshine », « scène chine », « une Chine » reconnues comme correspondances complètes et courtes, même sans score Vosk exploitable ; surveiller les faux positifs.
2. **Maintien de deux secondes :** ajouter le routage `KEYCODE_VOICE_ASSIST` à la détection media/accessibilité et exploiter le callback système Assistant depuis l'écran verrouillé. Vérifier le routage réel du casque POCO/HyperOS et conserver le double-appui.
3. **Appel au 17 :** ne jamais utiliser une minuterie 10/15 s ni parler avant la réponse réelle. Android utilise le composeur d'urgence préinstallé ; Senshinia ne peut pas observer son `Call.STATE_ACTIVE` ni entendre le « bonjour » distant. Les SMS 114/contacts restent séparés de l'appel. Les appels normaux Senshinia gardent leur annonce après `STATE_ACTIVE`.


## Urgences confirmées — version 1.7.8
1. **Maintien de deux secondes sur le bouton pause Bluetooth :** les répétitions `ACTION_DOWN` sont traitées dans `HeadsetButtonService` et un second chemin de capture via le service d'accessibilité écoute les touches média lorsqu'Android les expose. Tester uniquement après armement explicite du test ponctuel vers un numéro personnel. Le double-clic reste distinct et doit rester opérationnel.
2. **Mot de réveil « Senshin » :** normalisation sans accents, homophones exacts « une chine » / « une scene », durée de segment et seuil de confiance resserré. Vérifier les faux positifs dans la parole quotidienne.
3. **Diagnostic casque :** conserver les 12 événements physiques récents, horodatés et étiquetés par source, afin de savoir si le système transmet des KeyEvent bruts ou seulement un callback MediaSession sans durée.

Ces correctifs de code ne sont pas une validation matérielle. L'activation du service Accessibilité et le retour de test du POCO X7 Pro restent nécessaires.


## 1. Priorité absolue : réparer le dialogue vocal continu

### Constat vérifié dans le code 1.4.1
- `RecognitionListener.onResults` termine une capture puis traite la commande.
- Les réponses passent par `TextToSpeech`.
- À la fin de `senshin-reply`, `UtteranceProgressListener` ne relance que `WakeWordService.resume()`, et uniquement si `wakeWordEnabled` est vrai.
- Il ne redémarre pas systématiquement `SpeechRecognizer` pour poursuivre la conversation.
- Avec le réveil local actif, Senshin revient en veille et l'utilisateur doit redire « Senshin » ; sans ce réveil, la reconnaissance peut simplement rester arrêtée.
- La confirmation d'appel dispose en plus d'un effet spécifique qui démarre le micro, ce qui doit être fusionné avec la gestion générale afin d'éviter les doubles démarrages.

### Comportement cible
1. État de veille : seul le détecteur local Vosk écoute « Senshin » lorsque l'utilisateur l'a activé.
2. Déclenchement : mot de réveil, assistant Android, écouteur ou bouton œil ouvre une session vocale.
3. Écoute : Vosk est mis en pause, puis une seule capture de commande Android démarre.
4. Compréhension/action : Senshin traite la demande ou demande une précision.
5. Réponse : le microphone de commande reste arrêté pendant la synthèse vocale pour éviter que Senshin s'entende elle-même.
6. Reprise : après le signal de fin TTS, Senshin réouvre automatiquement une nouvelle capture pendant la session.
7. Fin de session : après une courte période sans réponse, ou sur « c'est tout », « merci », « arrête l'écoute » ou « au revoir », la session se ferme et le réveil Vosk reprend si activé.

### Règles de fiabilité
- Un seul propriétaire du microphone à la fois : Vosk OU SpeechRecognizer OU aucun pendant TTS.
- Une seule fonction centrale gère les transitions ; ne pas multiplier les boucles de relance dans les effets Compose.
- Ne jamais appeler `startListening` avant que la capture précédente ait produit `onResults` ou `onError`.
- Gérer également TTS non initialisé, erreur TTS, annulation, absence de parole, refus de permission, Bluetooth, appel entrant, écran verrouillé et restrictions batterie HyperOS.
- Les erreurs de reconnaissance sans parole ne doivent pas déclencher une boucle qui fait parler Senshin indéfiniment.
- Pour la session conversationnelle, utiliser des captures courtes successives plutôt qu'un flux infini `SpeechRecognizer` : la documentation Android prévient que ce service n'est pas conçu pour de la reconnaissance continue et qu'il peut transmettre l'audio à des serveurs distants.
- La confirmation « oui » / « non » d'un appel doit utiliser le même gestionnaire de session, sans écoute concurrente ni exécution involontaire.

Référence Android : https://developer.android.com/reference/android/speech/SpeechRecognizer

## 2. Fonctions quotidiennes proposées

### Spotify
Commandes envisagées :
- « Ouvre Spotify »
- « Mets ma musique » / « Mets en pause »
- « Passe la musique suivante » / « Reviens à la précédente »
- « Lance [titre / artiste / playlist] »
- « Qu'est-ce qui est en train de jouer ? »

Approche : commencer par lancer Spotify par intention Android. Pour contrôler le lecteur et obtenir le morceau en cours, étudier Spotify Android App Remote SDK, qui permet les commandes de lecture et les métadonnées après autorisation de contrôle par l'utilisateur. Ne pas baser le premier périmètre sur les commandes Playback de la Web API qui requièrent Premium. L'intégration App Remote officielle est présentée par Spotify comme SDK Beta ; vérifier ses prérequis réels pendant le développement.

Références :
- https://developer.spotify.com/documentation/android
- https://developer.spotify.com/documentation/web-api/concepts/scopes

### GPS / navigation
Commandes envisagées :
- « Navigue vers [lieu/adresse] »
- « Trouve [station-service / parking / adresse] »
- « Ouvre le GPS pour rentrer chez moi »

Approche : ouvrir Google Maps (ou l'application de navigation choisie) avec une destination et le mode navigation via des intents / Maps URLs. Pas besoin d'une clé Google Maps payante pour simplement ouvrir l'application et lui transmettre une destination. Si le lieu est ambigu, Senshin pose une question courte. L'adresse « domicile » ne doit être enregistrée qu'après choix explicite, et rester locale.

Référence : https://developers.google.com/maps/documentation/urls/android-intents

### Agenda
Commandes envisagées :
- « Ajoute un rendez-vous demain à 14 heures »
- « Mets mon rendez-vous à La Garde mardi à 9 heures »
- « Qu'est-ce que j'ai aujourd'hui ? »
- « Rappelle-moi 30 minutes avant mon rendez-vous »

Approche :
- Première étape sans permission de lecture : ouvrir l'agenda Android avec un formulaire d'événement prérempli (titre, début, fin, lieu, description) et laisser l'utilisateur confirmer l'enregistrement.
- Lecture des événements et « qu'est-ce que j'ai aujourd'hui ? » : demander explicitement `READ_CALENDAR` avant de lire l'agenda local.
- Écriture directe en arrière-plan : demander `WRITE_CALENDAR` uniquement si un besoin réel le justifie ; l'intention Android `ACTION_INSERT` est préférable au début.
- Toujours confirmer la date complète si « demain », « mardi » ou l'heure est ambiguë.

Référence : https://developer.android.com/guide/components/intents-common#AddAnEvent

### Rappels et tâches
Commandes envisagées :
- « Rappelle-moi demain à 8 heures de prendre mes affaires »
- « Ajoute du pain à ma liste de courses »
- « Qu'est-ce que je dois faire aujourd'hui ? »
- « Annule le rappel de 18 heures »

Approche : séparer nettement :
- rappels ponctuels avec notification et alarme locale ;
- événements d'agenda avec heure de début/fin et lieu ;
- tâches sans heure, conservées dans une liste locale ;
- rappels répétitifs de rondes, déjà présents dans l'application.

Ne pas prétendre qu'un rappel est programmé tant que l'alarme et la notification ne sont pas réellement enregistrées.

### Ouverture des applications
Commandes envisagées :
- « Ouvre Spotify »
- « Ouvre Maps »
- « Ouvre mon agenda »
- « Ouvre l'appareil photo »
- « Ouvre mes contacts »

Approche : lanceur vocal d'applications installé sur le téléphone. Si l'application n'est pas installée ou si le téléphone refuse l'ouverture, l'annoncer clairement. Ne pas afficher un catalogue de 50 boutons : commandes vocales naturelles et une liste interne minimale des raccourcis utiles.

### Messages et communications — étape ultérieure
- Préparer un SMS ou ouvrir une conversation WhatsApp avec un texte dicté.
- Relire le destinataire et le contenu avant envoi.
- Ne jamais envoyer un message, partager une position ou appeler un contact sur la seule interprétation du modèle IA : confirmation explicite requise.

## 3. Fonctions métier utiles à Senshinia
- Notes vocales horodatées plus faciles à dicter et à relire.
- Modèles de compte rendu d'incident avec qui / quoi / où / quand, puis relecture vocale avant sauvegarde.
- Lecture à la voix de la prochaine ronde, de l'heure du rappel et des tâches restantes.
- Raccourcis vocaux pour les actions fréquentes pendant un service, sans remplacer le logiciel ou les consignes officielles de l'employeur.

## 4. Expérience et interface
- Garder le grand œil Senshin comme action centrale.
- Afficher seulement l'état utile : veille, écoute, réflexion, réponse, action en cours ou erreur.
- Indiquer brièvement la transcription pour montrer ce que Senshin a entendu.
- Pas de doublon de contacts : le répertoire Android reste l'unique carnet.
- Paramètres courts : mains libres, téléphone/composeur, IA locale, autorisations réellement nécessaires.
- Chaque permission doit être demandée uniquement au moment d'utiliser la fonction correspondante.

## 5. Confidentialité, fiabilité et coût
- IA locale Gemini Nano en priorité, si AICore est disponible sur l'appareil.
- Aucun service génératif payant ou clé API distante ne doit être ajouté sans accord explicite.
- Lancement de Spotify, Maps et de l'agenda via applications installées avant toute intégration cloud.
- Ne pas envoyer des contacts, l'agenda, les notes ou la position à un service externe sans consentement clair.
- Toute action sensible (appel, message, partage de position, suppression, événement important) doit être confirmée ou présentée à l'utilisateur avant exécution.
- Les informations réellement récentes nécessiteront une source Internet ; l'IA locale seule ne doit pas prétendre être à jour.

## 6. Ordre conseillé pour la prochaine évolution
1. Corriger la boucle micro / conversation continue et les états audio.
2. Tester sur POCO X7 Pro : écran verrouillé, écouteurs Bluetooth, TTS, absence de réseau, confirmation d'appel.
3. Lancer les applications par la voix et intégrer Google Maps.
4. Intégrer la création d'événements dans l'agenda.
5. Ajouter les rappels liés à l'agenda et la liste de tâches vocale.
6. Étudier l'App Remote Spotify et ses conditions d'autorisation.
7. Ajouter ensuite les messages vocaux et outils de compte rendu de service.

Aucune de ces fonctions nouvelles n'est implémentée par le seul fait que cette feuille de route existe. Le périmètre exact doit être validé avant les modifications de code.


## Version 1.5.0 — fonctions ajoutées dans le code
- Conversation vocale multi-tours : reprise après TTS, Vosk en pause pendant la parole, fin de session explicite et relances silencieuses limitées.
- Spotify : contrôle de sessions média Android et métadonnées après activation d'« Accès aux notifications ».
- GPS : navigation vers une destination via intent Android.
- Agenda : création via formulaire ACTION_INSERT, lecture des événements du jour après permission READ_CALENDAR.
- Rappels à date et heure absolues.
- Liste de tâches locale chiffrée, ajout/lecture/validation/suppression à la voix.
- Ouverture d'applications courantes.


## Version 1.5.1 — correctif demandé le 20 décembre 2026

### Objectif : contrôler l'écoute sans laisser le micro ouvert
- L'œil central doit démarrer une session vocale si elle est fermée et arrêter la session si elle est déjà ouverte.
- L'arrêt manuel annule la capture Android en cours, ferme la session, bloque les callbacks de commande tardifs et annule une demande de confirmation d'appel non terminée.
- Si le mode réveil local Vosk est activé, il reprend en veille à l'arrêt manuel, tant qu'aucun appel téléphonique n'est actif.
- Un nouveau déclenchement écouteurs/Assistant pendant la session active ferme la session au lieu de relancer inutilement SpeechRecognizer.

### Objectif : double appui écouteurs
- Regrouper les événements Android `HEADSETHOOK`, `MEDIA_PLAY_PAUSE`, et les callbacks `onPlay` / `onPause` dans le même détecteur de double appui.
- Un appui isolé garde le contrôle lecture/pause ; un second événement dans la fenêtre de 500 ms ouvre Senshin.
- Les événements `MEDIA_NEXT` / `onSkipToNext` restent acceptés comme raccourci direct.
- Limite de plateforme : capture seulement possible si Android remet l'événement à la session MediaSession de Senshin. Le lecteur de musique prioritaire et les fonctions propriétaires du casque peuvent intercepter la touche. Aucun accès universel à tous les gestes Bluetooth n'existe dans le code actuel.

### Main courante de sécurité — demande à conserver
- Besoin exprimé : pouvoir ouvrir Senshin par double appui sur l'écouteur et dicter mains libres une main courante ou un compte rendu de service.
- État actuel : Notes vocales et tâches existent, mais le formulaire / modèle métier de main courante n'est pas encore implémenté comme un flux structuré.
- Conception proposée : date/heure des faits, lieu, personnes ou descriptions uniquement si nécessaires, faits observés, actions effectuées, témoins éventuels, suites à donner ; relecture vocale et confirmation avant sauvegarde.
- Ne pas enregistrer automatiquement des données sensibles inutiles, ni partager le compte rendu sans validation.

### À vérifier sur le téléphone
- Appui simple Spotify : garder son effet lecture/pause.
- Double appui avec Spotify à l'avant-plan.
- Double appui écran verrouillé.
- Double appui pendant une conversation Senshin pour arrêter le micro.
- Appui sur l'œil pour arrêter/redémarrer la conversation.
- Build 1.5.1 réussi : CI run `50606027168`; artefact `17357683104`; SHA-256 APK `4e64a1fa0e1c37144c23e161aa2062b0c460b2f7fe5b4cf35e7454468e2f00a6`.
- Fermeture pendant confirmation d'appel.
- Reprise Vosk sans double capture.


## Version 1.5.2 — état micro OFF global et persistant
- Ajoute microphone_manually_muted dans les préférences locales. Cette préférence prime sur l'activation du mot de réveil.
- Arrêt manuel : annule SpeechRecognizer, coupe le service WakeWordService/Vosk via stopService, bloque les reprises après TTS/timeout et conserve l'état à travers la réouverture de l'application.
- Relance explicite par bouton œil ou écouteur : efface le verrou, redémarre la capture de commande ; Vosk est suspendu pendant cette session et peut reprendre naturellement à sa fermeture si le mode réveil reste configuré.
- SenshinVoiceInteractionService.onReady() respecte également l'état OFF ; il n'est plus possible de relancer Vosk à l'initialisation assistant tant que l'utilisateur n'a pas réactivé explicitement le micro.
- En cas de refus de permission micro, le verrou est rétabli et Vosk ne démarre pas.
- UI : libellé sous l'œil indique micro désactivé / démarrer / désactiver.
- Version : 1.5.2 / versionCode 28.
- Build réussi : CI run 50606752156, artefact 17357873694, SHA-256 APK ba5a6f0ef6aabff399672f1694d5752a5ab5b9efeb85a7a9844c82216334eeca.
- À tester sur appareil : arrêt total, persistance OFF au redémarrage, activation avec œil/écouteur, routage réel du double appui dans HyperOS.


## 7. Directive générale : amélioration continue de toute l'application

Senshinia doit continuer à évoluer dans son ensemble. Cette feuille de route n'est pas une liste fermée et le projet ne doit pas s'arrêter à la version 1.5.2. À chaque reprise, examiner les fonctionnalités déjà présentes, les demandes conservées dans les journaux, les retours d'utilisation et les limites observées, puis maintenir un backlog priorisé.

Axes permanents à réévaluer :
- **Assistant et IA :** compréhension du langage naturel, dialogue, mémoire de session maîtrisée, réponses utiles, gestion des demandes ambiguës, fonctionnement local et limites clairement annoncées.
- **Voix et mains libres :** mot de réveil, qualité de transcription, bruit ambiant, TTS, conversations multi-tours, écouteurs, écran verrouillé, coupure réelle du micro, reprise fiable et consommation batterie.
- **Sécurité et téléphone :** appels et confirmations, contacts, urgences, composeur, états d'appel, robustesse et prévention des déclenchements accidentels.
- **Métier agent de sécurité :** rondes, minuteries, alertes, main courante structurée, rapports d'incident, modèles réutilisables, relecture/correction vocale et export maîtrisé.
- **Organisation personnelle :** notes, tâches, rappels, agenda, listes et commandes vocales cohérentes.
- **Applications et mobilité :** Spotify, GPS, navigation, ouverture d'applications, messages et intégrations utiles.
- **Interface et ergonomie :** identité visuelle Senshin, lisibilité, simplicité, retours d'état, navigation, réglages, accessibilité et adaptation aux écrans.
- **Qualité technique :** stabilité, démarrage, stockage et sauvegarde, migrations, permissions au bon moment, compatibilité Android/HyperOS, performances, autonomie, tests automatisés et non-régression.

Méthode : à chaque session, identifier les améliorations à plus forte valeur, les classer par priorité, vérifier leur faisabilité et leurs effets secondaires, puis avancer par changements petits et vérifiables. Les idées de cette liste ne sont pas toutes des fonctions déjà disponibles ni une autorisation d'ajouter des services payants ou des permissions sensibles. Valider avec l'utilisateur les choix structurants, les coûts, les échanges de données et les changements qui modifient fortement l'expérience.


## Version 1.5.3 — état du chantier rondes et commandes casque

**Statut : implémenté et compilé ; tests matériels en attente.**

- Onglet Rondes et écran dédié retirés ; Notes conservé.
- Planification vocale avec fréquence, heure de début et heure de fin ; prise en charge des plages de nuit traversant minuit et répétition quotidienne jusqu'à arrêt demandé.
- Notification sonore locale en quatre bips et vibration ; son à l'heure prévue par défaut, avance facultative de 5/10 minutes et retour à l'heure exacte par commande.
- Autorisation « Alarmes et rappels » requise sur certains appareils Android récents pour obtenir la précision exacte ; sans elle, le système peut différer l'alarme.
- Routage de l'action Android `VOICE_COMMAND` vers `MainActivity` déclaré au manifeste ; service casque consomme les key-up des événements pris en charge.
- CI run 207 réussie pour le commit de code `dc5d1f21ff833b5ecd29932fd52a45ad7a23c2ef`. APK preview artifact `17484047089`, SHA-256 `487b5fb74fbe3d95b6570ff2702306438fdc28f609d30cc5df5982d36ba8de93`.
- Restant : vérifier sur POCO X7 Pro les gestes réellement émis par les écouteurs, l'ouverture de l'écoute, les bips/vibrations à l'heure, l'avance, l'arrêt et la restauration après redémarrage. Ne pas déclarer la commande casque terminée avant ce test.


## Version 1.5.4 — plage unique de ronde, arrêt à la fin de mission

**Statut : implémenté et compilé ; tests horaires réels encore à faire.**

- Une commande avec intervalle et deux horaires programme une seule mission. Les heures de nuit traversant minuit sont acceptées.
- Le premier rappel se cale sur le début demandé, les suivants suivent l'intervalle. La dernière alerte est forcée à l'heure de fin même si l'intervalle ne divise pas le temps total.
- Après cette alerte, le planning est désactivé. Il ne redémarre jamais le lendemain ; une nouvelle commande est nécessaire pour chaque mission.
- Une commande sans horaires ne crée plus de rappels non bornés : Senshin demande le début et la fin. Les anciennes répétitions illimitées non bornées ne sont pas restaurées.
- L'avance de 5/10 minutes s'applique aux rondes intermédiaires ; la dernière alerte de fin reste à l'heure prévue.
- CI run 212 réussie pour le commit d0284d5c133d3ddae6fba1d7bca2f22209e45b47. Artefact preview 17489190112, SHA-256 APK f978ac8038f93e48234ede7375a6371aa93b3d3d7789a00efa4164d54b3dd619.
- Retour utilisateur : double appui écouteur fonctionnel sur son appareil après installation de 1.5.3.
- Tests restants : valider 08–20, 20–08, 07–13 avec pas qui ne tombe pas juste, son/vibration et l'absence de rappel le lendemain.

## Version 1.5.7 — fondation du mode urgence

**Statut : code implémenté et compilé ; validation matérielle et téléphonique non effectuée.**

- Commande « active le mode urgence » : appel direct au 17 sans validation vocale supplémentaire, puis SMS de localisation aux trois contacts configurés.
- Mode silencieux : maintien 5 s du bouton pause des écouteurs ou de Volume + du téléphone ; déclenchement d'une tentative d'appel au 17 et SMS aux trois contacts, avec un SMS initial au 114.
- **Comportement historique 1.5.7, remplacé en 1.5.8 :** test physique de 2 minutes. Le test courant est demandé à la voix, choisit son destinataire et reste armé en mémoire jusqu'au prochain maintien physique unique, à une annulation ou à l'arrêt du processus. Rien n'est persisté ni réarmé après mise à jour.
- Contacts saisis dans l'application et chiffrés localement. Aucun numéro de téléphone n'est stocké dans ce dépôt public.
- Permissions : CALL_PHONE, SEND_SMS, localisation en arrière-plan et service d'accessibilité facultatif. L'utilisateur doit les préparer avant une mission.
- La permission SEND_SMS est hard-restricted et peut être refusée si l'installateur ne l'a pas allowlistée. L'accès « Toujours autoriser » à la localisation se règle séparément dans Android 11+.
- Android peut basculer les appels d'urgence vers son composeur préchargé. La lecture TTS par le InCallService Senshinia n'est donc pas garantie pour le 17, même si le message est audible lors d'un appel de test à un numéro personnel.
- Le SMS 114 est un premier signalement si parler est réellement impossible ou dangereux ; le service peut poser des questions et ce flux n'intègre pas l'échange de suivi. Ne pas promettre un départ des secours sur le seul envoi d'un SMS.
- CI run 223 réussie, commit de code `ef9fd4850b3dc784b3f4013e4c3c00252f745735`, artefact preview `17492325798`, SHA-256 `ef9fa3191076977b466c4d0830a4b941f19f9df4693e0d2a2d9b757c9e8e7f5a`.
- Tests matériels obligatoires : SMS test reçu, TTS entendu par le contact, maintien pause et Volume + en mode test, appel réel jamais déclenché en essai, position avec écran verrouillé, wake word dans le bruit. Le code compilé n'est pas un mode urgence certifié.

### Prochaines priorités

1. Fiabiliser davantage le réveil « Senshin » dans le bruit, évaluer un détecteur dédié tout en préservant le traitement local et une bonne autonomie.
2. Tester la chaîne réelle d'urgence uniquement via le contact de test (pas de 17/114) ; documenter les permissions impossibles ou restrictions du POCO.
3. Étudier une personnalisation du mot de réveil à la voix, sans la considérer comme une sécurité biométrique.
4. Construire ensuite un planning de travail réutilisable : jours, site, début/fin, nombre/fréquence des rondes.
5. Spotify (lancement par nom) reste différé.




## Version 1.5.8 — test physique d'urgence explicite et réglages Volume +

**Statut : code implémenté et compilé ; test matériel et test réel de la page Samsung non effectués.**

- L'ancien test temporisé enregistré dans les préférences est retiré. Aucun test ne se réarme automatiquement au lancement ou après une mise à jour.
- Commande vocale : « Senshinia, faisons un mode test d'urgence ». Senshinia demande le destinataire.
- Destinataires possibles : Maman/Papa/Anna si enregistrés dans la configuration d'urgence ; un autre contact du répertoire Android ; ou un numéro dicté directement.
- Comportement historique de 1.5.8 : test armé 60 secondes. Remplacé par 1.5.9, qui garde l'armement en mémoire jusqu'au prochain maintien de cinq secondes, à une annulation ou à l'arrêt du processus.
- Une mise à jour, un redémarrage ou la fermeture du processus efface le test armé ; aucune valeur persistante ne peut détourner un déclenchement ultérieur.
- Les numéros d'urgence sont rejetés comme destinataires de test. L'événement doublon juste après le test est ignoré pour éviter un appel d'urgence issu du même maintien.
- Une commande vocale d'urgence réelle annule le test et poursuit le vrai appel au 17.
- Paramètres : lien profond vers la fiche Android du service d'accessibilité si disponible ; repli vers la liste générale. État de service lu via les réglages sécurisés Android ; validation manuelle obligatoire par l'utilisateur.
- Commandes utiles : « annule le test » pendant l'attente ou avec un test armé ; « fais un mode test d'urgence » pour réarmer après l'essai.
- CI run 230 réussie, commit de code `0dddd794f7a95f7d0565e43af0aa90489ca5a2b5`, artefact preview `17492872407`, SHA-256 APK `f4915b7ae053311d55a783914c4f03c227eaecf7c986e5c9a0b7eb7282e372af`.

### Tests matériels requis
1. Ouvrir Paramètres > Mode urgence et toucher « Activer Volume + — Senshinia ». Vérifier que l'écran détail du service s'ouvre ; sinon vérifier le repli vers Accessibilité générale.
2. Sur Samsung/POCO, trouver « Senshinia — bouton d'urgence », activer « Utiliser le service », confirmer, revenir dans Senshinia et utiliser « Vérifier l'activation de Volume + ».
3. Dire « Senshinia, faisons un mode test d'urgence », choisir un proche ou un numéro personnel, maintenir pause 5 s, puis vérifier appel et SMS test.
4. Redemander un mode test, choisir le destinataire, maintenir Volume + 5 s, vérifier appel et SMS test.
5. Vérifier qu'un deuxième maintien non réarmé lance le vrai scénario d'urgence et ne reste pas en mode test. Ne pas tester réellement le 17/114 ; vérifier ce point par inspection du code et par la consommation de l'état.
6. Fermer l'application ou la mettre à jour avant d'utiliser le bouton : aucun test ne doit survivre au processus ou à la mise à jour.
7. Le succès CI ne prouve pas que le routage des touches fonctionne sur les écouteurs ou le POCO X7 Pro.



## Version 1.5.9 — demande de test simplifiée
- Reconnaître directement « test appel d'urgence », « test d'appel d'urgence », « fais un test d'appel d'urgence » et les variantes contenant test + urgence/appel/bouton/Volume +/pause.
- Demander uniquement le destinataire : nom d'un contact configuré, contact du répertoire ou numéro dicté, y compris le numéro personnel.
- Après sélection, le prochain maintien de cinq secondes déclenche un seul appel et un SMS de test vers ce numéro uniquement. Pas de délai d'une minute ; armement en mémoire jusqu'au geste, annulation ou arrêt du processus. Aucune persistance après redémarrage ou mise à jour.
- Ne jamais tester avec les numéros de secours ; validation physique à réaliser sur le POCO et les écouteurs.

- Nouvel élément A5 : annonce du correspondant et demande de réponse uniquement avec les écouteurs Bluetooth précisément autorisés ; examiner ROLE_CALL_SCREENING pour l'identification, préserver le téléphone natif et valider séparément la réponse vocale (acceptRingingCall dépréciée et permission ANSWER_PHONE_CALLS). Aucun comportement d'appel n'est encore codé ou activé.
