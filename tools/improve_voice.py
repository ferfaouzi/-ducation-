#!/usr/bin/env python3
"""Refait les enregistrements courts que la reconnaissance vocale relit mal : plusieurs essais (vitesse, variation), on garde le mieux compris.
Usage : python3 tools/improve_voice.py --dl DOSSIER_SOURCES --model DOSSIER_ZFR"""
import argparse, difflib, json, os, subprocess, sys, warnings
from concurrent.futures import ProcessPoolExecutor
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); warnings.filterwarnings('ignore')
import word_timings as W
V = {}
VOICES = {'audio': ('/siwis/vits-piper-fr_FR-siwis-medium/fr_FR-siwis-medium.onnx', None), 'audio_m': ('/upmc/vits-piper-fr_FR-upmc-medium/fr_FR-upmc-medium.onnx', 1)}
def sim(folder, k, text, z): _, _, ch, _, _ = W.rec((k, text, z), folder); return difflib.SequenceMatcher(None, W.nm(text), ch, autojunk=False).ratio()
def job(j):
    folder, k, text, z, dl = j; first = best = sim(folder, k, text, z)
    if best >= .9: return folder, text, first, best
    from piper_tts import PiperVoice, SynthesisConfig
    onnx, who = VOICES[folder]
    if folder not in V: V[folder] = PiperVoice.load(dl + onnx)
    v = V[folder]; sr = v.config.sample_rate; t = text if text[-1] in '.!?»' else text + '.'; base = f'{W.A}/{folder}/{k}.ogg'; tmp = f'{W.A}/{folder}/{k}_t.ogg'
    for ls, nw, n in [(1.15, .6, .5), (1.3, .3, .4), (1.45, .6, .667), (1.3, .8, .667), (1.6, .4, .5), (1.0, .5, .5), (1.4, .1, .3), (1.2, .8, .8), (1.5, .8, .667), (1.35, .5, .6)]:
        a = np.concatenate([np.concatenate([c.audio_float_array, np.zeros(int(sr * .12), np.float32)]) for c in v.synthesize(t, SynthesisConfig(speaker_id=who, length_scale=ls, noise_w_scale=nw, noise_scale=n))])
        a = a / max(1e-3, float(np.abs(a).max())) * .85; i = np.where(np.abs(a) > .015)[0]; a = np.concatenate([np.zeros(int(.05 * sr), np.float32), a[max(0, i[0] - int(.06 * sr)):i[-1] + int(.15 * sr)]])
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(sr), '-ac', '1', '-i', '-', '-c:a', 'libopus', '-b:a', '28k', tmp], input=a.astype('<f4').tobytes(), check=True)
        s = sim(folder, k + '_t', text, z)
        if s > best + .02: best = s; os.replace(tmp, base)
        if best >= .97: break
    if os.path.exists(tmp): os.remove(tmp)
    return folder, text, first, best
if __name__ == '__main__':
    ap = argparse.ArgumentParser(); ap.add_argument('--dl', required=True); ap.add_argument('--model', required=True); ap.add_argument('--after', type=float, default=0, help='seulement les fichiers écrits après cette date (secondes)'); a = ap.parse_args(); z = a.model.rstrip('/') + '/'
    idx = json.load(open(W.ROOT + '/tools/content/audio_index.json')); keys = {f: sorted(x[:-4] for x in os.listdir(W.A + '/' + (f if a.after else 'audio_m'))) for f in VOICES}; jobs = [(f, k, idx[k], z, a.dl) for f in VOICES for k in keys[f] if ':' not in idx[k][:7] and os.path.getmtime(f'{W.A}/{f}/{k}.ogg') > a.after]
    with ProcessPoolExecutor(3) as x: R = list(x.map(job, jobs, chunksize=6))
    for f in VOICES: r = [q for q in R if q[0] == f]; print(f, len(r), 'moyenne', round(sum(q[2] for q in r) / max(1, len(r)), 3), '->', round(sum(q[3] for q in r) / max(1, len(r)), 3))
    for q in R:
        if q[3] < .75: print(q)
    best = {(f, t): b for f, t, _, b in R}
    for f, k, t, *_ in jobs:   # mot trop flou dit par l'homme et clair dit par la femme : l'application prend alors la voix de femme
        if f == 'audio_m' and best[f, t] < .5 and best.get(('audio', t), 0) >= .75: os.remove(f'{W.A}/{f}/{k}.ogg'); print('voix de femme :', t)
