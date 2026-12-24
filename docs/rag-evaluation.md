# RAG evaluation

The seed set contains 14 fictional policy files under `knowledge-base/`. Each evaluation query should be checked against that named source. The retrieval API returns the evidence and source identifiers needed to measure Precision@5, Recall@5, reciprocal rank, citation correctness, latency and zero-result behavior.

The current container has not completed a PostgreSQL-backed retrieval run. No retrieval quality, answer faithfulness, or latency measurements are claimed. Run the query set in `knowledge-base/evaluation/questions.jsonl` after starting PostgreSQL and indexing documents; record raw retrieved source IDs and elapsed times before calculating metrics.

Prompt-injection examples must never override policy and safety instructions. Out-of-scope questions must yield no policy citation.
