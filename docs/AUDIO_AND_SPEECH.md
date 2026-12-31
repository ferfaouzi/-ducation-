# Audio et parole

## Écouter

2 451 enregistrements Opus avec la voix de femme Piper `fr_FR-siwis-medium`, et 1 170 avec la voix d'homme `fr_FR-upmc-medium` (Pierre) pour la classe virtuelle. Sans fichier pour l'homme, la voix de femme prend le relais. Le nom du fichier est dérivé du texte (`audioKey`), donc aucune table ne peut se désynchroniser. Un test vérifie que chaque lettre, son, mot, exemple, phrase, réponse et consigne lue a son fichier. Pour un contenu importé, la synthèse du système prend le relais. L'arabe est lu seulement si l'appareil possède une voix arabe.

622 phrases ont été relues par le moteur vocal ; 12 sont à réécouter par une personne (`audio_check.json`). Les sons isolés n'ont pas été contrôlés à l'oreille.

## Parler

1. Micro : AudioRecord, 16 kHz mono, source `VOICE_RECOGNITION` puis `MIC`. Ouvert seulement après un appui.
2. Fin de parole détectée par le niveau sonore, adaptée au bruit de la pièce. L'attente se règle.
3. Contrôle : silence, voix trop faible, saturation.
4. Moteur : sherpa-onnx 2.0.4 et `sherpa-onnx-streaming-zipformer-fr-2023-04-14`, sur l'appareil.
5. Mot très court non reconnu : le même son est présenté deux fois de suite au moteur. **Le moteur ne reçoit jamais le texte attendu.**
6. `PronunciationScorer` aligne le texte reconnu et le texte attendu : reconnu, à revoir, pas entendu.

Mesure sur des voix de synthèse adultes : 80 mots avec article sur 116 reconnus exactement, contre 64 sans la double présentation. **Aucune voix d'enfant n'a été testée.**

Le moteur est désactivé sous 1,4 Go de mémoire. L'enfant peut alors s'enregistrer et se comparer au modèle.

Depuis la 1.2.1, le moteur vocal tourne dans un processus séparé (`:voix`, `VoiceService`), chargé seulement pendant une écoute. S'il s'arrête, l'application reste ouverte. Après deux arrêts sur un appareil, il n'est plus relancé tout seul ; le diagnostic du microphone permet de réessayer. La reconnaissance d'une vraie voix à travers ce nouveau processus n'a pas encore été essayée.

Autres modes : service vocal du système (accord parental explicite, il peut utiliser Internet) et téléphone compagnon.
