# Senshinia — refonte finale de l'expérience et périmètre fonctionnel

> Document de référence de conception. Cette spécification n'active aucun rôle Android et ne remplace aucune fonction existante.

## 1. Direction visuelle verrouillée

La maquette validée le 1 janvier 2027 devient la référence visuelle à reproduire dans les écrans Android :
- fond noir très profond, surfaces bleu-noir et cartes arrondies ;
- rouge / rouge néon comme couleur de marque Senshinia ;
- typographie blanche, secondaire gris-bleu, informations compactes mais lisibles ;
- mêmes proportions, hiérarchie, espacements, formes de cartes et navigation inférieure que la maquette ;
- œil lumineux Senshinia conservé comme emblème, mais mieux intégré aux écrans ;
- cinq destinations principales : Accueil, Assistant, Téléphone, Activité, Réglages ;
- pas de cartes décoratives inutiles, de faux statuts, de textes techniques à l'écran ou d'options sans action réelle.

La maquette est une référence de composition, pas un écran statique. Chaque bouton représenté doit avoir une action réelle ou être clairement indisponible.

## 2. Principe de non-régression

Aucune fonction existante ne doit disparaître lors de la refonte. Les fonctions suivantes doivent rester accessibles et leurs comportements existants doivent être préservés :
- assistant Android / VoiceInteractionService et mot de réveil « Senshin » ;
- moteur Vosk local et transfert vers SpeechRecognizer ;
- double appui des écouteurs et commande physique ;
- synthèse vocale et conversations multi-tours ;
- commandes musicales Android, Spotify App Remote, bibliothèque de playlists et volume ;
- ouverture de Waze et Google Maps ;
- agenda, création d'événements et rappels ;
- tâches rapides ;
- rappels de rondes, plages horaires, alarmes, sons et vibrations ;
- notes, recherche, export et coffre local chiffré ;
- enregistrements, lecture, transcription et suppression ;
- contacts d'urgence, SOS physique/vocal, partage de position et SMS d'urgence ;
- diagnostics de plantage et paramètres Android.

Toute extraction d'écran ou réorganisation UI doit continuer à appeler les fonctions métiers existantes. Aucune réécriture du moteur vocal, de l'urgence ou des alarmes ne doit être mélangée à un simple changement de présentation.

## 3. Navigation générale

1. **Accueil** — tableau de bord, disponibilité réelle des services, raccourcis et prochaine activité.
2. **Assistant** — conversation, historique, saisie écrite, microphone, état de capture, réponse vocale et commandes rapides.
3. **Téléphone** — clavier, contacts, favoris, appels récents, appels entrants/en cours, réglages d'appel et messages.
4. **Activité** — agenda, rappels, tâches, rondes, notes et enregistrements.
5. **Réglages** — assistant/voix, téléphone, messages, urgence/SOS, Bluetooth, musique, navigation, apparence, confidentialité et système.

Les écrans secondaires doivent avoir une navigation de retour claire. Aucun écran ne doit être abandonné sans moyen de retour.

## 4. Téléphone — critère de qualité « application principale »

Senshinia ne peut être présentée comme téléphone principal qu'après implémentation et validation des fonctions du rôle Android ROLE_DIALER :
- gestion ACTION_DIAL (avec et sans URI tel:) ;
- pavé numérique, saisie/effacement/coller et DTMF ;
- appels sortants via Android Telecom et sélection de la SIM/PhoneAccount ;
- InCallService complet ;
- écran d'appel entrant avec répondre/refuser, identité/numéro privé/inconnu, affichage verrouillé et notification de repli ;
- écran d'appel en cours : durée et état, raccrocher, muet, haut-parleur, écouteur, Bluetooth, clavier, attente/reprise, bascule, fusion/conférence lorsque Telecom expose la capacité ;
- appels multiples, erreurs, déconnexions, appels non-SIM exposés par Telecom ;
- historique appels entrants/sortants/manqués/refusés, rappels et détails ;
- notifications fiables d'appels manqués, avec ouverture de la fiche ou du journal correspondant ;
- contacts, favoris, recherche, gestion des numéros et liaison avec le répertoire Android ;
- paramètres de renvoi, double appel, messagerie et options opérateur via les réglages système lorsque disponibles ;
- chemin d'urgence transmis à Telecom par le rôle téléphone lorsqu'Android l'autorise.

Ne jamais afficher une fonction comme active si Telecom ou le téléphone ne la confirme pas. Ne jamais déclarer le rôle téléphone avant validation complète sur le POCO X7 Pro / HyperOS. Retour au composeur système disponible à tout moment.

## 5. Messages — critère de qualité « application Messages »

La fonction Messages doit être une vraie messagerie SMS/MMS locale, et pas un faux écran ou un simple lien :
- conversations classées par contact/numéro avec aperçu et date ;
- notifications des nouveaux messages, compteur non lus et ouverture directe de la conversation ;
- lecture complète des SMS reçus et envoyés ;
- rédaction, envoi, réponse, transfert, copie, partage et suppression ;
- nouveaux messages vers un contact ou un numéro ;
- conversations groupées et MMS/pièces jointes lorsque le réseau et l'appareil le permettent ;
- recherche dans les conversations ;
- sélection de SIM pour les appareils multi-SIM ;
- états d'envoi/échec et accusés de réception quand l'opérateur les expose ;
- gestion raisonnable du spam/numéros bloqués, sans filtrage silencieux des messages importants ;
- confidentialité des notifications sur écran verrouillé ;
- annonces vocales et lecture à voix haute uniquement sur activation explicite de l'utilisateur.

