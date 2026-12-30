#!/usr/bin/env python3
"""Pesos de memoria do Alfa: gerados do entendimento, atualizados com o uso."""
import argparse
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from fluxo_pesos import gerar_pesos_memoria  # noqa: E402

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--indice", default="indice-korvil.json")
    parser.add_argument("--eventos", default="")
    parser.add_argument("--anterior", default="")
    parser.add_argument("--saida", default="pesos-memoria-alfa.json")
    args = parser.parse_args()
    indice = json.load(open(args.indice, encoding="utf-8"))
    eventos = json.load(open(args.eventos, encoding="utf-8")) if args.eventos else []
    anterior = json.load(open(args.anterior, encoding="utf-8")) if args.anterior else None
    pesos = gerar_pesos_memoria(indice, eventos, anterior)
    with open(args.saida, "w", encoding="utf-8") as arq:
        json.dump(pesos, arq, ensure_ascii=False, indent=2)
    print("pesos versao", pesos["versao"], "hash", pesos["hash"], "em", args.saida)
