#!/usr/bin/env python3
"""Prépare le lecteur d'écriture : PP-OCRv6 « small » (PaddleOCR, licence Apache 2.0), réduit aux lettres du français.
Usage : build_reader.py PP-OCRv6_rec_small.onnx dossier_de_sortie
Le modèle vient du paquet PyPI « rapidocr » (rapidocr/models). Deux changements : la dernière couche ne garde que les
caractères utiles (18 708 caractères au départ), et les poids sont rangés sur 16 bits."""
import sys, os, numpy as np, onnx
from onnx import numpy_helper as nh, helper, TensorProto
CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZàâäçéèêëîïôöùûüœæÀÂÇÉÈÊËÎÏÔÙÛŒ0123456789.,;:!?'’\"«»()-"
def main(src, out):
    m = onnx.load(src); g = m.graph; meta = {p.key: p.value for p in m.metadata_props}; full = ["<vide>"] + meta["character"].split("\n") + [" "]
    keep = [0] + [full.index(c) for c in CHARS if c in full] + [len(full) - 1]; chars = "".join(full[i] for i in keep[1:])
    for t in list(g.initializer):
        a = nh.to_array(t)
        if t.name == "linear_8.w_0": a = a[:, keep]
        elif t.name == "linear_8.b_0": a = a[keep]
        elif a.size < 512 or a.dtype != np.float32: continue
        g.initializer.remove(t)
        if a.size < 512: g.initializer.append(nh.from_array(a, t.name)); continue
        g.initializer.append(nh.from_array(a.astype(np.float16), t.name + "_16")); g.node.insert(0, helper.make_node("Cast", [t.name + "_16"], [t.name], to=TensorProto.FLOAT))
    g.output[0].type.tensor_type.shape.dim[2].ClearField("dim_param"); g.output[0].type.tensor_type.shape.dim[2].dim_value = len(keep); del g.value_info[:]; del m.metadata_props[:]
    os.makedirs(out, exist_ok=True); onnx.save(m, os.path.join(out, "lecteur.onnx")); open(os.path.join(out, "lecteur.txt"), "w", encoding="utf-8").write(chars)
    print(len(chars), "caractères,", os.path.getsize(os.path.join(out, "lecteur.onnx")) // 1024, "Ko")
main(*sys.argv[1:3])
