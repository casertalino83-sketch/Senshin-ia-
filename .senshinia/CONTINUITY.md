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

## Continuité 1.10.43 — SMS, micro et notification de réveil (2 janvier 2027)

- Branche de travail : `feature/native-dialer-foundation` uniquement ; garder `main` et `android-native` intactes.
- Version candidate : `1.10.43` / code 111.
- Messages : `SenshinMessagesLauncher.sendSms()` utilise `SmsManager` et le callback d'envoi de chaque segment. Après confirmation vocale oui/non, envoi sans ouvrir Messages. Le rôle SMS reste inchangé ; Messages reste l'application par défaut et Android persiste le SMS envoyé dans le SMS Provider. Nouvelle permission `SEND_SMS` à demander au premier envoi. Pas d'accès `READ_SMS`. Les conversations RCS ne sont pas envoyables via cette API.
- Micro : un refus de permission Android ne met plus `microphone_manually_muted` à true. Si SpeechRecognizer est momentanément null, recréer le moteur et laisser Compose raccorder son listener avant de retenter ; réinitialiser explicitement `isStartingSpeechCapture` quand les reprises de transfert sont épuisées.
- Réveil : `MainActivity.onResume()` vérifie les préférences persistantes, rôle Assistant, modèle, permission, pause de transfert et état du dictaphone avant de demander `WakeWordService.resume()`. Ne jamais relancer le micro si une conversation ou un enregistrement est en cours.
- Activité/Enregistrements : garder le correctif `innerPadding` de 1.10.42 ; aucune modification d'écran requise dans cette livraison.
- Build GitHub Actions #791 / run `53252784626` : **success** ; tests unitaires, `assembleDebug` et upload de l'artefact Preview réussis sur le commit `24c7c0b9bb4451fbfd0d701c4cd16ce7dff0de35` (version Gradle 1.10.43 / code 111).
- Artefact Preview ID `18446933409`, archive SHA-256 `eeb0b39c1c2fc32a8e1706a87b65b4ad2d112e787c2bcf85d1cf6540f927dcbc`. APK vérifiée : 54 487 240 octets, SHA-256 `8cd6cb8ec4695e614c374bfe81d7e9aec284df6d443efb1678c8839dcd2ca066`.
- Release signée non produite (secrets privés absents). La livraison est l'APK Preview/debug `fr.senshin.ia.preview` utilisant la clé stable Preview.
- Validation physique POCO X7 Pro / HyperOS restante : essai SMS classique avec SIM/réseau, présence du message dans Messages, reprise du réveil, notification et microphone. Aucun numéro d'urgence ne doit être utilisé pour tester. Ne pas annoncer la validation matérielle avant ces essais.

---

## Continuité 1.10.42 — défilement de l'espace Activité (2 janvier 2027)

- Version candidate 1.10.42 / code 110.
- Corrigé l'oubli du `innerPadding` du Scaffold autour de `SenshinActivityHub`. La barre de navigation inférieure ne doit plus recouvrir la rangée « Enregistrements » ; le contenu défile dans la hauteur visible.
- Ne pas modifier le moteur micro/veille dans cette livraison : il a été explicitement validé par l'utilisateur en 1.10.41.
- Téléphone par défaut toujours bloqué : compléter multi-appels, SIM/PhoneAccount, détail du journal, contacts, écran verrouillé et tests opérateur/appareil avant ROLE_DIALER.
- Build et artefact 1.10.42 à vérifier après le bump de version.

---

## Continuité 1.10.41 — correctifs Assistant et fondations d'appel (2 janvier 2027)

- Branche isolée `feature/native-dialer-foundation` ; ne pas fusionner dans `android-native`.
- Version candidate `1.10.41` / code 109. CI #772 (`53248475582`) : tests unitaires et compilation Preview réussis sur le code avant bump ; contrôler le run déclenché par le bump.
- Assistant : œil cliquable pour démarrer/arrêter la capture ; conversation repliée derrière « Afficher la conversation » ; statut actif différencié du démarrage par `onReadyForSpeech`.
- Capture : 2 reprises automatiques maximum ; recréer le moteur avant la seconde reprise ; interrompre la synthèse TTS si le micro est activé manuellement ; ne pas transférer la capture quand le modèle Vosk n'est pas prêt ; ne pas réactiver la veille sans modèle et permission.
- Réglages : sections Spotify et Sécurité/diagnostics repliables ; accès au réglage Android des notifications plein écran.
- Téléphone : écran InCall et notification persistante pour un appel sortant ; permission `USE_FULL_SCREEN_INTENT` déclarée ; routes audio proposées seulement si Telecom les annonce ; fusion uniquement si un autre appel est `conferenceable`.
- `ROLE_DIALER` n'est pas demandé. Exiger essais POCO X7 Pro/HyperOS : entrant/sortant, réponse/refus, appel manqué, verrouillage, audio, Bluetooth, attente, DTMF, double appel/fusion, SIM et redémarrage. Ne jamais tester avec un numéro d'urgence.
- L'appel d'urgence existant dépend du composeur Android/accessibilité ; ne pas annoncer un appel mains libres garanti.
- Preview et Release : la Preview est séparée du paquet principal ; l'artefact Release signée est indisponible sans clé de signature originale.

---

## Continuité 2 janvier 2027 — correctifs Assistant et fondations d'appel (candidat en validation)

- Branche isolée `feature/native-dialer-foundation` uniquement ; ne pas modifier ou fusionner `android-native`.
- Assistant : œil cliquable pour démarrer/arrêter la capture, conversation repliée derrière « Afficher la conversation », état « Activation du micro » séparé de « Micro actif » confirmé par Android.
- Capture : 2 reprises automatiques max (initiale + 2), moteur recréé avant la dernière reprise, TTS interrompu quand l'utilisateur active le micro ; ne pas forcer le transfert AudioRecord si le modèle Vosk n'est pas prêt ; ne pas restaurer le mot de réveil si modèle/permission absents.
- Réglages condensés : réglage mains libres, accès média, Spotify repliable, sécurité/diagnostics repliables ; lien vers réglages de notification plein écran Android 14+.
- Téléphone : appel sortant ouvre l'écran InCall et garde une notification persistante avec retour/raccrochage ; appel entrant conserve la notification prioritaire plein écran ; `USE_FULL_SCREEN_INTENT` déclaré ; sorties audio activables seulement si Telecom les supporte ; bouton « Nouvel appel » devient « Fusionner » seulement si Telecom fournit une autre communication fusionnable.
- Le rôle `ROLE_DIALER` reste volontairement non demandé. La revue de code ne prouve pas l'absence de régression sur POCO X7 Pro/HyperOS. Exiger essais d'appels entrants/sortants, refus/réponse, appels manqués, écran verrouillé, muet, DTMF, attente, haut-parleur, Bluetooth, double appel/fusion, SIM, retour/relance avant d'envisager le rôle. Ne jamais utiliser un numéro d'urgence comme test.
- La commande d'urgence existante reste distincte et dépend encore du composeur système / accessibilité ; ne pas la présenter comme un appel garanti mains libres.
- Version Gradle inchangée 1.10.40 / code 108 ; incrémenter après CI complet et artifact vérifié.

---

## Continuité 1.10.40 — Messages natif et APK signé

