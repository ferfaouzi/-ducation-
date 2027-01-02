#!/usr/bin/env python3
"""Génère les ressources de l'application à partir de tools/content/.

Usage : python3 tools/build_content.py --dl DOSSIER_SOURCES [--only json,img,world,audio,timings]
DOSSIER_SOURCES contient : noto (googlefonts/noto-emoji), ne (Natural Earth + mledoze/countries),
siwis (voix Piper fr_FR-siwis-medium), zfr (modèle zipformer FR). Voir BUILD_AND_INSTALL.md.
"""
import argparse, hashlib, json, os, random, re, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor, ProcessPoolExecutor
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, 'tools', 'content'))
import data1 as A, data2 as B, data3 as D, classe as K, classe2 as K2, livre as LV
K.CLASSES += K2.SUITE
OUT = os.path.join(ROOT, 'app/src/main/assets')
key = lambda s: hashlib.sha1(s.strip().encode()).hexdigest()[:12]
rows = lambda s: [l.split('|') for l in s.strip().splitlines()]
slug = lambda s: re.sub(r'[^a-z0-9]+', '_', __import__('unicodedata').normalize('NFD', s.lower().replace('œ', 'oe')).encode('ascii', 'ignore').decode()).strip('_')

full = lambda **k: {a: b for a, b in k.items() if b}
SRC_ORIG = dict(status='original_pending_curriculum_review', reference='Contenu original créé pour l\'application', year='2026')
SRC_ALIGN = dict(status='aligned', reference='Contraste cité dans : Curriculum de français, 2ème année de l\'enseignement primaire, Ministère tunisien de l\'Éducation, septembre 2019. Leçon originale, à valider par un enseignant.', year='2019')

IMAGES = {}
def img(e):
    if e: IMAGES[e] = 1
    return e or None

# ---------- mots
WORDS, BY = [], {}
for l in open(os.path.join(ROOT, 'tools/content/words.tsv'), encoding='utf8'):
    if l.startswith('#') or not l.strip(): continue
    fr, art, ar, syl, th, em, exf, exa, lv, pl, opp, tn = l.rstrip('\n').split('|')
    disp = (art + fr if art == "l'" else f'{art} {fr}') if art else fr
    cls = {'couleurs': 'adjectif', 'nombres': 'nombre', 'actions': 'verbe'}.get(th, 'nom' if art or th in ('mois', 'temps') else 'adjectif')
    if fr == 'recycler': cls = 'verbe'
    fem = {'école', 'orange', 'étoile', 'oreille', 'abeille', 'olive'}
    g = None if cls in ('verbe', 'nombre') or (not art and cls == 'adjectif') else 'f' if art == 'la' or fr in fem or fr in ('lunettes',) else 'm'
    w = dict(id=slug(fr), fr=fr, display=disp, ar=ar, syllables=syl.split('-'), theme=th, image=img(em), exampleFr=exf, exampleAr=exa,
             level=int(lv), cls=cls)
    for k, v in (('gender', g), ('plural', pl), ('opposite', opp), ('tn', tn)):
        if v: w[k] = v
    if fr in BY: sys.exit('doublon ' + fr)
    WORDS.append(w); BY[fr] = w

# ---------- phrases, lettres, sons
PHR = [dict(id='p_' + slug(f)[:40], fr=f, ar=a, theme=t, image=img(e), level=1 if len(f) < 18 else 2) for f, a, t, e in rows(A.PHRASES)]
SPECIAL = {}
IPA_L = dict(a='a', b='be', c='se', d='de', e='ə', f='ɛf', g='ʒe', h='aʃ', i='i', j='ʒi', k='ka', l='ɛl', m='ɛm', n='ɛn', o='o', p='pe', q='ky', r='ɛʁ', s='ɛs', t='te', u='y', v='ve', w='dubləve', x='iks', y='iɡʁɛk', z='zɛd')
LET = []
for c, name, kind, ex, tf, ta in rows(A.LETTERS):
    SPECIAL['letter:' + c] = IPA_L[c]
    for e in ex.split(','): assert e in BY, e
    LET.append(dict(id=c, name=name, vowel=kind == 'v', words=[BY[e]['id'] for e in ex.split(',')], tipFr=tf, tipAr=ta))
IPA_S = {'p': 'pə', 'v': 'və', 'r': 'ʁə', 'f': 'fə', 'ch': 'ʃə', 'j': 'ʒə', 'gn': 'ɲə', 'ill': 'ij'}
SND = []
for sid, say, ipa, gr, mouth, ex, con, tf, ta, tt in rows(A.SOUNDS):
    SPECIAL['sound:' + sid] = IPA_S.get(sid, ipa)
    o, r, f, h, n = map(float, mouth.split(','))
    for e in ex.split(','): assert e in BY, (sid, e)
    SND.append(dict(id=sid, ipa=ipa, spellings=gr, mouth=dict(open=o, round=r, front=f, height=h, nasal=n > 0), words=[BY[e]['id'] for e in ex.split(',')],
                    contrast=con, tipFr=tf, tipAr=ta, tipTn=tt))
SB = {s['id']: s for s in SND}
IPA_C = dict(m='m', l='l', p='p', t='t', r='ʁ', s='s', b='b', v='v', f='f', ch='ʃ')
for c, sy in A.SYLL:
    for s, v in zip(sy.split(), 'aəioy'): SPECIAL['syll:' + s] = IPA_C[c] + v

# ---------- étapes
def explain(fr, ar, tn=None, image=None, say=None, sound=None): return {k: v for k, v in dict(type='explain', textFr=fr, textAr=ar, textTn=tn, image=image, say=say, sound=sound).items() if v}
def word(w): return dict(type='word', wordId=w['id'])
def repeat(text, ar=None, image=None, target=None): return {k: v for k, v in dict(type='repeat', expected=text, ar=ar, image=image, target=target).items() if v}
def choice(fr, ar, opts, correct=0, say=None, image=None, exp=None, skill=None):
    return {k: v for k, v in dict(type='choice', promptFr=fr, promptAr=ar, options=opts, correct=correct, say=say, image=image, explainFr=exp, skill=skill).items() if v is not None}
