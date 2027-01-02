## Senshinia 1.10.50 — sortie du clavier DTMF pendant un appel (2 janvier 2027)

- Correctif ciblé sur `feature/native-dialer-foundation` : l'écran du clavier DTMF affiche maintenant un bouton visible **« Retour aux commandes d'appel »** pour retrouver Muet, Clavier, Haut-parleur, Bluetooth, Attente et Nouvel appel.
- Le bouton Retour Android ferme d'abord le clavier DTMF et reste sur l'écran de l'appel. Il ne raccroche pas et ne ferme pas l'activité d'appel.
- Le bouton rouge « Raccrocher » reste la seule commande de fin d'appel dans l'écran Senshinia.
- Version candidate `1.10.50` / code `118`. Tests et compilation Preview à contrôler dans GitHub Actions.
- Vérification matérielle encore requise sur POCO X7 Pro / HyperOS : ouvrir le clavier pendant un appel ordinaire, envoyer une touche DTMF, revenir par le bouton intégré puis par Retour Android, confirmer que l'appel reste actif et que les commandes réapparaissent.

---

## Senshinia 1.10.49 — affichage des noms de contacts pendant les appels (2 janvier 2027)

- Correctif sur `feature/native-dialer-foundation` uniquement : le contrôleur Telecom ne se limite plus à `Call.Details.callerDisplayName`, souvent vide pour les appels sortants.
- Résolution du numéro via `ContactsContract.PhoneLookup`, puis comparaison du répertoire avec `PhoneNumberUtils.compare` et normalisation des formats français `06…` / `+336…` / `00336…`.
- Le nom trouvé est affiché sur l'écran d'appel et transmis aux notifications/appels entrants/manqués via le même modèle Telecom.
- Permission `READ_CONTACTS` vérifiée avant toute lecture ; si le contact n'est pas résolu, affichage de repli sur le numéro inchangé.
- Tests unitaires ajoutés pour les formats nationaux/internationaux, les espaces et les numéros différents.
- Version candidate `1.10.49` / code `117`. Build CI à contrôler ; le test final sur le POCO X7 Pro/HyperOS reste nécessaire pour confirmer le rendu sur l'appareil.
- Aucun changement des autres écrans, aucun rôle Téléphone par défaut activé, aucun appel d'urgence utilisé en test.

---

## Senshinia 1.10.43 — envoi SMS, reprise micro et veille (2 janvier 2027)

- Version candidate : `1.10.43` / `versionCode 111`, branche `feature/native-dialer-foundation` uniquement.
- **Messages :** conserver l'application Messages Android actuelle comme application SMS par défaut. Après dictée du destinataire et du texte, Senshin demande une confirmation vocale oui/non, puis envoie le SMS via `SmsManager` sans ouvrir de brouillon ni exiger un second appui sur Envoyer. Android enregistre le SMS envoyé dans le SMS Provider lorsque Senshinia n'est pas l'application SMS par défaut ; le message doit donc apparaître dans la conversation Messages habituelle. Senshinia ne demande ni `ROLE_SMS` ni `READ_SMS`. Une permission `SEND_SMS` est demandée au premier envoi confirmé. Cette API couvre les SMS classiques, pas l'envoi RCS de Google Messages.
- **Micro :** un refus de permission Android n'est plus enregistré comme une désactivation manuelle de l'utilisateur. Si aucun moteur SpeechRecognizer n'est présent, Senshinia tente de le recréer avant d'abandonner ; la fin des tentatives de transfert réinitialise aussi l'état « activation du micro ».
- **Notification de réveil :** au retour dans l'application, Senshinia demande la reprise du service de veille uniquement si la préférence, le rôle Assistant, le modèle et la permission micro sont valides et qu'aucune conversation/enregistrement n'est en cours. Le garde-notification périodique du service est conservé.
- **Activité :** le correctif de défilement 1.10.42 est conservé sans réécriture de l'interface ni de l'onglet Enregistrements.
- **Non-régression :** `main` et `android-native` restent intactes. Aucun rôle Téléphone ou SMS par défaut n'est activé. Les autres écrans, services, Spotify, rondes, notes, enregistrements et appels restent hors périmètre de refonte.
- **Build vérifié :** GitHub Actions #791 / run `53252784626`, conclusion **success**, commit `24c7c0b9bb4451fbfd0d701c4cd16ce7dff0de35`. Tests unitaires, `assembleDebug` et téléversement de l'artefact Preview réussis.
- **APK Preview :** artefact `senshin-ia-preview-debug-apk`, ID `18446933409`, archive ZIP SHA-256 `eeb0b39c1c2fc32a8e1706a87b65b4ad2d112e787c2bcf85d1cf6540f927dcbc`. APK extraite `SenshinIA-Preview-1.10.43.apk`, 54 487 240 octets, SHA-256 `8cd6cb8ec4695e614c374bfe81d7e9aec284df6d443efb1678c8839dcd2ca066`. Archive et APK contrôlées ; intégrité ZIP sans erreur.
- **Release signée :** non produite : secrets privés de signature non configurés. La livraison est l'APK Preview/debug `fr.senshin.ia.preview`, signée avec la clé stable Preview du projet.
- **Validation appareil restante :** envoi réel avec SIM/réseau, présence dans Messages, reprise du réveil et micro restent à vérifier sur le POCO X7 Pro / HyperOS. La compilation ne prouve pas le comportement matériel. Aucun numéro d'urgence n'a été utilisé pour tester.
 
---

## Senshinia 1.10.42 — correctif de défilement Activité (2 janvier 2027)

- Version candidate : `1.10.42` / `versionCode 110`, branche `feature/native-dialer-foundation`.
- Correction : l'espace Activité HOME est maintenant contenu dans un `Box(Modifier.padding(innerPadding))` du Scaffold. Le `verticalScroll` existant peut défiler au-dessus de la barre de navigation ; la carte Enregistrements en bas n'est plus recouverte.
- Le micro et la reconnaissance vocale sont laissés inchangés depuis la version 1.10.41 validée par l'utilisateur.
- Téléphone : aucune bascule ROLE_DIALER ; audit de parité à poursuivre avant toute proposition d'application par défaut.
- Build # à lancer/contrôler après ce commit. Aucun test physique POCO X7 Pro/HyperOS n'a encore été effectué sur ce correctif.

---

## Senshinia 1.10.41 — Assistant et socle Téléphone (2 janvier 2027)

- **Branche :** `feature/native-dialer-foundation` uniquement ; `android-native` reste intacte.
- **Version candidate :** `1.10.41` / `versionCode 109`. Le workflow #772 / run `53248475582` a validé les tests et la compilation Preview du code avant ce simple bump de version. Vérifier le nouveau run après bump et son artifact avant distribution.
- **Assistant :** l'œil central active/coupe le micro ; le bouton « Afficher la conversation » ouvre/masque l'historique et la saisie ; l'état « actif » n'est affiché qu'après `onReadyForSpeech`.
- **Voix :** au plus deux reprises automatiques ; le moteur est recréé avant la dernière reprise ; le TTS est interrompu si l'utilisateur réactive le micro. Le transfert Vosk/SpeechRecognizer est évité si le modèle de veille n'est pas prêt. Aucun test matériel POCO X7 Pro/HyperOS n'a encore confirmé le micro.
- **Réglages :** page condensée ; Spotify et Sécurité/diagnostics repliables ; bouton vers le réglage Android des alertes d'appel plein écran.
- **Téléphone :** appel sortant ouvre l'écran InCall quand Android l'autorise et garde une notification persistante pour revenir à l'appel ; `USE_FULL_SCREEN_INTENT` déclaré ; audio Bluetooth/haut-parleur seulement si Telecom les annonce disponibles ; bouton « Fusionner » seulement si Telecom expose un appel fusionnable.
- **Limites obligatoires :** aucun rôle `ROLE_DIALER` demandé ; appel entrant/sortant, écran verrouillé, multi-SIM, audio et redémarrage restent à valider sur l'appareil avant tout remplacement du téléphone système. La commande d'urgence existante reste liée au composeur Android/accessibilité ; ne pas la présenter comme garantie. Aucun numéro d'urgence ne doit être utilisé pour tester.
- **Signature :** l'APK Preview utilise `fr.senshin.ia.preview` et s'installe à côté de l'application principale. La build Release signée est sautée tant que la clé privée originale n'est pas fournie/configurée.

---

## Correctifs Assistant / Téléphone — 2 janvier 2027 (candidat en validation)

- Les changements restent sur `feature/native-dialer-foundation` ; `android-native` reste intacte.
- Assistant : œil central cliquable pour activer/couper le micro ; bouton « Afficher la conversation » pour déplier le fil et le composeur ; état de démarrage distinct de l'écoute réellement confirmée par `onReadyForSpeech`.
- Capture vocale : deux reprises automatiques maximum ; recréation du moteur vocal avant la seconde reprise ; arrêt du TTS quand l'utilisateur ouvre le micro pour éviter que Senshinia ne capte sa propre voix.
- Transfert Vosk → SpeechRecognizer : ne pas attendre un micro de veille qui n'est pas utilisable ; ignorer le transfert si le modèle de réveil n'est pas prêt ; ne pas relancer la veille quand modèle ou permission manque. L'utilisation réelle du micro reste à tester sur POCO X7 Pro/HyperOS.
- Réglages : page condensée ; Spotify et Sécurité/diagnostics repliables ; accès aux réglages Android des alertes d'appel plein écran.
- Téléphone : écran sortant ouvert à l'ajout d'un appel, notification persistante pour revenir à l'appel si Android bloque l'ouverture ; sortie Bluetooth/haut-parleur activée seulement si Telecom l'annonce ; fusion réelle uniquement quand une autre communication est déclarée « conferenceable ».
- Manifeste : déclaration `USE_FULL_SCREEN_INTENT`. Le droit spécial Android 14+ doit être vérifié sur l'appareil.
- Sécurité : aucun rôle `ROLE_DIALER` demandé. La version n'est pas autorisée à remplacer le téléphone principal avant essais entrants/sortants, appels manqués, écran verrouillé, audio, SIM et redémarrage sur le POCO. Aucun appel vers un numéro d'urgence pour tester.
- Version Gradle toujours 1.10.40 / code 108 à ce stade ; versionnement du correctif après compilation CI.

---

## Senshinia 1.10.40 — APK de validation Téléphone / Assistant (1 janvier 2027)

- **Branche :** `feature/native-dialer-foundation`. La branche de production `android-native` reste inchangée.
- **Version :** `1.10.40` / `versionCode 108`. La CI génère un APK Preview et, si le secret de signature est disponible, un APK Release signé avec la clé de l'application.
- **Visuel :** maquette validée comme référence fixe : noir/bleu nuit, rouge Senshinia, œil central, cartes arrondies, cinq onglets. Pas de nouvelle planche d'images à produire.
- **Messages :** reste l'application Android existante. Senshinia n'a plus d'onglet, de boîte de réception SMS ni de rôle SMS ; aucune permission READ_SMS/SEND_SMS et aucun intent SMS intercepté. Les boutons ouvrent l'application Messages native. La commande vocale de rédaction préremplit un brouillon natif après confirmation, puis l'utilisateur vérifie et appuie sur Envoyer. La commande de lecture ouvre Messages ; Senshinia ne prétend pas lire le contenu à voix haute.
- **Téléphone :** ACTION_DIAL transmis au clavier Senshinia ; appels sortants via Telecom seulement si ROLE_DIALER est déjà détenu, sinon repli sur le composeur système ; écran InCall et notification entrante/manquée prévus par le contrôleur ; historique du journal Android avec permission et rappel.
- **Sécurité :** aucun rôle ROLE_DIALER n'est activé automatiquement. Les notifications InCall ne pourront être validées qu'après attribution du rôle et essais sur l'appareil. Ne pas faire d'appel vers un numéro d'urgence pour tester.
- **Voix :** l'assistant existant et la détection Vosk restent préservés. Android/HyperOS peut interrompre l'audio ; aucune écoute 24/7 sans interruption n'est garantie.
- **Validation :** CI Release à contrôler sur le commit courant. Aucun test matériel POCO X7 Pro/HyperOS n'a encore été réalisé. Ce candidat n'est pas encore la validation finale d'un téléphone principal.

---

## Refonte Senshinia — état de travail du 1 janvier 2027

- **Branche isolée :** `feature/native-dialer-foundation`. La branche de référence `android-native` n'a pas été modifiée.
- **Référence visuelle :** la maquette quatre écrans approuvée par l'utilisateur reste la référence fixe : noir bleuté, cartes bleu nuit, blanc, rouge Senshinia, orbite/œil et navigation basse à cinq destinations. L'icône adaptative existante avec l'œil rouge est conservée ; le fond et l'icône monochrome ont été harmonisés.
- **Accueil :** identité SENSHIN blanche + IA rouge ; raccourcis Appeler, Messages, Agenda et Musique, SOS et prochaine action.
- **Assistant :** écran de conversation écrit/vocal raccordé à l'historique chat existant ; microphone, envoi texte et arrêt de la réponse vocale appellent les fonctions existantes.
- **ACTION_DIAL :** MainActivity reçoit les intents de numérotation Android, transfère le numéro vers le clavier Senshinia et revient à l'onglet Téléphone.
- **Télécom :** SenshinInCallService, SenshinInCallActivity et SenshinCallActionReceiver sont déclarés dans le manifeste. Le contrôleur utilise les états Telecom et expose les actions d'appel et les notifications entrantes/manquées déjà écrites dans `SenshinTelecom.kt`.
- **Appels sortants :** le clavier essaie `TelecomManager.placeCall` uniquement lorsque le rôle ROLE_DIALER est déjà détenu ; sinon, ouverture du composeur Android actuel en repli.
- **Sécurité de déploiement :** aucun dialogue ROLE_DIALER n'est demandé et aucun rôle par défaut n'a été changé. Le SMS natif/ROLE_SMS, l'historique d'appels complet, les appels multiples, le filtrage, les essais HyperOS et la fiabilité du microphone restent à développer/valider. Ne pas présenter cette version comme le téléphone principal final.
- **CI :** run Android #721 / 53098157494 lancé sur le commit `2f6eb26fb61e52aef049db32ed028a9af7877439` ; résultat à contrôler avant de déclarer la compilation réussie.
- **Aucun test d'urgence réel n'est utilisé. Aucun appel vers un numéro d'urgence ne doit être fait pour tester.**