- Tous les nouveaux changements restent sur `feature/native-dialer-foundation`, sans modification de `android-native`.
- Version de build : `1.10.40` / versionCode 108. La CI est ajustée pour signer un APK Release sur cette branche avec la clé privée configurée ; vérifier l'artefact final.
- Les SMS restent exclusivement dans l'application Messages Android. Senshinia n'a plus de boîte de réception ni d'envoi SMS direct, ne demande pas READ_SMS/SEND_SMS, et ne capte plus ACTION_SENDTO. Les commandes vocales de rédaction préparent un brouillon dans Messages après confirmation ; l'utilisateur envoie depuis Messages. Lire/écouter ses conversations ouvre Messages.
- La navigation Senshinia reste à cinq onglets : Accueil, Assistant, Téléphone, Activité, Réglages.
- Le journal d'appels utilise CallLog Android et demande READ_CALL_LOG à l'ouverture. Les appels actifs et notifications d'appel manqué passent par le contrôleur InCall lorsque ROLE_DIALER est attribué.
- Ne pas attribuer automatiquement ROLE_DIALER ou ROLE_SMS. Le rôle téléphone est à demander seulement après installation, essais entrants/sortants, essais d'appel manqué, écran verrouillé, multi-SIM, audio Bluetooth, reprise après redémarrage et validation sur le POCO X7 Pro.
- Le microphone Vosk/SpeechRecognizer reste soumis aux règles et interruptions Android/HyperOS ; ne pas annoncer une disponibilité permanente garantie.
- Les fonctionnalités historiques doivent rester testées : Spotify, Waze/Maps, agenda, tâches, rondes, notes, enregistrements, SOS et contacts d'urgence. Aucun numéro d'urgence réel ne doit être utilisé pour les essais.

---

## Continuité — refonte Senshinia du 1 janvier 2027

La refonte se poursuit uniquement sur `feature/native-dialer-foundation`. La branche `android-native` reste intacte.

La maquette approuvée constitue la référence permanente pour toutes les interfaces : fond noir bleuté, cartes bleu nuit, texte blanc, rouge pour la marque Senshinia, orbite œil au centre et navigation basse Accueil / Assistant / Téléphone / Activité / Réglages.

Déjà raccordé dans cette branche :
- accueil avec raccourcis Appeler / Messages / Agenda / Musique ;
- écran Assistant conversationnel écrit/vocal utilisant les handlers existants ;
- ACTION_DIAL reçu par MainActivity et numéro passé au composeur Senshinia ;
- déclaration manifeste du service InCall, de l'activité d'appel et du récepteur d'actions ;
- appels sortants via Telecom seulement si ROLE_DIALER est détenu, avec le composeur Android en repli ;
- notification entrante/manquée déjà implémentée dans le contrôleur Telecom.

À ne pas confondre avec une version finale : ROLE_DIALER n'est pas demandé ; l'historique n'est pas complet ; la gestion de plusieurs appels n'est pas finalisée ; les appels/micro ne sont pas validés sur POCO X7 Pro / HyperOS ; les SMS natifs et ROLE_SMS restent à concevoir et tester ; le microphone permanent ne peut pas être garanti par l'application indépendamment des restrictions Android/HyperOS.

Le cahier des charges de référence est `docs/SENSHINIA_FINAL_REDESIGN_SPEC.md`. Avant tout autre ajout, contrôler les fonctions historiques et garder un journal de non-régression. Ne jamais tester avec un appel ou un SMS vers un numéro d'urgence réel.

---

# Point de reprise prioritaire — refonte finale (1 janvier 2027)

L'utilisateur a explicitement validé la maquette de quatre écrans et demande maintenant de commencer la refonte complète. Le visuel n'est plus à rediscuter : il est verrouillé (noir/bleu nuit, rouge signature, œil/orbe, mêmes compositions).

Priorités produit :
1. Refaire l'interface complète autour de cinq espaces : Accueil, Assistant, Téléphone, Activité, Réglages.
2. Construire un composeur réel ROLE_DIALER, appels entrants/en cours, notifications et journal des appels manqués, SIM/audio/contrôles selon les capacités Telecom.
3. Construire une vraie messagerie SMS/MMS ROLE_SMS, lecture/écriture vocale et accès 114 par écrit.
4. Fiabiliser le mot de réveil, le double appui écouteurs et le premier démarrage de capture ; états micro réels, reprise automatique bornée, pas de promesse absolue contre Android/HyperOS.
5. Préserver toutes les fonctions existantes et leurs données ; tests non-régression et tests POCO obligatoires.

Le mode urgence actuel appelle via le composeur Android existant (pas encore le composeur Senshinia), envoie des SMS aux proches configurés et envoie le SMS 114 dans le scénario silencieux. Ne pas supprimer ni détourner ce parcours. Les tests ne doivent jamais appeler les numéros d'urgence.

Travail en cours : branche isolée feature/native-dialer-foundation. Ne pas merger dans android-native ni main avant revue, CI et tests réels. Aucun ROLE_DIALER/ROLE_SMS demandé à ce stade. Le cahier des charges exhaustif est dans docs/SENSHINIA_FINAL_REDESIGN_SPEC.md.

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

## Mise à jour 1.10.34 — automatisation bornée du composeur natif

- Senshinia conserve le rôle Assistant et ne demande plus le rôle Téléphone par défaut dans le flux de confirmation d'urgence.
- Après le « oui », le composeur Android habituel est ouvert ; un service d'accessibilité tente un clic uniquement si le numéro exact et un bouton Appeler reconnaissable sont visibles dans le composeur sélectionné.
- Un test manuel via un numéro personnel est ajouté aux paramètres du mode urgence. Il exerce le même chemin sans appeler un numéro d'urgence.
- Aucun succès d'appel n'est déduit du simple clic ; l'appel doit être vérifié sur l'appareil. Échec possible selon HyperOS, l'UI du composeur, le verrouillage et les autorisations.
- Aucun appel d'urgence réel n'a été testé. Rappels de ronde, sons et vibrations non modifiés.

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

## SenshinIA 1.10.23 — continuité volume et priorité GPS (28 décembre 2026)

- Source : branche `android-native`, version 1.10.23 / code 91.
- `MainActivity.processMessage` reconnaît les demandes de hausse/baisse du volume musical et les variantes naturelles légères, moyennes et fortes.
- `SenshinDeviceActions.adjustMusicVolume` agit uniquement sur `AudioManager.STREAM_MUSIC`, avec paliers relatifs à la plage du téléphone (7 %, 20 %, 35 %, au moins un cran) et l'indicateur de volume Android.
- Le retour à l'application précédente après TTS est déjà géré par `speakMusicReply` / `finishAfterWakeCommand`. Vérifier Waze en conditions réelles ; la version n'ajoute pas encore de fenêtre flottante/PiP. L'activité SenshinIA peut recouvrir Waze durant la commande.
- Les contrôles piste suivante/précédente continuent à utiliser les sessions média Android. Ne pas remplacer le correctif Spotify App Remote 1.10.22 ; si l'écran de consentement Spotify n'a pas encore été accepté, l'autorisation peut s'afficher.
- Préserver intégralement le wake word, la reconnaissance vocale, les sons d'alerte, OAuth PKCE, cache chiffré et bibliothèque Spotify.
- **Build vérifié :** GitHub Actions #588 / run `52243726774`, commit source `232bf30a6bee455f29d9e6fe6f872482dc6616bc`, conclusion **success** ; `assembleDebug` et upload artifact terminés.
- **Artefact :** ID `18030040637`, ZIP 26 831 005 octets, SHA-256 `8965e1d50def5cbc9dd250901d7c8ee6bf7d737a8a9c045e079f7fdba9fd1601`.
- **APK Preview :** 54 266 502 octets, SHA-256 `908f7bbb5f9d81d716a08a58a8c4a24677b751fd858d3c46427e4aba676b0156`; ZIP et APK passent `unzip -t`, fichier reconnu comme APK Android.
- **À faire sur POCO X7 Pro/HyperOS :** essai réel du volume léger/moyen/fort dans les deux sens, commandes piste, lancement playlist et retour à Waze. Ne pas déclarer ces essais matériels validés avant leur exécution.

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

## Correctif compilation 1.10.2 — portée de pause audio (27 décembre 2026)

Conserver une seule pause de média dans le chemin d'urgence et de test physique. Aucun appel de pause lié à la parole normale ou au mot de réveil.

## Reprise — priorités utilisateur du 27 décembre 2026