opt = lambda text=None, image=None, say=None: {k: v for k, v in dict(text=text, image=image, say=say).items() if v}
def order(fr, ar, pieces, answer, sep=' ', image=None, skill=None, hint=None): return {k: v for k, v in dict(type='order', promptFr=fr, promptAr=ar, pieces=pieces, answer=answer, sep=sep, image=image, skill=skill, hintAr=hint).items() if v is not None}
def spell(ans, ar=None, image=None, skill=None, say=None): return {k: v for k, v in dict(type='spell', answer=ans, hintAr=ar, image=image, skill=skill, say=say or ans).items() if v}
def sentence(s): return [t for t in re.findall(r"[^ ]+(?: [?!:;])?", s)]
CH = ('Choisis la bonne réponse.', 'اختر الإجابة الصحيحة.')
LESSONS = []
def lesson(i, fr, ar, level, mod, th, tri, obf, oba, steps, image, src=SRC_ORIG, skill=None):
    LESSONS.append(dict(id=i, titleFr=fr, titleAr=ar, level=level, grade='TN_PRIMARY_3', module=mod, theme=th, trimester=tri, objectiveFr=obf, objectiveAr=oba,
                        image=img(image), skill=skill or 'lesson:' + i, source=src, offline=True, steps=steps))
def others(w, n, pool=None):
    p = [x for x in (pool or WORDS) if x['id'] != w['id'] and x['image'] != w['image']]
    random.Random(w['id']).shuffle(p); r = []
    for c in p:
        if len(r) < n and all(c['image'] != x['image'] for x in r): r.append(c)
    return r

# Découverte
P = {p['fr']: p for p in PHR}
ph = lambda f: repeat(f, P[f]['ar'], P[f]['image'])
lesson('decouverte_1', 'Bonjour !', 'صباح الخير!', 0, 'decouverte', 'saluer', 1, 'Dire bonjour et au revoir', 'أقول صباح الخير وإلى اللقاء',
 [explain('Bonjour ! Je suis ton professeur.', 'مرحبا! أنا أستاذك.', 'عسلامة! أنا أستاذك.', '1f44b'), explain('Écoute, regarde, puis parle.', 'اسمع، انظر، ثم تكلم.', 'اسمع، شوف، ومن بعد احكي.', '1f3a7'),
  ph('Bonjour !'), ph('Au revoir !'), choice('Tu arrives en classe. Que dis-tu ?', 'تصل إلى القسم. ماذا تقول؟', [opt('Bonjour !', say='Bonjour !'), opt('Au revoir !', say='Au revoir !')]),
  choice('Écoute et choisis.', 'اسمع واختر.', [opt('Au revoir !'), opt('Bonjour !')], say='Au revoir !'), ph('Ça va ?')], '1f44b')
lesson('decouverte_2', 'Mes premiers mots', 'كلماتي الأولى', 0, 'decouverte', 'famille', 1, 'Reconnaître quatre mots', 'أتعرف على أربع كلمات',
 [word(BY[x]) for x in ('maman', 'papa', 'chat', 'maison')] + [choice('Écoute et choisis.', 'اسمع واختر.', [opt(image=BY[a]['image'])] + [opt(image=BY[b]['image']) for b in o], say=BY[a]['display'], skill='word:' + BY[a]['id']) for a, o in (('maman', ('chat', 'maison')), ('chat', ('papa', 'maison')), ('papa', ('maman', 'chat')))] + [repeat('la maman', 'الأم', BY['maman']['image'])], '1f469')
lesson('decouverte_3', 'Merci et s\'il te plaît', 'شكرا ومن فضلك', 0, 'decouverte', 'politesse', 1, 'Être poli', 'أكون مهذبا',
 [ph("S'il te plaît."), ph('Merci beaucoup.'), ph('Pardon.'), choice('Ton ami te donne une pomme. Que dis-tu ?', 'صديقك يعطيك تفاحة. ماذا تقول؟', [opt('Merci beaucoup.', say='Merci beaucoup.'), opt('Pardon.', say='Pardon.')], image='1f34e'), ph('De rien.')], '1f64f')

# Alphabet
for i, l in enumerate(LET):
    c, C = l['id'], l['id'].upper()
    ws = [next(w for w in WORDS if w['id'] == x) for x in l['words']]
    d = [LET[(i + 7) % 26]['id'], LET[(i + 14) % 26]['id'], LET[(i + 20) % 26]['id']]
    wd = BY[ws[0]['fr']]
    gap = re.sub(c, '_', wd['fr'].replace('é', 'é'), count=1)
    st = [dict(type='letter', letter=c), explain(l['tipFr'], l['tipAr'], say=l['tipFr'])] + [word(w) for w in ws[:2]] + [
        choice('Écoute et choisis la lettre.', 'اسمع واختر الحرف.', [opt(C)] + [opt(x.upper()) for x in d], say='letter:' + c, skill='letter:' + c),
        choice(f'Quelle est la minuscule de {C} ?', 'ما هو الحرف الصغير؟', [opt(c), opt(d[0]), opt(d[1])], skill='letter:' + c),
        dict(type='trace', letter=c)]
    if '_' in gap: st.append(choice(f'Quelle lettre manque ? {gap}', 'ما هو الحرف الناقص؟', [opt(c), opt(d[1]), opt(d[2])], say=wd['display'], image=wd['image'], skill='letter:' + c))
    st.append(repeat(ws[0]['display'], ws[0]['ar'], ws[0]['image']))
    lesson('lettre_' + c, f'La lettre {C} {c}', f'الحرف {C}', 1, 'alphabet', 'lettres', 1 if i < 18 else 2, f'Reconnaître, nommer et écrire {C}', f'أتعرف على الحرف {C} وأكتبه', st, ws[0]['image'], skill='letter:' + c)

# Syllabes
for c, sy in A.SYLL:
    S = sy.split()
    ex = [w for w in WORDS if any(slug(x) in S for x in w['syllables']) and 2 <= len(w['syllables']) <= 3][:3]
    st = [dict(type='syllables', consonant=c, items=S)] + [choice('Écoute et choisis.', 'اسمع واختر.', [opt(S[k])] + [opt(x) for x in S if x != S[k]][:3], say='syll:' + S[k], skill='syll:' + c) for k in (0, 2, 4, 3)]
    for w in ex: st += [word(w), order('Mets les syllabes dans l\'ordre.', 'رتّب المقاطع.', w['syllables'], ''.join(w['syllables']), '', w['image'], 'word:' + w['id'])]
    lesson('syll_' + c, 'Les syllabes : ' + ', '.join(S), 'المقاطع: ' + ' ، '.join(S), 2, 'syllabes', 'sons', 1, f'Lire {", ".join(S)}', 'أقرأ المقاطع البسيطة', st, ex[0]['image'] if ex else '1f524', skill='syll:' + c)

