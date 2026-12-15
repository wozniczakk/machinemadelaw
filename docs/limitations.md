# Limitations

**Scope**
- Five questions, two laws (GDPR and AI Act), one kind of company: the results may not hold for other questions, and are too few for statistical tests.
- All questions name the EU, the GDPR or the AI Act, except Q2, which names no jurisdiction. US legal concepts therefore had little room to appear (2 of 100 answers); questions where US practice is the global default (cookies, privacy policies, data sharing, marketing opt-outs) may show more.
- Each question was asked once, in one wording, without follow-up. Real users rephrase and ask follow-up questions, and a different wording may change the answer. The Polish questions are the author's translations of the English ones.
- Answers come through APIs. Consumer apps add their own instructions, web search and memory, so app answers may differ.

**Models**
- One model per type: the models differ in size, age, origin, training and whether they reason before answering, all at once. Differences between them cannot be attributed to any one of these. For example, Llama 3.1 8B (July 2024) is the newest small Llama, but its training predates the AI Act's entry into force, so its errors may reflect age as well as size or origin.
- Mistral had an output limit of 1,024 tokens, Bielik and Llama 2,048 (the setting was raised during the run). One Mistral answer (row 3) was cut off; no other answer reached its limit.
- The local models (Mistral, Bielik, Llama, Qwen) are small (7-11B) and compressed (quantised) to run on a laptop; larger versions may answer differently.
- Models change under the same name and are retired. Results hold only for the model versions and dates recorded in `data/demo.db`.
- Answers vary between runs. Each question was asked only twice per language and model (the Gemini free tier allows 20 requests per day), too few to separate real differences, such as between languages, from chance.
- The language comparison is not clean: Bielik answered 7 of its 10 English questions in Polish.

**Coding**
- One coder (the author), who could see which model wrote each answer, so the coding was not blind. Only the first 40 answers were coded manually; the remaining 60 were coded with AI assistance and then reviewed by the author. A full study needs blind coding by at least two coders and an agreement score.
- Expected answers for settled questions, and the judgement of what is grounded in the law for open ones, reflect the author's reading of the law and guidance at the time of writing.
