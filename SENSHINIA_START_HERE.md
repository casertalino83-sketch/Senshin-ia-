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
- Version de travail : **1.7.9**, `versionCode 47`, code au commit `195778e01a2639d125a8d6116d2c338555025385`. Documentation et dernier HEAD à relire avant la prochaine modification.
- Version précédente : **1.7.8**, workflow #337 réussi.
- Retour matériel : le mot « Senshin » a été transcrit par Vosk comme « sunshine », « la sunshine », « scène chine » et « une Chine » ; aucun réveil après de nombreux essais. Le maintien de deux secondes sur pause reste non fonctionnel.

### Correctifs 1.7.9
- `WakeWordService.kt` : ajout exact des transcriptions Vosk constatées ; variantes acceptées sur une fenêtre audio courte et isolée même si le score Vosk est bas/absent. Affichage de la durée audio dans la notification pour les diagnostics. Faux réveils à surveiller.
- `HeadsetButtonService.kt` : `KEYCODE_VOICE_ASSIST` participe désormais au maintien de deux secondes ; l'appui court reste l'ouverture de Senshin après libération.
- `EmergencyKeyAccessibilityService.kt` : tentative de capture de `KEYCODE_VOICE_ASSIST` en plus des autres touches média.
- `SenshinVoiceInteractionService.kt` : le callback Android `onLaunchVoiceAssistFromKeyguard()` est traité comme le raccourci système du maintien long depuis l'écran verrouillé. Cette voie dépend du routage Android/HyperOS et doit être testée matériellement.
- `EmergencySupport.kt` : aucune minuterie fixe de 10/15 secondes ni annonce TTS automatique sur l'appel au 17 ; la notification explique la limite Android.

### Appel au 17 : comportement réel
- Android utilise toujours le composeur d'urgence préinstallé, même si Senshinia est l'application Téléphone par défaut. Senshinia ne reçoit donc pas nécessairement les événements Telecom `Call.STATE_ACTIVE` du 17.
- Les appels ordinaires réellement gérés par Senshinia attendent `Call.STATE_ACTIVE` avant leur annonce. Ne pas présenter cette capacité comme active sur le 17.
- Aucun délai fixe ne garantit qu'un opérateur a décroché ; ne pas lancer de message après 10/15 secondes. Senshinia ne peut pas entendre le « bonjour » distant à travers le composeur d'urgence préinstallé.
- En mode silencieux, l'appel au 17 et les SMS/localisation vers les contacts sont tentés séparément, ainsi que le SMS au 114. En cas d'appel vocal, parler directement à l'opérateur dès qu'il répond.

### Livraison 1.7.9
- CI #341 terminée avec succès : https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50963978668
- APK : 53 970 385 octets ; SHA-256 `0fb3f283bcb48a9283404fb52d103380333da65eddd56e7a3d25fb5e6c4493c4`.
- Artefact ZIP : ID `17506429629`, SHA-256 `d1df4ebdfb621d3b9170336112cef6ea30f84457456064be228fe87f5f39bb40`, taille 26 524 460 octets.
- Release signée ignorée faute de secrets privés.

### Essais impératifs sur POCO X7 Pro
1. Installer la preview 1.7.9 après compilation réussie.
2. Pour le casque, armer le test ponctuel uniquement vers un numéro personnel (jamais 15/17/18/112/114) et vérifier vocalement qu'il est armé.
3. Écran allumé puis verrouillé : effectuer un seul maintien de deux secondes sur le bouton pause. Lire ensuite Paramètres > Urgences > Historique des signaux physiques.
4. Repérer si l'historique affiche `KEYCODE_MEDIA_PLAY_PAUSE`, `KEYCODE_VOICE_ASSIST` ou l'événement `VoiceInteractionService ... écran verrouillé`. Si aucun événement brut ou callback système ne remonte, le firmware ne transmet pas le maintien.
5. Pour le réveil, prononcer « Senshin » seul au calme puis dans un environnement normal ; vérifier que la notification ne reste plus en veille avec « sunshine » ou « scène chine ». Noter tout faux réveil.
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
