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
- Branche de travail : `android-native`.
- Version de code connue : **1.7.7**, `versionCode 45`.
- Dernière CI connue pour le code 1.7.7 : run **#324**, succès pour le commit de code `2d3eebd26d7f95c5e274d5e40e306997b907e0e7`. Le commit documentaire qui précédait cette mise à jour était `b9d30033f93278b881ddecc377f307794bf02ec3`.
- L'APK preview 1.7.7 a été construite et contrôlée ; la signature de production n'est pas configurée. Les tests matériels restent distincts de la CI.
- **Écouteurs — retour utilisateur le plus récent :** le double-clic fonctionne ; le maintien de deux secondes pour le test d'urgence ne fonctionne toujours pas. Le code actuel sait déclencher le maintien uniquement si Android transmet des événements bruts `KeyEvent ACTION_DOWN/ACTION_UP) avec une durée exploitable. Les callbacks `onPlay()`, `onPause()` et `onSkipToNext()` seuls ne donnent pas la durée du maintien.
- **Prochaine action écouteurs :** demander à l'utilisateur de lire le dernier événement Bluetooth dans Paramètres > Urgences après un seul essai correctement armé. Relever le texte exact : `KeyEvent ... DOWN/UP` et durée, ou callback sans durée. Ne pas modifier le seuil à l'aveugle.
- **Mot de réveil « Senshin » :** retour utilisateur négatif ; chantier à reprendre séparément avec diagnostic des transcriptions Vosk, seuils et conditions d'écoute. Ne pas prétendre qu'il est fiable.
- **Sécurité des essais :** avant tout maintien destiné au mode test, armer le test ponctuel avec un numéro personnel puis vérifier vocalement que le test est actif. Si le test n'est pas armé, le maintien est un déclenchement d'urgence réel vers le 17 et les messages prévus. Ne jamais tester avec le 17 ou le 114.

## Fichiers source centraux

- `HeadsetButtonService.kt` — session média Bluetooth, double-clic, réception des KeyEvent et mesure du maintien.
- `EmergencySupport.kt` — mode urgence, test ponctuel à usage unique, SMS/appels et diagnostic du dernier événement écouteurs.
- `EmergencyKeyAccessibilityService.kt` — maintien de Volume + du téléphone.
- `WakeWordService.kt` et `WakeWordModel.kt` — veille micro locale et détection « Senshin ».
- `MainActivity.kt` — commandes vocales, réglages et interfaces principales.

---
Dernière mise à jour de cette fiche : 22 décembre 2026.
