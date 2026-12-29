# Pathfinder Phase 2E.9 — Read-Only Database Preflight Preparation

**Status:** Static/read-only preflight design
**Database modified:** No
**Live SELECT-only inspection:** Unavailable through current tools
**Static source inspected:** `database/database.sql`, `database/migrations/V2__roadmap_scheduling_metadata.sql`, `database/migrations/V13__ai_integration.sql`

## 1. Scope and limitation

This document prepares a future read-only database preflight. It does not connect to a database, execute SELECT, or modify database state.

Current tools do not provide a database connection/credential interface. Therefore:

- live row counts are unavailable;
- live FK reference counts are unavailable;
- live duplicate checks are unavailable;
- live current-schema discovery is unavailable.

The static inspection below is based on:

- `database/database.sql`;
- `database/migrations/V2__roadmap_scheduling_metadata.sql`;
- `database/migrations/V13__ai_integration.sql`.

The current V13 migration is untracked in the worktree. It is inspected only as a static migration artifact, not as proof that the live database has applied it.

## 2. Static table inventory

`database.sql` defines 20 tables:

1. `branch_semester_subjects`
2. `branches`
3. `careers`
4. `learning_resources`
5. `roadmap_items`
6. `roadmaps`
7. `semesters`
8. `skills`
9. `career_skills`
10. `student_profiles`
11. `student_resource_progress`
12. `student_skills`
13. `study_tasks`
14. `users`
15. `study_schedules`
16. `google_identities`
17. `github_identities`
18. `gmail_connections`
19. `auth_sessions`
20. `password_reset_tokens`

Curriculum-related tables:

- `branches`
- `semesters`
- `branch_semester_subjects`
- `careers`
- `skills`
- `career_skills`
- `learning_resources`
- `roadmaps`
- `roadmap_items`
- `student_profiles`
- `student_resource_progress`
- `student_skills`
- `study_tasks`
- `study_schedules`

## 3. Existing branch records

Static `database.sql` branch rows:

| branch_id | branch_code | branch_name |
|---:|---|---|
| 1 | `CSE` | `Computer Science and Engineering` |
| 2 | `IT` | `Information Technology` |
| 3 | `ECE` | `Electronics and Communication Engineering` |
| 4 | `EEE` | `Electrical and Electronics Engineering` |
| 5 | `MECH` | `Mechanical Engineering` |
| 6 | `CIVIL` | `Civil Engineering` |
| 7 | `AIDS` | `Artificial Intelligence and Data Science` |
| 8 | `CSEAI` | `Computer Science and Engineering - AI` |
| 9 | `CHE` | `Chemical Engineering` |
| 10 | `BIOTECH` | `Biotechnology` |
| 11 | `AERO` | `Aerospace Engineering` |
| 12 | `INSTRU` | `Instrumentation Engineering` |

Static constraints:

- `branches.branch_id` primary key.
- `branches.branch_code` unique.
- `branches` auto-increment baseline `AUTO_INCREMENT=13`.

No proposed new branch ID is assumed available.

## 4. Existing semester records

Static `database.sql` semester rows:

| semester_id | semester_number |
|---:|---:|
| 1 | 1 |
| 2 | 2 |
| 3 | 3 |
| 4 | 4 |
| 5 | 5 |
| 6 | 6 |
| 7 | 7 |
| 8 | 8 |

Static constraints:

- `semesters.semester_id` primary key.
- `semesters.semester_number` unique.
- check constraint `semester_number BETWEEN 1 AND 8`.

## 5. Existing subject records

Static `database.sql` subject table:

- `subject_id` int auto-increment primary key.
- `branch_id` FK to `branches.branch_id`.
- `semester_id` FK to `semesters.semester_id`.
- `subject_code varchar(30)`.
- `subject_name varchar(150)`.
- `credits decimal(3,1)`.
- `description text`.
- unique key `(branch_id, semester_id, subject_code)`.

Static baseline subject rows:

- subject IDs 1–96 exist.
- subject IDs 128–137 exist.
- subject IDs 97–127 are absent from the static baseline.
- static subject row count: 106.
- subject auto-increment baseline: 138.

