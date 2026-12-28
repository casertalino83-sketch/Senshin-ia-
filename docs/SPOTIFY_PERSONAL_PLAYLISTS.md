## SenshinIA 1.10.19 — compilation validée Spotify Premium + Waze (28 décembre 2026)

- **Version compilée :** `1.10.19` / `versionCode 87`, branche `android-native`.
- **Commit HEAD compilé :** `85d53ff9f5db17335164bd003be0fb6da6fbf102`.
- **CI GitHub Actions #556 :** run `52231330176`, conclusion `success`. Téléchargement du SDK Spotify App Remote, génération de l'APK et téléversement de l'artefact réussis.
- **Artefact :** `senshin-ia-preview-debug-apk`, ID `18024770800`, ZIP 26 822 393 octets ; SHA-256 ZIP `83d5ccf7c876c883049481aae28a84dbaf3391856e80212b7c96906bedf0ba81`.
- **APK extraite :** 54 266 498 octets ; SHA-256 APK `8f0058d376ec2b6f7f19caef3ce6d81d08203e6f7bfa6432f5e231064b6e471b`. `unzip -t` réussi ; fichier reconnu comme paquet Android ; classes DEX et manifeste présents.
- **Signature preview/debug :** package `fr.senshin.ia.preview`, keystore stable `ci/senshin-preview-debug.keystore`. SHA-1 `9B:DD:9F:E5:4C:97:F8:5D:9C:E6:76:9D:B3:1D:38:14:2A:42:AA:4E`. SHA-256 `DF:05:2C:43:B4:1E:4E:30:C0:03:1B:58:16:68:75:FE:12:97:BA:E9:D9:7B:FB:0C:EC:2D:64:E8:E2:C8:51:78`.
- **Release signée :** ignorée car les secrets de signature de production ne sont pas configurés. L'APK fournie est la préversion debug stable, installable et mise à jour des autres builds preview.
- **Spotify :** intégration compilée, mais pas encore reliée au compte personnel. L'utilisateur doit créer une application Spotify Developer, déclarer Redirect URI `senshinia://spotify/callback`, package `fr.senshin.ia.preview`, SHA-1/SHA-256 ci-dessus, puis saisir le Client ID dans Paramètres > Spotify de Senshinia et appuyer sur « Connecter Spotify pour la première fois ». Le compte Premium est confirmé. Les neuf playlists seront nommées/mappées à partir de la synchronisation authentifiée, pas supposées.
- **Waze :** Waze par défaut sauf Google Maps explicitement nommé ; phrases GPS/itinéraire/navigue/emmène/conduis/va vers, favoris Maison/Travail et alias Avenue 83 intégrés.
- **Reconnaissance vocale :** non touchée. Aucun TTS « Je t'écoute », aucun bip généré et aucun son d'alerte de ronde modifié.
- **Validation téléphone restante :** installer sur POCO X7 Pro, configurer Spotify, synchroniser puis tester « cherche une playlist Calme jack hanma », « lance ma playlist Calme jack hanma », Maison/Travail, Avenue 83 et Google Maps explicitement. Aucun test matériel n'est revendiqué à ce stade.
- **Fichier de reprise canonique :** `SENSHINIA_START_HERE.md`. Pour reprendre dans un nouveau chat, demander : « Reprends SenshinIA depuis SENSHINIA_START_HERE.md, branche android-native. Lis la section 1.10.19 et vérifie le dernier build. Ne modifie jamais main et ne touche pas à la reconnaissance vocale. »

---


# SenshinIA — catalogue Spotify personnel

