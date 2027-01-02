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

## Candidat 1.10.43 — 2 janvier 2027

- Version `1.10.43` / code 111 sur `feature/native-dialer-foundation`.
- **Activité :** le correctif de défilement Enregistrements 1.10.42 est conservé sans modification.
- **Messages :** envoi SMS vocal direct via `SmsManager` après confirmation oui/non ; l'application Messages Android reste l'application par défaut et conserve les messages envoyés via le SMS Provider. Permission `SEND_SMS` demandée à l'envoi. Aucun `ROLE_SMS` ou accès `READ_SMS`. L'API ne permet pas l'envoi de conversations RCS.
- **Micro :** ne pas refondre le moteur vocal validé. Corriger uniquement la récupération d'un SpeechRecognizer indisponible, la remise à zéro après échec et le fait qu'un refus de permission Android ne soit plus enregistré comme micro manuellement désactivé.
- **Veille :** à la reprise de MainActivity, restaurer la notification/service de réveil uniquement si l'utilisateur l'a laissé actif, que Senshinia est l'assistant Android, que le modèle et la permission sont disponibles et qu'aucune session vocale/enregistrement n'est en cours.
- Aucun changement de rôle téléphone/SMS par défaut, aucune modification visuelle non demandée. `main` et `android-native` demeurent intacts.
- **Build vérifié :** GitHub Actions #791 / run `53252784626`, conclusion **success**, commit `24c7c0b9bb4451fbfd0d701c4cd16ce7dff0de35`. Tests unitaires, `assembleDebug` et téléversement de l'artefact Preview réussis.
- **APK Preview :** artefact `senshin-ia-preview-debug-apk`, ID `18446933409`, archive ZIP SHA-256 `eeb0b39c1c2fc32a8e1706a87b65b4ad2d112e787c2bcf85d1cf6540f927dcbc`. APK extraite `SenshinIA-Preview-1.10.43.apk`, 54 487 240 octets, SHA-256 `8cd6cb8ec4695e614c374bfe81d7e9aec284df6d443efb1678c8839dcd2ca066`. Archive et APK contrôlées ; intégrité ZIP sans erreur.
- **Release signée :** non produite : secrets privés de signature non configurés. La livraison est l'APK Preview/debug `fr.senshin.ia.preview`, signée avec la clé stable Preview du projet.
- **Validation appareil restante :** envoi réel avec SIM/réseau, présence dans Messages, reprise du réveil et micro restent à vérifier sur le POCO X7 Pro / HyperOS. La compilation ne prouve pas le comportement matériel. Aucun numéro d'urgence n'a été utilisé pour tester.

---


## État candidat 1.10.41 — 2 janvier 2027

- Branche `feature/native-dialer-foundation` uniquement ; `android-native` préservée.
- Version candidate mise à jour en `1.10.41` / code 109 pour installer l'APK Preview comme mise à jour de la précédente Preview.
- Assistant : œil = interrupteur micro ; « Afficher la conversation » déplie le fil et la saisie ; état actif après confirmation Android ; 2 reprises auto maximum et redémarrage du moteur avant la dernière ; TTS interrompu sur réactivation manuelle.
- Vosk/SpeechRecognizer : ne pas lancer le transfert si le modèle de veille n'est pas prêt ; ne pas relancer la veille sans modèle et permission.
- Réglages : sections avancées repliables (Spotify, sécurité/diagnostics) ; accès aux alertes plein écran Android.
- Téléphone : appels sortants avec écran InCall et notification persistante ; déclaration `USE_FULL_SCREEN_INTENT` ; routes audio vérifiées via Telecom ; fusion seulement si disponible.
- CI #772 / run `53248475582` : tests et compilation Preview réussis avant le bump ; le nouveau run après bump doit être validé avant partage de l'APK.
- Pas de demande `ROLE_DIALER`. Ne pas définir Senshinia comme téléphone par défaut avant tests physiques POCO : entrant, sortant, appels manqués, écran verrouillé, audio, attente, DTMF, double appel/fusion, SIM et redémarrage.
- La commande d'urgence dépend toujours du composeur Android/accessibilité ; aucun appel d'urgence réel n'est utilisé pour les essais.

---

## Correctifs Assistant / Téléphone — 2 janvier 2027 (candidat en validation)

- Travail uniquement sur `feature/native-dialer-foundation` ; branche stable `android-native` préservée.
- Assistant : œil central = interrupteur micro ; « Afficher la conversation » déplie l'historique et la saisie ; statut réel de démarrage et d'écoute ; 2 reprises auto maximum ; le moteur est réinitialisé avant la seconde reprise ; TTS coupé si l'utilisateur ouvre le micro.
- Correction Vosk → SpeechRecognizer : transfert micro uniquement si modèle de réveil prêt ; pas de reprise de veille sans modèle ni permission.
- Réglages : page raccourcie et sections avancées repliables ; raccourci spécial pour alertes plein écran des appels.
- Téléphone : appel sortant = ouverture InCall + notification persistante de secours ; alerte plein écran déclarée ; routes audio affichées selon disponibilités Telecom ; fusion possible uniquement si Telecom expose un appel fusionnable.
- `ROLE_DIALER` n'est pas demandé. Ne pas définir Senshinia par défaut avant tests physiques POCO X7 Pro / HyperOS : appels entrants, sortants, refus/réponse, appel manqué, écran verrouillé, audio, attente, DTMF, multi-appels/fusion, multi-SIM et redémarrage.
- Les commandes d'urgence existantes dépendent encore du composeur Android/accessibilité ; ne jamais annoncer qu'un appel d'urgence est garanti ni utiliser un numéro d'urgence pour test.
- Version Gradle toujours 1.10.40 / code 108 ; build final et artifact du dernier commit à vérifier avant bump.

---

## État de la livraison 1.10.40 — 1 janvier 2027

- Branche isolée : `feature/native-dialer-foundation`; `android-native` non modifiée.
- Version application mise à jour en `1.10.40` / code 108 afin de produire une mise à jour installable.
- Messages reste l'application native : suppression de l'écran SMS intégré, du receiver d'envoi, du rôle SMS, des permissions READ_SMS/SEND_SMS et des filtres ACTION_SENDTO côté Senshinia. Raccourcis et commande vocale ouvrent Messages ; un brouillon est passé via ACTION_SENDTO après confirmation, sans envoi direct par Senshinia.
- Récents relié au journal d'appels Android ; permission demandée au moment de l'ouverture, rappel depuis le numéro.
- Télécom : service InCall déclaré ; contrôleur pour états, réponse/refus, raccrochage, muet, audio, Bluetooth, attente, DTMF et notifications. RoleManager n'est pas activé automatiquement.
- Workflow modifié pour produire un APK Release signé sur la branche de validation en plus de l'APK Preview. Vérifier la réussite de la compilation, les tests et la présence de l'artefact Release avant distribution.
- Aucune validation physique POCO X7 Pro / HyperOS ; les fonctions du téléphone principal et les notifications manquées dépendent du rôle ROLE_DIALER et restent à tester avant activation.
- Conserver les fonctions précédentes (Spotify, agenda, rondes, notes, enregistrements, urgence, microphone et mot de réveil). N'effectuer aucun appel test vers les services d'urgence.

---

## Refonte visuelle et fondations Télécom — 1 janvier 2027

