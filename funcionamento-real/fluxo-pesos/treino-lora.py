#!/usr/bin/env python3
"""K-TP treinando o cerebro do Alfa: LoRA/QLoRA sobre o modelo base escolhido.

Pega os dados gerados do que ja tem nos repositorios (treino-korvil.jsonl,
formato chat) e produz o adaptador de pesos neurais do Alfa. Roda no PC ou no
GitHub Actions (GPU/CPU forte), nao no navegador do celular. No celular roda o
aprendizado leve: indice, dados de treino e pesos de memoria atualizando com o uso.

Uso:
  python3 treino-lora.py --dry-run                 # confere dados e plano, sem treinar
  python3 treino-lora.py --aparelho celular        # Qwen3-0.6B + QLoRA
  python3 treino-lora.py --aparelho pc             # Qwen3-4B + QLoRA
  python3 treino-lora.py --base Qwen/Qwen3-0.6B --dados treino-korvil.jsonl --saida adaptador-alfa
"""
import argparse
import hashlib
import json
import os
import sys

MODELOS = {
    "celular": {"base": "Qwen/Qwen3-0.6B", "licenca": "Apache-2.0",
                "url": "https://huggingface.co/Qwen/Qwen3-0.6B",
                "uso": "cerebro leve no aparelho, quantizado Q4 depois do treino"},
    "pc": {"base": "Qwen/Qwen3-4B", "licenca": "Apache-2.0",
           "url": "https://huggingface.co/Qwen/Qwen3-4B",
           "uso": "cerebro maior no PC, gera adaptador e destila para o celular"},
}


def ler_dados(caminho):
    exemplos = []
    with open(caminho, encoding="utf-8") as arq:
        for numero, linha in enumerate(arq, 1):
            linha = linha.strip()
            if not linha:
                continue
            item = json.loads(linha)
            mensagens = item.get("messages") or []
            papeis = [m.get("role") for m in mensagens]
            if "user" not in papeis or "assistant" not in papeis:
                raise ValueError("linha %d sem user/assistant" % numero)
            exemplos.append(item)
    if not exemplos:
        raise ValueError("nenhum exemplo de treino em " + caminho)
    return exemplos


def hash_arquivo(caminho):
    h = hashlib.sha256()
    with open(caminho, "rb") as arq:
        for bloco in iter(lambda: arq.read(1 << 20), b""):
            h.update(bloco)
    return h.hexdigest()


def plano(args, exemplos):
    modelo = MODELOS[args.aparelho]
    return {
        "treinador": "K-TP (treina todas, incluindo o cerebro do Alfa)",
        "modeloBase": args.base or modelo["base"],
        "licencaModeloBase": modelo["licenca"],
        "baixarModeloBaseUmaVez": modelo["url"],
        "uso": modelo["uso"],
        "dados": args.dados,
        "exemplos": len(exemplos),
        "hashDados": hash_arquivo(args.dados),
        "metodo": "QLoRA 4-bit" if args.qlora else "LoRA",
        "epocas": args.epocas,
        "saidaAdaptador": args.saida,
        "ativacao": ("baixar pesos base uma vez no aparelho, conferir hash, "
                     "carregar adaptador do Alfa automaticamente ao abrir"),
        "honesto": ("treino neural pesado roda no PC/Actions; no celular roda o "
                    "aprendizado leve e a atualizacao dos pesos de memoria"),
    }


