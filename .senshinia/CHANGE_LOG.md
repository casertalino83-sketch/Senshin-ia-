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

## 2 janvier 2027 — Senshinia 1.10.43 : build Preview compilé et vérifié

- GitHub Actions #791 / run `53252784626`, conclusion **success** sur la branche `feature/native-dialer-foundation`, commit `24c7c0b9bb4451fbfd0d701c4cd16ce7dff0de35`.
- Tests unitaires, `assembleDebug` et upload de l'artefact Preview réussis.
- Artefact Preview ID `18446933409` ; ZIP SHA-256 `eeb0b39c1c2fc32a8e1706a87b65b4ad2d112e787c2bcf85d1cf6540f927dcbc`.
- APK `SenshinIA-Preview-1.10.43.apk`, 54 487 240 octets ; SHA-256 `8cd6cb8ec4695e614c374bfe81d7e9aec284df6d443efb1678c8839dcd2ca066`. ZIP et APK extraits ; contrôle d'intégrité ZIP réussi.
- Release signée non produite, secrets privés de signature non configurés. Livraison : APK Preview/debug `fr.senshin.ia.preview`.
- Le micro, la notification de réveil et l'envoi SMS via SIM/réseau restent à vérifier sur POCO X7 Pro / HyperOS. Aucun appel d'urgence ni SMS réel n'est utilisé comme test automatique.

---

## 2 janvier 2027 — Senshinia 1.10.43 : SMS direct, récupération micro et veille

- Bump `versionCode 111` / `versionName 1.10.43` sur `feature/native-dialer-foundation` uniquement.
- Messages : remplacement du flux brouillon `ACTION_SENDTO` + appui manuel par envoi `SmsManager` déclenché après confirmation vocale oui/non. Gestion des SMS longs multipart avec callback de chaque segment et erreurs réseau/SIM. Permission runtime `SEND_SMS`. Aucun rôle `ROLE_SMS`, aucune permission `READ_SMS`, aucune substitution de l'application Messages ; Android persiste le SMS envoyé dans le SMS Provider.
- Micro : un refus Android ne marque plus le micro comme coupé manuellement ; tentative unique de recréation de SpeechRecognizer nul avant échec ; état de démarrage remis à zéro après épuisement des reprises.
- Réveil : au retour de MainActivity, rétablissement du service/notification uniquement si l'écoute est autorisée par les préférences et si modèle, rôle Assistant, permission et état de session le permettent.
- Activité : correctif de défilement 1.10.42 conservé.
- CI, APK et vérification physique POCO X7 Pro / HyperOS à compléter. Le succès de compilation ne prouve pas l'envoi opérateur ni le fonctionnement matériel. Ne jamais utiliser un numéro d'urgence pour les essais.

---

## 2 janvier 2027 — Senshinia 1.10.42 : correctif de défilement Activité

- Bump `versionCode 110` / `versionName 1.10.42`.
- L'écran `SenshinActivityHub` conserve son `verticalScroll`, mais il est désormais enveloppé par `Box(Modifier.padding(innerPadding))` comme les onglets Accueil et Téléphone. La marge de la barre de navigation inférieure est correctement soustraite, permettant d'atteindre complètement la carte Enregistrements.
- Aucun changement au moteur vocal/micro.
- Build CI et APK Preview à contrôler. Aucun appel vers un numéro d'urgence utilisé en test.

---

## 2 janvier 2027 — Senshinia 1.10.41 candidate : Assistant et téléphone

- Bump `versionCode 109` / `versionName 1.10.41` pour permettre l'installation de la nouvelle Preview par-dessus la Preview précédente.
- Assistant : œil central cliquable pour activer/couper le micro ; conversation et saisie masquées par défaut derrière « Afficher la conversation ».
- Capture : état de démarrage séparé de l'écoute réelle confirmée par Android ; deux reprises automatiques maximum ; recréation du moteur vocal avant la dernière reprise ; interruption du TTS sur activation manuelle.
- Transfert micro : éviter une attente de libération Vosk si le modèle de réveil n'est pas prêt ; empêcher la reprise du service de veille sans modèle ni permission.
- Réglages : vue condensée, Spotify et Sécurité/diagnostics repliables ; accès à l'autorisation Android d'alerte plein écran.
- Télécom : notification persistante d'appel sortant, écran d'appel lancé quand possible, `USE_FULL_SCREEN_INTENT` déclaré, choix des sorties audio selon Telecom, fusion proposée seulement pour les appels fusionnables.
- CI #772 / run `53248475582` : tests et compilation Preview passés avant le bump de version. Vérifier le run déclenché par le commit de version et l'artefact final.
- Aucun rôle par défaut modifié ; aucune validation physique POCO X7 Pro/HyperOS ; aucun appel vers un numéro d'urgence utilisé en test.

---

## 2 janvier 2027 — correctifs Assistant et fondations Téléphone (branche feature/native-dialer-foundation, candidat)

- Refonte de l'onglet Assistant : grand œil central cliquable ; bascule du micro sur l'œil ; historique et saisie masqués par défaut derrière « Afficher la conversation ».
- L'état « micro actif » attend maintenant `RecognitionListener.onReadyForSpeech` ; ajout d'un état de démarrage distinct.
- Réductions des reprises de conversation à deux maximum ; réinitialisation du moteur avant la dernière reprise ; arrêt du TTS sur activation manuelle pour limiter l'auto-capture.
- Correction du transfert micro : le partage AudioRecord/Vosk n'est demandé que si le modèle de réveil est réellement prêt ; la veille ne redémarre pas sans modèle vocal et permission micro.
- Paramètres condensés, éléments avancés repliables (Spotify, sécurité/diagnostics) ; ajout du raccourci vers le réglage Android des alertes d'appel plein écran.
- Télécom : notification persistante d'appel sortant, ouverture automatique de l'écran d'appel lorsque possible, déclaration `USE_FULL_SCREEN_INTENT`, contrôles audio limités aux routes disponibles et fusion d'appels conditionnée aux capacités Telecom.
- Aucun rôle par défaut modifié ; aucune validation matérielle ; aucun appel vers les secours utilisé en test. Version Gradle reste 1.10.40 / code 108 en attendant la CI du candidat.

---

## 1 janvier 2027 — Senshinia 1.10.40 : Messages natif et candidat Release

- Bump `versionCode 108` / `versionName 1.10.40`.
- Suppression du sous-écran Messages dans Senshinia et de `SenshinMessaging.kt`; suppression des permissions READ_SMS/SEND_SMS, du receiver de statut SMS et du filtre ACTION_SENDTO de MainActivity.
- Ajout de `SenshinMessagesLauncher` : ouverture de l'application Messages native ou préparation d'un brouillon via `ACTION_SENDTO` ; Senshinia n'envoie plus de SMS elle-même. La lecture vocale ouvre l'application Messages et ne prétend pas lire les messages au sein de Senshinia.
- Les boutons Messages de l'accueil et du téléphone pointent vers l'application Android existante.
- Écran Récents branché sur `CallLog.Calls`, avec appels entrants/sortants/manqués, date, durée et rappel après permission.
- Le workflow permet maintenant la construction de l'APK Release signé sur la branche de validation. Artefact à contrôler avant partage.
- Aucun rôle par défaut modifié, aucun essai réel vers numéro d'urgence, aucun test matériel encore réalisé.

---

## 1 janvier 2027 — refonte visuelle et fondations Télécom (branche feature/native-dialer-foundation)

- Alignement du tableau de bord sur la maquette choisie : SENSHIN blanc / IA rouge, même palette sombre, raccourcis Appeler, Messages, Agenda, Musique.
- Ajout de l'écran Assistant conversationnel : affichage de l'historique, saisie écrite, démarrage/arrêt micro et arrêt TTS, en réutilisant `processMessage`, le moteur vocal et la synthèse existants.
- Ajout de la réception d'intents `ACTION_DIAL` : ouverture de l'onglet Téléphone et préremplissage du numéro demandé.
- Enregistrement des composants `SenshinInCallService`, `SenshinInCallActivity` et `SenshinCallActionReceiver` dans le manifeste ; le contrôleur Telecom existant gère états d'appel, commandes, audio et notifications entrantes/manquées.
- Le clavier choisit Telecom seulement si le rôle téléphone est détenu, et garde le composeur Android comme repli.
- Icône adaptive : fond plus profond et monochrome aligné à l'œil rouge ; l'illustration foreground WebP déjà utilisée par l'icône est conservée.
- Nettoyage du fichier UI et du document de refonte provisoires qui faisaient doublon ; le cahier des charges principal `docs/SENSHINIA_FINAL_REDESIGN_SPEC.md` reste la référence.
- Validation : tests/compilation CI pas encore confirmés au moment du commit ; appareil POCO X7 Pro non testé. Aucun rôle Téléphone ou SMS demandé, aucune urgence réelle testée.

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

## 1.10.23 — volume vocal de la musique et retour Waze (28 décembre 2026)

- Ajout des commandes de hausse/baisse du volume musical en trois niveaux (léger 7 %, moyen 20 %, fort 35 % de la plage de volume, au moins un cran).
- Variantes de langage : « monte/baisse un peu », « augmente/diminue légèrement », « monte/baisse le son », « augmente/diminue le volume », « beaucoup », « énormément », « plus fort », « moins fort ».
- Réglage limité à `AudioManager.STREAM_MUSIC`, indicateur natif Android ; les volumes appel/sonnerie/notifications restent séparés.
- La réponse est traitée comme commande média ponctuelle via `speakMusicReply` pour laisser `finishAfterWakeCommand` restaurer l'application précédente (Waze typiquement).
- Les commandes next/previous gardent le MediaSessionManager existant ; aucune navigation vers l'application Spotify n'est demandée quand une session Spotify active existe.
- Version source 1.10.23 / versionCode 91. Build GitHub Actions #588 (run `52243726774`) **success** sur le commit `232bf30a6bee455f29d9e6fe6f872482dc6616bc` ; compilation `assembleDebug` et upload artifact réussis.
- Artefact Preview ID `18030040637`, ZIP 26 831 005 octets, SHA-256 `8965e1d50def5cbc9dd250901d7c8ee6bf7d737a8a9c045e079f7fdba9fd1601`.
- APK extraite 54 266 502 octets, SHA-256 `908f7bbb5f9d81d716a08a58a8c4a24677b751fd858d3c46427e4aba676b0156` ; ZIP et APK passent `unzip -t`. Release signée ignorée faute de secrets privés.
- Essais POCO X7 Pro/HyperOS encore nécessaires. La vraie fenêtre flottante/PiP n'est pas incluse dans cette version.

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

## Validation CI 1.10.19 — APK Spotify/Waze compilée (28 décembre 2026)

- Commit HEAD compilé : `85d53ff9f5db17335164bd003be0fb6da6fbf102`.
- GitHub Actions #556, run `52231330176` : conclusion `success`. SDK App Remote téléchargé ; `assembleDebug` et téléversement APK réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `18024770800`, ZIP 26 822 393 octets ; SHA-256 ZIP `83d5ccf7c876c883049481aae28a84dbaf3391856e80212b7c96906bedf0ba81`.
- APK extraite : 54 266 498 octets ; SHA-256 `8f0058d376ec2b6f7f19caef3ce6d81d08203e6f7bfa6432f5e231064b6e471b`. Archive intégralement vérifiée ; paquet Android reconnu.
- Package preview `fr.senshin.ia.preview`; SHA-1 `9B:DD:9F:E5:4C:97:F8:5D:9C:E6:76:9D:B3:1D:38:14:2A:42:AA:4E`; SHA-256 `DF:05:2C:43:B4:1E:4E:30:C0:03:1B:58:16:68:75:FE:12:97:BA:E9:D9:7B:FB:0C:EC:2D:64:E8:E2:C8:51:78`.
- Spotify reste à autoriser avec le Client ID et l'URI `senshinia://spotify/callback`. Les secrets de release sont absents ; release signée de production ignorée.
- Reconnaissance vocale et sons inchangés.

---

## Senshinia 1.10.19 — intégration Spotify Premium et routage Waze (28 décembre 2026)

- Ajout de Spotify App Remote SDK officiel 0.8.0 au build CI ; démarrage direct d'une playlist par URI.
- Ajout du flux Spotify OAuth Authorization Code + PKCE, synchronisation de la bibliothèque personnelle `/v1/me/playlists`, scopes privés/collaboratifs, cache et jetons chiffrés via Android Keystore AES-GCM, et renouvellement du jeton.
- Ajout de recherche dans les playlists personnelles et lancement séparé, fuzzy matching / variantes phonétiques dont « Calme Jack and Ma/Me » pour « Calme jack hanma ». Ambiguïtés bloquées.
- Ajout des réglages Client ID/connexion/synchronisation dans Paramètres. Activation utilisateur encore requise : Client ID, Redirect URI `senshinia://spotify/callback`, package `fr.senshin.ia.preview` et fingerprint CI.
- Waze devient le GPS par défaut pour « GPS », « itinéraire », « navigue », « emmène-moi », « conduis-moi », « va à » etc. ; favoris Maison/Travail et alias Avenue 83 normalisés. Google Maps seulement si explicitement demandé.
- Version 1.10.19 / versionCode 87. Build CI à vérifier ; test POCO et première autorisation Spotify restent à faire.
- Reconnaissance vocale, mot de réveil et sons laissés intacts ; aucun son d'alerte de ronde modifié.
- Ne pas modifier `main`.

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

## 27 décembre 2026 — correction après CI 1.10.2

Le build initial a détecté deux références d'`EmergencySupport` vers `pauseAllActiveMedia`. La fonction est réintroduite avec une portée explicitement limitée aux urgences et tests physiques. Les hooks de pause automatique par voix restent supprimés.
## 27 décembre 2026 — lot 1.10.2 demandé par l'utilisateur

- Agenda : destination fixée à `casertalino83@gmail.com`, suppression du choix vocal multi-comptes et filtrage de la lecture de l'agenda sur ce compte.
- Pause : retrait des déclencheurs par VAD, `SpeechRecognizer.onBeginningOfSpeech` et fin de TTS ; la musique n'est plus suspendue automatiquement.
- Réveil : retrait du couplage aux routes Bluetooth et utilisation exclusive du micro du téléphone. Le RMS écran éteint reste une mesure de diagnostic, sans classifier la voix ni envoyer d'action média.
- Audio : nouvel onglet intégré pour lister, écouter, supprimer, démarrer et arrêter un enregistrement.
- Compilation CI et essais matériels à venir ; aucune validation physique revendiquée.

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

## 27 décembre 2026 — Senshinia 1.10.1 — correctifs code (tests matériels en attente)

Demande utilisateur : régler complètement les problèmes de calendrier, pause vocale, mot de réveil écran éteint et Dictaphone.

Modifications source :
- `MainActivity.kt` : la commande « enregistre » démarre SenshinRecorderService plutôt que d'ouvrir seulement l'application OEM. Ajout des commandes « liste mes agendas » et « utilise l'agenda [nom] ».
- `SenshinRecorderService.kt` : MediaRecorder configuré dans l'ordre valide, sauvegarde sous Musique/Senshinia, état persistant, notification Arrêter et finalisation contrôlée.
- `AndroidManifest.xml` : service microphone de l'enregistreur déclaré.
- `HeadsetButtonService.kt` : double appui écouteurs arrête et sauvegarde le service d'enregistrement.
- `WakeWordService.kt` : AudioRecord conservé aux transitions d'écran et lecture non bloquante ; VAD PCM ajusté.
- `SenshinBluetoothProfile.kt` : profil Bluetooth exact et unique accepté quand le sink A2DP n'est pas reporté par AudioManager ; pluralité d'outputs toujours bloquée.
- `SenshinDeviceActions.kt` : mémorisation du calendrier Google préféré et refus du choix arbitraire si plusieurs agendas principaux existent.
- Version 1.10.1 / versionCode 69. À compiler et à tester sur POCO X7 Pro ; aucun fonctionnement matériel déclaré.

