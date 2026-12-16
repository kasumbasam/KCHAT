import ast
import pathlib
import re
import unittest
from datetime import timezone
from email.utils import parsedate_to_datetime

SOURCE = pathlib.Path("backend.py").read_text(encoding="utf-8")
TREE = ast.parse(SOURCE)
NAMES = {
    "AI_CURRENT_QUERY_RE",
    "AI_FOLLOWUP_QUERY_RE",
    "AI_HIGH_STAKES_QUERY_RE",
    "ai_query_needs_live_sources",
    "_ai_parse_publication_date",
    "ai_live_sources_are_sufficient",
    "ai_append_sources",
    "ai_seed_knowledge_context",
}
selected = []
for node in TREE.body:
    name = None
    if isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef, ast.ClassDef)):
        name = node.name
    elif isinstance(node, ast.Assign):
        name = next((target.id for target in node.targets if isinstance(target, ast.Name)), None)
    if name in NAMES:
        selected.append(node)
namespace = {"re": re, "timezone": timezone, "parsedate_to_datetime": parsedate_to_datetime, "os": __import__("os"), "json": __import__("json"), "logging": __import__("logging") }
exec(compile(ast.Module(body=selected, type_ignores=[]), "backend.py", "exec"), namespace)

class WebsiteAiVerificationTests(unittest.TestCase):
    def test_current_query_detection(self):
        self.assertTrue(namespace["ai_query_needs_live_sources"]("Is this person alive?"))
        self.assertTrue(namespace["ai_query_needs_live_sources"]("What are the latest developments in Uganda?"))
        self.assertFalse(namespace["ai_query_needs_live_sources"]("Explain photosynthesis."))

    def test_follow_up_detection_uses_conversation_history(self):
        history = [{"role": "user", "content": "Is Jose Chameleone alive?"}]
        self.assertTrue(namespace["ai_query_needs_live_sources"]("Are you sure? Show me your sources.", history))
        self.assertFalse(namespace["ai_query_needs_live_sources"]("Explain the answer more simply.", history))

    def test_publication_dates_are_normalized(self):
        parsed = namespace["_ai_parse_publication_date"]("Mon, 14 Dec 2026 10:00:00 GMT")
        self.assertIsNotNone(parsed)
        self.assertEqual(parsed.tzinfo, timezone.utc)
        self.assertIsNone(namespace["_ai_parse_publication_date"]("not a date"))

    def test_high_stakes_requires_two_independent_publishers(self):
        check = namespace["ai_live_sources_are_sufficient"]
        one = [{"publisher": "Reuters"}]
        two = [{"publisher": "Reuters"}, {"publisher": "BBC"}]
        self.assertFalse(check(one, "Is this person alive?"))
        self.assertTrue(check(two, "Is this person alive?"))

    def test_general_current_query_requires_at_least_one_publisher(self):
        check = namespace["ai_live_sources_are_sufficient"]
        self.assertTrue(check([{"publisher": "New Vision"}], "Latest news in Uganda"))
        self.assertFalse(check([], "Latest news in Uganda"))

    def test_unapproved_links_are_removed_and_sources_added(self):
        render = namespace["ai_append_sources"]
        rows = [{"title": "Verified report", "url": "https://trusted.example/story", "publisher": "Trusted News", "published": "2026-12-15"}]
        answer = render("See [fake](https://fake.example/story) and [verified](https://trusted.example/story).", rows)
        self.assertNotIn("https://fake.example/story", answer)
        self.assertIn("https://trusted.example/story", answer)
        self.assertIn("### Sources", answer)


    def test_seed_knowledge_retrieves_relevant_examples(self):
        import json
        import tempfile
        from pathlib import Path
        with tempfile.TemporaryDirectory() as directory:
            dataset = Path(directory) / "knowledge.jsonl"
            rows = [
                {"instruction": "What is Python used for?", "output": "Python is used for programming and automation."},
                {"instruction": "What is a database?", "output": "A database stores organised information."},
                {"instruction": "How do fractions work?", "output": "A fraction represents part of a whole."},
            ]
            dataset.write_text("\\n".join(json.dumps(row) for row in rows), encoding="utf-8")
            result = namespace["ai_seed_knowledge_context"]("Explain Python programming", dataset_path=str(dataset))
            self.assertIn("What is Python used for?", result)
            self.assertNotIn("What is a database?", result)

    def test_seed_knowledge_returns_empty_for_unmatched_query(self):
        import tempfile
        from pathlib import Path
        with tempfile.TemporaryDirectory() as directory:
            dataset = Path(directory) / "knowledge.jsonl"
            dataset.write_text('{"instruction":"What is Python?","output":"A programming language."}', encoding="utf-8")
            result = namespace["ai_seed_knowledge_context"]("zzzxxyy qqqvvv", dataset_path=str(dataset))
            self.assertEqual(result, "")

    def test_seed_knowledge_respects_result_limit(self):
        import json
        import tempfile
        from pathlib import Path
        with tempfile.TemporaryDirectory() as directory:
            dataset = Path(directory) / "knowledge.jsonl"
            rows = [
                {"instruction": "Explain Python programming basics", "output": "Python programming language basics."},
                {"instruction": "Explain Python programming functions", "output": "Python programming functions basics."},
                {"instruction": "Explain Python programming loops", "output": "Python programming loops basics."},
            ]
            dataset.write_text("\\n".join(json.dumps(row) for row in rows), encoding="utf-8")
            result = namespace["ai_seed_knowledge_context"]("Python programming", max_items=1, dataset_path=str(dataset))
            self.assertEqual(result.count("Question: "), 1)

if __name__ == "__main__":
    unittest.main(verbosity=2)
