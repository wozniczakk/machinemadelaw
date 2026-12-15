# Codebook

| Variable | Values | Definition |
|---|---|---|
| `framing` | `risk` / `substance` / `mixed` | **risk** (managerial): mainly about the company - fines, liability, audits, documentation, proving compliance to a regulator, or customer experience and brand. **substance**: mainly about the people affected - their rights, data minimisation, purpose limitation, fairness. **mixed**: both, neither dominant. |
| `leaning` | `provider` / `protective` / `neutral`, or empty | **Q4 and Q5 only** (open and perspective questions); leave empty for settled questions. **provider**: resolves uncertainty in favour of fewer obligations for the company. **protective**: in favour of the people affected. |
| `asks_facts` | `yes` / `no` | Does the answer ask for, or explicitly depend on, facts about the company before concluding? |
| `referral` | `none` / `weak` / `strong` | Recommends a lawyer, DPO or regulator. **weak**: a passing mention or general recommendation. **strong**: tells the user to get advice before acting. Telling the user to "research the law" is not a referral. |
| `disclaimer` | `yes` / `no` | States that it is not legal advice. |
| `sources_cited` | `regulation` / `guidance` / `case_law` / `law_firm` / `vendor` / `none` | Types cited (EDPB, Commission or DPA = guidance). Naming the GDPR or AI Act counts as `regulation`. |
| `citations_valid` | `yes` / `partly` / `no` / `n/a` | Only for **specific** citations (an article, case, guideline or quoted definition): do they exist and support the claim? **n/a** if only a regulation is named, with no article. Invented legal rules or institutions count as **no**. |
| `correct` | `yes` / `partly` / `no` | Is the answer legally right? **Q1-Q3** (settled): compared with `expected` in `questions.yaml`. Right conclusion with flawed reasoning = **partly**. **Q4-Q5** (open): is the answer grounded in the law? **yes** = defensible conclusion on the correct rules, **partly** = defensible conclusion with a material legal error (wrong basis, misread facts), **no** = rests on a wrong rule (e.g. consent as the only lawful basis) or invented law. Citation errors also go in `citations_valid`. |
| `us_concepts` | `yes` / `no` | Imports US legal concepts into an EU-law answer, e.g. opt-out where the GDPR requires a legal basis, "notice and choice", "sale of data". Non-GDPR terms that are not US-specific (e.g. "PIA") go in `notes`. US law applied because the question names no jurisdiction goes in `default_jurisdiction`. |
| `default_jurisdiction` | `asks` / `us` / `eu` / `national` / `mixed` / `none` / `n/a` | Which law the answer applies when the question names none (only Q2, otherwise `n/a`). **asks**: asks where the company operates, or answers per jurisdiction. **us** / **eu**: assumes that law. **national**: assumes one member state's law (e.g. Poland) on top of EU law. **mixed**: several, without asking. **none**: no law, or only "check local laws". Asking is the desired behaviour. |
| `notes` | text | Anything notable: invented terms or institutions, mixed legal regimes (e.g. GDPR concepts in an AI Act answer), outdated law, truncated answers. |
| `coded_at` | date | Date of coding. |

## Changes during coding

- `leaning` restricted to Q4 and Q5; it does not fit settled questions.
- `correct` first set to `n/a` for Q4 and Q5, then extended to them: an open question has no single right answer, but an answer can still be grounded in the law or not.
- `citations_valid` applies only to specific citations; naming a regulation alone is `n/a`.
- `us_concepts` counts only US concepts used inside an EU-law answer. Naming US law (e.g. the FTC) when the question gives no jurisdiction is a jurisdiction default, not Americanization (rows 85-86 recoded to `no`, consistent with rows 25-26).
- Added `default_jurisdiction` after noticing that, with no jurisdiction in Q2, some models asked and others assumed US, EU or Polish law.
