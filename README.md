# Senshin IA — application Android native

## Version et périmètre

Le projet Android natif est développé sur la branche `android-native`. La branche `main` et l'ancienne version web/PWA restent intactes.

- Version de travail : **1.0.7**
- Application de test : `fr.senshin.ia.preview` — nom affiché **Senshin IA — Test**
- Application de diffusion : `fr.senshin.ia`
- Langue : français
- Aucun compte Senshin, serveur ou abonnement requis
- Aucune API IA payante intégrée

## Fonctions

- Accueil simplifié avec un grand bouton Senshin et affichage du dernier texte prononcé.
- Onglets Accueil, Rondes, Notes et Paramètres.
- Rappels de ronde configurables et restauration après redémarrage.
- Notes de service locales avec heure réelle de saisie et heure des faits séparée lorsque celle-ci est dictée.
- Recherche, lecture, suppression et export manuel des notes.
- Notes et contacts professionnels chiffrés avec AES-GCM ; clé conservée dans Android Keystore.
- Répertoire professionnel local distinct des contacts personnels : PC, chef de poste, collègues, etc.
- Confirmation vocale obligatoire avant chaque appel (« oui je confirme » / « non »).
- Demande du rôle Assistant Android et du rôle Téléphone par défaut.
- Pavé numérique Android et service d'appel entrant/en cours.
- Partage volontaire de la position uniquement à la demande.

Les notes ne sont pas envoyées automatiquement à un service distant. Les exports sont effectués manuellement. Les anciennes notes et l'ancien contact unique de la version précédente sont repris lors de la mise à jour si le chiffrement local réussit.

## Téléphone et assistant Android

Le manifeste déclare les filtres `ACTION_DIAL` et le service `InCallService` avec l'interface d'appel. Ces éléments correspondent aux critères Android pour demander le rôle `ROLE_DIALER`. L'utilisateur doit accepter explicitement le rôle dans Android. Le comportement doit ensuite être vérifié sur l'appareil réel, car HyperOS peut ajouter des restrictions.

Le rôle Assistant est demandé via `RoleManager.ROLE_ASSISTANT`. La page Paramètres fournit aussi un accès à la fiche Android de Senshin pour examiner les éventuels blocages de paramètres restreints.

Quand Android lance Senshin via `ACTION_ASSIST` ou `ACTION_VOICE_COMMAND`, l'application ouvre l'écoute sans obliger l'utilisateur à prononcer le mot « Senshin ». Cela correspond au geste ou raccourci Assistant fourni par le système, si HyperOS autorise Senshin comme assistant et transmet bien l'action à l'application.

Pour les appels d'urgence, le rôle Téléphone par défaut permet à Senshin d'utiliser `TelecomManager.placeCall()` après confirmation vocale. Android conserve toutefois l'interface d'appel d'urgence du téléphone système. Ne jamais tester le 15, 17, 18 ou 112 par un véritable appel.

## Reconnaissance vocale et mode réveil

La dictée de commandes et de notes privilégie le moteur embarqué Android en français. Senshin ne bascule pas silencieusement vers un service distant. Le modèle français hors ligne doit être installé dans les réglages vocaux Android.

**Le mot-clé personnalisé « Senshin » en écoute permanente n'est pas encore implémenté dans cette version.** La sélection de Senshin comme assistant et le lancement par geste système sont distincts du détecteur de mot-clé. La prochaine étape nécessite un détecteur local dédié, un microphone en service visible et une vérification de la consommation de batterie et du comportement écran éteint.

Android réserve certaines interfaces de détection de hotword matérielle aux composants système. Pour une application tierce, il faut donc étudier un détecteur logiciel embarqué et vérifier les limites du téléphone. Un service micro ne doit être activé qu'à la demande, avec une notification persistante et un contrôle d'arrêt clair.

## Limites et validation sur POCO / HyperOS

- La version n'a pas été testée physiquement sur le POCO. La compilation valide le code et la génération de l'APK, pas le microphone, l'écran verrouillé, l'autorisation des rôles ni les appels réels.
- Le comportement des appels sans déverrouillage dépend de l'acceptation du rôle Téléphone et Assistant par HyperOS, des autorisations, et du geste Assistant du téléphone.
- Les restrictions de batterie peuvent interrompre les services en arrière-plan.
- Les notes de Senshin sont un carnet de travail local. Elles ne constituent pas une main courante officielle et ne remplacent ni le PDA de l'entreprise ni les procédures du site.

## APK de test et diffusion

Le workflow GitHub Actions produit une APK de test `fr.senshin.ia.preview`, signée avec une clé persistante de test. Elle peut s'installer à côté de l'application classique `fr.senshin.ia` et se mettre à jour avec les futures APK de test.

La version de diffusion `fr.senshin.ia` nécessite les secrets privés `SENSHIN_KEYSTORE_BASE64` et `SENSHIN_KEYSTORE_PASSWORD` dans GitHub Actions. Ne jamais déposer la clé de production ou son mot de passe dans le dépôt ou dans une conversation.

Ne jamais changer l'identifiant `fr.senshin.ia` ni remplacer la clé de signature de production après la première diffusion.
