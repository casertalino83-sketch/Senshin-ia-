# SENSHINIA — À LIRE EN PREMIER AVANT TOUTE REPRISE

> **Règle obligatoire pour chaque conversation de développement :** repartir de ce fichier et du dernier état de la branche `android-native`. Ne jamais supposer qu'un ancien échange décrit encore le code actuel.

## Source de vérité — ordre de lecture

1. **`PROJECT_STATUS.md`** — état actuel, version, commit et dernière CI connue. C'est la référence pour savoir ce qui est livré ou encore à tester.
2. **`.senshinia/CONTINUITY.md`** — fiche de reprise courte : dernier retour réel de l'utilisateur, blocages et prochaine action.
3. **`.senshinia/CHANGE_LOG.md`** — journal technique chronologique. Ajouter une entrée pour chaque modification, diagnostic, décision ou test nouveau.
4. **`.senshinia/ROADMAP.md`** — idées et travaux prévus. Une idée dans cette feuille de route n'est pas une fonction codée.
5. **`README.md`** — description fonctionnelle destinée aux utilisateurs.

Ne pas recopier tout l'historique dans tous les fichiers. Mettre à jour la fiche de reprise et le statut courant, puis **ajouter uniquement les nouveautés** au journal.

## Procédure obligatoire à chaque session

- Vérifier le HEAD de `android-native` avant toute modification et lire les cinq références ci-dessus (ou les sections directement utiles).
- Inspecter les fichiers réellement présents dans cette branche ; ne pas se fier à un ancien extrait de code ou à une ancienne conversation.
- Modifier exclusivement `android-native` pour l'application Android. **Ne jamais pousser de changement Android sur `main`.**
- Pour chaque changement, noter dans `.senshinia/CHANGE_LOG.md` : demande, diagnostic, fichiers concernés, comportement modifié, permissions, résultat de compilation/CI et tests matériels encore nécessaires.
- Mettre ensuite à jour `PROJECT_STATUS.md` et le bloc de reprise de `.senshinia/CONTINUITY.md` avec le nouvel état réel et la prochaine action précise.
- Modifier `README.md` seulement si la description destinée à l'utilisateur change.
- Distinguer clairement : **codé**, **compilé**, **testé en CI**, **essayé physiquement** et **confirmé par l'utilisateur**. Une compilation ne valide jamais le Bluetooth, le microphone, HyperOS ou un geste physique.
- Ne pas déclarer une fonction opérationnelle si le dernier essai matériel utilisateur dit le contraire. Garder les anciennes entrées historiques ; corriger le statut courant sans effacer l'historique.
- Ne jamais inscrire dans ce dépôt public de clé, mot de passe, numéro personnel, donnée de contact privée ou contenu réel de main courante.

## Rappel à mettre en tête des fichiers source modifiés

Au début de chaque fichier source important modifié, conserver un court commentaire pointant vers ce fichier d'entrée, `PROJECT_STATUS.md`, `.senshinia/CONTINUITY.md` et `.senshinia/CHANGE_LOG.md`. **Le commentaire est un pointeur, pas un deuxième journal** : ne pas y recopier l'historique.

## Point de reprise confirmé — 22 décembre 2026

- Dépôt : `casertalino83-sketch/Senshin-ia-`.
- Branche de travail : `android-native` uniquement ; ne jamais modifier `main`.
- Version de travail et preview compilée : **1.8.0**, `versionCode 48`.
- Commit code : `e2daf3342c6333114c21802ea768b3576fa76f85`. CI #344 réussie ; SHA-256 APK `84217ed87495d1ee5ebb67a9fa719ba003fbb951c6e81bd334b28fcfb562cc63`.
- CI #343 sur le commit précédent `05d7ba0056cd16ed52350e86f639ed902c2b7149` a échoué sur une référence Compose non résolue ; correction faite dans `e2daf3342c6333114c21802ea768b3576fa76f85` via `consumeForceVoiceStartRequest()` ; #344 est verte.
- Retour matériel à valider : « Senshin » est parfois transcrit comme « sunshine » et parfois accepté, mais l'ouverture de la conversation n'est pas encore confirmée sur le POCO. Le maintien de deux secondes sur pause reste à tester séparément.

