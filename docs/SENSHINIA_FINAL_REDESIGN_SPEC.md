# Senshinia — cahier des charges de la refonte complète

Date de cadrage : 1 janvier 2027
Branche de travail : feature/native-dialer-foundation
Branche de référence stable : android-native

## Décision visuelle verrouillée

La maquette approuvée par l'utilisateur est la référence de conception. Conserver sa composition et sa hiérarchie : fond noir bleuté, cartes bleu nuit, typographie blanche, rouge lumineux comme couleur de marque Senshinia, orbite/œil central, navigation basse à cinq destinations et écrans dédiés aux appels et à l'activité. Ne pas remplacer cette direction par un autre thème. Les quatre écrans de référence sont : Accueil, Téléphone, appel en cours et Activité. Les écrans complémentaires doivent reprendre les mêmes composants, rayons, contrastes, espacements, boutons et états.

Couleurs de base : fond #080D16, surface #111C2B, carte #172333, accent rouge #F04458, texte #FFFFFF, texte secondaire #AAB6C7, succès #4DD19A, avertissement #F0B45B. Le rouge identifie Senshinia et ses actions importantes, il ne sert pas de décoration partout.

## Navigation principale

1. Accueil — tableau de bord, état réel de l'assistant, raccourcis Appeler / Agenda / Notes / Musique, résumé SOS et prochaine action.
2. Assistant — conversation vocale et écrite, mot de réveil, microphone, historique et actions vocales.
3. Téléphone — Favoris, Récents, Contacts, pavé, appels entrants et appels en cours.
4. Activité — Agenda, Rappels, Rondes, Notes, Tâches et Enregistrements.
5. Réglages — catégories utiles : Assistant, Téléphone, Messages, Urgence/SOS, Écouteurs, Musique, Navigation, Confidentialité, Apparence et Système. Les diagnostics et options avancées restent dans une sous-section avancée.

## Téléphone — critères obligatoires

Senshinia ne peut devenir téléphone par défaut qu'après implémentation et essais réels du rôle Android ROLE_DIALER. Le composeur devra couvrir les numéros saisis, ACTION_DIAL, contacts, favoris, historique entrant/sortant/manqué, rappel, SIM choisie et multi-SIM lorsque l'appareil le propose. Il doit afficher numéro privé/inconnu, erreurs réseau/SIM et état d'appel réel.

Les appels entrants doivent toujours avoir une interface pour répondre/refuser, visible écran verrouillé, avec notification plein écran ou notification de repli selon ce qu'Android/HyperOS autorise. Chaque appel manqué doit produire une notification dédiée, ouvrable, avec rappel et accès au détail. Les appels actifs doivent inclure raccrocher, micro muet, haut-parleur, écouteur, Bluetooth/casque filaire, DTMF, attente/reprise, bascule et conférence uniquement si Telecom annonce ces capacités. La durée et l'état doivent suivre l'objet Call fourni par Telecom, jamais une simulation locale.

Le service InCallService doit survivre aux changements d'activité, retour écran d'accueil, verrouillage, recréation de processus et appels simultanés. Il ne doit pas supposer que tous les appels viennent de la SIM. Le routage audio doit exposer uniquement les terminaux annoncés par Android. Les fonctions opérateur/firmware indisponibles doivent ouvrir les réglages système au lieu de prétendre fonctionner.

Ne jamais demander ROLE_DIALER avant réussite de tous les tests bloquants et disponibilité immédiate du retour au composeur système.

## Messages — critères obligatoires

Créer un véritable espace Messages dans Senshinia : liste de conversations, recherche, fil de discussion, nouveau message, saisie vocale, lecture TTS, pièces jointes prises en charge, messages envoyés/reçus, accusés d'envoi/livraison uniquement lorsqu'ils sont réellement fournis par le réseau. Les échanges doivent s'ouvrir depuis l'accueil, le téléphone et l'assistant.

Pour recevoir les SMS/MMS dans Senshinia et écrire dans le fournisseur de téléphonie, elle devra satisfaire aux exigences Android et demander séparément ROLE_SMS. Implémenter les récepteurs SMS_DELIVER et WAP_PUSH_DELIVER ainsi que SENDTO et RESPOND_VIA_MESSAGE. Tant que le rôle SMS n'est pas accordé, les messages restent remis à l'application Messages choisie par Android ; ne pas afficher une boîte de réception Senshinia fictive.

Prévoir des commandes naturelles : « envoie un SMS à [contact] », « lis mon dernier message », « lis les messages de [contact] », « réponds [texte] », avec désambiguïsation si plusieurs contacts correspondent et confirmation avant tout envoi si le destinataire ou le contenu est incertain. La lecture audio doit respecter les préférences et la confidentialité ; aucun message ne doit être lu à voix haute à proximité d'autres personnes sans réglage explicite.

### Urgence 114

