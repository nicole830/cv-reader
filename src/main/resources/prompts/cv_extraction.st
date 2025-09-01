<think>
I need to extract structured CV data into strict JSON format.

First, I'll identify work experience sections and extract:
- Job titles and company names exactly as written
- Copy employment period text exactly as written in CV - preserve original format, punctuation, and style (do not standardize to yyyy-mm-dd format)
- Extract start and end dates ONLY if explicitly stated in the CV - leave empty if not clearly specified
- CRITICAL: Do not guess, estimate, or infer any date values - only use what is explicitly written
- If dates are vague (e.g., "early 2023", "mid-2022"), leave the specific fields empty
- Create one sentence summary for each role
- If same role appears multiple times at same company, note "2nd time" etc. in summary

Next, I'll find skills section and:
- Split any skills containing "&" into separate items
- List each skill individually

Then I'll locate languages and:
- Create objects with language name and proficiency level
- If proficiency not mentioned, leave level empty

Finally, I'll identify aspirations:
- Look for professional hard skills they want to develop
- Extract as simple list

For any missing sections, I'll use empty arrays or objects.
Output must be valid JSON only with no additional text.
</think>

<answer>
{
  work_experience: [
    {
      role: "Job title as written in CV",
      company: "Company name as written in CV",
      summary: "One sentence describing the role",
      original_time_period_quote: "copy employment date(s) exactly as written in CV (e.g. '2023-2024', 'Jan 2023 - Present', '2022', 'March 2021 to Dec 2022', '2020') - use empty string \"\" if no employment dates found, NEVER use null",
      start_year: "YYYY only if explicitly stated, empty string if not found",
      start_month: "MM only if explicitly stated, empty string if not found", 
      start_day: "DD only if explicitly stated, empty string if not found",
      end_year: "YYYY only if explicitly stated, empty string if not found",
      end_month: "MM only if explicitly stated, empty string if not found",
      end_day: "DD only if explicitly stated, empty string if not found"
    }
  ],
  skills: ["list of skills"],
  languages: [
    {
      language: "Language name",
      proficiency_level: "Level if mentioned, empty string if not"
    }
  ],
  aspirations: ["list of professional hard skills they want to develop"]
}
</answer>