Existing CSE branch 1 / semester 1 rows:

| subject_id | subject_code | subject_name | credits |
|---:|---|---|---:|
| 41 | `ENG-ENV` | `Environmental Studies` | 2.0 |
| 42 | `ENG-WORK` | `Engineering Workshop` | 2.0 |
| 43 | `ENG-MECH` | `Engineering Mechanics` | 3.0 |
| 44 | `ENG-ELECT` | `Basic Electrical Engineering` | 3.0 |
| 45 | `ENG-PS` | `Problem Solving and Programming` | 3.0 |
| 46 | `ENG-CHEM` | `Engineering Chemistry` | 3.0 |
| 47 | `ENG-PHY` | `Engineering Physics` | 3.0 |
| 48 | `ENG-MATH1` | `Engineering Mathematics I` | 4.0 |

These rows are explicitly described as illustrative in the static baseline.

Existing CSE branch 1 / semester 3 rows:

| subject_id | subject_code | subject_name | credits |
|---:|---|---|---:|
| 128 | `CSE-301` | `Data Structures` | 4.0 |
| 129 | `CSE-302` | `Database Management Systems` | 4.0 |

These are also explicitly described as illustrative.

Live row counts and live reference counts are unavailable.

## 6. Foreign-key relationships

Static `database.sql` subject FKs:

| Referencing table | Referencing column | Referenced table/column | Delete behavior in static SQL |
|---|---|---|---|
| `learning_resources` | `subject_id` | `branch_semester_subjects.subject_id` | No explicit ON DELETE |
| `roadmap_items` | `subject_id` | `branch_semester_subjects.subject_id` | No explicit ON DELETE |
| `study_tasks` | `subject_id` | `branch_semester_subjects.subject_id` | No explicit ON DELETE |

Static V2 migration:

- `roadmap_items.subject_id` FK to `branch_semester_subjects.subject_id`.
- This migration may duplicate an existing FK if applied to the database.sql baseline; live schema must be checked.

Static V13 migration:

- `ai_generated_content.subject_id` FK to `branch_semester_subjects.subject_id`, ON DELETE SET NULL.
- `ai_quiz.subject_id` FK to `branch_semester_subjects.subject_id`, ON DELETE SET NULL.
- `ai_conversations.subject_id` FK to `branch_semester_subjects.subject_id`, ON DELETE SET NULL.

V13 is untracked and may not be applied. Live schema discovery is required.

Other static subject references:

- `student_profiles` references `branches.branch_id` and `semesters.semester_id`, not subject_id.
- `student_resource_progress` references resource/user, not subject_id.
- `student_skills` references user/skill, not subject_id.
- `roadmaps` references users, not subject_id.
- `study_schedules` references users, not subject_id.

## 7. Existing student, roadmap and learning-resource references

Static baseline:

- `learning_resources.subject_id` nullable FK.
- `roadmap_items.subject_id` nullable FK.
- `study_tasks.subject_id` nullable FK.
- `student_profiles.branch_id` and `semester_id` are FKs.
- `roadmaps.user_id` FK.
- `study_tasks.user_id`, `roadmap_id`, `roadmap_item_id`, `subject_id` FKs.
- `learning_resources` can be subject-linked or subject-null.
- `roadmap_items` can be subject-linked or subject-null.
- `study_tasks` can be subject-linked or subject-null.

Live reference counts for subject IDs 41–48 and 128–129 are unavailable.

## 8. Unique constraints and indexes

Static subject table:

- primary key `subject_id`.
- unique key `(branch_id, semester_id, subject_code)`.
- index `semester_id`.
- FK `branch_id` to branches.
- FK `semester_id` to semesters.

Static branch:

- primary key `branch_id`.
- unique `branch_code`.

Static semester:

- primary key `semester_id`.
- unique `semester_number`.
- check 1–8.

Static reference indexes:

- learning_resources `subject_id` index.
- roadmap_items `idx_roadmap_items_subject_id`.
- study_tasks `subject_id` index.
- V13 AI tables subject_id indexes.

The current subject table has no:

