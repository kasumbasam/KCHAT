# KCHAT AI training preparation

This folder contains two synchronized datasets:

- `kchat_finetune_candidate.jsonl`: provider-neutral conversation examples for review and future evaluation.
- `gemma_2b_it_train.csv`: one-column `text` CSV using Gemma's chat-turn markers, prepared for the Cloudflare Workers AI LoRA training path.

## Selected fine-tuning target

Cloudflare's current LoRA catalogue includes `@cf/google/gemma-2b-it-lora`. The supported base in Cloudflare's AutoTrain tutorial is `google/gemma-2b-it`. KCHAT's current production model, `@cf/zai-org/glm-4.7-flash`, is not the LoRA target; a trained Gemma adapter would run on the Gemma LoRA model, not on GLM. Do not switch production traffic until the adapter has been trained, uploaded, evaluated, and explicitly approved.

## Validate the files

From the repository root:

```bash
python .verify/validate_ai_training_data.py
```

The validator checks JSONL structure, duplicate prompts, the CSV header, matching example count, and Gemma turn markers. It does not claim that the model has been trained or that its answers are good.

## Training route

Cloudflare's documented workflow is Hugging Face AutoTrain using a GPU runtime:

1. Open Cloudflare's [AutoTrain fine-tuning tutorial](https://developers.cloudflare.com/workers-ai/guides/tutorials/fine-tune-models-with-autotrain/).
2. Use base model `google/gemma-2b-it` and upload `ai-training/gemma_2b_it_train.csv` as `data/train.csv`.
3. Set quantization to `none` and LoRA rank to `8`, as Cloudflare documents.
4. Run the notebook on an A100 GPU. Cloudflare notes that this GPU runtime costs money; its tutorial estimates a typical session at less than US$1, but actual provider pricing and runtime can vary.
5. Download `adapter_model.safetensors` and `adapter_config.json`. Add `"model_type": "gemma"` to the adapter config if it is missing.
6. Create a Cloudflare fine-tune record for `@cf/google/gemma-2b-it-lora`, upload both adapter files using the Cloudflare fine-tune assets API, and test inference using the adapter ID.
7. Only after evaluation and approval should KCHAT's AI inference configuration be changed to the Gemma LoRA model and adapter ID.

Cloudflare requires LoRA adapter files named exactly `adapter_model.safetensors` and `adapter_config.json`, each under its documented size limit, and the adapter must meet the supported rank requirements.

## Current limitations / actions still requiring account access

- The current seed contains 35 examples. It is a small initial dataset, not enough to claim broad or production-grade model training. Expand and review examples before relying on the adapter.
- Actual training requires a GPU notebook session and produces model files that are not present in this repository.
- Uploading the adapter requires a Cloudflare API token with Workers AI write permission. Do not put that token in GitHub or in this repository.
- No training job has been started, no adapter has been uploaded, and production model routing has not been changed.