- Agenda : utiliser exclusivement le compte Google `casertalino83@gmail.com`. Ne plus demander de choisir entre plusieurs mails. Lecture de l'agenda filtrée sur le même compte.
- Pause auto : supprimer intégralement la mise en pause déclenchée par voix, y compris au début de la parole Android et à la fin de la synthèse TTS. Les commandes musicales manuelles restent.
- Wake word : priorité absolue au réveil écran éteint. Microphone de reconnaissance du téléphone uniquement ; enlever la surveillance des routes Bluetooth qui pouvait réinitialiser AudioRecord. Garder le diagnostic RMS écran éteint et le verrou CPU.
- Dictaphone : onglet intégré dans Senshinia pour voir, lire, supprimer et créer/arrêter les enregistrements.
- Version 1.10.2 / code 70 ; branche android-native. Aucun test appareil revendiqué avant validation physique POCO X7 Pro.

## CI 1.10.1 — compilation preview réussie (27 décembre 2026)

- Commit source compilé : `eb416147fc8b041507b069f2d04a7302a3a8b22a`.
- GitHub Actions : exécution #461, run ID `52067802250`, conclusion `success`.
- `assembleDebug` et téléversement de l'APK preview réussis.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17958588495`, 26 591 921 octets (archive ZIP).
- APK extraite : 54 036 774 octets ; SHA-256 `376b8d4312ec07f0c45f25a279463e6303e2475150d567efccfcd5f3999f0e04`.
- Release signée ignorée : secrets privés de signature non configurés.
- Limite : compilation vérifiée ; aucun essai physique POCO X7 Pro/HyperOS n'est revendiqué.

---

## Reprise après demande de correction complète — 27 décembre 2026

- Dictaphone : SenshinRecorderService interne branché dans la commande vocale, MediaRecorder dans l'ordre requis, bouton notification Arrêter, double appui des écouteurs pour sauvegarder. Test réel restant.
- Réveil : conservation du même AudioRecord aux transitions écran ON/OFF et lecture READ_NON_BLOCKING ; test écran verrouillé sur POCO restant.
- Pause : confirmation Bluetooth via profil unique exact même si AudioManager omet l'output ; VAD rendu plus sensible. Test Spotify avec écouteurs restant.
- Agenda : choix explicite et mémorisé parmi les calendriers Google si plusieurs calendriers primaires existent. Dire « liste mes agendas », puis « utilise l'agenda [nom] ». La capture promise reste requise pour s'assurer que le bon compte/calendrier est ciblé.
- Version source 1.10.1 / code 69 ; aucun test matériel ni APK validé à ce stade.

## Reprise immédiate — quatre échecs confirmés par l'utilisateur (27 décembre 2026)

- Agenda : toujours pas opérationnel dans l'agenda attendu. Capture promise par l'utilisateur ; ne pas supposer que le calendrier Google sélectionné par le code correspond au calendrier qu'il consulte.
- Pause automatique : aucune pause lorsque le micro entend parler. Examiner d'abord si la notification indique une voix détectée, un défaut d'identification Bluetooth (« écouteurs sport »), ou un refus de MEDIA_PAUSE.
- Mot de réveil : OK écran allumé, KO écran éteint. Diagnostiquer le service microphone, la lecture AudioRecord au verrouillage et le transfert VoiceInteraction/Activity ; l'indicateur RMS de la notification écran éteint est prévu à cet effet.
- Dictaphone : l'application OEM s'ouvre mais la capture ne commence pas. Le flux actuel ouvre `RECORD_SOUND_ACTION` puis attend le clic d'un bouton via le service d'accessibilité. Le service interne SenshinRecorderService est présent mais pas déclaré au manifeste et pas utilisé.
- Ne pas déclarer la version 1.10.0 fonctionnelle. Ne pas produire d'APK sans demande de livraison. Toute correction Android reste sur `android-native`, jamais sur `main`.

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

## Reprise immédiate — Dictaphone et commande vocale d'arrêt (27 décembre 2026)

- Branche exclusive : `android-native`. Ne pas modifier `main`.
- Version de livraison : **1.9.4 / versionCode 62**.
- Base : parcours agenda conversationnel 1.9.3 déjà intégré sur le HEAD précédent.
- Dictaphone OEM : MainActivity ouvre toujours l'application d'enregistrement du téléphone via `MediaStore.Audio.Media.RECORD_SOUND_ACTION`. La veille Vosk est mise en pause pendant la phrase vocale de confirmation, puis relancée 900 ms après l'ouverture du Dictaphone lorsque le mode réveil est activé.
- Pendant `recorder_active=true`, Vosk traite localement « Senshin, arrête l'enregistrement » (ou « Senshin », puis « arrête l'enregistrement » dans les 8 secondes) sans ouvrir l'interface de conversation.
- Arrêt : priorité à l'action `Stop/Arrêter` exposée par la notification du paquet Xiaomi/Android Recorder, via NotificationListenerService. Repli sur le bouton Arrêter visible de l'application via AccessibilityService. Une réponse positive indique que l'action a été envoyée, pas que l'enregistrement a été effectivement finalisé.
- Démarrage automatique : AccessibilityService tente de cliquer une seule fois sur un contrôle visible et explicitement étiqueté Record/Enregistrer, jusqu'à huit essais espacés, et s'arrête s'il détecte déjà un contrôle Stop. Nécessite le service d'accessibilité Senshinia activé et un contrôle exposé par le Dictaphone.
- Si le Dictaphone ne fournit pas son bouton à l'arbre d'accessibilité, l'utilisateur doit démarrer l'enregistrement manuellement. Aucun accès privé ou intent Xiaomi non documenté n'est utilisé.
- Limite micro : le maintien de la veille Vosk pendant l'enregistrement OEM dépend de l'arbitrage audio réel de HyperOS. À tester sur POCO X7 Pro écran verrouillé et écran allumé. Le code n'enregistre pas les paroles détectées dans le journal de notification pendant la session Dictaphone.
- CI précédente 1.9.3 : run `52050446768`, succès, mais APK obsolète pour cette livraison.
- Tests matériels non effectués dans la CI ; compilation et essais sur téléphone doivent être distingués.
- `main` reste inchangée : `f3597ed4daebb8866c05679fe4790ec7d1055314`.

# Senshinia — journal de continuité technique

## Reprise immédiate — après la source 1.9.1 (26 décembre 2026)

- Branche exclusive : `android-native`. Ne pas modifier `main`.
- Dernier changement source : commit `9d480d007ac6bd77e4916092dc572b90cfcb72d6` — `SenshinBluetoothProfile.kt` ; manifeste mis à jour pour les permissions Bluetooth héritées.
- Pour éviter une identité audio anonymisée, l'application compare le nom de sortie audio avec les appareils Bluetooth appairés, puis calcule une empreinte SHA-256 de l'adresse fournie par `BluetoothDevice`. Seul le hash est stocké.
- L'inscription et l'activation refusent les correspondances non uniques ; la pause vocale est désactivée lorsqu'une autre sortie audio Bluetooth est connectée.
- Les anciennes configurations par nom sont migrées uniquement si l'appareil appairé correspondant est unique.
- Version/versionCode toujours 1.9.1/59. GitHub Actions **#435** réussie ; `assembleDebug` et upload de l'APK preview réussis. Artefact `17935477298`, ZIP 26 540 227 octets, SHA-256 `ebb316f28f1fd313ff5524a730f110d2886779360b27a8573794ec7603b88e27`. Release signée ignorée faute de secrets privés.
- Tests POCO X7 Pro requis : enregistrer le casque seul, vérifier la pause à la voix, connecter ensuite une voiture/enceinte et confirmer que la fonction se désactive ; tester aussi deux appareils appairés de même nom si possible.
- Le réveil, Google Agenda, le dictaphone, Waze et Spotify restent non validés matériellement jusqu'aux essais réels.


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


## Senshinia 1.9.0 — reprise technique (26 décembre 2026)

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


Dernière mise à jour : 2026-12-22.

## Reprise immédiate — 1.8.7