- exact VTU source identity column;
- exact semester-specific code column;
- source URL/page column;
- evidence status column;
- date checked column;
- requirement-class column;
- option-group column;
- cycle placement column;
- filename/code discrepancy column;
- source-title discrepancy column.

## 9. Duplicate risks

1. Exact VTU source identity is absent from the subject table.
2. Exact VTU code is absent from the subject table.
3. Subject title is not unique.
4. Description is free text and cannot prove source identity.
5. Existing subject code unique key is branch/semester/local code only.
6. A paired VTU source identity may require two placement rows.
7. One source identity could be represented by two local subject IDs if placement rows are separate.
8. A rerun could create duplicate placement rows if exact source metadata is missing.
9. Existing illustrative subject codes are repeated across branches, but branch/semester uniqueness prevents same-branch/semester collision.
10. Subject title collisions are warnings, not duplicate proof.

## 10. Existing illustrative CSE S1 risk

Static subject IDs 41–48 are CSE branch 1 / semester 1 illustrative rows.

Risks:

- automatic replacement could change existing subject IDs/meaning;
- delete/relabel could fail if live FKs reference them;
- FK remapping could alter existing roadmap, learning-resource or study-task behavior;
- application display could show illustrative and VTU records together;
- title similarity could cause incorrect manual mapping.

Live reference counts are unavailable.

## 11. Read-only SELECT-only preflight queries

When live database access becomes available, run only SELECT/read-only queries.

Required query groups:

1. Current schema:
   - table inventory;
   - columns;
   - constraints;
   - indexes;
   - FKs.
2. Branch/semester:
   - branch ID 1 / CSE;
   - semester IDs 1/2;
   - all existing branch rows.
3. Subjects:
   - subject rows for branch 1 / semesters 1/2;
   - subject IDs 41–48;
   - all subject code/name collisions;
   - exact source metadata if a staging table exists.
4. Reference counts:
   - learning_resources subject_id;
   - roadmap_items subject_id;
   - study_tasks subject_id;
   - AI tables subject_id if present;
   - all discovered FKs to branch_semester_subjects.subject_id.
5. Duplicate checks:
   - branch/semester/local code;
   - exact VTU source identity;
   - exact semester-specific code;
   - title collision warnings.
6. Partial import:
   - source metadata/staging rows;
   - placement rows;
   - existing subject IDs;
   - incomplete reconciliation state.

No write query is authorized.

## 12. Future import safety assessment

Eventually importable after approval:

- 11 mandatory fixed course identities.
- 2 optional HSMS alternative identities.

But:

- course identity approval does not approve branch/semester placement;
- cycle-dependent placement requires institution/cohort assignment;
- HSMS eligibility requires official VTU clarification;
- existing illustrative CSE S1 reconciliation requires project-owner decision and FK review.

Must remain excluded while pending:

- `1BPRJ258`.
- 10 ESC exact codes.
- 22 PSC/PSCL source-listed entries.
- `1BEIT105/205` and `1BPOPL107/207` as CSE assignments.
- `1BESC104E/204E` CSE eligibility.

Idempotency requirements:

- stable exact source identity key;
- exact source document + paired source identity + exact semester-specific code;
- source metadata/staging reconciliation;
- existing placement matching by exact source identity metadata;
- no title/description-only match;
- no duplicate placement row for existing exact source/semester placement;
- no overwrite/delete/reassignment of existing subject IDs.

Partial import handling:

- record reconciliation state;
- preserve existing subject IDs;
- resume only from recorded state;
- stop on ambiguity;
- produce inserted/skipped/failed report;
- no automatic replacement of illustrative rows.

Foreign-key handling:

- discover all actual target-schema FKs;
- count references before any future approved reconciliation;
- preserve existing IDs;
- remap only after explicit approval and impact review;
- no automatic delete/relabel/reassignment.

## 13. Unavailable database information

Unavailable through current tools:

- live database host/name/version;
- live table existence;
- live row counts;
- live subject IDs 41–48 reference counts;
- live subject IDs 128–129 reference counts;
- live AI table existence/application;
- live V13 migration application status;
- live duplicate rows;
- live current indexes/constraints;
- live user/student/roadmap/learning-resource references.

Live SELECT-only inspection is required before any future import preflight.
