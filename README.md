# Senshin IA — application Android native

## État du projet

Le projet Android est développé sur la branche `android-native`. La branche `main` et l'ancienne version web/PWA sont laissées intactes.

- Identifiant Android de diffusion : `fr.senshin.ia`
- Identifiant Android de test : `fr.senshin.ia.preview`
- Langue : français
- Stockage des notes : local sur l'appareil
- Aucun compte Senshin requis
- Aucune API IA payante intégrée
- Aucun abonnement ou paiement automatique prévu

## Fonctions présentes dans le prototype Android

- Accueil avec conversation, saisie de texte et bouton micro à un appui.
- Onglets séparés Accueil, Rondes, Notes et Outils.
- Rappels de ronde configurables, avec intervalle libre en minutes.
- Réglage du délai d'avertissement avant la ronde.
- Restauration des rappels après redémarrage du téléphone.
- Notes personnelles horodatées, écrites ou dictées.
- Lecture vocale des dernières notes et suppression d'une note.

Les rappels dépendent des autorisations Android et des restrictions de batterie du fabricant. L'application doit être testée sur le téléphone réel avant de s'y fier pendant un service.

La dictée de note utilise le service de reconnaissance vocale Android. Elle n'est pas encore un mot-clé d'écoute permanente. L'écoute « Senshin » en arrière-plan reste à concevoir et tester avec un service microphone visible et les restrictions Android récentes.

Les notes personnelles ne constituent pas une main courante officielle et ne remplacent pas le PDA ni les procédures du site.

## APK de test et mises à jour

Le workflow GitHub Actions produit une APK de test `fr.senshin.ia.preview`, affichée sous le nom **Senshin IA — Test**. Elle s'installe à côté d'une ancienne version `fr.senshin.ia`, sans la désinstaller ni effacer ses données.

La variante de test utilise une clé de signature dédiée et persistante dans `ci/senshin-preview-debug.keystore`. Cette clé est publique et réservée aux builds de test ; elle ne doit jamais signer une version de diffusion. Toutes les nouvelles APK de test conservent ainsi la même identité Android et peuvent se mettre à jour entre elles.

Les premières APK de test `fr.senshin.ia` étaient signées avec des clés temporaires différentes par les runners CI. Android ne peut pas les mettre à jour directement avec une autre signature. Garder l'ancienne application installée et utiliser **Senshin IA — Test** évite toute perte de ses données locales.

## Signature et diffusion

La version de diffusion conserve l'identifiant `fr.senshin.ia` et utilise uniquement la clé privée PKCS#12 de production. Le propriétaire doit conserver une copie du fichier de keystore et son mot de passe dans des emplacements sûrs. Ne jamais déposer la clé de production, son contenu Base64, ni ses mots de passe dans ce dépôt.

Le workflow produit un APK signé de diffusion lorsque les secrets `SENSHIN_KEYSTORE_BASE64` et `SENSHIN_KEYSTORE_PASSWORD` sont configurés dans GitHub Actions. L'alias fixe est `senshin-release`.

Ne pas changer l'identifiant `fr.senshin.ia` ni remplacer la clé de production après la première installation distribuée.

<!-- CI preview package uses a persistent test signing identity. -->

<!-- Rebuild after assistant and lockscreen entry-point changes. -->
<!-- Lock-screen assistant preview build requested. -->

<!-- Rebuild preview for local service notes, voice commands and lock-screen assistant improvements. -->

<!-- Rebuild preview for explicit contact calls via Android permission. -->

<!-- Rebuild after Compose compile fix. -->

<!-- Rebuild after command-prefix routing fix. -->

<!-- Rebuild after call-flow UI wording update. -->

<!-- Rebuild after MaterialTheme scope correction. -->

<!-- Rebuild after restoring rounds helper functions. -->
