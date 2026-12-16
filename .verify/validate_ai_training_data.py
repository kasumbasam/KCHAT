#!/usr/bin/env python3
"""Validate the provider-neutral KCHAT chat-format fine-tuning candidate JSONL."""
import json
import sys
from pathlib import Path

path = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("ai-training/kchat_finetune_candidate.jsonl")
seen = set()
count = 0

with path.open("r", encoding="utf-8") as handle:
    for line_number, raw in enumerate(handle, 1):
        if not raw.strip():
            raise SystemExit(f"FAIL line {line_number}: blank lines are not allowed")
        try:
            record = json.loads(raw)
        except json.JSONDecodeError as exc:
            raise SystemExit(f"FAIL line {line_number}: invalid JSON: {exc}")

        messages = record.get("messages") if isinstance(record, dict) else None
        if not isinstance(messages, list) or len(messages) != 3:
            raise SystemExit(f"FAIL line {line_number}: expected exactly 3 messages")
        expected_roles = ["system", "user", "assistant"]
        for message, role in zip(messages, expected_roles):
            if not isinstance(message, dict) or message.get("role") != role:
                raise SystemExit(f"FAIL line {line_number}: expected role {role}")
            if not isinstance(message.get("content"), str) or not message["content"].strip():
                raise SystemExit(f"FAIL line {line_number}: empty or invalid {role} content")

        prompt = messages[1]["content"].strip().casefold()
        if prompt in seen:
            raise SystemExit(f"FAIL line {line_number}: duplicate user prompt")
        seen.add(prompt)
        count += 1

if count == 0:
    raise SystemExit("FAIL: dataset is empty")

print(f"PASS: {count} valid chat examples")
print("NOTE: schema validation does not mean a specific model provider accepts this format.")
