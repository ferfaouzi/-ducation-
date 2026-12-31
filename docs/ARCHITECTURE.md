# Architecture

Deux modules Gradle, Kotlin, Jetpack Compose, minSdk 24, compile et target SDK 36.

| Module | Contenu |
|---|---|
| `:domain` | Kotlin pur, sans Android : modèle des contenus, validation, notation de la parole, répétition espacée, déroulement des leçons, jeux, protocole TV-téléphone |
| `:app` | Android : base Room, réglages DataStore, micro, moteur vocal, lecture audio, réseau local, écrans |

Le cahier des charges proposait une vingtaine de modules. Deux suffisent pour une seule application : la règle importante (la pédagogie ne dépend pas d'Android et se teste seule) est garantie par `:domain`, et la compilation reste courte.

## Paquets de `:app`

- `App.kt` : `Container` assemble les objets à la main, sans générateur de code.
- `data/` : `Db.kt` (Room, schéma exporté dans `app/schemas`), `Settings.kt` (réglages, code parental, coffre à clés), `Repositories.kt` (contenus, progrès, récompenses, sauvegarde), `ReportPdf.kt`.
- `audio/` : `Mic.kt` (AudioRecord 16 kHz), `Speech.kt` (moteur local, service système, `SpeechCoach`), `Speaker.kt` (enregistrements et synthèse).
- `companion/` : `CompanionManager.kt`, rôles TV et téléphone.
- `ui/` : `Root.kt` (toutes les routes), `Theme.kt` (10 thèmes), `Components.kt`, `SessionViewModel.kt` et `Steps.kt` (une séance = une suite d'étapes), `Speaking.kt`, `screens/`.

## Principe central

Leçon, jeu, révision, remédiation : tout produit une liste de `Step` (18 types). Un seul moteur les déroule et un seul écran les affiche. Un pack importé profite donc de tout, sans nouveau code.

`Tile` est l'unique élément sélectionnable : même focus au doigt, à la télécommande et au clavier.

## Données

Room garde profils, compétences, progression, essais, jours, récompenses, enregistrements (nom de fichier), recherches, packs, leçons masquées, appareils appairés, journal. Supprimer un enfant supprime ses données en cascade. Les prochaines versions devront ajouter des migrations dans `AppDb.open` : aucune destruction automatique n'est activée.

## Processus vocal (1.2.1)

Depuis la 1.2.1, le moteur vocal tourne dans un processus séparé (`:voix`, `VoiceService`), chargé seulement pendant une écoute. S'il s'arrête, l'application reste ouverte. Après deux arrêts sur un appareil, il n'est plus relancé tout seul ; le diagnostic du microphone permet de réessayer. La reconnaissance d'une vraie voix à travers ce nouveau processus n'a pas encore été essayée. La voix passe d'un processus à l'autre par un tube en mémoire, sans fichier.