Pour être l'application SMS complète, Android demande séparément le rôle ROLE_SMS et les composants SMS_DELIVER / WAP_PUSH_DELIVER ainsi que les intents de composition/réponse. ROLE_DIALER ne remplace pas ROLE_SMS. Les deux rôles font donc l'objet de demandes système distinctes et facultatives. La messagerie RCS dépend du client/opérateur et ne doit pas être promise comme couverte par une implémentation SMS/MMS.

## 6. Urgence et commandes vocales

- prioriser une demande d'urgence explicite avant les contacts et les anciennes confirmations ;
- « appelle la police / les forces de l'ordre / la gendarmerie » doit déclencher le parcours 17/112 correctement résolu ;
- pompiers, SAMU, SAMU social, secours et numéros spécialisés restent différenciés ;
- pour 114, proposer le canal texte/tchat/vidéo adapté et ne jamais tenter de le présenter comme un appel vocal normal ;
- permettre « envoie un SMS à [contact] » et « lis-moi les messages de [contact] » après autorisations ;
- pour un numéro d'urgence accessible par SMS, ouvrir le parcours de message approprié ; ne pas convertir silencieusement en appel vocal ;
- commandes d'urgence testées exclusivement avec des numéros personnels consentants, jamais avec un appel réel aux secours ;
- le SOS système POCO/HyperOS reste indépendant et doit toujours être recommandé comme secours.

## 7. Assistant vocal et microphone — fiabilité prioritaire

Objectif UX : une activation comprise dès la première phrase, sans devoir répéter le mot ou rappuyer trois fois.

Travail nécessaire :
- cartographier les états audio avec une seule machine d'état : veille, détection, transfert, écoute de commande, traitement, réponse et reprise ;
- conserver la totalité de la phrase qui suit le mot de réveil ;
- synchroniser la libération réelle d'AudioRecord/Vosk avant SpeechRecognizer ;
- ne jamais lancer deux moteurs concurrents sur le microphone ;
- contrôler l'état de permission, focus audio, service et moteur de reconnaissance ;
- un premier échec doit produire une seule reprise rapide et lisible, pas une boucle ou un état bloqué ;
- watchdog borné, logs diagnostiques utiles et reprise après interruption par un appel, Bluetooth ou une autre application ;
- le double appui écouteur doit démarrer le même flux sans perte de la première commande ;
- pendant un appel téléphonique, libérer le microphone assistant et respecter le routage Telecom ;
- réglages visibles du micro, du mot de réveil et de la veille, avec état honnête.

Limite de plateforme : Android/HyperOS et les restrictions de service au premier plan, la batterie, le constructeur et la concurrence audio peuvent interrompre une écoute. La conception doit maximiser la disponibilité et récupérer proprement, mais ne doit jamais promettre une capture 24/7 sans interruption ni prétendre pouvoir contourner les règles système.

## 8. Icône et identité

Créer une icône d'application futuriste cohérente avec l'illustration approuvée : œil rouge lumineux, orbite/verre sombre, contraste élevé, symbole lisible en petite taille. Prévoir icône adaptive, icône ronde, version monochrome Android et tailles requises. Le logo intérieur de l'application et l'icône du lanceur doivent utiliser le même langage graphique.

## 9. Qualité, confidentialité et accessibilité

- aucun faux contact, faux appel, faux message, fausse notification ou faux état de service ;
- permissions demandées au moment utile et expliquées ;
- aucun contenu SMS ou contact envoyé vers un serveur pour afficher l'écran local ;
- données privées conservées localement autant que possible et coffre chiffré existant préservé ;
- libellés accessibles, contraste suffisant, zones tactiles confortables et textes adaptés aux petites tailles ;
- mode sombre d'abord, rouge signature, prise en compte des tailles d'écran et du verrouillage ;
- aucun bouton mort et aucune option décorative sans fonction réelle ;
- tous les écrans doivent survivre à rotation, mise en arrière-plan, retour d'activité et recréation lorsque requis.

## 10. Stratégie de livraison — aucun basculement risqué

1. Baseline de non-régression et inventaire des fonctions existantes.
2. Refonte des composants visuels et de la navigation, sans modifier la logique métier.
3. Écrans téléphone et intégration Telecom ; tests automatisés et essais d'appels personnels entre deux téléphones.
4. Messagerie SMS/MMS et rôle ROLE_SMS séparé ; tests de réception/envoi avec numéros de test.
5. Fiabilisation des transitions micro et essais POCO X7 Pro/HyperOS.
6. Revue de toutes les permissions, notifications et états d'erreur.
7. Activation optionnelle des rôles Téléphone et SMS uniquement après réussite des critères d'acceptation et confirmation explicite de l'utilisateur.

La version finale n'est terminée que lorsque compilation, tests automatisés, tests de non-régression et essais physiques réussissent. Une APK qui compile n'est pas une validation finale.
