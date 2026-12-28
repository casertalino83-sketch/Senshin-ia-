## Intégration 1.10.19 — statut du code

- Client Spotify Premium confirmé.
- Code natif : OAuth Authorization Code + PKCE pour synchroniser la bibliothèque personnelle via `GET /v1/me/playlists`, scopes playlist-read-private et playlist-read-collaborative.
- Jetons et cache chiffrés avec Android Keystore AES-GCM ; renouvellement automatique de l'access token et synchronisation manuelle sont disponibles.
- App Remote SDK officiel 0.8.0 : lecture directe de la playlist choisie par son URI.
- Recherche personnelle et lancement séparés ; correspondance phonétique pour les formes « Jack and Ma/Me ».
- Aucune association ID/titre inventée : les titres exacts seront récupérés après l'autorisation OAuth.
- Pour activer : Client ID Spotify dans Paramètres > Spotify, Redirect URI `senshinia://spotify/callback`, package `fr.senshin.ia.preview` et fingerprint de préversion affiché par la CI.
- À tester après build : login/PKCE, synchronisation des neuf URI, « cherche ma playlist », « lance ma playlist Calme jack hanma », lecture directe App Remote et renouvellement du jeton.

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
