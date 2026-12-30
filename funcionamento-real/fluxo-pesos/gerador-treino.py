#!/usr/bin/env python3
"""Gerador de dados de treino para o K-TP, a partir do indice e do uso."""
import argparse
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from fluxo_pesos import gerar_treino, treino_para_jsonl  # noqa: E402

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--indice", default="indice-korvil.json")
    parser.add_argument("--eventos", default="")
    parser.add_argument("--saida", default="treino-korvil.jsonl")
    args = parser.parse_args()
    indice = json.load(open(args.indice, encoding="utf-8"))
    eventos = json.load(open(args.eventos, encoding="utf-8")) if args.eventos else []
    exemplos = gerar_treino(indice, eventos)
    with open(args.saida, "w", encoding="utf-8") as arq:
        arq.write(treino_para_jsonl(exemplos))
    print(len(exemplos), "exemplos em", args.saida)
