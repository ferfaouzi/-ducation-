# Sécurité et vie privée

- Aucun compte, aucune publicité, aucun traceur, aucun serveur, aucune clé d'API.
- Un prénom ou un surnom suffit. Il est facultatif et reste sur l'appareil.
- Voix : analysée en mémoire puis effacée. Conservation désactivée par défaut ; si le parent l'active, fichiers privés à l'application, effacés après 1, 7 ou 30 jours, supprimables à tout moment, jamais inclus dans la sauvegarde.
- Photo du cahier : prise avec l'appareil photo du système, analysée sur l'appareil, puis effacée. L'application ne la met ni dans la sauvegarde ni dans la galerie. Aucune permission caméra.
- Micro ouvert seulement après un appui (ou à la demande de la TV appairée, écran ouvert), avec un indicateur visible.
- Service vocal du système : désactivé, expliqué, puis accepté ou refusé par le parent.
- Code parental : 4 à 8 chiffres, PBKDF2 avec sel, attente croissante après 5 erreurs. Code oublié : nouveau code possible 24 h après la demande.
- Sauvegarde Android dans le cloud désactivée. La sauvegarde manuelle est un fichier **non chiffré** que le parent range lui-même.
- Liaison TV-téléphone chiffrée : voir [COMPANION_MODE](COMPANION_MODE.md).
- Packs importés : taille limitée, schéma vérifié, aucun code exécuté, publication après relecture.

## Autorisations

`RECORD_AUDIO` (demandée au premier usage), `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `CHANGE_WIFI_MULTICAST_STATE` (liaison locale).

## À savoir

Le code parental protège contre la curiosité d'un enfant, pas contre une personne qui contrôle l'appareil. La conformité légale (loi tunisienne sur les données personnelles, règles des magasins d'applications pour les enfants) **n'a pas été vérifiée par un juriste**.