# Sons
def sound_lesson(s):
    sid = s['id']; W = [next(w for w in WORDS if w['id'] == x) for x in s['words']]; con = s['contrast']
    has = lambda w: sid in w['fr'] or w['id'] in s['words']
    bad = [w for w in others(W[0], 40, [w for w in WORDS if w['level'] == 1 and w['theme'] not in ('mois',)]) if w['id'] not in s['words'] and not any(g.strip() in w['fr'] for g in s['spellings'].split(','))]
    st = [explain(s['tipFr'], s['tipAr'], s['tipTn'], sound=sid, say='sound:' + sid)] + [word(w) for w in W[:2]] + [repeat(W[0]['display'], W[0]['ar'], W[0]['image'], sid)]
    st.append(choice('Écoute et choisis l\'image.', 'اسمع واختر الصورة.', [opt(image=W[0]['image'])] + [opt(image=b['image']) for b in bad[:2]], say=W[0]['display'], skill='sound:' + sid))
    pk = next((k for k in A.PAIRS if sid in k.split('/')), None)
    if pk:
        a, b = pk.split('/'); flip = sid == b
        pairs = [(y, x) if flip else (x, y) for x, y in A.PAIRS[pk]]
        me, ot = (b, a) if flip else (a, b)
        st.append(dict(type='compare', a=pairs[0][0], b=pairs[0][1], soundA=me, soundB=ot, textFr=f'Écoute la différence entre {me} et {ot}.', textAr=f'اسمع الفرق بين {me} و {ot}.'))
        for x, y in pairs[1:3]: st.append(choice('Écoute la différence. Quel mot entends-tu ?', 'اسمع الفرق. أي كلمة تسمع؟', [opt(x), opt(y)], say=x, skill='sound:' + sid))
    st += [repeat(w['display'], w['ar'], w['image'], sid) for w in W[1:4]]
    ex = W[1]; st.append(repeat(ex['exampleFr'], ex['exampleAr'], ex['image'], sid))
    ln = lambda w: opt(w['fr'], say=w['display'])
    st.append(choice(f'Quel mot contient le son « {sid} » ?', f'أي كلمة فيها الصوت {sid}؟', [ln(W[-1])] + [ln(b) for b in bad[2:4]], skill='sound:' + sid))
    st.append(choice(f'Quel mot contient le son « {sid} » ?', f'أي كلمة فيها الصوت {sid}؟', [ln(W[0])] + [ln(b) for b in bad[4:6]], skill='sound:' + sid))
    st.append(order('Mets les mots dans le bon ordre.', 'رتّب الكلمات.', sentence(ex['exampleFr']), ex['exampleFr'], hint=ex['exampleAr'], image=ex['image']))
    return st, W[0]['image'], pk
for s in SND:
    st, im, pk = sound_lesson(s)
    basic = s['id'] in ('a', 'i', 'o', 'é', 'u', 'ou', 'p', 'v', 'f', 'r')
    lesson('son_' + slug(s['id']) + ('_e2' if s['id'] == 'è' else ''), 'Le son ' + s['id'].upper(), 'الصوت ' + s['id'].upper(), 2, 'phonetique', 'sons', 1 if basic else 2, f'Reconnaître et prononcer le son {s["id"]}', f'أتعرف على الصوت {s["id"]} وأنطقه', st, im,
           SRC_ALIGN if pk in ('u/ou', 'p/b', 'f/v') else SRC_ORIG, 'sound:' + s['id'])
# La leçon OU suit le plan détaillé demandé dans le cahier des charges.
ou = next(l for l in LESSONS if l['id'] == 'son_ou'); R = BY['roue']
ou['steps'] = [explain(SB['ou']['tipFr'], SB['ou']['tipAr'], SB['ou']['tipTn'], sound='ou', say='sound:ou'), word(R), repeat('la roue', 'العجلة', R['image'], 'ou'),
  choice('Écoute et choisis l\'image.', 'اسمع واختر الصورة.', [opt(image=BY['poule']['image']), opt(image=BY['chat']['image']), opt(image=BY['lune']['image'])], say='la poule', skill='sound:ou'),
  dict(type='compare', a='la roue', b='la rue', soundA='ou', soundB='u', textFr='Écoute la différence entre ou et u.', textAr='اسمع الفرق بين ou و u.'),
  choice('Écoute la différence. Quel mot entends-tu ?', 'اسمع الفرق. أي كلمة تسمع؟', [opt('tout'), opt('tu')], say='tout', skill='sound:ou'),
  repeat('la roue', 'العجلة', R['image'], 'ou')] + [repeat(BY[x]['display'], BY[x]['ar'], BY[x]['image'], 'ou') for x in ('poule', 'loup', 'bouche')] + [
  repeat('La poule est dans la cour.', 'الدجاجة في الساحة.', BY['poule']['image'], 'ou'),
  dict(type='memory', wordIds=[BY[x]['id'] for x in ('roue', 'poule', 'loup', 'bouche')]),
  choice('Quel mot contient le son « ou » ?', 'أي كلمة فيها الصوت ou؟', [opt('roue', say='la roue'), opt('chat', say='le chat'), opt('livre', say='le livre')], skill='sound:ou'),
  choice('Quel mot contient le son « ou » ?', 'أي كلمة فيها الصوت ou؟', [opt('bouche', say='la bouche'), opt('lune', say='la lune'), opt('tête', say='la tête')], skill='sound:ou')]

