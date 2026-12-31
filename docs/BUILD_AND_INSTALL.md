# Construire et installer

## Quel APK ?

| Fichier | Pour |
|---|---|
| `arm64-v8a` | la plupart des téléphones et tablettes, TV récentes |
| `armeabi-v7a` | beaucoup de TV et TV box, même récentes |
| `universal` | si vous ne savez pas |
| `x86_64` | émulateurs (`-Px86` ajoute `x86`, pour les émulateurs Android TV) |

**Téléphone** : copier l'APK, l'ouvrir, autoriser l'installation pour cette seule source.
**TV** : copier l'APK sur une clé USB et l'ouvrir avec un gestionnaire de fichiers, ou `adb connect <adresse>` puis `adb install fichier.apk`.

Prévoir environ 600 Mo libres. Les APK livrés sont optimisés mais signés avec une clé d'essai : pour passer plus tard à une version signée avec votre clé, il faudra désinstaller. Faites d'abord une sauvegarde dans l'espace parent.

**Mise à jour** : un APK remplace l'ancien seulement s'il a la même signature. Les APK remis dans la discussion ont tous la même. Ceux des ZIP de GitHub Actions changent de signature à chaque construction, tant que les quatre secrets de signature n'existent pas. Si Android refuse la mise à jour : Espace parent, Sauvegarde, garder le fichier, désinstaller, installer, puis restaurer.

## Construire

JDK 17, SDK Android 36, puis `bash tools/fetch_speech.sh` et `./gradlew :app:assembleDebug`.

## Version signée

Créer une clé, la garder hors du dépôt, puis écrire `keystore.properties` à la racine :

```
storeFile=release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

`./gradlew :app:assembleRelease`. Sans clé, `-PcleEssai` produit la même version signée avec la clé d'essai du SDK, à ne pas publier. Dans GitHub Actions, les secrets sont `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Sans eux, la version signée n'est pas construite.

Google Play limite la taille d'un APK et demande un AAB avec Play Asset Delivery pour le modèle vocal (~130 Mo) : ce découpage reste à faire.

## Régénérer les contenus

`tools/build_content.py` lit `tools/content/` et recrée le JSON, les images et les voix. Les données sources (Piper, Noto, Natural Earth) se téléchargent à part ; voir l'en-tête du script.
