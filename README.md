# Mon Français Intelligent 2027

Application Android pour apprendre le français depuis zéro, pensée pour un enfant tunisien de 3e année primaire. Un seul APK pour téléphone, tablette, Android TV, Google TV et TV box. Interface en français ou en arabe, aide en arabe ou en tunisien. **Tout fonctionne sans Internet, y compris la reconnaissance vocale.**

- 167 leçons, 220 mots illustrés, 70 phrases, 20 sons, 15 textes, 12 dialogues, 22 jeux, 195 pays, 24 gouvernorats
- **Ma classe virtuelle** : un professeur animé mène la séance au tableau, écoute, corrige et aide ([manuel](docs/MANUEL_FR.md), [دليل](docs/MANUEL_AR.md))
- Micro réel : le français prononcé est reconnu sur l'appareil, puis comparé mot par mot
- Télécommande : tout est accessible avec les flèches et OK
- Le téléphone peut servir de micro à la TV, par le Wi-Fi de la maison
- Aucun compte, aucune publicité, aucun suivi, aucune clé d'API

## Construire

```bash
bash tools/fetch_speech.sh        # moteur et modèle vocal, ~190 Mo, empreintes vérifiées
./gradlew :app:assembleDebug      # APK dans app/build/outputs/apk/debug
./gradlew :domain:test :app:testDebugUnitTest :app:lintDebug
```

Il faut un JDK 17 et le SDK Android 36. Voir [BUILD_AND_INSTALL](docs/BUILD_AND_INSTALL.md).

## Documentation

[Classe virtuelle](docs/CLASSE_VIRTUELLE.md) · [Ajouter une séance](docs/AJOUTER_UNE_SEANCE.md) · [Architecture](docs/ARCHITECTURE.md) · [Pédagogie](docs/PEDAGOGY.md) · [Programme tunisien](docs/TUNISIAN_CURRICULUM.md) · [Audio et parole](docs/AUDIO_AND_SPEECH.md) · [Limites de la prononciation](docs/PRONUNCIATION_LIMITATIONS.md) · [Android TV](docs/ANDROID_TV_COMPATIBILITY.md) · [Téléphone compagnon](docs/COMPANION_MODE.md) · [Hors ligne et en ligne](docs/OFFLINE_ONLINE.md) · [Sécurité et vie privée](docs/SECURITY_PRIVACY.md) · [Schéma des contenus](docs/CONTENT_SCHEMA.md) · [Sources et licences](docs/CONTENT_SOURCES_LICENSES.md) · [Rapport final](docs/RAPPORT_FINAL.md) · [Rapport de test](docs/TEST_REPORT.md) · [Installation](docs/BUILD_AND_INSTALL.md) · [Feuille de route](docs/ROADMAP.md) · [Journal](docs/CHANGELOG.md)