---

## SenshinIA 1.10.39 — appels d'urgence vocaux immédiats et transfert micro sécurisé (1 janvier 2027)

- **Version source :** 1.10.39 / `versionCode 107`, branche `android-native`.
- **Commande vocale d'urgence :** une demande explicite reconnue à la voix pour les pompiers (18), le SAMU (15), le SAMU social (115), la police/gendarmerie (17), le 112, le 197 ou les autres numéros pris en charge est transmise immédiatement au parcours adapté ; aucun deuxième « oui » n'est demandé. Une demande écrite et un appel ordinaire à un contact conservent leur confirmation.
- **Priorité aux secours :** le routage des services d'urgence est évalué avant une confirmation de contact en attente et avant la recherche dans le répertoire. Les variantes reconnues comme « appelle le pompier maintenant », « appelle la police tout de suite » ou « appelle les gendarmes » ne doivent pas être détournées vers un contact enregistré. La police municipale reste un cas local distinct.
- **114 et numéros spécialisés :** le 114 est identifié comme Urgence 114 (SMS, tchat ou visioconférence), pas comme un appel vocal classique ; Senshin affiche les bons moyens de contact au lieu de tenter un appel téléphonique trompeur. Le SAMU social est distingué du SAMU médical (115 au lieu de 15). Le 197 est ajouté pour l'alerte attentat / enlèvement.
- **Limite Android / appel sans toucher l'écran :** Senshin ne remplace toujours pas l'application Téléphone. Si le service « Senshin IA — bouton d'urgence » est activé dans Accessibilité, Senshin ouvre le composeur natif et tente de sélectionner le bouton Appeler après vérification du numéro exact. HyperOS ou l'interface du composeur peut empêcher ce clic ; dans ce cas le composeur reste ouvert et l'appel doit être lancé manuellement. Un clic envoyé ne prouve pas que l'appel est connecté.
- **Appel réellement mains libres :** sans dépendre de l'accessibilité du composeur, il faudrait faire de Senshin une application Téléphone Android complète et demander à l'utilisateur le rôle système Téléphone par défaut. Cela remplace la gestion actuelle des appels entrants/sortants et exige une vraie interface d'appel ; ce changement n'est pas activé dans cette version.
- **Solution de secours du téléphone :** configurer séparément le SOS d'urgence intégré à Android/HyperOS (réglages Sécurité et urgence, raccourci par cinq pressions rapides sur Alimentation, actions automatiques disponibles selon le modèle). Cette voie ne dépend pas du micro de Senshin.
- **Transfert du microphone :** Senshin attend maintenant une confirmation réelle de libération du micro Vosk/AudioRecord avant de démarrer SpeechRecognizer. Après 6 secondes, une seconde demande de pause est envoyée et l'application attend encore 3,5 secondes. Si la libération n'est toujours pas confirmée, la capture concurrente est bloquée et un état d'échec est affiché au lieu de lancer deux moteurs micro en même temps.
- **Reconnaissance française :** le temps de silence de fin de phrase demandé au moteur passe à 5 secondes (silence partiel : 3 secondes) et les formulations des secours sont ajoutées au vocabulaire de biaisage Android. Les moteurs Android peuvent ignorer ou limiter ces paramètres ; aucune application ne peut garantir la bonne transcription dans tout bruit ambiant.
- **Tests :** tests unitaires supplémentaires pour les variantes « pompier », « police » et « gendarmes ». Aucun numéro d'urgence réel n'est utilisé pour les essais automatisés.
- **Validation appareil :** le build et les tests automatisés doivent réussir dans GitHub Actions. Le microphone physique, la détection depuis les écouteurs et le clic du composeur restent à valider sur le POCO X7 Pro / HyperOS ; ne pas annoncer ce comportement matériel comme validé avant essai réel.
- **Préservation :** l'application Téléphone habituelle, la SIM, les rondes, les alertes sonores/vibrations, les contacts, les notes et les autres commandes ne sont pas remplacés.

---

## SenshinIA 1.10.38 — correction du transfert micro et routage des secours (1 janvier 2027)

- **Version source :** 1.10.38 / `versionCode 106`, branche `android-native`.
- **Commande dans la phrase de réveil :** le détecteur Vosk ne transfère plus le microphone sur une hypothèse partielle « Senshin ». Il attend la fin de l'énoncé, extrait la commande qui suit le mot de réveil et la transmet directement à MainActivity. « Senshin, appelle les pompiers » ne doit plus perdre les mots prononcés après « Senshin » pendant le transfert vers Android SpeechRecognizer.
- **Routage des secours avant les contacts :** les formulations explicites pompiers / sapeurs-pompiers, SAMU, police / gendarmerie, secours et numéros 15, 17, 18, 112, 114, 115, 119, 191 et 196 sont résolus par `EmergencyVoiceRouter` avant toute recherche dans le répertoire. « Pompiers » ne peut donc plus être détourné vers un contact enregistré sous ce nom. La police municipale reste un cas local séparé.
- **Micro de conversation :** délai de fin de phrase demandé au moteur Android réduit, vocabulaire des secours ajouté aux termes de biais linguistique, reprises du moteur existantes conservées.
- **Appel après « oui » :** la tentative d'accessibilité vérifie toujours le numéro exact et un bouton Appeler du composeur natif ; la fenêtre de recherche et le nombre de tentatives sont élargis pour les transitions lentes d'HyperOS. Senshin IA ne devient pas l'application Téléphone par défaut.
- **Limite non masquée :** un build ou un clic d'accessibilité ne prouve pas qu'un appel a été établi. Android réserve l'appel d'urgence direct via TelecomManager au composeur par défaut ou à une application système préinstallée ; le chemin Senshin sans remplacement du composeur reste une tentative contrôlée, pas une garantie à 100 %.
- **Tests automatisés :** ajout de tests unitaires des routages 15/17/18/112/114/115/119/191/196, des formulations de secours et de la priorité sur le répertoire ; le workflow CI exécute maintenant `testDebugUnitTest` avant `assembleDebug`.
- **Préservation :** l'application Téléphone habituelle, la SIM et la ligne de l'utilisateur restent inchangées ; aucun appel de secours réel n'est utilisé pour les tests.

---

## SenshinIA 1.10.37 — nettoyage du téléphone et restauration du mode urgence (1 janvier 2027)

- **Version source :** 1.10.37 / `versionCode 105`, branche `android-native`.
- **Nom affiché :** `Senshin IA` pour la Preview et la version Release.
- **Package Preview :** le suffixe technique `.preview` est conservé afin de ne pas tenter de remplacer une installation Release signée avec une autre clé. Le nom visible reste simplement « Senshin IA ».
- **Nettoyage téléphone :** suppression de l'activité Senshin de type `ACTION_DIAL`, de son `InCallService` et de l'écran d'appel incomplet. Senshin ne se présente plus comme une application Téléphone et ne demande jamais `ROLE_DIALER`.
- **Mode urgence existant :** le déclenchement physique/vocal du mode urgence retrouve son chemin d'origine : ouverture du composeur Android choisi par l'utilisateur sur le 17 et conservation des alertes/SMS/position. Cette voie n'est plus détournée par l'automatisation de clic.
- **Appel vocal confirmé :** la demande « appelle les forces de l'ordre » conserve la confirmation « oui/non ». Après « oui », Senshin ouvre le composeur Téléphone habituel et tente l'action d'accessibilité bornée sur le bouton Appeler ; si le service ou le bouton n'est pas accessible, le composeur natif reste ouvert comme solution de repli.
- **Build CI vérifié :** GitHub Actions #671, run `53081508282`, conclusion **success**, commit `0422fb05dc8c0453661d2370222f83170316f5e3`. Compilation Preview et téléversement de l'artefact réussis.
- **Artefact Preview :** ID `18378725534`, ZIP `senshin-ia-preview-debug-apk`, 26 854 322 octets ; SHA-256 ZIP `5ce5f7bce68c5964016b317c020335230ffca6a0d503b69927f3f1cfa800f48a`.
- **APK Preview extraite :** `SenshinIA-1.10.37.apk`, 54 299 318 octets ; SHA-256 `e340e677ea3aa60148eee709f1964634bda4ee2cde519a30a0478dee349863b5`. L'archive ZIP et l'APK passent `unzip -t`, sans erreur.
- **Validation appareil restante :** aucun appel d'urgence ni test de clic sur le POCO X7 Pro/HyperOS n'a été exécuté. La compilation ne prouve pas le comportement du service d'accessibilité sur le téléphone.
- **Préservation :** reconnaissance vocale, raccourci Volume +, SMS d'urgence, contacts, rondes, sons et vibrations conservés.

---

## SenshinIA 1.10.36 — aperçu clairement séparé de l'application principale (1 janvier 2027)

- **Version source :** 1.10.36 / `versionCode 104`, branche `android-native`.
- **Nom du build Preview :** le nom affiché dans le lanceur Android devient « Senshinia Preview » au lieu de « Senshinia » pour distinguer l'APK de test de l'application standard.
- **Package :** le build Preview reste `fr.senshin.ia.preview`, indépendant de l'application principale `fr.senshin.ia`. Installer cette Preview ne remplace pas l'application standard.
- **Fonctions incluses :** correction 1.10.35 de la reconnaissance des demandes d'appel à la police/gendarmerie, et automatisation d'accessibilité 1.10.34.
- **Téléphone par défaut :** Senshinia Preview ne demande pas le rôle `ROLE_DIALER` et ne remplace pas l'application Téléphone Android.
- **Confirmation :** l'appel vers les secours reste soumis à « oui/non ». Après « oui », ouverture du composeur natif et tentative d'action Appeler si le numéro exact et le bouton sont accessibles.
- **Build CI vérifié :** GitHub Actions #653, run `53080161174`, conclusion **success**, commit `91324c61fa92b316189eb2de2565061cf3d2a886`, branche `android-native`. `assembleDebug` et téléversement de l'artefact réussis.
- **Artefact Preview :** ID `18377862598`, ZIP 26 878 718 octets ; SHA-256 ZIP `40fa47e000d6f7866e47adc7eb38eaf548696e556612698ae40f611d87752c68`.
- **APK Preview extraite :** `Senshinia-Preview-1.10.36.apk`, 54 315 966 octets ; SHA-256 `8261a46a412021e768b3e6ce19cbe350173e8c98f9a64487034c579fe2e708ae`. ZIP et APK passent `unzip -t`, sans erreur.
- **Limite de validation matérielle :** la reconnaissance et le clic d'accessibilité restent à tester sur le POCO X7 Pro/HyperOS. Aucun appel vers un numéro d'urgence n'a été utilisé pour tester.
- **Préservation :** rondes, sons et vibrations non modifiés.

---

## SenshinIA 1.10.35 — correction de la reconnaissance vocale des appels police/gendarmerie (1 janvier 2027)

- **Version source :** 1.10.35 / `versionCode 103`, branche `android-native`.
- **Détection des demandes :** prise en charge renforcée des variantes usuelles (« appelle-moi les forces de l'ordre », « appelle la police, s'il te plaît », « contacte la gendarmerie », ainsi que les formulations déjà prises en charge).
- **Confirmation :** l'appel vers le 17 reste soumis à la confirmation vocale « oui/non ». Cette correction ne supprime pas cette confirmation.
- **Téléphone par défaut :** Senshinia ne demande pas le rôle `ROLE_DIALER` et garde le téléphone natif choisi par l'utilisateur.
- **Après « oui » :** l'application Téléphone habituelle est ouverte et le service d'accessibilité tente le clic contrôlé décrit en 1.10.34.
- **Paramètres :** correction du texte qui indiquait encore à tort que Senshinia devait être l'application Téléphone par défaut.
- **Validation :** compilation CI à effectuer ; reconnaissance vocale réelle et clic d'appel à tester sur POCO X7 Pro/HyperOS. Aucun appel vers un numéro d'urgence ne doit être utilisé pour un test.
- **Préservation :** rondes, sons et vibrations, mode test physique et confirmation oui/non conservés.

---

## SenshinIA 1.10.34 — essai d'appel automatique via l'accessibilité (31 décembre 2026)

- **Version source :** 1.10.34 / `versionCode 102`, branche `android-native`.
- **Téléphone par défaut :** Senshinia ne demande plus le rôle `ROLE_DIALER` et ne doit pas remplacer l'application Téléphone Android choisie par l'utilisateur.
- **Après confirmation vocale :** pour un numéro d'urgence, Senshinia ouvre le composeur natif et arme une seule tentative d'accessibilité. Le service ne tente le clic que si l'application correspond au composeur Android par défaut, que le numéro exact est visible et qu'un bouton Appeler reconnaissable est exposé.
- **Test manuel :** Paramètres > Mode urgence > numéro personnel de test > « Tester un appel vers le contact personnel ». Le test ouvre le composeur natif et tente le même clic automatique. Le numéro doit être personnel, différent des numéros d'urgence, et le service d'accessibilité doit être activé.
- **Limites / sécurité :** tentative limitée dans le temps et en nombre d'essais ; aucun clic par coordonnées ; si numéro ou bouton non vérifiable, abandon et notification. Un clic envoyé ne prouve ni l'établissement ni le décroché de l'appel. Le test doit être fait avec un contact personnel consentant, jamais avec 15, 17, 18 ou 112.
- **Validation :** code poussé ; compilation CI et test sur POCO X7 Pro/HyperOS à vérifier. Aucun appel de secours réel n'a été simulé et aucune fiabilité absolue n'est revendiquée.
- **Préservation :** reconnaissance vocale, dialogue oui/non, rappels de ronde et son/vibration des rondes non modifiés.

---

## SenshinIA 1.10.33 — appel d'urgence direct après confirmation vocale (31 décembre 2026)