---

## 27 décembre 2026 — échec utilisateur confirmé après le lot 1.10.0

L'utilisateur rapporte que l'agenda n'est toujours pas opérationnel ; une capture de l'agenda cible sera fournie. La pause automatique ne se déclenche toujours pas à la voix. Le mot de réveil fonctionne écran allumé mais pas écran éteint. Le Dictaphone s'ouvre sans démarrer la capture.

Le contrôle du code montre que :
- l'agenda cible un calendrier Google visible/modifiable/synchronisé ; la capture est requise pour identifier la vue/calendrier réellement attendu ;
- la pause dépend de la confirmation Bluetooth exacte (« écouteurs sport ») et d'une sortie unique ; le diagnostic de notification doit être récupéré ;
- la veille écran éteint utilise VoiceInteraction, un service microphone au premier plan, un verrou CPU partiel et la recréation d'AudioRecord ; il faut lire le RMS et les logs pour isoler l'arrêt ;
- le flux Dictaphone ouvre l'application OEM et dépend du clic d'accessibilité ; le service SenshinRecorderService n'est ni déclaré dans le manifeste ni utilisé.

Aucun de ces points n'est déclaré corrigé par la compilation. La capture agenda et les diagnostics matériels restent nécessaires. Aucun APK n'est produit dans cette étape.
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

## Senshinia 1.9.5 — alias Bluetooth Android (27 décembre 2026)

- Correspondance du périphérique autorisé renforcée pour utiliser l'alias local défini dans les paramètres Android, qui peut différer du nom d'usine annoncé par les écouteurs.
- La sortie audio active doit toujours correspondre à un seul périphérique appairé ayant l'alias configuré `écouteurs sport`. Une sortie ambiguë ou une seconde sortie Bluetooth entraîne un refus prudent.
- La comparaison s'appuie sur le nom d'affichage Android et le nom du périphérique appairé ; l'adresse matérielle brute n'est jamais conservée.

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

## Dictaphone Xiaomi — démarrage et arrêt vocal (27 décembre 2026)

- Objectif utilisateur : rester sur l'application Dictaphone du téléphone pour conserver sa transcription, démarrer directement la capture quand les contrôles d'accessibilité le permettent, et pouvoir dire « Senshin, arrête l'enregistrement ».
- `MainActivity.kt` : met brièvement la veille en pause pendant le message vocal, lance le Dictaphone, puis relance la veille 900 ms après l'ouverture si le mode réveil est activé.
- `WakeWordService.kt` : pendant une session Dictaphone, le mot Senshin et la commande d'arrêt sont traités localement. Un second énoncé de commande d'arrêt est accepté dans une fenêtre de 8 secondes après le mot de réveil. Aucun démarrage de conversation ne vient voler le premier plan.
- `SenshinMediaNotificationListener.kt` : repère l'action Arrêter/Stop dans la notification active des paquets Recorder Xiaomi/Android et envoie son PendingIntent.
- `EmergencyKeyAccessibilityService.kt` + XML : accès à l'arbre d'interface limité au service d'accessibilité déjà existant ; tentative bornée d'appui sur Record/Enregistrer au démarrage et possibilité de cliquer Stop si le Dictaphone est au premier plan. La tentative de démarrage s'interrompt si Stop est déjà visible.
- Confidentialité : les phrases entendues pendant l'enregistrement ne sont pas écrites dans les notifications persistantes du service Vosk.
- Limites : les labels/contrôles sont dépendants de la version de Dictaphone et de sa traduction. Le micro simultané Vosk/Dictaphone dépend de l'arbitrage de capture HyperOS. Aucun résultat matériel n'est anticipé.
- Version cible : 1.9.4 / versionCode 62. Compilation et tests POCO X7 Pro à effectuer.
- `main` non modifiée.

# Senshinia — journal détaillé des développements

## Durcissement de l'identification des écouteurs — 26 décembre 2026

- Objectif : réserver la pause vocale au casque Bluetooth explicitement enregistré, sans accepter un autre appareil portant le même nom.
- Fichiers modifiés : `app/src/main/java/fr/senshin/ia/SenshinBluetoothProfile.kt` et `app/src/main/AndroidManifest.xml`.
- La première approche examinée via `AudioDeviceInfo.address` a été abandonnée : AOSP précise que les adresses des ports audio peuvent être anonymisées par le native audioserver. Elles ne constituent donc pas une identité matérielle fiable pour cette fonction.
- Implémentation retenue : faire correspondre le nom de la sortie audio Bluetooth connectée avec la liste des appareils Bluetooth appairés, récupérer l'adresse depuis `BluetoothDevice`, la normaliser, puis conserver localement uniquement son empreinte SHA-256. L'adresse brute n'est ni stockée ni journalisée.
- Refus prudent : l'inscription échoue si plusieurs sorties Bluetooth sont connectées, si aucun appareil appairé unique ne correspond au nom, ou si la permission Bluetooth est absente. À l'usage, la pause échoue aussi si une seconde sortie Bluetooth est connectée ou si le nom correspond à plusieurs appareils appairés.
- Compatibilité : les profils précédemment enregistrés par nom sont migrés vers une empreinte uniquement lorsque l'appareil appairé correspondant est unique.
- Permissions : `BLUETOOTH_CONNECT` sur Android 12+ (déjà demandé dans le flux de configuration) ; `BLUETOOTH` limité à l'API 30 et antérieures.
- Aucun changement au comportement « pause sans reprise automatique ». Aucun contrôle des appels ajouté.
- Dernier commit source : `9d480d007ac6bd77e4916092dc572b90cfcb72d6`. Version inchangée : 1.9.1 / versionCode 59.
- Validation : GitHub Actions **#435** réussie sur l'état source actuel ; `assembleDebug` et upload de l'artefact réussis. Artefact preview `17935477298`, ZIP 26 540 227 octets, SHA-256 `ebb316f28f1fd313ff5524a730f110d2886779360b27a8573794ec7603b88e27`. Release signée ignorée faute de secrets privés. Essais matériels sur POCO X7 Pro encore nécessaires.


## Senshinia 1.9.1 — état technique livré (26 décembre 2026)

- Branche de travail : `android-native` uniquement. Ne jamais modifier `main`.
- Version : **1.9.1 / versionCode 59**.
- Dernier commit source compilé : `93d39b1b66adf3a71fe3ff6c3969bda0d983bdcd`.
- GitHub Actions #414 : succès ; APK preview créée et artefact envoyé. Release signée ignorée, car les secrets de signature privée ne sont pas configurés.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17934268659`; APK 53 987 134 octets, SHA-256 `55d3b12533620a56589d37211e30461e0223db8462ec4e42560f0ac0c3e98274`.
- Micro principal : `createBestSpeechRecognizer` choisit Google Speech Recognition si installé, puis le moteur reconnu par Android en solution de repli. Paramètres fr-FR, tolérance de fin de phrase augmentée, biais lexical pour Senshin, agenda, Waze, Spotify et dictaphone, résultat N-best sélectionné par confiance/priorité.
- Mot de réveil Vosk : phrase directe si « Senshin » est dans les deux premiers tokens ; seuil partiel réduit à 450 ms ; lancement direct de MainActivity si le service d'assistant Android ne devient pas prêt. À tester sur appareil, écran verrouillé et écran éteint.
- Agenda : prise en charge de plusieurs offsets séparés par « et », virgule ou espace. Google Calendar reçoit autant d'alertes natives qu'il en autorise ; les alertes excédentaires sont des alarmes locales Senshinia, avec restauration après démarrage et après changement d'autorisation exact-alarm. Les alarmes locales nécessitent les notifications activées ; sans accès aux alarmes exactes, Android peut retarder la notification.
- Dictaphone : action officielle `MediaStore.Audio.Media.RECORD_SOUND_ACTION` ouvre l'enregistreur audio Android et récupère le résultat d'activité. Elle ne garantit pas l'auto-démarrage sur chaque ROM OEM ; il faut vérifier le compteur de capture, appuyer sur Enregistrer si nécessaire, puis contrôler le fichier retourné.
- Waze : lien officiel HTTPS vers `waze.com/ul`, avec requête de destination et `navigate=yes`, app Waze ciblée si installée ; repli sur `waze://` puis navigateur.
- Spotify : tentative Android de recherche/lecture par nom et repli vers la recherche Spotify. **L'auto-lecture n'est pas garantie.** Pour jouer vraiment une playlist identifiée par nom, il manque le Client ID Spotify, un redirect URI enregistré et l'autorisation App Remote de l'utilisateur. Documentation officielle : https://developer.spotify.com/business/documentation/android/tutorials/getting-started
- Annonce des appels : plus aucun rôle CALL_SCREENING ni service d'annonce enregistré. L'utilisateur gère l'identification des appels dans les paramètres de l'application Téléphone.
- Tests matériels : non effectués. La CI valide la compilation, pas le comportement du micro, le réveil Vosk, le son du dictaphone, les notifications, l'itinéraire Waze ou la lecture Spotify.
- `main` reste inchangée : `f3597ed4daebb8866c05679fe4790ec7d1055314`.


## Senshinia 1.9.0 — journal du lot (26 décembre 2026)

- Branche `android-native` uniquement ; ne jamais modifier `main`.
- Version de développement : **1.9.0 / versionCode 58**.
- Dernier commit source : `df86ccee472285dc9bb1a1a91d9b841bdef5db94`.
- Code ajouté/modifié : `SenshinBluetoothProfile.kt`, `SenshinRecorderService.kt`, `SenshinCallScreeningService.kt`, `SenshinCallAnnouncementService.kt`, `MainActivity.kt`, `SenshinDeviceActions.kt`, `WakeWordService.kt`, `SenshinVoiceInteractionService.kt`, `AndroidManifest.xml`, `app/build.gradle.kts`.
- Réveil : nouveau repli de lancement direct de MainActivity après délai du service d'assistant. Le réveil complet n'est pas encore confirmé sur POCO.
- Agenda : demande « mets-moi un rappel » intégrée au dialogue vocal ; pose des questions sur jour, heure et préavis ; parse minutes/heures/jours/semaines et plusieurs préavis ; cible uniquement les calendriers de comptes Google. Les calendriers locaux ne sont plus un repli silencieux.
- Enregistrement : `SenshinRecorderService` enregistre réellement en M4A, stockage local `Musique/Senshinia`, notification persistante Stop. MainActivity suspend la veille microphone pendant l'enregistrement. Le déclenchement depuis la commande vocale doit être testé avec écran verrouillé et restrictions Android 14+/HyperOS.
- Écouteurs : profil explicitement enregistré (nom du périphérique) après connexion d'un seul appareil Bluetooth audio. La pause vocale utilise les transcriptions partielles Vosk locales comme détection approximative ; aucune reprise automatique. Risque de faux positifs avec musique chantée à vérifier. Pas d'action si un appel détient le mode audio de communication.
- Appels : `ROLE_CALL_SCREENING` annonce le nom via un service de lecture audio séparé et court ; la réponse est laissée au bouton des écouteurs natifs. Senshinia ne rejette, ne décroche ni ne raccroche aucun appel. La voiture conserve l'interface native du téléphone si le système voiture sait afficher l'identifiant.
- Autorisations à vérifier : RECORD_AUDIO, POST_NOTIFICATIONS, BLUETOOTH_CONNECT (API 31+), READ_CONTACTS, READ_CALENDAR, WRITE_CALENDAR, rôle ROLE_CALL_SCREENING. La permission Appareils à proximité doit être acceptée pour enregistrer les écouteurs.
- **CI #405 :** succès ; l'APK preview 1.9.0 est compilée, extraite et vérifiée. Aucune validation matérielle annoncée.
- **Tests POCO X7 Pro obligatoires :** réveil écran éteint ; dialogue agenda avec jour/heure manquants et offsets ; fichier M4A lisible et arrêt par notification ; voix autour pendant musique (y compris musique avec paroles) ; écouteurs autorisés vs voiture/enceinte ; appel d'un contact annoncé dans l'écouteur et appel répondu via son bouton. Aucune validation matérielle n'est revendiquée.
- Waze/Spotify sont reportés au lot suivant : la mise à jour actuelle ne prétend pas résoudre leurs itinéraires/playlist.



## Règle de développement progressif — décision utilisateur du 26 décembre 2026

- Chaque nouvelle idée, demande ou anomalie Senshinia doit être inscrite immédiatement dans le dépôt, sur `android-native`, afin qu'une nouvelle conversation puisse reprendre sans dépendre de l'ancien historique.
- Si la demande est suffisamment précise et techniquement définie, modifier directement le **code source de l'application** dans la même session, puis documenter les fichiers et le comportement concernés. Ne pas s'arrêter à une simple note de backlog lorsque l'implémentation est claire.
- Si une information manque, si plusieurs comportements sont possibles ou si la faisabilité dépend d'un appareil/API non vérifié, inscrire la décision et le diagnostic à faire dans le backlog au lieu d'écrire un comportement arbitraire. Dès que la solution est décidée, reprendre le code source.
- Les modifications source peuvent être commitées progressivement sur `android-native`, sans produire une APK à chaque étape. Garder les modifications cohérentes et compilables autant que possible.
- **La compilation, la CI et la génération d'APK sont regroupées** en un lot cohérent. Incrémenter la version et produire une APK preview lorsque le lot est prêt et que l'utilisateur demande de lancer la livraison. Ne jamais toucher à `main`.
- À chaque reprise, lire ce backlog, cette fiche de continuité et le HEAD courant de `android-native`, puis continuer les changements source non livrés. Ne jamais présenter une idée documentée comme une fonction déjà codée.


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


## Version 1.8.7 — retrait de l'interface Téléphone Senshinia (22 décembre 2026)

### Demande utilisateur
- Retirer les fonctions d'application Téléphone intégrées à Senshinia ; revenir entièrement à l'application Téléphone native préinstallée.
- Conserver Senshinia comme Assistant Android, les commandes vocales d'appel, les contacts, le mode urgence, les SMS/GPS, les déclencheurs physiques et le mot de réveil.

### Modifications code
- MainActivity.kt : suppression de l'onglet Téléphone, de la carte Téléphone, des boutons d'appel rapides 17/112/18/15 et des références à SenshinDialerActivity. « Ouvre le téléphone » lance désormais ACTION_DIAL Android.
- MainActivity.kt : les commandes vocales vers un contact conservent la confirmation oui/non. Les numéros d'urgence annoncent explicitement l'exigence de validation finale dans le composeur Android.
- PhoneCallSupport.kt : suppression complète de SenshinDialerActivity, SenshinCallActivity, SenshinInCallService, des contrôles haut-parleur/mute/Bluetooth, des notifications d'appel Senshinia et des annonces TTS. Le fichier ne conserve qu'un petit helper TelecomManager pour les appels ordinaires.
- EmergencySupport.kt : suppression de l'ancienne file d'annonces TTS et de ses préférences obsolètes. Les appels d'urgence continuent d'ouvrir le composeur Android ; contacts, SMS, position GPS, 114, test one-shot et Accessibilité conservés.
- AndroidManifest.xml : reste sans composant Dialer/InCall Senshinia (retrait fait en 1.8.6).
- app/build.gradle.kts : versionCode 55, versionName 1.8.7.

### Limite Android et tests
- TelecomManager.placeCall autorise les appels d'urgence directs lorsque l'appelant est le composeur sélectionné par l'utilisateur ou le composeur système préinstallé. Senshinia n'est plus composeur par défaut ; les numéros 17/112/15/18 sont donc remis au composeur Android, qui exige une validation à l'écran. L'affirmation vocale « oui » valide la demande dans Senshinia mais ne remplace pas l'étape système.
- Les appels ordinaires vers les contacts restent déclenchés par la voix après confirmation ; Android gère l'écran et l'audio.
- CI 1.8.7 et essais POCO X7 Pro à venir. Aucun test matériel revendiqué.

