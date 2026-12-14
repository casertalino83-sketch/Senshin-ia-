# Senshin IA — application Android native

## État du projet

Le projet Android est développé sur la branche \`android-native\`. La branche \`main\` et l'ancienne version web/PWA sont laissées intactes.

- Identifiant Android prévu : \`fr.senshin.ia\`
- Langue : français
- Stockage des notes : local sur l'appareil
- Aucun compte Senshin requis
- Aucune API IA payante intégrée
- Aucun abonnement ou paiement automatique prévu

## Fonctions actuellement présentes dans le prototype Android

- Rappels de ronde configurables, avec intervalle libre en minutes.
- Réglage du délai d'avertissement avant la ronde.
- Restauration des rappels après redémarrage du téléphone.
- Notes personnelles horodatées, écrites ou dictées.
- Lecture vocale des dernières notes et suppression d'une note.

Les rappels dépendent des autorisations Android et des restrictions de batterie du fabricant. L'application doit être testée sur le téléphone réel avant de s'y fier pendant un service.

La dictée de note utilise le service de reconnaissance vocale Android. Elle n'est pas encore un mot-clé d'écoute permanente. L'écoute « Senshin » en arrière-plan reste à concevoir et tester avec un service microphone visible et les restrictions Android récentes.

Les notes personnelles ne constituent pas une main courante officielle et ne remplacent pas le PDA ni les procédures du site.

## Compilation de test

Le workflow GitHub Actions \`.github/workflows/android.yml\` compile un APK de débogage lors d'un push sur \`android-native\` et le publie comme artefact temporaire. Cet APK sert aux essais ; il ne s'agit pas encore de la version de diffusion signée.

## Signature et propriété

La clé de signature définitive n'est pas encore créée. Elle sera créée une seule fois avant la première version de diffusion signée.

Le propriétaire doit conserver une copie du fichier de keystore, son alias et ses mots de passe dans un endroit sûr. La même clé devra être utilisée pour toutes les mises à jour futures. Ne jamais déposer le fichier de keystore ni ses mots de passe en clair dans ce dépôt public.

Ne pas changer l'identifiant \`fr.senshin.ia\` après la première installation distribuée.


## Intégration assistant Android (en cours)

- Service Android `VoiceInteractionService` déclaré pour permettre à l'utilisateur de choisir Senshin IA comme assistant numérique par défaut lorsque l'appareil le permet.
- Session d'assistant qui ouvre Senshin en mode commande vocale.
- Bouton de demande de rôle assistant dans l'application.
- Cette intégration doit encore passer la compilation et être validée sur un appareil réel ; elle ne garantit pas encore le déclenchement par un bouton Bluetooth ni le mot de réveil permanent.


## Build signé et clé propriétaire

Le workflow produit toujours un APK de débogage. Dès que les quatre secrets de signature sont configurés dans GitHub Actions, il produit également un APK de diffusion signé avec la même clé.

Secrets à créer une seule fois dans **Settings → Secrets and variables → Actions → New repository secret** :
- `SENSHIN_KEYSTORE_BASE64` : contenu du fichier Base64 privé fourni séparément.
- `SENSHIN_KEYSTORE_PASSWORD` : mot de passe du keystore.
- `SENSHIN_KEY_ALIAS` : `senshin-release`.
- `SENSHIN_KEY_PASSWORD` : mot de passe de la clé.

Le fichier `.p12` original doit rester sauvegardé par le propriétaire dans un emplacement sûr. Ne jamais le committer, ni publier son contenu Base64, ni inscrire les mots de passe dans le code ou les journaux. Le workflow ne téléverse jamais le keystore ; seul l'APK signé est publié comme artefact.