### Correctif 1.8.0 — réveil et ouverture directe
- `MainActivity.kt` : chemin distinct `ACTION_WAKE_WORD` avec identifiant de requête ; les doubles livraisons du même identifiant sont ignorées ; le réveil Vosk est une commande START forcée, jamais un toggle qui arrêterait la conversation.
- `SenshinVoiceInteractionService.kt` : chaque réveil reçoit un identifiant unique ; la session Assistant est demandée ; un lancement direct de secours est tenté après 900 ms ; l'ouverture doit être accusée par MainActivity ; après 5 s sans accusé, le détecteur reçoit un échec et reprend la veille.
- `SenshinVoiceInteractionSessionService.kt` : transmet l'identifiant au lancement de MainActivity et distingue le réveil Vosk du déclenchement écouteurs.
- `WakeWordService.kt` : affiche l'ouverture confirmée ou l'échec ; reprend la veille quand aucun lancement n'est confirmé.
- Les alias Vosk de 1.7.9 sont conservés. La reconnaissance reste à tester sur le POCO ; une compilation ne valide pas la qualité du micro.

### Appel au 17 — limite confirmée
- Android utilise toujours le composeur d'urgence préinstallé, même si Senshinia est l'application Téléphone par défaut. Senshinia ne reçoit donc pas nécessairement les événements Telecom `Call.STATE_ACTIVE` du 17.
- Les appels ordinaires réellement gérés par Senshinia attendent `Call.STATE_ACTIVE` avant leur annonce. Ce mécanisme n'est pas garanti sur l'appel au 17.
- Aucun délai fixe de 10/15 s ne prouve qu'un opérateur a décroché ; Senshinia ne peut pas entendre le « bonjour » distant via le composeur préinstallé. Aucune annonce TTS automatique n'est envoyée sur le 17.
- En mode silencieux, l'appel au 17, les SMS/localisation des contacts et le SMS au 114 restent des opérations séparées.

### Livraison 1.8.0
- CI #344 : succès ; https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50966254841
- APK : 53 970 385 octets ; SHA-256 `84217ed87495d1ee5ebb67a9fa719ba003fbb951c6e81bd334b28fcfb562cc63`.
- Artefact ZIP : ID `17509096368`, 26 523 957 octets ; SHA-256 `b7024331d778793b555b39bbbad6cd21b9f708c5474c377910434cf1b3b5470a`.
- Release signée ignorée faute de secrets privés.
- Les tests du microphone, du démarrage sur le POCO/HyperOS et du bouton de deux secondes restent à faire physiquement.

### Essais impératifs sur POCO X7 Pro
1. Installer la preview 1.8.0 après CI réussie.
2. Tester « Senshin » au calme : la conversation doit apparaître et le micro de commande doit démarrer directement ; la notification doit signaler « conversation ouverte ».
3. Vérifier un seul réveil (pas deux demandes ni arrêt immédiat), puis parler à Senshin.
4. Si ça échoue, relever le texte exact de la notification : « Ouverture bloquée », « Conversation Senshin ouverte » ou « reconnu, ouverture… » ; cet état localise maintenant l'étape qui bloque.
5. Pour le casque, armer le test ponctuel uniquement vers un numéro personnel (jamais 15/17/18/112/114), vérifier qu'il est armé, puis faire un seul maintien de deux secondes et lire l'historique des signaux physiques.
6. Ne jamais tester le maintien sans test ponctuel personnel armé et vérifié : sans ce mode, le geste lance le véritable flux d'urgence.

Dernière mise à jour : 22 décembre 2026.
## Fichiers source centraux

- `HeadsetButtonService.kt` — session média Bluetooth, double-clic, réception des KeyEvent et mesure du maintien.
- `EmergencySupport.kt` — mode urgence, test ponctuel à usage unique, SMS/appels et diagnostic du dernier événement écouteurs.
- `EmergencyKeyAccessibilityService.kt` — maintien de Volume + du téléphone.
- `WakeWordService.kt` et `WakeWordModel.kt` — veille micro locale et détection « Senshin ».
- `MainActivity.kt` — commandes vocales, réglages et interfaces principales.

---
Dernière mise à jour de cette fiche : 22 décembre 2026.