## Téléphone natif et appels d'urgence — chantier 1.8.6 (22 décembre 2026)

- Senshinia reste l'assistant Android ; elle ne demande plus le rôle Téléphone par défaut.
- L'application Téléphone préinstallée doit être sélectionnée dans Paramètres Android > Applications par défaut > Application téléphone.
- Les appels ordinaires à un contact restent lancés par TelecomManager.placeCall avec CALL_PHONE ; Android affiche l'appel avec l'application Téléphone choisie. Aucun haut-parleur n'est forcé.
- Pour 17/112/15/18 et les autres numéros d'urgence, Senshinia ouvre le composeur Android prérempli. L'utilisateur doit toucher Appeler. Une application tierce qui n'est pas le composeur par défaut ne doit pas prétendre avoir effectué directement un appel d'urgence.
- Si Android bloque l'ouverture du composeur depuis l'arrière-plan, Senshinia affiche une notification permettant de l'ouvrir ; si les notifications sont refusées, l'utilisateur doit ouvrir manuellement le Téléphone.
- Les annonces TTS automatiques pendant les appels sont retirées. La route audio appartient au téléphone natif ; Senshinia ne force ni haut-parleur ni Bluetooth.
- Les SMS/GPS Senshinia vers les proches et le 114 restent séparés de la localisation automatique des secours Android.
- ELS/AML peut transmettre la position pendant un vrai appel d'urgence si le téléphone, le réseau et le numéro sont compatibles. Ne jamais promettre une localisation garantie dans tous les cas.
- À tester sur POCO X7 Pro : appel personnel depuis écran verrouillé, appel personnel avec casque, ouverture du composeur 17 depuis l'assistant, repli notification depuis le raccourci Volume +. Aucun numéro d'urgence ne doit être utilisé pour les essais.

Dernière mise à jour : 22 décembre 2026.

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


## Version 1.8.5 — préavis 30 min max, contacts persistants, test Mamie et diagnostic annonce TTS (22 décembre 2026)

### Demande utilisateur et diagnostic
- Préavis de ronde : conserver la cadence demandée (ex. toutes les 45 min) et déclencher l'alerte 5 min avant ; limite finale demandée : 30 min maximum. Une ronde ponctuelle dans X minutes reste séparée du planning récurrent.
- Test physique pour la grand-mère : la sélection vocale a été difficile ; besoin d'un bouton direct et confirmable vers le numéro personnel déjà enregistré.
- Appels entrants : l'utilisateur a observé un retour au composeur Android malgré la sélection précédente. Il faut vérifier le rôle Téléphone après chaque mise à jour de la variante preview, et offrir de le redemander.
- Annonce TTS : retour réel précédent, la personne qui utilise le téléphone entendait la voix dans l'écouteur alors que le correspondant distant ne l'entendait pas. Distinguer strictement lecture locale et réception distante.
- Fermetures Senshinia et ChatGPT : le rapport local Senshinia ne peut pas lire les erreurs de l'application ChatGPT.

### Modifications code
- MainActivity.kt : ROUND_ADVANCE_OPTIONS limité à 0/5/10/15/20/25/30 ; MAX_ROUND_ADVANCE_MINUTES=30. Le préavis reste strictement inférieur à l'intervalle, et le timestamp cible de ronde reste inchangé. Les anciennes valeurs stockées 45/60 sont normalisées au redémarrage vers le preset valide le plus haut.
- MainActivity.kt : suppression du LaunchedEffect(Unit) qui effaçait contacts_gcm, personal_contacts_gcm et les anciennes préférences de confiance à chaque lancement. Les contacts chiffrés ne sont plus purgés au démarrage.
- MainActivity.kt : exceptions de démarrage du service écouteurs et restauration du rappel ponctuel interceptées/loguées ; restauration du planning protégée avec message d'état en cas d'erreur.
- MainActivity.kt : openChatGpt essaie d'abord le package natif, puis ouvre https://chatgpt.com si le package ne peut pas être lancé. Il ne peut pas réparer un crash asynchrone ou lire les journaux du processus ChatGPT.
- EmergencySupport.kt : bouton direct « Préparer un test physique vers Mamie », dialogue de confirmation, appel à armOneShotPhysicalTest uniquement vers grandmotherPhone configuré. Le geste reste Volume + cinq secondes, une seule fois ; l'envoi appelle uniquement le numéro personnel indiqué et envoie un SMS marqué TEST. Nécessite ROLE_DIALER ; bouton de redemande du rôle ajouté si absent.
- EmergencySupport.kt : libellés du test TTS corrigés : lecture locale haut-parleur, confirmation distante demandée. Pas de promesse que le correspondant reçoit la voix.
- PhoneCallSupport.kt : statuts TTS distinguent lecture locale sur haut-parleur et réception par le correspondant ; micro reste ouvert.
- app/build.gradle.kts : versionCode 53, versionName 1.8.5.

### Vérifications et limites
- Commit code : `664df40bcc02dc6adaa9501bba13d823e2981276` ; CI #50990204544 réussie.
- APK preview : 54 003 734 octets ; SHA-256 `06eb1aecbf6aa59cf0ec0244d37924757be9d59879034dcbfdfdfcd71ffe5202` ; ZIP artifact `17518536233`, SHA-256 `aef9a6dfce3b240b11b00ac6761a23e956f6596af84aa759f4d67f515540b513`.
- Validation archive : `unzip -t` sans erreur ; manifeste Android présent ; classes de service assistant, appel, urgence, rondes, rappel ponctuel et notifications présentes dans les DEX.
- APK 1.8.5 vérifiée après succès CI, extraction, contrôle de l'archive, présence du manifeste et inspection des classes DEX.
- Le rôle ROLE_DIALER est géré par Android ; re-vérifier Paramètres > Applications par défaut > Téléphone après installation preview. La présence de l'écran Téléphone dans Senshinia ne suffit pas à prouver que le rôle est accordé.
- InCallService expose le routage audio vers speaker/Bluetooth/earpiece et l'état mute. Il ne donne pas aux applications ordinaires une API d'injection de voix numérique directe dans l'uplink cellulaire. La TTS est lue localement sur le haut-parleur ; l'audibilité distante dépend de la captation acoustique par le micro et de la suppression d'écho. Test personnel obligatoire. En urgence réelle, parler directement au correspondant.
- Un test physique ne doit être armé que vers un numéro personnel correct, jamais 15/17/18/112/114. Sans test armé, Volume + cinq secondes lance le vrai scénario d'urgence. Le geste n'est pas testé par CI.
- Le rapport crash Senshinia couvre les exceptions JVM non interceptées de Senshinia seulement. Il ne capture pas ChatGPT, ANR ni crash natifs.
- Tests matériels POCO X7 Pro encore requis : rôle Téléphone, appel entrant, test Mamie, annonce entendue par le correspondant, rappel 45 min / préavis 5 min, rappel ponctuel, démarrage/contacts conservés.


## Version 1.8.4 — rondes, appels entrants, annonce sur haut-parleur et stabilité (22 décembre 2026)

### Demande utilisateur
- Préavis individuel réglable pour chaque ronde sans décaler l'intervalle (exemple : ronde toutes les 45 min, alerte cinq minutes avant).
- Rappel de ronde unique, par exemple « fais une ronde dans deux minutes », distinct d'un planning répétitif.
- Résoudre les appels entrants qui reviennent à l'application Téléphone Android plutôt qu'à Senshinia.
- Le contact distant n'entend pas l'annonce TTS d'un appel de test ; l'annonce est audible uniquement dans l'écouteur local.
- Les fermetures de Senshinia doivent laisser un rapport exploitable ; distinguer les plantages de ChatGPT, application tierce.

### Modifications code
- MainActivity.kt : choix d'avance 0/5/10/15/20/25/30/45/60 ; préavis inférieur à l'intervalle et ≤60. Le temps cible de ronde reste inchangé. Le réglage reprogramme l'alarme suivante si le planning est actif. Une modification vocale de l'intervalle renormalise l'avance sur le preset autorisé le plus élevé inférieur à la nouvelle fréquence.
- MainActivity.kt : « fais une ronde dans X minutes » crée un unique OneShotReminderReceiver et ne remplace pas le planning répétitif.
- EmergencySupport.kt : ajout de grandmotherName/grandmotherPhone dans le stockage chiffré local ; test vocal peut choisir Mamie/Mémé/Grand-mère. Armement du test physique et appel test vocal refusés si Senshinia ne détient pas ROLE_DIALER.
- PhoneCallSupport.kt : canal d'appel entrant HIGH, notification CallStyle et setFullScreenIntent ; retrait du lancement Activity arbitraire depuis onCallAdded en arrière-plan ; ouverture de l'écran d'appel via onBringToForeground.
- PhoneCallSupport.kt : pour l'annonce de test, demande un endpoint haut-parleur. API34+ : requestCallEndpointChange et attente de onCallEndpointChanged ; API antérieure : setAudioRoute(SPEAKER) et attente de onCallAudioStateChanged. Timeout 4 secondes, aucun message TTS lu si Android ne confirme pas le haut-parleur.
- SenshinCrashDiagnostics.kt : nouveau SenshiniaApplication enregistre localement le dernier plantage JVM non intercepté, expurge les numéros français reconnaissables, délègue au gestionnaire Android normal ; SenshinCrashDiagnosticsCard permet le partage manuel. Ne capte pas les crashs d'autres apps, ANR ou crash natifs.
- AndroidManifest.xml : USE_FULL_SCREEN_INTENT et application class SenshiniaApplication.
- app/build.gradle.kts : versionCode 52, versionName 1.8.4.

### Vérification build et APK
- Deux premières tentatives CI ont échoué sur des références de formatage de date puis BuildConfig dans le nouvel utilitaire crash ; corrigées avant le build réussi.
- Build final CI #50986397056, commit de code fd949ee0b3e99e8e16f6198193733b4a51cfbb57, succès.
- APK preview : 53 987 350 octets ; SHA-256 e227935ac8c5fc216d766d39517c84629b0e0821fa4e78672f189e3c831e4ff3.
- Artefact ZIP 17516777148, 26 556 894 octets ; SHA-256 ba8119054c1a87f3aaf26361711363afdf1db8cf618ac8a70a60bcbb7147e046.
- unzip -t valide ; manifeste Android présent ; DEX contient SenshinCallActivity, SenshinInCallService, SenshinCrashDiagnosticsCard, SenshiniaApplication, CallEndpoint, RoundAlarmReceiver et OneShotReminderReceiver.
- Release signée ignorée faute de secrets privés de production.

### Limites et essais obligatoires
- Android retire ou bascule ROLE_DIALER s'il estime que l'app ne remplit plus ses exigences. Après l'installation de la variante .preview, vérifier Paramètres Android > Applications par défaut > Téléphone : choisir explicitement Senshinia preview. Le rôle n'est pas validé par le seul libellé de l'écran d'app.
- Appel entrant de Mamie à tester sur POCO X7 Pro ; vérifier UI Senshinia et bouton répondre/refuser. Le plein écran dépend aussi de USE_FULL_SCREEN_INTENT, des réglages et de la version Android/HyperOS.
- L'annonce TTS sur haut-parleur n'est pas une injection numérique dans l'uplink. Les APIs Android VOICE_CALL / VOICE_UPLINK exigent CAPTURE_AUDIO_OUTPUT, permission réservée aux composants système. L'audio TTS sur le haut-parleur peut être capté par le micro acoustiquement, mais suppression d'écho/constructeur peuvent l'empêcher. Le destinataire doit confirmer ce qu'il entend.
- Test physique uniquement en armant un numéro personnel hors numéros d'urgence ; le maintien Volume + sans test armé déclenche la vraie urgence.
- Vérifier le planning 45 min / préavis 5 min, la sélection 30 min maxi si intervalle 45, et un rappel ponctuel dans 2 min.
- Vérifier Média bas / Notifications haut pour les alertes Senshinia.
- En cas de fermeture Senshinia, partager le rapport depuis Paramètres > Stabilité. Pour un plantage ChatGPT, recueillir séparément le rapport de l'application ChatGPT ou un log Android ; Senshinia ne peut pas inspecter son processus.


## Version 1.8.3 — déclaration complète de l'assistant Android et son Notifications (22 décembre 2026)