# Vocabulaire
THM = [dict(id=a, fr=b, ar=c, image=img(d), trimester=int(e)) for a, b, c, d, e in rows(B.THEMES)]
for t in THM:
    ws = [w for w in WORDS if w['theme'] == t['id']]
    n = max(1, round(len(ws) / 6)); parts = [ws[i::n] for i in range(n)] if t['id'] not in ('nombres', 'mois', 'temps') else [ws[i * len(ws) // n:(i + 1) * len(ws) // n] for i in range(n)]
    for j, part in enumerate(parts):
        st = []; pool = part if len(set(w['image'] for w in part)) > 3 else WORDS
        txt = t['id'] in ('mois',) or (t['id'] == 'temps' and j == 0)
        for k, w in enumerate(part):
            st.append(word(w))
            if k % 3 == 2 or k == len(part) - 1:
                for q in part[max(0, k - k % 3):k + 1]:
                    o = [x for x in part if x is not q][:2] if txt else others(q, 2, pool)
                    st.append(choice('Écoute et choisis.', 'اسمع واختر.', [opt(q['fr'] if txt else None, None if txt else q['image'])] + [opt(x['fr'] if txt else None, None if txt else x['image']) for x in o], say=q['display'], skill='word:' + q['id']))
        for w in part[:3]: st.append(repeat(w['display'], w['ar'], w['image']))
        if not txt: st.append(dict(type='memory', wordIds=[w['id'] for w in part[:4]]))
        for w in part[:2]: st.append(spell(w['fr'], w['ar'], w['image'], 'word:' + w['id'], w['display']))
        st.append(order('Mets les mots dans le bon ordre.', 'رتّب الكلمات.', sentence(part[0]['exampleFr']), part[0]['exampleFr'], hint=part[0]['exampleAr'], image=part[0]['image']))
        lesson(f'voc_{t["id"]}_{j+1}', t['fr'] + (f' ({j+1})' if n > 1 else ''), t['ar'] + (f' ({j+1})' if n > 1 else ''), 3, 'vocabulaire', t['id'], t['trimester'], 'Comprendre, dire et écrire : ' + ', '.join(w['fr'] for w in part[:4]), 'أفهم الكلمات وأقولها وأكتبها', st, part[0]['image'])

# Phrases
PT = dict(saluer=('Saluer', 'التحية', 1), presenter=('Se présenter', 'التعريف بالنفس', 1), politesse=('La politesse', 'الآداب', 1), demander=('Demander', 'الطلب', 1), ecole=('À l\'école', 'في المدرسة', 1), famille=('En famille', 'مع العائلة', 1), animaux=('Les animaux', 'الحيوانات', 2), manger=('À table', 'على المائدة', 2), quotidien=('Ma journée', 'يومي', 2), loisirs=('Mes loisirs', 'هواياتي', 3), gouts=('Mes goûts', 'أذواقي', 3), emotions=('Mes émotions', 'مشاعري', 2), meteo=('Le temps', 'الطقس', 2), rue=('Dans la rue', 'في الشارع', 3), achats=('Les achats', 'الشراء', 3), telephone=('Au téléphone', 'على الهاتف', 3))
for t, (fr, ar, tri) in PT.items():
    ps = [p for p in PHR if p['theme'] == t]; st = []
    for p in ps:
        st.append(repeat(p['fr'], p['ar'], p['image'])); pcs = sentence(p['fr'])
        if len(pcs) > 2: st.append(order('Mets les mots dans le bon ordre.', 'رتّب الكلمات.', pcs, p['fr'], hint=p['ar'], image=p['image']))
    for p in ps[:3]:
        o = [x for x in PHR if x['theme'] == t and x is not p] + [x for x in PHR if x['theme'] != t]
        st.append(choice('Écoute et choisis le sens.', 'اسمع واختر المعنى.', [opt(p['ar'])] + [opt(x['ar']) for x in o[:2]], say=p['fr']))
    lesson('phr_' + t, fr, ar, 4, 'phrases', t, tri, 'Dire et construire des phrases', 'أقول جملا وأكوّنها', st, ps[0]['image'])

# Grammaire et conjugaison
for g, tf, ta, of, oa, ex, qs in B.GRAMMAR:
    st = [explain(f, a, say=f) | dict(example=e) for f, a, e in ex]
    for q in qs:
        if q[0] == 'c': st.append(choice(q[1], q[2], [opt(x) for x in q[3]], q[4], exp=q[5]))
        else: st.append(order('Mets les mots dans le bon ordre.', 'رتّب الكلمات.', sentence(q[2]), q[2], hint=q[1]))
    lesson('gram_' + g, tf, ta, 5, 'grammaire', 'grammaire', 2, of, oa, st, '1f9e9')
for v, em, ar, forms, qs, ex in B.VERBS:
    st = [dict(type='conjugation', verb=v, ar=ar, forms=forms)] + [choice(q, 'أكمل بالفعل المناسب.', [opt(x) for x in o], exp='On dit : ' + q.replace('... ', o[0] + ' ').replace('...', o[0]) ) for q, o in qs] + [repeat(ex), order('Mets les mots dans le bon ordre.', 'رتّب الكلمات.', sentence(ex), ex)]
    lesson('conj_' + slug(v), 'Le verbe ' + v, 'الفعل ' + v, 5, 'conjugaison', 'grammaire', 3 if v in ('faire', 'parler', 'manger', 'jouer') else 2, f'Conjuguer {v} au présent', 'تصريف الفعل في الحاضر', st, em)

# Lecture
TX = []; STORY_AR = D.STORY_AR
for tid, lv, tf, ta, em, ss, voc, qs, *end in B.TEXTS + D.STORIES:
    for w in voc: assert w in BY, w
    TX.append(dict(id=tid, level=lv, titleFr=tf, titleAr=ta, image=img(em), sentences=[dict(fr=f, ar=a) for f, a in ss], vocab=[BY[w]['id'] for w in voc]))
    st = [word(BY[w]) for w in voc[:3]] + [dict(type='read', textId=tid)]
    for q in qs:
        if q[0] == 'qcm': st.append(choice(q[1], q[2], [opt(x) for x in q[3]], q[4], say=q[1], exp=q[5], skill='text:' + tid))
        elif q[0] == 'vf': st.append(choice('Vrai ou faux ? ' + q[1], q[2], [opt('Vrai'), opt('Faux')], 0 if q[3] else 1, say=q[1], exp=q[4], skill='text:' + tid))
        elif q[0] == 'ordre': st.append(order(q[1], q[2], q[3], '\n'.join(q[3]), '\n', skill='text:' + tid))
        else: st.append(dict(type='answer', questionFr=q[1], questionAr=q[2], expected=q[3], skill='text:' + tid))
    st.append(order('Mets les mots dans le bon ordre.', 'رتّب الكلمات.', sentence(ss[0][0]), ss[0][0], hint=ss[0][1]))
    if end:   # histoire : raconter avec ses mots, puis écrire au cahier
        st.append(full(type='open', promptFr='Raconte l\'histoire avec tes propres mots.', promptAr='احكِ القصة بكلماتك.', image=em, starters=['C\'est l\'histoire de …', 'D\'abord, …', 'À la fin, …'], exampleFr=end[0], exampleAr=STORY_AR[tid]))
        st.append(dict(type='paper', text=end[0], ar=STORY_AR[tid], kind='COPY'))
    lesson(('histoire_' if end else 'lire_') + tid, tf, ta, 6, 'histoires' if end else 'lecture', 'lecture', min(3, lv), 'Lire et comprendre un texte ' + ['', 'très facile', 'facile', 'intermédiaire'][lv], 'أقرأ وأفهم نصا', st, em, skill='text:' + tid)

# Réflexion
for rid, tf, ta, lv, em, of, oa, steps in D.REFLEXION:
    st = []; sk = 'think:' + rid
    for q in steps:
        if q[0] == 'qcm': st.append(choice(q[1], q[2], [opt(x) for x in q[3]], q[4], say=None if '«' in q[1] or '…' in q[1] else q[1], image=q[6] if len(q) > 6 else None, exp=q[5], skill=sk)); q[6:] and img(q[6])
        elif q[0] == 'img': st.append(choice(q[1], q[2], [dict(text=BY[x]['display'], image=BY[x]['image'], say=BY[x]['display']) for x in q[3]], q[4], say=q[1], exp=q[5], skill=sk))
        elif q[0] == 'ordre': st.append(order(q[1], q[2], q[3], '\n'.join(q[3]), '\n', skill=sk))
        else: img(q[3]); st.append(full(type='open', promptFr=q[1], promptAr=q[2], image=q[3], starters=q[4], exampleFr=q[5], exampleAr=q[6]))
    lesson('reflexion_' + rid, tf, ta, 6, 'reflexion', 'reflexion', lv, of, oa, st, em, skill=sk)

# Dictées
for n, (lv, items) in enumerate([(1, ['chat', 'papa', 'lune', 'sac', 'bus']), (1, ['vélo', 'robe', 'ami', 'lapin', 'table']), (2, ['maman', 'école', 'poule', 'pomme', 'livre']), (2, ['maison', 'cartable', 'bateau', 'orange', 'tortue']), (3, ['chien', 'oiseau', 'poisson', 'cheval', 'chapeau'])]):
    st = [spell(BY[x]['fr'], BY[x]['ar'], BY[x]['image'], 'word:' + BY[x]['id'], BY[x]['display']) for x in items]
    s = BY[items[0]]; st.append(order('Écoute et écris la phrase.', 'اسمع واكتب الجملة.', sentence(s['exampleFr']), s['exampleFr'], image=s['image']))
    lesson(f'dictee_{n+1}', f'Dictée {n+1}', f'إملاء {n+1}', 7, 'ecriture', 'dictee', lv, 'Écrire des mots entendus', 'أكتب كلمات أسمعها', st, '270f')
for n, items in enumerate([["J'ai un livre.", 'Le chat est petit.', "Je vais à l'école."], ["J'aime ma famille.", 'La fille mange une pomme.', 'Il fait beau.']]):
    lesson(f'copie_{n+1}', f'Je copie des phrases {n+1}', f'أنسخ جملا {n+1}', 7, 'ecriture', 'dictee', n + 2, 'Copier puis écrire une phrase', 'أنسخ جملة ثم أكتبها', [x for p in items for x in (dict(type='copy', text=p, ar=P[p]['ar']), )], '1f4d3')

# Dialogues
DG = []
for did, tf, ta, em, ts in B.DIALOGUES:
    DG.append(dict(id=did, titleFr=tf, titleAr=ta, image=img(em), turns=[dict(fr=f, ar=a, answers=o[:-1], wrong=o[-1]) for f, a, o in ts]))
    lesson('dial_' + did, tf, ta, 9, 'conversation', 'communication', 1 if did in ('bonjour', 'presentation', 'ma_classe') else 2 if did in ('famille', 'emotions', 'ma_journee', 'aide') else 3, 'Répondre à l\'oral dans un dialogue', 'أجيب شفويا في حوار', [dict(type='dialogue', dialogueId=did), repeat(ts[0][2][0])], em)

RID = [dict(fr=f, ar=a, answer=BY[w]['id'], wrong=[BY[x]['id'] for x in o]) for f, a, w, o in B.RIDDLES]
WAGON_EXTRA = ['1f469-200d-1f3eb', '1f468-200d-1f3eb', '1f524', '1f444', '1f4d8', '1f399', '1f4da', '270d', '1f9e0', '1f4ac', '1f3ae', '1f30d', '1f310', '1f3c6', '1f501', '1f4c5', '2699', '2b50', '1f3c5', '1f947', '1f98a', '1f43c', '1f42f', '1f438', '1f984', '1f680', '1f333', '1f33a', '1f422', '1f981', '1f989', '1f468-200d-1f469-200d-1f466', '1f4d6', '1f9e9', '1f50d', '1f3af', '1f5fa', '1f3a7', '1f4a1', '1f4f1', '1f393', '1f512', '1f3b1', '2753', '1f41f', '1f9d1-200d-1f3a4', '2705', '1f4dd', '1f46a', '1f30a', '1f30c']
for e in WAGON_EXTRA: img(e)

# « Mon école » : chapitres écrits en texte dans app/src/main/assets/ecole. Ici : les images et les phrases françaises à enregistrer.
def school_lines(name):
    return [l.strip() for l in open(f'{ROOT}/app/src/main/assets/ecole/{name}.txt', encoding='utf8') if l.strip() and l[0] != '#']
for n in ('maths', 'arabe', 'francais', 'eveil', 'islam', 'histoire', 'geographie', 'civique', 'anglais'):
    for l in school_lines(n):
        if l.startswith('=='): img(l[2:].split('|')[2].strip())
for e in ('1f9ee', '1f4d7', '1f4d8', '1f52c', '1f54c', '1f3db', '1f5fa', '1f91d', '1f4d9', '1f392', '1f4cb'): img(e)
def school_texts():
    out = []
    for l in school_lines('francais'):
        body = l[2:].split('||')[0].strip()
        if l[:2] in ('. ', '> '): out.append(body)
        elif l[:2] in ('? ', '= '):
            p = [x.strip() for x in body.split('|')]; ask = p[0].split(' ~ ')[0]; hole = '…' in ask or '_' in ask
            if hole: out.append((ask.split(' : ', 1)[-1] if ' : ' in ask else ask.split(': ', 1)[-1]).replace('…', p[1]).replace('_', p[1]).split(' (')[0].replace(' .', '.'))
            else: out += [ask, p[1]]
    return [x for x in dict.fromkeys(out) if any(c.isalnum() for c in x)]

# Classe virtuelle : ajoutée après les leçons, qui restent identiques.
WORDS += K.NEW_WORDS + LV.WORDS
for s, v in LV.IPA.items(): SPECIAL.setdefault('syll:' + s, v)
def class_images(x):
    if isinstance(x, dict):
        for i in x.get('images', []): img(i)
        if isinstance(x.get('image'), str): img(x['image'])
        for v in x.values(): class_images(v)
    elif isinstance(x, (list, tuple)):
        for v in x: class_images(v)
class_images([K.CLASSES, K.PHRASES, K.NEW_WORDS, LV.UNITS, LV.WORDS])
def class_texts():
    """Textes que le professeur ou la professeure peut dire en classe : enregistrés avec les deux voix."""
    t = set(K.texts())
    for w in WORDS: t |= {w['display'], w['exampleFr']}
    for d in DG: t |= {u['fr'] for u in d['turns'][:1]} | {d['turns'][0]['answers'][0]}
    for x in TX: t |= {s['fr'] for s in x['sentences']}
    return {x.strip() for x in t} | {k for k in SPECIAL if k.startswith('sound:')}

def world(dl):
    from shapely.geometry import shape
    from babel import Locale; import pycountry
    F, Ar = Locale('fr'), Locale('ar'); ne = dl + '/ne/'
    ctry = {c['cca3']: c for c in json.load(open(ne + 'countries.json'))}
    caps = {}
    for q in json.load(open(ne + 'pp.json'))['features']:
        p = q['properties']
        if p['FEATURECLA'] == 'Admin-0 capital': caps.setdefault(p['ISO_A2'], []).append((p['NAME_FR'], p['NAME_AR'], p['NAMEASCII']))
    cont = {'Africa': 'Afrique', 'Europe': 'Europe', 'Asia': 'Asie', 'Oceania': 'Océanie', 'Americas': 'Amérique'}
    CAPFIX = {'PS': ('Jérusalem-Est (revendiquée), Ramallah (administrative)', 'القدس (المعلنة)، رام الله (إدارية)')}
    def l2(c):
        try: return pycountry.languages.get(alpha_3=c).alpha_2
        except Exception: return c
    C = []
    feats = {}
    for f in json.load(open(ne + 'ne_50m_admin_0_countries.json'))['features']: feats[f['properties']['ISO_A2_EH']] = f
    for a3, c in ctry.items():
        if not (c.get('unMember') or c['cca2'] in ('PS', 'VA')): continue
        i2 = c['cca2']; ne_p = feats.get(i2, {}).get('properties', {})
        eng = (c['capital'] or [''])[0]; cs = caps.get(i2, [])
        m = next((x for x in cs if slug(x[2]) == slug(eng)), cs[0] if cs else (eng, None, eng))
        if i2 in CAPFIX: m = CAPFIX[i2]
        lf = [F.languages.get(l2(l)) for l in c['languages']]; la = [Ar.languages.get(l2(l)) for l in c['languages']]
        cu = list(c['currencies']); 
        d = dict(id=i2.lower(), fr=ne_p.get('NAME_FR') or c['translations']['fra']['common'], ar=ne_p.get('NAME_AR') or c['translations']['ara']['common'], capitalFr=m[0] or eng, capitalAr=m[1],
                 continent=cont[c['region']], languagesFr=[x for x in lf if x][:3], languagesAr=[x for x in la if x][:3],
                 currencyFr=F.currencies.get(cu[0]) if cu else None, currencyAr=Ar.currencies.get(cu[0]) if cu else None, lat=c['latlng'][0], lon=c['latlng'][1])
        C.append({k: v for k, v in d.items() if v is not None})
    C.sort(key=lambda c: slug(c['fr']))
    def rings(g, tol, prec, minarea=0):
        g = shape(g).simplify(tol, preserve_topology=True); o = []
        for p in (g.geoms if g.geom_type == 'MultiPolygon' else [g]):
            if p.area >= minarea or p.area == max(q.area for q in (g.geoms if g.geom_type == 'MultiPolygon' else [g])): o.append([round(v * prec) for xy in p.exterior.coords for v in xy])
        return o
    shapes = []
    for i2, f in feats.items():
        if i2 == 'AQ': continue
        r = rings(f['geometry'], .12, 50, .25); shapes.append(dict(id=i2.lower(), rings=r))
    tun = []
    for f in json.load(open(ne + 'ne_10m_admin_1_states_provinces.json'))['features']:
        p = f['properties']
        if p['adm0_a3'] != 'TUN': continue
        c = shape(f['geometry']).representative_point()
        tun.append(dict(id='tn_' + slug(p['name_fr']), fr=p['name_fr'], ar=p['name_ar'].replace('ولاية ', ''), lat=round(c.y, 3), lon=round(c.x, 3), rings=rings(f['geometry'], .01, 500, .002)))
    tun.append(dict(id='tn_ariana', fr='Ariana', ar='أريانة', lat=36.92, lon=10.16, rings=[]))
    json.dump(dict(updated='2026-12', scale=50, tunisiaScale=500, countries=C, shapes=shapes, governorates=sorted(tun, key=lambda x: slug(x['fr']))), open(OUT + '/content/world.json', 'w'), ensure_ascii=False, separators=(',', ':'))
    return C, tun

def tsv(name, n):
    for l in open(os.path.join(ROOT, 'tools/content', name), encoding='utf8'):
        if l.strip() and l[0] != '#':
            p = [x.strip() for x in l.rstrip('\n').split('|')]; assert len(p) == n, (name, l); yield p
def conjugate(ar, i):
    """Présent arabe à partir de « il » : je, tu, il, nous, vous, ils. Sert aux formes de verbes sans entrée écrite à la main."""
    out = []
    for v in ar.split('، '):
        if not v.startswith('ي'): continue
        r = v[1:]; weak = r[-1] in 'يى'; pl = (r[:-1] if weak else r[:-1] + 'ؤ' if r.endswith('أ') else r) + 'ون'
        out.append([('أ' + r).replace('أأ', 'آ'), 'ت' + r, v, 'ن' + r, 'ت' + pl, 'ي' + pl][i])
    return '، '.join(out)
def glossary():
    G = [full(fr=f, base=b, cls=c, ar=a, tn=t, note=n) for f, b, c, a, t, n in tsv('glossaire.tsv', 6)]; seen = {g['fr'] for g in G} | {w['fr'] for w in WORDS} | {w.get('plural') for w in WORDS}
    VB = [dict(verb=v[0], ar=v[1], forms=v[2:]) for v in tsv('verbes.tsv', 8)]; who = ['أنا', 'أنت', 'هو، هي', 'نحن', 'أنتم', 'هم، هن']
    for v in VB:
        for i, f in enumerate(v['forms']):
            w = f.split("'")[-1].split(' ')[-1]
            if w not in seen: a = conjugate(v['ar'], i); assert a, (v, f); seen.add(w); G.append(dict(fr=w, base=v['verb'], cls='verbe', ar=f'{a}', note='مع ' + who[i]))
    assert len({g['fr'] for g in G}) == len(G), [g['fr'] for g in G if sum(x['fr'] == g['fr'] for x in G) > 1]
    return (G, [full(fr=f, ar=a, tn=t, note=n) for f, a, t, n in tsv('expressions.tsv', 4)],
            [full(fr=f, opposite=o, synonym=s, feminine=fe, family=[x.strip() for x in fa.split(',') if x.strip()]) for f, o, s, fe, fa in tsv('relations.tsv', 5)], VB)

def speech_texts(C, tun):
    t = set()
    GL, EXP, REL, VB = glossary()
    for g in GL: t.add(g['fr']); t.add(g.get('base') or g['fr'])
    for g in EXP: t.add(g['fr'])
    for r in REL: t.update(x for x in (r.get('opposite'), r.get('synonym'), r.get('feminine')) if x); t.update(r.get('family', []))
    for v in VB: t.update(v['forms'])
    for w in WORDS: t.update([w['plural']] if w.get('plural') else [])
    def add(s):
        if s and ':' in s[:8] and s.split(':')[0] in ('letter', 'sound', 'syll'): return
        if s: t.add(s.strip())
    for w in WORDS: add(w['display']); add(w['fr']); add(w['exampleFr']); 
    for p in PHR: add(p['fr'])
    for l in LET: add(l['tipFr'])
    for s in SND: add(s['tipFr'])
    for v in A.PAIRS.values():
        for a, b in v: add(a); add(b)
    for x in TX:
        add(x['titleFr']); [add(s['fr']) for s in x['sentences']]
    for d in DG:
        for u in d['turns']: add(u['fr']); add(u['wrong']); [add(a) for a in u['answers']]
    for r in RID: add(r['fr'])
    for l in LESSONS:
        add(l['titleFr'])
        for s in l['steps']:
            for k in ('say', 'expected', 'textFr', 'example', 'questionFr', 'text', 'exampleFr', 'explainFr') + (('promptFr',) if s['type'] == 'open' else ()): add(s.get(k))
            for o in s.get('options', []):
                if l['module'] in ('reflexion', 'histoires'): add(o.get('text'))
            if s['type'] == 'order' and s['sep'] != '\n': add(s['answer'])
            if s['type'] == 'order' and s['sep'] == '\n': [add(x) for x in s['pieces']]
            if s['type'] == 'choice' and '...' not in s['promptFr'] and '_' not in s['promptFr'] and '«' not in s['promptFr'] and 'minuscule' not in s['promptFr']: add(s['promptFr'])
            if s['type'] == 'order': add(s['promptFr'])
            for f in s.get('forms', []): add(f)
            for o in s.get('options', []): add(o.get('say'))
    for u in class_texts() | LV.texts() | set(school_texts()): add(u)
    for u in B.UI_SPEECH.strip().splitlines(): add(u)
    for c in C: add(c['fr']); add(c['capitalFr'])
    for g in tun: add(g['fr'])
    for c in ('Afrique', 'Europe', 'Asie', 'Océanie', 'Amérique'): add(c)
    return sorted(t)

V = None
# Mots courts que la voix d'homme dit mal : l'application prend la voix de femme.
FEMALE_ONLY = {'quatre', 'l\'oiseau', 'cinq', 'recycler', 'août', 'l\'œil', 'triste'}
VOICES = {'f': ('audio', '/siwis/vits-piper-fr_FR-siwis-medium/fr_FR-siwis-medium.onnx', None), 'm': ('audio_m', '/upmc/vits-piper-fr_FR-upmc-medium/fr_FR-upmc-medium.onnx', 1)}
def synth(job):
    global V
    k, text, ipa, dl, voice = job; folder, onnx, who = VOICES[voice]; p = f'{OUT}/{folder}/{k}.ogg'
    if os.path.exists(p): return
    import numpy as np, warnings; warnings.filterwarnings('ignore')
    from piper_tts import PiperVoice, SynthesisConfig
    if V is None:
        os.sched_setaffinity(0, {os.getpid() % os.cpu_count()})  # un fil par processus
        V = {}
    if voice not in V: V[voice] = PiperVoice.load(dl + onnx)
    voice = V[voice]; sr = voice.config.sample_rate; short = len(text) < 14
    cfg = SynthesisConfig(speaker_id=who, length_scale=1.5 if ipa else 1.28 if short else 1.18, noise_w_scale=.6)
    if ipa: a = voice.phoneme_ids_to_audio(voice.phonemes_to_ids(['ˈ'] + [c for c in __import__('unicodedata').normalize('NFD', ipa)] + ['.']), cfg)
    else:
        t = text if text[-1] in '.!?»' else text + '.'
        a = np.concatenate([np.concatenate([c.audio_float_array, np.zeros(int(sr * .12), np.float32)]) for c in voice.synthesize(t, cfg)])
    a = a / max(1e-3, float(np.abs(a).max())) * .85
    idx = np.where(np.abs(a) > .015)[0]; a = a[max(0, idx[0] - int(.06 * sr)):idx[-1] + int(.15 * sr)]
    a = np.concatenate([np.zeros(int(.05 * sr), np.float32), a])
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(sr), '-ac', '1', '-i', '-', '-c:a', 'libopus', '-b:a', '28k', p], input=a.astype('<f4').tobytes(), check=True)

