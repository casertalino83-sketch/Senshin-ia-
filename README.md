# Senshinia — application Android native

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


> **Développement / reprise entre conversations :** commencer par [SENSHINIA_START_HERE.md](SENSHINIA_START_HERE.md), puis consulter PROJECT_STATUS.md et .senshinia/CONTINUITY.md.

## Version

- Version de développement : **1.9.0** (versionCode 58), branche `android-native`
- Senshinia reste l'assistant Android ; les appels passent par Android Telecom et l'application Téléphone préinstallée.

## Appels et mode urgence — version 1.8.7

- Le composeur, l'écran d'appel, l'onglet Téléphone et le service d'appel personnalisés de Senshinia sont retirés.
- Les commandes vocales « appelle [contact] » restent disponibles avec confirmation orale « oui/non ». Pour un appel ordinaire, Senshinia remet l'appel à Android Telecom ; l'application Téléphone préinstallée gère l'interface et l'audio.
- Pour 17/112/15/18, Senshinia demande une confirmation orale, puis ouvre le composeur Android prérempli. Android impose une validation finale à l'écran pour une application tierce qui n'est pas le composeur par défaut ; Senshinia ne contourne pas cette protection.
- Le mode urgence, les contacts chiffrés, les SMS aux proches, la position GPS Senshinia, le SMS au 114, les déclencheurs physiques et le mot de réveil sont conservés.
- Aucun haut-parleur n'est forcé et aucun message TTS d'urgence n'est prétendu audible par le correspondant.
- Pour un appel d'urgence réel, Android peut fournir la localisation native selon la compatibilité du téléphone, du réseau et du numéro. Les SMS GPS Senshinia sont un canal distinct et ne garantissent pas la réception.

## Fonctions

- Accueil conservé avec bouton vocal central et affichage de la dernière réponse. Le réveil « Senshin » déclenche un START forcé distinct du double-appui. La conversation n'est confirmée qu'après `SpeechRecognizer.onReadyForSpeech`, quand le micro de commande est réellement prêt ; sinon l'échec est signalé et la veille reprend.
- `voice_interaction_service.xml` déclare le service `SenshinRecognitionService` requis par Android ; celui-ci relaie les requêtes vers le moteur vocal externe configuré sans se rappeler lui-même. Le lancement du mot de réveil attend le vrai signal `VoiceInteractionService.onReady()` au lieu d'échouer immédiatement si Android est encore en train de rattacher le service.
- Icône Android adaptative Senshinia : œil rouge minimal sur fond gris anthracite, comme l'icône de référence.
- Navigation Accueil, Rondes, Notes et Paramètres ; le planning de rondes peut être réglé à l'écran ou à la voix.
- Rappels de ronde vocaux, limités à une seule plage de service : début/fin, intervalle, plages traversant minuit, dernière alerte garantie à l'heure de fin et arrêt automatique. Préavis réglable : 0, 5, 10, 15, 20, 25 ou 30 minutes maximum, toujours inférieur à l'intervalle réel ; la fréquence des rondes n'est pas décalée. Aucune relance le lendemain.
- Rappel de ronde ponctuel : « fais une ronde dans deux minutes » programme une seule alerte et ne crée pas de planning répétitif.
- Notes de service locales avec heure réelle de saisie et heure des faits séparée si elle est dictée.
- Recherche, lecture, suppression et export manuel des notes.
- Notes et contacts chiffrés en AES-GCM avec clé conservée dans Android Keystore.
- Contacts professionnels séparés des favoris personnels.
- Jusqu'à dix favoris personnels, enregistrés localement et appelables par commande vocale.
- Ouverture de l'application Contacts Android habituelle ; les appels passent par l'application Téléphone par défaut sélectionnée dans Android.
- Confirmation vocale obligatoire avant les appels lancés par commande Senshinia.
- Senshinia demande uniquement le rôle Assistant Android ; l'application Téléphone native reste indépendante.
- Android gère les appels entrants et sortants avec son application Téléphone habituelle ; Senshinia n'a plus d'interface d'appel propre.
- Partage volontaire de la position uniquement à la demande.
- Mode urgence vocal « active le mode urgence » : Senshinia ouvre le composeur Android natif sur le 17 et tente séparément les SMS/GPS configurés. La validation finale du 17 reste à faire à l'écran.
- Déclenchement d'urgence physique principal : maintien de Volume + sur le téléphone pendant 5 secondes via le service d'accessibilité Senshinia. Le maintien long des écouteurs n'est plus un geste d'urgence ; le double-appui Bluetooth reste réservé à l'ouverture de Senshin. Android/HyperOS et un autre service qui filtre les touches peuvent empêcher la réception de Volume + : validation physique obligatoire.
- Contacts d'urgence et destinataire de test configurables, dont un champ dédié à la grand-mère ; les numéros restent chiffrés localement. En urgence silencieuse, Senshinia ouvre le composeur Android prérempli sur le 17 : il faut encore valider l'appel à l'écran. Elle tente séparément un SMS au 114 et des SMS aux proches avec la position GPS si disponible. Le SMS 114 est un canal distinct et ne garantit ni réception ni intervention.
- Mode test physique : « test appel d'urgence » ouvre le choix du destinataire, y compris « Mamie » si son numéro est enregistré ou trouvé dans les contacts. Le panneau Urgences propose aussi un bouton direct « Préparer un test physique vers Mamie ». L'appel personnel du test est remis à Android Telecom et géré par l'application Téléphone native. Le prochain maintien de 5 secondes sur Volume + du téléphone consomme le test et appelle uniquement le numéro personnel choisi avec un SMS marqué TEST. Le double-appui écouteurs continue d'ouvrir Senshin ; il ne déclenche jamais le mode urgence. L'état test reste en mémoire seulement.
- Dès que Senshinia commence une écoute, et lors d'un déclenchement d'urgence/test physique, les sessions musicales externes sont mises en pause. Aucune reprise automatique : demander « reprends la musique ».
- La voix de Senshinia dispose d'un bouton de pause sur l'accueil ; couper le micro arrête aussi immédiatement la synthèse vocale.
- Les alertes et rappels audibles utilisent `AudioAttributes.USAGE_NOTIFICATION` et la sonnerie système des notifications : ils suivent le curseur « Notifications » (cloche), pas le volume des médias. Les notifications permanentes de veille restent silencieuses pour éviter les bips répétés.
- Aucun message TTS n'est diffusé automatiquement pendant les appels ; l'application Téléphone native gère l'audio, les écouteurs et le haut-parleur.
- Les coordonnées des contacts chiffrés ne sont plus effacées automatiquement à chaque ouverture de Senshinia. Les préférences sont conservées jusqu'à une modification explicite.
- Les paramètres incluent un rapport local partageable pour les plantages non interceptés de Senshinia. Il ne capture pas les plantages d'applications tierces comme ChatGPT et ne remplace pas les rapports Android.

