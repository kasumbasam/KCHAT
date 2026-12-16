# KCHAT AI training candidate

`kchat_finetune_candidate.jsonl` converts the current 35-example seed knowledge set into chat-style records with system, user, and assistant messages.

## Validate

Run from the repository root:

```bash
python .verify/validate_ai_training_data.py
```

## Important

This is a **training-data candidate**, not a trained model. The file uses a provider-neutral chat structure; the target fine-tuning provider and model must be confirmed before upload because providers require different schemas and support different models. The live KCHAT AI continues to use its existing Cloudflare Workers AI inference configuration. No deployment or model change is performed by preparing this dataset.