- Demande utilisateur : retirer le niveau téléphone intégré à Senshinia, conserver le téléphone Android natif par défaut et garder les commandes vocales ainsi que le mode urgence.
- Senshinia reste Assistant Android uniquement. Aucune activité Dialer ou InCall Senshinia n'est déclarée dans le manifeste.
- UI téléphone retirée : onglet Téléphone, cartes/raccourcis Téléphone et URGENCES de Paramètres, commandes ouvrant SenshinDialerActivity.
- PhoneCallSupport.kt est réduit à un relais TelecomManager.placeCall pour les appels ordinaires ; l'application Téléphone native gère le reste.
- Les appels ordinaires aux contacts restent confirmables par la voix (« oui/non »). Pour 17/112/15/18, « oui » confirme dans Senshinia, puis Android ouvre son composeur prérempli et impose une validation finale à l'écran. Ne pas contourner.
- Mode urgence, contacts chiffrés, SMS/GPS proches, SMS 114, Volume + cinq secondes et mot de réveil restent conservés.
- CI 1.8.6 (#50997960637) réussie. CI 1.8.7 en attente de push ; essais POCO X7 Pro nécessaires.

## Reprise
- Dépôt : https://github.com/casertalino83-sketch/Senshin-ia-
- Branche : `android-native` uniquement ; ne jamais modifier `main`.
- Version de travail : **1.8.7 / versionCode 55** ; CI à lancer après push. Le build précédent 1.8.6 / versionCode 54 a réussi la CI #50997960637.
- Code source : `664df40bcc02dc6adaa9501bba13d823e2981276` ; run #50990204544 : https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50990204544
- **Entrée unique de reprise :** `SENSHINIA_START_HERE.md` ; état : `PROJECT_STATUS.md` ; journal détaillé : `.senshinia/CHANGE_LOG.md` ; feuille de route : `.senshinia/ROADMAP.md`.
- **Réveil 1.8.3 :** le XML de `VoiceInteractionService` manquait `android:recognitionService`, attribut obligatoire ; l'AOSP indique que son absence peut réinitialiser l'assistant système. Ajout d'un service de reconnaissance relais vers le moteur vocal externe, d'un délai d'attente du signal `onReady()` et de diagnostics distincts. Essai POCO X7 Pro en attente.
- **Notifications 1.8.3 :** les alertes/rappels audibles sont configurés `AudioAttributes.USAGE_NOTIFICATION` et suivent le curseur cloche Notifications. Les notifications persistantes de service restent silencieuses.
- **Rondes 1.8.5 :** préavis limité à 0/5/10/15/20/25/30 ; intervalle 45 + avance 5 garde la cible à 45 min et alerte à cible−5. Les valeurs 45/60 antérieures sont normalisées selon l'intervalle. La commande « fais une ronde dans deux minutes » reste un rappel ponctuel unique.
- **Test physique 1.8.5+ :** bouton direct pour armer un test one-shot vers Mamie. Le rôle Téléphone Senshinia n'est plus nécessaire ; l'application native gère l'appel personnel de test.
- **Annonce TTS 1.8.5 :** route haut-parleur et lecture TTS confirmées localement seulement ; ne pas dire que le destinataire entend le message. L'API `InCallService` documente le routage speaker/Bluetooth/earpiece et mute, pas une injection directe dans le flux montant. Le destinataire doit confirmer ; sinon parler directement.
- **Crashes 1.8.4 :** rapport privé et expurgé des plantages non interceptés Senshinia, partage manuel depuis Paramètres > Stabilité ; ne lit pas les crashs ChatGPT.
- **Urgence physique :** seul Volume + du téléphone pendant cinq secondes, via `EmergencyKeyAccessibilityService`. Service Accessibilité à activer manuellement. Aucun maintien long écouteurs pour urgence ; double-appui écouteurs conservé pour ouvrir Senshin.
- **SMS 114 :** en mode silencieux, texte explicite danger / impossibilité d'utiliser le téléphone ou de répondre / appel 17 tenté / position si disponible. Notification d'envoi n'est qu'une acceptation par Android, pas une preuve de livraison ou d'intervention. Le 114 cible notamment sourds, malentendants et aphasiques et peut poser des questions.
- **Appel 17 :** tentative indépendante via composeur d'urgence Android ; pas de détection fiable du décroché ni d'injection TTS ; aucun délai arbitraire.
- **Réveil 1.8.1/1.8.2 :** 512 graphies phonétiques générées ; phrases exactes des captures acceptées sans score, autres alias soumis à score N-best >=0,38 ; deux lectures partielles identiques peuvent déclencher le réveil. Conversation confirmée seulement après `SpeechRecognizer.onReadyForSpeech`, sinon reprise de la veille.
- **Prochaine action obligatoire :** attendre la CI 1.8.7, installer l'APK preview, vérifier un appel vocal vers un contact personnel, un appel entrant via l'application Téléphone native et un test Volume + one-shot vers un numéro personnel. Ne jamais utiliser un numéro d'urgence pour tester. Tester les rondes 45 min / préavis 5 min et le rappel unique de 2 min. Le TTS doit être vérifié par le contact : la lecture locale n'atteste pas sa réception distante. Si Senshinia plante, partager le rapport depuis Paramètres > Stabilité ; pour ChatGPT, utiliser son propre rapport de crash Android.
- **Sécurité :** sans test ponctuel armé et vérifié, le maintien Volume + déclenche le vrai scénario. Ne jamais tester sur 15/17/18/112/114.
- **Historique CI :** 1.8.1 run #346 ; 1.8.2 run #347 ; 1.8.3 run #50976233735 ; 1.8.4 run #50986397056 ; 1.8.5 run #50990204544, tous réussis. La CI ne remplace pas les essais physiques.
## Fonctionnalités ciblées
- Mot de réveil « Senshin » via Vosk et service micro en premier plan.
- Préférence d'écoute persistante entre les lancements.
- Dictée française via moteur SpeechRecognizer Android configuré, alternatives et transcription partielle.
- Gemini Nano / AICore sur l'appareil, sans clé API ni facturation par requête.
- Rappels de ronde et rappels ponctuels à la voix.
- Appels strictement différenciés : forces de l'ordre 17, police municipale via contact enregistré, pompiers 18, SAMU 15, urgences 112.
- Appels ordinaires lancés par commande vocale et gérés par l'application Téléphone Android native.
- L'IA ne déclenche jamais directement les appels ou actions de service.

## Tests réels POCO X7 Pro
1. Autoriser microphone et notifications, sélectionner Senshinia comme assistant Android.
2. Télécharger le modèle Vosk et activer « Écoute locale » ; fermer/réouvrir l'application et vérifier que le mode reste actif.
3. Écran éteint : dire « Senshin », vérifier ouverture accueil, prise de commande et reprise de l'écoute.
4. Vérifier les plannings d'une seule mission : 45 minutes de 20 h à 8 h, une heure de 8 h à 22 h, 50 minutes de 7 h à 13 h avec dernière alerte forcée à 13 h, avance de 5/10 minutes sur les rondes intermédiaires, puis arrêt à l'heure de fin sans rappel le lendemain.
5. Contrôler AICore/Gemini Nano, téléchargement Wi-Fi et questions de suivi.
6. Tester confirmation « oui » / « non » sans appeler un numéro d'urgence réel.
7. Retour utilisateur le plus récent (22/12/2026) : le double-clic ouvre Senshin ; le maintien de deux secondes pour le test d'urgence ne fonctionne toujours pas. Le diagnostic Bluetooth doit être lu dans Paramètres > Urgences pour savoir si des KeyEvent DOWN/UP avec durée sont transmis.
8. Configurer les numéros de maman, papa, Anna et un contact de test directement sur l'appareil ; ne jamais écrire ces numéros dans GitHub.
9. Préparer les autorisations avant la mission : CALL_PHONE ; SEND_SMS si Android permet de l'accorder ; localisation au premier plan puis « Toujours autoriser » ; activer « Senshinia — bouton d'urgence » dans Accessibilité.
10. Tester le SMS de test vers le contact test et vérifier la réception. Tester l'appel vocal vers le contact personnel ; l'application Téléphone Android native doit afficher/gérer l'appel sans annonce TTS Senshinia.
11. Pour le test physique, dire « test appel d'urgence », choisir un numéro personnel, puis vérifier vocalement que le test est armé. Seul le maintien Volume + du téléphone pendant cinq secondes déclenche le test ; le maintien long des écouteurs n'est pas un déclencheur d'urgence.
12. Vérifier que le test appelle uniquement le destinataire choisi, envoie un SMS marqué TEST, ne contacte ni le 17 ni le 114, et se désarme après le premier maintien. Pour annuler, dire « annule le test » ou utiliser le bouton d'annulation dans Paramètres si le test est armé.
13. Dans Paramètres > Mode urgence, activer Volume + : le bouton doit ouvrir directement la fiche Senshinia si le logiciel constructeur le permet. Sinon suivre Accessibilité > Applications installées > Senshinia — bouton d'urgence > Utiliser le service. Revenir dans Senshinia et toucher « Vérifier l'activation de Volume + ».
14. Vérifier qu'un appel entrant et un appel sortant sont gérés par l'application Téléphone Android native ; Senshinia ne présente plus d'écran d'appel personnalisé.
15. Tester l'onglet Rondes 1.7.0 : horaires, fréquence, statut, prochaine alerte, activation et arrêt manuels. Valeurs initiales 08:00–20:00 / 60 minutes si aucune plage existante.
16. Le maintien de deux secondes sur pause/multifonction est implémenté mais signalé non fonctionnel lors du dernier essai utilisateur. Ne pas compter dessus pour une urgence réelle. Le bouton d'alimentation n'est jamais utilisé ; Volume + du téléphone reste le parcours alternatif de cinq secondes.
15. **Ne jamais tester en disant « active le mode urgence » : cette commande appelle réellement le 17. Ne pas appeler le 17 ou le 114 pour tester.** Aucun appel réel ni SMS personnel n'a été effectué par l'environnement de développement.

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
- Historique jusqu'à 1.8.6 : ROLE_DIALER était requis pour l'ancienne interface d'appel Senshinia. Ce rôle n'est plus demandé en 1.8.7.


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
- Ancien comportement (avant 1.8.7) : ROLE_DIALER permettait d'utiliser l'écran d'appel Senshinia depuis Contacts. Ce composant a été retiré.
- PhoneLookup conserve l'affichage du nom pour un numéro saisi manuellement si READ_CONTACTS est accordé.
- Version cible : 1.4.1 / versionCode 25.


## Validation CI — 1.4.1
- Commit compilé : `abeda57c70940da0a04d6d2392825b6397c6d1cf`.
- GitHub Actions run `50474771740` terminé avec succès.
- Artefact `senshin-ia-preview-debug-apk`, ID `17304801338`.
- APK contrôlé : `Senshinia-1.4.1-preview.apk`, SHA-256 `00f80472d98b21edd3f5e4b63632c94d3ed8f7c2d6ebfc8493cbef0520d04443`.
- Tests matériels actuels : commande vocale d'appel vers un contact, appel entrant géré par le téléphone natif, déclencheur physique Volume + et réveil Senshin.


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


## Reprise immédiate — 20 décembre 2026 / version 1.5.2

### Point de départ vérifié
- Dépôt : `casertalino83-sketch/Senshin-ia-`.
- Branche native : `android-native` (ne pas modifier `main`).
- Dernier commit avant ce chantier : `961b739d260f5e7410cf68d1a115b3baaa9bf6b6`.
- Dernière version dont l'APK a été compilée et vérifiée : 1.5.0 / versionCode 26 ; source compilée `2edd14578444b22d42d782602408f116046af074`; CI run `50511537851`; artefact `17318548338`; SHA-256 APK `b3f955390476e35776c5adc88951f657b47dd86dc48b7b9a94805133a888be72`.
- Correctif 1.5.1 / versionCode 27 : commit de code `fbf38101bd5f157c311545e0a5f04c93b3a9a389`; CI run `50606027168` terminé avec succès; artefact `17357683104`; SHA-256 APK `4e64a1fa0e1c37144c23e161aa2062b0c460b2f7fe5b4cf35e7454468e2f00a6`.
- Le fichier `.senshinia/CHANGE_LOG.md` est le journal technique versionné à alimenter après chaque intervention : demande, diagnostic, fichiers, détails, choix, permissions, compilation, tests réels et tâches restantes. La validation de 1.5.1 y est inscrite.
- Le dépôt est public : aucun mot de passe, clé, numéro personnel ni contenu réel de main courante ne doit y être inscrit.

### Ce qui vient d'être modifié en 1.5.1
- `MainActivity.kt` : l'œil de l'accueil est maintenant un toggle. Premier appui = démarrer la session ; deuxième appui = annuler la capture, arrêter la session, annuler une confirmation d'appel éventuelle et reprendre Vosk si configuré.
- `MainActivity.kt` : les rappels Assistant/écouteurs reçus via `voiceRequestToken` sont eux aussi des bascules : déclencher une nouvelle fois pendant une session en cours arrête l'écoute.
- `MainActivity.kt` : ignore les callbacks de reconnaissance qui arrivent après l'arrêt de la session.
- `HeadsetButtonService.kt` : ajoute la détection différée sur `onPlay()` et `onPause()`, pas uniquement sur les événements bruts `PLAY_PAUSE` / `HEADSETHOOK`. Un seul appui est transmis au lecteur après 500 ms ; un deuxième appui dans la fenêtre lance Senshin.
- `app/build.gradle.kts` : version 1.5.1, versionCode 27.
- Aucun changement Spotify/GPS/agenda dans ce correctif.

### Limite importante du raccourci écouteurs
- La session MediaSession de Senshin ne reçoit les boutons que lorsqu'Android lui achemine l'événement. La documentation Android précise que `onMediaButtonEvent` est appelé lorsque la session a la priorité la plus élevée. Un lecteur actif ou une interception propriétaire HyperOS/casque peut donc garder la touche. Ne pas promettre une compatibilité universelle avant essai physique.
- Un double appui ouvre la conversation ; il ne crée pas à lui seul un modèle structuré de main courante. L'utilisateur doit ensuite dicter son contenu. La main courante métier structurée reste à construire.

### Tests réels à effectuer sur POCO X7 Pro
1. Ouvrir Senshinia une fois ; vérifier que la notification du service écouteurs apparaît.
2. Avec Spotify en lecture, vérifier qu'un appui simple pause/reprend toujours la musique (avec le délai de détection).
3. Double appui sur le bouton de l'écouteur depuis l'écran éteint ; vérifier que Senshinia s'ouvre et commence l'écoute.
4. Redouble appui lorsque la session vocale est déjà active ; vérifier que le micro s'arrête.
5. Appuyer sur l'œil pendant l'écoute puis de nouveau pour démarrer.
6. Fermer la session pendant la demande « oui/non » d'appel ; vérifier que l'appel en attente est annulé.
7. Si « Écoute locale » est active, vérifier qu'un arrêt manuel coupe aussi Vosk, que le micro reste coupé après fermeture/réouverture, et qu'un nouveau geste le réactive.

### Fonctionnalités et limites à ne pas oublier
- Spotify 1.5.0 : ouvrir, lecture/pause, suivant/précédent, titre en cours. La lecture directe d'un titre demandé par nom n'est pas encore implémentée ; ne pas prétendre que « mets [titre] » fonctionne déjà.
- GPS 1.5.0 : passe une destination à Google Maps ; le calcul d'itinéraire et la navigation sont réalisés par l'application Maps, pas par le moteur Senshin.
- Agenda 1.5.0 : création par formulaire prérempli qui doit être sauvegardé par l'utilisateur ; lecture du jour après permission calendrier.
- Notes et tâches vocales disponibles ; le modèle détaillé de main courante de sécurité (heure/lieu/faits/actions/suites, relecture et sauvegarde) est une fonction à concevoir et tester séparément.
- Pas de test physique réalisé par l'assistant ; les retours du POCO sont la source de vérité pour le comportement Bluetooth, le micro, les permissions et HyperOS.


## Dernier correctif validé — version 1.5.2 / 20 décembre 2026

### Point de reprise le plus récent
- Version installable de test compilée : 1.5.2 / versionCode 28.
- Commit source : 8bace9fc14363cf24c843b492abb63fed29c2868.
- CI GitHub Actions run 50606752156, succès ; Build preview APK BUILD SUCCESSFUL in 55s ; Upload artifact réussi.
- Artefact 17357873694. APK extraite, ZIP et APK contrôlés sans erreurs ; taille APK 53 879 763 octets ; SHA-256 ba5a6f0ef6aabff399672f1694d5752a5ab5b9efeb85a7a9844c82216334eeca.
- Fichier local produit : /mnt/data/Senshinia-1.5.2-preview.apk.
- Le journal .senshinia/CHANGE_LOG.md consigne les exigences, diagnostics, fichiers, détails techniques, validations et tests restants.

### Changement précis depuis 1.5.1
- Le verrou local microphone_manually_muted sépare l'intention « micro désactivé manuellement » de la préférence « mode réveil local Vosk activé ».
- Un appui sur l'œil ou un nouveau double appui écouteur appelle startListening(), efface le verrou OFF, puis ouvre la capture.
- Un appui sur l'œil ou le geste répété lorsque la session est active appelle stopVoiceSession() : la capture SpeechRecognizer est annulée, les callbacks tardifs sont ignorés (protection ajoutée en 1.5.1), les confirmations d'appel sont annulées, la valeur OFF est sauvegardée et le service Vosk est arrêté. Pas de reprise automatique Vosk dans cet état.
- Le verrou est consulté par LaunchedEffect(resumeCounter) au retour dans l'activité et par SenshinVoiceInteractionService.onReady() pour ne pas redémarrer Vosk lors de la réinitialisation de l'assistant système.
- Après fermeture naturelle d'une conversation sans arrêt manuel, Vosk continue de reprendre si sa préférence reste activée ; cette reprise est bloquée uniquement par le verrou OFF.
- Un refus de permission micro conserve l'état OFF et arrête le service de veille.
- Aucun droit Android supplémentaire ni clé distante/API n'a été ajouté.

### Fichiers modifiés pour 1.5.2
1. app/src/main/java/fr/senshin/ia/MainActivity.kt : clé SharedPreferences, état Compose, initialisation et garde de démarrage, démarrage/arrêt microphone, arrêt du service Vosk, verrou sur les reprises auto, état visuel, refus de permission.
2. app/src/main/java/fr/senshin/ia/SenshinVoiceInteractionService.kt : lit microphone_manually_muted avant tout démarrage du service de réveil.
3. app/build.gradle.kts : version 1.5.2 / versionCode 28.

### Tests matériels requis
- Mode réveil Vosk activé, lancer une conversation, arrêter par l'œil, vérifier que Vosk se ferme également et qu'aucune capture micro ne continue.
- Fermer/réouvrir Senshinia et vérifier que le micro reste coupé.
- Réactiver par l'œil et par le double appui des écouteurs.
- Refaire le test écran verrouillé et vérifier que le bouton des écouteurs est réellement routé à la MediaSession Senshin.
- Vérifier l'appui simple pause/lecture Spotify, double appui, double appui en conversation et arrêt pendant une confirmation d'appel.
- Les tests matériels ne sont pas exécutés par GitHub Actions. Le double appui dépend du routage Android/HyperOS et du casque.

### Sujets différés conservés
- Spotify : lecture directe d'un titre/artiste/playlist demandé par nom non implémentée.
- GPS : Senshin transfère la destination à Google Maps ; le moteur de navigation reste Maps.
- Agenda : événement proposé dans le formulaire Android, qui doit être sauvegardé par l'utilisateur.
- Main courante de sécurité structurée : la dictée de notes existe, mais un véritable modèle métier date/heure, lieu, faits, actions, suites, relecture et sauvegarde reste à développer.


## Directive permanente — poursuivre et faire progresser Senshinia

Senshinia est un projet vivant à continuer de développer. La mission ne se limite pas à terminer une liste de commandes vocales ni à appliquer ponctuellement une correction : il faut améliorer progressivement l'ensemble de l'application, dans toutes ses dimensions, en conservant ce qui fonctionne déjà.

À chaque nouvelle session, même si la demande immédiate porte sur un détail :
1. Reprendre le dernier état réel de `android-native`, lire ce fichier, `PROJECT_STATUS.md`, `.senshinia/ROADMAP.md` et les dernières entrées de `.senshinia/CHANGE_LOG.md`. Examiner le code concerné avant toute conclusion.
2. Garder une vision globale de Senshinia : assistant vocal et IA, écoute mains libres et Bluetooth, téléphone et appels, sécurité et urgences, rondes, main courante et rapports, notes et tâches, rappels, agenda, musique, GPS, contacts, interface, paramètres, accessibilité, confidentialité, performances, stabilité, installation et mises à jour.
3. Repérer les fonctions incomplètes, les limites connues, les bugs, les incohérences d'interface, les commandes mal comprises, les permissions trop intrusives, les risques de perte de données et les tests manquants. Distinguer clairement ce qui est codé, compilé, testé sur appareil et réellement validé.
4. Tenir un backlog évolutif et priorisé : sécurité et fiabilité d'abord, bugs et régressions ensuite, fonctions utiles et demandes de l'utilisateur, puis confort et améliorations secondaires. Proposer spontanément la prochaine amélioration pertinente lorsque cela aide à faire avancer le projet, sans imposer de changement majeur.
5. Préserver l'identité de Senshinia : un assistant personnel pratique, rapide, fiable, naturel à la voix, utilisable téléphone en poche, avec une interface claire et cohérente. Améliorer l'expérience complète, pas seulement ajouter des fonctionnalités.
6. Ne pas considérer une fonction comme terminée parce qu'elle figure dans un document ou une feuille de route. Vérifier le code, les permissions, les cas d'erreur, les comportements hors ligne, les interactions entre fonctions et les limites Android/HyperOS.
7. Ne jamais casser une fonction existante pour en ajouter une autre. Prévoir des tests de non-régression et des solutions de repli explicites.
8. Continuer à privilégier le traitement local et les solutions sans frais récurrents. Aucun service payant, abonnement, API distante, collecte ou partage de données, ni permission sensible supplémentaire sans en expliquer l'utilité et obtenir l'accord de l'utilisateur.
9. Avant chaque modification : vérifier le dernier commit et l'état de la branche. Développer exclusivement sur `android-native`, jamais sur `main`. Pour chaque livraison, mettre à jour le statut, la feuille de route et le journal détaillé, incrémenter la version si nécessaire, lancer la CI, inspecter les logs et contrôler l'APK.
10. Maintenir une liste claire des prochaines étapes et des tests réels à effectuer sur le POCO X7 Pro et les accessoires utilisés. Ne jamais présenter une compilation réussie comme une validation matérielle.

Cette directive vaut pour toutes les futures conversations et sessions de développement. Objectif de fond : faire évoluer Senshinia continuellement vers une application complète, cohérente, fiable et réellement utile au quotidien et dans le travail de sécurité, sans perdre l'historique ni les décisions déjà prises.


## État de reprise — version 1.5.3 (21 décembre 2026)
- Dernier commit de code : `dc5d1f21ff833b5ecd29932fd52a45ad7a23c2ef`. Les documents ont été synchronisés après ce commit sur la même branche `android-native`.
- Build final : GitHub Actions run 207 / ID `50908791141`, succès. Artefact `17484047089`. SHA-256 APK : `487b5fb74fbe3d95b6570ff2702306438fdc28f609d30cc5df5982d36ba8de93`.
- L'onglet Rondes et sa page ont disparu. La configuration se fait par la voix ; les notes ne sont pas supprimées. Les plages de rondes sont quotidiennes, peuvent traverser minuit, sonnent par défaut à l'heure prévue et s'arrêtent à la commande vocale.
- Pour régler une avance : « préviens-moi 5 minutes avant chaque ronde » ou « préviens-moi 10 minutes avant ». Pour annuler l'avance : « préviens-moi à l'heure pour les rondes ».
- Le fichier audio de notification est local (quatre bips). Les notifications peuvent aussi vibrer. L'accès spécial « Alarmes et rappels » peut être requis pour une ponctualité exacte sous Android récent.
- L'intent `ACTION_VOICE_COMMAND` est déclaré dans le manifeste ; le service casque consomme les relâchements des événements média afin qu'ils ne retombent pas sur le système.
- **À ne pas considérer comme validé avant essai réel :** double appui avec écouteurs Bluetooth sur POCO X7 Pro/HyperOS, alerte sonore à volume de service, écran verrouillé, mode Ne pas déranger, Spotify et restauration après redémarrage.
- Run 204 a échoué avant correction de l'import Calendar ; run 205 est passé après la correction ; run 207 est le build final complet et réussi.


## État de reprise — version 1.5.4 (21 décembre 2026)
- Dernier commit de code : d0284d5c133d3ddae6fba1d7bca2f22209e45b47. Version 1.5.4 / versionCode 30.
- CI run 212 / ID 50917387686 : succès. Artefact 17489190112. SHA-256 APK : f978ac8038f93e48234ede7375a6371aa93b3d3d7789a00efa4164d54b3dd619.
- Les rappels de ronde sont maintenant bornés à une seule plage pour une seule mission. La fin est incluse et reçoit toujours l'alerte finale exacte ; ensuite le planning se désactive et ne repart pas le lendemain. Toute nouvelle mission nécessite une nouvelle commande.
- Le planning sans début/fin n'est plus accepté ; Senshin demande les deux horaires. Les anciennes répétitions illimitées sans plage ne sont pas restaurées.
- Retour utilisateur : double appui écouteur fonctionnel sur son appareil après installation de la version précédente.
- **Demande à concevoir avant implémentation :** mode urgence vocal et manuel par appui long unique d'environ 5 secondes sur pause ; SMS de localisation à trois contacts de confiance et contact du 17. Il faudra valider le comportement Android/écouteurs, les rôles et permissions sensibles, les restrictions d'appels d'urgence, un protocole anti-erreur et un test sans communication réelle. Ne pas inscrire numéros privés dans le dépôt public.
- **Backlog suivant :** planning de travail réutilisable avec jours travaillés, site, début/fin de service et fréquence des rondes. Non implémenté.


## État de reprise — version 1.5.7 (22 décembre 2026)
- Dernier commit de code : `ef9fd4850b3dc784b3f4013e4c3c00252f745735`, version 1.5.7 / versionCode 33.
- CI run 223 / ID `50925738398` : succès. Artefact `17492325798`. APK SHA-256 : `ef9fa3191076977b466c4d0830a4b941f19f9df4693e0d2a2d9b757c9e8e7f5a`.
- Mode urgence codé : commande vocale déclenche le vrai appel au 17 sans confirmation ; maintien physique 5 s du bouton pause ou de Volume + déclenche le scénario silencieux ; SMS de localisation aux trois proches configurés ; SMS au 114 dans le scénario silencieux.
- Le mode test physique est limité à 2 minutes et une seule utilisation, et redirige uniquement le maintien physique vers le contact de test. La commande vocale ignore le mode test et appelle le 17. Ne jamais utiliser la commande vocale comme test.
- Les coordonnées des proches et du contact de test sont stockées chiffrées sur l'appareil, jamais dans le dépôt. Aucun numéro privé n'a été ajouté au Git.
- Les boutons de préparation demandent CALL_PHONE et SEND_SMS, donnent accès à la localisation et ouvrent les paramètres pour autoriser « Toujours ». SEND_SMS peut rester inaccessible si l'installateur n'a pas allowlisté la permission ; il faut vérifier sur l'appareil.
- Android utilise toujours son composeur préchargé pour les appels d'urgence. L'annonce TTS via InCallService peut donc ne pas être exécutée/entendue sur un appel au 17. Test du message uniquement via un contact personnel ; même ce test ne garantit pas la route d'urgence système.
- Les annonces TTS en attente expirent après 90 s.
- Mot de réveil amélioré : Vosk jusqu'à 10 hypothèses, recherche du token Senshin dans les transcriptions plus longues. Le petit modèle français reste générique et doit être testé dans le bruit ; aucune personnalisation vocale ou identification du locuteur n'est implémentée.
- **Essais POCO X7 Pro/HyperOS à faire avant usage réel :** autorisations ; position écran verrouillé ; SMS test reçu ; appel de test et confirmation du TTS entendu ; pause 5 s et Volume + 5 s en mode test ; double appui et appui simple Spotify ; mot de réveil seul et dans une phrase en environnement calme/bruyant.
- La transmission d'un SMS au 114 est un premier signalement si parler est réellement impossible/dangereux ; les régulateurs peuvent demander des informations complémentaires, ce qui n'est pas automatisé par Senshinia.
- Backlog : fiabilisation spécialisée du mot de réveil ; étude de personnalisation à la voix sans biométrie intrusive ; planning de travail réutilisable des jours/sites ; Spotify.


## État de reprise — version 1.5.8 (22 décembre 2026)
- Dernier commit de code : `0dddd794f7a95f7d0565e43af0aa90489ca5a2b5`, version 1.5.8 / versionCode 34.
- CI run 230 / ID `50928992649` : succès. Artefact `17492872407`. APK SHA-256 : `f4915b7ae053311d55a783914c4f03c227eaecf7c986e5c9a0b7eb7282e372af`.
- Le test physique temporisé persistant de 1.5.7 est supprimé. Plus aucune préférence `emergency_test_mode_until` n'est lue ou écrite par le code courant.
- Test vocal : « Senshinia, faisons un mode test d'urgence ». Senshinia demande le destinataire et accepte les contacts d'urgence configurés (Maman/Papa/Anna), un contact Android ou un numéro dicté.
- Le destinataire de test est stocké uniquement en mémoire pendant 60 secondes au maximum. Il est consommé par le premier maintien physique de cinq secondes, puis effacé. Il ne peut pas survivre à la fermeture du processus, au redémarrage ou à une mise à jour.
- Pendant ce test physique : SMS TEST + appel test au seul destinataire choisi ; aucun appel au 17 ou 114 et aucun SMS d'urgence aux contacts de confiance. Les numéros de secours sont refusés comme destinataires de test.
- Pour recommencer après un échec : relancer explicitement « mode test d'urgence » et choisir à nouveau le destinataire. Une commande d'urgence vocale réelle annule toujours le test et suit le vrai parcours vers le 17.
- Le bouton de configuration Volume + tente l'écran direct Android `ACCESSIBILITY_DETAILS_SETTINGS` avec le ComponentName de `EmergencyKeyAccessibilityService`, puis ouvre Accessibilité générale si le fabricant ne reconnaît pas le lien. L'utilisateur doit activer le commutateur « Utiliser le service » manuellement. L'application lit l'état de `ENABLED_ACCESSIBILITY_SERVICES` et permet une actualisation.
- **Essais POCO X7 Pro/Samsung requis :** vérifier l'ouverture de la fiche de service sur le constructeur ; activer manuellement le service ; confirmer l'état actif dans Senshinia ; armer le test vocal avec un destinataire personnel ; tester un seul maintien pause 5 s puis réarmer pour tester Volume + 5 s ; confirmer que chaque test appelle uniquement le destinataire et envoie un SMS marqué TEST ; vérifier que le vrai scénario revient après consommation/expiration/redémarrage.
- Aucun test matériel n'est revendiqué. La CI valide uniquement la compilation et l'archive APK.


## État de reprise — version 1.5.9
- Le déclencheur vocal reconnaît maintenant « test appel d'urgence » / « fais un test d'appel d'urgence » comme demande de test physique, et demande le numéro ou le contact à appeler.
- Un contact Android, un contact configuré ou un numéro directement dicté est accepté. Le numéro personnel est autorisé par la validation actuelle, sauf s'il s'agit d'un numéro d'urgence.
- Le prochain maintien physique de cinq secondes appelle uniquement le destinataire de test et envoie le SMS marqué TEST. Une seule utilisation ; état non persistant en mémoire du processus, sans minuteur d'expiration, annulé au prochain maintien, à une annulation vocale ou à l'arrêt du processus.
- Version 1.5.9 / versionCode 35 ; la compilation CI et l'APK doivent encore être vérifiés. Essai matériel POCO/HyperOS/écouteurs restant à effectuer.

 
## État de reprise — version 1.6.0
- Ajout d'une notification CALL persistante pendant un appel : nom du correspondant, chronomètre Android, toucher pour revenir à SenshinCallActivity et actions haut-parleur / micro / raccrocher. Les appels entrants ont répondre / refuser.
- La notification dépend de POST_NOTIFICATIONS ; le test appareil POCO X7 Pro / HyperOS reste obligatoire.
- L'écran d'appel existant conserve mute, haut-parleur, pause/reprise et clavier DTMF. La durée était déjà visible dans l'écran et l'est maintenant aussi dans la notification.
- Version 1.6.0 / versionCode 36 ; vérifier le build CI avant diffusion.


## État de reprise — version 1.7.1
- Version cible : 1.7.1 / versionCode 39 ; branche de travail `android-native` uniquement.
- L'écran Rondes corrige l'interpolation Kotlin et doit désormais afficher la plage réelle `HH:mm → HH:mm`. Les horaires nocturnes 20:00–08:00 doivent s'arrêter à 08:00 ; la prochaine journée ne démarre pas automatiquement.
- Les demandes « qui est ton créateur ? » et « présente-toi / qui es-tu / à quoi tu sers ? » ont des réponses explicites. Le créateur est présenté comme Caserta Lino.
- Le service d'accessibilité observe Volume + et les boutons Piste suivante/précédente des appareils externes si Android les transmet ; Pause/Alimentation restent exclus. Il ne bloque pas les commandes physiques.
- Limite : si le firmware transforme la pression longue en un simple événement ponctuel avant cinq secondes, Android ne fournit pas la durée réelle à Senshinia. Obtenir la marque et le modèle exacts des écouteurs pour décider d'un mapping fiable.
- Vérifier le build CI, contrôler l'APK, puis tester le planning et les raccourcis sur le POCO X7 Pro. Les tests d'appel/SMS physiques doivent viser uniquement un numéro personnel.


## État de reprise — version 1.7.2
- Version cible : 1.7.2 / versionCode 40 ; branche android-native uniquement.
- Le nom correct et unique à utiliser est **Caserta Lino**.
- Préécoute du script du 17 : demander « qu'est-ce que tu dis aux forces de l'ordre ? », « fais-moi écouter le message du 17 » ou « lis le message d'urgence ». Cette action est locale et ne lance aucun appel/SMS. Ajouter « vocal » pour le script de commande vocale ; sans précision, le script physique silencieux est lu.
- Geste écouteurs : le service HeadsetButtonService surveille désormais un maintien de trois secondes sur les codes Bluetooth pause/play/multifonction et MEDIA_NEXT si les événements bruts sont transmis. Les appuis courts gardent leur fonction et la touche d'alimentation n'est pas utilisée. Volume + du téléphone reste surveillé cinq secondes par le service Accessibilité.
- Limite : si le firmware ne transmet pas ACTION_DOWN/ACTION_UP avec une durée fiable (par exemple s'il émet seulement un callback piste suivante ponctuel), le maintien ne peut pas être détecté. Vérifier avec le modèle réel.
- Pour un essai physique, armer d'abord « test appel d'urgence » avec un numéro personnel ; ne jamais tester sans test armé car le geste déclenche sinon le vrai scénario d'urgence vers le 17.


## État de reprise — version 1.7.3
- Version cible 1.7.3 / versionCode 41 ; branche android-native.
- Message d'urgence : demande maintenant de dépêcher immédiatement une équipe de secours sur place sans attendre un nouvel échange.
- Audio pendant l'appel : TTS sur haut-parleur, micro de l'appel explicitement démuté pendant et après la lecture. L'écran/notification affiche l'état TTS. La transmission réelle des sons ambiants dépend de l'anti-écho, du microphone, du casque, de l'opérateur et du réseau ; ne jamais promettre qu'elle est garantie.
- Geste écouteurs : maintien pause/multifonction ramené à 2 secondes. HeadsetButtonService enregistre le dernier KeyEvent (code, DOWN/UP, durée visible, device) ou callback onPlay/onPause/onSkipToNext.
- Paramètres > Urgences permet d'actualiser « Diagnostic Bluetooth ». Si le résultat montre uniquement un callback sans durée, le firmware n'expose pas le temps de maintien et il faut une autre combinaison (par exemple séquence multi-pressions) ou un geste spécifique au modèle. Ne pas déclencher le vrai SOS pour tester.
- Pour un test, armer le mode test ponctuel vers un numéro personnel avant de maintenir pause 2 secondes ou Volume + 5 secondes. Sans test armé, l'appui lance le vrai scénario d'urgence.


## État de reprise — version 1.7.4
- Version cible : 1.7.4 / versionCode 42 ; branche android-native.
- Limite Android fondamentale : les appels d'urgence utilisent le composeur Téléphone préchargé même si Senshinia remplit ROLE_DIALER. Senshinia ne peut pas garantir que son InCallService reçoit le 17, ne peut pas injecter son TTS dans le flux d'urgence et ne peut pas imposer l'état du micro au composeur système.
- En conséquence, EmergencySupport ne place plus d'annonce en attente pour le numéro 17 ; la notification prévient que l'annonce automatique et le contrôle du micro ne sont pas garantis. La personne doit parler directement à l'opérateur si elle le peut.
- Le script d'urgence reste écoutable localement depuis la commande de préécoute. Cette préécoute ne contacte personne et ne signifie pas que le 17 entendra le texte.
- L'InCallService de Senshinia et le TTS restent utiles pour les appels personnels de test, si Android transmet l'appel à Senshinia (rôle Téléphone par défaut). Ce test ne valide pas le chemin 17.
- Le mode urgence demande de dépêcher immédiatement une équipe sur place ; l'envoi réel reste une décision des secours et ne peut être garanti par l'application.

## Version 1.7.5 — état vocal du test, audio et pause de la voix
- Le mode test physique ponctuel possède deux commandes vocales distinctes : demander son état et le désarmer. Les réponses précisent qu'il s'agit du test à usage unique, pas de l'état d'une alerte réelle. Un test non armé signifie qu'un geste physique déclenchera le vrai scénario d'urgence.
- « Désactive le mode urgence/test » est traité avant l'activation réelle : le parseur ne doit jamais confondre « désactive » avec « active ». Cette commande ne peut pas arrêter un appel ou une alerte réelle déjà lancés.
- MainActivity.kt : démarrer une écoute met en pause les sessions médias externes ; le son n'est jamais relancé automatiquement. La commande « reprends la musique » reste le moyen de reprise.
- MainActivity.kt : bouton d'arrêt immédiat de la synthèse vocale sur l'accueil ; couper le micro arrête également le TTS et annule une éventuelle confirmation d'appel en attente.
- EmergencySupport.kt : le déclenchement physique (test compris) et le déclenchement vocal mettent aussi la musique en pause.
- EmergencySupport.kt et MainActivity.kt : migration des canaux de notifications afin de conserver le son personnalisé de l'ancien canal ; son de notification de secours si aucun son n'était défini. L'usage audio des rappels de ronde est réglé sur notification plutôt que sur alarme.
- HeadsetButtonService.kt : seuil maintenu à 2 secondes. Les callbacks Bluetooth sans horodatage ne donnent toutefois aucune durée mesurable ; le diagnostic reste nécessaire si le casque ne transmet pas DOWN/UP.
- Version cible : 1.7.5 / versionCode 43. Compilation CI puis tests physiques sur POCO X7 Pro/écouteurs et essai réel du son de notification restent obligatoires. Aucun appel réel ni aucun test matériel n'est revendiqué.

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
