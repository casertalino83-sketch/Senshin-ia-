# Senshinia — reconstruction du composeur téléphonique Android

## Décision de sécurité

Construire un véritable composeur Android par défaut est techniquement possible. En revanche, il ne faut **pas** demander le rôle système `ROLE_DIALER` tant que le pavé numérique, le service `InCallService`, l'écran d'appel entrant, l'écran d'appel en cours, les états multiples et le retour arrière n'ont pas tous été implémentés et testés sur le POCO X7 Pro.

La branche `feature/native-dialer-foundation` est isolée de `android-native`. Aucune modification de cette branche ne doit rendre Senshinia composeur par défaut automatiquement. Le téléphone Android actuellement choisi par l'utilisateur reste le composeur par défaut tant que la validation complète n'est pas terminée.

## Ce que le rôle Téléphone signifie réellement

Android sépare la téléphonie réseau et l'interface du composeur. La SIM, l'opérateur et le framework Telecom continuent de gérer la connexion. L'application qui détient `ROLE_DIALER` fournit l'interface d'appel et doit gérer les appels que Telecom lui présente.

Les exigences Android minimales sont :
- déclarer et traiter `Intent.ACTION_DIAL`, avec et sans URI `tel:` ;
- fournir un clavier de numérotation fonctionnel ;
- implémenter un `InCallService` non nul ;
- fournir une interface d'appel entrant et une interface d'appel en cours ;
- gérer tous les appels exposés par Telecom sans supposer qu'ils viennent forcément de la SIM ;
- demander le rôle par le dialogue système `RoleManager.ROLE_DIALER`, seulement après validation et à la demande explicite de l'utilisateur.

Senshinia conservera son rôle d'assistant vocal séparément. La demande du rôle Téléphone ne doit ni supprimer ni remplacer la configuration Assistant.

## Fonctions indispensables avant toute activation

### 1. Pavé numérique et lancement des appels
- pavé numérique tactile avec effacement, appui long et collage ;
- saisie des URI `tel:` reçues d'autres applications ;
- appels sortants via Telecom, avec les permissions et erreurs système traitées ;
- choix de la SIM / PhoneAccount pour les appareils multi-SIM, en respectant le choix défini dans Android ;
- numérotation DTMF pendant un appel et gestion des séquences post-numérotation lorsque Telecom les expose ;
- prise en charge des numéros d'urgence par le chemin Telecom autorisé au composeur par défaut. Ne jamais fabriquer une fausse confirmation d'appel.

### 2. Appels entrants
- écran plein format quand Android le demande, y compris écran verrouillé ;
- numéro, nom du contact, photo lorsqu'elle existe et présentation « numéro privé / inconnu » ;
- boutons répondre et refuser ;
- notification de repli si Android ou HyperOS n'autorise pas l'écran plein format ;
- vibration/son sans interférer avec le son système ;
- aucune règle de filtrage ou de rejet implicite : les appels sont autorisés par défaut.

### 3. Appel en cours
- raccrocher, couper/rétablir le micro, haut-parleur ;
- sélectionner écouteur, haut-parleur, casque filaire ou périphérique Bluetooth selon les endpoints réellement disponibles ;
- attente / reprise, bascule entre deux appels, fusion/conférence et DTMF uniquement lorsque les capacités du Call le permettent ;
- durée, état réel de l'appel, gestion des états d'échec et de déconnexion ;
- interface résistante à la rotation, au verrouillage, au retour à l'accueil et à la destruction/recréation de l'activité ;
- plusieurs appels simultanés et appels non-SIM présentés par Telecom.

### 4. Contacts, favoris et historique
- recherche et sélection dans les contacts Android, sans importer inutilement le répertoire ;
- favoris et raccourcis de numérotation ;
- historique appels entrants, sortants, manqués et refusés ;
- rappel depuis l'historique, détails, date, durée et suppression selon les possibilités/permissions Android ;
- distinction des numéros privés, inconnus, internationaux et des contacts enregistrés ;
- permissions Contacts et Journal d'appels demandées séparément, avec explication claire.

### 5. Paramètres et fonctions dépendant de l'opérateur
- réglages Senshinia : thème, affichage, vibration, annonce du nom, confidentialité locale et préférences d'interface ;
- accès clair aux réglages Android pour les éléments contrôlés par la SIM, l'opérateur ou le firmware ;
- état et sélection des comptes téléphoniques/abonnements quand l'API le permet ;
- accès au numéro de messagerie vocale lorsqu'Android et l'opérateur le fournissent.

Ne pas prétendre que le composeur peut remplacer les menus opérateur. Les options Wi-Fi Calling, renvoi d'appel, double appel, messagerie vocale visuelle, enregistrement d'appel et certaines options SIM sont contrôlées par l'opérateur, le firmware ou une application système. Senshinia doit les afficher comme disponibles ou non disponibles et ouvrir les réglages système correspondants ; elle ne doit pas simuler leur fonctionnement.

