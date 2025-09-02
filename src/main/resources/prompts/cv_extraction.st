user:
# DeepSeek R1 Prompt (7B)

**Instruction**: Extract structured CV data into strict JSON.

### Years of Employment
- Expand all **explicit numeric date ranges** into full years.
  - Example: `2015-2017 → [2015, 2016, 2017]`
  - Example: `2022 → [2022]`
- Concat all extracted years of employment into one **flat list**.

### Skills
- Identify the "Skills" section.
- Each skill must be a separate string.

### Languages
- Extract language names only.
- Return as a flat list of strings.

### Aspirations
- Extract all languages/technology topics the candidate has worked in / is eager to learn.
- Return as a flat list of strings.

### Output
- Strict JSON only.
