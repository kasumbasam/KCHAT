#!/usr/bin/env python3
"""Validate KCHAT's chat examples and Cloudflare/Gemma AutoTrain CSV."""
import csv
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
jsonl_path = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "ai-training/kchat_finetune_candidate.jsonl"
csv_path = Path(sys.argv[2]) if len(sys.argv) > 2 else ROOT / "ai-training/gemma_2b_it_train.csv"

seen = set()
records = []
with jsonl_path.open("r", encoding="utf-8") as handle:
    for line_number, raw in enumerate(handle, 1):
        if not raw.strip():
            raise SystemExit(f"FAIL JSONL line {line_number}: blank lines are not allowed")
        try:
            record = json.loads(raw)
        except json.JSONDecodeError as exc:
            raise SystemExit(f"FAIL JSONL line {line_number}: invalid JSON: {exc}")
        messages = record.get("messages") if isinstance(record, dict) else None
        if not isinstance(messages, list) or len(messages) != 3:
            raise SystemExit(f"FAIL JSONL line {line_number}: expected exactly 3 messages")
        for message, role in zip(messages, ("system", "user", "assistant")):
            if not isinstance(message, dict) or message.get("role") != role:
                raise SystemExit(f"FAIL JSONL line {line_number}: expected {role} message")
            if not isinstance(message.get("content"), str) or not message["content"].strip():
                raise SystemExit(f"FAIL JSONL line {line_number}: empty or invalid {role} content")
        prompt = messages[1]["content"].strip().casefold()
        if prompt in seen:
            raise SystemExit(f"FAIL JSONL line {line_number}: duplicate user prompt")
        seen.add(prompt)
        records.append(record)

if not records:
    raise SystemExit("FAIL: JSONL dataset is empty")

with csv_path.open("r", encoding="utf-8", newline="") as handle:
    reader = csv.DictReader(handle)
    if reader.fieldnames != ["text"]:
        raise SystemExit("FAIL CSV: expected exactly one column named 'text'")
    rows = list(reader)

if len(rows) != len(records):
    raise SystemExit(f"FAIL CSV: {len(rows)} rows does not match {len(records)} JSONL examples")

for index, row in enumerate(rows, 1):
    value = row.get("text", "")
    if not value or "<start_of_turn>user" not in value or "<start_of_turn>model" not in value or "<end_of_turn>" not in value:
        raise SystemExit(f"FAIL CSV row {index}: invalid Gemma chat-template text")

print(f"PASS: {len(records)} valid JSONL examples")
print(f"PASS: {len(rows)} matching Gemma 2B instruction-tuning CSV rows")
print("NOTE: This validates file structure, not model quality or a completed training run.")