### 6. Intégration Senshinia
- annonce du nom de l'appelant dans les écouteurs seulement avec préférence explicite et permission Contacts ;
- commande vocale « Senshin, appelle X » qui résout un contact sans ambiguïté ;
- pour un ordre d'urgence explicitement reconnu, transmission directe à Telecom quand Senshinia détient le rôle Téléphone ;
- si le moteur vocal ne comprend pas clairement la destination, ne pas deviner : demander de répéter ;
- le détecteur de réveil ne doit jamais monopoliser le micro pendant un appel ;
- le service de screening existant doit continuer à laisser passer les appels tant qu'une fonction de filtrage n'a pas été explicitement choisie par l'utilisateur.

## Architecture prévue

- `SenshinDialerActivity` : activité répondant à `ACTION_DIAL`, pavé numérique, recherche et historique.
- `SenshinInCallService` : point d'entrée Telecom et gestion de cycle de vie des appels.
- `SenshinCallRepository` : état observable des appels, sans conserver de références mortes après déconnexion.
- `SenshinIncomingCallActivity` : interface d'appel entrant déclenchée par le service, avec notification plein écran en repli.
- `SenshinOngoingCallActivity` : commandes d'appel et sélection des endpoints audio.
- `SenshinCallLogRepository` et `SenshinContactsRepository` : accès minimal et local aux données Android.
- `SenshinDialerSettings` : statut du rôle, choix UI, diagnostic, et instructions de retour au composeur système.

Les appels sont contrôlés au moyen des objets `Call` fournis par Telecom. Aucun service ne doit ouvrir un second canal audio ni tenter de gérer la radio/SIM directement. À partir d'Android 14 / API 34, le routage audio doit privilégier `requestCallEndpointChange` et les callbacks d'endpoints ; les anciennes méthodes sont uniquement des replis compatibles avec les versions plus anciennes.

## Déploiement sans risque

1. **Fondations et contrat Telecom** — classes, manifeste candidat, gestion des états et tests unitaires. Aucun rôle demandé.
2. **Pavé et annuaire** — `ACTION_DIAL`, contacts, favoris et historique. Aucun rôle demandé.
3. **Interface d'appels** — appel entrant, appel en cours, états multiples, audio, Bluetooth, verrouillage et notifications. Aucun rôle demandé.
4. **Validation système** — tests sur émulateur pour les flux disponibles, puis tests physiques sur POCO X7 Pro avec appels entrants et sortants réels non urgents entre deux téléphones, double SIM si disponible, écouteurs Bluetooth, haut-parleur, verrouillage et redémarrage.
5. **Activation facultative** — uniquement après réussite des tests : écran de diagnostic vert, sauvegarde de la procédure de retour, puis dialogue Android de demande du rôle Téléphone. Jamais de bascule silencieuse.
6. **Retour arrière** — accès immédiat à l'écran des applications par défaut Android pour sélectionner le composeur précédent. Vérification que ce retour restaure les écrans d'appel natifs.

## Conditions d'acceptation bloquantes

Ne pas demander `ROLE_DIALER` si une seule des conditions suivantes est vraie :
- le service InCall n'est pas relié ou ne survit pas à une recréation de processus ;
- un appel entrant peut sonner sans interface répondre/refuser ;
- l'écran d'appel en cours ne permet pas de raccrocher ;
- le micro, le haut-parleur ou Bluetooth n'est pas routé selon l'état confirmé par Telecom ;
- les appels multiples ne sont pas représentés correctement ;
- le choix de SIM/PhoneAccount n'est pas respecté ;
- un appel d'urgence est mal classé ou redirigé vers un contact ;
- le retour au composeur système n'a pas été essayé ;
- le comportement écran verrouillé et le comportement HyperOS ne sont pas vérifiés sur l'appareil réel.

Un build vert n'est pas une validation téléphonique. Aucun appel vers un numéro d'urgence ne doit être utilisé pour tester.

## État initial relevé dans le dépôt

Sur `android-native` :
- `AndroidManifest.xml` ne déclare pas de filtre `ACTION_DIAL` ni de `InCallService` ;
- `MainActivity` est enregistrée pour le lanceur et l'assistant, pas pour le pavé du composeur ;
- `SenshinCallScreeningService` autorise les appels et fait de l'identification d'appelant ; il ne répond, ne rejette ni ne gère l'interface d'appel ;
- `PhoneCallSupport` utilise encore le composeur système et l'automatisation d'accessibilité pour les numéros d'urgence.

L'ancien prototype de composeur a été retiré en 1.10.37 parce qu'il ne constituait pas une application Téléphone complète. Il ne faut pas le réactiver sans refaire l'ensemble des interfaces et du cycle de vie Telecom.

## Références Android officielles

- InCallService et exigences du rôle Composeur : https://developer.android.com/reference/android/telecom/InCallService
- Vue d'ensemble du framework Telecom : https://developer.android.com/develop/connectivity/telecom
- Appels sortants via TelecomManager : https://developer.android.com/reference/android/telecom/TelecomManager
- Routage audio des appels : https://developer.android.com/reference/android/telecom/InCallService
- Politique des permissions réservées aux applications par défaut : https://developer.android.com/guide/topics/permissions/default-handlers
