# Senshin IA — application Android native

## Version et périmètre

Le projet Android natif est développé sur la branche `android-native`. La branche `main` et l'ancienne version web/PWA restent intactes.

- Version de travail : **1.0.6**
- Application de test : `fr.senshin.ia.preview` — nom affiché **Senshin IA — Test**
- Application de diffusion : `fr.senshin.ia`
- Langue : français
- Aucun compte Senshin, serveur ou abonnement requis
- Aucune API IA payante intégrée

## Fonctions de travail

- Accueil sous forme de conversation avec commande vocale ou texte.
- Gestion des rappels de rondes, des intervalles et de la reprise après redémarrage.
- Notes de service enregistrées sur l'appareil, avec date/heure réelle de saisie.
- Heure de l'événement séparée de l'heure de saisie lorsque l'agent indique explicitement une heure (par exemple « il est 4 h 18 »).
- Lecture, recherche, suppression et export manuel des notes.
- Répertoire distinct de contacts professionnels : PC, chef de poste, collègues et numéros utiles. Il ne remplace pas et ne modifie pas les contacts personnels du téléphone.
- Appels sortants soumis à une confirmation explicite (« oui je confirme » ou « non »).
- Demande du rôle Téléphone Android par défaut, pavé numérique, interface d'appel entrant et interface pendant un appel.
- Partage volontaire de la position uniquement à la demande.

Les notes et contacts sont chiffrés localement en AES-GCM avec une clé conservée dans Android Keystore. Ils ne sont pas envoyés automatiquement à un service externe. L'export est déclenché manuellement depuis l'application.

Les anciennes notes et l'ancien contact unique de la version précédente sont migrés vers le stockage chiffré lors de la mise à jour, si le chiffrement local réussit.

## Reconnaissance vocale et confidentialité

Senshin privilégie le moteur de reconnaissance vocale embarqué d'Android. Il ne bascule pas silencieusement vers une reconnaissance distante. Pour utiliser la dictée hors ligne, le moteur Android du téléphone doit prendre en charge la reconnaissance embarquée et disposer du modèle français téléchargé. Si ce moteur n'est pas disponible, Senshin l'indique au lieu d'envoyer les notes de service dans le cloud.

La qualité de reconnaissance dépend du microphone du téléphone, du modèle vocal installé, du bruit ambiant, de la distance et de la façon de parler. La confirmation d'appel refuse les réponses vocales trop ambiguës ; une réponse courte « oui » sans score de confiance suffisant est redemandée.

## Téléphone et appels d'urgence

Senshin déclare les éléments Android nécessaires pour demander le rôle `ROLE_DIALER` : intent `ACTION_DIAL`, pavé de numérotation et service `InCallService` avec écrans d'appel entrant/en cours. L'utilisateur doit accepter explicitement le changement dans Android.

Lorsque Senshin est effectivement l'application Téléphone par défaut, l'application utilise `TelecomManager.placeCall()`, y compris pour les numéros d'urgence. Android conserve toutefois la main sur l'interface d'appel d'urgence et peut afficher son application Téléphone système. Aucun appel vers le 15, 17, 18 ou 112 ne doit être effectué pour tester l'application.

Le rôle Téléphone par défaut change la gestion habituelle des appels entrants et sortants. Il est donc recommandé de tester d'abord les appels vers un contact professionnel non urgent et de vérifier le comportement sur le téléphone réel.

## Limites à vérifier sur le POCO / HyperOS

- Le service Android d'assistant permet à Senshin d'être sélectionné comme assistant et d'être lancé par les mécanismes système compatibles, y compris depuis l'écran verrouillé. **Le mot-clé personnalisé « Senshin » en écoute permanente n'est pas encore implémenté.** La disponibilité d'un déclencheur vocal matériel et son fonctionnement en français doivent être vérifiés sur le modèle de téléphone.
- L'application n'a pas encore été testée sur le POCO réel. Le build Android valide la compilation et la génération de l'APK, pas la fiabilité du microphone, le fonctionnement écran éteint ni l'acceptation du rôle Téléphone par HyperOS.
- Les restrictions de batterie, l'autorisation du microphone, l'autorisation d'appel, le modèle vocal hors ligne et le rôle Téléphone doivent être configurés et validés sur le téléphone.
- Les notes de Senshin sont un carnet de travail local. Elles ne constituent pas une main courante officielle et ne remplacent ni le PDA de l'entreprise ni les procédures du site.

## APK de test et diffusion

Le workflow GitHub Actions produit une APK de test `fr.senshin.ia.preview`, signée avec une clé persistante de test. Elle peut s'installer à côté de l'ancienne application `fr.senshin.ia` et ne doit pas être considérée comme une version de production.

La version de diffusion `fr.senshin.ia` nécessite les secrets de signature privés `SENSHIN_KEYSTORE_BASE64` et `SENSHIN_KEYSTORE_PASSWORD` dans GitHub Actions. Ne jamais déposer la clé de production ou son mot de passe dans le dépôt ou dans une conversation.

Ne jamais changer l'identifiant `fr.senshin.ia` ni remplacer la clé de signature de production après la première diffusion.
