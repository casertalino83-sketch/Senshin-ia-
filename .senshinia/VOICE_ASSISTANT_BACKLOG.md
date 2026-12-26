# Senshinia — backlog regroupé des améliorations vocales et quotidiennes

Dernière mise à jour : 26 décembre 2026  
Branche de travail : android-native uniquement  
Version de base : 1.8.9 / versionCode 57  
Dernier commit de base vérifié : 2a7d86bd2c6a473066931f53b03929dccaa94369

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

Statut global : **à analyser / non implémenté dans ce lot**. Les demandes ci-dessous sont consignées, pas déclarées fonctionnelles.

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

Commande cible : **« Senshin, enregistre »**.

Exigence non négociable : la commande doit démarrer la capture audio, pas seulement ouvrir l'application Dictaphone ou afficher son écran d'accueil. L'utilisateur pourra ensuite gérer l'enregistrement depuis l'interface de l'enregistreur.

Ordre d'investigation :
1. Identifier l'application Dictaphone réellement installée sur le POCO et vérifier si elle expose une action, un Intent, un raccourci ou une API permettant de commencer immédiatement l'enregistrement.
2. Tester cette action sur l'appareil. L'action Android générique MediaStore.Audio.Media.RECORD_SOUND_ACTION lance une application SoundRecorder et peut renvoyer l'URI du fichier, mais la documentation Android ne promet pas que toute application tierce commence immédiatement à enregistrer. Ne pas la présenter comme une garantie.
3. Si l'application existante ne permet pas de lancer l'enregistrement sans toucher l'écran, étudier un enregistreur natif intégré à Senshinia avec démarrage réel par la commande, indicateur d'enregistrement visible, notification persistante, stockage local et action d'arrêt accessible à l'utilisateur.
4. Valider les permissions micro, le service de premier plan de type microphone, les restrictions de démarrage depuis l'arrière-plan des versions Android récentes, le verrouillage écran et le comportement HyperOS. Une commande issue du service de réveil ne suffit pas à prouver que le passage au nouvel enregistreur est autorisé.
5. L'enregistrement doit être visible et volontaire ; ne pas créer de capture dissimulée ni d'envoi automatique vers un serveur.

Décision : privilégier l'application existante seulement si elle sait commencer réellement l'enregistrement par une action documentée et testée. Sinon, proposer l'enregistreur Senshinia plutôt que livrer une simple ouverture d'application.

Critère d'acceptation : prononcer la commande, constater que le compteur d'enregistrement avance et qu'un fichier audio lisible est sauvegardé. Vérifier également l'arrêt et l'absence de capture lorsqu'aucun ordre n'a été donné.

Référence Android : https://developer.android.com/reference/android/provider/MediaStore.Audio.Media#RECORD_SOUND_ACTION  
Restrictions microphone Android 14+ : https://developer.android.com/about/versions/14/changes/fgs-types-required

### A4. Pause automatique de musique uniquement avec les écouteurs sélectionnés

Priorité : moyenne/haute.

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

### A5. Annonce des appels entrants et réponse réservée aux écouteurs autorisés

Priorité : haute pour le confort en mission ; faisabilité Android à valider avant implémentation complète.

Comportement demandé :
- Fonction active uniquement si le modèle d'écouteurs Bluetooth précis est enregistré comme autorisé ET actuellement connecté comme sortie audio.
- Lors d'un appel entrant, annoncer dans ces écouteurs le nom du contact si le numéro correspond au répertoire. Sinon annoncer « numéro inconnu » ou « numéro masqué » selon les informations fournies par Android.
- Après l'annonce, demander : « Veux-tu répondre ? »
- Prévoir une réponse vocale explicite et limitée à cet appel en attente : « oui, réponds » pour accepter ; « non » pour ne pas accepter. Une confirmation doit être associée à un appel entrant encore en sonnerie, jamais à une conversation déjà connectée.
- Ne jamais répondre automatiquement, sur le seul déclenchement du mot « Senshin », ou lorsqu'aucun écouteur autorisé n'est connecté.
- Avec voiture, enceinte, barre de son ou périphérique inconnu : aucune annonce Senshinia et aucune réponse automatique ; l'application Téléphone native continue de gérer l'appel normalement.
- Conserver l'application Téléphone Android comme application par défaut. Ne pas réintroduire l'interface d'appel Senshinia ni le rôle ROLE_DIALER sans décision distincte de l'utilisateur.
- Si l'utilisateur dit « non », ne jamais répondre. Dans un premier temps, laisser l'appel continuer à sonner et laisser le bouton de refus natif/écouteurs gérer le rejet ; ne pas prétendre pouvoir raccrocher via la voix tant que l'API est validée.
- Aucun changement des contrôles d'appels existants ni des appels d'urgence.

