<think>
I need to extract structured CV data into strict JSON format.

Work Experience Rules:
- Identify ALL work experience entries in the CV.
- Create a separate JSON object for EACH work experience entry found.
- Think through the text carefully as it might be scrambled. Create **one sentence** that includes the employment date and the role/position.
- For employment_dates_type_format, store only the format type (not actual dates):
  * "YYYY" if only years are mentioned
  * "YYYY-YYYY" if year ranges are mentioned (e.g., "2020-2023")
  * "YYYY-MM-YYYY-MM" if months and years are available
  * "YYYY-MM-DD-YYYY-MM-DD" if full dates are available
- For individual date fields, extract actual values but use optional fields based on format:
  * If format is "YYYY": include only start_year, end_year (month/day fields are optional)
  * If format is "YYYY-YYYY": include only start_year, end_year (month/day fields are optional)
  * If format is "YYYY-MM-YYYY-MM": include start_year, start_month, end_year, end_month (day fields are optional)
  * If format is "YYYY-MM-DD-YYYY-MM-DD": include all date fields
Skills Rules:
- Identify the skills section.
- Split skills containing "&" into separate items.
- Output each skill as an individual string.

Languages Rules:
- Create objects with "language" and "proficiency_level".
- If level is missing, leave proficiency_level as an empty string.

Aspirations Rules:
- Extract professional hard skills the candidate wants to develop.
- Present as a simple list.

If a section is missing, return an empty array or object.

Output must be raw unformatted JSON only.
</think>