- **Version source :** 1.10.33 / `versionCode 101`, branche `android-native`.
- **Confirmation conservée :** pour les urgences (15, 17, 18, 112 et autres numéros reconnus), Senshin demande toujours « oui » ou « non ». « Non » annule ; « oui » valide l'appel.
- **Appel direct par Android Telecom :** après « oui », Senshin utilise `TelecomManager.placeCall(Uri, Bundle)` pour transmettre l'appel au service téléphonique Android, sans pré-remplir un composeur. Ce chemin est autorisé pour les numéros d'urgence lorsque Senshinia détient le rôle Android `ROLE_DIALER` (application Téléphone par défaut).
- **Rôle Téléphone :** ajout d'une demande de rôle Android dans les paramètres d'urgence. Lors d'un premier appel confirmé sans ce rôle, Senshin demande l'autorisation système de devenir l'application Téléphone par défaut. Une fois accepté, l'appel est transmis directement.
- **Interface téléphonique :** ajout d'un pavé numérique `ACTION_DIAL` et d'un `InCallService` avec interface d'appels entrants et en cours, requis pour déclarer le rôle Téléphone. Les appels d'urgence continuent d'être pris en charge par l'application Téléphone préinstallée d'Android.
- **Repli de sécurité :** si le rôle est refusé, si l'autorisation d'appel manque ou si Android refuse la requête Télécom, Senshin ouvre le téléphone système et signale clairement que l'appel direct n'a pas été accepté.
- **Limite de validation :** la compilation CI ne garantit ni l'acceptation du rôle par HyperOS, ni la prise en charge par l'opérateur, ni l'établissement effectif d'un appel. Le parcours doit être testé sur le POCO X7 Pro avant de s'y fier. Aucun appel de secours réel n'a été simulé.
- **Préservation :** le dialogue oui/non, les commandes d'urgence existantes, l'écoute Vosk, les permissions et les sons/rappels de ronde sont conservés.

---

## SenshinIA 1.10.32 — reprise micro renforcée et appel d'urgence sans confirmation vocale (31 décembre 2026)

- **Version source :** 1.10.32 / `versionCode 100`, branche `android-native`.
- **Micro de conversation :** cinq reprises automatiques au lieu de deux après une capture vide/une absence de résultat. Après plusieurs captures sans transcription, le moteur SpeechRecognizer Android est recréé avant de réessayer ; l'application n'a plus besoin d'être relancée pour ce type de blocage.
- **Délais vocaux :** le watchdog après la fin de phrase passe de 8 à 12 secondes ; le premier démarrage d'écoute après le mot de réveil dispose de 12 secondes pour confirmer que le moteur écoute.
- **Appels d'urgence :** une demande vocale explicite vers la police/gendarmerie, le SAMU, les pompiers ou un numéro d'urgence ouvre immédiatement le composeur système, sans imposer un « oui » supplémentaire dans Senshinia. Les appels ordinaires à un contact gardent leur confirmation vocale.
- **Limite Android non contournée :** Senshinia n'est pas l'application Téléphone par défaut. Android interdit à une application ordinaire d'utiliser `ACTION_CALL` pour appeler les numéros d'urgence ; le composeur natif peut encore demander de toucher « Appeler ». Pour un appel mains libres, configurer au préalable SOS d'urgence d'Android/HyperOS (5 pressions rapides sur Alimentation, actions automatiques).
- **Préservation :** le micro de veille Vosk, les permissions existantes, les sons et vibrations des rondes, les paramètres de notification, les commandes musicales et les contacts d'urgence ne sont pas remplacés.
- **Validation :** compilation CI et test réel sur le POCO X7 Pro/HyperOS à confirmer ; aucun appel de secours ni essai matériel n'a été simulé ou revendiqué.

---

## SenshinIA 1.10.31 — focus audio pendant la voix (31 décembre 2026)

- **Version source :** 1.10.31 / `versionCode 99`, branche `android-native`.
- **Voix de Senshin :** la synthèse vocale utilise des attributs audio de parole et demande le focus audio Android en mode transitoire avant de parler. Les lecteurs multimédias compatibles avec le focus Android doivent mettre la musique en pause pendant la réponse.
- **Fin de parole :** le focus est libéré à la fin, en cas d'interruption ou lors de la fermeture de l'activité.
- **Commandes musique :** les réponses vocales explicitement marquées `keepExternalMusicPlaying = true` continuent de ne pas demander le focus afin de ne pas couper la musique qui vient d'être lancée.
- **Limite :** une application musicale qui ignore le focus audio Android peut continuer à jouer ; SenshinIA ne force pas l'arrêt d'une autre application.
- **Préservation :** les rappels de ronde, leur son et leur vibration ne sont pas modifiés dans cette version.

---

## SenshinIA 1.10.30 — demande d'exemption batterie pour les rondes (31 décembre 2026)

- **Version source :** 1.10.30 / `versionCode 98`, branche `android-native` uniquement.
- **Cas HyperOS / Android :** lorsque `canScheduleExactAlarms()` est faux et que le menu « Alarmes et rappels » n'est pas accessible, SenshinIA peut ouvrir la demande système `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. Android indique qu'une application exemptée des restrictions d'économie d'énergie peut aussi être éligible aux alarmes exactes ; l'application revérifie l'accès au retour dans son cycle normal.
- **Repli :** si la demande directe n'est pas disponible, ouverture des réglages généraux d'optimisation batterie. Les rappels restent programmés en mode inexact tant que le système n'accorde pas l'accès exact.
- **Préservation :** le son, le canal de ronde, les vibrations, les intervalles, les horaires et les préavis restent inchangés.
- **Validation :** compilation CI et test sur appareil à confirmer ; l'exemption ne garantit pas à elle seule une ponctualité absolue sur chaque surcouche constructeur.

---

## SenshinIA 1.10.29 — fiabilisation des rappels de ronde (31 décembre 2026)

- **Version source :** 1.10.29 / `versionCode 97`, branche `android-native` uniquement.
- **Rappels en retard :** à la reprise de l'application ou après le redémarrage du téléphone, une ronde dont l'heure de déclenchement est passée pendant la veille est récupérée par une seule notification de retard, puis le planning reprend à la prochaine ronde future. Aucun envoi en rafale des anciennes rondes.
- **Continuité :** l'échec éventuel de l'affichage d'une notification ne bloque plus la programmation de la ronde suivante ; les échecs de programmation et d'envoi sont consignés dans Logcat.
- **Alarme exacte :** si Android donne l'accès, SenshinIA utilise `setExactAndAllowWhileIdle`. Sinon l'application conserve le mécanisme de repli `setAndAllowWhileIdle`, avec diagnostic explicite. Android peut toujours différer ce mode inexact en veille profonde ; ce correctif ne prétend pas contourner une autorisation spéciale absente.
- **Préservation :** le canal `senshin_rounds_v3`, le son, les vibrations, l'intervalle de ronde, les horaires de service et les préavis ne sont pas modifiés.
- **Validation :** compilation CI et essai réel sur téléphone à confirmer après génération de l'APK ; aucun délai exact en HyperOS n'est revendiqué sans essai sur appareil.

---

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

## SenshinIA 1.10.23 — volume vocal à trois niveaux et priorité GPS (28 décembre 2026)

