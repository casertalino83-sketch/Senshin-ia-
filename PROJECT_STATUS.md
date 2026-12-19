# Senshinia — point de reprise du projet

Dernière mise à jour : 19 décembre 2026

## Source de vérité

- Dépôt : https://github.com/casertalino83-sketch/Senshin-ia-
- Branche Android native : `android-native`
- Ne pas effectuer les changements Android sur `main` (branche PWA/web).
- Fichiers principaux :
  - `app/src/main/java/fr/senshin/ia/MainActivity.kt`
  - `app/src/main/java/fr/senshin/ia/PhoneCallSupport.kt`
  - `app/src/main/AndroidManifest.xml`
  - `app/build.gradle.kts`
  - `README.md`

## Version courante

- Version : **1.1.8**
- `versionCode = 19`
- Package de test : `fr.senshin.ia.preview`
- Branche active : `android-native`

## Fonctions livrées en 1.1.8

### Confirmation vocale et appels
- Une réponse « oui » seule suffit à confirmer un appel demandé par Senshin. La confirmation ne dépend plus du score de confiance SpeechRecognizer.
- « Ouais » et « oui je confirme » sont aussi acceptés.
- « Non », « non annule », « annule », « stop » annulent l'appel.
- Après confirmation, l'application demande `CALL_PHONE` si nécessaire et utilise `TelecomManager.placeCall`.
- Une interface `SenshinDialerActivity` gère les intents Android `ACTION_DIAL` et fournit un pavé numérique.
- Les paramètres permettent de demander le rôle Android `ROLE_DIALER` afin que Senshinia devienne l'application Téléphone par défaut.

### Écran d'appel
- Interface dédiée sombre, entrante et en communication.
- Nom du correspondant prioritaire, résolu depuis `ContactsContract.PhoneLookup` lorsque le droit Contacts est disponible.
- Numéro affiché en secondaire.
- État et durée de l'appel.
- Répondre, refuser, raccrocher, couper/rétablir le micro, haut-parleur, mise en attente et pavé DTMF repliable.

## Vérification de build

- GitHub Actions : https://github.com/casertalino83-sketch/Senshin-ia-/actions/runs/50467561400
- Exécution du build preview : étape `Build preview APK` réussie ; upload de l'artefact réussi.
- Artefact : `senshin-ia-preview-debug-apk`
- APK récupéré et validé comme Android APK : `app-debug.apk`
- SHA-256 : `19deb1dff6b6d2a7091465eca405af54ae43953002bbe6527abfcfe2ef931de6`

## Points à tester sur le POCO / HyperOS

1. Dire « appelle [nom du contact] », attendre la question, puis répondre uniquement « oui ».
2. Vérifier que l'appel part sans devoir répéter « je confirme ».
3. Dans Paramètres > Téléphone Senshinia, demander le rôle Téléphone par défaut et accepter la boîte de dialogue Android.
4. Tester un appel sortant et un appel entrant réels.
5. Vérifier le nom du contact (accès Contacts requis), le numéro secondaire, le haut-parleur, le micro, la mise en attente, le clavier et le raccrochage.
6. Tester le comportement audio avec l'écran verrouillé et avec un casque Bluetooth.

## Limites connues

- Le résultat de compilation ne valide pas le réseau opérateur, les permissions ou le comportement précis de POCO/HyperOS : les essais réels restent nécessaires.
- Les noms ne peuvent être résolus que si le contact est enregistré et que l'accès Android aux Contacts est accordé.
- Android utilise toujours son composeur préinstallé pour les appels d'urgence, même lorsqu'une application tierce est l'application Téléphone par défaut.
- Senshin ne dispose pas encore d'un moteur IA connecté pour répondre librement à n'importe quelle question. Les commandes de service existantes restent locales. Une IA conversationnelle complète nécessite un backend sécurisé et une clé côté serveur ; aucune clé secrète ne doit être intégrée dans l'APK.

## Consignes de reprise pour les prochains changements

1. Lire ce fichier avant d'intervenir.
2. Relire le dernier commit de `android-native` et les sources touchées.
3. Ne pas écraser les fonctions déjà présentes.
4. Mettre à jour la version Android et ce journal pour chaque livraison significative.
5. Lancer `assembleDebug` via GitHub Actions, vérifier le résultat et l'APK, puis donner le lien de téléchargement.
