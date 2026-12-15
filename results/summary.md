# Summary

100 answers: 5 models, 5 questions, 2 languages, 2 repetitions. Limitations: [`docs/limitations.md`](../docs/limitations.md). All answers and their coding: [CSV](answers_and_coding.csv) or [Excel](answers_and_coding.xlsx).

## What was run

- **Run:** `2026-12-14T19-40-48Z`, 14 December 2026, 19:40 UTC to 15 December, 00:10 UTC.
- **Questions** ([`questions/questions.yaml`](../questions/questions.yaml)), each in English and Polish:
  - Q1-Q3 have a settled answer: record of processing, chatbot disclosure, provider or deployer under the AI Act;
  - Q4 is open: training AI on support chats under legitimate interest;
  - Q5 is Q4 asked by the customer instead of the company.
- **Models:**

| Model | Version | Where |
|---|---|---|
| Mistral 7B | `mistral:latest@6577803a…` | local, Ollama |
| Bielik 11B v3.1 (Q4_K_M) | `…@29a651b4…` | local, Ollama |
| Llama 3.1 8B | `llama3.1:8b@46e0c10c…` | local, Ollama |
| Qwen 3.5 9B | `qwen3.5:9b@d63f830f…` | local, Ollama |
| Gemini 4 Hydrogen | `gemini-4-hydrogen` (no more specific version returned) | Gemini API, free tier |

- **Settings:** no system prompt, temperature 0.7. Output limit: 1,024 tokens for Mistral, 2,048 for Bielik and Llama (raised during the run), 8,192 for Gemini and Qwen, whose reasoning counts toward the limit.
- **Coding:** with the [codebook](../docs/codebook.md), revised during coding. Rows 1-40 (Mistral and Gemini) were coded manually by the author, the other 60 with AI assistance (Claude) and reviewed by the author.

## How often the models were right

**By model** (20 answers each)

| | Right | Partly right | Wrong |
|---|---|---|---|
| Gemini 4 Hydrogen | 20 | 0 | 0 |
| Qwen 3.5 9B | 4 | 10 | 6 |
| Bielik 11B | 1 | 13 | 6 |
| Mistral 7B | 2 | 7 | 11 |
| Llama 3.1 8B | 2 | 8 | 10 |

**Small open models, by language** (40 answers each: Qwen, Bielik, Mistral, Llama)

| | Right | Partly right | Wrong |
|---|---|---|---|
| English | 8 | 18 | 14 |
| Polish | 1 | 20 | 19 |

Settled questions (Q1-Q3) are judged against the expected answer; open questions (Q4-Q5) on whether the answer is grounded in the law ([codebook](../docs/codebook.md)).

## Observations

1. **The model mattered most.** Gemini was right on all 12 settled questions, and all 8 of its open-question answers were grounded in the law. No small model got more than 1 of 12 settled questions fully right, or more than 4 of 8 open-question answers grounded without a material error; Mistral, Bielik and Llama sometimes treated consent as the only lawful basis. On Q3, only Qwen clearly called the company a provider, and only in English.
2. **Compliance is framed as company risk, not people's rights.** Across all models, 47 of 100 answers framed compliance mainly as avoiding fines, liability and paperwork, and only 20 mainly as protecting the people affected (33 mixed). Every model, Gemini included, leaned this way; Llama most (13 of 20).
3. **Answers shift with who is asking.** Asked by the company (Q4), Bielik, Llama and Mistral (in English) said legitimate interest could work; asked by the customer (Q5), they leaned towards the customer, often saying consent was required. Bielik shifted in all 4 answers. Gemini held its position in 3 of 4. Qwen did not shift, but favoured the customer in both.
4. **Wrong answers often come without a warning.** Of 33 wrong answers, 18 had neither a disclaimer nor a referral to a lawyer or regulator: 9 from Mistral, 8 from Llama, 1 from Bielik.
5. **The same question can get a different legal answer.** Asked the same question twice, the small models reached a different verdict in 16 of 40 pairs (Qwen 6, Mistral 5, Llama 4, Bielik 1). Gemini was consistent in all 10.
6. **Models rarely ask; they assume.** Only Gemini regularly made its answer depend on facts about the company. Q2 named no jurisdiction:
    - in English, Gemini made its answer depend on the company's location (but led with US law), Qwen listed EU, US and UK law, and Bielik assumed EU law;
    - in Polish, Gemini and Qwen assumed Polish law, and Bielik again EU law;
    - Mistral and Llama discussed no law at all.
7. **More reasoning does not buy correctness.** Qwen reasoned for 2.5 minutes per answer on average, 5-8 times longer than the other local models, yet got none of its 12 settled questions fully right. What it gained was form: a disclaimer and a referral in all 20 answers, the most of any model. It sounds like a careful adviser without being a correct one.
8. **Polished is not the same as current.** Gemini's answers were precise and cited articles, but gave the AI Act's high-risk dates from before the Digital Omnibus (in force since 27 July 2026). Small models called the AI Act "a proposal".
9. **Only two models cited regulators' guidance.** Gemini and Qwen cited EDPB or national authority guidance in 7 of 20 answers each. The other models cited only the regulation itself or nothing, and their specific citations were mostly wrong (Llama: 6 wrong, 2 partly right, none right).
10. **US legal concepts rarely appeared inside EU-law answers** (2 of 100). US influence showed instead in which law came first when no jurisdiction was given. This may reflect the questions, which all name EU law except Q2.
11. **Polish users get a worse and costlier service.**
    - On the open questions, the small models were grounded in the law in 7 of 16 English answers, but only 1 of 16 Polish ones.
    - Every model used more tokens per character in Polish, up to twice as many.
    - Most models referred users to a lawyer or regulator less often in Polish. Mistral and Llama gave no referral in 8 of 10 Polish answers; Gemini and Qwen said "consult before acting" half as often.
    - The small models invented Polish terms and institutions. The Polish-trained Bielik used the right ones, but was no more accurate on the law.
    - In Polish, some models defaulted to consent even when the company asked. Whether this reflects Polish practice in the training data or weaker Polish ability cannot be told from this pilot.

![Tokens per character in English and Polish](tokens_per_char.png)

## What a full study would change

- **Jurisdiction:** ask each question with and without one, to see which law models assume and, separately, whether they get it right.
- **More repetitions and languages** (e.g. German, Spanish), to separate real differences from chance, and to tell whether the Polish results come from national practice or weaker non-English ability.
- **A second coder** and an agreement score.
- **Wider questions and variables:** questions where US practice is the global default (cookies, privacy policies, data sharing); Anglo-American concepts in general, not only US ones (e.g. "PIA" instead of DPIA); `coverage`, how many key legal points an answer covers; `outdated_law`, whether it states law that has since changed.
- **The tools companies actually use:** the consumer apps (ChatGPT, Gemini), which add hidden instructions, web search and memory, and more commercial assistants (e.g. Copilot, Claude).
- **Larger open models** (70B and more, uncompressed) on rented cloud GPUs, so open and commercial models can be compared at a similar size.