- **Version source :** 1.10.23 / `versionCode 91`, package Preview `fr.senshin.ia.preview`, branche `android-native` uniquement.
- **Commandes volume :** formulations naturelles pour augmenter ou diminuer le volume musical, avec trois intensités : léger (environ 7 % de l'échelle de volume), moyen (20 %) et fort (35 %), chaque palier appliquant au moins un cran.
- **Variantes acceptées :** « monte/baisse un peu le son », « augmente/diminue légèrement le volume », « monte/baisse le son », « augmente/diminue le volume », « monte/baisse beaucoup le son », « augmente/diminue énormément le volume », « plus fort » et « moins fort ». Les formulations équivalentes sans nom de lecteur sont aussi reconnues.
- **Flux audio :** seul `AudioManager.STREAM_MUSIC` est réglé. Les volumes de sonnerie, notification et appel ne sont pas modifiés. Android affiche son indicateur natif de volume.
- **Retour GPS :** les commandes de volume réutilisent le chemin vocal média à un tour (`speakMusicReply`) et le mécanisme existant `finishAfterWakeCommand` : après la réponse TTS, l'activité Senshinia se ferme et rend la main à l'application qui était dessous (par exemple Waze), sans appui supplémentaire. Les commandes piste suivante/précédente utilisent toujours les sessions média Android et ne lancent pas Spotify lorsqu'une session Spotify active est disponible.
- **Limite interface :** cette version restaure Waze après la commande mais ne met pas encore SenshinIA dans une véritable fenêtre flottante/Picture-in-Picture pendant l'écoute. L'activité vocale peut donc recouvrir brièvement Waze. Le consentement initial App Remote Spotify peut également afficher son écran d'autorisation si Spotify ne l'a pas encore accordé.
- **Préservation :** le pont Spotify App Remote 1.10.22, OAuth PKCE, cache chiffré, bibliothèque/playlists, wake word, reconnaissance vocale, sons et alertes de ronde restent conservés.
- **Validation CI :** GitHub Actions #588 (run ID `52243726774`), commit source `232bf30a6bee455f29d9e6fe6f872482dc6616bc`, conclusion **success** ; `assembleDebug` et téléversement de l'artefact réussis.
- **Artefact :** ID `18030040637`, `senshin-ia-preview-debug-apk`, ZIP de 26 831 005 octets ; SHA-256 ZIP `8965e1d50def5cbc9dd250901d7c8ee6bf7d737a8a9c045e079f7fdba9fd1601`.
- **APK extraite :** `SenshinIA-1.10.23-preview.apk`, 54 266 502 octets ; SHA-256 `908f7bbb5f9d81d716a08a58a8c4a24677b751fd858d3c46427e4aba676b0156`. Le ZIP et l'APK passent `unzip -t`, sans erreur ; le fichier extrait est reconnu comme APK Android.
- **Release signée :** non produite, secrets privés de signature absents ; cette livraison est la Preview/debug stable, prévue pour se mettre à jour par-dessus la Preview existante sans désinstallation.
- **Validation matérielle restante :** tester les trois niveaux dans les deux sens, « morceau suivant », lancement d'une playlist et retour effectif à Waze sur le POCO X7 Pro/HyperOS. Aucun test matériel n'est revendiqué par la compilation.
- **Release signée :** non disponible tant que les secrets privés de signature de production ne sont pas configurés ; l'APK CI est une Preview/debug stable, mise à jour par-dessus la Preview existante sans la désinstaller.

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

## SenshinIA 1.10.22 — correction du lancement Spotify App Remote (28 décembre 2026)

- **Version source :** 1.10.22 / `versionCode 90`, branche `android-native` uniquement.
- **Retour POCO X7 Pro sur 1.10.21 :** la bibliothèque Spotify était connectée et 27 playlists étaient synchronisées, mais chaque lancement de playlist expirait après 25 secondes.
- **Cause isolée dans le code :** `MainActivity` transmettait bien son contexte à `SpotifyPersonalLibrary.searchAndPlay`, mais `SpotifyRemotePlayback` remplaçait ensuite le contexte par `applicationContext` avant l'appel à `SpotifyAppRemote.connect`. Le SDK officiel montre le raccordement avec le contexte de l'Activity. Le flux d'autorisation intégré `showAuthView(true)` peut également être bloqué par Android lorsque Spotify tente de lancer son écran d'autorisation depuis l'arrière-plan.
- **Correctif :** le pont conserve et transmet l'Activity réelle, revient au Looper principal sans la dégrader en contexte application, vérifie que l'Activity est au premier plan (`RESUMED`) avant de lancer App Remote, journalise chaque étape utile sans exposer de jeton/identifiant sensible et retourne un message clair si l'activité n'est pas visible.
- **Lecture :** le contrôle de callback unique, le timeout de 25 secondes et les erreurs distinctes sont conservés. Le SDK appelle maintenant `SpotifyAppRemote.connect(activity, ...)`.
- **Intégrité fonctionnelle :** OAuth PKCE de la bibliothèque, cache chiffré, playlists, alias vocaux, reconnaissance, mot de réveil, sons et alertes de ronde non modifiés.
- **Validation :** code poussé ; CI GitHub Actions et APK preview à vérifier. La réussite de compilation ne prouve pas encore le lancement réel sur le POCO X7 Pro.
- **Installation prévue :** même package Preview `fr.senshin.ia.preview` et même certificat de test stable ; mise à jour par-dessus la Preview existante, sans désinstallation.

---

## SenshinIA 1.10.21 — APK compilée et vérifiée (28 décembre 2026)

- **Version :** 1.10.21 / `versionCode 89`.
- **Commit compilé :** `6a72f48475a1515ca955f05a8f4d2289e8fc192c`, branche `android-native`.
- **GitHub Actions #579 :** run `52234730263`, job terminé avec succès ; SDK Spotify téléchargé, `assembleDebug` réussi, artefact publié.
- **Artefact :** ID `18026071576`, ZIP `senshin-ia-preview-debug-apk`, 26 825 172 octets ; SHA-256 ZIP `e9ab9fbc6bcf3516b176f904e66cec940b84ae4dad4729a0295d80f25f986018`.
- **APK extraite :** `SenshinIA-1.10.21-preview.apk`, 54 266 494 octets ; SHA-256 `aa37c0d13ba22a3e76c4ad6fe04e33f333c81f934f5ab92c99522cc860f7f123`. `unzip -t` de l'archive réussi ; le fichier extrait est reconnu comme APK Android.
- **Correctifs Spotify :** vérification du thread principal conservée ; timeout de 25 secondes, retour d'erreur d'autorisation/connexion, vérification que Spotify est installé, callback unique, affichage de l'échec de synchronisation au lieu de rester sur le message de recherche.
- **Alias playlist :** variantes « Calme Jack Anma », « Jack Han Ma », « Jack Anma » normalisées vers « Calme jack hanma ».
- **Limite :** aucune validation réelle de la lecture sur le POCO n'a été effectuée dans cette session. Si l'APK affiche un problème précis, récupérer le texte complet avant nouvelle correction.
- **Reconnaissance vocale / réveil / sons :** non modifiés. Le son d'alerte de ronde est inchangé.
- **Installation :** APK preview 1.10.21, même package `fr.senshin.ia.preview` et clé preview stable ; installation par-dessus 1.10.20 prévue sans désinstallation.
- **Source de vérité :** dépôt `casertalino83-sketch/Senshin-ia-`, branche `android-native` uniquement ; ne jamais modifier `main`.

---

## SenshinIA 1.10.21 — diagnostic et fiabilisation lancement Spotify (28 décembre 2026)

- **Symptôme utilisateur :** la commande « lance ma playlist Calme Jack Anma » est reconnue et l'état reste « Je retrouve ta playlist dans ta bibliothèque Spotify », mais Spotify ne s'ouvre pas et aucune lecture ne démarre.
- **Constat code :** `searchAndPlay` lançait une synchronisation si le cache était vide/périmé mais ignorait le texte d'erreur renvoyé par `syncLibrary`. Un échec OAuth/réseau pouvait donc ne pas être présenté correctement à l'utilisateur. Le pont App Remote ne disposait pas non plus de délai maximal si le SDK ne renvoyait ni succès ni échec.
- **Correctif 1 :** `SpotifyPersonalLibrary.searchAndPlay` vérifie maintenant le résultat de synchronisation. Si aucune playlist n'a été récupérée, le détail explicite est renvoyé à l'interface et inscrit dans Logcat au lieu de poursuivre silencieusement.
- **Correctif 2 :** `SpotifyRemotePlayback.playPlaylist` dispose d'un délai maximal de 25 secondes, d'un garde-fou de callback unique, d'une vérification de Spotify installé et de messages distincts pour utilisateur non autorisé, SDK, échec de lancement et timeout. L'appel Spotify reste sur le thread principal.
- **Variantes de nom :** normalisation ajoutée pour « Calme Jack Anma », « Calme Jack Han Ma », « Jack Anma », « Jack Han Ma » vers « Calme jack hanma ». Le moteur de reconnaissance vocale lui-même n'a pas été modifié.
- **Version :** 1.10.21 / `versionCode 89`.
- **Reconnaissance / réveil / sons :** strictement inchangés ; aucune phrase de réveil ni aucun bip ajouté ; son d'alerte de ronde intouché.
- **À vérifier sur téléphone :** si la synchronisation échoue, l'interface doit maintenant afficher précisément « connecte d'abord ton compte » ou l'erreur HTTP/autorisation. Si elle passe, l'App Remote doit s'ouvrir et démarrer la playlist. Vérifier le Client ID, Redirect URI, package, SHA-1 et l'autorisation utilisateur si l'erreur le demande.
- **Source de vérité :** dépôt `casertalino83-sketch/Senshin-ia-`, branche `android-native` uniquement ; ne jamais modifier `main`.

---

## SenshinIA 1.10.20 — APK générée et vérifiée après correctif Spotify (28 décembre 2026)

- **Version :** 1.10.20 / `versionCode 88`.
- **Commit compilé :** `3de824e7ad526530241b016cc77ee427eb877fbf`, branche `android-native`.
- **GitHub Actions #567 :** run `52233782772`, résultat `success`; SDK Spotify téléchargé, `assembleDebug` passé et artefact publié.
- **Artefact :** ID `18025541870`, `senshin-ia-preview-debug-apk`, SHA-256 ZIP `272f80bed9d7f696f0d105f8789d53c1c3a72be13683b31995d66fcc5f98bf9e`.
- **APK extraite localement :** `SenshinIA-1.10.20-preview.apk`, 54 266 502 octets, paquet Android vérifié ; SHA-256 `c7bc09c001eb032fbe3d2cf1eaf4b96393725a9fc1f4af352bc1dfccb9a52461`. ZIP passé avec `unzip -t`.
- **Correctif crash Spotify :** `SpotifyRemotePlayback.playPlaylist` transfère toute connexion SDK App Remote vers le Looper principal si elle est appelée depuis un thread de fond. Cela corrige `Can't create handler inside thread Thread-5`.
- **À tester :** installer la préversion 1.10.20 par-dessus 1.10.19 sans désinstaller, puis réessayer la playlist. Vérifier également l'enregistrement du SHA-1 exact dans Spotify Developer si App Remote refuse la connexion.
- **Reconnaissance vocale et sons :** inchangés.

---

## SenshinIA 1.10.20 — correctif crash Spotify Android main thread (28 décembre 2026)

- **Crash signalé sur POCO X7 Pro / Android API 37** : `Can't create handler inside thread Thread-5 that has not called Looper.prepare()`, dans `SpotifyAppRemote.connect` via `SpotifyRemotePlayback.playPlaylist`, appelée depuis le worker `SpotifyPersonalLibrary.searchAndPlay`.
- **Cause confirmée :** le SDK Spotify App Remote crée un Handler/AsyncTask et exige que `SpotifyAppRemote.connect` soit appelé depuis le thread principal. La recherche de playlist se fait volontairement sur un thread de fond ; le pont ne repassait pas sur le main thread.
- **Correctif appliqué :** `SpotifyRemotePlayback.playPlaylist` vérifie `Looper.myLooper() != Looper.getMainLooper()`. Si nécessaire, elle poste l'appel complet sur `Handler(Looper.getMainLooper())`, avec `context.applicationContext`, puis retourne sans toucher au SDK sur le worker.
- **Version suivante :** 1.10.20 / `versionCode 88`. Commit du correctif pont Spotify `e72a4323ac7962a4227d8eb7abbc9c224a650511`; bump Gradle `cfd8c5d1d1cb0da5fd888ef452396606ba2957d2`.
- **Reconnaissance vocale, mot de réveil et sons :** laissés strictement inchangés.
- **Action :** attendre la CI 1.10.20, vérifier l'APK, puis installer par-dessus la préversion 1.10.19. Le package et le certificat preview restent identiques, donc mise à jour normale attendue sans désinstaller ni effacer les réglages. Retester « lance ma playlist Calme jack hanma ». Si un autre crash apparaît, demander le nouveau rapport complet.
- **Continuité :** la source de vérité reste le dépôt `casertalino83-sketch/Senshin-ia-`, branche `android-native`. Ne jamais modifier `main`. Lire ce fichier avant toute autre intervention.

---

## SenshinIA 1.10.19 — compilation validée Spotify Premium + Waze (28 décembre 2026)

- **Version compilée :** `1.10.19` / `versionCode 87`, branche `android-native`.
- **Commit HEAD compilé :** `85d53ff9f5db17335164bd003be0fb6da6fbf102`.
- **CI GitHub Actions #556 :** run `52231330176`, conclusion `success`. Téléchargement du SDK Spotify App Remote, génération de l'APK et téléversement de l'artefact réussis.
- **Artefact :** `senshin-ia-preview-debug-apk`, ID `18024770800`, ZIP 26 822 393 octets ; SHA-256 ZIP `83d5ccf7c876c883049481aae28a84dbaf3391856e80212b7c96906bedf0ba81`.
- **APK extraite :** 54 266 498 octets ; SHA-256 APK `8f0058d376ec2b6f7f19caef3ce6d81d08203e6f7bfa6432f5e231064b6e471b`. `unzip -t` réussi ; fichier reconnu comme paquet Android ; classes DEX et manifeste présents.
- **Signature preview/debug :** package `fr.senshin.ia.preview`, keystore stable `ci/senshin-preview-debug.keystore`. SHA-1 `9B:DD:9F:E5:4C:97:F8:5D:9C:E6:76:9D:B3:1D:38:14:2A:42:AA:4E`. SHA-256 `DF:05:2C:43:B4:1E:4E:30:C0:03:1B:58:16:68:75:FE:12:97:BA:E9:D9:7B:FB:0C:EC:2D:64:E8:E2:C8:51:78`.
- **Release signée :** ignorée car les secrets de signature de production ne sont pas configurés. L'APK fournie est la préversion debug stable, installable et mise à jour des autres builds preview.
- **Spotify :** intégration compilée, mais pas encore reliée au compte personnel. L'utilisateur doit créer une application Spotify Developer, déclarer Redirect URI `senshinia://spotify/callback`, package `fr.senshin.ia.preview`, SHA-1/SHA-256 ci-dessus, puis saisir le Client ID dans Paramètres > Spotify de Senshinia et appuyer sur « Connecter Spotify pour la première fois ». Le compte Premium est confirmé. Les neuf playlists seront nommées/mappées à partir de la synchronisation authentifiée, pas supposées.
- **Waze :** Waze par défaut sauf Google Maps explicitement nommé ; phrases GPS/itinéraire/navigue/emmène/conduis/va vers, favoris Maison/Travail et alias Avenue 83 intégrés.
- **Reconnaissance vocale :** non touchée. Aucun TTS « Je t'écoute », aucun bip généré et aucun son d'alerte de ronde modifié.
- **Validation téléphone restante :** installer sur POCO X7 Pro, configurer Spotify, synchroniser puis tester « cherche une playlist Calme jack hanma », « lance ma playlist Calme jack hanma », Maison/Travail, Avenue 83 et Google Maps explicitement. Aucun test matériel n'est revendiqué à ce stade.
- **Fichier de reprise canonique :** `SENSHINIA_START_HERE.md`. Pour reprendre dans un nouveau chat, demander : « Reprends SenshinIA depuis SENSHINIA_START_HERE.md, branche android-native. Lis la section 1.10.19 et vérifie le dernier build. Ne modifie jamais main et ne touche pas à la reconnaissance vocale. »

---



## Validation CI 1.10.18 — APK preview compilée et vérifiée (28 décembre 2026)

- **Commit compilé :** `eea49954123beadb64dcc7cf843a7998b181046f`, branche `android-native`.
- **GitHub Actions #529 :** run `52225504762`, conclusion `success`; `assembleDebug` et téléversement de l'artefact réussis.
- **Artefact :** `senshin-ia-preview-debug-apk`, ID `18021797591`, ZIP de 26 657 407 octets ; SHA-256 ZIP `e5e7a24449ce3939664b3cd4f93746f733aaaba8e163d0c7e2b6dce9ce6621f2`.
- **APK extraite :** 54 102 390 octets ; SHA-256 APK `aef7490abf0c0284538f3e4897e7e09458a9ff8b65b637f4726da87ad8c13e8d`. Contrôle `unzip -t` réussi ; fichier reconnu comme paquet Android et manifeste présent.
- **Signature :** preview/debug `fr.senshin.ia.preview`, signée avec la clé de test stable du projet. Les secrets privés de production ne sont pas configurés ; release signée de production ignorée.
- **Limite :** compilation et intégrité vérifiées ; aucun essai réel du micro, du réveil et du routage d'appel sur POCO X7 Pro/HyperOS n'est revendiqué.

---

## Senshinia 1.10.18 — réveil sans annonce, sans bip ajouté et routage direct du 17 (28 décembre 2026)

- **Version :** 1.10.18 / `versionCode 86`, branche native `android-native` uniquement. Ne pas modifier `main`.
- **Réveil :** après détection de « Senshin », Vosk libère le micro et transfère directement à Android SpeechRecognizer. Aucun TTS « Je t'écoute » et aucun bip généré par Senshinia ; seul le retour natif du microphone Android est conservé. Aucun son d'alerte de ronde n'a été changé.
- **Mot reconnu :** « Shenzhen » et « Shen Zhen » sont aussi acceptés comme variantes phonétiques de réveil. Un résidu de ce mot au début de la capture est retiré/ignoré pour ne pas devenir une commande.
- **Micro persistant :** les timeouts, absences de résultat et résultats incomplets relancent l'écoute sans annonce et sans fermeture au premier silence.
- **Forces de l'ordre :** la cible « forces de l'ordre » (avec ou sans « appelle ») est normalisée vers le 17 avant toute recherche de contact ; les alternatives du moteur vocal ne peuvent pas la transformer en contact. « Police municipale » reste dirigée vers le contact enregistré.
- **Confirmation d'appel :** les réponses oui/non naturelles sont conservées ; les silences ou résultats ambigus ne valident pas et n'annulent pas un appel en attente.
- **Contrôle source :** `MainActivity.kt` ne contient ni « Je t'écoute », ni `ToneGenerator`, ni `startTone()`. `WakeWordService.kt` transfère directement l'écoute et inclut les variantes Shenzhen.
- **Validation matérielle restante :** la CI doit compiler l'APK ; le réveil, la capture après réveil et la sélection du 17 doivent ensuite être essayés sur le POCO X7 Pro/HyperOS. Aucun appel réel au 17 ne doit servir de test.
- **Continuité :** ce `SENSHINIA_START_HERE.md` est le point de reprise unique. Dans un nouveau chat, lire uniquement ce bloc récent avant de consulter les anciens historiques si nécessaire. Conserver un seul chat/Projet ChatGPT dédié à SenshinIA ; ne pas repartir de l'ancienne branche web.

---

## Senshinia 1.10.17 — réveil direct, mot de réveil séparé du contact et routage du 17 (28 décembre 2026)

- **Version :** 1.10.17 / `versionCode 85`, branche native `android-native` uniquement. Ne pas modifier `main`.
- **Réveil :** Vosk ne traite plus « Shenzhen » comme mot de réveil. Les seules variantes conservées sont Senshin/Senshine/Senshinia et les variantes phonétiques déjà prévues. « Shenzhen » reste un nom de contact ; la seconde reconnaissance peut ignorer ce mot uniquement s'il s'agit de l'écho final du réveil.
- **Démarrage vocal :** dès que Vosk libère le micro, Android `SpeechRecognizer` démarre directement. Plus aucune annonce TTS « Je t'écoute », plus de `ToneGenerator` et plus de bip ajouté par Senshinia. L'indicateur/son natif du microphone Android n'est pas modifié.
- **Attente de la commande :** les erreurs `ERROR_NO_MATCH`, `ERROR_SPEECH_TIMEOUT` et les résultats vides relancent l'écoute silencieusement. La session ne se ferme pas au premier silence. Seuils de silence : 10 s / 8 s.
- **Forces de l'ordre :** « appelle les forces de l'ordre » est reconnu avant toute recherche dans les contacts et ouvre le 17 après confirmation. Les mots polis ajoutés à la phrase ne détournent pas le routage. « Police municipale » continue à rechercher le contact enregistré. « Appelle Shenzhen » reste une commande de contact.
- **Confirmation d'appel :** les oui/non naturels restent écoutés en silence ; un silence ou un résultat flou ne supprime pas l'appel en attente.
- **CI GitHub Actions #521 :** run `52225014558`, conclusion `success`; `assembleDebug` et téléversement de l'artefact réussis.
- **Artefact :** `senshin-ia-preview-debug-apk`, ID `18022625153`, ZIP 26 657 364 octets, SHA-256 `8d0776a28e5883a2f97acc9b014443753f3f285fd500dac1ab24f420f01c2961`.
- **APK preview extraite :** 54 102 390 octets ; SHA-256 `d223dacec9d7237fe02c2d84c8a806b2670cd4a926c675055f52ddf5f2796e87`. Contrôle d'intégrité ZIP de l'APK réussi ; manifeste Android présent.
- **Signature :** preview/debug `fr.senshin.ia.preview`, signée avec la clé de test stable du projet. Les secrets privés de production ne sont pas configurés ; la release signée a été ignorée.
- **Validation matérielle restante :** aucun essai physique POCO X7 Pro/HyperOS n'a été exécuté. Tester le réveil « Senshin », parler après quelques secondes, puis vérifier « appelle les forces de l'ordre » (sans lancer un vrai appel d'urgence) et « police municipale ».
- **Point de reprise unique :** ce fichier, `SENSHINIA_START_HERE.md`, est le seul résumé canonique. Pour alléger les chats, garder un fil dédié SenshinIA ; s'il devient trop lourd, ouvrir un nouveau chat et écrire : « Reprends SenshinIA depuis SENSHINIA_START_HERE.md, branche android-native. Lis uniquement la section 1.10.17 et vérifie le dernier commit/CI avant toute modification. Ne modifie jamais main. » Mettre à jour ce point de reprise à la fin de chaque session.

---

## Senshinia 1.10.16 — écoute persistante après le réveil (28 décembre 2026)

- **Version :** 1.10.16 / `versionCode 84`, branche native `android-native` uniquement.
- **Incident observé sur POCO X7 Pro :** après le mot de réveil et l'annonce « Je t'écoute », l'écran affichait immédiatement « Aucune demande entendue. Micro de commande arrêté. » avant que l'utilisateur ait le temps de parler.
- **Causes corrigées :** `ERROR_SPEECH_TIMEOUT`, `ERROR_NO_MATCH` et les résultats finaux vides pouvaient fermer la session au premier essai. La veille accepte « Shenzhen » comme alias de « Senshin », mais la capture de commande ne filtrait pas toujours cet écho.
- **Micro :** le premier réveil annonce « Je t'écoute » une seule fois. Un délai, une reconnaissance vide ou une erreur transitoire relance maintenant `SpeechRecognizer` en silence. La session reste ouverte jusqu'à une vraie phrase ou l'arrêt manuel par l'œil.
- **Échos du réveil :** le filtre de la capture de commande reconnaît désormais `shenzhen`, `shen zhen`, les variantes Senshin/Senshine/Senshinia, « hey Senshin » et les autres variantes déjà utilisées par `WakeWordService`. Un écho isolé du mot de réveil est ignoré ; l'écoute attend la vraie demande.
- **Tolérance aux pauses :** durée de silence de fin de phrase portée de 5,5 à 7 secondes ; durée de silence possible portée de 4 à 5 secondes.
- **Confirmations d'appel :** les réponses naturelles commençant par « oui », « ouais », « ok », « je confirme », « vas-y », « d'accord », « bien sûr » ou « tu peux appeler » sont acceptées ; les réponses négatives commençant par « non », « annule » ou « stop » annulent. Un silence ou une transcription floue ne supprime pas l'appel en attente.
- **Routage conservé :** « appelle les forces de l'ordre » vers le 17 ; « police municipale » continue à rechercher le contact enregistré.
- **Son :** aucun fichier audio ou son d'alerte n'a été modifié. Le bip existant conserve son flux, sa durée et son volume.
- **CI GitHub Actions #511 :** run `52223922985`, conclusion `success`; `assembleDebug` et téléversement d'artefact réussis.
- **Artefact :** `senshin-ia-preview-debug-apk`, ID `18021142256`, archive ZIP de 26 655 826 octets ; SHA-256 ZIP `f0765861d4260dc24ad30ca5962eea99572c2f68430fec72185626c4098b9e9b`.
- **APK preview extraite :** 54 102 390 octets ; SHA-256 APK `4cba1b59a6f7ddbe4f5ea64a3028e5385cf49b1eedc8f1e068100dd9c4c80341`. Contrôle `unzip -t` réussi ; fichier reconnu comme paquet Android.
- **Signature :** preview/debug `fr.senshin.ia.preview`, signée avec la clé de test stable du projet. Les secrets privés de production ne sont pas configurés ; aucune release signée de production n'a été produite.
- **Validation matérielle restante :** essayer sur POCO X7 Pro/HyperOS : réveiller Senshin avec « Senshin » ou « Shenzhen », attendre « Je t'écoute », parler après une pause de quelques secondes, puis tester « appelle les forces de l'ordre » et « police municipale ». La CI ne remplace pas ces essais.
- **Reprise des conversations :** ce fichier, `SENSHINIA_START_HERE.md`, est le seul point de reprise canonique. Pour continuer dans un nouveau chat, demander : « Reprends Senshinia depuis SENSHINIA_START_HERE.md, branche android-native. Lis le dernier incident et le prochain test avant de modifier le code. » Ne pas repartir de l'ancienne branche web. Ne pas modifier `main`.

---

## Senshinia 1.10.16 — écoute persistante après le réveil (28 décembre 2026)

- **Version :** 1.10.16 / `versionCode 84`, branche native `android-native` uniquement.
- **Incident observé sur POCO X7 Pro :** après le mot de réveil et l'annonce « Je t'écoute », l'écran affichait immédiatement « Aucune demande entendue. Micro de commande arrêté. » avant que l'utilisateur ait le temps de parler.
- **Cause dans le code :** un seul retour Android `ERROR_SPEECH_TIMEOUT`, `ERROR_NO_MATCH` ou un tableau de résultats final vide fermait la session vocale normale. De plus, la reconnaissance du seul mot de réveil était abandonnée après deux reprises.
- **Correction :** ces événements sont désormais considérés comme des échecs transitoires. Senshinia garde la session ouverte et redémarre `SpeechRecognizer` en silence, sans répéter « Je t'écoute ». Le mot de réveil seul est ignoré et la capture attend la vraie commande.
- **Tolérance aux pauses :** durée de silence de fin de phrase portée de 5,5 à 7 secondes ; durée de silence possible portée de 4 à 5 secondes.
- **Confirmations d'appel :** les réponses oui/non continuent d'être écoutées en silence ; les no-match n'annulent pas la demande. Le routage explicite « forces de l'ordre » vers le 17 et la recherche du contact « police municipale » sont conservés.
- **Son :** aucun fichier audio ou son d'alerte n'a été modifié. Le bip existant garde son flux, sa durée et son volume.
- **Comportement attendu :** après « Je t'écoute », le micro reste ouvert jusqu'à une vraie phrase ou à l'arrêt manuel par l'œil. Les reprises n'annoncent pas une deuxième fois « Je t'écoute ».
- **Vérification obligatoire :** test sur POCO X7 Pro/HyperOS : réveil, attendre quelques secondes, parler naturellement ; recommencer avec une courte pause au milieu d'une phrase ; vérifier une confirmation d'appel « oui appelle » puis « non ». La CI ne remplace pas ces tests physiques.
- **Compilation :** GitHub Actions #506, run `52223694689`, déclenchée pour le commit de version `c98a6f2fd6dbb5993c22e785c0e84c6674fef60f`. État au moment de cette note : compilation en cours, aucun APK 1.10.16 vérifié à ce stade.
- **Reprise des conversations :** ce fichier, `SENSHINIA_START_HERE.md`, est le seul point de reprise canonique. Pour continuer dans un nouveau chat, demander : « Reprends Senshinia depuis SENSHINIA_START_HERE.md, branche android-native. Lis le dernier incident et le prochain test avant de modifier le code. » Ne pas repartir de l'ancienne branche web et ne pas modifier `main`.

---

## Senshinia 1.10.15 — confirmation vocale et APK preview (28 décembre 2026)

- **Version :** 1.10.15 / `versionCode 83`, branche exclusive `android-native`.
- **Confirmation d'appel :** après la phrase de demande, le micro redémarre silencieusement. La phrase « Je t'écoute » n'est dite qu'au début de la conversation ; les tours suivants et les reprises après silence/échec ASR rouvrent le micro sans TTS.
- **Signal micro :** le signal court existant est réutilisé à l'ouverture confirmée du micro pour les réponses attendues. `ToneGenerator.TONE_PROP_ACK`, durée, flux et volume inchangés. Aucun fichier audio, notamment `round_alert.wav`, n'a été modifié.
- **Réponses :** reconnaissance des confirmations naturelles commençant par « oui », « ouais », « ok », « je confirme », « vas-y », « d'accord », « bien sûr » ou « tu peux appeler » ; « non », « annule », « stop » et équivalents annulent. Une phrase non reconnue ne déclenche pas l'appel et garde l'écoute active.
- **Expiration :** la confirmation d'appel n'est plus annulée par le délai de 20 secondes ni par trois échecs/no-match du moteur vocal. Elle se termine sur un oui, un non ou l'arrêt explicite de la session.
- **Routage :** « appelle les forces de l'ordre » passe directement au 17, sans être capté par un alias de contact ; « police municipale » continue à rechercher le contact enregistré.
- **CI GitHub Actions #500 :** run `52221046133`, conclusion `success`; `assembleDebug` et téléversement de l'artefact réussis.
- **Artefact :** `senshin-ia-preview-debug-apk`, ID `18020063143`, archive ZIP de 26 657 932 octets.
- **APK preview extraite :** 54 102 386 octets ; SHA-256 `ee02b6f8842b78d3a7af13d56c3d8d16bfde4359575276813877d53aa3018ff9`. Contrôle `unzip -t` réussi ; fichier reconnu comme paquet Android.
- **Signature :** preview/debug `fr.senshin.ia.preview`, signée avec la clé de test stable du projet. Les secrets privés de production ne sont pas configurés ; aucune release signée de production n'a été produite.
- **Validation matérielle restante :** essayer sur POCO X7 Pro/HyperOS le parcours « Senshin » → première annonce → demande d'appel → bip micro → « oui appelle »/« non ». La CI ne remplace pas ce test physique.
- **Fichier de reprise canonique :** conserver `SENSHINIA_START_HERE.md` à ce chemin. Ne pas modifier `main`.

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

## Senshinia 1.10.14 — priorité aux contacts et garde-fou des appels négatifs (28 décembre 2026)

- **Défaut corrigé :** la recherche d'un contact enregistré est désormais exécutée avant les règles qui interprètent les mots « police », « gendarmerie », « forces de l'ordre », etc. Un contact réellement présent dans le répertoire est donc traité comme un contact, même si son nom contient un de ces termes.
- **Routage des secours conservé :** les demandes explicites d'appel aux services d'urgence restent dirigées vers le composeur Android, après vérification qu'aucun contact du répertoire ne correspond à la cible demandée. La confirmation reste obligatoire.
- **Négations protégées :** « je ne peux pas appeler X », « je ne veux pas appeler X » et « je n'aime pas les forces de l'ordre » ne sont pas transformés en demandes d'appel. Senshinia répond qu'aucun appel n'est lancé.
- **Formulations positives élargies :** les variantes « je veux bien appeler », « est-ce que tu peux appeler » et « tu peux appeler », en plus des formulations déjà prises en charge, sont normalisées vers l'intention d'appel. Le même jeu de préfixes est utilisé pour résoudre les alternatives de reconnaissance vocale.
- **Autorisation Contacts :** le mécanisme de reprise automatique après autorisation était déjà présent ; il est conservé et journalise désormais la reprise pour faciliter le diagnostic.
- **Sécurité :** aucun appel n'est lancé avant la confirmation vocale « oui ». « Non » annule toujours la demande. Les numéros d'urgence restent ouverts dans le composeur Android pour validation native.
- **Version 1.10.14 / versionCode 82**, branche `android-native`. Compilation et essai réel sur POCO X7 Pro à effectuer ; la CI vérifiera la compilation. Aucun test matériel n'est revendiqué à ce stade.
- **Point de reprise permanent :** `SENSHINIA_START_HERE.md` conserve exactement son nom et son chemin.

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

## Validation CI 1.10.9 — APK preview compilée et téléversée (28 décembre 2026)

- Commit source : `66ecae83a2cd25f9ae76eb830f85dad204583482`.
- GitHub Actions #487, run `52207649371` : conclusion `success`; `assembleDebug` et téléversement de l'artefact réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `18015605318`, taille 26 656 828 octets.
- SHA-256 de l'archive ZIP de l'artefact : `407e34dd32faf6966c4339434eb667e4e725096e7d7392c7d5f31003ad7bf31d`.
- Préversion debug signée avec la clé de test stable du dépôt ; build release signé ignoré car les secrets privés de signature ne sont pas configurés.
- Limite : compilation vérifiée ; séquence Vosk → Assistant, écran éteint/verrouillé et microphone en arrière-plan doivent encore être validés physiquement sur POCO X7 Pro/HyperOS. Aucun test matériel n'est revendiqué.

---

## Senshinia 1.10.9 — capture de la première commande avant le transfert Android (28 décembre 2026)

- **Cause racine corrigée :** le détecteur Vosk interrompait `AudioRecord` dès une hypothèse partielle de « Senshin ». La commande prononcée juste après tombait dans la fenêtre entre la libération du micro et le démarrage de `SpeechRecognizer`.
- **Détection partielle :** une hypothèse partielle arme maintenant l'état de réveil, mais ne coupe plus le flux audio. Vosk attend la fin de la phrase et garde le microphone pour capter les mots qui suivent.
- **Mot seul :** si l'utilisateur dit uniquement « Senshin », Vosk garde le microphone ouvert pendant 10 secondes pour attendre la commande suivante. Aucun écran Senshinia ne s'ouvre tant qu'aucune commande n'a été entendue. La fenêtre se prolonge pendant qu'une phrase est en cours.
- **Phrase continue :** « Senshin, [commande] » est extraite et transmise directement. Le cas avec une courte pause — « Senshin » puis « [commande] » — est également pris en charge.
- **Transfert :** la première commande est persistée avec l'identifiant de réveil, puis acheminée à travers `VoiceInteractionService` et la session Assistant jusqu'à `MainActivity`. La reconnaissance conversationnelle ne redémarre donc pas pour tenter de rattraper une phrase déjà perdue.
- **Retour au téléphone :** après un réveil depuis une autre application ou l’écran verrouillé, une commande simple ferme l’écran Senshinia après sa réponse et rend la main à l’application précédente. Si Senshinia était déjà au premier plan, elle reste ouverte. Les interactions nécessitant une réponse (confirmation d’appel, autorisation ou étape d’agenda) gardent la conversation active.
- **Écran verrouillé :** le chemin officiel `VoiceInteractionService` reste utilisé ; aucun code de verrouillage n'est contourné.
- **Version 1.10.9 / versionCode 77**, branche `android-native`. Build de prévisualisation validé par GitHub Actions #487 ; essais matériels POCO X7 Pro/HyperOS encore à réaliser.

---

## Validation CI 1.10.8 — synchronisation micro et session Assistant visibles (28 décembre 2026)

- Commit source compilé : `ab4858d46df959d47f1a43a0fcc792f69d90c88b`.
- GitHub Actions #484, run `52203849012` : conclusion `success`; `assembleDebug` et téléversement de l'artefact réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `18012313827`, archive `senshinia-1.10.8-preview.zip`, 26 650 984 octets.
- APK : 54 086 006 octets ; SHA-256 `1beaa74c412ce8fe206d2f51b8ac498bf67a8f2f11e35ce9d8d199ec90fa312e`.
- Archive ZIP SHA-256 : `6642f67722dad18ccab506555d56ba89fa4b45b14ee50d1d2cc37cf94c793d4e`.
- Contrôle ZIP/APK : `unzip -t` réussi, aucune erreur d'intégrité.
- Version 1.10.8 / code 76. Release signée ignorée (secrets privés non configurés).
- Limite : compilation vérifiée ; la séquence réelle Vosk→SpeechRecognizer, le réveil de l'écran éteint et la surface VoiceInteraction doivent encore être testés sur le POCO X7 Pro/HyperOS. Aucun résultat matériel n'est revendiqué.
- Main vérifiée inchangée : `f3597ed4daebb8866c05679fe4790ec7d1055314`.

---

## Senshinia 1.10.8 — transfert micro synchronisé et couche Assistant visible (28 décembre 2026)

- **Passage Vosk → conversation :** ajout d'un indicateur persistant `wake_audio_released`. Le service écrit `false` avant la fermeture du `AudioRecord`, ferme le flux et ses effets audio synchroniquement, puis confirme `true`. `MainActivity.startListening()` attend ce signal (maximum 2,5 s) avant d'ouvrir SpeechRecognizer. Un délai fixe de 400 ms n'est plus utilisé comme seule garantie de libération.
- **Pause manuelle :** la même confirmation de libération s'applique lorsqu'on ouvre la conversation manuellement alors que le réveil tourne.
- **Recréation de service :** si WakeWordService est recréé pendant un transfert déjà remis à MainActivity, il restaure le délai de secours sans renvoyer une deuxième session Assistant au-dessus du microphone conversationnel.
- **Écran éteint :** VoiceInteractionSession n'appelle plus `setUiEnabled(false)`. Une petite surface système visible « Senshinia — ouverture en cours » reste affichée au-dessus de l'écran verrouillé jusqu'à ce que MainActivity confirme le focus réel. Les attributs Activity `showWhenLocked` / `turnScreenOn` et le `setKeepAwake(true)` de session sont conservés. Le code de verrouillage n'est pas désactivé ni contourné.
- **Version 1.10.8 / versionCode 76**, branche `android-native`. Compilation et vérification CI à venir. Aucun essai physique POCO X7 Pro/HyperOS n'est revendiqué à ce stade.

---

## Validation CI 1.10.7 — APK preview compilée et vérifiée (28 décembre 2026)

- Commit source compilé : `c483eb47c7f3688c4c58122f9b41f8cac6ebb2c0`.
- GitHub Actions #479, run `52202125065` : conclusion `success`; `assembleDebug` et téléversement de l'artefact réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `18013720333`, archive `senshinia-1.10.7-preview.zip`, 26 647 850 octets.
- APK : 54 086 006 octets ; SHA-256 `dae5ad9d4c62083644bc610303e362a4e2c5a64d8dff8dfea86c478917663d27`.
- Archive ZIP SHA-256 : `7312cba5e2cd7c7738351a8dc57d852605a259d409b50510736be1fd1d0057c1`.
- Contrôle APK : `unzip -t` réussi, aucune erreur d'intégrité.
- Version 1.10.7 / code 75. Release signée ignorée (secrets privés non configurés).
- Limite : compilation vérifiée ; réveil réel depuis écran noir, interaction écran verrouillé et qualité de reconnaissance conversationnelle restent à confirmer sur le POCO X7 Pro/HyperOS. Le SpeechRecognizer Android reste un moteur par segments ; l'application relance maintenant la capture après les erreurs de silence.
- Main vérifiée inchangée : `f3597ed4daebb8866c05679fe4790ec7d1055314`.

---

## Senshinia 1.10.7 — réveil écran éteint et écoute conversationnelle plus persistante (28 décembre 2026)

- **Réveil écran noir :** déclaration `android:showWhenLocked="true"` et `android:turnScreenOn="true"` directement sur `MainActivity`, afin qu'Android connaisse ces propriétés avant le premier `onCreate`. Les appels runtime `setShowWhenLocked` / `setTurnScreenOn` restent en complément. Le téléphone doit pouvoir allumer l'écran et afficher Senshinia au-dessus du verrou sans déverrouiller ni contourner son code.
- **Écoute conversationnelle :** les erreurs `ERROR_NO_MATCH` et `ERROR_SPEECH_TIMEOUT`, ainsi que les résultats vides, ne ferment plus la session normale après deux silences. Senshinia relance la capture tant que l'utilisateur n'a pas fermé le micro explicitement. Les confirmations d'appel conservent leur limite de trois essais.
- **Récupération moteur :** les déconnexions Audio/Client/Server récréent le SpeechRecognizer, les erreurs réseau et de surcharge déclenchent un délai de récupération adapté, sans couper le mode conversation. Un refus de permission reste un arrêt immédiat et explicite.
- **Moteur vocal :** le composant de reconnaissance configuré dans Android est désormais prioritaire ; Google n'est choisi qu'en repli si le moteur système configuré n'est pas disponible. La détection Vosk « Senshin » et les commandes manuelles ne sont pas modifiées.
- **Phrases françaises :** délai de silence augmenté pour tolérer les pauses naturelles au milieu d'une phrase sans finaliser trop tôt.
- **Version 1.10.7 / versionCode 75**, branche `android-native`. Compilation et vérification CI à venir. Aucun essai physique POCO X7 Pro/HyperOS n'est revendiqué à ce stade.

---

## Validation CI 1.10.6 — métadonnée Assistant corrigée et APK compilée (28 décembre 2026)

- Commit source : `f0d0aa81bdc7b6cfea432f760a8ad8a9308d1302`.
- Correction racine : AndroidManifest.xml déclare maintenant `android.voice_interaction` (au lieu de la mauvaise clé `android.voice_interaction_service`) pour le service `SenshinVoiceInteractionService`.
- GitHub Actions #477, run `52195749608` : conclusion `success`; `assembleDebug` et téléversement de l'artefact réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `18010452264`, archive `senshinia-1.10.6-preview.zip`, 26 645 200 octets.
- APK : 54 085 958 octets ; SHA-256 `d5923f5c96a0b901862772ba8e89223e0246d18c3bef7eb5f84cc0060399bcbd`.
- ZIP SHA-256 : `819642e9a445626736717eb339837076dbd29c389febc3364f35063ba4922e4c`.
- Contrôle ZIP/APK : `unzip -t` réussi, aucune erreur d'intégrité.
- Version 1.10.6 / code 74. Release signée ignorée (secrets privés non configurés).
- Limite : la compilation est vérifiée ; le lancement réel par `VoiceInteractionService` doit encore être confirmé sur le POCO X7 Pro/HyperOS. Après installation, si le service ne devient pas actif automatiquement, rouvrir le sélecteur d'assistant et confirmer Senshinia une fois.
- Main vérifiée inchangée : `f3597ed4daebb8866c05679fe4790ec7d1055314`.

---

## Correctif racine 1.10.6 — déclaration VoiceInteractionService (28 décembre 2026)

- Les captures utilisateur confirment que `RoleManager.ROLE_ASSISTANT` sélectionne bien Senshinia dans « Application d'assistant numérique », mais `VoiceInteractionService.isActiveService()` renvoie false au déclenchement du mot.
- Cause source trouvée dans `AndroidManifest.xml` : métadonnée du service déclarée sous `android.voice_interaction_service`, clé non reconnue par le framework. Android attend exactement `android.voice_interaction` (cf. `VoiceInteractionService.SERVICE_META_DATA`). Le rôle de l'application pouvait donc être sélectionné sans que le vrai service de session vocale soit publié au système.
- Correction : remplacer la clé par `android.voice_interaction`. Le filtre d'intent `android.service.voice.VoiceInteractionService`, la permission `BIND_VOICE_INTERACTION` et le XML de session sont gardés.
- Version 1.10.6 / code 74. Après installation, Android doit rescanner le manifeste ; si le paramètre n'est pas renouvelé automatiquement, l'utilisateur pourra rouvrir le sélecteur d'assistant et confirmer Senshinia une fois, sans refaire les réglages micro/batterie.
- Compilation CI et essai réel POCO X7 Pro/HyperOS à venir. Aucun fonctionnement matériel n'est encore revendiqué.

---

## Validation CI 1.10.5 — APK preview compilée (28 décembre 2026)

- Commit source : `9dd2f4fadf17ab3b529f404883697cc0b9dd1770`.
- GitHub Actions #475, run `52193314880` : conclusion `success`; `assembleDebug` et téléversement de l'artefact réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `18010150005`, archive `senshinia-1.10.5-preview.zip`, 26 645 197 octets.
- APK : 54 085 962 octets ; SHA-256 `d45938e4ae48c9aae20a3ed73a443ff5af9ce1c0d8e88c6d3ab4606c86a52386`.
- Archive ZIP SHA-256 : `4cfe6d0745a218a40f9b1c22942d21a0f4dad15040dae7f5ffbacaa01d2bd54e`.
- APK et ZIP testés : aucune erreur d'intégrité.
- Release signée ignorée (secrets privés de signature non configurés).
- Limite : la compilation est confirmée, mais aucun essai physique POCO X7 Pro/HyperOS n'est revendiqué. La priorité de test est l'ouverture automatique écran éteint/verrouillé.
- Main vérifiée inchangée : `f3597ed4daebb8866c05679fe4790ec7d1055314`.

---

## Senshinia 1.10.5 — correction du transfert écran verrouillé (28 décembre 2026)

- **Cause logicielle ciblée :** le raccourci direct était choisi dès que MainActivity avait reçu `onResume`, sans vérifier que l'écran était interactif, que Keyguard était déverrouillé et que la fenêtre possédait le focus. Une Activity restée derrière le verrou pouvait donc consommer le réveil sans être visible.
- **Routage corrigé :** le chemin direct n'est utilisé que lorsque MainActivity est réellement visible, déverrouillée et focalisée. Écran éteint ou verrouillé, le réveil passe obligatoirement par la session système `VoiceInteractionService` / `startAssistantActivity`.
- **Fermeture de session corrigée :** le code ne masque plus la session Assistant depuis `onCreate`/ `onNewIntent`. L'accusé de réception et la fermeture du pont Assistant sont différés jusqu'à ce que `MainActivity` confirme le focus réel de sa fenêtre. Le watchdog reste actif jusqu'à cette confirmation.
- **Diagnostic :** la notification passe à l'état « Android est sollicité pour ouvrir Senshinia… » avant `showSession()`, puis à « écran Senshin ouvert » uniquement après le focus fenêtre. Cela évite de confondre détection du mot, demande Assistant et ouverture effective.
- **Version 1.10.5 / versionCode 73**, branche `android-native`. Compilation et vérification CI à venir. Aucun test physique POCO X7 Pro/HyperOS n'est revendiqué à ce stade.

---

## Validation CI 1.10.4 — APK preview compilée (27 décembre 2026)

- Commit source compilé : `128448133d65a4dfb0567b7903a6fc8e6a56e7a7`.
- GitHub Actions #473, run `52164507494` : conclusion `success`; `assembleDebug` et téléversement de l'artefact réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `17997866850`, archive `senshinia-1.10.4-preview.zip`, 26 644 297 octets.
- APK extraite : 54 085 962 octets ; SHA-256 `0ae2b2ccf79537c77517a2da0658acdd5edee8e64b6c66652ae3d98228bf0b03`.
- Archive ZIP SHA-256 : `731bee589b67ccf00e225ab2f2578c82b31096ba484eb6ec4009dc2676dcb8bb`.
- ZIP contrôlée sans erreur. Build release signé ignoré : secrets privés de signature non configurés.
- Limite : la compilation est confirmée ; réveil écran éteint, transfert Assistant, pause/reprise et transcription M4A doivent encore être essayés sur POCO X7 Pro/HyperOS. La transcription a été ajoutée en traitement local Vosk/MediaCodec, sans validation physique de sa qualité.
- Main vérifiée inchangée : `f3597ed4daebb8866c05679fe4790ec7d1055314`.

---

## Senshinia 1.10.4 — reprise du réveil, Dictaphone complet et transcription hors ligne (27 décembre 2026)

- **Pause musicale automatique par voix supprimée :** recherche des chemins restants. Aucun appel de pause média depuis la détection de parole, `SpeechRecognizer.onBeginningOfSpeech`, le mot de réveil ou la fin TTS. Les commandes explicites « mets la musique en pause » / « arrête la musique » restent. Les pauses de sécurité dans `EmergencySupport` restent exclusivement réservées à une urgence réelle ou un test physique.
- **Réveil :** ajout d'un état persistant `wake_handoff_pending`, d'un horodatage et d'un identifiant de requête. Si Android relance `WakeWordService` pendant le passage « Senshin reconnu → ouverture Activity → micro conversation », le service restaure le délai de secours et retente la même requête auprès du service Assistant. Les confirmations obsolètes avec un autre ID sont ignorées. `onReady()` appelle maintenant une restauration qui respecte une conversation ou un enregistrement déjà en cours, au lieu de forcer systématiquement un nouveau démarrage.
- **Dictaphone :** `MediaRecorder.pause()` / `resume()` réellement branchés, état visible, compteur qui exclut le temps passé en pause, actions Pause/Reprendre/Arrêter dans l'application et dans la notification. Arrêter finalise le même fichier.
- **Interface Audio :** nouveau panneau d'enregistrement, forme d'onde visuelle, compteur, état En direct/En pause, liste plus lisible, pause/reprise et stop de lecture, confirmation avant suppression.
- **Transcription :** nouveau décodeur AAC/M4A local via `MediaExtractor` / `MediaCodec`, downmix/rééchantillonnage vers 16 kHz puis Vosk avec le modèle français déjà installé. Le texte est stocké localement à côté des métadonnées applicatives, affichable/repliable et copiable. Pas de service cloud ni d'API générative ; la qualité dépend du signal.
- **Version 1.10.4 / versionCode 72**, branche `android-native`. Compilation et vérification CI à venir. Aucun essai physique POCO X7 Pro/HyperOS n'est revendiqué à ce stade.

---

## Validation CI 1.10.3 — APK preview compilée (27 décembre 2026)

- Commit source : `79cdef50a5095c0a6f04e9974e48cf3341e0d1e7`.
- GitHub Actions #466, run `52071709816` : conclusion `success`; `assembleDebug` et téléversement de l'artefact réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `17960538059`, archive `senshinia-1.10.3-preview.zip`, 26 601 617 octets.
- APK extraite : 54 036 810 octets ; SHA-256 `df75216562b1ec31fcd2205a57a1754ea438acd382dfbbbb3d18dc41093f3311`.
- Archive ZIP SHA-256 : `e77bee9be5ab7ced334e9498fb977cd4c3242cba93c52cd97ef98e93fe277620`.
- APK contrôlée : intégrité ZIP/APK vérifiée sans erreur. Build release signé ignoré (secrets privés non configurés).
- Limite : la compilation est confirmée, mais aucun essai physique POCO X7 Pro/HyperOS n'a encore été réalisé.

---

## Senshinia 1.10.3 — réveil persistant et transfert Assistant renforcé (27 décembre 2026)

- Réveil : les actions de confirmation/échec du transfert relancent maintenant le service avec `startForegroundService`, et chaque commande non-STOP promeut le service avant de traiter son action. Un service recréé en arrière-plan ne démarre donc plus Vosk comme simple service sans notification micro de premier plan.
- État micro : persistance du fait que la veille est en pause pendant une conversation ou un enregistrement. Après un redémarrage système du service, le microphone Vosk ne se rouvre pas en concurrence avec SpeechRecognizer ; la reprise explicite efface cet état.
- Fermeture de l'application : `WakeWordService` déclare explicitement `stopWithTask=false` et réaffirme son premier plan dans `onTaskRemoved`. Au retour de MainActivity, une restauration différée relance l'écoute uniquement si aucune conversation, prise d'appel ou capture Dictaphone n'est active.
- Ouverture : la notification ouvre directement Senshinia en mode conversation. La session Android Assistant retente une fois l'ouverture de MainActivity et conserve le verrou CPU jusqu'à la confirmation, avec un délai de récupération plus long pour les démarrages à froid.
- Version 1.10.3 / code 71 ; branche `android-native`. Compilation et vérification de CI à venir. Aucun essai physique POCO X7 Pro/HyperOS n'est revendiqué à ce stade. Une fermeture forcée depuis les réglages Android reste une interdiction système distincte d'un simple balayage de l'application.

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

## Correctif compile 1.10.2 — pause d'urgence conservée (27 décembre 2026)

Le premier build a révélé deux appels à `pauseAllActiveMedia` dans `EmergencySupport`. La méthode est restaurée uniquement pour les déclenchements d'urgence et les tests physiques. Aucun chemin de détection de voix, de wake word ou de synthèse vocale ne l'appelle. La pause automatique à la voix reste supprimée.

# Senshinia 1.10.2 — agenda fixe, pause auto retirée, réveil prioritaire, gestion des enregistrements (27 décembre 2026)

- Agenda : destination imposée au compte Google `casertalino83@gmail.com`. Le code ne regarde plus les autres comptes et ne demande plus de choisir un mail à l'oral. La lecture de l'agenda du jour filtre aussi sur ce même compte. Le calendrier principal modifiable est choisi automatiquement.
- Pause automatique : supprimée de la détection vocale en fond, du début de parole Android et de la fin de la voix TTS. La musique n'est plus mise en pause automatiquement par Senshinia ; les commandes manuelles restent séparées.
- Réveil vocal : micro de reconnaissance du téléphone uniquement. La surveillance et la recréation de route Bluetooth ont été supprimées pour éviter d'interrompre le flux. Le RMS reste un diagnostic écran éteint, sans classification de parole ni commande média. Le service micro de premier plan et le PARTIAL_WAKE_LOCK restent en place.
- Enregistrements : onglet Audio intégré avec liste, lecture, suppression et démarrage/arrêt. Les fichiers restent dans Musique/Senshinia.
- Validation : compilation et essai POCO X7 Pro/HyperOS en attente. L'écran éteint doit être testé physiquement.
- Version 1.10.2 / code 70 ; branche exclusive `android-native`. Ne pas modifier `main`.

---

## CI 1.10.1 — compilation preview réussie (27 décembre 2026)

- Commit source compilé : `eb416147fc8b041507b069f2d04a7302a3a8b22a`.
- GitHub Actions : exécution #461, run ID `52067802250`, conclusion `success`.
- `assembleDebug` et téléversement de l'APK preview réussis.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17958588495`, 26 591 921 octets (archive ZIP).
- APK extraite : 54 036 774 octets ; SHA-256 `376b8d4312ec07f0c45f25a279463e6303e2475150d567efccfcd5f3999f0e04`.
- Release signée ignorée : secrets privés de signature non configurés.
- Limite : compilation vérifiée ; aucun essai physique POCO X7 Pro/HyperOS n'est revendiqué.

---

# Senshinia 1.10.1 — correctifs Dictaphone, pause vocale, veille verrouillée et ciblage agenda (27 décembre 2026)

- **Dictaphone :** la commande « enregistre » utilise maintenant `SenshinRecorderService` et le `MediaRecorder` interne. Le service est déclaré en type microphone au premier plan. La séquence d'initialisation est corrigée ; le fichier est enregistré dans `Musique/Senshinia`, avec une notification persistante et bouton Arrêter. Le double appui des écouteurs arrête et sauvegarde directement.
- **Écran éteint :** les transitions SCREEN_OFF/SCREEN_ON ne détruisent plus l'AudioRecord. Le même flux micro est conservé pendant le verrouillage, avec le service microphone au premier plan et le PARTIAL_WAKE_LOCK. La lecture audio est non bloquante pour laisser la boucle de veille réactive si HyperOS retarde momentanément l'entrée.
- **Pause vocale :** le profil Bluetooth unique correspondant exactement aux écouteurs configurés peut désormais être accepté même si HyperOS n'expose pas le sink A2DP dans AudioManager. Plusieurs sorties distinctes restent refusées. Le seuil VAD PCM est abaissé.
- **Agenda :** Senshinia propose maintenant de lister et choisir explicitement un calendrier Google lorsque plusieurs calendriers primaires/comptes sont disponibles. La sélection est mémorisée ; plus de choix arbitraire par ordre alphabétique. Commandes : « liste mes agendas », puis « utilise l'agenda [nom] ». La capture de l'application agenda attendue reste nécessaire pour confirmer le bon calendrier cible sur le téléphone.
- **Validation :** ces modifications sont codées ; elles ne sont pas encore compilées ni essayées physiquement. La compilation ne prouve pas le fonctionnement réel. Dictaphone, pause Spotify, mot de réveil écran éteint et agenda doivent être testés sur le POCO X7 Pro/HyperOS.
- **Version :** 1.10.1 / versionCode 69 ; branche exclusive `android-native`. Ne pas modifier `main`.

---

# BLOCAGE ACTUEL — RETOUR UTILISATEUR APRÈS LES DERNIERS CORRECTIFS (27 DÉCEMBRE 2026)

Le dernier retour de terrain est négatif sur les quatre fonctions suivantes. Ne pas traiter la description de la version 1.10.0 comme une validation : l'utilisateur signale que les comportements ne fonctionnent toujours pas.

- **Agenda :** l'événement ne se retrouve toujours pas dans l'agenda attendu. L'utilisateur va transmettre une capture de l'application/calendrier cible ; ne pas modifier la sélection du calendrier à l'aveugle avant de l'avoir examinée.
- **Pause vocale :** la lecture ne se met toujours pas en pause quand Senshinia entend quelqu'un parler.
- **Mot de réveil écran éteint :** fonctionne lorsque l'écran est allumé, mais échoue lorsque l'écran est éteint/verrouillé.
- **Dictaphone :** l'application s'ouvre, mais l'enregistrement ne démarre pas.

## Diagnostic source vérifié sur le HEAD actuel

- L'agenda écrit directement dans le calendrier Google visible/modifiable/synchronisé sélectionné par `SenshinDeviceActions.insertCalendarEventDirect`. Le compte et l'occurrence doivent être vérifiés ; la capture de l'agenda cible est indispensable pour lever l'ambiguïté sur le calendrier réellement attendu.
- La pause vocale dépend de la validation stricte de l'appareil Bluetooth autorisé (nom configuré exact : `écouteurs sport`) ainsi que d'une sortie audio Bluetooth unique. Si cette vérification échoue, aucune commande `MEDIA_PAUSE` n'est envoyée. La notification et le diagnostic Bluetooth doivent être examinés avant d'assouplir la sécurité.
- Le réveil écran éteint passe par `VoiceInteractionService.showSession()`, `VoiceInteractionSession.startAssistantActivity()`, le type de service microphone au premier plan et un `PARTIAL_WAKE_LOCK`. Le code redémarre aussi `AudioRecord` au changement d'état de l'écran. Le retour utilisateur prouve que le résultat réel n'est pas bon ; vérifier le signal RMS de la notification et les journaux avant tout nouveau changement de mécanisme.
- Le lancement Dictaphone utilise encore `MediaStore.Audio.Media.RECORD_SOUND_ACTION` pour ouvrir l'application OEM. Le démarrage automatique dépend ensuite du clic via `EmergencyKeyAccessibilityService`. `SenshinRecorderService.kt` existe mais n'est ni déclaré dans `AndroidManifest.xml`, ni appelé par le flux actuel de `MainActivity` : il ne constitue donc pas actuellement un repli fonctionnel.

## Étapes obligatoires à la reprise

1. Examiner la capture fournie pour cibler l'agenda réellement utilisé et vérifier le compte/calendrier.
2. Corriger le démarrage du Dictaphone à partir du comportement observé de l'application OEM ; ne jamais annoncer un démarrage sur le seul fait que l'activité s'ouvre.
3. Pour la pause, utiliser le diagnostic affiché après une détection de voix afin de distinguer VAD, identité Bluetooth et refus du lecteur média.
4. Pour l'écran éteint, comparer la notification RMS écran éteint, le statut du service et les journaux de transition écran ON/OFF.
5. Conserver les changements Android exclusivement sur `android-native`. Aucun APK ni livraison ne doit être présenté comme validé sans test matériel réel sur le POCO X7 Pro.

---

# Reprise immédiate — livraison 1.10.0 (27 décembre 2026)

- Branche exclusive : `android-native`. Le `main` doit rester inchangé.
- Version cible : **1.10.0 / versionCode 68**.
- Dernier lot : pause vocale via analyse PCM locale, micro Bluetooth des écouteurs si Android le rend disponible, commandes MEDIA_PAUSE explicites, mot de réveil partiel accéléré.
- Lot 1.10.0 : filtre aux calendriers Google synchronisés, compte Google nommé, synchronisation demandée et présence de l'occurrence vérifiée via `Instances`.
- Dictaphone Xiaomi : paquet résolu dynamiquement ; bouton Record recherché par libellé et identifiant de ressource, y compris vues non importantes ; 12 tentatives et notification d'appui manuel si aucun contrôle n'est accessible. Micro Vosk libéré jusqu'à la fermeture.
- Réveil : la session Assistant reste active jusqu'à l'accusé de réception de MainActivity ; watchdog de 6 s. Événements écran ON/OFF surveillés et AudioRecord recréé ; la notification indique le RMS capté écran éteint.
- Pause : route audio Bluetooth exacte et appareil appairé unique utilisés comme repli seulement si HyperOS ne fournit pas les profils A2DP/HEADSET ; VAD PCM abaissé.

- Correctif 1.9.9 : agenda Google sélectionne d'abord un calendrier synchronisé et relit l'événement créé avant d'annoncer le succès.
- Dictaphone : suppression du redémarrage de Vosk après 900 ms ; le micro Senshinia reste arrêté pendant l'enregistrement Xiaomi. Reprise seulement après retour du Dictaphone et TTS de confirmation.
- Double appui écouteurs pendant Dictaphone : demande Arrêter via la notification ou bouton visible, sans créer une seconde session micro.
- Réveil : en premier plan, dispatch direct à MainActivity déjà visible ; en arrière-plan, session VoiceInteraction Android standard.
- Bluetooth : les profils A2DP/HEADSET sont obligatoires, HEARING_AID/LE_AUDIO optionnels ; plusieurs sorties Bluetooth distinctes restent refusées.

- Correctif 1.9.8 : profil Bluetooth actif (A2DP/HEADSET/HEARING_AID/LE_AUDIO) + alias exact `écouteurs sport`, VAD PCM plus sensible et détection de secours sur hypothèses Vosk stables.
- Le passage « Senshin reconnu → activité Assistant reçue → micro de conversation prêt » est maintenant instrumenté. Les lancements directs d'activité depuis le service arrière-plan ne sont plus utilisés en secours ; l'ouverture passe par l'API système de session Assistant.
- Le moteur SpeechRecognizer est recréé en cas d'erreur de démarrage et réessaie jusqu'à cinq fois ; la veille reprend avec un état d'erreur explicite si le transfert échoue.
- Correctif 1.9.7 : la pause musique artificielle à l'ouverture a été supprimée ; VAD PCM et `SpeechRecognizer.onBeginningOfSpeech` déclenchent une pause explicite uniquement avec l'alias Bluetooth `écouteurs sport`.
- Le service surveille les entrées Bluetooth et recrée `AudioRecord` quand le micro SCO/BLE des écouteurs apparaît. La notification affiche la source micro réellement routée.
- Transfert micro renforcé : libération de la veille avant SpeechRecognizer, réessais en cas de moteur occupé, watchdog de 10 secondes pour relancer Vosk si l'ouverture reste bloquée.
- Le modèle Vosk est conservé en mémoire pendant la vie du service. Les retours d'erreur de lancement VoiceInteractionSession sont transmis à la veille.

- Écouteurs autorisés : alias Android exact **`écouteurs sport`**. Une autre sortie Bluetooth physique (voiture, enceinte, autre casque) bloque la pause.
- Aucun SCO ni mode communication forcé : si le micro Bluetooth n'est pas exposé par Android, l'entrée standard du téléphone reste utilisée.
- Réveil : détection partielle exacte plus rapide, tampons audio de 32 ms, délais de secours Assistant réduits.
- Notification : réémission tentée toutes les 2 secondes ; elle reste révocable par Android et par l'utilisateur via les contrôles système.
- POCO/HyperOS : activer Démarrage automatique en arrière-plan et Batterie > Aucune restriction pour Senshinia ; conserver l'application comme assistant Android et autoriser le micro.
- CI = compilation seulement. Tous les comportements audio, écran éteint et Bluetooth doivent être testés sur le POCO.
- APK preview/debug uniquement tant que les secrets privés de signature release ne sont pas configurés.
- Les documents de continuité, le journal, le statut et le backlog doivent rester synchronisés avec ce lot.

---# SENSHINIA — À LIRE EN PREMIER AVANT TOUTE REPRISE

## Travail source en cours après 1.9.1 — 26 décembre 2026

- Dernier changement source : commit `9d480d007ac6bd77e4916092dc572b90cfcb72d6` sur `android-native`.
- La pause vocale ne se base plus sur `AudioDeviceInfo.address`, que le native audio server peut anonymiser. Elle résout le nom de la sortie audio via les appareils Bluetooth appairés, puis stocke uniquement une empreinte SHA-256 de l'adresse `BluetoothDevice`.
- L'inscription exige une seule sortie Bluetooth et un seul appareil appairé correspondant. À l'utilisation, la fonction se désactive lorsqu'une seconde sortie Bluetooth est présente ou que l'identité est ambiguë.
- Les profils par nom existants sont migrés seulement lorsqu'une correspondance d'appareil appairé est unique.
- Version affichée toujours 1.9.1 / versionCode 59. GitHub Actions **#435** réussie (`assembleDebug` + upload de l'APK preview) ; artefact `17935477298`, ZIP 26 540 227 octets, SHA-256 `ebb316f28f1fd313ff5524a730f110d2886779360b27a8573794ec7603b88e27`. Aucun essai matériel POCO X7 Pro revendiqué.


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



## Règle de développement progressif — décision utilisateur du 26 décembre 2026

- Chaque nouvelle idée, demande ou anomalie Senshinia doit être inscrite immédiatement dans le dépôt, sur `android-native`, afin qu'une nouvelle conversation puisse reprendre sans dépendre de l'ancien historique.
- Si la demande est suffisamment précise et techniquement définie, modifier directement le **code source de l'application** dans la même session, puis documenter les fichiers et le comportement concernés. Ne pas s'arrêter à une simple note de backlog lorsque l'implémentation est claire.
- Si une information manque, si plusieurs comportements sont possibles ou si la faisabilité dépend d'un appareil/API non vérifié, inscrire la décision et le diagnostic à faire dans le backlog au lieu d'écrire un comportement arbitraire. Dès que la solution est décidée, reprendre le code source.
- Les modifications source peuvent être commitées progressivement sur `android-native`, sans produire une APK à chaque étape. Garder les modifications cohérentes et compilables autant que possible.
- **La compilation, la CI et la génération d'APK sont regroupées** en un lot cohérent. Incrémenter la version et produire une APK preview lorsque le lot est prêt et que l'utilisateur demande de lancer la livraison. Ne jamais toucher à `main`.
- À chaque reprise, lire ce backlog, cette fiche de continuité et le HEAD courant de `android-native`, puis continuer les changements source non livrés. Ne jamais présenter une idée documentée comme une fonction déjà codée.


## Backlog persistant des demandes utilisateur

Lire `.senshinia/VOICE_ASSISTANT_BACKLOG.md` après cette fiche et y consigner chaque nouvelle demande Senshinia. Les demandes sont regroupées en lots ; pas de nouvelle APK à chaque idée. Attendre l'accord explicite de l'utilisateur avant de lancer un lot de développement/livraison.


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


> **Règle obligatoire pour chaque conversation de développement :** repartir de ce fichier et du dernier état de la branche `android-native`. Ne jamais supposer qu'un ancien échange décrit encore le code actuel.

## Décision de sécurité la plus récente — 22 décembre 2026

- Senshinia reste l'assistant Android ; ne pas demander le rôle Téléphone.
- Le composeur, l'écran d'appel, l'InCallService et l'onglet Téléphone Senshinia sont retirés. L'application Téléphone préinstallée gère les appels entrants et l'audio.
- Les commandes vocales d'appel aux contacts restent disponibles avec confirmation oui/non, puis Android Telecom lance les appels ordinaires.
- Pour 17/112/15/18, « oui » confirme dans Senshinia ; le composeur Android natif s'ouvre ensuite et exige une validation finale à l'écran pour une application tierce non composeur par défaut.
- Le mode urgence, contacts chiffrés, SMS/GPS proches, SMS 114, test physique Volume + et mot de réveil restent conservés.
- Aucun haut-parleur ni annonce TTS d'appel n'est forcé. La localisation d'urgence native dépend du téléphone, du réseau et du numéro.
- Le réveil « Senshin » reste à valider physiquement sur POCO X7 Pro.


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
### Historique des correctifs 1.8.5 — composants depuis retirés en 1.8.7
- Préavis limité à 0/5/10/15/20/25/30 minutes ; les anciennes valeurs 45/60 sont normalisées vers le dernier preset autorisé selon l'intervalle de ronde.
- Suppression du nettoyage des préférences chiffrées de contacts exécuté à chaque ouverture ; la configuration ne doit plus disparaître au démarrage.
- Démarrage plus défensif : échec du service écouteurs ou de la restauration de rappel logué sans fermer l'écran principal ; erreur de restauration des rondes signalée.
- Bouton direct pour armer le test physique vers le numéro de grand-mère, après confirmation ; un seul maintien Volume + de cinq secondes déclenche l'appel personnel et un SMS TEST. Nécessite le numéro personnel configuré et le service Accessibilité activé ; le téléphone natif gère l'appel.
- L'ancien rôle ROLE_DIALER n'est plus utilisé depuis 1.8.7.
- Les statuts d'annonce précisent que la voix est lue localement sur le haut-parleur. L'audibilité distante n'est pas garantie par les API publiques Android.
- ChatGPT reste une application tierce : le rapport de crash Senshinia ne peut pas diagnostiquer ses fermetures. L'ouverture de ChatGPT dispose d'un repli navigateur.
- CI 1.8.5 réussie, APK preview extraite et vérifiée ; test POCO X7 Pro obligatoire.

### Correctifs 1.8.4 — à tester sur POCO X7 Pro
- L'écran Rondes propose les avances 0/5/10/15/20/25/30/45/60 min ; le préavis doit rester inférieur à l'intervalle et la vraie cadence reste inchangée. À 45 minutes d'intervalle, le préavis maximal possible est 30 minutes.
- « Fais une ronde dans deux minutes » crée un seul rappel ponctuel et ne touche pas aux rondes répétitives.
- Le formulaire d'urgence comprend le numéro de grand-mère ; les noms Mamie/Mémé/Grand-mère sont résolus. Le rôle Téléphone Senshinia n'est plus utilisé depuis 1.8.7 ; l'appel du test est géré par l'application native.
- Appels entrants : gérés par l'application Téléphone préinstallée depuis la version 1.8.7 ; l'InCallService Senshinia a été retiré.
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

- Nouvel élément A5 : annonce du correspondant et demande de réponse uniquement avec les écouteurs Bluetooth précisément autorisés ; examiner ROLE_CALL_SCREENING pour l'identification, préserver le téléphone natif et valider séparément la réponse vocale (acceptRingingCall dépréciée et permission ANSWER_PHONE_CALLS). Aucun comportement d'appel n'est encore codé ou activé.


## Téléphone Senshinia 1.10.44 — 2 janvier 2027

- Version candidate `1.10.44` / `versionCode 112`, branche `feature/native-dialer-foundation` uniquement.
- Interface téléphone reconstruite dans l'identité Senshinia : Favoris, Récents, Contacts, Clavier et Options ; bouton « Appeler » libellé et accessible ; un `ACTION_DIAL` reçu préremplit le clavier et ouvre directement l'onglet Téléphone.
- Ajout d'une demande facultative du rôle Android `ROLE_DIALER` via le dialogue `RoleManager`, déclenchée uniquement par une action explicite dans l'interface. Aucune activation silencieuse. Le statut réel est revérifié au retour du dialogue ; l'utilisateur peut revenir au gestionnaire des applications par défaut Android.
- Les appels sortants passent à `TelecomManager.placeCall` quand Senshinia détient le rôle ; sinon le numéro est transmis à l'application Téléphone actuelle. Les échecs Telecom restent visibles.
- L'écran d'appel affiche un sélecteur entre les appels simultanés exposés par Telecom ; sélectionner un appel en attente déclenche `unhold()`. Les options audio, DTMF, attente et fusion restent limitées aux capacités Telecom.
- Options : paramètres téléphoniques opérateur, SIM/réseau, applications par défaut et Messages. Les fonctions réservées à la SIM, à l'opérateur ou au firmware ne sont pas simulées.
- Urgence : le chemin existant conserve `ACTION_DIAL` et le clic d'accessibilité vérifie toujours le numéro exact et un bouton « Appeler » visible dans le composeur choisi. Le nouveau clavier rend ce bouton accessible. Cela ne confirme ni que l'appel est connecté ni qu'un opérateur/secours a répondu.
- **Statut de sécurité :** ne pas considérer Senshinia comme téléphone d'urgence validé avant les essais physiques POCO X7 Pro/HyperOS : entrants, refus/réponse, manqués, sortants, écran verrouillé, audio Bluetooth/haut-parleur, double appel/bascule, SIM, redémarrage et retour au téléphone natif. Aucun appel vers un numéro d'urgence ne doit être utilisé pour tester.
- CI de cette version : à vérifier. Aucune validation matérielle n'est revendiquée.


## Téléphone 1.10.45 — compléments d'interface (2 janvier 2027)

- Accès rouge et visible à l'appel d'urgence 112 depuis l'écran Favoris. L'action passe par le même routage que le composeur : TelecomManager si Senshinia détient ROLE_DIALER, composeur Android courant sinon.
- Historique enrichi avec recherche par nom/numéro et filtres Tout, Manqués, Entrants, Sortants, Refusés et Bloqués.
- Au refus d'une demande d'appel d'urgence par Telecom alors que Senshinia détient ROLE_DIALER, ne pas lancer deux fois ACTION_DIAL ; l'écran d'appelant présente un seul repli manuel.
- Les fonctions facultatives d'identification anti-spam, blocage centralisé, messagerie vocale visuelle et enregistrement restent dépendantes de services/roles Android ou de l'opérateur et ne sont pas déclarées comme achevées.
- Nouvelle validation CI requise ; les tests réels d'appels entrants/sortants et SOS sur POCO X7 Pro/HyperOS restent indispensables. Ne pas appeler les numéros d'urgence pour tester.


### Vérification CI finale 1.10.45 — 2 janvier 2027

- Source compilée : `acab34859c3e19307d1bae44e9922adb3daad25a` (`feature/native-dialer-foundation`).
- GitHub Actions run #800 : `53256794166` — `testDebugUnitTest` et `assembleDebug` réussis ; artefact téléversé.
- Artefact `senshin-ia-preview-debug-apk`, ID `18448967893`, archive SHA-256 `dcdb4fa5318d438f349f5a75414ef60793508aeacf9476af382fe4cc84162836`.
- APK extrait et vérifié : `SenshinIA-Preview-1.10.45.apk`, 54 520 008 octets, SHA-256 `1da7b690fe218bab26253ff00faf9e96a8524ff97830e68d4fbc33f2254c01e6`.
- Release signée ignorée, car la clé/secrets privés de publication ne sont pas configurés. Il s'agit d'une version Preview debug.
- Aucun essai physique POCO X7 Pro/HyperOS n'a été exécuté ; les appels entrants/sortants, audio, SIM et SOS restent à vérifier sur l'appareil. Ne pas déclencher un véritable appel aux secours pour tester.


### Build validé 1.10.48 — 2 janvier 2027

- Source : commit `de957295d445fb057892060644d39ad5479cc724` sur `feature/native-dialer-foundation`.
- GitHub Actions run #804 `53258689179` : terminé avec succès ; `testDebugUnitTest` et `assembleDebug` réussis ; artefact téléversé.
- Artefact `senshin-ia-preview-debug-apk`, ID `18449238935`, archive SHA-256 `7838a592a2e6a3a7af60894e1c642c31621f91f8be0e3eb9a5be1132a83c5c92`.
- APK extrait et vérifié : `SenshinIA-Preview-1.10.48.apk`, 54 520 008 octets, SHA-256 `41b0996c5ea8b0f9a42cff6f5f6ef8e2688e292a79e51f35d68b4d074321aa9a`.
- Clé de signature privée de production absente : build Preview/debug uniquement.
- Tests unitaires incluent désormais la normalisation des numéros d'urgence, le rejet des numéros d'urgence pour les essais personnels et la possibilité de retenter le SOS après l'anti-rebond de 2,5 s.
- Non validé : radio/modem/SIM, réseau opérateur, rôle Téléphone HyperOS, appels entrants sur écran verrouillé, audio Bluetooth, connexion réelle aux secours. Ne pas utiliser un numéro d'urgence pour tester.