- Branche de travail : `feature/native-dialer-foundation`, indépendante de `android-native`.
- Maquette approuvée conservée comme référence visuelle : thème noir bleuté, cartes bleu nuit, rouge Senshinia, identité œil et cinq onglets.
- Accueil mis en cohérence avec la maquette et raccourci Messages ajouté ; l'espace Assistant utilise maintenant le fil de conversation écrit/vocal existant.
- Le clavier traite maintenant ACTION_DIAL et préremplit le numéro reçu.
- Les composants `SenshinInCallService`, `SenshinInCallActivity` et le récepteur des actions d'appel sont déclarés dans AndroidManifest. Les notifications entrantes et manquées du contrôleur Telecom sont ainsi raccordées au manifeste.
- Les appels sortants passent par Telecom seulement si ROLE_DIALER est déjà détenu ; repli sur le composeur Android sinon.
- **Aucune demande ni activation ROLE_DIALER.** L'historique complet, multi-appels, SMS/MMS et ROLE_SMS, commandes SMS vocales, microphone continu, compatibilité POCO X7 Pro/HyperOS et validation physique restent à faire.
- GitHub Actions run 53098157494 (#721) est en attente au moment de ce point de situation. Ne pas annoncer de build vert avant la conclusion réelle.

---

# État courant — refonte finale Senshinia (1 janvier 2027)

- **Statut :** cahier des charges validé par l'utilisateur ; développement en cours sur la branche isolée feature/native-dialer-foundation.
- **Référence visuelle :** quatre écrans de la maquette approuvée. Le thème noir/bleu nuit avec rouge Senshinia et la composition générale sont verrouillés.
- **Objectif produit :** téléphone principal Senshinia avec parité pratique du composeur natif, notifications d'appels manqués, contacts/favoris/récents/SIM/audio, espace Messages SMS/MMS, lecture/écriture vocale, urgence 17 + canal écrit 114, assistant toujours disponible autant que le système le permet.
- **Non-régression :** toutes les fonctions antérieures restent obligatoires ; déplacer plutôt que supprimer.
- **Rôles Android :** aucun changement de rôle demandé dans cette étape. ROLE_DIALER et ROLE_SMS restent bloqués jusqu'à implémentation complète et tests POCO X7 Pro / HyperOS.
- **Validation :** pas encore de version finale ; build et tests de cette nouvelle refonte non effectués. Aucune validation matérielle revendiquée.
- **Documents :** voir docs/SENSHINIA_FINAL_REDESIGN_SPEC.md et docs/SENSHINIA_NATIVE_DIALER_PLAN.md.
- **Branche stable :** android-native inchangée ; main inchangée.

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

## SenshinIA 1.10.23 — volume vocal à trois niveaux et priorité GPS (28 décembre 2026)

- **Version source :** 1.10.23 / `versionCode 91`, package Preview `fr.senshin.ia.preview`, branche `android-native` uniquement.
- **Commandes volume :** formulations naturelles pour augmenter ou diminuer le volume musical, avec trois intensités : léger (environ 7 % de l'échelle de volume), moyen (20 %) et fort (35 %), chaque palier appliquant au moins un cran.
- **Flux audio :** seul `AudioManager.STREAM_MUSIC` est réglé ; sonnerie, notification et appels restent inchangés. L'indicateur natif Android s'affiche.
- **Variantes :** « monte/baisse un peu le son », « augmente/diminue légèrement le volume », « monte/baisse le son », « augmente/diminue le volume », « monte/baisse beaucoup le son », « augmente/diminue énormément le volume », « plus fort », « moins fort » et équivalents sans nom de lecteur.
- **Retour GPS :** la réponse passe par `speakMusicReply` et le mécanisme existant `finishAfterWakeCommand`. Après la réponse vocale, SenshinIA ferme son activité et rend la main à l'application précédente (Waze lorsqu'il était utilisé). Les commandes suivantes/précédentes gardent le contrôle par sessions média Android.
- **Limite :** aucune fenêtre flottante/Picture-in-Picture n'est ajoutée dans cette version ; SenshinIA peut recouvrir brièvement Waze pendant l'écoute. L'écran d'autorisation initial Spotify App Remote peut apparaître tant que le consentement n'a pas été donné.
- **Préservation :** le pont Spotify App Remote 1.10.22, la bibliothèque privée, OAuth PKCE, cache chiffré, réveil, reconnaissance et alertes de ronde sont conservés.
- **Validation CI :** GitHub Actions #588 (run ID `52243726774`), commit source `232bf30a6bee455f29d9e6fe6f872482dc6616bc`, conclusion **success** ; compilation `assembleDebug` et téléversement de l'artefact réussis.
- **Artefact Preview :** ID `18030040637`, ZIP 26 831 005 octets ; SHA-256 ZIP `8965e1d50def5cbc9dd250901d7c8ee6bf7d737a8a9c045e079f7fdba9fd1601`.
- **APK :** 54 266 502 octets ; SHA-256 `908f7bbb5f9d81d716a08a58a8c4a24677b751fd858d3c46427e4aba676b0156`. Archive et APK validées par `unzip -t`, sans erreur ; fichier reconnu comme APK Android.
- **Release signée :** ignorée car les secrets privés de signature de production ne sont pas configurés.
- **Validation matérielle restante :** tester les commandes audio et le retour Waze sur POCO X7 Pro/HyperOS ; la CI ne valide pas le comportement sur téléphone.
- **Release signée :** non produite faute de secrets privés de signature ; cette livraison vise l'APK Preview/debug.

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

## SenshinIA 1.10.19 — intégration Spotify Premium et Waze (28 décembre 2026)

- **Source de vérité :** dépôt `casertalino83-sketch/Senshin-ia-`, branche `android-native` uniquement. Ne jamais modifier `main`. Lire ce fichier avant toute intervention ; consigner les décisions, commits, versions, builds et tests ici.
- **Gel vocal :** la reconnaissance, le réveil, le transfert micro et les sons sont hors périmètre et ne doivent pas être modifiés. Ne pas ajouter « Je t'écoute », de bip, ni toucher au son d'alerte de ronde.
- **Spotify :** compte Premium confirmé. L'intégration native utilise Spotify App Remote pour démarrer une playlist par URI. Une bibliothèque personnelle est synchronisée via Web API Authorization Code + PKCE, scope `playlist-read-private` (et collaboratif), sans client secret. Les jetons et le cache de bibliothèque sont chiffrés avec Android Keystore AES-GCM ; le jeton d'accès est renouvelé via refresh token. Les commandes « cherche une playlist X » et « lance/écoute/ mets ma playlist X » sont distinctes. Le rapprochement phonétique comprend notamment « Calme Jack and Ma/Me » vers « Calme jack hanma ». En cas d'ambiguïté, Senshin demande de préciser plutôt que de lancer une mauvaise playlist.
- **Configuration Spotify obligatoire avant utilisation :** dans Spotify for Developers, créer une application et renseigner son Client ID dans Paramètres > Spotify de Senshinia. Ajouter exactement l'URI `senshinia://spotify/callback` dans les Redirect URIs et ajouter le package Android de la préversion `fr.senshin.ia.preview` ainsi que le fingerprint SHA-1/SHA-256 affiché dans le workflow GitHub Actions. Ensuite, dans Senshinia, « Connecter Spotify pour la première fois », autoriser l'accès, puis synchroniser. Le Client ID n'est pas secret et aucun mot de passe/token n'est commité. Sans ce paramétrage utilisateur, la bibliothèque personnelle ne peut pas être récupérée et l'App Remote ne peut pas s'autoriser.
- **Catalogue Spotify :** neuf URI utilisateur sont dans `docs/SPOTIFY_PERSONAL_PLAYLISTS.md`. Les IDs sont associés aux titres à partir de la synchronisation authentifiée, jamais par supposition de l'ordre des messages/captures. Les captures montrent Déprime, Calme jack hanma, Mission, Voiture, Chant chrétien, Classique Hannibal, Sport 2026, Musiques du moment et DBZ. Distinguer « Prier avec Jésus » en playlist de l'entrée livre audio homonyme.
- **Waze :** Waze est le GPS par défaut. Les formulations GPS/itinéraire/navigue/emmène/conduis/va vers ouvrent Waze ; Maison/Travail utilisent les favoris Waze ; Avenue 83 est normalisée vers Avenue 83, La Valette-du-Var. Google Maps n'est choisi que si l'utilisateur le demande explicitement. Les liens Waze officiels ouvrent la recherche ou lancent un favori. Voir `docs/WAZE_VOICE_COMMANDS.md`.
- **Version :** `1.10.19` / `versionCode 87`. Les modifications applicatives sont faites dans `MainActivity.kt`, `SenshinDeviceActions.kt` inchangé pour l'instant, `SpotifyPersonalLibrary.kt`, `SpotifyRemotePlayback.kt`, `AndroidManifest.xml`, Gradle et workflow CI. Aucun test matériel POCO n'est revendiqué avant validation sur téléphone.
- **Build :** GitHub Actions télécharge le SDK Spotify App Remote officiel 0.8.0 puis lance `assembleDebug`. La CI affiche les empreintes SHA-1/SHA-256 du certificat de préversion. La première synchronisation Spotify requiert le Client ID de l'utilisateur.
- **Prochaine action :** attendre la compilation 1.10.19, corriger tout échec, récupérer et vérifier l'APK. Après installation, l'utilisateur doit créer/configurer son Spotify Client ID dans le Developer Dashboard et autoriser son compte. Vérifier ensuite que les neuf URI correspondent aux titres exacts de sa bibliothèque. Tester Waze en recherche, Maison/Travail et Avenue 83 ; ne jamais utiliser un véritable appel de secours comme test.
- **Continuité :** garder ce fichier comme point de reprise unique. Dans un nouveau chat : « Reprends SenshinIA depuis SENSHINIA_START_HERE.md, branche android-native. Lis la dernière section, vérifie le dernier commit et la dernière CI. Ne modifie jamais main et ne touche pas à la reconnaissance vocale. »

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

## Correctif compilation 1.10.2 — pause d'urgence seulement (27 décembre 2026)

La méthode `pauseAllActiveMedia` est conservée uniquement pour `EmergencySupport` (urgence réelle ou test physique), afin de ne pas rompre cette sécurité. Elle n'est reliée ni au microphone de veille, ni au speech recognizer, ni à la fin de la voix TTS. La pause automatique quand quelqu'un parle reste supprimée.

## Senshinia 1.10.2 — modifications source (27 décembre 2026)

- Agenda : compte Google forcé à `casertalino83@gmail.com`, sans sélection vocale multi-comptes. L'agenda du jour utilise le même filtre.
- Pause automatique par détection de voix, début de parole et après TTS supprimée. Les commandes manuelles de lecture restent indépendantes.
- Réveil : micro du téléphone exclusivement, pas de réinitialisation de flux par surveillance Bluetooth ; RMS seulement pour diagnostic écran éteint. Test matériel restant.
- Nouvel onglet Audio intégré pour lister, lire, supprimer et démarrer/arrêter les enregistrements.
- Version 1.10.2 / versionCode 70. Compilation et tests POCO à effectuer.

## CI 1.10.1 — compilation preview réussie (27 décembre 2026)

- Commit source compilé : `eb416147fc8b041507b069f2d04a7302a3a8b22a`.
- GitHub Actions : exécution #461, run ID `52067802250`, conclusion `success`.
- `assembleDebug` et téléversement de l'APK preview réussis.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17958588495`, 26 591 921 octets (archive ZIP).
- APK extraite : 54 036 774 octets ; SHA-256 `376b8d4312ec07f0c45f25a279463e6303e2475150d567efccfcd5f3999f0e04`.
- Release signée ignorée : secrets privés de signature non configurés.
- Limite : compilation vérifiée ; aucun essai physique POCO X7 Pro/HyperOS n'est revendiqué.

---

## Senshinia 1.10.1 — correctifs source (27 décembre 2026)

- Dictaphone : remplacement du lancement OEM sans capture par SenshinRecorderService/MediaRecorder en premier plan ; enregistrement dans Musique/Senshinia, notification Arrêter, arrêt via double appui.
- Écran verrouillé : l'AudioRecord n'est plus arrêté/réinitialisé à SCREEN_OFF/SCREEN_ON ; lecture non bloquante, PARTIAL_WAKE_LOCK conservé.
- Pause vocale : profil Bluetooth unique et exact accepté même si AudioManager omet le sink HyperOS ; les sorties multiples restent bloquées, seuil VAD ajusté.
- Agenda : ajout d'une sélection mémorisée du calendrier Google quand plusieurs destinations sont disponibles. Commandes « liste mes agendas » et « utilise l'agenda [nom] ». La photo promise reste à comparer pour confirmer le calendrier cible.
- Version 1.10.1 / versionCode 69. CI et tests sur POCO X7 Pro à faire ; aucun test matériel n'est revendiqué.

## BLOCAGE DE TERRAIN — RETOUR UTILISATEUR (27 DÉCEMBRE 2026)

Après les correctifs regroupés sous 1.10.0, l'utilisateur confirme les échecs suivants : agenda toujours incorrect/non opérationnel (capture de l'agenda cible à venir), pause automatique toujours inactive lorsqu'une voix est entendue, mot de réveil fonctionnel écran allumé mais pas écran éteint, Dictaphone qui s'ouvre sans commencer l'enregistrement.

Ces quatre résultats remplacent tout statut optimiste déduit de la compilation. Aucun de ces comportements ne doit être indiqué comme corrigé ou validé.

Diagnostic source immédiat :
- Agenda : la méthode d'insertion cible un calendrier Google visible, modifiable et synchronisé. Attendre la capture de l'agenda attendu avant de modifier le ciblage.
- Pause : l'envoi de MEDIA_PAUSE est conditionné à la validation stricte d'une seule sortie Bluetooth et de l'alias exact « écouteurs sport ». Lire le diagnostic de notification après détection vocale.
- Réveil : malgré le service microphone au premier plan, le verrou CPU partiel et le rafraîchissement AudioRecord écran ON/OFF, l'échec écran éteint est confirmé par l'utilisateur. Exploiter le RMS indiqué dans la notification et les journaux avant de choisir un nouveau mécanisme.
- Dictaphone : MainActivity ouvre encore l'application OEM puis compte sur EmergencyKeyAccessibilityService pour cliquer sur Enregistrer. SenshinRecorderService existe dans le dépôt, mais n'est ni enregistré dans le manifeste ni appelé par le flux actuel.

Prochaine action : intégrer la capture d'agenda, puis corriger et regrouper les quatre flux en distinguant codé, compilé, vérifié par CI et testé physiquement. Aucun APK n'est demandé ou produit dans ce diagnostic.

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

## Senshinia 1.9.4 — correctif Dictaphone et contrôle vocal (27 décembre 2026)

- **Version prévue :** 1.9.4 / `versionCode 62`, branche `android-native`.
- **Agenda :** parcours vocal 1.9.3 conservé : date/heure, titre, plusieurs préavis et confirmation avant écriture Google Agenda.
- **Dictaphone :** ouverture de l'application native par `RECORD_SOUND_ACTION`; veille Vosk suspendue pendant le TTS puis relancée 900 ms après l'ouverture du Dictaphone si le mode réveil est activé.
- **Arrêt vocal :** « Senshin, arrête l'enregistrement » ou « Senshin » puis commande d'arrêt dans les 8 secondes. Aucune fenêtre de conversation ne vient recouvrir l'enregistreur.
- **Action d'arrêt :** envoi de l'action Arrêter de la notification active du Dictaphone ; repli par clic du bouton Arrêter visible via le service d'accessibilité. Un envoi d'action n'est pas une preuve de finalisation du fichier.
- **Démarrage :** le service d'accessibilité recherche et clique un bouton Record/Enregistrer accessible dans l'application native ; il vérifie d'abord qu'un bouton Stop n'est pas déjà visible. Il arrête ses essais après huit tentatives.
- **Prérequis :** service d'accessibilité Senshinia activé. Pour l'arrêt par notification, l'accès aux notifications doit être accordé ; le clic d'écran constitue le repli si l'application est au premier plan.
- **Limites à tester :** le Dictaphone Xiaomi peut ne pas exposer les boutons dans son arbre d'accessibilité ; HyperOS peut refuser l'accès simultané au micro entre le Dictaphone et Vosk. Dans ces cas, l'action auto peut être indisponible et il faudra arrêter depuis la notification ou l'interface.
- **Validation :** compilation CI à effectuer après commit ; aucun test matériel POCO X7 Pro revendiqué avant retour réel.
- **Signature :** APK preview/debug uniquement tant que les secrets privés de signature release ne sont pas configurés.
- **Branches :** `android-native` uniquement ; `main` demeure à `f3597ed4daebb8866c05679fe4790ec7d1055314`.