- Rappels de ronde 1.7.1 : l'écran affiche correctement les heures de début et de fin (par exemple 20:00 → 08:00), l'intervalle et la prochaine alerte ; activation et arrêt manuels. Les rappels s'arrêtent à l'heure de fin et ne redémarrent pas le lendemain. Valeurs proposées par défaut : 08:00–20:00, toutes les 60 minutes ; les anciens réglages sont conservés. Les réponses longues de l'accueil peuvent défiler au lieu d'être tronquées.
- Présentation vocale : « qui est ton créateur ? » répond que le créateur est Caserta Lino ; « présente-toi », « qui es-tu ? » ou « à quoi tu sers ? » lance une présentation claire des fonctions et de leurs limites.

## Mode réveil vocal local

La version 1.0.9 intègre le moteur Vosk Android et un service microphone de premier plan. Le modèle français `vosk-model-small-fr-0.22` est téléchargé une seule fois depuis le fournisseur Vosk puis extrait dans le stockage privé de l'application. Le modèle reste sur le téléphone après installation.

Pour activer le mode réveil :

1. Ouvrir Paramètres dans Senshinia.
2. Télécharger le modèle français (environ 41 Mo).
3. Définir Senshinia comme assistant Android.
4. Autoriser le microphone.
5. Activer « Écoute locale ».

Pendant l'écoute, Android affiche une notification persistante avec une action pour désactiver le microphone. Le détecteur écoute localement le mot « Senshin ». La reconnaissance compare désormais sans tenir compte des accents, accepte les transcriptions homophones exactes les plus fréquemment rapportées (notamment « une Chine » et « une scène ») sur une courte séquence isolée, et conserve un seuil de confiance pour les autres variantes. La fiabilité réelle doit être vérifiée dans l'environnement où le téléphone est utilisé. Il suspend son microphone pendant la reconnaissance de la commande et la réponse vocale, puis reprend l'écoute.

Le mode réveil nécessite le rôle Assistant Android actif pour bénéficier des exceptions Android applicables au service vocal en arrière-plan. Sans ce rôle, l'application reste utilisable au bouton central et conserve le rôle Téléphone par défaut si celui-ci est choisi.

Le geste permettant de lancer l'assistant (appui long, raccourci gestuel ou autre option proposée) est contrôlé par Android/HyperOS. Une application ne peut pas détourner un double appui déjà réservé par le fabricant à une autre fonction. Le comportement précis doit être vérifié sur l'appareil réel.

Le service de veille consomme de la batterie et doit rester visible dans la notification Android. Sur certains téléphones, il peut être nécessaire de retirer Senshinia des restrictions d'économie de batterie.

## Confidentialité et limites

- Notes, contacts professionnels et favoris personnels sont stockés localement et chiffrés.
- Les notes de service et conversations ne sont pas envoyées vers un serveur.
- Le téléchargement du modèle français nécessite une connexion une seule fois. La reconnaissance du mot de réveil se fait ensuite sur l'appareil.
- La dictée des notes utilise le moteur de reconnaissance hors ligne Android lorsque disponible.
- Les notes de Senshinia constituent un carnet de travail local. Elles ne remplacent pas la main courante officielle ni le PDA de l'entreprise.
- L'APK compile avec succès, mais la qualité du mot de réveil, la continuité du microphone écran verrouillé, l'économie de batterie, le rôle Assistant et l'intégration des appels doivent encore être testés sur le téléphone réel avant utilisation en service.

## APK de test et signature de production

Le workflow GitHub Actions génère l'APK de test `fr.senshin.ia.preview`, signée avec une clé persistante de test. L'icône et le nom affiché sont identiques à ceux prévus pour la diffusion.

La version de production `fr.senshin.ia` nécessite les secrets privés `SENSHIN_KEYSTORE_BASE64` et `SENSHIN_KEYSTORE_PASSWORD` dans GitHub Actions. Ne jamais déposer la clé de production ou son mot de passe dans le dépôt ou dans une conversation.


## Correctifs 1.1.1 — Assistant et réveil

- Le lancement depuis l'écran verrouillé démarre maintenant directement `MainActivity` avec `ACTION_ASSIST`, conformément au contrat Android de `onLaunchVoiceAssistFromKeyguard`.
- La session Assistant utilise `startAssistantActivity` puis masque sa fenêtre vide.
- Tous les chemins de démarrage et reprise du détecteur micro repassent par `startForeground` ; cela évite de relancer le micro dans un service d'arrière-plan ordinaire.
- Le détecteur confirme l'état réel du microphone. S'il ne s'initialise pas, la notification affiche une erreur claire et ne prétend pas écouter.
- Après chaque phrase traitée, la notification peut afficher la transcription locale entendue. Le mot attendu reste **« Senshin »**.
- Le matcher accepte plusieurs transcriptions françaises courtes possibles, tout en limitant la recherche aux fenêtres courtes pour réduire les réveils accidentels.