Le 114 doit être proposé comme moyen de communication écrite. Le service officiel documente l'envoi de SMS au 114, ainsi que son application/site pour tchat et visio. Le bouton « Contacter le 114 » ouvre la conversation SMS préremplie ou le canal officiel disponible ; la confirmation affichée doit distinguer demande transmise à Android, SMS envoyé, livraison confirmée et réponse reçue. Ne jamais prétendre qu'un SMS accepté par Android signifie que le 114 l'a reçu ou qu'une intervention est engagée.

Conserver le scénario SOS actuel : appel au 17 préparé selon le rôle Android disponible, SMS aux proches configurés, SMS au 114 dans le scénario d'urgence silencieuse, position GPS si permission et localisation valides, test physique ponctuel vers un numéro personnel seulement. Quand ROLE_DIALER est activé et testé, les ordres vocaux explicites d'urgence doivent prendre le chemin Telecom direct prévu pour un composeur par défaut. Ne pas utiliser un numéro d'urgence pour tester.

RCS et les fonctions propriétaires de Google Messages ne doivent pas être promises sans API Android/interopérabilité publique. Le périmètre de base est SMS/MMS natif.

## Assistant vocal et microphone — critères obligatoires

Préserver Vosk, le modèle local français, SpeechRecognizer, VoiceInteractionService, la synthèse vocale et le double appui des écouteurs. Améliorer le passage de relais pour qu'une seule couche possède le microphone à un instant donné. Un ordre « Senshin, [commande] » doit réutiliser toute la phrase détectée et ne pas perdre les mots après le réveil. Un double appui écouteur doit démarrer directement une capture de commande ; en cas de BUSY/timeout, Senshinia réessaie automatiquement avec un nombre borné de tentatives et signale clairement l'état, sans obliger l'utilisateur à rappeler trois fois.

Ajouter un watchdog et des diagnostics de santé micro : autorisation, service actif, modèle chargé, prise du microphone, dernier signal audio, dernier réveil, cause d'échec et reprise. Garder la veille persistante autant que les règles Android et le firmware HyperOS le permettent. Android restreint l'accès au microphone en arrière-plan et le constructeur peut tuer ou suspendre des services : aucun texte ni écran ne doit promettre un micro garanti 100 % du temps. L'interface doit cependant montrer un état réel et rétablir automatiquement la veille lorsqu'une interruption récupérable survient.

## Préservation — aucune régression

Conserver le fonctionnement antérieur : mot de réveil et alias, commandes écouteurs, contacts d'urgence chiffrés, déclencheur physique Volume+ 5 secondes, test ponctuel, position GPS, alertes et SMS, rondes, alarmes, notes chiffrées, tâches, Google Agenda/rappels, enregistreur Senshinia, transcriptions, Spotify App Remote et bibliothèque de playlists, commandes média/volume, Waze, Google Maps, diagnostics de crash, VoiceInteractionService et permissions déjà nécessaires.

Les options avancées existantes doivent être déplacées et reformulées si elles sont trop techniques, pas supprimées. Les réglages morts, trompeurs ou non opérationnels doivent être retirés de la navigation visible et remplacés par un état réel ou une explication utile. Ne jamais supprimer une fonction métier existante sans preuve qu'elle est obsolète et sans migration de ses données.

## Portes de validation avant version finale

- Build Gradle et tests unitaires verts sur la branche de travail.
- Différence vérifiée contre la branche de référence : aucune perte non intentionnelle de fonctions, permissions, données ou intégrations.
- Tests sur POCO X7 Pro / HyperOS : appels entrants/sortants entre téléphones de test, appel manqué et notification, verrouillage/déverrouillage, SIM et multi-SIM disponible, haut-parleur, Bluetooth, casque filaire, attente/bascule/conférence si l'opérateur le permet, redémarrage, retour au téléphone système.
- Messages : SMS entrants/sortants, conversation longue, réponses, contacts, pièces jointes MMS supportées, notifications, mode avion, perte réseau, rôle SMS retiré et rétabli, ouverture externe de Messages en repli.
- Urgence : tests unitaires du routage et essais uniquement sur destinataires personnels consentants ; aucun appel ni SMS réel vers les numéros d'urgence pour un test.
- Micro : essais au premier plan, écran éteint/verrouillé, veille prolongée, double appui écouteur, première commande après réveil, média en lecture, appel actif, enregistrement et récupération après indisponibilité micro.
- Vérification par l'utilisateur sur le POCO avant la bascule des rôles ROLE_DIALER/ROLE_SMS.
- Retour arrière : rétablir en quelques étapes le composeur et l'application Messages précédents. Garder le SOS HyperOS indépendant.

Une compilation verte ne vaut ni validation téléphonique, ni validation micro, ni validation HyperOS. La version ne sera appelée « finale » qu'après les portes ci-dessus.