Dernière mise à jour : 28 décembre 2026  
Compte : Spotify Premium (confirmé par l'utilisateur).  
Objectif : Senshin doit chercher dans la bibliothèque personnelle, reconnaître les noms prononcés approximativement et lancer directement la playlist demandée — pas seulement ouvrir une page de résultats.

## Noms de playlists visibles dans les captures

- Déprime
- Calme jack hanma (variantes phonétiques à prévoir : « Calme Jack Hanma », « calme Jack and Ma », « calme Jack Hanma »)
- Mission
- Voiture
- Chant chrétien
- Classique Hannibal
- Sport 2026
- Musiques du moment
- DBZ (page de playlist montrée dans une capture)

Les captures montrent aussi « Prier avec Jésus : 50 Prières Chrétiennes » comme playlist, mais une entrée de livre audio homonyme est également visible. Ne pas les confondre sans vérification.

## Neuf URI Spotify fournies par l'utilisateur

Les titres exacts de chaque URI doivent être confirmés en interrogeant la bibliothèque Spotify autorisée ou en faisant correspondre les captures. Ne pas associer les IDs aux noms ci-dessus en se basant uniquement sur l'ordre des messages.

1. `spotify:playlist:3Dhqc9m7ok8t6dTWxNcpL3` — https://open.spotify.com/playlist/3Dhqc9m7ok8t6dTWxNcpL3 — titre à confirmer
2. `spotify:playlist:3MOZ2y5kGk5q6YiDnFRDVk` — https://open.spotify.com/playlist/3MOZ2y5kGk5q6YiDnFRDVk — titre à confirmer
3. `spotify:playlist:11fWJuFmWg4RwTyT3tKEXA` — https://open.spotify.com/playlist/11fWJuFmWg4RwTyT3tKEXA — titre à confirmer
4. `spotify:playlist:3PAbEhptda1YGGmLN6VDOx` — https://open.spotify.com/playlist/3PAbEhptda1YGGmLN6VDOx — titre à confirmer
5. `spotify:playlist:1k261RfMGBUgPcgxyxWSmU` — https://open.spotify.com/playlist/1k261RfMGBUgPcgxyxWSmU — titre à confirmer
6. `spotify:playlist:2vIVnyuVHMe69ZMXs5C3jG` — https://open.spotify.com/playlist/2vIVnyuVHMe69ZMXs5C3jG — titre à confirmer
7. `spotify:playlist:6WIujbLEhuyk8DVHQZPirG` — https://open.spotify.com/playlist/6WIujbLEhuyk8DVHQZPirG — titre à confirmer
8. `spotify:playlist:31RcodOq8Ut3lYYUfThMnc` — https://open.spotify.com/playlist/31RcodOq8Ut3lYYUfThMnc — titre à confirmer
9. `spotify:playlist:3SsZuZ48f0jkLGBcppbBtO` — https://open.spotify.com/playlist/3SsZuZ48f0jkLGBcppbBtO — titre à confirmer

## Comportement attendu

- « Lance ma playlist [nom] » : chercher dans la bibliothèque personnelle, utiliser le rapprochement phonétique et démarrer directement la lecture de la meilleure correspondance.
- « Cherche une playlist [nom] » : recherche dans la bibliothèque personnelle, présenter les correspondances et ne pas lancer sans choix si plusieurs résultats sont proches.
- « Mets ma playlist préférée » : lancer la playlist favorite définie explicitement par l'utilisateur (pas encore choisie).
- « Mets de la musique calme / pour la voiture / pour le sport » : sélectionner une playlist personnelle selon un mapping d'intentions à valider.
- En cas d'ambiguïté, demander une précision plutôt que lancer une mauvaise playlist.
- Ne pas confondre les playlists personnelles avec les résultats Spotify généraux.
- Compte Premium : privilégier Spotify App Remote / API officielle avec authentification OAuth et lecture directe. Ne jamais stocker de jeton ou de mot de passe Spotify dans le dépôt.

## État du chantier

- Intégration native initiale ajoutée en 1.10.19 sur `android-native` : App Remote, bibliothèque personnelle PKCE, cache protégé, rafraîchissement du jeton, rapprochement phonétique et commandes distinctes chercher/lancer.
- Aucune synchronisation réelle du compte utilisateur n'est possible avant saisie du Client ID et autorisation OAuth dans l'APK.
- La reconnaissance vocale reste gelée : ne pas la modifier.
- Prochaine étape : vérifier la compilation et effectuer le premier login OAuth sur le POCO, puis associer les identifiants aux titres exacts renvoyés par Spotify.
- Ne jamais modifier `main`.