def images(dl):
    from PIL import Image, ImageDraw, ImageFont
    os.makedirs(OUT + '/img', exist_ok=True)
    def one(e):
        p = f'{OUT}/img/{e}.webp'
        if os.path.exists(p): return
        if e == 'flag_tn': return flag('tn', p)
        if re.match(r'n\d+$', e):
            im = Image.new('RGBA', (320, 320)); d = ImageDraw.Draw(im); col = ['#1F6FB5', '#D9563B', '#2E8B6F', '#8A5AB8', '#C98512'][int(e[1:]) % 5]
            d.ellipse((10, 10, 310, 310), fill=col); f = ImageFont.truetype(dl + '/fonts/Andika-Bold.ttf', 170); d.text((160, 165), e[1:], fill='white', font=f, anchor='mm')
        elif e == 'boule':
            im = Image.new('RGBA', (960, 960)); d = ImageDraw.Draw(im); d.ellipse((60, 60, 900, 900), fill='#C8372D')
            for i in range(60): k = i / 60; d.ellipse((60 + 300 * k * .6, 60 + 260 * k * .6, 900 - 420 * k, 900 - 460 * k), fill=(200 + int(38 * k), 55 + int(60 * k), 45 + int(50 * k)))
            d.ellipse((270, 220, 430, 340), fill='#FFE3DC'); im = im.resize((320, 320), Image.LANCZOS)
        elif e == 'table':
            im = Image.new('RGBA', (320, 320)); d = ImageDraw.Draw(im)
            for x in (62, 238): d.rounded_rectangle((x, 140, x + 22, 285), 8, fill='#8A5A33')
            d.ellipse((20, 85, 300, 175), fill='#8A5A33'); d.ellipse((20, 72, 300, 160), fill='#C98B52'); d.ellipse((60, 86, 230, 128), fill='#DBA46E')
        else:
            f = 'emoji_u' + e.replace('-fe0f', '').replace('-', '_') + '.png'; im = Image.open(f'{dl}/noto/3D/png/512/{f}').convert('RGBA').resize((320, 320), Image.LANCZOS)
        im.save(p, quality=82, method=6)
    def flag(i, p):
        import cairosvg, io
        s = f'{dl}/noto/third_party/region-flags/svg/{i.upper()}.svg'
        im = Image.open(io.BytesIO(cairosvg.svg2png(url=os.path.realpath(s), output_width=360))).convert('RGBA'); im.save(p, quality=88, method=6)
    with ThreadPoolExecutor(4) as x: list(x.map(one, IMAGES))
    os.makedirs(OUT + '/flags', exist_ok=True); w = json.load(open(OUT + '/content/world.json'))
    for c in w['countries']:
        p = f"{OUT}/flags/{c['id']}.webp"
        if not os.path.exists(p): flag(c['id'], p)

