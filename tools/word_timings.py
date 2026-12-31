#!/usr/bin/env python3
"""Mesure le début de chaque mot dans les textes lus, et relit tous les audios avec la reconnaissance vocale.
Sorties : tools/content/timings.json (temps mesurés) et docs/audio_check.json (audios à réécouter)."""
import argparse, difflib, hashlib, json, os, re, subprocess, sys, unicodedata
from concurrent.futures import ProcessPoolExecutor
import numpy as np
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); A = ROOT + '/app/src/main/assets'
nm = lambda t: re.sub(r'[^a-z]', '', unicodedata.normalize('NFD', t.lower().replace('œ', 'oe')).encode('ascii', 'ignore').decode())
R = None
def rec(job, folder="audio"):
    global R
    k, text, z = job
    import sherpa_onnx as s
    if R is None:
        n = '-epoch-29-avg-9-with-averaged-model'
        R = s.OnlineRecognizer.from_transducer(tokens=z + 'tokens.txt', encoder=z + f'encoder{n}.int8.onnx', decoder=z + f'decoder{n}.onnx', joiner=z + f'joiner{n}.int8.onnx', num_threads=1)
    x = np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{A}/{folder}/{k}.ogg', '-f', 'f32le', '-ar', '16000', '-ac', '1', '-'], capture_output=True, check=True).stdout, np.float32)
    pad = 8000; st = R.create_stream(); st.accept_waveform(16000, np.concatenate([np.zeros(pad, np.float32), x, np.zeros(14000, np.float32)])); st.input_finished()
    while R.is_ready(st): R.decode_stream(st)
    toks, ts = R.tokens(st), R.timestamps(st)
    chars, times = '', []
    for t, q in zip(toks, ts):
        for c in nm(t): chars += c; times.append(max(0, q - pad / 16000))
    return k, text, chars, times, len(x) / 16000
def starts(text, chars, times, dur):
    words = [w for w in text.split(' ')]; full = ''; begin = []
    for w in words: begin.append(len(full)); full += nm(w)
    m = {}
    for b in difflib.SequenceMatcher(None, full, chars, autojunk=False).get_matching_blocks():
        for i in range(b.size): m[b.a + i] = times[b.b + i]
    out = []
    for w, b in zip(words, begin): out.append(m.get(b, m.get(b + 1)) if nm(w) else None)
    out[0] = 0.0; known = [(i, t) for i, t in enumerate(out) if t is not None] + [(len(out), dur)]
    ok = sum(t is not None for t in out) / len(out)
    for (i, t), (j, u) in zip(known, known[1:]):
        for q in range(i + 1, j): out[q] = t + (u - t) * (q - i) / (j - i)
    for i in range(1, len(out)): out[i] = max(out[i], out[i - 1])
    return ([round(max(0, t - .08) * 1000) for t in out]) if ok >= .6 else None
if __name__ == '__main__':
    ap = argparse.ArgumentParser(); ap.add_argument('--model', required=True); a = ap.parse_args(); z = a.model.rstrip('/') + '/'
    idx = json.load(open(ROOT + '/tools/content/audio_index.json')); pack = json.load(open(A + '/content/base.json'))
    read = {hashlib.sha1(s['fr'].strip().encode()).hexdigest()[:12] for t in pack['texts'] for s in t['sentences']}
    jobs = [(k, t, z) for k, t in idx.items() if k in read or (len(t.split()) >= 4 and ':' not in t[:8])]
    T, bad = {}, []
    with ProcessPoolExecutor(4) as x:
        for k, text, chars, times, dur in x.map(rec, jobs, chunksize=8):
            sim = difflib.SequenceMatcher(None, nm(text), chars, autojunk=False).ratio()
            if sim < .75: bad.append(dict(key=k, text=text, heard=chars, similarity=round(sim, 2)))
            if k in read:
                w = starts(text, chars, times, dur)
                if w: T[k] = w
    json.dump(T, open(ROOT + '/tools/content/timings.json', 'w'), indent=0); os.makedirs(ROOT + '/docs', exist_ok=True)
    json.dump(dict(checked=len(jobs), to_listen=bad), open(ROOT + '/docs/audio_check.json', 'w'), ensure_ascii=False, indent=1)
    print(len(jobs), 'audios relus,', len(bad), 'à réécouter ;', len(T), 'phrases minutées sur', len(read))
