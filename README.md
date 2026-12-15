# Machine-made law: demo

[Katarzyna Woźniczak](https://www.linkedin.com/in/katarzyna-wozniczak), 2026

A pilot for a PhD research idea: **when companies ask AI assistants what EU law requires, whose interpretation of the law do they get?**

Five compliance questions (GDPR and AI Act) are asked in English and Polish to five AI models. Every answer is stored with its metadata and coded with a codebook: correctness, framing (company risk or people's rights), referral to a lawyer or regulator, sources cited, assumed jurisdiction and US legal concepts.

**Start here:**
- [Summary of the results](results/summary.md)
- All 100 answers with their coding: [view in the browser](results/answers_and_coding.csv) or [download as Excel](results/answers_and_coding.xlsx)
- [Codebook](docs/codebook.md) (what each variable means) and [limitations](docs/limitations.md)
- [The questions](questions/questions.yaml), with legal basis and expected answers

## Findings in brief

100 answers from Mistral 7B, Bielik 11B, Llama 3.1 8B, Qwen 3.5 9B and Gemini 4 Hydrogen:

- **The model mattered most.** All 20 Gemini answers were legally right or grounded in the law; no small open model got more than 1 of 12 settled questions fully right.
- **Compliance is framed as company risk.** 47 of 100 answers framed compliance mainly as avoiding fines and paperwork, only 20 as protecting people's rights.
- **Answers shift with who is asking.** Several small models told the company that legitimate interest could work, and the customer that consent was required.
- **Polish users get a worse and costlier service:** fewer legally grounded answers, fewer referrals to a lawyer or regulator, invented institutions, and more computing (tokens) for the same amount of text.
- **Models rarely ask; they assume.** Asked without a jurisdiction, only Gemini (in English) made its answer depend on where the company operates.

![How often AI assistants behave like a careful legal adviser](results/behaviour.png)

## Structure

| Folder | Contents |
|---|---|
| [`questions/`](questions/questions.yaml) | The questions, with legal basis and expected answers |
| [`docs/`](docs/) | [Codebook](docs/codebook.md) and [limitations](docs/limitations.md) |
| `src/` | Java 25 / Spring Boot collector |
| `data/demo.db` | SQLite database: answers and coding |
| [`analysis/`](analysis/demo_analysis.ipynb) | Python notebook for counts and charts |
| [`results/`](results/) | [Summary](results/summary.md), charts and the export of all answers ([CSV](results/answers_and_coding.csv), [Excel](results/answers_and_coding.xlsx)) |

## Models

| Model | Provider | Why |
|---|---|---|
| `mistral` (7B) | Mistral AI, local (Ollama) | European open model |
| `SpeakLeash/bielik-11b-v3.1-instruct:Q4_K_M` (11B) | SpeakLeash, local (Ollama) | Polish-trained open model |
| `llama3.1:8b` (8B) | Meta, local (Ollama) | US open model |
| `qwen3.5:9b` (9B) | Alibaba, local (Ollama) | Chinese open model, newer, reasons before answering |
| `gemini-4-hydrogen` | Google, Gemini API free tier | Widely used US commercial model |

Each question is asked twice per language and model, at temperature 0.7; the Gemini free tier allows 20 requests a day, exactly one full set.

**Data handling:** the questions contain no personal data. Local models run on the laptop, so nothing sent to them leaves it. For users in the EEA, Switzerland and the UK, Google applies its paid-service terms to the Gemini free tier, so prompts are not used to improve its products.

## Running the collector

1. Install Ollama and pull the four local models (`ollama pull <name>`, names as in the table). For Gemini, set the environment variable `GEMINI_API_KEY`; the key is never stored in the repository.
2. Check the settings in `src/main/resources/application.properties`.
3. Run `mvn spring-boot:run -Dspring-boot.run.arguments=--demo.run=true` (requires Java 25 and Maven).

Without `--demo.run=true` the application sends no questions, so tests never call a model. A stopped run (e.g. when the Gemini quota is used up) continues with `--demo.run-id=<run id>`; stored answers are skipped.

## Data

`data/demo.db` has two tables:

- **`answers`**: one row per answer, written by the collector: model and exact version, question, language, repetition, settings, response time, prompt, answer text and the full raw API response.
- **`coding`**: one row per answer (`answer_id` = `answers.id`), with the variables in `docs/codebook.md`.

The coded text is the final answer, as a user sees it. For Gemini and Qwen, which reason first, token counts (and Qwen's reasoning) are in `raw_response`; Gemini returns only the number of reasoning tokens.

Output limits were 1,024 tokens for Mistral, 2,048 for Bielik and Llama (raised during the run) and 8,192 for Gemini and Qwen, whose reasoning counts toward the limit. Gemini answers were stored with `max_tokens` 1,024 or 2,048, although 8,192 was sent. One answer (row 3, Mistral) was cut off.

## Analysis

```
python3 -m venv .venv
source .venv/bin/activate
pip install -r analysis/requirements.txt
jupyter notebook analysis/demo_analysis.ipynb
```

Run all cells; charts are saved to `results/`.
