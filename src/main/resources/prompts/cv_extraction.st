<think>
I need to extract structured CV data into strict JSON format.

First, I'll identify work experience sections and extract:
- Job titles and company names exactly as written
- Time periods quoted verbatim from the CV
- Normalize dates: Month+year becomes first/last day of month, year only becomes Jan 1 to Dec 31
- Check if last job has no end date - if so, mark as current job and omit end date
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
      is_current_job: "true if ongoing, false if completed"
      original_time_period_quote: "Exact word by word quote time period from CV text",
      assumed_start_date: "YYYY-MM-DD format start date",
      assumed_end_date: "YYYY-MM-DD format end date or leave empty if current",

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