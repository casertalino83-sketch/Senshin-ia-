# SenshinIA — configuration Spotify Developer (1.10.19)

Le code Spotify est intégré dans la préversion. Pour autoriser la bibliothèque personnelle et App Remote, une configuration développeur est nécessaire une seule fois.

## 1. Créer l'application Spotify

1. Ouvrir https://developer.spotify.com/dashboard.
2. Créer une application et copier son **Client ID** (ne jamais copier de Client Secret dans SenshinIA ou GitHub).
3. Dans les paramètres de l'application Spotify, ajouter exactement ce Redirect URI :

`senshinia://spotify/callback`

## 2. Déclarer la préversion Android

- Package Android : `fr.senshin.ia.preview`
- SHA-1 du certificat : `9B:DD:9F:E5:4C:97:F8:5D:9C:E6:76:9D:B3:1D:38:14:2A:42:AA:4E`
- SHA-256 du certificat : `DF:05:2C:43:B4:1E:4E:30:C0:03:1B:58:16:68:75:FE:12:97:BA:E9:D9:7B:FB:0C:EC:2D:64:E8:E2:C8:51:78`

Les empreintes correspondent au keystore preview stable `ci/senshin-preview-debug.keystore` utilisé par le build GitHub Actions #556. Si une nouvelle clé de preview est créée, les empreintes devront être recalculées et réenregistrées.

## 3. Connecter le compte dans Senshinia

1. Installer l'APK preview 1.10.19.
2. Ouvrir Senshinia > Paramètres > Spotify.
3. Coller le Client ID puis enregistrer.
4. Appuyer sur « Connecter Spotify pour la première fois ».
5. Autoriser l'accès à la bibliothèque privée dans la page Spotify.
6. Revenir dans Senshinia et appuyer sur « Synchroniser mes playlists ».

Senshinia récupère alors les vrais noms, URI et propriétaires des playlists via `GET /v1/me/playlists`. Les neuf liens fournis par l'utilisateur peuvent enfin être associés aux titres réellement renvoyés par Spotify.

## 4. Commandes prévues

- « Cherche une playlist Calme jack hanma » : recherche dans la bibliothèque personnelle et annonce les correspondances.
- « Lance ma playlist Calme jack hanma » : rapproche le nom, puis démarre la meilleure correspondance si elle est suffisamment certaine.
- « Mets de la musique calme », « musique pour la voiture », « musique pour le sport », « musique DBZ » : raccourcis vers les playlists personnelles correspondantes.

Aucun mot de passe, Client Secret ni jeton OAuth ne doit être ajouté au dépôt. Les jetons et le cache sont stockés localement, chiffrés par Android Keystore.
