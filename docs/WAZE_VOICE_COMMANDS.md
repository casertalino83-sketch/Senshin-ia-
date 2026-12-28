# SenshinIA — commandes de navigation Waze

Version initiale : 1.10.19 — 28 décembre 2026.

## Règle de routage
- Waze est l'application GPS par défaut.
- Google Maps est lancé seulement lorsque l'utilisateur prononce explicitement « Google Maps ».
- « Ouvre le GPS » et « lance le GPS » ouvrent Waze sans destination.
- Les commandes avec destination utilisent les liens profonds Waze officiels.

## Formulations prévues
- « Mets le GPS pour aller à [destination] »
- « Lance le GPS vers [destination] »
- « GPS pour [destination] »
- « Lance l'itinéraire vers [destination] »
- « Mets l'itinéraire à [destination] »
- « Navigue vers [destination] »
- « Emmène-moi à / chez [destination] »
- « Conduis-moi à / chez [destination] »
- « Va à / au / aux / chez [destination] »
- « Ouvre Waze vers [destination] »
- « Ouvre Google Maps vers [destination] » (seule exception au défaut Waze).

## Destinations/favoris
- « maison », « ma maison », « chez moi », « domicile » sont envoyés au favori Waze `home`.
- « travail », « au travail », « mon travail », « bureau » sont envoyés au favori Waze `work`.
- « Avenue 83 », « le centre commercial Avenue 83 » sont normalisés vers « Avenue 83, La Valette-du-Var, France ».
- Toute autre destination est transmise comme recherche Waze, encodée par l'application.

## Limites et validation
- Les favoris Maison/Travail doivent être enregistrés dans l'application Waze elle-même.
- Un lieu dont le nom est ambigu peut conduire Waze à afficher plusieurs résultats ; l'utilisateur doit vérifier le bon lieu avant de démarrer la conduite.
- Aucun test de navigation en conditions réelles n'est revendiqué au moment de ce document. Tester les formulations simples, Avenue 83, Maison, Travail, et une demande Google Maps explicite.
- La reconnaissance vocale est gelée ; les améliorations futures doivent se limiter au parseur et au routage des destinations tant que l'utilisateur n'a pas demandé de changer l'ASR.