### Demande et diagnostic
- Retour matériel : le mot « Senshin » était reconnu, mais Android refusait l'ouverture de la conversation en indiquant que Senshinia n'était pas l'assistant Android actif, alors que la capture des réglages affichait Senshinia comme assistant numérique.
- Cause repérée dans \`res/xml/voice_interaction_service.xml\` : l'attribut obligatoire \`android:recognitionService\` était absent. La documentation AOSP précise qu'il doit être renseigné et que son absence peut amener le système à réinitialiser l'assistant courant.
- Demande audio : les notifications Senshinia audibles doivent utiliser le curseur Android « Notifications » (icône cloche), pas le volume des médias.

### Modifications
- \`voice_interaction_service.xml\` : déclaration de \`fr.senshin.ia.SenshinRecognitionService\`.
- \`SenshinRecognitionService.kt\` : nouveau \`RecognitionService\` relais vers le moteur de reconnaissance vocal externe configuré ; il exclut son propre composant pour empêcher une boucle. Le service est déclaré avec \`BIND_SPEECH_RECOGNITION\` et \`@xml/senshin_recognition_service\`.
- \`SenshinVoiceInteractionService.kt\` : publication de l'instance dès \`onCreate\`, état prêt uniquement après \`onReady\`, et attente/réessai jusqu'à huit secondes lors du rattachement du service Assistant Android.
- \`WakeWordService.kt\` : le réveil passe le contexte au service Assistant et n'annonce plus immédiatement « Senshinia n'est pas l'assistant » quand Android n'a pas encore rappelé \`onReady\`.
- \`SenshinNotificationAudio.kt\` : création de canaux audio avec \`RingtoneManager.TYPE_NOTIFICATION\` et \`AudioAttributes.USAGE_NOTIFICATION\`.
- \`MainActivity.kt\` : nouveaux canaux \`senshin_one_shot_v2\` pour les rappels ponctuels ; le canal de ronde existant utilise déjà \`USAGE_NOTIFICATION\`.
- \`HeadsetButtonService.kt\` : sépare le canal persistant silencieux du canal d'alerte ponctuelle sonore ; celui-ci suit le curseur Notifications.
- \`EmergencySupport.kt\` : le canal d'urgence utilisait déjà \`USAGE_NOTIFICATION\`. Les notifications persistantes du réveil et des appels restent silencieuses pour ne pas générer de bips lors des mises à jour d'état.
- \`app/build.gradle.kts\` : version 1.8.3 / versionCode 51.
- README, PROJECT_STATUS, SENSHINIA_START_HERE, CONTINUITY et ROADMAP mis à jour.

### Vérifications et limites
- CI 1.8.3 : run `50976233735` réussi ; commit de code `c13d6ace0e4bf8f764129c5b923bd0f4f4f5088d`. APK extraite et vérifiée : 53 970 914 octets ; SHA-256 `4f98a104761dfb00e61c06d2fad71136231e67d94af77748d5a25f453fcad2e9`. Archive ZIP `17512584221`, SHA-256 `9e012aaeca388c4921fddfa9c39da143ab2beea64e06ac16de21621efc203378`.
- Essai matériel POCO X7 Pro obligatoire : installer l'APK, prononcer « Senshin », vérifier l'ouverture de \`MainActivity\`, puis \`SpeechRecognizer.onReadyForSpeech\` et la notification « Conversation Senshin ouverte ».
- Vérifier le son d'un rappel ponctuel et d'une alerte ronde avec le curseur « Notifications » élevé et le curseur Média abaissé ; les réglages Android/HyperOS, le mode silencieux et les canaux restent prioritaires.
- Validation locale de l'archive : `unzip -t` sans erreur ; manifeste Android présent ; classes `SenshinRecognitionService` et `SenshinNotificationAudio` présentes dans les DEX. Essais matériels POCO X7 Pro toujours obligatoires ; aucun test matériel n'est revendiqué.

## Version 1.6.1 — fiabilisation des appels en arrière-plan

### Demande et diagnostic
- Garder un accès immédiat à l'appel quand l'utilisateur quitte l'écran Senshinia.
- Rendre l'état du correspondant et la durée visibles dans la notification, avec les commandes principales.
- Le comportement 1.6.0 publiait une notification persistante, mais ne la republiait pas explicitement après suppression et ne proposait pas de route Bluetooth dédiée dans l'écran d'appel.

### Modifications
- `PhoneCallSupport.kt` : ajout d'une action de restauration via `deleteIntent`, visibilité publique de la notification (selon les réglages de confidentialité du système), et republier la notification quand l'action de suppression est reçue.
- `PhoneCallSupport.kt` : notification liée à un service de premier plan de type `phoneCall` uniquement lorsque l'application détient réellement le rôle Téléphone par défaut ; sinon, retour à une notification standard.
- `PhoneCallSupport.kt` : détection de la route Bluetooth, état réactif et bouton Bluetooth dans l'écran d'appel ; conservation des boutons muet, haut-parleur, pause, clavier et raccrochage.
- `AndroidManifest.xml` : déclaration de la permission `FOREGROUND_SERVICE_PHONE_CALL` et du type de service correspondant.
- `app/build.gradle.kts` : version 1.6.1 / versionCode 37.
- `README.md`, `PROJECT_STATUS.md`, `.senshinia/CONTINUITY.md` : mise à jour des instructions et des limites.

### Vérifications et limites
- La notification peut nécessiter l'autorisation Android des notifications.
- Le service de premier plan de type téléphone n'est utilisé que si Senshinia est réellement sélectionnée comme application Téléphone par défaut ; Android réserve ce type au rôle Téléphone ou à `MANAGE_OWN_CALLS`.
- La compilation CI et la présence de l'APK restent à vérifier après ce commit.
- Essais réels encore nécessaires sur le POCO / HyperOS : appel actif, retour à l'écran d'accueil, notification, commandes, Bluetooth, refus/suppression et réapparition.

## Version 1.7.0 — interface, rondes manuelles et sécurité des commandes casque

- Nouvel onglet « Rondes » : état actif/arrêté, heures, intervalle, prochaine alerte, configuration manuelle et activation/arrêt sans commande vocale.
- Par défaut sur une nouvelle installation : 08:00–20:00, toutes les 60 minutes. Les anciennes configurations sont conservées ; les rappels s'arrêtent à l'heure de fin et ne redémarrent pas seuls le lendemain.
- Accueil : fond de commande circulaire plus travaillé sans changer l'œil, réponses/états longs défilants et non tronqués.
- Téléphone : écran d'appel défilant et réorganisé, durée mise en valeur, commandes conservées.
- Écouteurs : maintien long du bouton média/play/pause n'entraîne plus le mode urgence, certains modèles s'éteignant sur ce geste. Le simple appui garde la commande média et le double appui ouvre Senshin. Volume + du téléphone reste le geste d'urgence physique.
- Test vocal : annonce automatique à sens unique ; aucune réponse vocale pendant l'appel n'est reconnue. Un appel vers sa propre messagerie ne valide pas l'audibilité de l'annonce.
- Version 1.7.0 / versionCode 38. CI et tests sur POCO X7 Pro/HyperOS encore requis.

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


## Version 1.5.2 — coupure manuelle complète du microphone (20 décembre 2026)

### Demande / motivation
- L'utilisateur constatait que le micro semblait rester activé après une session. Un bouton OFF devait arrêter non seulement la conversation SpeechRecognizer, mais aussi le mode réveil local Vosk, et l'état OFF devait rester vrai après réouverture.
- Conserver la préférence d'activation du réveil (« Écoute locale ») sans laisser cette préférence annuler l'ordre manuel d'arrêt.

### Diagnostic avant correction
- En 1.5.1, stopVoiceSession() annulait SpeechRecognizer mais relançait Vosk si wakeWordEnabled était vrai. Cela fermait la conversation tout en conservant une écoute micro de veille ; le libellé « Micro désactivé » n'était donc pas exact lorsque Vosk était actif.
- SenshinVoiceInteractionService.onReady() lançait Vosk en fonction de wake_word_enabled uniquement et aurait pu ignorer un arrêt manuel mémorisé.

### Modifications exactes
1. app/src/main/java/fr/senshin/ia/MainActivity.kt
   - Ajout de la constante KEY_MICROPHONE_MUTED = "microphone_manually_muted".
   - Ajout de l'état Compose microphoneManuallyDisabled initialisé depuis SharedPreferences.
   - LaunchedEffect(resumeCounter) relit l'état persistant. Si le verrou OFF est vrai, il appelle stopService(WakeWordService) et ne démarre pas Vosk malgré la préférence de réveil.
   - startListening() efface et sauvegarde le verrou OFF avant la capture ; l'œil et le lancement écouteurs constituent donc un geste de réactivation clair.
   - stopVoiceSession() passe le verrou à vrai, le sauvegarde, marque la session inactive, annule les callbacks SpeechRecognizer et arrête entièrement WakeWordService. Il ne relance plus Vosk après l'arrêt manuel.
   - Les reprises Vosk après TTS, silence, erreurs de reconnaissance et échecs de capture sont conditionnées par !microphoneManuallyDisabled.
   - Le refus de permission RECORD_AUDIO conserve le verrou OFF et arrête le service de veille.
   - L'activation explicite de la fonction « Écoute locale » efface le verrou OFF, puisque l'utilisateur vient de redemander l'écoute.
   - Le texte sous l'œil varie selon l'état : conversation active, micro désactivé manuellement, ou prêt à démarrer.
2. app/src/main/java/fr/senshin/ia/SenshinVoiceInteractionService.kt
   - onReady() lit aussi microphone_manually_muted. Si l'arrêt manuel est enregistré, aucun service Vosk n'est lancé ; un éventuel service déjà présent est arrêté.
3. app/build.gradle.kts
   - versionName = "1.5.2", versionCode = 28.
4. Fichiers projet à mettre à jour dans ce commit documentaire
   - README.md, PROJECT_STATUS.md, .senshinia/CONTINUITY.md, .senshinia/ROADMAP.md, ce CHANGE_LOG.md : inscrire l'ensemble des décisions, fichiers, limites, commit et validation CI.

### Choix / comportement attendu
- Les sessions qui se terminent naturellement peuvent reprendre le mot de réveil Vosk, si l'utilisateur a activé cette préférence et n'a pas demandé un arrêt manuel.
- L'arrêt manuel global est prioritaire et persiste après fermeture/réouverture, y compris si le rôle Assistant Android réinitialise son service.
- Un nouveau geste explicite (œil ou écouteur) réactive le microphone de commande et retire le verrou manuel. Il ne faut pas confondre l'arrêt manuel avec la désactivation permanente de la préférence du mot de réveil.
- Pas de nouvelle permission, API distante ou collecte réseau ajoutée.

### Commit et validation
- Commit source : 8bace9fc14363cf24c843b492abb63fed29c2868.
- GitHub Actions run 50606752156 : succès ; tâche Build preview APK = BUILD SUCCESSFUL in 55s ; Upload artifact réussi.
- Artefact senshin-ia-preview-debug-apk, ID 17357873694, archive ZIP 26 440 111 octets.
- APK Senshinia-1.5.2-preview.apk, 53 879 763 octets ; paquet Android identifié par file, contrôles unzip -t du ZIP et de l'APK réussis.
- SHA-256 APK : ba5a6f0ef6aabff399672f1694d5752a5ab5b9efeb85a7a9844c82216334eeca.
- Build debug preview, package fr.senshin.ia.preview, signé par clé de test stable. Release de production signée ignorée, car les secrets privés ne sont pas configurés.
- Les avertissements Kotlin sur les propriétés PhoneCallSupport.kt dépréciées existaient dans les fichiers d'appel et n'ont pas bloqué la compilation.

### Tests physiques restant à faire
- Sur POCO X7 Pro : activer Écoute locale, démarrer puis arrêter depuis l'œil ; vérifier que Vosk se ferme également et qu'aucune notification/service micro ne persiste.
- Forcer la fermeture/réouverture de l'app et vérifier que l'état OFF est respecté.
- Réactiver par l'œil et par double appui écouteurs, puis tester le mode écran verrouillé.
- Refaire test d'appui simple et double appui avec Spotify ouvert ; vérifier qu'un second appui ferme aussi une session active.
- Tester confirmation d'appel en attente puis fermeture manuelle ; aucun appel ne doit partir.
- Aucun essai physique n'a été effectué par GitHub Actions ou l'environnement de développement.

### Tâches différées inchangées
- Spotify : lancer une chanson précise par son titre/artiste/playlist reste à implémenter.
- GPS : Google Maps reçoit la destination et réalise le calcul de route.
- Agenda : les événements sont préremplis dans l'application Agenda, et doivent être sauvegardés par l'utilisateur.
- Main courante : les notes vocales simples existent, mais le formulaire structuré de compte rendu de service demeure à développer.


## Directive permanente — amélioration continue de Senshinia (20 décembre 2026)
- Le projet doit continuer à évoluer dans son ensemble, au-delà de la seule voix : IA, mains libres/Bluetooth, téléphone et urgences, rondes, main courante et rapports, notes/tâches/rappels/agenda, musique, GPS, contacts, interface, accessibilité, confidentialité, stabilité, performances et maintenance.
- À chaque reprise, consulter `.senshinia/CONTINUITY.md`, `.senshinia/ROADMAP.md`, ce fichier et `.senshinia/CHANGE_LOG.md`, puis vérifier le dernier état de `android-native` avant d'intervenir.
- Maintenir un backlog priorisé, repérer les fonctions incomplètes et les tests manquants, proposer les prochaines améliorations utiles et préserver les fonctions déjà fiables.
- Distinguer strictement code présent, compilation CI, tests automatisés et tests physiques POCO/HyperOS. Ne jamais présenter une fonction proposée comme déjà disponible.
- Préserver confidentialité, traitement local et absence de coûts récurrents ; demander accord avant API payante/distante, nouvelle permission sensible ou changement majeur.
- Cette mise à jour est documentaire : aucune modification du code applicatif, aucune nouvelle version APK et aucun test matériel ne sont revendiqués.
- Documents de continuité et feuille de route mis à jour sur `android-native`.


## Version 1.5.3 — programmation des rondes à la voix et routage des commandes casque

### Demande utilisateur
- Retirer la page/onglet Rondes du bas de l'application car elle prend trop de place ; conserver Notes.
- Pouvoir dire un intervalle (45 minutes, une heure, etc.), une heure de début et une heure de fin, avec prise en charge des missions nocturnes (ex. 20 h → 8 h).
- Recevoir une notification sonore en quatre bips au moment de la ronde, avec option d'alerte anticipée de 5 ou 10 minutes.
- Corriger le geste des écouteurs qui ouvrait les paramètres au lieu de Senshinia. Capture de réglages fournie : Senshinia était déjà sélectionnée comme assistant numérique.

### Modifications de code
- `MainActivity.kt` :
  - Retrait de `SenshinTab.ROUNDS`, de son entrée de navigation et de la fonction `RoundsPage`. L'écran Notes est conservé.
  - Ajout d'une configuration de plage : intervalle en minutes, heure de départ, heure de fin. Le calcul du prochain passage gère les périodes qui traversent minuit et les intervalles ancrés à l'heure de début.
  - Le planning se répète chaque jour jusqu'à la commande vocale d'arrêt (« arrête les rondes », « arrête les rappels » ou équivalent).
  - Par défaut, notification à l'heure de la ronde. Nouvelle préférence `KEY_ADVANCE_EXPLICIT` pour ne retenir une avance que lorsqu'elle est demandée ; commandes de 5/10 minutes avant et retour à zéro via « préviens-moi à l'heure pour les rondes ».
  - Utilisation de `AlarmManager.setExactAndAllowWhileIdle` quand l'accès exact est accordé ; sinon repli `setAndAllowWhileIdle` et ouverture de l'écran d'accès spécial Android après information vocale. Restauration du planning au retour dans l'activité et au démarrage Android.
  - Nouveau canal `senshin_rounds_v2` pour ne pas hériter des réglages de l'ancien canal ; son WAV local à quatre bips, attributs audio `USAGE_ALARM`, vibration en quatre impulsions.
  - Mise à jour des exemples de commandes et du texte d'aide ; « ouvre les rondes » explique désormais la configuration vocale au lieu d'ouvrir un onglet.
- `app/src/main/res/raw/round_alert.wav` : nouveau fichier de sonnerie local ; aucune API externe ou donnée réseau ajoutée.
- `AndroidManifest.xml` : ajout du filtre `android.intent.action.VOICE_COMMAND` avec catégorie DEFAULT sur `MainActivity`. Le code activité reconnaissait déjà cette action. Cela permet au système de résoudre explicitement l'action vocale du casque vers Senshinia lorsque le système la lance sous cette forme.
- `HeadsetButtonService.kt` : les événements `VOICE_ASSIST`, `MEDIA_NEXT`, `HEADSETHOOK`, `MEDIA_PLAY_PAUSE`, `MEDIA_PLAY` et `MEDIA_PAUSE` sont consommés à l'appui et au relâchement ; retrait des indicateurs MediaSession dépréciés depuis API 26, qui ne contrôlent plus le routage.
- `app/build.gradle.kts` : version 1.5.3 / versionCode 29.

### Compilation et correction intermédiaire
- Commit initial du lot : `11659f25ae71dd1ef989f18e6b92ff5b755c0113`, CI run 204 en échec : import `java.util.Calendar` manquant et erreurs en cascade dans le calcul de plage.
- Commit correctif : `385881050c532133443fb019a234798f327d8271` : ajout Calendar, correction du parseur d'heures (échappement regex et traitement séparé des suffixes matin/soir), suppression des messages dupliqués ; CI run 205 succès.
- Commit manifeste : `9cf5ab06f5e01ef765633f3362cdb54ea1045156` ; run 206 annulé lors du push suivant.
- Commit final du code : `dc5d1f21ff833b5ecd29932fd52a45ad7a23c2ef`, ajout du comportement par défaut à l'heure prévue et de la commande de remise à zéro de l'avance.
- CI final : run 207 / ID `50908791141`, conclusion success. Étapes Build preview APK et Upload artifact réussies ; la release de production est ignorée faute de secrets privés de signature.
- Artefact `senshin-ia-preview-debug-apk`, ID `17484047089`, ZIP `26 434 316` octets.
- APK extrait `app-debug.apk`, `53 870 568` octets ; reconnu comme paquet Android ; vérification `unzip -t` sans erreur.
- SHA-256 APK : `487b5fb74fbe3d95b6570ff2702306438fdc28f609d30cc5df5982d36ba8de93`.
- Variante preview `fr.senshin.ia.preview`, signée avec la clé de test stable du projet.

### Tests réels restant à faire
- Sur POCO X7 Pro/HyperOS, vérifier que le double appui des écouteurs ouvre Senshinia au lieu des paramètres, aussi bien écran déverrouillé que verrouillé.
- Répéter avec Spotify actif, micro éteint/allumé et pendant une conversation ; vérifier aussi que l'appui simple continue de gérer lecture/pause.
- Vérifier les bips et la vibration à l'heure exacte ; tester un préavis de 5 minutes puis 10 minutes, puis le retour à l'heure exacte.
- Sur Android 12+, vérifier l'accès spécial « Alarmes et rappels » ; contrôler les notifications autorisées, le volume d'alarme et les réglages de la catégorie Senshinia.
- Vérifier arrêt par la voix, changement de plage entre deux missions, redémarrage du téléphone et restauration du prochain rappel.
- Aucune validation physique n'a été effectuée dans cet environnement. La compilation réussie ne prouve pas le routage du casque, l'audibilité du son dans l'environnement de mission ou le comportement HyperOS.


## Version 1.5.4 — arrêt du planning à la fin d'une mission

### Demande utilisateur
- Une mission doit être programmée entre deux heures et s'arrêter définitivement à l'heure de fin.
- La ronde de fin doit avoir une alerte exactement à l'heure de fin, même si l'intervalle demandé ne tombe pas juste sur cette limite.
- Pas de répétition automatique le lendemain : l'utilisateur relance manuellement au début de chaque mission.
- Les commandes sans début/fin ne doivent plus créer de rappels illimités.
- Retour utilisateur : le déclenchement par double appui des écouteurs fonctionne désormais sur son appareil.

### Modifications de code
- MainActivity.kt :
  - nextRoundTarget ne recherche plus une plage future récurrente sur plusieurs jours. Pour une plage de jour déjà terminée, la demande est refusée ; pour une plage de nuit, elle sélectionne la prochaine mission nocturne si l'utilisateur la programme avant son début.
  - Le planning commence au premier passage possible ancré à l'heure de début.
  - nextRoundTargetAfter limite les prochains rappels à la date/heure de fin de la mission.
  - Si l'intervalle ne tombe pas exactement sur l'heure de fin, cette heure de fin est ajoutée comme dernier passage.
  - roundReminderTriggerAt garantit que la dernière alerte est à l'heure exacte de fin, même lorsque les rondes intermédiaires utilisent un préavis de 5 ou 10 minutes.
  - Après l'alerte finale, finishWindowedRoundSchedule désactive KEY_ACTIVE, efface la plage et annule l'alarme. Aucun nouvel événement n'est reprogrammé le lendemain.
  - La restauration après redémarrage conserve le planning de la même mission, mais ne crée pas une nouvelle mission quotidienne.
  - L'ancien chemin « démarre les rondes » sans heures et l'ancien planificateur non borné ont été retirés. Une demande sans plage demande les horaires de début et de fin.
  - Les anciens rappels persistants non bornés ne sont plus restaurés.
- app/build.gradle.kts : version 1.5.4 / versionCode 30.
- Aucun nouveau permission Android ou service distant ajouté.

### Compilation et validation
- Commit de mise en place : f6bb671d7c2394ca37527a79da7b6d8887b9f314.
- Version bump : bfc863c79969153e5f008fd81b42880ea2e2974f.
- Ajout de l'alerte finale à l'heure exacte : a73c9e080e04b870f826d3bd384d29fda99570ee.
- Correction de la commande legacy sans plage : d0284d5c133d3ddae6fba1d7bca2f22209e45b47.
- Run 210 a échoué à cause d'une référence restante à startRounds(), après suppression de l'ancien chemin sans borne. La commande a été remplacée par une demande des heures de début/fin.
- CI finale : run 212 / ID 50917387686, conclusion success pour le commit final d0284d5c133d3ddae6fba1d7bca2f22209e45b47.
- Artefact senshin-ia-preview-debug-apk, ID 17489190112, ZIP 26 434 425 octets.
- APK extrait app-debug.apk, 53 870 568 octets ; paquet Android reconnu ; unzip -t sans erreur.
- SHA-256 : f978ac8038f93e48234ede7375a6371aa93b3d3d7789a00efa4164d54b3dd619.
- Variante preview fr.senshin.ia.preview, clé de test stable ; release de production ignorée faute de secrets de signature privés.
- Retour physique utilisateur sur le casque : déclenchement double appui confirmé fonctionnel après installation de la version précédente. Ne pas l'attribuer à la CI.

### Vérifications réelles restantes
- Tester une seule mission 08–20 et une seule mission 20–08 avec arrêt définitif après la dernière alerte.
- Tester 07–13 à intervalle de 50 minutes et confirmer l'alerte finale à 13 h ; tester aussi une avance de 5/10 minutes sur les alertes intermédiaires et conserver la finale à 13 h.
- Vérifier les quatre bips, la vibration, le volume, la permission « Alarmes et rappels » et les réglages de notification HyperOS.
- Vérifier qu'aucune notification ne revient le lendemain si aucun nouveau planning n'a été donné.

### Demandes suivantes enregistrées, non implémentées
- Concevoir un mode urgence avec démarrage vocal et appui long unique d'environ cinq secondes sur le bouton pause des écouteurs. Objectif utilisateur : partage de la localisation vers trois contacts de confiance et contact du 17 même sans possibilité de parler. Étudier d'abord la compatibilité des key events, permissions de SMS/localisation, rôle Téléphone, appel d'urgence via Android, réseau indisponible, anti-faux déclenchement et mode de test sans SMS/appel réel. Ne pas stocker de numéros personnels dans le dépôt public.
- Étudier ensuite un planning réutilisable des jours travaillés et sites, avec début/fin de service et fréquence des rondes.


## Version 1.5.5–1.5.7 — mode urgence, déclencheurs physiques et réveil vocal

### Demande utilisateur
- Déclencheur vocal sans deuxième validation : « Senshin, active le mode urgence ».
- Déclenchement silencieux par maintien simple de cinq secondes du bouton pause des écouteurs ou de Volume + du POCO, sans combinaison.
- Appel direct au 17, envoi de la position à trois proches (mère, père, Anna), message vocal à l'opérateur si possible, mode test vers un contact personnel.
- Reconnaissance plus fiable de « Senshin » dans le bruit et dans une phrase entière.

### Implémentation
- `EmergencySupport.kt` :
  - Enregistrement local chiffré AES-GCM des trois contacts de confiance et d'un contact de test.
  - Appel via `TelecomManager.placeCall` vers le 17 sans confirmation vocale ; le téléphone doit rester le composeur par défaut et la permission d'appel doit être accordée.
  - SMS aux trois proches avec lien Google Maps, coordonnées, précision GPS et statut honnête de la tentative d'appel.
  - Dans le scénario silencieux, envoi d'un SMS au 114 en plus du 17 et des trois proches.
  - Test SMS et appel test avec message TTS clairement marqué comme test, vers le contact personnel distinct.
  - **Comportement historique, supprimé par 1.5.8 :** mode test physique temporisé de 2 minutes, basé sur une échéance enregistrée. Ce mécanisme ne doit plus être réutilisé.
  - Le message vocal en attente est horodaté, expire après 90 secondes et est effacé si TelecomManager refuse le lancement de l'appel.
  - Les annonces TTS sont françaises et courtes : elles identifient Senshinia comme assistant automatique, annoncent l'alerte, précisent l'impossibilité de parler dans le scénario silencieux et demandent à l'opérateur de vérifier/poser des questions.
- `MainActivity.kt` :
  - « active/déclenche/lance le mode urgence » est détecté avant les confirmations d'appel normales et déclenche le mode vocal réel.
  - Paramètres : saisie des 3 numéros et du numéro test, bouton test SMS, bouton appel/TTS test, activation temporaire du mode test physique, lien vers Accessibilité, préparation des permissions d'appel/SMS/GPS et ouverture des réglages de localisation.
- `HeadsetButtonService.kt` :
  - Mesure du maintien de 5 secondes sur les événements HEADSETHOOK / MEDIA_PLAY_PAUSE / MEDIA_PAUSE / MEDIA_PLAY.
  - Le simple appui est transmis au lecteur à la relâche ; deux relâchements rapprochés ouvrent Senshin ; un maintien de 5 secondes déclenche le mode silencieux et annule le geste simple/double. Objectif : ne pas lancer une commande Spotify parasite au cours du maintien.
- `EmergencyKeyAccessibilityService.kt` :
  - Détecte le maintien de Volume + pendant 5 secondes avec `FLAG_REQUEST_FILTER_KEY_EVENTS`.
  - Laisse le Volume + agir normalement ; le service ne lit pas le contenu des fenêtres.
  - L'utilisateur doit activer manuellement ce service depuis les réglages Accessibilité ; un autre service pouvant filtrer les touches peut entrer en conflit.
- `PhoneCallSupport.kt` :
  - Si Senshinia reçoit l'événement d'appel actif dans son InCallService, elle tente de passer sur haut-parleur et de jouer le message TTS avec les attributs de communication vocale.
  - **Limite Android critique :** la documentation Android précise que le composeur préchargé est toujours utilisé pour les appels d'urgence, même si l'application tierce a le rôle Téléphone par défaut. La disponibilité du InCallService Senshinia et l'audibilité du TTS dans le flux montant du 17 ne peuvent donc pas être garanties. Un appel de test au contact personnel peut vérifier le moteur TTS et l'accoustique locale, mais pas garantir le routage d'urgence système.
- `WakeWordService.kt` :
  - Passe de 7 à 10 alternatives Vosk.
  - Le matcher reconnaît le mot « Senshin » comme token d'une transcription plus longue, plutôt que d'exiger que le résultat entier soit uniquement ce mot. Les homophones ambigus gardent un seuil de confiance plus élevé.
  - Modèle toujours générique `vosk-model-small-fr-0.22`. Pas d'entraînement personnalisé, de modèle dédié ni d'identification biométrique de l'utilisateur.

### Permissions et sécurité
- `AndroidManifest.xml` ajoute `SEND_SMS` et `ACCESS_BACKGROUND_LOCATION`, et déclare le service d'accessibilité.
- `SEND_SMS` est une permission Android hard-restricted : l'installateur sur l'appareil doit l'autoriser explicitement ; le dialogue runtime peut être refusé si l'installateur de l'APK ne l'a pas allowlistée. Tester l'autorisation sur le POCO et ne jamais supposer que les SMS partent.
- Android 11+ demande de régler séparément la localisation en arrière-plan via « Toujours autoriser » après l'accès GPS au premier plan. Si l'accès est absent, le SMS indique que la position n'est pas disponible.
- Le SMS 114 est approprié seulement si la personne est réellement dans l'incapacité de communiquer oralement ou si parler l'expose à un danger. Le 114 peut demander des renseignements complémentaires ; ce SMS unique constitue un premier signalement, pas une régulation complète.
- Aucun numéro de téléphone de membre de famille ni de contact test n'a été enregistré dans le dépôt GitHub.
- Aucun vrai appel au 17/114 ni SMS personnel n'a été effectué pendant le développement. Aucun essai matériel POCO/HyperOS n'a été réalisé par la CI.
- La commande vocale réelle appelle le 17 même si le mode test physique est armé. Pour vérifier le message TTS, utiliser le bouton « Tester l'appel et le message vocal » vers le contact personnel, jamais « active le mode urgence ».

### Historique de compilation
- Première fondation SOS : commit `a6ce4aea86e2550f3d453b0aadd253ec3720b7e3`, run 214 en échec (constante accessibility, ACTION_CANCEL invalide et helpers AES privés).
- Correctifs principaux et routage : commits `1a7645ed7760a8f4b4b3aae7cda09976f68dd84e`, `7b0db6a8f2b3f69c8205d4d6857ea76d4cea1084`, `88be49d8e812948d6917cfa0388d2ae831a0a6cc`, `699d0dcc5a697d0dbb92cad92f7d3515fbfcea1d`, `af91a43ef05d11bdfbefa61e5e46b2402beb2ceb`, `a5411bf808f2fc79936b58bc5743690a5f47a035`, `fc7b48a5367e2fe5be0927cc9105dd16575d7e5a`, `e7d597080714dc5ed5b31933c2edb18897aaf76d`.
- Commit final 1.5.7 : `ef9fd4850b3dc784b3f4013e4c3c00252f745735`.
- GitHub Actions run 223 / ID `50925738398` : conclusion **success**, Build preview APK et Upload artifact réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `17492325798`, ZIP `26 469 250` octets.
- APK extrait `app-debug.apk`, `53 904 721` octets ; reconnu comme APK Android ; tests `unzip -t` sur ZIP et APK sans erreur.
- SHA-256 APK : `ef9fa3191076977b466c4d0830a4b941f19f9df4693e0d2a2d9b757c9e8e7f5a`.
- Package preview `fr.senshin.ia.preview`, clé stable de test ; release signée de production ignorée faute de secrets privés de signature.
- Version 1.5.7 / versionCode 33.

### Essais matériels requis avant usage réel
1. Autoriser les appels sortants et vérifier que Senshinia reste le composeur par défaut.
2. Vérifier si Android accorde SEND_SMS à cette installation ; envoyer un SMS de test au seul contact test et confirmer sa réception.
3. Autoriser GPS au premier plan puis « Toujours autoriser » ; vérifier une position récente lorsque l'app est verrouillée.
4. Activer « Senshinia — bouton d'urgence » dans Accessibilité.
5. Appeler le contact test via « Tester l'appel et le message vocal » et faire confirmer que tout le script est entendu. Cela ne prouve pas le fonctionnement du flux audio sur un appel d'urgence.
6. Pour 1.5.8, dire « Senshinia, faisons un mode test d'urgence », choisir un destinataire personnel puis tester pause 5 s. Redemander un mode test pour tester séparément Volume + 5 s. Le test s'utilise une seule fois et ne contacte jamais le 17/114.
7. Tester appui simple Spotify, double appui Senshin, maintien long, micro OFF, écran verrouillé et restrictions batterie HyperOS.
8. Tester le mot de réveil seul et dans une phrase, en environnement calme et bruyant ; relever faux réveils et mots manqués.
9. Ne jamais appeler le 17 ou le 114 pour tester ; aucun test matériel n'est revendiqué tant que l'utilisateur n'a pas effectué ces vérifications.

### Prochaines évolutions
- Entraînement/détection locale dédiée pour « Senshin » et robustesse au bruit, sans promettre une précision Siri/Google avant mesures.
- Étudier une adaptation à la voix de l'utilisateur sans transformer la reconnaissance en contrôle biométrique intrusif.
- Planning de travail réutilisable jours/sites/horaires/fréquence des rondes.
- Spotify : lecture directe d'un titre/artiste/playlist par nom.


## Version 1.5.8 — test d'urgence physique choisi à la voix, une seule fois

### Demande utilisateur
- Supprimer le test temporisé qui pourrait rester actif après une mise à jour.
- Pour vérifier les boutons, démarrer explicitement à la voix un « mode test d'urgence », faire demander à Senshinia le destinataire (Anna, père, mère, autre contact ou numéro), puis tester une seule pression de cinq secondes.
- Corriger l'ouverture des réglages du service d'accessibilité Volume + qui amenait seulement à la page générale Samsung sans indiquer le bon commutateur.

### Implémentation
- `EmergencySupport.kt` :
  - Retire `TEST_MODE_UNTIL`, `TEST_DURATION_MS`, `isTestModeArmed`, `armTestMode` et `disarmTestMode`. Aucun flag test n'est stocké dans SharedPreferences.
  - Ajoute un état `ArmedPhysicalTest` en mémoire du processus, comportant le numéro choisi, le libellé et l'instant de l'armement.
  - `armOneShotPhysicalTest` rejette les numéros de secours et arme un seul maintien physique pendant 60 secondes maximum.
  - Le premier maintien physique consomme immédiatement l'état ; Senshinia envoie un SMS marqué TEST et tente un appel de test vers le destinataire. Aucun appel au 17/114 ni SMS d'urgence aux proches n'est déclenché dans ce chemin.
  - Un maintien doublon dans les 2,5 secondes suivant le test unique est ignoré afin de ne pas faire tomber un deuxième événement de la même pression dans le vrai scénario.
  - La voix d'urgence réelle appelle `disarmOneShotPhysicalTest()` avant d'exécuter le scénario réel, de sorte qu'un test encore armé ne puisse pas détourner une vraie commande d'urgence.
  - L'état est volatil et ne survit ni au process death, ni au redémarrage, ni à une mise à jour. Si le test n'a pas été effectué dans la minute, il est effacé et le prochain maintien redevient le vrai déclencheur d'urgence.
  - Ajoute `isEmergencyKeyServiceEnabled` qui lit `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES`.
  - `openEmergencyKeyAccessibilitySettings` essaie d'abord `android.settings.ACCESSIBILITY_DETAILS_SETTINGS` avec le ComponentName `EmergencyKeyAccessibilityService`, puis retombe sur `Settings.ACTION_ACCESSIBILITY_SETTINGS` si le détail n'existe pas.
- `MainActivity.kt` :
  - Reconnaît « mode test urgence », « test mode urgence », « fais un test ... urgence », « lance un test ... appel » et « teste le bouton ... ».
  - Demande un destinataire : Anna/Papa/Maman depuis la configuration chiffrée, autre contact du répertoire Android si la permission READ_CONTACTS est accordée, ou numéro dicté par l'utilisateur.
  - Si le droit Contacts manque pour un nom libre, la permission est demandée puis le message est rejoué après acceptation. Un numéro dicté ne nécessite pas READ_CONTACTS.
  - Si le numéro choisi est invalide ou un numéro de secours, le dialogue reste ouvert pour permettre un autre choix.
  - Après l'armement, la conversation vocale s'arrête pour que le microphone ne reste pas inutilement ouvert pendant le geste ; le résumé annonce le délai d'une minute et le caractère unique.
  - « annule le test » désarme l'état ou annule la sélection en attente.
  - Une commande vocale réelle « active le mode urgence » passe toujours par le vrai scénario, jamais par le test.
  - Paramètres : supprime le bouton temporisé et l'affichage à durée ; affiche l'état du service Volume + et le chemin manuel exact si le lien direct n'est pas disponible.
- La fiche Accessibilité peut varier selon le constructeur. Le deep link Android est essayé mais ne peut pas activer le service : le commutateur doit être confirmé manuellement par l'utilisateur.
- La recherche de contacts ou le numéro dicté ne sont que des mécanismes de sélection du destinataire de test ; aucun numéro privé n'est ajouté au dépôt.

### Compilation / livraison
- Version : 1.5.8 / versionCode 34.
- Commit final : `0dddd794f7a95f7d0565e43af0aa90489ca5a2b5`.
- CI run 230 / ID `50928992649` : conclusion **success**, Build preview APK et Upload artifact réussis.
- Artefact `senshin-ia-preview-debug-apk`, ID `17492872407`, ZIP `26 476 588` octets.
- APK `app-debug.apk`, `53 921 105` octets ; `unzip -t` réussi pour ZIP et APK.
- SHA-256 : `f4915b7ae053311d55a783914c4f03c227eaecf7c986e5c9a0b7eb7282e372af`.
- Package preview `fr.senshin.ia.preview` ; release signée de production ignorée faute de secrets de signature privés.

### Tests réels restants
1. Installer 1.5.8 sur le POCO X7 Pro.
2. Ouvrir le réglage Volume + et confirmer le lien direct ou le chemin de repli Samsung.
3. Activer « Utiliser le service » manuellement puis revenir et vérifier l'état.
4. Tester par commande vocale le maintien pause 5 s avec un destinataire personnel ; vérifier l'appel, l'annonce TTS et le SMS TEST.
5. Recommencer en sélectionnant un destinataire et tester Volume + 5 s ; vérifier même résultat.
6. Vérifier qu'un test non déclenché expire en 60 secondes et qu'une mise à jour/redémarrage ne le réarme pas.
7. Vérifier qu'après un test consommé, le test n'est plus armé ; pour réessayer, la demande vocale doit être redite et un nouveau destinataire sélectionné.
8. Ne pas utiliser « active le mode urgence » comme test ; cette commande appelle le vrai scénario. Ne pas appeler le 17/114 pour valider.



## Version 1.5.9 — correction de la commande vocale de test d'urgence

### Demande / diagnostic
- La formulation « test appel d'urgence » n'était pas reconnue comme une commande de test physique et partait vers la réponse IA, qui demandait la nature du test.
- Le test doit simplement demander quel numéro appeler : contact configuré, contact quelconque du répertoire ou numéro dicté, y compris le numéro personnel de l'utilisateur.
- L'utilisateur peut réaliser le maintien physique plus tard ; aucune échéance d'une minute ne doit désarmer le test.

### Changements
- `MainActivity.kt` : reconnaissance directe des formulations contenant « test » et « urgence / appel / bouton / volume / pause ». La réponse demande le destinataire, sans question sur la nature du test. Le texte confirme que le prochain maintien unique appelle uniquement le numéro choisi et envoie un SMS de test. La validation existante accepte un numéro personnel, y compris celui du téléphone, tant qu'il ne correspond pas à un numéro d'urgence.
- `EmergencySupport.kt` : retrait de la fenêtre d'expiration de 60 secondes. L'état reste uniquement en mémoire du processus jusqu'au prochain maintien, à une annulation ou à l'arrêt du processus. Il est consommé avant l'appel et ne survit ni au redémarrage ni à une mise à jour.
- `app/build.gradle.kts` : version 1.5.9, versionCode 35.

### Vérifications
- La compilation CI et le contrôle de l'APK restent à effectuer après ce commit.
- Le test réel sur le POCO X7 Pro / HyperOS et les écouteurs reste à effectuer par l'utilisateur. Aucun appel vers le 17 ou le 114 ne doit servir aux essais.

 
## Version 1.6.0 — notification persistante et contrôles d'appel

### Demande
- Pouvoir quitter l'écran Senshinia pendant un appel sans perdre l'accès à la conversation.
- Afficher le contact, la durée et des raccourcis d'appel dans une notification persistante ; toucher celle-ci ramène à l'écran d'appel.
- Améliorer les actions rapides disponibles pendant l'appel.

### Changements
- `PhoneCallSupport.kt` : notification de catégorie CALL avec CallStyle AndroidX, persistante/non effaçable via le comportement ongoing, mise à jour lors des changements d'état et de route audio. Chronomètre système ancré sur `Call.Details.connectTimeMillis`. Ouverture de `SenshinCallActivity` au toucher. Actions pour micro, haut-parleur, raccrocher et, en appel entrant, répondre/refuser.
- `AndroidManifest.xml` : activité d'appel singleTop et receiver privé pour les actions de notification.
- `app/build.gradle.kts` : version 1.6.0 / versionCode 36.

### Limites et validation
- Android/HyperOS décide de l'affichage final de la notification et peut limiter les actions visibles ; l'autorisation POST_NOTIFICATIONS doit être accordée.
- Compilation CI et essai réel sur POCO X7 Pro/HyperOS requis. L'intégration Telecom et les contrôles ne sont pas déclarés validés avant essai matériel.


## Version 1.7.1 — présentation de Senshinia, planning et gestes écouteurs

### Demandes
- Faire reconnaître les questions « qui est ton créateur ? », « qui es-tu ? », « présente-toi » et « à quoi tu sers ? », afin de présenter Senshinia à un collègue ou à un responsable sans ouvrir ChatGPT.
- Corriger le texte littéral `formatDayMinute(...)` affiché dans l'état du planning et montrer les horaires sous forme simple.
- Étudier un geste écouteurs distinct de Pause/Alimentation pour un maintien d'urgence de cinq secondes.

### Changements
- `MainActivity.kt` : réponse fixe « Mon créateur est Caserta Lino » et texte de présentation couvrant rondes, notes/main courante, rappels, tâches, agenda, appels après confirmation, navigation, musique et IA locale disponible. Les exigences de permissions et les limites sont indiquées.
- `MainActivity.kt` : correction de l'interpolation Kotlin des horaires ; l'écran affiche maintenant l'heure réelle de début et de fin au lieu du code source. Le planning reste limité à la plage enregistrée et s'arrête à sa fin.
- `EmergencyKeyAccessibilityService.kt` : détection du maintien cinq secondes sur Volume + du téléphone et, sur périphérique externe, sur Piste suivante/précédente si l'événement est routé vers le service d'accessibilité. Le service ne consomme aucun événement.
- Pause/lecture et bouton d'alimentation exclus pour éviter de provoquer l'arrêt des écouteurs.
- Paramètres, notification de test, chaînes Android et README mis à jour pour décrire les gestes pris en charge.

### Limites et essais
- Un événement MEDIA_NEXT/MEDIA_PREVIOUS ne permet de détecter un maintien que si Android expose réellement la durée entre ACTION_DOWN et ACTION_UP. Si le firmware transforme une pression longue en événement ponctuel au bout de deux secondes, Senshinia ne peut pas déduire que le doigt reste appuyé.
- Vérification requise sur POCO X7 Pro et sur le modèle exact des écouteurs ; aucun test matériel n'est effectué par la CI.
- Toute validation du mode test doit utiliser un numéro personnel et la commande « test appel d'urgence ». Ne jamais utiliser un numéro de secours pour les essais.
- Version cible : 1.7.1 / versionCode 39. Compilation CI et APK à vérifier.


## Version 1.7.2 — message d'urgence écoutable et déclenchement écouteurs

### Demandes
- Corriger définitivement le nom du créateur : Caserta Lino.
- Permettre d'écouter le texte destiné au 17 sans passer d'appel de test.
- Utiliser le bouton pause des écouteurs pendant trois secondes comme geste d'urgence.

### Changements
- EmergencySupport.kt : extraction des deux scripts d'annonce (urgence physique silencieuse et urgence vocale) dans une fonction réutilisable par le déclencheur réel et la préécoute.
- MainActivity.kt : commandes de préécoute (« fais-moi écouter le message du 17 », « qu'est-ce que tu dis aux forces de l'ordre ? », « lis le message d'urgence »). La préécoute annonce explicitement qu'aucun appel ni SMS ne sera lancé. Ajouter « vocal » pour entendre l'annonce associée à un déclenchement vocal.
- HeadsetButtonService.kt : seuil de 3 000 ms dans la MediaSession pour les codes pause/play/multifonction et MEDIA_NEXT. La durée est calculée depuis le downTime et le déclenchement peut intervenir avant l'arrêt automatique du casque observé à cinq secondes. Les appuis courts restent séparés ; la touche d'alimentation est exclue.
- EmergencyKeyAccessibilityService.kt : revient à sa fonction Volume + du téléphone, maintenu cinq secondes.
- Le test physique ponctuel est mis à jour : pause trois secondes ou Volume + cinq secondes ; appel/SMS uniquement vers le destinataire personnel sélectionné.

### Limites et validation
- Android et le firmware du casque doivent transmettre l'appui Bluetooth sous forme d'événement avec ACTION_DOWN/ACTION_UP ou un temps d'appui exploitable. Si le casque émet uniquement un onSkipToNext() instantané sans durée, Senshinia ne peut pas mesurer trois secondes par ce chemin.
- Build CI et APK à vérifier. Essai matériel nécessaire sur POCO X7 Pro et modèle exact des écouteurs.
- Pour toute vérification physique, armer au préalable le test ponctuel avec un numéro personnel. Sans test armé, trois secondes sur pause déclenchent le vrai mode urgence vers le 17 et le SMS prévu.
- Aucune mise en relation avec les secours ni SMS réel n'a été effectué par le développement.


## Version 1.7.3 — demande de dispatch immédiat, micro ouvert et diagnostic écouteurs

### Changements
- Script urgence silencieuse et vocale : demande explicite de dépêcher immédiatement une équipe de secours sur place, sans attendre un nouvel échange. Le message indique que le téléphone reste en ligne et que les sons environnants peuvent être audibles selon la liaison.
- PhoneCallSupport.kt : appel en haut-parleur, microphone explicitement démuté au début de la diffusion et laissé démuté après l'annonce. Une progression TTS met à jour l'écran d'appel et la notification ; à la fin, l'utilisateur est invité à parler au 17.
- Le micro est maintenu ouvert pendant la diffusion aussi, afin que le son TTS puisse être capté acoustiquement par le haut-parleur et le micro du téléphone si le traitement audio le permet. La réception distante de la voix/bruits n'est pas garantie par l'application.
- HeadsetButtonService.kt : geste pause/multifonction 2 secondes au lieu de 3. Ajout de l'enregistrement du dernier KeyEvent brut (KEYCODE, DOWN/UP, durée visible, répétition, appareil) et des callbacks onPlay/onPause/onSkipToNext.
- Paramètres > Urgences : bouton pour actualiser et lire le dernier événement Bluetooth. Un callback sans durée révèle que le firmware ne transmet pas de temps d'appui exploitable.

### Essais / limites
- Armer tout test physique ponctuel avec un numéro personnel avant l'appui ; sans test armé, le geste déclenche le vrai appel au 17 et les messages d'urgence.
- Le seuil de deux secondes ne sert que si Android expose un ACTION_DOWN/ACTION_UP avec une durée fiable. Un callback piste suivante isolé ne permet pas de savoir combien de temps le bouton a été maintenu.
- Le micro reste celui de l'appel téléphonique Android ; aucune capture audio indépendante ni garantie de transmission des sons ambiants n'est ajoutée. Confirmer avec un appel de test vers un numéro personnel, jamais vers les secours.
- Version cible 1.7.3 / versionCode 41 ; build CI et test POCO X7 Pro/écouteurs nécessaires.


## Version 1.7.4 — limite Android du TTS vers le 17
- Découverte / contrainte documentée : pour les appels d'urgence, Android utilise toujours l'application Téléphone préchargée, même si Senshinia est le composeur par défaut. Senshinia ne reçoit donc pas nécessairement son InCallService pour le 17 et ne peut pas garantir l'injection TTS ni contrôler le micro du composeur système.
- `EmergencySupport.trigger` n'enfile plus le message de Senshinia comme annonce supposément diffusée dans le 17. La notification dit maintenant clairement que l'appel est demandé par Android, mais que Senshinia ne garantit ni l'annonce ni le micro ; l'utilisateur doit parler directement à l'opérateur si possible.
- La préécoute du script reste locale et précise qu'aucun appel/SMS n'est lancé ni qu'aucune diffusion au 17 n'est garantie.
- Le script demande explicitement de dépêcher immédiatement une équipe sur place ; le SMS d'urgence au 114 reprend aussi la demande de déplacement immédiat.
- Pour les appels personnels de test, SenshiniaInCallService conserve l'annonce TTS avec haut-parleur et micro démuté, si l'application est le téléphone par défaut et si Android lui transmet l'appel.
- Version cible : 1.7.4 / versionCode 42 ; build CI à vérifier.

## Version 1.7.5 — test physique vocal, audio et contrôle de la voix

### Demandes
- Vérifier à la voix si le mode test physique d'urgence est armé et pouvoir le désarmer avant le geste.
- Faire sonner les notifications d'urgence et de ronde, sans perdre une sonnerie personnalisée déjà choisie dans Android.
- Mettre en pause la musique au démarrage de toute écoute Senshinia et lors d'un déclenchement d'urgence/test ; ne jamais reprendre automatiquement.
- Ajouter un bouton d'arrêt de la voix et arrêter le TTS lorsque le micro/la session est désactivé.
- Garder le maintien de pause des écouteurs à deux secondes.

### Changements
- MainActivity.kt : commandes vocales pour l'état et la désactivation du mode test ponctuel. Elles sont évaluées avant la commande positive d'urgence afin que « désactive le mode urgence » ne soit jamais interprété comme « active ». L'état annonce explicitement qu'il concerne le test physique à usage unique.
- MainActivity.kt : pause de toutes les sessions médias externes au démarrage de l'écoute ; contrôle de la synthèse vocale avec un bouton d'arrêt sur l'accueil. La désactivation du micro arrête immédiatement le TTS.
- EmergencySupport.kt : pause musicale sur test physique et sur SOS réel ; nouveau canal de notification sonore, en conservant la sonnerie de l'ancien canal si elle existe.
- SenshinDeviceActions.kt et HeadsetButtonService.kt : exclusion de la session interne de capture des écouteurs lors de la pause musicale et protection contre la confusion entre pause logicielle et appui casque.
- MainActivity.kt : nouveau canal de rappel de ronde ; migration du son configuré auparavant et usage audio notification.
- app/build.gradle.kts : version 1.7.5 / versionCode 43.

### Essais / limites
- Vérifier le son depuis Android sur le POCO X7 Pro ; Android conserve les paramètres de canal, donc la migration utilise un nouvel identifiant de canal et reprend l'ancienne URI de sonnerie lorsqu'elle est définie.
- Vérifier que la musique s'arrête avec et sans accès aux notifications ; aucune reprise automatique.
- Vérifier l'arrêt TTS par bouton et par désactivation du micro.
- Le seuil Bluetooth de 2 secondes était déjà dans le code. Il ne fonctionne que si Android expose un appui temporisé (événements DOWN/UP). Un callback onPause() isolé ne donne aucune durée exploitable et ne peut pas déclencher sûrement un maintien long. Essai sur les écouteurs réels toujours nécessaire.
- Aucun appel au 17/114, aucun SMS personnel et aucun essai physique POCO/écouteurs ne sont effectués pendant le développement.

## Version 1.7.7 — audio et diagnostic des écouteurs

**État du code :** version 1.7.7 / versionCode 45. Build preview CI #324 réussi pour le commit de code `2d3eebd26d7f95c5e274d5e40e306997b907e0e7`. Les essais physiques restent à distinguer du résultat CI.

### Modifications déjà présentes dans le code
- `MainActivity.kt` : identifiants TTS uniques pour ignorer les callbacks anciens ; pause média à la fin/interruption de la parole, avec nouvelles tentatives différées ; les commandes explicites de lecture annulent ces pauses différées.
- `SenshinDeviceActions.kt` : pause idempotente des lecteurs externes ; évite d'envoyer une touche pause globale lorsque les sessions sont déjà en pause ; contrôle Spotify précis si l'accès aux notifications est accordé.
- `HeadsetButtonService.kt` : surveillance des sessions média et du propriétaire des touches, tentative de reprise de priorité de la session Senshinia, transfert des appuis simples au lecteur externe, protection contre les callbacks issus des commandes média programmatiques.
- Paramètres : état de l'accès aux notifications et raccourci vers le réglage Android correspondant.
- Version Android : `1.7.7`, `versionCode 45`.

### Résultats matériels communiqués le 22 décembre 2026
- Double-clic des écouteurs : **fonctionne**.
- Maintien de deux secondes pour déclencher le test d'urgence : **ne fonctionne toujours pas**.
- Mot de réveil « Senshin » : **retour utilisateur négatif ; reconnaissance à reprendre**.
- Aucun test matériel n'est simulé par la CI ; ne pas présenter ces points comme validés.

### Diagnostic technique du maintien
- `HeadsetButtonService.onMediaButtonEvent()` enregistre les KeyEvent bruts (`keyCode`, `ACTION_DOWN/ACTION_UP`, durée visible, répétition, appareil).
- Le maintien peut être détecté à partir d'un DOWN puis du timer de deux secondes, ou à la libération si l'UP contient une durée fiable.
- Les callbacks `onPlay()`, `onPause()` et `onSkipToNext()` sont également enregistrés, mais **ne contiennent aucun temps de maintien**. Le double-clic peut donc fonctionner via `onSkipToNext()` sans prouver que le maintien long est détectable.
- La prochaine action est de demander le texte exact du dernier événement Bluetooth, consultable dans Paramètres > Urgences, après un essai de test correctement armé. Si seuls les callbacks sans durée arrivent, il faudra une autre voie de réception compatible Android/HyperOS plutôt que de déplacer arbitrairement le seuil.

### Sécurité du test physique
- Le mode test ponctuel doit être armé vers un numéro personnel et son état confirmé avant le geste. Sans test armé, `triggerSilentEmergency()` lance le scénario réel d'urgence.
- Ne jamais essayer le geste sans vérification de l'armement ; ne pas utiliser le 17 ou le 114 pour tester.



## Version 1.7.8 — maintien casque et réveil phonétique Senshin (22 décembre 2026)

### Demande / diagnostic
- Retour physique : double-clic écouteurs fonctionnel ; maintien deux secondes du bouton pause pour test d'urgence non fonctionnel.
- Le mot « Senshin » est souvent transcrit « une Chine » ou « une scène » et n'active pas le détecteur.
- Le service média ignorait les répétitions `ACTION_DOWN` ; le maintien dépendait surtout de la MediaSession. Le filtre d'accessibilité existant ne surveillait que Volume +.
- Le normaliseur Vosk ne retirait pas les accents ; « une chine » exigeait une confiance >= 0,55 et « une scène » n'était pas un alias accepté.

### Changements exacts
1. `HeadsetButtonService.kt` : traiter les répétitions `ACTION_DOWN` sans perdre le premier `downTime`, vérifier les deux secondes et centraliser le déclenchement anti-double.
2. `EmergencyKeyAccessibilityService.kt` : ajouter une seconde voie pour HEADSETHOOK, MEDIA_PLAY_PAUSE, MEDIA_PAUSE, MEDIA_PLAY et MEDIA_NEXT. Suivre DOWN/répétitions/UP et durée ; retourner toujours `false` pour laisser le lecteur recevoir ses commandes. Volume + cinq secondes conservé.
3. `EmergencySupport.kt` : sérialiser le déclenchement issu des deux chemins ; enregistrer les 12 derniers événements physiques avec horodatage et origine ; actualiser les libellés de Paramètres > Urgences.
4. `WakeWordService.kt` : normalisation Unicode sans accents ; alias exacts `une chine` et `une scene` ; mesure de la durée audio mono PCM16 ; alias limités à des séquences courtes et isolées ; seuil 0,35 pour les autres variantes phonétiques.
5. `app/build.gradle.kts` : version 1.7.8 / versionCode 46.
6. README, PROJECT_STATUS, SENSHINIA_START_HERE, CONTINUITY et ROADMAP : mise à jour du statut courant et des procédures de reprise ; aucun ancien historique supprimé.

### Permissions / limites
- Aucune nouvelle permission déclarée. La seconde voie utilise le service d'accessibilité existant (`canRequestFilterKeyEvents=true`) ; l'utilisateur doit l'activer manuellement.
- Android/HyperOS peut ne pas exposer les touches Bluetooth au service d'accessibilité. Si seul `onPause()` / `onPlay()` sans KeyEvent est reçu, la durée de maintien ne peut pas être mesurée par un callback seul.
- Les événements ne sont pas consommés (retour false), afin de préserver la commande du lecteur média.
- « une scène » ou « une Chine » prononcé seul peut produire un faux réveil ; alias exacts et fenêtre audio courte limitent mais n'éliminent pas ce risque.
- Aucune CI ne valide un casque ou un microphone physique ; test réel sur POCO X7 Pro requis.

### Validation
- Code et documentation préparés pour 1.7.8 ; compilation CI à vérifier après push.
- Aucun test matériel du maintien ou du mot de réveil effectué par l'environnement de développement.
- Test sûr : activer le service Accessibilité ; armer le test unique avec un numéro personnel et vérifier vocalement qu'il est armé ; faire un seul maintien ; vérifier appel/SMS TEST vers ce seul numéro. Sans armement, le geste déclenche le vrai flux et peut appeler le 17. Ne jamais utiliser un numéro d'urgence pour tester.


### Validation de livraison — 1.7.8 (22 décembre 2026)
- Premier run de correction #336, commit `87ca269d8746e9aeccae43cf48daf5e7e2aac397`, en échec avant compilation Kotlin : AAPT2 a signalé `Invalid unicode escape sequence` sur `senshin_emergency_accessibility_description`.
- Correction : la seule modification de `app/src/main/res/values/strings.xml` a été annulée et la valeur précédente restaurée dans le commit `c10e973b21ac726f0be8e3bbfbe61a19e6645caf`. Les explications nouvelles restent dans l'interface d'urgence ; cette ressource n'était pas nécessaire.
- Run final #337 : **succès** sur `c10e973b21ac726f0be8e3bbfbe61a19e6645caf`. `assembleDebug` et téléversement `senshin-ia-preview-debug-apk` terminés avec succès.
- Artefact ZIP ID `17506561323`, taille 26 525 248 octets, SHA-256 `cf0f9bfcb1b18931dec31a94943b3f4d7af3a4d91b1d4ce554ee4bd06dda87e9`.
- APK extraite : `Senshinia-1.7.8-preview.apk`, 53 970 385 octets, SHA-256 `db334f9cf526d3875bcc33fe55281e379eda6831bf2250a5331108ac0b5ebf09`. Contrôle ZIP sans erreur ; `AndroidManifest.xml` présent.
- Build release signé ignoré car les secrets de signature privée ne sont pas configurés.
- CI prouve que le code compile et que l'APK est produite ; elle ne valide ni le geste de deux secondes, ni les boutons du casque, ni la reconnaissance vocale sur le téléphone. Ces tests restent explicitement ouverts.
- Workflow : https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50960863574


## Version 1.7.9 — corrections réveil Vosk, long press Android et appel d'urgence (22 décembre 2026)

### Retours réels ayant motivé le changement
- Les captures d'écran POCO montrent les transcriptions « sunshine », « la sunshine », « scène chine » et « une Chine » ; malgré les nombreux essais signalés, aucun réveil n'a été activé.
- Le maintien physique de deux secondes sur le bouton pause reste non fonctionnel après la 1.7.8.
- L'utilisateur demande si l'annonce TTS d'urgence doit attendre 10/15 secondes ou détecter le « bonjour » de l'opérateur.

### Modifications code
1. `WakeWordService.kt`
   - Ajout d'alias stricts pour `sunshine`, `la sunshine`, `sun shine`, `la sun shine`, `scene chine`, `la scene chine`, `une scene chine`.
   - Ces variantes sont prises en compte sans score minimal Vosk, uniquement lorsque la transcription complète est isolée et que la durée du segment reste comprise entre 180 et 5 000 ms.
   - La notification de veille affiche désormais la durée de la transcription observée pour aider au diagnostic des faux négatifs.
   - Les autres homophones conservent une correspondance exacte et un seuil de confiance.
   - Risque résiduel : prononcer séparément « sunshine » ou « une Chine » peut réveiller Senshinia ; les limites de durée et de phrase réduisent sans supprimer ce risque.
2. `HeadsetButtonService.kt`
   - `KEYCODE_VOICE_ASSIST` rejoint les clés surveillées pour le maintien long.
   - L'appui court du code Voice Assist est différé jusqu'à la libération et conserve l'ouverture de Senshin ; un maintien de deux secondes est traité comme geste d'urgence.
3. `EmergencyKeyAccessibilityService.kt`
   - Ajout de `KEYCODE_VOICE_ASSIST` au filtre de touches à surveiller lorsqu'Android l'expose.
4. `SenshinVoiceInteractionService.kt`
   - `onLaunchVoiceAssistFromKeyguard()` est utilisé comme voie système de maintien long lorsque le système invoque l'Assistant depuis l'écran verrouillé, au lieu de simplement ouvrir la session vocale.
   - Le service journalise la source et appelle le même traitement d'urgence/test ponctuel.
   - Cette route est définie par Android et dépend du comportement matériel ; elle ne prouve pas qu'HyperOS transmettra le maintien de cet écouteur.
5. `EmergencySupport.kt`
   - La notification précise qu'aucun timer arbitraire de 10/15 secondes ni TTS automatique n'est utilisé pour l'appel au 17 ; l'utilisateur est invité à parler dès que l'opérateur répond.
   - En mode silencieux, le SMS au 114 et les alertes aux contacts restent des traitements séparés de l'appel au 17.
6. `app/build.gradle.kts`
   - Version **1.7.9 / versionCode 47**.

### Analyse appel d'urgence / annonce
- Les appels ordinaires pris en charge par `SenshinInCallService` sont déjà annoncés après l'état `Call.STATE_ACTIVE`, suivi d'une courte marge de 1,2 seconde. Cet événement représente un appel actif, pas la simple fin de sonnerie.
- Pour les appels d'urgence, Android utilise toujours le composeur préinstallé, même si Senshinia détient le rôle Téléphone par défaut. Le `InCallService` de Senshinia ne reçoit donc pas nécessairement l'événement `STATE_ACTIVE` pour le 17.
- Aucun délai 10 ou 15 secondes ne permet de garantir qu'un opérateur a répondu ; aucune statistique officielle moyenne de décroché n'est publiée dans les sources officielles consultées.
- L'app ne peut pas détecter de façon fiable le mot « bonjour » prononcé par le correspondant dans le flux audio de l'appel d'urgence préinstallé. Aucune écoute distante ou injection TTS n'est ajoutée.
- Le comportement conservé est volontairement sûr : appel direct au 17 via Android ; pas de parole automatique avant ou pendant la sonnerie ; SMS/localisation vers les contacts ; SMS au 114 dans le scénario silencieux ; l'utilisateur parle directement dès que l'opérateur répond.

### Validation CI / APK
- Run #341 : succès ; commit code/documentation de cette livraison : `195778e01a2639d125a8d6116d2c338555025385`.
- Artefact ZIP ID `17506429629`, 26 524 460 octets, SHA-256 `d1df4ebdfb621d3b9170336112cef6ea30f84457456064be228fe87f5f39bb40`.
- APK extraite : `Senshinia-1.7.9-preview.apk`, 53 970 385 octets, SHA-256 `0fb3f283bcb48a9283404fb52d103380333da65eddd56e7a3d25fb5e6c4493c4`. Test ZIP sans erreur ; `AndroidManifest.xml` présent.
- Release signée ignorée faute de secrets de signature privés.
- Workflow : https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50963978668

### Essais physiques restant à faire
- POCO/HyperOS : réveil avec les transcriptions réelles ; maintien brut `KEYCODE_MEDIA_PLAY_PAUSE` ; raccourci `KEYCODE_VOICE_ASSIST` ; callback `onLaunchVoiceAssistFromKeyguard` ; comportement du double-clic non régressé.
- Test long press : armer uniquement le mode test ponctuel vers un numéro personnel et vérifier à voix haute qu'il est armé avant toute pression. Sans ce mode, le geste contacte le véritable flux d'urgence. Ne jamais utiliser un numéro d'urgence comme destinataire de test.
- CI valide uniquement la compilation et l'archive APK, pas le microphone ni le geste physique.


## Version 1.8.0 — fiabilisation du réveil jusqu'à l'ouverture de la conversation (22 décembre 2026)

### Retour utilisateur
- Le mot « Senshin » était parfois accepté sous la transcription « sunshine », mais l'interface de conversation ne s'ouvrait pas systématiquement ; l'utilisateur demandait une ouverture directe.
- Le comportement du maintien casque est suivi séparément et n'est pas déclaré résolu.

### Diagnostic code
- Avant 1.8.0, le réveil local demandait seulement `showSession()`. Cette demande pouvait ne pas se traduire par une activité conversation confirmée ; le retour booléen ne prouvait pas que MainActivity avait été ouverte.
- Le déclencheur de réveil partageait le même token que les commandes de démarrage/arrêt venant d'un double-appui, ce qui ne séparait pas assez clairement « réveiller » de « basculer ».

### Modifications code
1. `MainActivity.kt`
   - Ajout de `ACTION_WAKE_WORD` et de `EXTRA_WAKE_REQUEST_ID`.
   - À l'arrivée d'un identifiant de réveil, MainActivity accuse réception auprès du service Assistant, écarte les doublons du même identifiant et marque une demande de démarrage forcé.
   - Le composable consomme ce signal via `consumeForceVoiceStartRequest()`. Le réveil Vosk devient une commande START : il ne déclenche jamais le comportement toggle du double-appui.
2. `SenshinVoiceInteractionService.kt`
   - Génère un identifiant par réveil avec l'horloge monotone.
   - Appelle `showSession()`, puis programme un lancement direct de secours après 900 ms si MainActivity n'a pas accusé réception.
   - Après 5 secondes sans confirmation, journalise l'échec et demande au détecteur de reprendre la veille.
   - Annule les tâches de secours et de timeout lorsque MainActivity confirme l'ouverture.
3. `SenshinVoiceInteractionSessionService.kt`
   - Reçoit l'identifiant de la requête depuis les arguments de session et le transmet à MainActivity.
   - Distingue l'action réveil Vosk de l'action casque.
4. `WakeWordService.kt`
   - Affiche l'état « conversation ouverte » lorsque l'activité accuse réception.
   - Si aucun lancement n'est confirmé, affiche l'échec et reprend l'écoute locale.

### Erreur de compilation et correction
- Premier commit de travail : `05d7ba0056cd16ed52350e86f639ed902c2b7149`, workflow #343 en échec.
- Erreur Kotlin : références non résolues à `forceVoiceStartRequest` depuis le scope Compose de `MainActivity.kt`.
- Correction : méthode `consumeForceVoiceStartRequest()` exposée par MainActivity et appelée par le composable ; commit validé `e2daf3342c6333114c21802ea768b3576fa76f85`.
- Workflow #344 : **succès** ; Build preview APK et Upload artifact terminés avec succès.

### Validation de livraison
- Version : **1.8.0 / versionCode 48**.
- Artefact ZIP ID `17509096368`, taille 26 523 957 octets, SHA-256 `b7024331d778793b555b39bbbad6cd21b9f708c5474c377910434cf1b3b5470a`.
- APK extraite : `Senshinia-1.8.0-preview.apk`, 53 970 385 octets, SHA-256 `84217ed87495d1ee5ebb67a9fa719ba003fbb951c6e81bd334b28fcfb562cc63`. Contrôle ZIP sans erreur ; `AndroidManifest.xml` présent.
- Release signée ignorée faute de secrets de signature privés.
- Workflow : https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50966254841

### Limites et essais restants
- La correction fiabilise le parcours logiciel entre reconnaissance et ouverture de conversation ; elle ne rend pas le modèle Vosk infaillible et ne prouve pas la sensibilité du micro.
- Essai POCO X7 Pro : dire « Senshin » au calme, vérifier ouverture de l'activité, démarrage du microphone de commande et notification « Conversation Senshin ouverte ». En cas d'échec, relever l'état exact de la notification : attente, ouverture bloquée, ouverture confirmée ou timeout.
- Le maintien physique casque et le double-clic doivent être testés séparément ; le test long press exige le mode test ponctuel armé vers un numéro personnel, jamais un numéro d'urgence.


## Version 1.8.1 — déclencheur d'urgence téléphone et démarrage conversation vérifié (22 décembre 2026)
### Décision
- Le maintien long du bouton pause Bluetooth ne fonctionnait pas sur le POCO après plusieurs itérations. Décision : arrêter d'en faire un geste d'urgence ; conserver le double-appui écouteurs pour ouvrir Senshin.
- Le déclencheur d'urgence physique devient Volume + du téléphone pendant cinq secondes via AccessibilityService. Cela reste conditionné à l'activation du service et à la réception réelle des KeyEvent par Android/HyperOS.
- Le scénario silencieux tentait déjà un SMS au 114 ; son texte est désormais explicite : danger, impossibilité d'utiliser le téléphone ou de répondre, état de la tentative d'appel au 17, GPS ajouté si disponible. Une notification distingue l'acceptation par Android et l'échec de soumission, sans prétendre confirmer la livraison.
### Fichiers et détails
1. `EmergencySupport.kt` : nouveau message 114 ; état de tentative appel 17 inclus ; statut SMS 114 explicite ; copies de test modifiées pour ne mentionner que Volume + cinq secondes.
2. `EmergencyKeyAccessibilityService.kt` : filtrage dédié au seul KEYCODE_VOLUME_UP ; temporisation cinq secondes ; répétitions DOWN et UP avec durée mesurée ; retour false pour préserver la fonction volume ; historique horodaté.
3. `HeadsetButtonService.kt` : suppression du maintien long d'urgence et de ses temporisateurs ; conservation des appuis courts/double-appui qui ouvrent Senshin et du contrôle média.
4. `SenshinVoiceInteractionService.kt` : le raccourci Assistant casque depuis écran verrouillé ne déclenche plus une urgence.
5. `MainActivity.kt` et `SenshinVoiceInteractionService.kt` : distinction accusé de réception de l'activité et confirmation du micro de conversation ; l'ouverture n'est validée qu'à `SpeechRecognizer.onReadyForSpeech`, timeout de huit secondes et retour en veille en cas d'erreur.
6. `WakeWordService.kt` : reconnaissance sur partiels stables ; 20 alternatives Vosk ; génération de 512 variantes de forme à partir de syllabes initiales/finales ; maintien des transcriptions exactes observées ; autres variantes soumises à confiance N-best.
7. `app/build.gradle.kts` : version 1.8.1 / versionCode 49.
### Validation 1.8.1
- CI #346 réussie ; APK preview extraite et validée ; SHA-256 `701e84aca19007c4a54a0c9a9bce909ad66a14e8351bf336588e5a4e05735ba1`.
- Artefact ZIP #17509767223 ; SHA-256 `75ab7097e14d2162e3d9864c9e5341ad98b1bd76b9e26caf103f55bd5baa1eae`.
- La compilation ne valide pas le microphone ni le geste Volume + sur le POCO.

## Version 1.8.2 — réglages d'urgence et filtrage des variantes vocales (22 décembre 2026)
### Modifications
1. `EmergencySupport.kt` : les messages et chemins Accessibilité ne mentionnent plus le maintien long Bluetooth ; nouveau texte explique le rôle du 114 et l'absence de garantie de réception/intervention.
2. `WakeWordService.kt` : les variantes sans score sont restreintes aux transcriptions exactes visibles sur les captures (sunshine, la sunshine, scène chine, une Chine, etc.). Les autres formes phonétiques générées (>500) ne passent qu'avec un score N-best d'au moins 0,38 ; limite le risque de faux réveils.
3. `app/build.gradle.kts` : version 1.8.2 / versionCode 50.
4. README et fichiers de reprise alignés sur le geste téléphone et la réalité du SMS 114.
### Validation 1.8.2
- Commit code : `0b33c7b623cf5d5e10ba6077f0380286561f9d3c`.
- CI #347 : succès ; Build preview et téléversement artefact terminés.
- Artefact ZIP ID `17510201986`, 26 527 574 octets, SHA-256 `81f64c47a6d09314e56645b6f84509ba6f9143e3a895b10ee0772d88ec78986b`.
- APK : `Senshinia-1.8.2-preview.apk`, 53 970 385 octets, SHA-256 `cb2c6b77d1390c578ff1c034342844c68f609aec38efdf6e6b20ad846899092e`. Contrôle ZIP sans erreur ; `AndroidManifest.xml` présent.
- Release signée ignorée faute de secrets privés.
- Tests matériels obligatoires : activation Accessibilité, réception Volume + cinq secondes, double-appui écouteurs, réveil mot Senshin et démarrage réel du SpeechRecognizer.
### Limites opérationnelles
- Android Accessibility key filtering ne permet qu'un seul service de filtre des touches à la fois ; une autre application utilisant ce filtre peut empêcher Senshinia de recevoir Volume +.
- Le 114 est un canal d'urgence par écrit notamment pour les personnes sourdes, malentendantes ou aphasiques. Le SMS automatique constitue un signalement initial ; les agents peuvent poser des questions auxquelles le téléphone peut être incapable de répondre.
- Le statut « SMS remis à Android » est uniquement l'acceptation de la requête par SmsManager ; ni réception 114 ni dispatch ne sont confirmés.
- L'appel au 17 reste un essai d'appel séparé. Senshinia ne détecte pas son décroché dans le composeur d'urgence système et n'injecte aucun TTS.
- Le geste Volume + n'a pas encore été validé physiquement sur le POCO X7 Pro. Sans activation du service et réception KeyEvent, l'app ne peut pas garantir le déclenchement.
- Le mode test doit être armé vers un numéro personnel avant l'essai ; jamais tester avec 15/17/18/112/114.
- Workflow : https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50970281652

- Nouvel élément A5 : annonce du correspondant et demande de réponse uniquement avec les écouteurs Bluetooth précisément autorisés ; examiner ROLE_CALL_SCREENING pour l'identification, préserver le téléphone natif et valider séparément la réponse vocale (acceptRingingCall dépréciée et permission ANSWER_PHONE_CALLS). Aucun comportement d'appel n'est encore codé ou activé.


## Correctifs stabilité — Senshinia 1.9.2 (27/12/2026)

- Veille vocale : une erreur ponctuelle d'AudioRecord/Vosk ne désactive plus définitivement le détecteur ; reprise automatique avec temporisation progressive, sans relancer après une pause volontaire.
- Écran verrouillé : ajout d'un PARTIAL_WAKE_LOCK tant que la veille micro est active, libéré pendant les commandes et à l'arrêt du service.
- Réactivité : lectures audio plus courtes, hypothèses finales réduites à 8 alternatives et seuil de détection partielle abaissé ; délai d'attente du service Assistant réduit de 8 s à 2 s.
- Rappels : protection du traitement complet des commandes vocales ; une exception récupérable est enregistrée localement et ne doit plus fermer l'application. Le rapport partageable contient la pile d'appel, sans enregistrer la phrase prononcée.
- Limite : la compilation ne prouve pas la fiabilité réelle sur le POCO. À valider écran verrouillé, micro en veille et rappels courts. Un téléphone complètement éteint ne peut pas écouter un mot de réveil.


## Assistant agenda conversationnel — Senshinia 1.9.3 (27/12/2026)

- Clarification du besoin : « rappel » désigne un événement de l'agenda Android, avec un ou plusieurs préavis, et non le minuteur/rappel ponctuel Senshinia.
- Nouveau dialogue guidé : date, heure si nécessaire, titre, premier délai de notification, ajout facultatif d'autres délais, récapitulatif et confirmation explicite avant création.
- Accepte plusieurs préavis prononcés ensemble ou ajoutés successivement ; « non » termine la liste, « oui » demande un délai supplémentaire, « annule » abandonne sans rien écrire.
- L'enregistrement utilise le calendrier Google modifiable et la prise en charge existante des préavis natifs et supplémentaires Senshinia.
- À valider sur téléphone : enchaînement vocal complet, permissions Agenda, notifications et plusieurs préavis.


## 2027-01-01 — cadrage refonte finale Senshinia

- Demande validée : reprendre strictement la direction visuelle des quatre écrans de maquette (Accueil, Téléphone, appel actif, Activité), fond bleu-noir et rouge signature ; création d'une nouvelle icône œil/orbe rouge futuriste.
- Périmètre ajouté : application Téléphone Android complète, notification des appels manqués, journal/favoris/contacts/SIM, écran entrant et actif, routage Bluetooth/haut-parleur/DTMF/attente/conférence selon capacités Telecom ; espace Messages SMS/MMS avec réception, envoi, lecture vocale et commande vocale ; accès SMS au 114 ; commande d'urgence vers la police et conservation du SOS existant ; fiabilisation du microphone, wake word et double appui écouteurs.
- Préservation impérative : toutes les fonctions antérieures restent obligatoires ; déplacer plutôt que supprimer.
- Diagnostic : l'état actuel ne déclare ni ACTION_DIAL/ROLE_DIALER/InCallService ni le parcours complet ROLE_SMS. L'application n'est donc pas encore un composeur ni une messagerie Android par défaut. SenshinCallScreeningService actuel est uniquement caller-ID/allow-all et n'est pas un InCallService.
- Contraintes Android : ROLE_DIALER exige ACTION_DIAL et InCallService avec interfaces entrante et en cours ; ROLE_SMS exige SENDTO, RESPOND_VIA_MESSAGE, SMS_DELIVER et WAP_PUSH_DELIVER. Les rôles seront demandés séparément et uniquement après validation.
- Micro : Vosk/AudioRecord et SpeechRecognizer se relaient déjà ; le défaut rapporté concerne l'absence de capture au premier essai. Optimiser les ACK de transfert, reprises bornées et observabilité sans prétendre contourner les règles Android/HyperOS.
- Branche : travail isolé sur feature/native-dialer-foundation, aucun changement sur android-native ni main. Aucun rôle système n'est demandé dans ce lot de cadrage.
- Étape suivante : implémenter l'identité visuelle et le nouveau shell de navigation, puis construire téléphone, appels et Messages avec tests dédiés. CI et tests sur POCO restent à effectuer.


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


## Durcissement SOS / téléphone 1.10.46 — 2 janvier 2027

- Centralisation de la liste des numéros d'urgence et de leur normalisation dans `EmergencyNumberPolicy`, utilisée à la fois par le routeur vocal et le module SOS/téléphone afin d'éviter les listes divergentes.
- Si `TelecomManager.placeCall` refuse un appel d'urgence alors que Senshinia détient ROLE_DIALER, ouverture du composeur sur le numéro exact en repli ; aucun double appel ni clic automatique dans ce repli. Si l'automatisation d'accessibilité est absente ou échoue lorsque Senshinia n'est pas le composeur par défaut, ouverture également du composeur exact au lieu d'abandonner.
- Le repli est explicitement un composeur préparé, pas une confirmation de connexion ou de réponse des secours.
- Tests unitaires purs couvrant les numéros reconnus, la normalisation et le rejet des numéros d'urgence comme contacts de test. Ces tests ne remplacent pas un essai Telecom/SIM/HyperOS sur appareil réel.
- La sélection ROLE_DIALER reste volontaire et réversible. Ne pas considérer le SOS validé matériellement avant tests contrôlés sur POCO X7 Pro ; aucun appel réel aux numéros d'urgence ne doit être effectué pour tester.


## Validation cohérence SOS 1.10.47 — 2 janvier 2027

- Dernière référence à l'ancienne liste locale des numéros d'urgence supprimée : le filtrage des contacts de confiance utilise désormais aussi `EmergencyNumberPolicy`.
- Les trois parcours de contact de test (appel, SMS et geste physique) utilisent la même validation stricte : numéro personnel avec au moins six chiffres, jamais un numéro d'urgence.
- CI à exécuter sur le commit ci-dessous. Les tests unitaires valident la politique de numérotation, pas le réseau mobile, le modem, l'interface HyperOS ni le routage Telecom réel.


## Anti-rebond SOS 1.10.48 — 2 janvier 2027

- Suppression du verrou SOS persistant de 30 secondes : il pouvait empêcher une seconde tentative légitime après un premier déclenchement qui n'aurait pas abouti.
- Remplacement par un anti-rebond en mémoire de 2,5 secondes basé sur l'horloge monotone Android. Il absorbe les doubles événements quasi simultanés, mais autorise une nouvelle tentative ensuite et après redémarrage du processus.
- Tests unitaires ajoutés pour vérifier la fenêtre courte et la possibilité de retenter.
- Cette modification n'est pas une preuve d'appel connecté ; la CI et les vérifications réelles du routage restent distinctes.


### Build validé 1.10.48 — 2 janvier 2027

- Source : commit `de957295d445fb057892060644d39ad5479cc724` sur `feature/native-dialer-foundation`.
- GitHub Actions run #804 `53258689179` : terminé avec succès ; `testDebugUnitTest` et `assembleDebug` réussis ; artefact téléversé.
- Artefact `senshin-ia-preview-debug-apk`, ID `18449238935`, archive SHA-256 `7838a592a2e6a3a7af60894e1c642c31621f91f8be0e3eb9a5be1132a83c5c92`.
- APK extrait et vérifié : `SenshinIA-Preview-1.10.48.apk`, 54 520 008 octets, SHA-256 `41b0996c5ea8b0f9a42cff6f5f6ef8e2688e292a79e51f35d68b4d074321aa9a`.
- Clé de signature privée de production absente : build Preview/debug uniquement.
- Tests unitaires incluent désormais la normalisation des numéros d'urgence, le rejet des numéros d'urgence pour les essais personnels et la possibilité de retenter le SOS après l'anti-rebond de 2,5 s.
- Non validé : radio/modem/SIM, réseau opérateur, rôle Téléphone HyperOS, appels entrants sur écran verrouillé, audio Bluetooth, connexion réelle aux secours. Ne pas utiliser un numéro d'urgence pour tester.
