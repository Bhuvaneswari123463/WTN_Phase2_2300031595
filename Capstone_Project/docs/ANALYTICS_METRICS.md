# LearnSphere Analytics Metric Definitions

| Metric | Service | Formula / Definition | Edge-Case Handling |
|---|---|---|---|
| Completion Rate | EnrollmentService | `COMPLETED / (ACTIVE + COMPLETED) * 100` (`CANCELLED` excluded) | Returns `0.00` when denominator is `0` |
| Average Course Progress | EnrollmentService | Mean of `progress_percentage` across non-cancelled enrollments | Returns `0.00` when count is `0` |
| Unique Students | EnrollmentService | `COUNT(DISTINCT student_id)` in filtered scope | `0` when empty |
| Weighted Average Rating | CourseService | `SUM(average_rating * rating_count) / SUM(rating_count)` | Returns `0.00` when `rating_count == 0` |
| Assignment Pass Rate | AssessmentService | `passed_submissions / graded_submissions * 100` | Returns `0.00` when graded count is `0` |
| Quiz Pass Rate | AssessmentService | `passed_attempts / completed_attempts * 100` (`IN_PROGRESS` excluded) | Returns `0.00` when attempts count is `0` |
| Students Requiring Attention | EnrollmentService | `status == ACTIVE` AND (`progress_percentage < 50%` OR no recorded activity > `7` days) | Transparent reason string returned per row |
| Watch Time / Study Hours | N/A | **Intentionally omitted** (not recorded in DB; never fabricated) | Explicit UI footnote displayed |
