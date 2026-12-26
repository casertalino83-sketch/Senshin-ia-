# Senshinia — backlog regroupé des améliorations vocales et quotidiennes

Dernière mise à jour : 26 décembre 2026  
Branche de travail : android-native uniquement  
Version de développement : 1.9.0 / versionCode 58  
Dernier commit source : df86ccee472285dc9bb1a1a91d9b841bdef5db94

## État du lot A — source intégrée, vérifications à faire

- A1 Réveil : repli MainActivity ajouté ; ouverture et écoute réelles à tester.
- A2 Google Agenda : dialogue vocal et ciblage Google uniquement ajoutés ; tests de création et préavis à faire.
- A3 Dictaphone : enregistreur natif visible ajouté ; démarrage/arrêt/fichier et restrictions de service microphone à tester.
- A4 Pause vocale : liaison Vosk/écouteurs autorisés ajoutée ; faux positifs et absence de reprise automatique à tester.
- A5 Appels : annonce du contact via rôle CALL_SCREENING et service audio séparé ajoutée ; la réponse reste le bouton physique des écouteurs, sans décrochage vocal.
- CI #405 réussie : APK preview 1.9.0 compilée, artefact téléchargé et archive/APK contrôlées. Aucune fonctionnalité n'est encore validée sur POCO X7 Pro.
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

Statut global : **code source intégré en 1.9.0 ; build CI et tests sur POCO X7 Pro en attente**. Les fonctions ne sont pas considérées comme validées avant les essais.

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

Commande cible : **« Senshin, enregistre »**. Implémentation 1.9.0 : enregistreur natif Senshinia visible, avec notification persistante Arrêter, sauvegarde locale M4A dans Musique/Senshinia. Tests de permissions et de lancement en arrière-plan encore requis.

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

### A5. Annonce des appels entrants uniquement dans les écouteurs autorisés

Priorité : haute. Code source ajouté en 1.9.0 ; validation matérielle à faire.

Comportement décidé avec l'utilisateur :
- Actif uniquement quand le périphérique Bluetooth précisément enregistré est connecté.
- Annoncer dans les écouteurs le nom du contact qui appelle (ou « numéro inconnu » si l'identité n'est pas disponible).
- Ne pas demander une réponse vocale et ne pas tenter de décrocher par le code : l'utilisateur répond ou refuse avec le bouton physique de l'écouteur. C'est volontaire, car la fiabilité du contrôle de décroché tiers ne doit pas compromettre les appels.
- L'application Téléphone Android reste l'application par défaut et gère la sonnerie, l'interface et l'appel.
- Avec le Bluetooth de la voiture, aucune annonce Senshinia ; le système voiture peut afficher le nom grâce à ses propres fonctions de répertoire/identification, si elles sont prises en charge.
- Aucune réponse, aucun rejet et aucun raccrochage automatiques.
- L'annonce vérifie le profil d'écouteurs autorisé et route l'audio vers le périphérique de communication correspondant. Si la route ne peut pas être obtenue, Senshinia reste silencieuse ; l'appel natif continue normalement.

Implémentation source :
- `SenshinCallScreeningService` répond immédiatement « autoriser » à chaque appel et ne filtre/rejette aucun appel.
- Le rôle facultatif `ROLE_CALL_SCREENING` est demandé à l'utilisateur ; il ne remplace pas le rôle Téléphone par défaut.
- Le nom est recherché via `READ_CONTACTS`.
- `SenshinCallAnnouncementService` assure la lecture TTS courte dans le profil Bluetooth autorisé après le retour du service de filtrage.
- Configuration : connecter seulement les écouteurs à enregistrer, accorder `BLUETOOTH_CONNECT` (Android 12+), `READ_CONTACTS` puis le rôle `ROLE_CALL_SCREENING`.
- Les numéros masqués, les restrictions de l'opérateur et les fabricants peuvent empêcher la transmission d'une identité au service ; ne pas promettre l'annonce d'un numéro masqué.

Critères d'acceptation :
- Appel d'un contact enregistré avec écouteurs autorisés : le bon nom est prononcé dans les écouteurs.
- Appel masqué/inconnu : comportement neutre ; la sonnerie native continue.
- Aucun écouteur autorisé / voiture / enceinte / barre de son : aucune annonce Senshinia.
- Le bouton de réponse physique de l'écouteur continue à répondre via le téléphone natif.
- Aucun contrôle d'appel Senshinia ne raccroche, ne refuse ou ne décroche.
- Tester écran verrouillé, appel en attente, double appel et déconnexion des écouteurs pendant l'annonce.

## Lot A — ordre de réalisation proposé

1. Réparer et tester le réveil « Senshin ».
2. Refaire le flux conversationnel de Google Agenda.
3. Prouver la faisabilité de l'action Dictaphone ; si l'application actuelle ne démarre pas la capture, décider puis développer le dictaphone intégré.
4. Tester la pause vocale limitée aux écouteurs autorisés et sans reprise automatique, notamment avec musique contenant des paroles.
5. Tester l'annonce des appels avec le rôle CALL_SCREENING et les écouteurs autorisés ; utiliser uniquement le bouton physique pour répondre.
6. Corriger les erreurs CI puis exécuter les tests d'acceptation sur POCO X7 Pro avant de déclarer les fonctions opérationnelles.

## Suivi de validation

| Fonction | Code | Compilation/CI | Test POCO X7 Pro | Confirmation utilisateur |
|---|---|---|---|---|
| Réveil « Senshin » | À diagnostiquer | À faire après lot | À faire | Non validé |
| Google Agenda | À corriger | À faire après lot | À faire | Non validé |
| Démarrage Dictaphone | Faisabilité à vérifier | À faire après choix | À faire | Non validé |
| Pause vocale écouteurs | À concevoir | À faire après lot | À faire | Non validé |
| Annonce et réponse aux appels avec écouteurs | Faisabilité rôle/permission à valider | À faire après lot | À faire | Non validé |
