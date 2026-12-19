# Senshinia — état du projet

Dernière mise à jour : 19 décembre 2026

## Source de vérité
- Dépôt : https://github.com/casertalino83-sketch/Senshin-ia-
- Branche Android native : `android-native`
- Ne pas modifier `main` pour les fonctions Android.
- Toujours repartir du dernier commit de `android-native`.
- Après chaque changement : lancer le workflow Android, lire les journaux, corriger tout échec, vérifier l'APK et actualiser ce fichier ainsi que le README.

## Version visée par ce changement
- Version : **1.1.9**
- `versionCode` : **20**
- Variante de test : `fr.senshin.ia.preview`
- CI : workflow `.github/workflows/android.yml`, déclenché sur chaque push à `android-native`.

## Téléphone
- `SenshinDialerActivity` est le composeur natif Android et accepte ACTION_DIAL avec ou sans numéro initial.
- `SenshinInCallService` et `SenshinCallActivity` gèrent l'interface d'appel entrant/en cours : répondre, refuser, raccrocher, muet, haut-parleur, pause, durée et DTMF.
- Le nom du correspondant est résolu via ContactsContract PhoneLookup ; le numéro s'affiche dessous.
- Le composeur donne accès à la recherche et la sélection de contacts par nom et numéro.
- L'utilisateur doit accorder le rôle Android ROLE_DIALER pour que Senshinia remplace l'écran Téléphone système.
- Les appels vocaux exigent une confirmation : un « oui » isolé valide, « non » annule. Le code examine les alternatives du SpeechRecognizer et utilise des callbacks actualisés.
- CALL_PHONE est nécessaire pour passer un appel depuis l'application ; READ_CONTACTS pour trouver les noms.

## Assistant vocal et limites
- Les commandes locales existantes couvrent les notes de service, la lecture/recherche de notes, les rondes, l'heure, la date, les contacts, les appels et quelques commandes d'application.
- Il n'y a pas de moteur d'IA conversationnelle distant configuré. Ne jamais prétendre qu'il répond à toutes les questions : cela exige un backend sécurisé, une API et une clé gardée côté serveur, jamais intégrée à l'APK.
- Le mot de réveil local reste distinct du bouton de parole et du raccourci assistant Android. Tester sur POCO/HyperOS.

## Vérifications après compilation
1. Le workflow `Build Senshin IA Android` doit terminer en succès et produire `senshin-ia-preview-debug-apk`.
2. Sur le POCO, définir Senshinia comme application Téléphone par défaut depuis le composeur.
3. Autoriser Contacts, puis appeler un contact enregistré par nom et vérifier le nom sur le composeur et l'écran d'appel.
4. Tester « appelle [contact] », attendre la confirmation et répondre uniquement « oui ».
5. Tester également « non », appels entrants, répondre/refuser/raccrocher, haut-parleur, muet, pause et DTMF.
6. Si un comportement échoue, noter le modèle, la version Android/HyperOS et le message observé.

## Continuité
- Ne pas repartir d'un zip PWA ou de la branche `main`.
- Ne jamais annoncer une compilation réussie sans vérifier le dernier workflow.
- Ne pas annoncer Senshinia comme téléphone par défaut avant validation du rôle Android et du test matériel.
- À chaque commit, actualiser la version, le commit et les résultats CI dans ce fichier.