# Senshinia — état du projet

## Travail source après 1.9.1 — en cours de validation (26 décembre 2026)

- Dernier changement source : commit `9d480d007ac6bd77e4916092dc572b90cfcb72d6` sur `android-native`.
- `SenshinBluetoothProfile.kt` identifie le casque via la liste Bluetooth des appareils appairés, puis conserve uniquement une empreinte SHA-256 de son adresse matérielle. L'adresse brute n'est jamais stockée.
- `AudioDeviceInfo.address` n'est pas utilisé comme identifiant : Android indique que cette valeur peut être anonymisée par l'audio server natif.
- L'enregistrement exige une seule sortie audio Bluetooth active et un seul appareil appairé portant ce nom. La vérification à l'usage échoue volontairement dès qu'une autre sortie Bluetooth est connectée, ou si plusieurs appareils appairés partagent le même nom.
- Les anciens profils enregistrés par nom sont migrés seulement si Android identifie sans ambiguïté un seul appareil appairé correspondant.
- Permission : `BLUETOOTH_CONNECT` sur Android 12+ ; permission historique `BLUETOOTH` déclarée jusqu'à Android 11.
- **Statut :** code source modifié ; version affichée toujours 1.9.1 / versionCode 59. CI GitHub Actions **#435** réussie (`assembleDebug` + upload). Artefact preview `17935477298`, ZIP 26 540 227 octets, SHA-256 `ebb316f28f1fd313ff5524a730f110d2886779360b27a8573794ec7603b88e27`. Release signée ignorée faute de secrets privés. Aucun essai POCO X7 Pro/HyperOS revendiqué.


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

- **Spotify :** reconnaissance de commandes vocales de playlist élargie. Senshinia vérifie la prise en charge de MEDIA_PLAY_FROM_SEARCH par Spotify ; en l'absence de gestionnaire, elle tente la recherche Spotify, puis ouvre l'application. Le lancement automatique d'une playlist par nom libre n'est pas garanti sans Spotify App Remote et Client ID autorisé. Un lien/URI de playlist exact reste la voie directe.
- **Waze :** lancement par `waze://` puis repli sur le lien HTTPS officiel, sans imposer `setPackage("com.waze")`. Destination envoyée séparément de la commande vocale.
- **Rappels personnels :** prise en charge de « rappelle-moi dans 10 minutes », d'une heure ou d'un jour ; annulation possible ; résultat de programmation vérifié ; avertissement si les notifications Android sont désactivées.
- **Rappels d'agenda :** conservation de plusieurs alertes demandées et correction du parseur d'heure pour qu'un décalage d'alerte (par exemple « 1 heure avant ») ne soit pas interprété comme l'heure du rendez-vous.
- **Validation :** build CI à lancer ; test réel sur POCO X7 Pro toujours requis. Ne pas considérer les intégrations comme validées sur appareil avant ces essais.
- **Version :** 1.8.9 / versionCode 57.


## Senshinia 1.8.8 — intégrations vocales et agenda (22 décembre 2026)

- **Spotify :** « lance ma playlist [nom] » ouvre directement les résultats Spotify pour ce nom. Un lien ou URI exact de playlist ouvre cette playlist. La commande par nom envoie à Spotify l'intention Android MEDIA_PLAY_FROM_SEARCH (type playlist) pour demander la recherche et la lecture ; si Spotify ne la prend pas en charge, Senshinia ouvre sa recherche en repli. Un URI/lien exact ouvre la playlist.
- **Waze :** « navigue sur Waze vers [lieu] », « ouvre Waze vers [lieu] » ou « navigue vers [lieu] avec Waze » transmet la destination via les liens profonds officiels Waze. Les commandes sans choix Waze conservent Google Maps.
- **Agenda :** création directe via Calendar Provider Android dans un calendrier visible et modifiable, avec alertes multiples (10/15/30/45 min, 1 h, 1 jour ou durées dites à voix haute). Par défaut : 15 minutes avant ; « sans rappel » désactive l'alerte. Nécessite READ_CALENDAR et WRITE_CALENDAR. Respect du nombre maximal d'alertes autorisé par le calendrier.
- **Repli :** si les permissions, le calendrier ou le fournisseur refusent l'écriture, Senshinia ouvre le formulaire d'agenda et dit clairement que l'enregistrement automatique n'a pas été effectué.
- **Téléphone :** aucune interface d'appel personnalisée réintroduite ; Android garde la gestion des appels.
- **Version :** 1.8.8 / versionCode 56. Build CI et vérification sur POCO X7 Pro à effectuer après push.


Dernière mise à jour : 22 décembre 2026 — chantier 1.8.7, CI en attente.

## État actuel — 1.8.7