def main():
    ap = argparse.ArgumentParser(); ap.add_argument('--dl', required=True); ap.add_argument('--only', default='json,world,img,audio'); a = ap.parse_args(); on = a.only.split(',')
    for d in ('content', 'audio', 'audio_m'): os.makedirs(f'{OUT}/{d}', exist_ok=True)
    if 'world' in on: C, tun = world(a.dl)
    else: w = json.load(open(OUT + '/content/world.json')); C, tun = w['countries'], w['governorates']
    tf = os.path.join(ROOT, 'tools/content/timings.json')
    if os.path.exists(tf):
        T = json.load(open(tf))
        for t in TX:
            for s in t['sentences']:
                if key(s['fr']) in T: s['wordStartsMs'] = T[key(s['fr'])]
    GL, EXP, REL, VB = glossary()
    pack = dict(schema=1, id='base', version=4, titleFr='Pack de base', titleAr='الحزمة الأساسية', words=WORDS, phrases=PHR, letters=LET, sounds=SND, themes=THM, texts=TX, dialogues=DG, riddles=RID, lessons=LESSONS, classes=K.CLASSES, classPhrases=K.PHRASES, glossary=GL, expressions=EXP, relations=REL, verbs=VB, book=LV.UNITS)
    json.dump(pack, open(OUT + '/content/base.json', 'w'), ensure_ascii=False, separators=(',', ':'))
    texts = speech_texts(C, tun); jobs = [(key(t), t, None, a.dl, 'f') for t in texts] + [(key(k), k, v, a.dl, 'f') for k, v in SPECIAL.items()]; men = [(key(t), t, SPECIAL.get(t), a.dl, 'm') for t in sorted(class_texts()) if t not in FEMALE_ONLY]
    json.dump({j[0]: j[1] for j in jobs}, open(os.path.join(ROOT, 'tools/content/audio_index.json'), 'w'), ensure_ascii=False, indent=0)
    print({k: len(pack[k]) for k in ('words', 'phrases', 'letters', 'sounds', 'texts', 'dialogues', 'riddles', 'lessons')}, 'audios', len(jobs), 'voix d\'homme', len(men), 'pays', len(C), 'images', len(IMAGES))
    if 'img' in on: images(a.dl)
    if 'audio' in on:
        for d, js in (('audio', jobs), ('audio_m', men)):
            keep = {j[0] for j in js}
            for f in os.listdir(f'{OUT}/{d}'):
                if f[:-4] not in keep: os.remove(f'{OUT}/{d}/{f}')
        with ProcessPoolExecutor(4) as x: list(x.map(synth, jobs + men, chunksize=20))
if __name__ == '__main__': main()
