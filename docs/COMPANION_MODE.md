# Téléphone compagnon

La TV affiche la leçon, le téléphone écoute. L'application est la même sur les deux appareils.

1. Même Wi-Fi. TV : Paramètres, Téléphone compagnon, Connecter un téléphone.
2. Téléphone : scanner le code avec l'appareil photo, ou choisir la TV dans la liste et vérifier que le même code à 6 chiffres apparaît sur les deux écrans, ou écrire l'adresse.
3. Dans une leçon sur la TV, appuyer sur le micro : celui du téléphone s'ouvre, puis le résultat s'affiche sur la TV.

4. Dans « Mon cahier » sur la TV, « Montrer mon cahier au téléphone » ouvre l'appareil photo du téléphone. La page y est analysée, puis le résultat et une image réduite arrivent sur la TV.

**Le son ne quitte pas le téléphone** : il y est analysé et seul le texte reconnu est envoyé.

Technique : TCP local (port 47653 si libre), découverte `_monfrancais._tcp.`, clés ECDH P-256 éphémères avec engagement, puis AES-256-GCM avec compteurs. Le code à 6 chiffres protège contre l'interception, le QR contient un secret de 128 bits à usage unique, la reprise utilise un secret chiffré par le coffre à clés. Un lien QR n'est accepté que pour une adresse de réseau local.

Limites : certains Wi-Fi publics ou « invités » isolent les appareils entre eux. L'écran du téléphone doit rester ouvert.