- Senshinia reste l'assistant Android ; aucun rôle Téléphone n'est demandé.
- L'application Téléphone préinstallée gère l'interface d'appel, les appels entrants et l'audio.
- Les commandes vocales d'appel aux contacts restent disponibles avec confirmation « oui/non ».
- Pour les numéros d'urgence 17/112/15/18, la confirmation vocale dans Senshinia est suivie du composeur Android prérempli et d'une validation finale à l'écran exigée par Android pour une application tierce non composeur par défaut.
- Suppression du composeur Senshinia, de son écran d'appel, de son service InCall, de l'onglet Téléphone et des raccourcis d'appel manuels dans Paramètres.
- Le mode urgence, les contacts chiffrés, SMS/GPS, SMS au 114, déclencheur Volume + et réveil « Senshin » sont conservés.
- Aucun haut-parleur n'est imposé ; la TTS d'appel n'est plus utilisée.
- La CI 1.8.6 (#50997960637) est réussie. La CI 1.8.7 et les tests physiques POCO X7 Pro restent à faire.

## Source de vérité
- Dépôt : https://github.com/casertalino83-sketch/Senshin-ia-
- Branche Android native : `android-native`
- Ne pas modifier `main` pour les fonctions Android.
- Toujours repartir du dernier commit de `android-native`.
- Après chaque changement : lancer le workflow Android, lire les journaux, corriger tout échec, vérifier l'APK et actualiser ce fichier ainsi que le README.

## Builds précédents (historique)
- Version de travail : **1.8.5** (versionCode 53) ; préavis maximum 30 min, conservation des contacts chiffrés au démarrage, démarrage plus robuste, préparation directe du test physique vers Mamie et libellés TTS honnêtes sur la lecture locale.
- Build preview 1.8.5 : CI #50990204544 réussie ; commit de code `664df40bcc02dc6adaa9501bba13d823e2981276` ; APK 54 003 734 octets ; SHA-256 `06eb1aecbf6aa59cf0ec0244d37924757be9d59879034dcbfdfdfcd71ffe5202`.
- Artefact ZIP `17518536233`, 26 556 777 octets ; SHA-256 `aef9a6dfce3b240b11b00ac6761a23e956f6596af84aa759f4d67f515540b513`.
- Run CI : https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50990204544
- APK extraite, archive ZIP valide, manifeste Android présent ; classes SenshinRecognitionService, SenshinInCallService, SenshinCallActivity, SenshiniaApplication, SenshinCrashDiagnosticsCard, RoundAlarmReceiver, OneShotReminderReceiver et SenshinNotificationAudio retrouvées dans les DEX. Aucun essai matériel POCO revendiqué.
- Build preview 1.8.4 : CI #50986397056 réussie ; commit de code `fd949ee0b3e99e8e16f6198193733b4a51cfbb57` ; APK 53 987 350 octets ; SHA-256 `e227935ac8c5fc216d766d39517c84629b0e0821fa4e78672f189e3c831e4ff3`.
- Artefact ZIP `17516777148`, 26 556 894 octets ; SHA-256 `ba8119054c1a87f3aaf26361711363afdf1db8cf618ac8a70a60bcbb7147e046`.
- Run CI : https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50986397056
- Build preview 1.8.3 : CI #50976233735 réussie ; commit de code `c13d6ace0e4bf8f764129c5b923bd0f4f4f5088d` ; APK 53 970 914 octets ; SHA-256 `4f98a104761dfb00e61c06d2fad71136231e67d94af77748d5a25f453fcad2e9`.
- Artefact ZIP `17512584221`, 26 535 054 octets ; SHA-256 `9e012aaeca388c4921fddfa9c39da143ab2beea64e06ac16de21621efc203378`.
- Run CI : https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50976233735
- Historique précédent : version preview 1.8.3, CI #50976233735 réussie.
- APK preview : 53 970 385 octets ; SHA-256 `cb2c6b77d1390c578ff1c034342844c68f609aec38efdf6e6b20ad846899092e` ; archive et manifeste vérifiés.
- Artefact ZIP CI : 26 527 574 octets ; SHA-256 `81f64c47a6d09314e56645b6f84509ba6f9143e3a895b10ee0772d88ec78986b` ; ID `17510201986`.
- `versionCode` : **53**
- Variante de test : `fr.senshin.ia.preview`
- CI : workflow `.github/workflows/android.yml`, déclenché sur chaque push à `android-native`.

## Correctifs 1.8.5 — CI réussie, essais matériels en attente

- **Préavis de ronde :** presets 0/5/10/15/20/25/30 minutes uniquement ; toujours inférieur à l'intervalle réel. La cadence ne bouge pas. Les anciennes valeurs 45/60 de la 1.8.4 sont migrées vers le preset valide le plus haut (30 si intervalle ≥31) lors de la reprise du planning.
- **Contacts :** retrait du nettoyage `LaunchedEffect(Unit)` qui supprimait `contacts_gcm`, `personal_contacts_gcm` et les anciennes préférences trust à chaque ouverture. Les données sauvegardées ne sont plus supprimées à chaque démarrage.
- **Démarrage :** exceptions de lancement du service écouteurs et restauration du rappel ponctuel journalisées sans faire échouer le démarrage de l'écran principal ; erreurs de restauration du planning affichées dans l'état Senshinia.
- **Test Mamie :** bouton dédié dans le panneau Urgences. Il arme un seul maintien Volume + de cinq secondes vers le numéro enregistré de Mamie, après confirmation et uniquement si le rôle Téléphone `ROLE_DIALER` est détenu. Il envoie le SMS marqué TEST et désarme après le geste ; aucun numéro de secours n'est accepté.
- **Téléphone par défaut :** si Senshinia a perdu `ROLE_DIALER`, le panneau propose de redemander ce rôle via Android. Après installation de l'APK preview, vérifier/réactiver explicitement ce rôle si nécessaire ; le rôle n'est pas garanti par la compilation.
- **Annonce TTS :** libellés corrigés : la lecture est locale sur le haut-parleur ; le système ne confirme pas que la personne distante l'entend. Les APIs publiques `InCallService` contrôlent la route audio et le mute, pas l'injection audio numérique directe dans le flux montant.
- **ChatGPT :** ouverture native avec repli navigateur si l'application n'est pas lançable. Les plantages de ChatGPT restent hors de portée du rapport de crash Senshinia ; les plantages Senshinia non interceptés sont partageables depuis Paramètres > Stabilité.
- CI #50990204544 de 1.8.5 réussie ; preview APK extraite et vérifiée. Les essais POCO X7 Pro/HyperOS restent obligatoires.

## Correctifs 1.8.3 — à vérifier sur POCO X7 Pro
## Correctifs 1.8.4 — compilation réussie, validations POCO encore requises

- **Rondes :** préavis en presets 0/5/10/15/20/25/30/45/60 min, borné à moins que l'intervalle réel. Le calcul du déclenchement reste heure cible moins préavis ; l'intervalle des rondes ne bouge pas. Changer le préavis alors que le planning est actif reprogramme la prochaine alarme. Le dernier rappel de plage conserve son préavis.
- **Ronde ponctuelle :** une phrase « fais une ronde dans X minutes » crée un unique rappel OneShotReminderReceiver et ne touche pas au planning répétitif.
- **Test d'urgence :** EmergencyContactsConfig comprend grand-mère ; le test vocal résout Mamie/Mémé/Grand-mère. Armement du test physique et appel test vocal refusés si Senshinia ne détient pas ROLE_DIALER ; si ce rôle est perdu, le test n'appelle pas depuis un composeur externe.
- **Téléphone entrant :** canal haute importance distinct, CallStyle et intention plein écran ; l'activité ne se lance plus arbitrairement depuis onCallAdded en arrière-plan, elle répond à onBringToForeground et la notification sert de repli.
- **Annonce TTS :** l'appel attend le changement effectif vers l'endpoint haut-parleur (API 34+) ou l'état CallAudioState (API antérieur) avant le TTS. Si la route n'est pas confirmée sous quatre secondes, le message n'est pas lu. Le routage haut-parleur ne garantit pas que le correspondant entendra l'annonce : le son peut devoir être capté acoustiquement par le microphone et Android ne donne pas aux applications tierces le droit de capturer le flux montant numérique.
- **Stabilité :** nouveau SenshiniaApplication écrit un rapport privé et expurgé du dernier plantage non intercepté ; SenshinCrashDiagnosticsCard peut le partager. Cela ne capture pas les plantages ChatGPT, ANR ou crash natifs.
- **Build :** CI #50986397056 réussie ; APK 53 987 350 octets et SHA-256 documenté. Artefact ZIP testé, manifeste Android présent ; classes SenshinInCallService, SenshinCallActivity, SenshinCrashDiagnosticsCard, SenshiniaApplication, CallEndpoint, RoundAlarmReceiver et OneShotReminderReceiver retrouvées dans les DEX.
- **Tests matériels obligatoires :** confirmer rôle Téléphone après mise à jour preview, appel entrant de Mamie, sortie haut-parleur entendue par Mamie, test physique Volume + uniquement avec destinataire personnel armé ; confirmer son des rappels média bas / Notifications haut. CI ne simule pas opérateur, micro, routage audio ou HyperOS.


- Diagnostic du blocage après sélection de Senshinia comme assistant : `voice_interaction_service.xml` ne déclarait pas `android:recognitionService`. La documentation AOSP indique que cet attribut est obligatoire et que son absence peut amener Android à réinitialiser l'assistant actif. Ajout de `SenshinRecognitionService`, déclaré dans le manifeste avec `BIND_SPEECH_RECOGNITION` et ses métadonnées XML.
- `SenshinRecognitionService` relaie les requêtes vers le moteur vocal système externe configuré, sans boucle vers lui-même.
- `SenshinVoiceInteractionService` est publié dès `onCreate`, marque l'état opérationnel uniquement après `onReady`, puis le mot de réveil attend jusqu'à huit secondes le rattachement système au lieu de déclarer immédiatement Senshinia inactive.
- `SenshinNotificationAudio` utilise `AudioAttributes.USAGE_NOTIFICATION` avec le son système des notifications. Le canal des rappels ponctuels est migré vers `senshin_one_shot_v2` ; les alertes ponctuelles liées aux écouteurs utilisent un canal sonore distinct. Les canaux de ronde et d'urgence utilisaient déjà `USAGE_NOTIFICATION`. Les notifications persistantes du réveil et des appels restent silencieuses.
- CI 1.8.3 : réussite vérifiée ; APK extraite, archive ZIP valide, manifeste présent et classes `SenshinRecognitionService` / `SenshinNotificationAudio` retrouvées dans le DEX. Essai matériel POCO X7 Pro encore requis.

## Derniers retours matériels — 22 décembre 2026

- Écouteurs — dernier retour matériel utilisateur : **double-appui fonctionnel ; maintien long d'urgence non fonctionnel**. Décision 1.8.1 : retiré du scénario d'urgence. Le double-appui reste réservé à l'ouverture de Senshin.
- Décision 1.8.1 : le maintien long des écouteurs n'est plus un déclencheur d'urgence ; `HeadsetButtonService` conserve les actions courtes/double-appui pour ouvrir Senshin. Le service d'accessibilité est dédié à Volume + du téléphone pendant cinq secondes. Ce geste reste à tester physiquement sur le POCO.
- Le service d'accessibilité Senshinia doit être activé manuellement pour Volume +. Android n'a qu'un filtre d'accessibilité des touches à la fois ; une autre application qui filtre les touches peut empêcher Senshinia de recevoir l'événement. Test physique POCO requis.
- Paramètres > Urgences conserve maintenant un historique horodaté des 12 derniers événements, pour distinguer les événements vus par `HeadsetButtonService` de ceux vus par `AccessibilityService`.
- Mot de réveil « Senshin » : 1.8.1 ajoute une détection sur segments partiels stables, 20 alternatives Vosk et plus de 500 graphies phonétiques générées ; 1.8.2 ne laisse passer sans score que les transcriptions vues dans les captures (« sunshine », « la sunshine », « scène chine », « une Chine »). Les autres graphies générées demandent un score Vosk élevé. L'accusé d'ouverture n'est envoyé qu'après `onReadyForSpeech` ; le micro doit être réellement prêt. Test POCO encore obligatoire.
- Le double-clic écouteurs ouvre Senshin. Le maintien long écouteurs n'est plus un geste d'urgence ; le seul maintien physique d'urgence est Volume + du téléphone pendant cinq secondes.
- **Urgence 1.8.1 :** maintien Volume + du téléphone pendant cinq secondes via Accessibilité ; le volume continue de fonctionner normalement. Le maintien long écouteurs ne déclenche plus l'urgence. Le double-appui écouteurs ouvre Senshin.
- **Appel au 17 :** Senshinia tente l'appel via Android, mais ne peut pas confirmer le décroché ni parler automatiquement pendant la sonnerie. Aucun délai fixe de 10/15 secondes ni TTS automatique.
- **SMS au 114 :** en mode urgence silencieuse, un SMS explique le danger, l'impossibilité d'utiliser le téléphone et de répondre, ajoute la position si disponible et précise qu'une tentative d'appel au 17 a été lancée. Une notification indique si Android a accepté la demande SMS ; ce n'est pas une confirmation de réception ni d'intervention. Le 114 est le service d'urgence par écrit notamment destiné aux personnes sourdes, malentendantes ou aphasiques ; les agents peuvent demander des précisions.
- **Historique des builds :** 1.8.0 run #344 réussi après correction de `forceVoiceStartRequest` ; 1.8.1 run #346 réussi avec les correctifs d'urgence téléphone, SMS 114 et accusé microphone ; 1.8.2 run #347 réussi après corrections de libellés et de filtrage phonétique.
- **Sécurité :** avant un essai de Volume +, armer le test ponctuel vers un numéro personnel et vérifier vocalement qu'il est actif. Sans test armé, le maintien Volume + cinq secondes lance le vrai scénario d'urgence. Ne jamais tester avec le 17 ou le 114.

## Téléphone personnalisé — ancien historique, retiré en 1.8.7
Les composants ci-dessous décrivent les versions antérieures et ne sont plus présents dans le code actif. En 1.8.7, l'application Téléphone Android native gère l'interface et l'audio ; les appels vocaux ordinaires sont lancés par Android Telecom.
- `SenshinInCallService` et `SenshinCallActivity` gèrent l'interface d'appel entrant/en cours : répondre, refuser, raccrocher, muet, haut-parleur, Bluetooth lorsqu'il est disponible, pause, durée et DTMF. Une notification persistante affiche le contact et le chronomètre, ouvre directement l'écran d'appel, et propose haut-parleur / micro / raccrocher. Elle est republiée lorsqu'elle est supprimée pendant un appel actif.
- Onglet `Rondes` : état actif/arrêté, horaires enregistrés, fréquence, prochaine alerte, activation et arrêt manuels. Valeurs initiales sur une nouvelle installation : 08:00–20:00, toutes les 60 minutes. Le planning ne redémarre pas seul le lendemain.
- `HeadsetButtonService.kt` conserve les appuis courts et le double-appui pour ouvrir Senshin ; le maintien long casque ne déclenche plus l'urgence depuis 1.8.1. Le raccourci urgence est désormais Volume + téléphone pendant cinq secondes.
- Le nom du correspondant est résolu via ContactsContract PhoneLookup ; le numéro s'affiche dessous.
- Le composeur donne accès à la recherche et la sélection de contacts par nom et numéro.
- L'utilisateur doit accorder le rôle Android ROLE_DIALER pour que Senshinia remplace l'écran Téléphone système.
- Les appels vocaux exigent une confirmation : un « oui » isolé valide, « non » annule. Le code examine les alternatives du SpeechRecognizer et utilise des callbacks actualisés.
- CALL_PHONE est nécessaire pour passer un appel depuis l'application ; READ_CONTACTS pour trouver les noms.

## Assistant vocal et limites
- Les commandes locales existantes couvrent les notes de service, la lecture/recherche de notes, les rondes, l'heure, la date, les contacts, les appels et quelques commandes d'application.
- Il n'y a pas de moteur d'IA conversationnelle distant configuré. Ne jamais prétendre qu'il répond à toutes les questions : cela exige un backend sécurisé, une API et une clé gardée côté serveur, jamais intégrée à l'APK.
- Le mot de réveil local reste distinct du bouton de parole et du raccourci assistant Android. Tester sur POCO/HyperOS.

## Vérifications après compilation
1. **CI 1.8.2 vérifiée :** workflow #347 réussi, APK `senshin-ia-preview-debug-apk` produite, extraite et vérifiée. Release signée ignorée faute de secrets privés.
2. Vérifier que l'application Téléphone préinstallée est l'application par défaut dans Android.
3. Autoriser Contacts, puis appeler un contact enregistré par commande vocale et confirmer « oui ».
4. Tester « appelle [contact] », attendre la confirmation et répondre uniquement « oui ».
5. Tester également « non », appels entrants, répondre/refuser/raccrocher, haut-parleur, Bluetooth si disponible, muet, pause, DTMF et notification d'appel après retour à l'accueil ou suppression.
6. Si un comportement échoue, noter le modèle, la version Android/HyperOS et le message observé.

## Continuité
- Ne pas repartir d'un zip PWA ou de la branche `main`.
- Ne jamais annoncer une compilation réussie sans vérifier le dernier workflow.
- Ne pas annoncer Senshinia comme téléphone par défaut avant validation du rôle Android et du test matériel.
- À chaque commit, actualiser la version, le commit et les résultats CI dans ce fichier.


## Demandes et correctifs 1.2.0 — travail vocal en cours
- Dernier point de départ : branche `android-native`, commit parent `cffe1a8a76a888f3529353cd7072880e87ac54cb` (version 1.1.9, build CI réussi).
- Routage explicite : forces de l'ordre / police nationale / gendarmerie / « appelle la police » vers le 17 ; police municipale vers le contact municipal enregistré ; pompiers 18, SAMU 15, urgences européennes 112.
- La recherche municipale ne doit jamais retomber silencieusement sur le contact national ou sur un autre contact ressemblant.
- Écoute Android : ne plus imposer la reconnaissance hors ligne ; demander des hypothèses supplémentaires et un délai de fin de phrase plus tolérant.
- À tester impérativement sur POCO : mot de réveil « Senshin », dictée dans une pièce calme puis bruyante, appels vers 17 et vers le contact municipal. Le code ne peut pas mesurer la sensibilité réelle du micro sans essai physique.
- La réponse « oui » seule doit confirmer un appel ; « non » annule.


## Version 1.3.0 — mains libres prioritaire et IA locale
- Point de départ : commit `2fe070c88681bb62ee01b715fc1a8065e07da00b`, version 1.2.0 ; la CI échouait sur le type mixte du contact municipal.
- Correction du type de contact municipal par normalisation en paire (numéro, nom).
- Suppression du reset de `wake_word_enabled` et de l'arrêt du détecteur dans `MainActivity.onCreate` : le choix du mode mains libres reste persistant après ouverture/fermeture de l'application.
- Dictée : recours au SpeechRecognizer Android configuré, davantage d'hypothèses et transcription partielle affichée.
- Ajout des commandes vocales pour intervalle de rondes, avance, heure de la prochaine ronde, décalage de la prochaine ronde et rappels ponctuels.
- Ajout Gemini Nano via ML Kit Prompt API 1.0.0 / Android AICore. IA locale sans serveur, clé API ou facturation par requête ; le modèle se télécharge uniquement sur un réseau non facturé.
- Limite : compatibilité documentée POCO X7 Pro, mais AICore/HyperOS et démarrage mains libres restent à tester sur l'appareil réel.
- Le modèle IA répond aux questions ; il ne déclenche jamais directement un appel ou une action de service.
- Continuité : voir `.senshinia/CONTINUITY.md`. Ce fichier est hors de l'application, non embarqué dans l'APK ; le dépôt public n'est pas un espace privé.


## Version 1.3.1 — derniers ajustements mains libres
- Démarrage du service de commandes des écouteurs chaque fois qu'Android active le service Assistant Senshinia, afin de le rétablir après une relance système.
- « Démarre mes rondes », « active mes rondes », « arrête mes rondes » et « stoppe mes rondes » sont désormais des alias explicites.
- Toute phrase d'appel contenant « police » est routée vers le 17, sauf si « police municipale » a été prononcé : dans ce cas, le contact municipal local reste prioritaire.
- CI 1.3.0 : compilation preview et upload APK réussis (run 50471472766).
- Version de travail : 1.3.1 (versionCode 23). Tester le double appui des écouteurs et la qualité réelle de la voix sur le POCO ; un raccourci de bouton physique réservé à HyperOS ne peut pas être détourné par Senshinia.


## Validation CI — 1.3.1
- Commit Android testé : `a841ff55e1172056084f462cae3ca25214ac0493`.
- GitHub Actions : run `50471817172` terminé avec succès le 19 décembre 2026.
- Étapes Build preview APK et Upload artifact : succès.
- Artefact de test : `senshin-ia-preview-debug-apk`, ID `17303351989`.
- APK contrôlé : archive ZIP valide, fichier `app-debug.apk` présent ; SHA-256 `b8f2b88e16be59089cf2b42b2b6020c3925b8fb4231c1cf15e3c5e7bc25b4080`.
- La compilation ne remplace pas les essais réels du POCO (réveil, bruit micro, appels et gestes écouteurs).


## Version 1.4.0 — simplification des contacts et nouvelle interface
- Suppression de l'éditeur/listes de contacts professionnels, personnels et répertoire complet depuis Paramètres.
- Les anciennes copies locales de contacts professionnels/personnels sont effacées à l'ouverture de la version 1.4.0 ; les contacts Android du téléphone ne sont ni modifiés ni supprimés.
- Les appels à la voix recherchent les noms dans le répertoire Android uniquement. L'autorisation Contacts est demandée à la première commande nécessitant un contact ; le répertoire est rechargé au retour de l'activité Téléphone.
- Les contacts et le pavé numérique restent dans SenshinDialerActivity, accessible depuis l'onglet Téléphone. Les appels externes peuvent passer par Senshinia si le rôle Téléphone par défaut est accordé.
- Les raccourcis d'urgences restent dans les paramètres.
- Accueil futuriste épuré : thème sombre, œil Senshin rouge cliquable, état et dernière réponse ; navigation et fonctions rondes/notes conservées.
- Paramètres réduits à mains libres, téléphone, urgences, partage de position et réglages Android.
- Version 1.4.0 / versionCode 24. Tests matériels encore requis sur POCO X7 Pro.


## Correctifs 1.4.0 — compilation et appels mains libres
- Correction du doublon de déclaration startRounds() repéré dans le premier commit 1.4.0.
- Retrait des anciens modèles et helpers de stockage des contacts professionnels/personnels ; le répertoire Android est l'unique source de contacts pour les appels vocaux.
- Quand Android demande READ_CONTACTS au premier appel par nom, la phrase originale est conservée et automatiquement rejouée si l'autorisation est accordée.
- Si l'autorisation est refusée, Senshin confirme qu'aucun appel n'a été lancé.
- ROLE_DIALER reste nécessaire pour qu'un appel lancé depuis l'application Contacts du téléphone soit pris en charge par l'écran d'appel Senshinia.
- Version : 1.4.0 / versionCode 24.


## Validation de livraison — 1.4.0
- Commit source Android compilé : `735c185b6b4a67342a0d3ca1f354d7a6f708623b`.
- GitHub Actions run : `50474403123`, terminé avec succès le 19 décembre 2026.
- Étapes Build preview APK et Upload artifact : succès.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17304262270`.
- APK contrôlé : archive ZIP valide, APK Android présente, SHA-256 `1d2adac8e3915e433ebf74b3871dcf455fcfb016cb7f48a532c23d895f543a51`.
- Variante test : `fr.senshin.ia.preview`. La release signée a été ignorée par le workflow car aucune clé privée de production n'est configurée.
- À tester sur POCO X7 Pro : écran d'accueil, contacts, appel vocal vers un contact, demande READ_CONTACTS, appel depuis l'application Contacts avec ROLE_DIALER, urgences, écoute mains libres et gestes écouteurs.


## Version 1.4.1 — carnet Android unique
- Le composeur Senshinia ne contient plus une deuxième liste de contacts. Le clavier numérique, la saisie manuelle et le bouton Appeler sont conservés.
- Le composeur contient un bouton « Ouvrir mes contacts Android » qui ouvre l'application Contacts du téléphone (avec un sélecteur téléphonique en solution de repli).
- Les appels sélectionnés depuis Contacts Android sont gérés par Senshinia si ROLE_DIALER est accordé.
- Le nom correspondant à un numéro tapé manuellement est encore résolu par PhoneLookup, si READ_CONTACTS est déjà accordé.
- Version 1.4.1 / versionCode 25. CI à vérifier.


## Validation CI — 1.4.1
- Commit Android testé : `abeda57c70940da0a04d6d2392825b6397c6d1cf`.
- GitHub Actions : run `50474771740`, terminé avec succès le 19 décembre 2026.
- Étapes Build preview APK et Upload artifact : succès.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17304801338`.
- APK contrôlé : archive ZIP valide et Android APK présente, nom local `Senshinia-1.4.1-preview.apk`, SHA-256 `00f80472d98b21edd3f5e4b63632c94d3ed8f7c2d6ebfc8493cbef0520d04443`.
- Variante test : `fr.senshin.ia.preview`. La release signée a été ignorée par le workflow car aucune clé privée de production n'est configurée.
- À tester sur POCO X7 Pro : ouvrir Contacts Android depuis le composeur, choisir un contact et vérifier que l'appel est repris par Senshinia après attribution de ROLE_DIALER ; vérifier aussi la voix et le geste des écouteurs.


## Prochain chantier proposé — à valider
- Priorité 1 : conversation vocale continue. Constater dans 1.4.1 : après TTS, le callback relance seulement le détecteur Vosk si le mot de réveil est activé ; il ne redémarre pas systématiquement SpeechRecognizer pour une deuxième prise de parole. Avec le mot de réveil actif, il retombe en veille et il faut redire « Senshin ». Sans mot de réveil, il peut rester silencieux. Le flux de confirmation d'appel possède une relance distincte à fusionner.
- Cible : état vocal unique Veille / Écoute / Traitement / Parole / Confirmation / Fin de session. Un seul propriétaire du micro ; pause durant TTS ; reprise après TTS ; fermeture après temporisation ou commande vocale explicite.
- Android documente que SpeechRecognizer n'est pas conçu pour une reconnaissance continue et qu'il faut attendre onResults/onError avant un nouveau startListening. Planifier des captures courtes successives pilotées par une session, plutôt qu'un flux continu.
- Fonctions proposées : lancer Spotify, contrôle audio via Spotify Android App Remote après consentement, navigation Maps par intents, création agenda par ACTION_INSERT, lecture agenda avec permission demandée séparément, rappels locaux et tâches à la voix, ouverture d'applications, amélioration des notes et comptes rendus.
- Contraintes : aucune API générative payante ou clé distante sans accord ; ne jamais laisser l'IA déclencher directement appels / messages / partages ; garder l'œil principal et une interface sobre ; ne demander les permissions qu'à l'usage.
- Voir `.senshinia/ROADMAP.md`. Aucune de ces fonctions nouvelles n'est codée à ce stade ; discussion et validation avant implémentation.


## Version 1.5.0 — conversation vocale et assistant personnel
- Conversation vocale multi-tours ajoutée : chaque réponse TTS déclenche une nouvelle capture de commande, Vosk est en pause pendant la voix de Senshin, et les phrases de fin ferment la session. Les erreurs de silence sont limitées pour éviter les boucles de TTS sans réponse.
- Confirmation d'appel fusionnée dans le gestionnaire vocal partagé ; le microphone est arrêté avant l'appel et le réveil ne reprend pas pendant un appel actif.
- Spotify : contrôle de session Android avec accès NotificationListener, commandes lecture/pause/suivant/précédent et récupération des métadonnées. Autorisation manuelle requise dans paramètres Android ; pas d'API payante.
- GPS : ouvre un itinéraire Google Maps ou une application compatible via URI géographique.
- Agenda : pré-remplissage Android ACTION_INSERT sans permission d'écriture ; la lecture de la journée demande READ_CALENDAR explicitement.
- Rappels : rappel à date/heure absolues en plus des délais relatifs.
- Tâches : liste locale chiffrée avec ajout, lecture, coche et suppression vocaux.
- Lancement vocal de Spotify, Maps, Waze, Agenda, YouTube, WhatsApp, ChatGPT, appareil photo et alarmes.
- Limites à vérifier : autorisation notification Spotify, disponibilité d'une application Maps/Agenda, compatibilité du service SpeechRecognizer / TTS et tests écran verrouillé sur POCO X7 Pro.
- Version 1.5.0 / versionCode 26.


## Correctifs 1.5.0 — durcissement
- Contrôle média restreint à la session Spotify active, avec commandes séparées lecture / pause / bascule.
- Si aucun moteur SpeechRecognizer ou aucune permission micro n'est disponible, la session vocale se ferme pour éviter une boucle TTS.
- Limite des nouvelles tentatives de confirmation d'appel ; expiration sans appel si aucune réponse affirmative claire.
- Correction des regex de date/heure Kotlin utilisant des raw strings.


## Correctifs de compilation 1.5.0
- Build 50511296912 : erreurs Kotlin sur déclaration requestedDuration dupliquée et trois appels à listenNow placés avant sa déclaration locale.
- Correction : déduplication et callback retrySpeechCapture lié après la déclaration de listenNow.
- Nouveau build requis. Version de travail : 1.5.0 / versionCode 26.


## Validation APK 1.5.0
- Commit source compilé : `2edd14578444b22d42d782602408f116046af074`.
- GitHub Actions : run `50511537851`, conclusion `success`; étape Build preview APK et Upload artifact réussies.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17318548338`.
- APK contrôlé : `Senshinia-1.5.0-preview.apk`, 53 879 759 octets, SHA-256 `b3f955390476e35776c5adc88951f657b47dd86dc48b7b9a94805133a888be72`.
- Package de test : `fr.senshin.ia.preview`. Release signée non produite car les secrets de signature de production ne sont pas configurés.
- Tests matériels obligatoires sur POCO X7 Pro : micro multi-tours, écran éteint / HyperOS, Bluetooth, commande Spotify après autorisation Notifications, navigation Maps, agenda et rappels.


## Modifications 1.5.1 — bascule de l'écoute et écouteurs Bluetooth
- Date : 20 décembre 2026.
- Base de travail : dernier HEAD vérifié avant changement, `961b739d260f5e7410cf68d1a115b3baaa9bf6b6`, branche `android-native`.
- Version : 1.5.1 / versionCode 27 ; package test `fr.senshin.ia.preview`.
- `MainActivity.kt` : ajout de `stopVoiceSession()`. L'œil central lance ou arrête maintenant la session au lieu de ne faire que démarrer l'écoute. L'arrêt annule SpeechRecognizer, remet à zéro l'état, ferme une confirmation d'appel qui serait encore en attente, met à jour le statut et reprend Vosk si le mode réveil est activé et qu'aucun appel n'est en cours.
- `MainActivity.kt` : le rappel reçu via `voiceRequestToken` est également une bascule. Un nouveau double appui sur les écouteurs pendant une session active ferme la conversation ; sinon il l'ouvre.
- `MainActivity.kt` : les callbacks tardifs `onError`, `onResults` et `onPartialResults` sont ignorés après fermeture de la session afin qu'une capture annulée ne relance pas le dialogue.
- `MainActivity.kt` : le libellé sous l'œil change entre « toucher pour parler » et « toucher pour arrêter l'écoute ».
- `HeadsetButtonService.kt` : les callbacks `MediaSession.Callback.onPlay()` et `onPause()` entrent désormais dans le même détecteur de double appui que `HEADSETHOOK` et `PLAY_PAUSE`. Le premier appui simple est retardé de 500 ms et transmis au lecteur ; un second appui dans la fenêtre ouvre Senshin.
- Choix technique : conserver l'appui simple comme commande musique et utiliser le double appui comme raccourci Senshin. Les événements `MEDIA_NEXT` et `onSkipToNext()` restent également reconnus comme raccourcis.
- Limite : Android achemine les touches média vers la session de priorité la plus élevée. Si Spotify ou le firmware du casque consomme l'événement avant la session Senshin, une application tierce ne peut pas garantir la capture du double appui. Les tests doivent relever modèle d'écouteur, Android/HyperOS et comportement Play/Pause/Next.
- Permissions : aucune permission nouvelle ; le contrôle des écouteurs reste un service de premier plan de type mediaPlayback déjà déclaré dans le manifeste.
- Sécurité : arrêter l'écoute annule toute confirmation d'appel qui n'a pas encore reçu « oui ». Aucun appel ne doit partir du seul fait de fermer le micro.
- CI : run `50606027168`, succès ; Build preview APK et Upload artifact réussis.
- Tests matériels obligatoires : appui simple lecture/pause dans Spotify, double appui casque depuis l'écran verrouillé, double appui lorsque Senshin écoute déjà, appui sur l'œil pour arrêter puis redémarrer, arrêt pendant une demande de confirmation d'appel, réveil Vosk après arrêt manuel.
- À poursuivre : vérifier le comportement exact sur le POCO X7 Pro et ajouter le résultat observé ici ; ne jamais décrire un test physique comme réussi sans exécution sur le téléphone.


## Validation de l'APK 1.5.1
- Commit source : `fbf38101bd5f157c311545e0a5f04c93b3a9a389`.
- GitHub Actions : run `50606027168`, conclusion `success`; la tâche `Build preview APK` a terminé avec `BUILD SUCCESSFUL in 42s`, et l'envoi de l'artefact a réussi.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17357683104`, archive ZIP de 26 440 521 octets.
- APK extrait : `Senshinia-1.5.1-preview.apk`, 53 879 763 octets. Vérifications : type reconnu comme Android package, `unzip -t` sans erreur.
- SHA-256 APK : `4e64a1fa0e1c37144c23e161aa2062b0c460b2f7fe5b4cf35e7454468e2f00a6`.
- Variante : debug preview `fr.senshin.ia.preview`, signée avec la clé de test stable du projet. Les secrets privés de production n'étant pas configurés, les étapes de release signée ont été ignorées.
- Aucun essai physique POCO X7 Pro / écouteurs Bluetooth n'a été exécuté par la CI. Le test casque réel reste obligatoire avant de considérer le raccourci confirmé.


## Correctif 1.5.2 — état OFF du microphone persistant
- Demande : un nouvel appui sur l'œil doit couper le micro réellement, y compris le détecteur Vosk qui tourne en veille ; le statut doit rester coupé après fermeture/réouverture.
- MainActivity.kt : nouveau KEY_MICROPHONE_MUTED mémorisé dans SharedPreferences ; startListening() efface l'état OFF au démarrage explicite ; stopVoiceSession() le sauvegarde, annule SpeechRecognizer, annule tout appel en attente et appelle stopService(WakeWordService) au lieu de reprendre Vosk.
- La relance Vosk automatique après TTS, silence ou erreur est conditionnée par l'absence de verrou manuel. Le gestionnaire de démarrage de l'activité respecte le verrou persistant et arrête le service si nécessaire.
- L'autorisation micro refusée active également le verrou OFF.
- SenshinVoiceInteractionService.kt : vérifie le verrou avant de lancer Vosk dans onReady() et arrête le service si le micro a été désactivé manuellement.
- HomePage : texte d'état différencié entre micro actif, désactivé et prêt à être activé.
- app/build.gradle.kts : version 1.5.2 / versionCode 28.
- Aucun nouveau permission Android ; aucune modification Spotify/GPS/agenda ; aucun changement de la fonction double appui ajoutée en 1.5.1.
- Voir le journal détaillé .senshinia/CHANGE_LOG.md pour les transitions d'état, choix techniques et tests requis.

## Validation de l'APK 1.5.2 — arrêt complet du microphone
- Commit source Android : 8bace9fc14363cf24c843b492abb63fed29c2868.
- GitHub Actions : run 50606752156, conclusion success ; Build preview APK terminé par BUILD SUCCESSFUL in 55s ; Upload artifact réussi.
- Artefact : senshin-ia-preview-debug-apk, ID 17357873694, ZIP de 26 440 111 octets.
- APK extrait : Senshinia-1.5.2-preview.apk, 53 879 763 octets. Vérifications : type reconnu comme Android package, unzip -t de l'APK et du ZIP sans erreur.
- SHA-256 APK : ba5a6f0ef6aabff399672f1694d5752a5ab5b9efeb85a7a9844c82216334eeca.
- Package preview : fr.senshin.ia.preview, signé avec la clé de test stable du projet. Release de production signée ignorée, car les secrets privés de signature ne sont pas configurés.
- La compilation n'est pas un test matériel : microphone physique, double appui casque et HyperOS restent à valider sur le POCO X7 Pro.


## Directive permanente — amélioration continue de Senshinia (20 décembre 2026)
- Le projet doit continuer à évoluer dans son ensemble, au-delà de la seule voix : IA, mains libres/Bluetooth, téléphone et urgences, rondes, main courante et rapports, notes/tâches/rappels/agenda, musique, GPS, contacts, interface, accessibilité, confidentialité, stabilité, performances et maintenance.
- À chaque reprise, consulter `.senshinia/CONTINUITY.md`, `.senshinia/ROADMAP.md`, ce fichier et `.senshinia/CHANGE_LOG.md`, puis vérifier le dernier état de `android-native` avant d'intervenir.
- Maintenir un backlog priorisé, repérer les fonctions incomplètes et les tests manquants, proposer les prochaines améliorations utiles et préserver les fonctions déjà fiables.
- Distinguer strictement code présent, compilation CI, tests automatisés et tests physiques POCO/HyperOS. Ne jamais présenter une fonction proposée comme déjà disponible.
- Préserver confidentialité, traitement local et absence de coûts récurrents ; demander accord avant API payante/distante, nouvelle permission sensible ou changement majeur.
- Cette mise à jour est documentaire : aucune modification du code applicatif, aucune nouvelle version APK et aucun test matériel ne sont revendiqués.
- Documents de continuité et feuille de route mis à jour sur `android-native`.


## Version 1.5.3 — planification vocale des rondes et routage casque
- Version applicative : **1.5.3**, `versionCode 29`, branche `android-native`.
- Commit de code livré : `dc5d1f21ff833b5ecd29932fd52a45ad7a23c2ef`.
- `MainActivity.kt` : retrait de l'onglet et de la page Rondes ; l'onglet Notes reste. Configuration des rondes par la voix avec intervalle et fenêtre de service, y compris les plages de nuit traversant minuit ; répétition quotidienne jusqu'à arrêt vocal.
- Le réglage horaire par défaut déclenche l'alerte à l'heure prévue. La commande « préviens-moi 5/10 minutes avant chaque ronde » règle l'avance ; « préviens-moi à l'heure pour les rondes » revient à zéro minute d'avance.
- `R.raw.round_alert` : sonnerie locale en quatre bips, plus vibration de notification. Aucun service distant ni coût récurrent ajouté.
- Les alarmes utilisent `AlarmManager` et privilégient `setExactAndAllowWhileIdle`. Sur Android 12 et ultérieur, l'accès spécial « Alarmes et rappels » peut devoir être accordé ; sans accès, Android peut retarder les notifications.
- `AndroidManifest.xml` : ajout du filtre `android.intent.action.VOICE_COMMAND` sur `MainActivity`, qui savait déjà traiter cette action.
- `HeadsetButtonService.kt` : événements `VOICE_ASSIST`, `MEDIA_NEXT`, `HEADSETHOOK`, `MEDIA_PLAY_PAUSE`, `MEDIA_PLAY` et `MEDIA_PAUSE` consommés à l'appui et au relâchement. Les anciens indicateurs `MediaSession.FLAG_HANDLES_*` dépréciés ont été retirés.
- Le double appui casque reste **à tester physiquement** sur POCO X7 Pro/HyperOS et avec les écouteurs réels. Aucun test matériel n'est revendiqué.
- GitHub Actions : run `50908791141` (run 207), conclusion **success** ; étapes Build preview APK et Upload artifact réussies.
- Artefact `senshin-ia-preview-debug-apk`, ID `17484047089`, ZIP `26 434 316` octets.
- APK extrait : `app-debug.apk`, `53 870 568` octets, paquet Android reconnu ; `unzip -t` ne signale aucune erreur.
- SHA-256 APK : `487b5fb74fbe3d95b6570ff2702306438fdc28f609d30cc5df5982d36ba8de93`.
- Package de test : `fr.senshin.ia.preview`, signé avec la clé de test stable. La construction release de production est ignorée faute de secrets de signature privés.
- Échec de compilation intermédiaire : run 204 sur le premier commit de chantier, causé par l'import manquant de `Calendar`. Correction apportée avant le run 205 ; la compilation a ensuite réussi, puis run 207 a validé le commit final.
- Les tests physiques restants sont : double appui écran allumé/verrouillé, avec Spotify actif et pendant une conversation ; alerte à l'heure exacte et avec avance de 5/10 minutes ; son/vibration ; autorisation de notifications et d'alarmes exactes ; arrêt des rondes et restauration après redémarrage.


## Version 1.5.4 — fin automatique d'une seule plage de rondes
- Version : **1.5.4**, versionCode **30**, branche android-native.
- Commit de code final : d0284d5c133d3ddae6fba1d7bca2f22209e45b47.
- Chaque phrase avec intervalle et heures de début/fin crée un seul planning de mission, y compris les plages de nuit traversant minuit. Il ne se répète plus chaque jour.
- Les horaires sont ancrés à l'heure de début. La fin est incluse comme dernière alerte même si le nombre d'intervalles ne tombe pas exactement sur l'heure de fin : par exemple, 07 h–13 h avec 50 minutes inclut 13 h.
- La dernière alerte est toujours programmée à l'heure de fin, même lorsqu'une avance de 5/10 minutes est utilisée pour les rappels intermédiaires. Ensuite, KEY_ACTIVE est désactivé et les heures de la plage sont effacées.
- Les demandes sans heures de début/fin ne créent plus de rappels illimités : Senshin demande les deux horaires. Les anciens rappels persistants sans plage sont arrêtés lors de la restauration.
- Le retour utilisateur indique que le double appui des écouteurs fonctionne enfin après l'installation de la version précédente. C'est un test physique rapporté par l'utilisateur, pas une mesure de la CI ; aucune régression casque n'est signalée.
- Aucun nouveau permission Android, aucune API distante et aucun service payant ajoutés pour ce correctif.

### Compilation et APK
- GitHub Actions : run 212 / ID 50917387686, conclusion **success**, commit d0284d5c133d3ddae6fba1d7bca2f22209e45b47.
- Les étapes Build preview APK et Upload artifact ont réussi. La release signée de production est ignorée faute de secrets privés de signature.
- Artefact senshin-ia-preview-debug-apk, ID 17489190112, ZIP 26 434 425 octets.
- APK extrait : app-debug.apk, 53 870 568 octets ; reconnu comme paquet Android ; vérification unzip -t sans erreur.
- SHA-256 APK : f978ac8038f93e48234ede7375a6371aa93b3d3d7789a00efa4164d54b3dd619.
- Package de test : fr.senshin.ia.preview, signé avec la clé de test stable du projet.
- Run 210 a échoué car une ancienne commande référençait encore startRounds(), supprimée avec l'ancien planning illimité. Le code a été corrigé pour demander les heures de début et fin ; run 212 valide le commit final.
- Les tests physiques à faire : notifications 08 h–20 h et 20 h–08 h ; intervalle 50 minutes avec heure de fin forcée ; avance de 5/10 minutes et dernière alerte à l'heure de fin ; son, vibration, permission « Alarmes et rappels », arrêt après la fin et absence de relance le lendemain.

## Prochaines demandes à conserver — non implémentées
- **Mode urgence** : concevoir d'abord le parcours vocal et le déclencheur manuel par un appui long unique d'environ 5 secondes sur le bouton pause de l'écouteur ; préparer l'envoi automatique de localisation à trois contacts de confiance et le contact du 17. Avant tout code, valider le routage réel du bouton, les permissions sensibles, les conditions d'appel d'urgence, les faux déclenchements et un mode de test sans SMS/appel réel. Ne pas enregistrer les numéros personnels dans le dépôt public.
- **Planning de travail réutilisable** : calendrier des jours travaillés, site, heures de début/fin et intervalle de ronde. Une commande doit continuer à pouvoir remplacer ponctuellement la plage d'une mission.


## Version 1.5.7 — fondation du mode urgence et mot de réveil
- Version : **1.5.7**, `versionCode 33`, branche `android-native`.
- Commit de code : `ef9fd4850b3dc784b3f4013e4c3c00252f745735`.
- GitHub Actions : run 223 / ID `50925738398`, conclusion **success** ; étapes Build preview APK et Upload artifact réussies.
- Artefact `senshin-ia-preview-debug-apk`, ID `17492325798`, ZIP `26 469 250` octets.
- APK extrait : `app-debug.apk`, `53 904 721` octets ; reconnu comme paquet Android ; vérification `unzip -t` de l'archive et de l'APK sans erreur.
- SHA-256 APK : `ef9fa3191076977b466c4d0830a4b941f19f9df4693e0d2a2d9b757c9e8e7f5a`.
- Package preview : `fr.senshin.ia.preview`, clé de test stable. La release signée de production est ignorée faute de secrets privés de signature.
- `EmergencySupport.kt` : contacts d'urgence (mère, père, Anna) et contact de test chiffrés AES-GCM localement ; appel via `TelecomManager.placeCall` ; SMS de localisation via `SmsManager` ; scénario silencieux envoie également un SMS au 114.
- `MainActivity.kt` : « active le mode urgence » lance le vrai scénario vocal sans validation ; configuration des numéros, autorisations, SMS de test et appel de test dans Paramètres.
- `HeadsetButtonService.kt` : maintien 5 secondes sur pause/play/headset hook détecté ; le simple appui est traité à la relâche, le double appui garde l'ouverture de Senshin, le maintien long déclenche le mode silencieux sans commande Spotify parasite.
- `EmergencyKeyAccessibilityService.kt` : maintien 5 secondes de Volume + détecté via le filtrage des touches d'accessibilité, en laissant le volume agir normalement. L'utilisateur doit activer le service dans les réglages Accessibilité Android.
- `PhoneCallSupport.kt` : lorsqu'il reçoit l'appel, Senshinia tente d'activer le haut-parleur et de lire le message français par TTS. Cette lecture n'est pas garantie sur les appels d'urgence : Android peut utiliser son composeur préchargé pour les appels d'urgence, même lorsque Senshinia est l'application Téléphone par défaut.
- Les annonces vocales en attente expirent après 90 secondes et sont effacées si le lancement d'appel échoue, pour éviter de les rejouer sur un appel ultérieur.
- Mode test physique : 2 minutes, une seule utilisation ; les maintiens physiques appellent uniquement le contact de test et peuvent lui envoyer un SMS de test. La commande vocale « active le mode urgence » ignore volontairement le mode test et reste toujours le vrai scénario d'urgence. Ne jamais utiliser cette commande pour tester.
- `WakeWordService.kt` : jusqu'à 10 hypothèses Vosk ; reconnaissance de « Senshin » comme token au sein d'une transcription plus longue. Le modèle reste `vosk-model-small-fr-0.22` ; pas de modèle personnalisé ni d'identification biométrique de la voix.
- Permissions ajoutées : `SEND_SMS`, `ACCESS_BACKGROUND_LOCATION`. Le parcours de paramètres demande aussi `CALL_PHONE`, le GPS au premier plan et propose l'accès aux réglages pour « Toujours autoriser ».
- **Limite SMS Android :** `SEND_SMS` est une permission hard-restricted ; le système exige que l'installateur l'autorise explicitement. Le dialogue de permission peut donc être refusé selon la façon dont l'APK est installé. Ne pas supposer que les SMS sont opérationnels avant un essai de réception.
- **Limite localisation :** sur Android 11+, l'accès en arrière-plan se règle séparément dans les paramètres, avec « Toujours autoriser ». Sans ce droit ou sans GPS/réseau disponible, le message peut partir sans position.
- **Limite 114 :** le SMS automatique est un signal initial, pas une conversation complète. Le service peut demander d'autres renseignements ; ce chemin ne remplace pas un échange avec le 114.
- Aucun vrai appel au 17/114 et aucun SMS vers les contacts personnels n'ont été effectués par l'environnement de développement. Aucun test matériel POCO/écouteurs n'a été exécuté.
- Les tests restants sont décrits dans .senshinia/CONTINUITY.md et .senshinia/CHANGE_LOG.md.


## Version 1.5.8 — test physique ponctuel et ouverture directe des réglages d'accessibilité
- Version : **1.5.8**, `versionCode 34`, branche `android-native`.
- Commit de code final : `0dddd794f7a95f7d0565e43af0aa90489ca5a2b5`.
- GitHub Actions : run 230 / ID `50928992649`, conclusion **success** ; étapes Build preview APK et Upload artifact réussies.
- Artefact `senshin-ia-preview-debug-apk`, ID `17492872407`, ZIP `26 476 588` octets.
- APK extrait : `app-debug.apk`, `53 921 105` octets ; reconnu comme paquet Android ; vérification `unzip -t` de l'archive et de l'APK sans erreur.
- SHA-256 APK : `f4915b7ae053311d55a783914c4f03c227eaecf7c986e5c9a0b7eb7282e372af`.
- Package preview : `fr.senshin.ia.preview`, clé de test stable. La release signée de production est ignorée faute de secrets privés de signature.
- `EmergencySupport.kt` : l'ancien drapeau de test temporisé en SharedPreferences est supprimé. Le nouveau destinataire de test est conservé uniquement dans la mémoire du processus ; une demande explicite l'arme pour un seul maintien physique et 60 secondes maximum. Le test disparaît au premier geste, à la fermeture du processus, au redémarrage ou à la mise à jour.
- Le destinataire est choisi à la voix après « Senshinia, faisons un mode test d'urgence » : Anna/Papa/Maman si les numéros sont enregistrés ; autre contact via le répertoire Android ; ou numéro dicté. Les numéros d'urgence sont refusés comme destinataires de test.
- Le maintien physique en mode test envoie un SMS marqué TEST et tente un appel vers le seul numéro choisi. Il ne contacte jamais le 17 ou le 114 et n'envoie pas de SMS d'urgence aux trois proches. Après le premier maintien, le test est désarmé. Pour retenter, il faut redire explicitement la commande de test.
- Un doublon d'événement physique dans les 2,5 secondes après le test est ignoré pour éviter qu'un seul maintien soit interprété une seconde fois comme une vraie alerte.
- La commande d'urgence réelle « active le mode urgence » annule un test armé et appelle le vrai scénario. Elle n'est jamais détournée vers le contact de test.
- `EmergencySupport.kt` : le bouton de paramètres ouvre d'abord l'action Android `ACCESSIBILITY_DETAILS_SETTINGS` avec le ComponentName du service Senshinia, puis bascule sur les réglages généraux si le lien direct n'est pas disponible. L'activation nécessite toujours une validation manuelle de l'utilisateur.
- L'application lit aussi `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` pour afficher l'état du service Volume + ; un bouton permet de rafraîchir ce contrôle après retour des réglages.
- **Limite matérielle :** aucune validation réelle n'a été effectuée sur Samsung/POCO. Le lancement direct de la fiche du service peut varier selon le logiciel constructeur ; le repli général affiche le chemin exact. Le geste Volume + et le maintien pause doivent être testés sur les écouteurs et sur le POCO X7 Pro.
- Aucun vrai appel au 17/114 ni SMS personnel n'a été effectué pendant le développement. Aucun test matériel POCO/écouteurs n'a été exécuté.


## Correctif 1.5.9 — test d'appel d'urgence à la voix
- La commande « test appel d'urgence » doit ouvrir immédiatement le choix du destinataire et demander « Quel numéro veux-tu appeler pour le test ? ».
- Nom de contact du répertoire, contacts configurés et numéro dicté sont acceptés ; le numéro personnel du téléphone n'est pas exclu.
- Après choix, le prochain maintien physique de 5 secondes réalise un seul appel/SMS de test vers ce numéro, jamais vers les secours. Le test reste armé en mémoire jusqu'au maintien, à l'annulation ou à l'arrêt du processus ; aucun délai automatique d'une minute et aucune persistance après redémarrage/mise à jour.
- Build 1.5.9 / versionCode 35 à compiler et vérifier ; le fonctionnement du geste doit encore être testé sur l'appareil réel.

 
## Version 1.6.0 — contrôle d'appel depuis la notification
- Notification d'appel persistante avec nom du contact, état de l'appel et chronomètre Android basé sur l'heure réelle de connexion.
- Toucher la notification réouvre l'écran d'appel Senshinia.
- Actions de notification : haut-parleur, couper/activer le micro, raccrocher ; pour un appel entrant : répondre ou refuser.
- L'écran d'appel existant conserve ses contrôles mute, haut-parleur, pause/reprise et pavé DTMF ; durée visible dans l'écran et la notification.
- La permission de notification Android doit être accordée. Vérification réelle POCO/HyperOS, affichage écran verrouillé, boutons de notification et comportement Telecom à faire.


## Version 1.7.1 — identité vocale, planning et raccourcis physiques
- Version cible : **1.7.1**, `versionCode 39`, branche `android-native`.
- `MainActivity.kt` : correction de l'affichage des heures des rondes ; la plage est rendue sous la forme `20:00 → 08:00` et garde son arrêt automatique à l'heure de fin.
- `MainActivity.kt` : réponses déterministes pour « qui est ton créateur ? » (Caserta Lino) et les demandes de présentation (« présente-toi », « qui es-tu ? », « à quoi tu sers ? », etc.). L'introduction expose les capacités présentes et leurs limites.
- `EmergencyKeyAccessibilityService.kt` : surveille cinq secondes sur Volume + et sur les touches Piste suivante/précédente d'un périphérique externe si Android les transmet. Les touches pause et alimentation restent exclues ; les événements ne sont pas consommés.
- La compatibilité du geste écouteurs dépend du modèle et du routage matériel Android/HyperOS. Un maintien qui est converti par le firmware en action ponctuelle de changement de piste ne peut pas être détecté comme un maintien de cinq secondes.
- Tests matériels POCO X7 Pro et écouteurs réels encore nécessaires. Aucun appel ni SMS réel n'a été exécuté pendant le développement.


## Version 1.7.2 — préécoute du message au 17 et geste pause écouteurs
- Version cible : **1.7.2**, versionCode 40, branche android-native.
- Identité corrigée partout : le créateur est **Caserta Lino**.
- EmergencySupport.kt : le texte d'annonce utilisé lors d'une vraie alerte est exposé à la fonction de préécoute sans appel ni SMS.
- MainActivity.kt : « qu'est-ce que tu dis aux forces de l'ordre ? », « fais-moi écouter le message du 17 » et formulations voisines lisent le script du 17 ; ajouter « vocal » pour écouter le script de déclenchement vocal. Le texte précise qu'aucun appel ni SMS n'est lancé lors de la préécoute.
- HeadsetButtonService.kt : maintien de 3 secondes sur les événements Bluetooth pause/play et MEDIA_NEXT compatibles ; déclenchement silencieux normal ou test one-shot si armé. Les appuis courts conservent l'ouverture Senshinia/la commande média. EmergencyKeyAccessibilityService.kt reste dédié à Volume + du téléphone (5 secondes).
- Le bouton d'alimentation des écouteurs n'est jamais utilisé.
- Essai matériel POCO X7 Pro/écouteurs encore requis. Aucun test physique d'appel/SMS n'a été exécuté par la CI.


## Version 1.7.3 — message d'intervention, microphone et écouteurs
- Version cible : **1.7.3**, versionCode 41, branche android-native.
- EmergencySupport.kt : le script d'urgence demande désormais de dépêcher immédiatement une équipe de secours sur place, sans attendre un nouvel échange. Le SMS 114 reprend aussi la demande d'intervention immédiate.
- PhoneCallSupport.kt : haut-parleur activé et micro explicitement démuté au démarrage de l'annonce. Le micro est explicitement laissé démuté après la fin TTS ; l'écran d'appel et la notification affichent que la personne peut parler.
- Les bruits environnants ne sont captés que par le microphone normal de l'appel, en fonction de l'appareil, du routage, de l'annulation d'écho et du réseau. Aucune garantie d'audibilité à distance n'est possible.
- HeadsetButtonService.kt : seuil du bouton pause/multifonction ramené à 2 secondes. Ajout du diagnostic des KeyEvent (code/action/durée/device) et des callbacks MediaSession. Le bouton d'alimentation reste exclu.
- EmergencySettingsCard : bouton pour afficher le dernier signal écouteurs reçu, afin d'identifier si le casque transmet un DOWN/UP avec durée ou uniquement un callback sans durée.
- Build CI et essai réel du casque requis ; sans événement Bluetooth temporisé, aucun seuil plus court ne peut être reconnu fiablement par Android.


## Version 1.7.4 — transparence sur le composeur d'urgence Android
- Version cible : **1.7.4**, versionCode 42, branche android-native.
- EmergencySupport.kt : les appels au 17 ne mettent plus en attente une annonce TTS destinée à SenshiniaInCallService, car Android utilise son composeur système pour les appels d'urgence. La notification précise que la diffusion automatique et le contrôle du micro ne sont pas garantis.
- Le script d'urgence reste disponible pour la préécoute locale et demande toujours une intervention immédiate sur place. La préécoute précise qu'elle n'appelle personne et que le texte ne peut pas être garanti dans l'appel au 17.
- EmergencySettingsCard : avertissement permanent sur la limite du composeur système ; pas de promesse que Senshinia injectera son TTS dans le flux du 17.
- Les appels personnels de test restent routés via SenshiniaInCallService lorsque l'application tient le rôle Téléphone par défaut ; c'est un test de l'audio d'appel normal, pas une validation du chemin d'appel d'urgence.

## Version 1.7.5 — état du chantier
- Version cible : **1.7.5**, versionCode 43, branche android-native.
- Commandes vocales pour connaître l'état du test d'urgence ponctuel et le désarmer. L'état est conservé en mémoire seulement et s'efface au premier geste ou au redémarrage du processus.
- La commande de désactivation du mode test passe avant le parseur d'activation réelle pour éviter de convertir « désactive » en SOS.
- La musique est mise en pause au démarrage d'une écoute ainsi que lors d'un déclenchement de test physique ou de SOS réel ; la reprise est uniquement manuelle.
- Bouton « Pause vocale » à l'accueil et arrêt du TTS quand le micro/la session vocale est désactivé.
- Les canaux de notification sont migrés pour récupérer la sonnerie Android précédente si disponible, avec un son de notification par défaut sinon.
- Le seuil casque est déjà fixé à 2 secondes dans le code. Si le casque n'émet qu'un callback sans événement DOWN/UP, la durée de maintien est indétectable. Validation POCO X7 Pro/HyperOS/écouteurs toujours indispensable.
- Build CI et tests sur appareil à effectuer ; aucune validation physique n'est revendiquée.

## Version 1.7.6 — son des alertes et réception Bluetooth renforcée
- Version : **1.7.6**, versionCode **44**, branche android-native.
- Commit de code et correction d'import : a6b11f75e38af2288d1c4f3d83ee4cc258ebbf65.
- Fichiers modifiés pour cette livraison : EmergencySupport.kt, HeadsetButtonService.kt, MainActivity.kt et app/build.gradle.kts.
- Mode test : les commandes vocales de statut et de désarmement continuent à lire/modifier l'état réel du test ponctuel conservé en mémoire. Le désarmement ne lance pas et n'arrête pas une véritable alerte SOS.
- Notifications : nouveau canal Android senshin_emergency_status_v3, reprise de l'URI sonore précédente si elle existe, son Android par défaut en repli, test sonore et raccourci vers les réglages du canal. Le réglage final appartient à Android ; une notification interdite, un canal désactivé ou un volume système nul peut encore empêcher le son.
- Écouteurs : surveillance des sessions média autorisées pour remettre Senshinia en priorité après le démarrage d'un lecteur externe, tout en conservant le transfert de l'appui court. Seuil de maintien : **2 000 ms**.
- Spotify et autres lecteurs : la mise en pause au démarrage de l'écoute ou au déclenchement test/SOS reste sans reprise automatique ; la reprise est manuelle.
- Pause vocale : le bouton d'arrêt de la parole reste disponible pendant la synthèse vocale ; la désactivation du micro arrête aussi le TTS.
- GitHub Actions : run **#322**, ID **50954493961**, conclusion **success**, commit a6b11f75e38af2288d1c4f3d83ee4cc258ebbf65.
- Étapes Build preview APK et Upload artifact : succès. La construction de la release signée a été ignorée faute de secrets privés de signature.
- Artefact : senshin-ia-preview-debug-apk, ID **17504246215**, archive ZIP de **26 511 347 octets**, empreinte SHA-256 a5dcc55eebc63b0cd8d8d00eeb33031c4d76fc43ed7bde4fd8b983c0727e6241.
- APK extrait : app-debug.apk, **53 954 001 octets**, paquet Android reconnu ; unzip -t de l'archive sans erreur. SHA-256 APK : 98a1a02c1cf13764186ce7ea29d8ddbee4b1a74e003e27e9838356a16bc3e229.
- Validation matérielle restante sur POCO X7 Pro/HyperOS et écouteurs réels : son du nouveau canal avec sonnerie personnalisée, maintien pause ≥ 2 secondes avec le lecteur actif et écran verrouillé, appui court transmis au lecteur, pause de la musique à chaque démarrage d'écoute, et absence de reprise automatique.

## Version 1.7.7 — musique et priorité des boutons des écouteurs
- Version : **1.7.7**, versionCode **45**, branche `android-native`.
- Commit de code : `2d3eebd26d7f95c5e274d5e40e306997b907e0e7`.
- Fichiers modifiés : `SenshinDeviceActions.kt`, `HeadsetButtonService.kt`, `MainActivity.kt`, `app/build.gradle.kts`.
- Après la fin ou l'interruption d'une réponse TTS, `MainActivity` demande une nouvelle pause des lecteurs externes puis recontrôle après 350 ms, 900 ms et 1 600 ms. Chaque utterance TTS a un identifiant unique pour ignorer les callbacks anciens.
- Toute commande musicale explicite invalide les pauses différées. Une commande explicite de lecture après une pause ne doit pas être annulée par les vérifications liées à la réponse vocale.
- `pauseAllActiveMedia` ne transmet plus MEDIA_PAUSE global lorsqu'une session externe est déjà présente mais à l'arrêt ; la touche MEDIA_PAUSE n'est envoyée en fallback que si Android indique qu'une musique est active.
- Sans accès aux notifications, les commandes lecture/pause/suivant/précédent utilisent la touche média globale Android. Avec l'accès, elles ciblent la session Spotify ; l'identification du titre reste liée à cet accès.
- Le service écouteurs surveille les sessions externes et, sur Android 13+, le propriétaire du routage des touches média. Il tente de réactiver sa session lorsqu'un autre lecteur obtient la priorité et la cède brièvement pour transmettre les appuis courts au lecteur externe.
- Paramètres > Musique et écouteurs : état de l'accès aux notifications Android et bouton pour ouvrir les réglages. L'accès aux notifications est requis pour suivre les sessions et le propriétaire des touches média sur Android standard.
- Le maintien d'urgence reste à **2 000 ms**. Limites : un casque qui ne transmet pas de durée DOWN/UP ne permet pas de reconnaître de manière fiable un maintien ; HyperOS, le firmware et le modèle d'écouteurs peuvent encore détourner les événements.
- GitHub Actions : run **#324**, ID **50956599008**, conclusion **success**, commit `2d3eebd26d7f95c5e274d5e40e306997b907e0e7`.
- Étapes Build preview APK et Upload artifact : succès. La construction de l'APK release signé a été ignorée faute de clé privée/secrets de production.
- Artefact : `senshin-ia-preview-debug-apk`, ID **17505195515**, archive ZIP **26 523 948 octets**, SHA-256 `b07b94b63909f990647a1d946deca07d3bc581302531f06e0d44aceffac5248c`.
- APK extrait : `app-debug.apk`, **53 970 385 octets**, archive vérifiée sans erreur. SHA-256 APK : `0a043cd092436da507cbc9b9d9e12b20e13dba43c05ede8066a3fbb109a2b12c`.
- Essais matériels requis sur téléphone et écouteurs : bouton simple qui met en pause/reprend le lecteur, maintien de 2 secondes, lecture pendant réponse TTS, arrêt après fin TTS, et commande vocale explicite de reprise. Aucune validation matérielle n'est revendiquée par la CI.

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