def treinar(args, exemplos):
    try:
        from unsloth import FastLanguageModel
    except ImportError:
        FastLanguageModel = None
    base = args.base or MODELOS[args.aparelho]["base"]
    if FastLanguageModel is not None:
        modelo, tokenizador = FastLanguageModel.from_pretrained(
            model_name=base, max_seq_length=args.sequencia,
            load_in_4bit=args.qlora, dtype=None)
        modelo = FastLanguageModel.get_peft_model(
            modelo, r=args.rank, lora_alpha=args.rank * 2, lora_dropout=0,
            target_modules=["q_proj", "k_proj", "v_proj", "o_proj",
                            "gate_proj", "up_proj", "down_proj"],
            use_gradient_checkpointing="unsloth", random_state=3407)
    else:
        import torch
        from transformers import AutoModelForCausalLM, AutoTokenizer, BitsAndBytesConfig
        from peft import LoraConfig, get_peft_model, prepare_model_for_kbit_training
        tokenizador = AutoTokenizer.from_pretrained(base)
        config_quant = None
        if args.qlora:
            config_quant = BitsAndBytesConfig(
                load_in_4bit=True, bnb_4bit_quant_type="nf4",
                bnb_4bit_compute_dtype=torch.float16, bnb_4bit_use_double_quant=True)
        modelo = AutoModelForCausalLM.from_pretrained(
            base, quantization_config=config_quant, device_map="auto",
            torch_dtype=torch.float16)
        if args.qlora:
            modelo = prepare_model_for_kbit_training(modelo)
        modelo = get_peft_model(modelo, LoraConfig(
            r=args.rank, lora_alpha=args.rank * 2, lora_dropout=0.0, bias="none",
            task_type="CAUSAL_LM",
            target_modules=["q_proj", "k_proj", "v_proj", "o_proj",
                            "gate_proj", "up_proj", "down_proj"]))

    from datasets import Dataset
    from trl import SFTConfig, SFTTrainer

    def formatar(item):
        return {"text": tokenizador.apply_chat_template(
            item["messages"], tokenize=False, add_generation_prompt=False)}

    dados = Dataset.from_list([formatar(e) for e in exemplos])
    treinador = SFTTrainer(
        model=modelo, tokenizer=tokenizador, train_dataset=dados,
        args=SFTConfig(
            per_device_train_batch_size=2, gradient_accumulation_steps=4,
            warmup_steps=5, num_train_epochs=args.epocas, learning_rate=2e-4,
            logging_steps=5, optim="adamw_8bit" if args.qlora else "adamw_torch",
            weight_decay=0.01, lr_scheduler_type="linear", seed=3407,
            output_dir=args.saida + "-checkpoints", report_to=[]),
        dataset_text_field="text", max_seq_length=args.sequencia)
    treinador.train()
    os.makedirs(args.saida, exist_ok=True)
    modelo.save_pretrained(args.saida)
    tokenizador.save_pretrained(args.saida)
    manifesto = plano(args, exemplos)
    manifesto["arquivosAdaptador"] = {
        nome: hash_arquivo(os.path.join(args.saida, nome))
        for nome in sorted(os.listdir(args.saida))
        if os.path.isfile(os.path.join(args.saida, nome))
    }
    with open(os.path.join(args.saida, "manifesto-adaptador-alfa.json"), "w",
              encoding="utf-8") as arq:
        json.dump(manifesto, arq, ensure_ascii=False, indent=2)
    return manifesto


def main():
    parser = argparse.ArgumentParser(description="K-TP: LoRA/QLoRA do cerebro do Alfa")
    parser.add_argument("--dados", default="treino-inicial.jsonl")
    parser.add_argument("--aparelho", choices=["celular", "pc"], default="celular")
    parser.add_argument("--base", default="")
    parser.add_argument("--saida", default="adaptador-alfa")
    parser.add_argument("--epocas", type=float, default=3)
    parser.add_argument("--rank", type=int, default=16)
    parser.add_argument("--sequencia", type=int, default=2048)
    parser.add_argument("--sem-qlora", dest="qlora", action="store_false")
    parser.add_argument("--dry-run", action="store_true",
                        help="confere dados e mostra o plano, sem treinar")
    args = parser.parse_args()
    exemplos = ler_dados(args.dados)
    print(json.dumps(plano(args, exemplos), ensure_ascii=False, indent=2))
    if args.dry_run:
        print("dry-run ok: dados validos, nada treinado ainda.")
        return 0
    manifesto = treinar(args, exemplos)
    print("adaptador de pesos gerado em", args.saida)
    print(json.dumps(manifesto["arquivosAdaptador"], ensure_ascii=False, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
