#!/usr/bin/env python3
"""Mesure, pour chaque phrase dite en classe et pour les deux voix, l'ouverture de la bouche (un chiffre toutes les 50 ms) et le début de chaque mot.
Sortie : app/src/main/assets/content/voice.json. Usage : python3 tools/class_voice.py --model DOSSIER_ZFR [--part i/n]"""
import argparse, json, os, subprocess, sys, glob
from concurrent.futures import ProcessPoolExecutor
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import word_timings as W
def job(j):
    folder, k, text, z = j; W_A = f'{W.A}/{folder}'
    x = np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{W_A}/{k}.ogg', '-f', 'f32le', '-ar', '16000', '-ac', '1', '-'], capture_output=True, check=True).stdout, np.float32)
    n = 800; e = np.array([np.sqrt((x[i:i + n] ** 2).mean()) for i in range(0, len(x), n)]); e = np.clip(e / (np.percentile(e, 95) + 1e-6), 0, 1) ** .7; d = dict(m=''.join(str(int(v * 9)) for v in e)); sim = None
    if len(text.split(' ')) > 1:
        _, _, chars, times, dur = W.rec((k, text, z), folder); w = W.starts(text, chars, times, dur); import difflib; sim = difflib.SequenceMatcher(None, W.nm(text), chars, autojunk=False).ratio()
        if w is None:  # mesure trop incertaine : durée répartie selon la longueur des mots
            L = [len(q) + 1 for q in text.split(' ')]; c = np.cumsum([0] + L[:-1]) / sum(L); w = [int(q * dur * 1000) for q in c]
        d['w'] = w
    return folder, k, text, d, sim
if __name__ == '__main__':
    ap = argparse.ArgumentParser(); ap.add_argument('--model', required=True); a = ap.parse_args(); z = a.model.rstrip('/') + '/'
    idx = json.load(open(W.ROOT + '/tools/content/audio_index.json')); male = {f[:-4] for f in os.listdir(W.A + '/audio_m')}
    old = W.A + '/content/voice.json'; keys = sorted(male | (set(json.load(open(old))['f']) if os.path.exists(old) else set()))   # les mots sans voix d'homme gardent la voix de femme
    jobs = [(f, k, idx[k], z) for f in ('audio', 'audio_m') for k in keys if f == 'audio' or k in male]; out = dict(audio={}, audio_m={}); bad = []
    with ProcessPoolExecutor(4) as x:
        for f, k, t, d, sim in x.map(job, jobs, chunksize=16):
            out[f][k] = d
            if sim is not None and sim < .75: bad.append(dict(voice=f, text=t, similarity=round(sim, 2)))
    json.dump(dict(f=out['audio'], m=out['audio_m']), open(W.A + '/content/voice.json', 'w'), separators=(',', ':'))
    json.dump(dict(checked=len(jobs), to_listen=bad), open(W.ROOT + '/docs/audio_check_classe.json', 'w'), ensure_ascii=False, indent=1); print(len(jobs), 'audios,', len(bad), 'à réécouter')