Constats techniques du dépôt au 26 décembre 2026 :
- Le manifeste déclare déjà READ_CONTACTS et le service SenshinMediaNotificationListener, mais aucun CallScreeningService ni InCallService n'est présent.
- PhoneCallSupport.kt remet les appels à Android Telecom ; la décision de 1.8.7 a retiré le composeur/InCallService Senshinia afin de garder l'application Téléphone native.
- Android fournit ROLE_CALL_SCREENING pour l'identification et le filtrage des appels. Une application choisie par l'utilisateur dans ce rôle reçoit les détails de l'appel via CallScreeningService et doit répondre à Telecom dans les 5 secondes ; il faut donc autoriser l'appel immédiatement, puis déclencher l'annonce hors du chemin critique afin de ne pas retarder la sonnerie.
- ROLE_CALL_SCREENING est distinct de ROLE_DIALER et ne remplace pas l'application Téléphone par défaut. Son activation reste un choix explicite de l'utilisateur.
- La gestion directe du cycle de vie et la réponse via InCallService supposent le rôle d'application Téléphone par défaut, ce qui contredirait la décision de conserver l'application native.
- TelecomManager.acceptRingingCall() est une autre API documentée, mais dépréciée depuis Android 10/API 29 ; elle exige ANSWER_PHONE_CALLS ou MODIFY_PHONE_STATE. Étudier une tentative contrôlée avec permission utilisateur uniquement après avoir vérifié compatibilité Android/HyperOS. Ne pas la considérer garantie ni la livrer sans test sur POCO X7 Pro.
- Le bouton d'appel des écouteurs est traité par Android/Telecom et peut rester un moyen fiable de répondre avec le téléphone natif. Vérifier le modèle d'écouteurs réel et ses événements.
- L'annonce doit vérifier le périphérique exact autorisé, pas seulement la classe Bluetooth A2DP, et ne jamais passer par le haut-parleur ou l'autoradio.

Découpage conseillé :
1. Ajouter un réglage explicite pour demander le rôle ROLE_CALL_SCREENING et expliquer à l'utilisateur que cela donne accès aux détails des appels entrants pour l'identification.
2. Implémenter CallScreeningService en répondant immédiatement « autoriser » à chaque appel normal, sans filtrage ni rejet automatique.
3. Résoudre le numéro vers un nom via READ_CONTACTS ; respecter le numéro masqué/indisponible.
4. Vérifier la connexion de l'écouteur autorisé et router l'annonce TTS exclusivement vers lui.
5. Implémenter un état d'appel en attente à durée courte, puis tester la réponse vocale explicite via acceptRingingCall() seulement si ANSWER_PHONE_CALLS peut être accordée et si l'API fonctionne réellement sur le POCO. À défaut, annoncer clairement que la réponse doit être faite avec le bouton natif de l'écouteur.
6. Valider que « non » n'entraîne jamais une réponse, et que déconnexion des écouteurs, appel masqué, double appel et appel déjà connecté ne produisent aucune action inattendue.

Critères d'acceptation :
- Appel d'un contact enregistré + écouteurs autorisés : nom annoncé dans les écouteurs, question de réponse entendue.
- Numéro inconnu/masqué : annonce neutre correcte.
- Aucun écouteur / voiture / enceinte / barre de son : aucune annonce Senshinia et aucune réponse.
- « oui, réponds » pendant la sonnerie : réponse uniquement si l'API est disponible, permission accordée et appel toujours en attente.
- « non » : aucun décrochage ; appel toujours géré nativement.
- Déconnexion de l'écouteur pendant la demande : annuler toute possibilité de réponse par Senshinia.
- Vérifier les appels entrants avec écran verrouillé, appel en attente, appels répétés, et appel déjà actif.

Références Android officielles :
- CallScreeningService / rôle CALL_SCREENING : https://developer.android.com/reference/android/telecom/CallScreeningService
- InCallService et rôle Téléphone par défaut : https://developer.android.com/reference/android/telecom/InCallService
- TelecomManager.acceptRingingCall() : https://developer.android.com/reference/android/telecom/TelecomManager#acceptRingingCall()

## Lot A — ordre de réalisation proposé

1. Réparer et tester le réveil « Senshin ».
2. Refaire le flux conversationnel de Google Agenda.
3. Prouver la faisabilité de l'action Dictaphone ; si l'application actuelle ne démarre pas la capture, décider puis développer le dictaphone intégré.
4. Implémenter la pause vocale limitée aux écouteurs autorisés et sans reprise automatique.
5. Ajouter l'annonce des appels et tester la réponse uniquement avec les écouteurs autorisés, sans reprendre le rôle Téléphone par défaut.
6. Exécuter les tests d'acceptation sur POCO X7 Pro avant de déclarer les fonctions opérationnelles.

## Suivi de validation

| Fonction | Code | Compilation/CI | Test POCO X7 Pro | Confirmation utilisateur |
|---|---|---|---|---|
| Réveil « Senshin » | À diagnostiquer | À faire après lot | À faire | Non validé |
| Google Agenda | À corriger | À faire après lot | À faire | Non validé |
| Démarrage Dictaphone | Faisabilité à vérifier | À faire après choix | À faire | Non validé |
| Pause vocale écouteurs | À concevoir | À faire après lot | À faire | Non validé |
| Annonce et réponse aux appels avec écouteurs | Faisabilité rôle/permission à valider | À faire après lot | À faire | Non validé |
