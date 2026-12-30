#!/usr/bin/env python3
"""Indexador automatico dos 17 repositorios. Token so por GITHUB_TOKEN no PC/aparelho."""
import argparse
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from fluxo_pesos import indexar_repositorios  # noqa: E402

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--limite-conteudo", type=int, default=120)
    parser.add_argument("--sem-conteudo", action="store_true")
    parser.add_argument("--saida", default="indice-korvil.json")
    args = parser.parse_args()
    indice = indexar_repositorios(limite_conteudo=args.limite_conteudo,
                                  ler_conteudo=not args.sem_conteudo)
    with open(args.saida, "w", encoding="utf-8") as arq:
        json.dump(indice, arq, ensure_ascii=False, indent=2)
    print(json.dumps(indice["resumo"], ensure_ascii=False))
    print("salvo em", args.saida)
