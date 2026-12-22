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
- Version de travail : **1.7.8**, `versionCode 46`, code livré au commit `c10e973b21ac726f0be8e3bbfbe61a19e6645caf` ; dernier HEAD de reprise `49cb1d591f9e8caf9f8c4f318089d2fce8ca168d` (documentation CI).
- Version précédente compilée et testée en CI : **1.7.7**, run #324, succès pour le commit de code `2d3eebd26d7f95c5e274d5e40e306997b907e0e7`. Les essais physiques sont distincts.
- Dernier retour matériel avant le correctif : le double-clic casque fonctionne ; le maintien de deux secondes pour le test d'urgence ne fonctionne pas. Le mot de réveil est souvent transcrit « une Chine » ou « une scène » et n'active pas l'assistant.

### Correctifs 1.7.8 introduits dans le code
- `HeadsetButtonService.kt` : prend désormais en compte les `ACTION_DOWN` répétés, conserve le `downTime` initial et regroupe le déclenchement dans une seule fonction anti-double déclenchement.
- `EmergencyKeyAccessibilityService.kt` : seconde voie de capture des touches média Bluetooth (HEADSETHOOK, MEDIA_PLAY_PAUSE, MEDIA_PAUSE, MEDIA_PLAY, MEDIA_NEXT), en parallèle du service média. Le filtre retourne toujours `false` pour laisser passer la commande au lecteur. Cette voie exige d'activer manuellement le service d'accessibilité Senshinia ; Android/HyperOS peut ne pas exposer toutes les touches.
- `EmergencySupport.kt` : les deux chemins de déclenchement sont synchronisés ; l'écran Urgences conserve maintenant les 12 derniers signaux horodatés, avec la source de réception.
- `WakeWordService.kt` : normalisation insensible aux accents ; alias exacts « une chine » et « une scene » ; durée de l'énoncé mesurée ; acceptation sans confiance limitée à ces deux erreurs et aux séquences courtes. Les autres variantes gardent un seuil de confiance.
- `app/build.gradle.kts` : version 1.7.8 / versionCode 46.
- README, statut, continuité, feuille de route et journal des modifications mis à jour. CI #337 réussie sur `c10e973b21ac726f0be8e3bbfbe61a19e6645caf`; geste casque et microphone restent à valider physiquement.

### Ce qui reste impérativement à vérifier
1. **CI 1.7.8 terminée avec succès :** run #337, APK produite, extraite et vérifiée (archive ZIP et manifeste). SHA-256 APK : `db334f9cf526d3875bcc33fe55281e379eda6831bf2250a5331108ac0b5ebf09`. Release signée ignorée faute de secrets privés.
2. Sur le POCO : activer Accessibilité > Applications installées > « Senshinia — bouton d'urgence » > « Utiliser le service ». Confirmer dans Paramètres > Urgences que le filtre est actif.
3. Vérifier vocalement que le test physique ponctuel est armé une seule fois vers un numéro personnel (jamais 15/17/18/112/114). Sans test armé, un maintien de deux secondes déclenche le vrai scénario d'urgence. Ne jamais essayer ce geste sans avoir vérifié l'armement.
4. Faire un seul maintien de deux secondes puis actualiser l'historique. Chercher `AccessibilityService KeyEvent ... DOWN/UP`, la durée, puis `maintien Bluetooth détecté`. Si seul un callback `onPause()` apparaît et aucun KeyEvent ne remonte, le firmware/casque masque l'événement brut et le logiciel tiers ne peut pas mesurer la durée par ce chemin.
5. Pour le réveil, tester « Senshin » seul, dans le calme puis dans le bruit, et rapporter la notification « Entendu : … » ainsi que le délai réel d'activation. Ne pas le déclarer fiable sur la seule compilation.

### Sécurité du test physique
- Le maintien du bouton pause n'est pas un geste anodin : sans test ponctuel armé, le scénario réel peut contacter le 17 et les contacts configurés.
- Le test ponctuel doit être armé vers un numéro personnel uniquement, et son état doit être vérifié avant le maintien. Ne jamais tester avec un numéro d'urgence.
- Ne pas tester « active le mode urgence » : cette commande déclenche réellement le flux d'urgence.

Dernière mise à jour : 22 décembre 2026.
## Fichiers source centraux

- `HeadsetButtonService.kt` — session média Bluetooth, double-clic, réception des KeyEvent et mesure du maintien.
- `EmergencySupport.kt` — mode urgence, test ponctuel à usage unique, SMS/appels et diagnostic du dernier événement écouteurs.
- `EmergencyKeyAccessibilityService.kt` — maintien de Volume + du téléphone.
- `WakeWordService.kt` et `WakeWordModel.kt` — veille micro locale et détection « Senshin ».
- `MainActivity.kt` — commandes vocales, réglages et interfaces principales.

---
Dernière mise à jour de cette fiche : 22 décembre 2026.