Sur POCO/HyperOS, le geste documenté de lancement de l'assistant avec le bouton Marche/Arrêt est un **appui maintenu environ 0,5 seconde** (Paramètres > Paramètres supplémentaires > Raccourcis gestuels > Lancer l'assistant numérique). Le double appui n'est pas le raccourci assistant standard sur ces appareils.


## Correctifs 1.1.2 — mot de réveil et ouverture directe

- Le détecteur examine jusqu'à cinq propositions du moteur français au lieu de ne vérifier que sa transcription principale.
- Une grammaire de réveil légère privilégie les transcriptions phonétiques françaises proches de « Senshin » ; si le modèle installé ne prend pas cette grammaire en charge, le moteur complet reste utilisé.
- La transcription observée « une chine » est reconnue comme variante de « Senshin ».
- Le lancement ouvre désormais en priorité la tâche normale de Senshinia et démarre directement l'écoute de commande, sans passer par la tâche spéciale superposée de l'assistant Android. Un repli système reste prévu si Android refuse ce lancement.
- La qualité réelle du réveil et l'ouverture écran verrouillé restent à valider sur le POCO : la compilation seule ne peut pas confirmer le comportement matériel.


## Correctifs 1.1.3 — écouteurs Bluetooth et réveil vocal

- Une session multimédia Android reçoit désormais les commandes des écouteurs quand l'écran est éteint. La double pression interprétée par Android comme « piste suivante » ouvre Senshin ; la commande de l'assistant Bluetooth est également reconnue.
- La session n'annonce pas d'action lecture/pause et est désactivée écran allumé afin de limiter les conflits avec les commandes musicales habituelles.
- Le détecteur vocal revient au vocabulaire français complet : la grammaire très restrictive précédente pouvait favoriser artificiellement « une chine ».
- Le détecteur attend maintenant une hypothèse finale, examine jusqu'à sept alternatives et utilise leur confiance. Il accepte aussi les sorties « Shenzhen » et « Shen Zhen », ainsi que certaines variantes phonétiques françaises observées.
- Les variantes ambiguës comme « une chine » demandent un score de confiance plus élevé ; la comparaison n'est plus faite sur n'importe quel morceau de phrase.
- Les effets de réduction du bruit, d'écho et de gain automatique sont activés lorsqu'ils sont disponibles sur le téléphone. Les effets non pris en charge sont ignorés sans arrêter le service.
- L'APK compile en CI ; la réception exacte du geste reste à confirmer selon le modèle d'écouteurs et le firmware HyperOS.


## Correctif 1.1.4 — commandes média des écouteurs

- L'appui simple lecture/pause est transmis à nouveau au lecteur musical actif.
- Le double appui est traité par le mécanisme natif Android et redirigé vers Senshin.
- Après le transfert d'un appui simple, Senshin reprend la priorité Bluetooth lorsque l'écran reste éteint.


## Correctif 1.1.5 — double appui direct vers Senshin

- Le double appui des écouteurs n'utilise plus la session spéciale ni l'action Android ACTION_ASSIST. Il ouvre explicitement MainActivity avec une action interne réservée au geste Bluetooth.
- Chaque ouverture déclenchée par les écouteurs revient systématiquement sur l'onglet Accueil et lance immédiatement le microphone de commande Senshin.
- La reconnaissance permanente du mot « Senshin » n'est pas modifiée dans cette version ; elle reste en pause de développement.
- La compilation doit être vérifiée en CI et le comportement du double appui doit être confirmé sur le POCO avec les écouteurs réels.


## Correctifs 1.1.6 — répertoire et appels externes

- Le raccourci de l'assistant système ouvre maintenant l'activité Senshin avec son action interne dédiée, plutôt que de réutiliser ACTION_ASSIST et la couche de session Android.
- L'écran de session vocale redirige également vers l'activité Senshin normale ; il ne relance plus l'interface Assistant spéciale en solution de repli.
- L'autorisation Android READ_CONTACTS permet de lire les contacts du téléphone, y compris les numéros personnels qui ne figuraient pas dans les dix favoris manuels. Les contacts du répertoire sont consultables par nom à la voix.
- Après confirmation vocale, Senshin ouvre un composeur externe en excluant l'application Senshinia. Il n'est plus nécessaire de rendre Senshinia application Téléphone par défaut ni d'accorder CALL_PHONE ; l'utilisateur valide l'appel dans son application habituelle.
- L'accès au répertoire nécessite l'accord explicite de l'utilisateur via l'autorisation Android Contacts.
- La compilation CI et le comportement matériel de l'écouteur doivent être vérifiés avant de considérer le correctif comme validé sur POCO/HyperOS.


## Correctifs 1.1.7 — lancement Assistant, contacts et clavier d'appel

- Le lancement depuis la session Assistant utilise désormais l'API Android dédiée `startAssistantActivity`, au lieu d'ouvrir l'activité comme un lancement générique en arrière-plan.
- La demande d'accès au répertoire n'est plus déclenchée automatiquement en même temps que le démarrage du microphone de l'assistant. L'utilisateur l'autorise depuis le bouton dédié.
- Le répertoire complet avec numéros est affiché avec un champ de recherche : la liste n'est plus limitée aux huit premières entrées. Les commandes vocales continuent d'utiliser l'ensemble des contacts lisibles.
- Le clavier DTMF de l'écran d'appel Senshin permet d'envoyer les chiffres 0 à 9, étoile et dièse, avec arrêt automatique de chaque tonalité.
- Senshinia continue d'ouvrir l'application Téléphone externe pour les appels sortants ; elle n'est pas imposée comme application Téléphone par défaut.
- Version de test : `1.1.7` (`versionCode 18`). La compilation ne valide pas à elle seule les gestes matériels POCO/HyperOS : le lancement doit être essayé sur le téléphone après installation.


## Correctifs 1.1.8 — confirmation vocale et interface Téléphone

- Une réponse vocale claire « oui » suffit maintenant à confirmer un appel. Le traitement ne rejette plus cette réponse à cause d'un score de confiance faible ou d'une transcription alternative contradictoire. « Non » reste prioritaire et annule l'appel.
- Après confirmation, Senshin demande l'autorisation Android Téléphone si nécessaire puis lance l'appel avec `TelecomManager.placeCall`. Si l'autorisation est refusée ou si Android bloque l'action, le composeur système reste le recours manuel.
- Les appels d'urgence restent toujours gérés par le composeur téléphonique préinstallé conformément au fonctionnement Android.
- Une interface de composition Senshinia avec pavé numérique et résolution du nom du contact est ajoutée pour les intents Android ACTION_DIAL.
- L'écran d'appel a été refait avec nom du correspondant (résolu depuis les contacts lorsque l'autorisation existe), numéro secondaire, état et durée, commandes micro/haut-parleur/mise en attente, pavé DTMF repliable, réponse/refus et raccrochage.
- Les paramètres permettent de demander le rôle Android « application Téléphone par défaut ». Ce rôle est nécessaire pour que Senshinia reçoive elle-même la gestion complète des appels du système.
- Version de test : `1.1.8` (`versionCode 19`).
- À vérifier sur le POCO : acceptation de « oui » dans le flux vocal réel, affichage du nom selon READ_CONTACTS, attribution du rôle Téléphone et gestion réelle d'un appel entrant et sortant. La compilation ne peut pas valider le comportement opérateur/constructeur.
- Les réponses générales de type assistant conversationnel ne sont pas encore générées par un moteur IA intégré. Les fonctions locales restent les commandes explicitement implémentées ; une connexion sécurisée à un service IA devra être ajoutée séparément pour les questions ouvertes.


## Correctifs 1.1.9 — confirmation vocale et composeur

- La demande de confirmation dit uniquement « oui » ou « non ». Le moteur vocal recherche une hypothèse exacte de confirmation parmi les alternatives, au lieu de prendre systématiquement la première.
- Les callbacks de reconnaissance et de synthèse vocale lisent désormais l'état d'appel actualisé : cela évite de traiter « oui » avec un ancien état de l'appel en attente.
- Un raccourci Téléphone figure dans la barre du bas et la commande « ouvre le téléphone » ouvre le composeur natif.
- Le composeur propose l'activation comme application Téléphone par défaut, l'autorisation du répertoire, une recherche par nom ou numéro et une liste de contacts sélectionnables.
- La version est portée à `1.1.9` (`versionCode 20`).
- À tester sur POCO/HyperOS : confirmation par « oui » seul, annulation par « non », attribution du rôle Téléphone, accès Contacts, nom du correspondant, appels entrants et sortants, mute, haut-parleur, pause et DTMF.


## Correctifs 1.2.0 — compréhension des appels et écoute vocale

- « Appelle les forces de l'ordre », « appelle la police nationale », « appelle la gendarmerie » et « appelle la police » (sans précision municipale) dirigent vers le 17.
- « Appelle la police municipale » recherche explicitement le contact Police municipale enregistré ; si aucun contact n'est trouvé, Senshin demande de l'ajouter au lieu de choisir le 17 ou un autre contact par approximation.
- Les appels pompiers, SAMU et urgence européenne sont distingués (18, 15 et 112).
- La dictée Android ne force plus le mode hors ligne : elle peut utiliser le meilleur moteur français configuré sur le téléphone. Elle demande davantage d'hypothèses et laisse un peu plus de temps pour terminer la phrase.
- Ces réglages peuvent améliorer la compréhension, mais la qualité réelle dépend du moteur vocal installé, du réseau, du bruit ambiant et du microphone du téléphone. Un test sur le POCO reste obligatoire.
- Version : `1.2.0` (`versionCode 21`).


## Version 1.3.0 — commandes vocales, rappels et IA locale

- Le mode réveil local n'est plus réinitialisé à chaque ouverture de l'application. La préférence utilisateur est conservée entre les sessions.
- Les commandes vocales peuvent régler l'intervalle des rondes (« toutes les 45 minutes »), régler l'avance d'alerte, annoncer le délai restant et décaler la prochaine ronde.
- Un rappel ponctuel est programmable à la voix (« rappelle-moi dans 20 minutes de vérifier les accès ») et restauré après redémarrage.
- La dictée utilise le service vocal Android configuré, avec plusieurs hypothèses et transcription partielle affichée.
- Les questions libres sont confiées à Gemini Nano via ML Kit Prompt API / Android AICore, avec inférence locale sur l'appareil, sans compte API ni coût par requête.
- Le modèle IA n'est téléchargé que si le réseau actif n'est pas facturé ; aucune clé secrète ou API distante n'est intégrée.
- Le POCO X7 Pro est répertorié comme compatible Gemini Nano 2 par Google. L'accès effectif dépend de la version HyperOS, d'AICore, de la configuration matérielle et de l'état du bootloader.
- Les appels, rondes, rappels et notes restent exécutés par des règles explicites de Senshinia, jamais par décision libre du modèle IA.
- Version : `1.3.0` (`versionCode 22`).


## Correctif 1.3.1 — écouteurs et commandes naturelles
- Le service des commandes d'écouteurs est réactivé lorsque le service Assistant Android est prêt.
- Variantes de commande ajoutées : « démarre mes rondes », « active mes rondes », « arrête mes rondes », « stoppe mes rondes ».
- Les formulations « appelle la police ... » ciblent le 17, sauf présence explicite de « municipale », qui continue de pointer vers le contact local enregistré.
- Version : 1.3.1 (versionCode 23).


## Version 1.4.0 — interface épurée et contacts unifiés

- Suppression des contacts professionnels et personnels séparés dans les paramètres. Les anciens doublons de contacts stockés par Senshinia sont effacés lors de l'ouverture de cette version ; les contacts du téléphone ne sont pas modifiés.
- La reconnaissance vocale des noms et des contacts spéciaux (PC, police municipale) utilise désormais uniquement le répertoire Android, avec demande de permission au moment où cela devient utile.
- Les contacts manuels restent accessibles dans l'activité Téléphone Senshinia, avec recherche, clavier et composition.
- Les urgences 17, 112, 18 et 15 restent disponibles.
- Accueil retravaillé : thème sombre, œil Senshin rouge comme bouton vocal central, état et dernière réponse présentés dans deux panneaux compacts.
- Paramètres simplifiés autour du mains libres, du téléphone, des urgences et du partage de position.
- Version : `1.4.0` (`versionCode 24`).


### Fiabilité appels par contact — 1.4.0
- La demande vocale « appelle [nom] » est conservée pendant le dialogue de permission Android, puis reprise automatiquement si READ_CONTACTS est accordé.
- Les helpers de contacts spécifiques à Senshinia ont été retirés : les noms et numéros proviennent exclusivement du carnet Android.
- Senshinia doit être définie comme application Téléphone par défaut pour gérer les appels lancés depuis l'application Contacts native.


## Livraison 1.4.0 — compilation validée
- CI : run 50474403123, succès.
- Artefact preview APK : ID 17304262270, SHA-256 `1d2adac8e3915e433ebf74b3871dcf455fcfb016cb7f48a532c23d895f543a51`.
- La version est un APK de test ; aucun APK release signé n'a été généré sans clé privée de production.


## Version 1.4.1 — carnet Android unique et composeur allégé

- Suppression du deuxième carnet de contacts intégré au composeur Senshinia.
- Le composeur conserve la saisie manuelle, le clavier numérique et le bouton Appeler ; un bouton « Ouvrir mes contacts Android » lance l'application Contacts du téléphone.
- Pour que les appels choisis dans Contacts utilisent l'écran Senshinia, Senshinia doit être définie comme application Téléphone par défaut (ROLE_DIALER).
- Le nom d'un numéro tapé manuellement peut toujours être affiché via PhoneLookup si l'autorisation Contacts a déjà été donnée.
- Version : `1.4.1` (`versionCode 25`).


## Feuille de route vocale
Voir `.senshinia/ROADMAP.md` pour les fonctions proposées (Spotify, GPS, agenda, tâches) et la priorité de correction de la conversation micro. Cette feuille de route est une proposition ; elle ne signifie pas que ces intégrations sont déjà disponibles.


## Version 1.5.0 — assistant vocal, musique, GPS et agenda

- Conversation vocale continue après chaque réponse : l'écoute de commande se réouvre après TTS, le micro est mis en pause pendant la voix de Senshin, et « c'est tout », « au revoir » ou « arrête l'écoute » terminent la session.
- Reconnaissance par captures successives, avec une relance silencieuse en cas de silence et une limite de tentatives pour éviter les boucles. Le détecteur Vosk reprend en veille à la fin de la conversation s'il est activé.
- Commandes vocales Spotify : ouvrir, lecture/pause, morceau suivant/précédent et identification du titre en cours. Le contrôle utilise les sessions média Android après autorisation manuelle « Accès aux notifications » ; aucun compte API Spotify ni abonnement API n'est ajouté.
- Navigation : « navigue vers [destination] » ouvre Google Maps en itinéraire ; une carte compatible est utilisée en solution de repli.
- Agenda : « ouvre mon agenda », création d'un événement prérempli par la voix et lecture des événements du jour après permission calendrier. L'événement doit être confirmé/sauvegardé dans l'application Agenda.
- Rappels : ajout de rappels à date/heure (« rappelle-moi demain à 8h… ») en plus des délais relatifs.
- Tâches : liste locale chiffrée pilotable à la voix (« ajoute à ma liste… », « qu'est-ce qu'il me reste à faire ? », « termine… », « supprime la tâche… »).
- Applications : lancement de Spotify, Maps, Agenda, Waze, YouTube, WhatsApp, ChatGPT, appareil photo et alarmes.
- Les demandes d'applications externes terminent la session vocale avant ouverture ; les appels nécessitent toujours une confirmation.
- Version : `1.5.0` (`versionCode 26`).


## Correctif 1.5.0 — commandes média et sécurité vocale

- Lecture, pause, lecture/reprise, morceau suivant, morceau précédent et titre en cours sont des actions distinctes.
- Le contrôle ne cible que la session Spotify active ; il ne pilote plus par erreur un autre lecteur média.
- Si le service vocal Android est absent ou si le microphone est refusé, la session se ferme au lieu de répéter une réponse TTS sans fin.
- La confirmation d'appel s'arrête après plusieurs échecs de reconnaissance ; aucun appel n'est lancé sans « oui » clair.
- Les expressions de dates dans les chaînes de regex sont corrigées pour être interprétées correctement par Kotlin.


## Validation APK 1.5.0
- Commit source compilé : `2edd14578444b22d42d782602408f116046af074`.
- GitHub Actions : run `50511537851`, conclusion `success`; étape Build preview APK et Upload artifact réussies.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17318548338`.
- APK contrôlé : `Senshinia-1.5.0-preview.apk`, 53 879 759 octets, SHA-256 `b3f955390476e35776c5adc88951f657b47dd86dc48b7b9a94805133a888be72`.
- Package de test : `fr.senshin.ia.preview`. Release signée non produite car les secrets de signature de production ne sont pas configurés.
- Tests matériels obligatoires sur POCO X7 Pro : micro multi-tours, écran éteint / HyperOS, Bluetooth, commande Spotify après autorisation Notifications, navigation Maps, agenda et rappels.


## Version 1.5.1 — bascule du micro et double appui des écouteurs

- L'œil de l'accueil devient une commande marche/arrêt de la conversation vocale : un appui démarre l'écoute, un nouvel appui ferme la session.
- À l'arrêt manuel, la capture SpeechRecognizer est annulée, les confirmations d'appel en attente sont supprimées, et aucun callback tardif ne doit être traité comme une nouvelle commande.
- Si le mode réveil Vosk était activé, il reprend après l'arrêt manuel, sauf lorsqu'un appel téléphonique est actif.
- Le texte sous l'œil indique si la conversation est active ou si l'utilisateur peut la démarrer.
- Le double appui de l'écouteur est détecté aussi bien lorsque Android transmet une touche PLAY_PAUSE/HEADSETHOOK que lorsqu'il appelle directement les callbacks lecture/pause de la MediaSession.
- Un appui simple garde sa fonction musique ; il est transmis après la fenêtre de détection du double appui (500 ms).
- Limite Android : la MediaSession de Senshin doit recevoir l'événement. Android remet les événements média à la session de plus haute priorité ; un lecteur actif ou une implémentation propriétaire du fabricant peut donc empêcher Senshin de recevoir le geste. Validation réelle indispensable sur le casque Bluetooth utilisé.
- Le geste d'écouteur ouvre la conversation Senshin. Les actions de musique, GPS et agenda ne changent pas dans cette version.
- Version : `1.5.1` (`versionCode 27`).

**État de validation au commit de code :** compilation CI à effectuer ; test matériel POCO X7 Pro / écouteurs Bluetooth non réalisé dans cet environnement.


## Validation de l'APK 1.5.1
- Commit source : `fbf38101bd5f157c311545e0a5f04c93b3a9a389`.
- GitHub Actions : run `50606027168`, conclusion `success`; la tâche `Build preview APK` a terminé avec `BUILD SUCCESSFUL in 42s`, et l'envoi de l'artefact a réussi.
- Artefact : `senshin-ia-preview-debug-apk`, ID `17357683104`, archive ZIP de 26 440 521 octets.
- APK extrait : `Senshinia-1.5.1-preview.apk`, 53 879 763 octets. Vérifications : type reconnu comme Android package, `unzip -t` sans erreur.
- SHA-256 APK : `4e64a1fa0e1c37144c23e161aa2062b0c460b2f7fe5b4cf35e7454468e2f00a6`.
- Variante : debug preview `fr.senshin.ia.preview`, signée avec la clé de test stable du projet. Les secrets privés de production n'étant pas configurés, les étapes de release signée ont été ignorées.
- Aucun essai physique POCO X7 Pro / écouteurs Bluetooth n'a été exécuté par la CI. Le test casque réel reste obligatoire avant de considérer le raccourci confirmé.


## Version 1.5.2 — vraie coupure manuelle du microphone

- L'arrêt par l'œil ne se contente plus de terminer la conversation : il annule SpeechRecognizer et arrête également le service Vosk de veille.
- L'état « micro désactivé manuellement » est mémorisé localement. Il survit à la fermeture/réouverture de l'application ; au redémarrage, la préférence de réveil ne doit pas outrepasser cette coupure.
- La relance explicite par l'œil ou les écouteurs efface le verrou manuel et ouvre une nouvelle session. Les sorties naturelles de session continuent, elles, de laisser reprendre Vosk si le mode réveil a été activé.
- La permission micro refusée place l'application dans l'état micro désactivé et empêche le service de veille de se relancer.
- SenshinVoiceInteractionService respecte le verrou manuel afin de ne pas réactiver Vosk à son initialisation.
- L'écran indique clairement « micro désactivé », « toucher pour parler » ou « toucher pour désactiver le micro ».
- Version : 1.5.2 (versionCode 28).


## Validation de l'APK 1.5.2 — arrêt complet du microphone
- Commit source Android : 8bace9fc14363cf24c843b492abb63fed29c2868.
- GitHub Actions : run 50606752156, conclusion success ; Build preview APK terminé par BUILD SUCCESSFUL in 55s ; Upload artifact réussi.
- Artefact : senshin-ia-preview-debug-apk, ID 17357873694, ZIP de 26 440 111 octets.
- APK extrait : Senshinia-1.5.2-preview.apk, 53 879 763 octets. Vérifications : type reconnu comme Android package, unzip -t de l'APK et du ZIP sans erreur.
- SHA-256 APK : ba5a6f0ef6aabff399672f1694d5752a5ab5b9efeb85a7a9844c82216334eeca.
- Package preview : fr.senshin.ia.preview, signé avec la clé de test stable du projet. Release de production signée ignorée, car les secrets privés de signature ne sont pas configurés.
- La compilation n'est pas un test matériel : microphone physique, double appui casque et HyperOS restent à valider sur le POCO X7 Pro.


## Version 1.5.3 — rondes vocales et commande casque

- La page et l'onglet « Rondes » ont été supprimés ; l'onglet « Notes » reste disponible.
- Exemples : « programme mes rondes toutes les 45 minutes de 20 heures à 8 heures du matin » ou « toutes les une heure de 8 heures du matin à 22 heures ».
- Les plages traversant minuit sont gérées. Chaque commande programme une seule mission ; le planning s'arrête à l'heure de fin et ne redémarre pas le lendemain. Il faut donner les horaires au début de chaque nouveau service.
- Par défaut, les alertes sonnent à l'heure prévue. Pour anticiper les rondes intermédiaires : « préviens-moi 5 minutes avant chaque ronde » ou « préviens-moi 10 minutes avant ». La dernière alerte reste toujours à l'heure de fin du service. Pour revenir à l'heure exacte pour toutes les rondes : « préviens-moi à l'heure pour les rondes ».
- La notification de ronde utilise une sonnerie locale en quatre bips et une vibration. Pour une précision horaire stricte, Android peut demander d'autoriser « Alarmes et rappels » ; sans cette autorisation, le système peut retarder l'alarme.
- L'action Android `VOICE_COMMAND` est déclarée dans le manifeste et dirigée vers `MainActivity`. Le service casque consomme les événements de boutons média pris en charge à l'appui et au relâchement.
- Retour matériel utilisateur après installation : le déclenchement par les écouteurs fonctionne enfin sur son appareil. Ce retour n'est pas une validation produite par la CI ; le routage peut varier selon les appareils et les écouteurs.


## Version 1.5.4 — une mission de rondes, une seule plage

- Une commande vocale programme une seule plage de service, de l'heure de début à l'heure de fin. Exemples : 08 h–20 h, 20 h–08 h, 07 h–13 h.
- Les rondes partent de l'heure de début, reviennent selon l'intervalle demandé et comportent toujours une dernière alerte exactement à l'heure de fin, même si l'intervalle ne divise pas parfaitement la durée du service.
- Après l'alerte finale, Senshinia désactive le planning. Aucun rappel ne repart le lendemain. Il faut redonner la plage à chaque nouvelle mission ; les horaires sans début/fin déclenchent une demande de précision au lieu de créer une série illimitée.
- Une avance de 5 ou 10 minutes peut être réglée pour les rondes intermédiaires. L'alerte finale reste à l'heure de fin.
- Les anciennes séries sans plage horaire ne sont plus restaurées.
- Retour utilisateur : le geste double appui des écouteurs fonctionne maintenant sur l'appareil après installation de la version précédente.
- CI run 212, build final de l'APK preview ; voir PROJECT_STATUS.md pour l'empreinte et l'artefact.
- Mode urgence et planning réutilisable des jours/sites de travail : demandes enregistrées à étudier, pas encore implémentées.


## Version 1.5.7 — base du mode urgence et amélioration du mot de réveil

- Paramètres > Mode urgence : configuration des téléphones de maman, papa, Anna et d'un contact de test. Les numéros sont chiffrés localement avec Android Keystore et ne sont pas envoyés au dépôt.
- Déclenchement vocal : « Senshin, active le mode urgence ». La commande lance une tentative d'appel directe au 17 sans demander de confirmation, et envoie un SMS de localisation aux trois contacts configurés.
- Déclenchement silencieux : maintien du bouton pause des écouteurs pendant 5 secondes ou de Volume + pendant 5 secondes. Le volume continue de fonctionner normalement ; le raccourci Volume + requiert l'activation manuelle du service d'accessibilité Senshinia.
- Le scénario silencieux tente aussi d'envoyer un SMS au 114. Le 114 est à utiliser seulement lorsqu'il est réellement impossible de communiquer oralement ou que parler expose à un danger. Le SMS automatique est un signalement initial ; les agents peuvent avoir besoin d'informations supplémentaires.
- **Comportement historique de la 1.5.7, remplacé en 1.5.8 :** test physique armé pendant 2 minutes. Ce mécanisme temporisé a été supprimé ; voir la section 1.5.8 ci-dessous pour la règle actuelle.
- Boutons distincts pour tester le SMS et l'appel vocal avec le contact de test. Les tests ne déclenchent jamais le 17.
- Les annonces vocales en attente expirent après 90 secondes ; un échec de lancement d'appel efface le message en attente.
- Mot de réveil : Vosk examine jusqu'à 10 hypothèses et peut reconnaître « Senshin » comme mot à l'intérieur d'une phrase complète. Le modèle reste le petit modèle français générique ; aucune reconnaissance personnalisée de l'identité vocale n'est implémentée.
- **Limites importantes :** l'appel d'urgence peut être pris en charge par le composeur système préchargé Android ; la lecture TTS de Senshinia dans l'appel au 17 n'est donc pas garantie. Il faut tester le message TTS uniquement sur le contact personnel. L'autorisation SEND_SMS est restreinte par Android et peut être refusée selon le mode d'installation. Pour la position en arrière-plan, choisir « Toujours autoriser » dans les réglages de localisation Android.
- Build CI réussi ; voir PROJECT_STATUS.md pour l'artefact, l'empreinte et la liste des essais physiques restant à faire.


## Version 1.5.8 — test physique d'urgence explicitement demandé, une seule fois

- Le mode test temporisé et persistant de la version 1.5.7 est supprimé. Aucun indicateur de test n'est écrit dans SharedPreferences.
- Pour commencer : dire « Senshinia, faisons un mode test d'urgence » ou « Senshinia, mode test appel d'urgence ». Senshinia demande ensuite avec qui tester.
- Répondre « Anna », « Papa » ou « Maman » si leur numéro est enregistré dans les paramètres d'urgence ; un autre contact peut être recherché dans le répertoire Android (permission contacts nécessaire) ; un numéro peut aussi être dicté directement.
- Une fois le destinataire choisi, un seul appui long physique de cinq secondes (pause écouteurs ou Volume +) est redirigé vers ce numéro de test : SMS et appel vocal marqués comme test. Aucun appel au 17/114 et aucun SMS d'urgence aux proches ne sont envoyés.
- Le test est armé uniquement en mémoire pour 60 secondes et consommé au premier maintien détecté. Il disparaît également à la fermeture du processus, au redémarrage ou à une mise à jour. Pour recommencer après un échec, redemander explicitement un mode test et sélectionner à nouveau le destinataire.
- Le choix d'un numéro d'urgence est refusé. Un événement physique doublon immédiatement après le test est ignoré afin qu'un même maintien ne soit pas interprété une deuxième fois comme une vraie alerte.
- La commande vocale réelle « Senshin, active le mode urgence » annule toujours un éventuel test armé et reste le vrai scénario d'urgence vers le 17.
- Paramètres : le bouton Volume + tente d'ouvrir directement la fiche Android « Senshinia — bouton d'urgence » ; si le Samsung ne prend pas en charge ce lien, il ouvre la liste Accessibilité et affiche le chemin « Applications installées > Senshinia — bouton d'urgence > Utiliser le service ». Android exige que l'utilisateur active lui-même le commutateur.
- L'état d'activation du service Volume + est lisible dans Paramètres, avec un bouton pour actualiser la vérification.
- **Validation restante :** la CI confirme uniquement la compilation. Le fonctionnement réel du geste pause, du geste Volume +, du routage casque/HyperOS et de l'écran Samsung doit encore être testé sur le POCO X7 Pro.
- CI run 230, artefact et empreinte : voir PROJECT_STATUS.md.


- Présentation / urgence 1.7.2 : « Qui est ton créateur ? » répond « Mon créateur est Caserta Lino ». Les formulations « fais-moi écouter le message du 17 », « qu'est-ce que tu dis aux forces de l'ordre ? » ou « lis le message d'urgence » font lire le texte d'annonce prévu, sans passer d'appel ni envoyer de SMS. Pour demander la version vocale, préciser « message vocal ».
- Geste écouteurs 1.7.2 : maintien de 3 secondes sur Pause/Multifonction via HeadsetButtonService. Un appui court garde son comportement musique ; le seuil est inférieur à l'arrêt automatique observé à 5 secondes. À tester sur le casque réel, car la transmission Bluetooth reste dépendante du firmware.


- Mode urgence 1.7.3 : le message demande explicitement de dépêcher immédiatement une équipe sur place. L'annonce est suivie d'un état indiquant que le micro de l'appel reste ouvert ; le service tente de confirmer le micro démuté et le haut-parleur activé après la lecture. Les sons ambiants ne sont transmis que par le micro normal de l'appel, selon l'appareil et le réseau ; aucune écoute/garantie indépendante n'est ajoutée.
- Micro 1.7.3 : le micro de l'appel n'est pas coupé pendant l'annonce et reste ouvert après. L'écran d'appel et la notification affichent l'état de l'annonce et invitent à parler au 17 après le message.
- Diagnostic écouteurs 1.7.3 : le dernier KeyEvent/callback Bluetooth, son code, son action et la durée visible sont affichés dans les paramètres. Cela permet de déterminer si le casque transmet une durée exploitable ou seulement une action ponctuelle sans temps de maintien.


- Limite critique des appels 17 (1.7.4) : Android utilise toujours son composeur Téléphone système pour les appels d'urgence. Senshinia ne peut donc pas garantir la lecture TTS dans le flux du 17 ni piloter le micro de ce composeur. La phrase préparée reste consultable et écoutable localement ; la préécoute ne lance aucun appel. En appel au 17, parle directement à l'opérateur si tu peux. Les sons ambiants dépendent du micro géré par Android, de l'appareil et du réseau.
- Appels personnels de test : si Senshinia est le téléphone par défaut et reçoit l'InCallService, l'annonce TTS peut être testée vers un numéro personnel ; le micro reste explicitement démuté pendant/après l'annonce et l'écran indique l'état audio reçu d'Android.

## Version 1.7.6 — son des alertes et réception Bluetooth renforcée

- Version de travail : **1.7.6** (versionCode 44), variante de test fr.senshin.ia.preview.
- Le statut vocal du mode test physique reste lié à l'état réel du test ponctuel en mémoire. Les demandes de désarmement sont séparées des questions d'état et ne déclenchent pas le SOS réel.
- Le canal Android des alertes d'urgence passe à senshin_emergency_status_v3 pour que les réglages de son puissent être recréés. Lors de la migration, l'application reprend la sonnerie du canal précédent lorsqu'elle existe ; si l'ancien canal était silencieux, elle sélectionne la sonnerie de notification Android par défaut.
- Paramètres > Mode urgence : ajout d'un test de notification sonore et d'un accès direct aux réglages Android du canal, où l'utilisateur peut choisir sa propre sonnerie. Android garde le contrôle final du volume, du mode silencieux, de l'autorisation de notification et de la sonnerie du canal.
- Le service écouteurs surveille les sessions média Android et tente de remettre la session Senshinia en priorité lorsqu'un lecteur externe démarre. Les appuis courts restent transmis au lecteur. Le maintien d'urgence reste à **2 secondes**.
- Limite Bluetooth : cette amélioration ne peut pas fabriquer un événement de maintien si les écouteurs/leur firmware ne transmettent qu'un callback onPause() ou onPlay() sans durée. Le diagnostic Bluetooth doit être consulté sur le téléphone réel.
- Le son de notification, le comportement Bluetooth et l'arrêt/reprise manuelle de la musique doivent être confirmés sur le POCO et les écouteurs utilisés. La compilation CI ne remplace pas ces essais matériels.

## Version 1.7.7 — musique et boutons des écouteurs

- Version de travail : **1.7.7** (versionCode 45), variante preview `fr.senshin.ia.preview`.
- Musique pendant la voix : après la fin ou l'interruption d'une réponse TTS, Senshinia demande à nouveau la pause et vérifie plusieurs fois dans les 1,6 secondes suivantes. Cela couvre les lecteurs qui reprennent automatiquement après une perte temporaire de focus audio.
- Les vérifications de pause différées sont annulées lorsqu'une commande musicale explicite est émise. Une demande « reprends la musique » ne doit donc pas être annulée par la fin de la réponse qui l'annonce.
- La pause est idempotente : si une session média externe est déjà en pause, Senshinia n'envoie pas de touche MEDIA_PAUSE globale susceptible d'être interprétée comme une bascule lecture/pause.
- Sans accès aux notifications, les commandes média générales utilisent une touche Android envoyée au lecteur actif ; l'identification précise de Spotify et le titre du morceau nécessitent l'accès aux notifications.
- Écouteurs : surveillance des sessions média et, sur Android 13+, du paquet propriétaire des boutons média. Senshinia tente de reprendre la priorité de réception, puis cède brièvement cette priorité pour transmettre un appui court au lecteur externe.
- Paramètres > Musique et écouteurs : état de l'accès aux notifications et raccourci vers le réglage Android. Cet accès est nécessaire sur Android standard pour suivre les sessions et le propriétaire des touches média.
- Seuil du maintien d'urgence des écouteurs conservé à **2 secondes**. Le résultat matériel dépend toujours des événements DOWN/UP transmis par le casque et de la gestion des sessions par Android/HyperOS. La CI ne peut pas valider le casque physique.
- CI #324 réussie : APK preview compilé et archive vérifiée. Aucune validation physique du POCO/écouteurs n'est revendiquée.
