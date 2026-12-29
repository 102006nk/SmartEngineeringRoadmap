# Pathfinder Phase 2E.4 — Proposed CSE First-Year Import-Readiness Specification

**Status:** Proposed, reviewable specification only
**Classification:** Not approved, not executable, and not an import migration
**Audit date:** 2026-12-29
**Source documents:** [`VTU_2025_CURRICULUM_AUDIT.md`](./VTU_2025_CURRICULUM_AUDIT.md), [`BRANCH_CURRICULUM_REGISTER.md`](./BRANCH_CURRICULUM_REGISTER.md)

## 1. Purpose and boundary

This document proposes how the verified CSE 2025 first-year curriculum could be represented for a future review/import process. It does not approve an import, execute an import, change database state, change IDs, or create an executable migration.

The proposal is limited to records whose:

- exact VTU course identity is verified;
- CSE applicability is verified; and
- source evidence is sufficient for import-readiness at the source-evidence level.

The existing audit defines `IMPORT_READY` as source-evidence readiness only. It does not authorize database import.

No database connection, SQL execution, migration execution, application code change, configuration change or test change is part of this specification.

## 2. Proposed import-ready set

The proposed set contains 13 records:

- 11 mandatory fixed CSE/common records; and
- 2 optional HSMS language alternatives.

`1BPRJ258` is excluded because the current scheme/index title and course-sheet title conflict.

The 11 fixed records are:

| Local category | Exact VTU code identity | Exact printed title retained | CSE placement/evidence | Proposed semester |
|---|---|---|---|---|
| Mandatory fixed | `1BMATS101` | `CALCULUS AND LINEAR ALGEBRA` | CSE-stream Mathematics I; both cycles S1 | 1 |
| Mandatory fixed | `1BMATS201` | `NUMERICAL METHODS` | CSE-stream Mathematics II; both cycles S2 | 2 |
| Mandatory fixed | `1BPHYS102/202` | `QUANTUM PHYSICS AND APPLICATIONS` | Physics cycle S1 `1BPHYS102`; Chemistry cycle S2 `1BPHYS202` | 1 or 2 according to cycle |
| Mandatory fixed | `1BCHES102/202` | `APPLIED CHEMISTRY FOR SMART SYSTEMS` | Chemistry cycle S1 `1BCHES102`; Physics cycle S2 `1BCHES202` | 1 or 2 according to cycle |
| Mandatory fixed | `1BCEDS103/203` | `Computer Aided Engineering Drawing for CS Stream` | Physics cycle S1 `1BCEDS103`; Chemistry cycle S2 `1BCEDS203` | 1 or 2 according to cycle |
| Mandatory fixed | `1BAIA103/203` | `Introduction to AI and Applications` | `Any Dept`; CSE included; Chemistry S1 / Physics S2 | 1 or 2 according to cycle |
| Mandatory fixed | `1BPLC105B/205B` | `PYTHON PROGRAMMING` | Scheme explicitly `CSE & Allied Dept`; Chemistry S1 / Physics S2 | 1 or 2 according to cycle |
| Mandatory fixed | `1BSKS106/206` | `Soft Skills` | Common Humanities/NCMC; Physics S1 / Chemistry S2 | 1 or 2 according to cycle |
| Mandatory fixed | `1BENG106/206` | `Communication Skills` | Common Humanities; Chemistry S1 / Physics S2 | 1 or 2 according to cycle |
| Mandatory fixed | `1BICO107/207` | `Indian Constitution and Engineering Ethics` | Common Humanities/NCMC; Chemistry S1 / Physics S2 | 1 or 2 according to cycle |
| Mandatory fixed | `1BIDTL158` | `Innovation & Design Thinking Lab` | `Any Dept`; mandatory S1 in both cycles | 1 |

The two optional alternatives are:

| Local category | Exact VTU code | Exact printed title retained | Choice rule |
|---|---|---|---|
| Optional HSMS alternative | `1BKSK109` | `ಸಾಂಸ್ಕೃತಿಕ ಕನ್ನಡ` (`Samskrutika Kannada`) | One language choice; individual eligibility rule unresolved |
| Optional HSMS alternative | `1BKBK109` | `ಬಳಕೆ ಕನ್ನಡ - balake Kannada (Kannada for Usage)` | One language choice; individual eligibility rule unresolved |

The 2 HSMS records are import-ready as alternatives only. They are not mandatory particular courses.

## 3. Excluded categories

### 3.1 `1BPRJ258` project course

Excluded from the proposed import-ready set.

- Current scheme/index title: `Interdisciplinary Project-Based Learning`
- Course-sheet title: `Interdisciplinary Project Work`
- Exact code: `1BPRJ258`
- The course identity code is clear, but the title is ambiguous.

Do not select either title without authoritative VTU evidence.

### 3.2 ESC-I/II alternatives

The 10 exact ESC I/II course codes remain excluded:

- `1BESC104A/204A`
- `1BESC104B/204B`
- `1BESC104C/204C`
- `1BESC104D/204D`
- `1BESC104E/204E`

These are five paired records / ten exact I/II codes. The current first-year scheme lists them as ESC options but does not publish a CSE-specific eligible subset. The general rule says a student must select two courses not belonging to the admitted programme/stream, but that rule alone is not an explicit CSE eligibility list.

Do not assign any of these options to CSE.

### 3.3 PSC/PSCL options

The 22 source-listed PSC/PSCL entries remain excluded:

- 11 source-listed PSC entries / 11 paired PSC course identities / 22 exact PSC I/II codes.
- 11 source-listed PSCL entries / 11 paired PSCL course identities / 22 exact PSCL I/II codes.
- Total: 22 source-listed entries / 22 paired course identities / 44 exact I/II codes.

The current first-year schemes use generic `1Bxxx105x` / `1BxxxL107x` placeholders and do not explicitly map CSE to exact PSC/PSCL codes.

`1BEIT105/205` and `1BPOPL107/207` are exact source-listed candidates only. They are not CSE assignments.

### 3.4 Project-course records

The project-course list contains:

- `1BIDTL158` — mandatory fixed, import-ready.
- `1BPRJ258` — excluded until title resolution.

The project-course list is a category view. `1BIDTL158` and `1BPRJ258` also occur in the mandatory schedule.

## 4. Exact code/title discrepancies to preserve

The proposed specification must preserve source distinctions rather than normalize them.

| Record | Source discrepancy | Proposed handling |
|---|---|---|
| `1BCEDS103/203` | Scheme/index says `CSE stream`; syllabus title says `Computer Aided Engineering Drawing for CS Stream` | Preserve exact syllabus title; retain scheme/index CSE-stream mapping as source metadata |
| `1BENG106/206` | Official URL basename is `1BENGL106.pdf`; printed/scheme code is `1BENG106/206` | Preserve printed code; record filename discrepancy |
| `1BIDTL158` | Scheme/index title `Innovation and Design Thinking Lab (Project-based learning)`; syllabus title `Innovation & Design Thinking Lab` | Preserve exact syllabus title; retain scheme/index title as source metadata |
| `1BPRJ258` | Scheme/index `Interdisciplinary Project-Based Learning`; syllabus `Interdisciplinary Project Work` | Exclude; retain both titles as unresolved |
| `1BESC104E/204E` | Course sheet prints `BESC104E/204E` without leading `1`; current scheme/index prints `1BESC104E/204E` | Excluded ESC option; preserve both code forms and discrepancy |
| `1BESC104A/204A` | Course sheet `BUILDING SCIENCE AND MECHANICS`; scheme/index `Building Sciences & Mechanics` | Excluded ESC option; preserve both titles |
| `1BESC104C/204C` | Course sheet `... and Communication Engineering`; scheme/index `... & Communication Engineering` | Excluded ESC option; preserve both titles |
| `1BKBK109` | Full header `ಬಳಕೆ ಕನ್ನಡ - balake Kannada (Kannada for Usage)`; course-title table field `ಬಳಕೆ ಕನ್ನಡ` | Preserve full printed title; record table-title discrepancy |

## 5. Proposed Pathfinder branch mapping

The existing branch master has:

- `branch_id = 1`
- `branch_code = CSE`
- `branch_name = Computer Science and Engineering`

The proposed CSE first-year mapping uses existing `branch_id = 1`. It does not change the branch ID, code or name.

The existing subject schema is:

- `subject_id` — local auto-increment primary key
- `branch_id` — existing branch FK
- `semester_id` — existing semester FK
- `subject_code` — `varchar(30)`, unique within branch/semester
- `subject_name` — `varchar(150)`
- `credits` — `decimal(3,1)`
- `description` — text

The existing schema has no columns for:

- exact VTU code identity;
- source URL;
- document name;
- PDF page;
- scheme/version;
- evidence status;
- date checked;
- mandatory/optional requirement class;
- option-group membership;
- cycle applicability;
- filename/code discrepancy;
- source-title discrepancy.

Therefore the proposed mapping has two layers:

1. **Existing subject-table mapping** — for a future approved import.
2. **Review/source metadata mapping** — required staging or future schema extension.

The four identity levels must remain distinct:

1. **VTU source course identity** — a source-listed course record, such as `1BPHYS102/202`.
2. **Exact VTU semester-specific course code** — the code used in one cycle/semester placement, such as `1BPHYS102` or `1BPHYS202`.
3. **Pathfinder branch/semester subject placement** — a row for one branch and semester, such as CSE branch 1 / semester 1.
4. **Local `subject_id`** — the existing auto-increment primary key assigned to that placement row.

The exact VTU code is source identity data, not the local `subject_id`. A paired VTU source identity may require two Pathfinder subject placement rows:

- CSE / semester 1 / `1BPHYS102`; and
- CSE / semester 2 / `1BPHYS202`.

Each placement row receives its own local `subject_id`. Source metadata would link both placement rows to the same VTU source identity `1BPHYS102/202`. The metadata key must include the exact source document and paired code identity; placement rows then reference the source identity and exact semester-specific code.

### 5.1 Existing subject-table mapping

For every proposed subject row:

- `branch_id = 1`
- `semester_id = 1` or `2`
- `subject_code` = a new Pathfinder-local stable code
- `subject_name` = exact printed VTU title retained
- `credits` = verified VTU credits
- `description` = brief local description only

Do not use the VTU code directly as the local subject ID. The VTU code is source identity, not proof that it is suitable as a local primary key or local subject code.

The proposed local subject-code format is:

```text
CSE25-1Y-<SEQ>
```

where:

- `CSE25` identifies Pathfinder CSE / VTU 2025 curriculum;
- `1Y` identifies first-year;
- `<SEQ>` is a stable sequence assigned during an approved staging review.

The format must fit `varchar(30)`. Exact sequences are intentionally not assigned in this proposal.

Future local-code allocation requires:

- one stable sequence assigned to one exact VTU source identity;
- a uniqueness scope of branch + semester + local subject code for the existing subject table;
- a separate global/local registry to prevent sequence reuse across source identities;
- paired-course handling that keeps one stable local code for the source identity while allowing separate placement rows;
- collision handling that stops and requires human review;
- no automatic reassignment of an existing sequence or existing local subject code.

The existing subject-table unique key does not make `CSE25-1Y-<SEQ>` globally unique. A future approved registry or staging mapping is required to enforce global sequence uniqueness.

The existing `subject_id` remains auto-increment. A future import must not explicitly insert or overwrite existing `subject_id` values.

For paired I/II VTU codes, one source identity may require one or two Pathfinder subject placement rows. The local subject code must not create a separate row for `102` and `202` unless cycle/semester placement requires separate local subject rows. The exact VTU I/II code pair remains source metadata.

For `1BPHYS102/202`, `1BCHES102/202`, `1BCEDS103/203`, `1BAIA103/203`, `1BPLC105B/205B`, `1BSKS106/206`, `1BENG106/206`, and `1BICO107/207`, the proposed mapping should create cycle-specific placement rows only where the existing schema requires a branch/semester row. The exact source identity remains one paired VTU record.

### 5.2 Required source metadata layer

A future approved import requires a source metadata record for each VTU course identity containing:

- exact VTU code;
- exact printed title;
- scheme/index title, when different;
- filename, when different;
- official URL;
- document name;
- PDF page;
- scheme/version;
- evidence status;
- date checked;
- CSE applicability evidence;
- cycle/semester placement;
- filename/code discrepancy;
- title discrepancy;
- current source-currency note.

The existing subject table cannot hold this metadata. A future approved implementation should use a staging table or future schema extension. This specification does not propose SQL.

## 6. Mandatory fixed versus optional representation

The existing subject table has no requirement-class field. A future approved import cannot safely represent mandatory versus optional using `subject_name`, `description`, or title similarity alone.

### 6.1 Mandatory fixed

Mandatory fixed records should have:

- requirement class: `MANDATORY_FIXED`
- option group: none
- selection count: 1
- CSE applicability: verified

The 11 fixed import-ready records are mandatory fixed.

### 6.2 Optional HSMS alternatives

The 2 HSMS records should have:

- requirement class: `OPTIONAL_ALTERNATIVE`
- option group: `CSE_FIRST_YEAR_HSMS_LANGUAGE`
- selection count: 1
- alternatives: `1BKSK109`, `1BKBK109`
- individual eligibility rule: unresolved

They must not be represented as two mandatory subjects.

### 6.3 ESC-I/II

ESC-I and ESC-II are required selection slots, not optional courses students may omit. Each particular ESC course is an alternative.

A future approved representation should have:

- requirement class: `REQUIRED_SELECTION_SLOT`
- slot: `ESC-I` or `ESC-II`
- option group: `CSE_FIRST_YEAR_ESC_I` / `CSE_FIRST_YEAR_ESC_II`
- selection count: 1 per slot
- alternatives: exact CSE-eligible subset only after official evidence
- two different courses across ESC-I and ESC-II

The current proposal has no CSE-eligible subset. Therefore no ESC alternative is represented as CSE-applicable.

### 6.4 PSC/PSCL

PSC and PSCL are required selection slots for a CSE student, but exact CSE codes are unresolved.

A future approved representation should have:

- requirement class: `REQUIRED_SELECTION_SLOT`
- slot: `PSC` and `PSCL`
- selection count: 1 per slot
- CSE exact code: unresolved
- option group: official CSE-specific subset only after evidence

Do not create a CSE PSC/PSCL subject row from title similarity.

### 6.5 Project course

`1BPRJ258` is a required project-course slot in the schedule but excluded from the proposed import-ready set because title ambiguity remains.

The future representation should remain:

- requirement class: `MANDATORY_FIXED`
- course identity: unresolved title
- import status: excluded

## 7. Duplicate detection

Duplicate detection must use exact source identity, not title similarity.

### 7.1 Exact-code duplicate key

The primary duplicate key is:

```text
source_document_identity + exact VTU source identity + exact VTU semester-specific code + cycle placement
```

For paired I/II codes, the exact VTU source identity is the pair:

```text
1BPHYS102/202
```

Do not split the pair into two identities merely because the current cycle uses `102` or `202`.

The existing subject-table duplicate key remains:

```text
branch_id + semester_id + subject_code
```

This is a placement collision key, not proof that two rows represent the same VTU source identity.

### 7.2 Existing local subject duplicate key

The existing subject table unique key is:

```text
branch_id + semester_id + subject_code
```

The preflight must detect:

- existing local subject code collision;
- existing subject name collision with a different subject code;
- existing exact VTU source identity or exact semester-specific code in source metadata with a different local code;
- existing branch/semester row that uses a representative or illustrative subject.

Representative existing CSE S1/S2 rows may be illustrative and must not be silently replaced.

Existing illustrative CSE S1 subjects currently present in `database.sql`, including `ENG-ENV`, `ENG-WORK`, `ENG-MECH`, `ENG-ELECT`, `ENG-PS`, `ENG-CHEM`, `ENG-PHY`, and `ENG-MATH1`, must not be automatically deleted, replaced, repurposed or relabeled.

If a proposed VTU subject is intended to replace or supplement one of these illustrative rows, the future import must stop and require explicit human reconciliation. The reconciliation decision must preserve existing subject IDs and existing foreign-key references.

### 7.3 Cross-list duplicate check

The preflight must compare exact codes across:

- mandatory fixed records;
- optional HSMS alternatives;
- ESC-I/II records;
- PSC/PSCL records;
- project-course records.

Expected intentional duplicates:

- `1BIDTL158` appears in mandatory fixed and project-course categories.
- `1BPRJ258` appears in mandatory schedule and project-course categories.

No other exact code duplication is expected.

Titles must not be used to merge records.

Subject-title collisions are warnings for human review only. A title collision does not prove that the source identity is duplicate or that an existing subject should be replaced.

## 8. Import preflight checks

A future approved import should stop before write if any check fails.

### 8.1 Source and identity checks

- Exact VTU code is present.
- Exact printed title is present.
- CSE applicability evidence is present.
- Source URL is reachable and official VTU.
- Document name and PDF page are recorded.
- Scheme/version is recorded.
- Evidence status is `IMPORT_READY`.
- Date checked is recorded.
- Source currency against relevant updates is checked.
- `1BPRJ258` is absent from the import-ready set.
- No ESC option is assigned to CSE without official eligibility evidence.
- No PSC/PSCL option is assigned to CSE without official mapping evidence.

### 8.2 Existing database/reference checks

The preflight must query, read-only:

- existing branch `branch_id = 1` and `branch_code = CSE`;
- existing semester IDs for semester 1 and semester 2;
- existing subject rows for branch 1 and semesters 1/2;
- existing local subject-code collisions;
- existing exact source identity mapping;
- existing placement rows for the exact source identity;
- partial-import reconciliation;
- existing subject IDs referenced by:
  - learning resources;
  - roadmap items;
  - study tasks;
  - all other foreign-key references discovered in the actual target schema.

AI generated content, AI quizzes and AI conversations are conditional target-schema references. The preflight must not assume that those tables exist. It must discover all current foreign-key references to `branch_semester_subjects.subject_id` in the actual target schema, including any AI tables that actually exist.

Existing subject IDs must be preserved. Existing referenced subjects must not be deleted, replaced or repurposed.

### 8.3 Write behavior

A future approved import should:

- insert new subjects only;
- use auto-generated `subject_id`;
- preserve existing subject IDs;
- preserve existing branch IDs;
- preserve existing semester IDs;
- never overwrite an existing subject row;
- never delete an existing subject row;
- never silently replace an illustrative/representative row;
- stop for human review on any ambiguous source-to-placement match;
- preserve existing subject IDs after a partial import;
- reconcile partial imports without creating duplicate placement rows;
- never match identity based only on title or description;
- use a transaction with rollback;
- produce a reconciliation report of inserted, skipped and failed rows.

This proposal does not authorize such a write.

Rerun/idempotency requirements:

- A stable exact source identity key is required, such as `source document + exact VTU source identity + exact paired code identity`.
- A rerun must compare that stable key to source metadata/staging records before inserting.
- A partial import must be resumable only from a recorded reconciliation state.
- Existing placement rows must be matched only by exact source identity metadata and exact semester-specific code.
- If source metadata is missing, conflicting or ambiguous, the rerun must stop for human review.
- Title or description similarity is never an identity match.
- Existing subject IDs must never be overwritten, deleted or reassigned.
- A rerun must not create a second placement row for an existing exact source/semester placement.

### 8.4 Reconciliation report

The report should include:

- proposed local subject code;
- exact VTU code;
- exact printed title;
- branch ID;
- semester ID;
- cycle placement;
- requirement class;
- existing subject collision;
- existing subject ID, when matched;
- existing foreign-key references, when matched;
- source URL/page;
- evidence status;
- date checked;
- insert/skip/fail decision;
- reason.

## 9. Required source metadata

Each proposed source record must contain:

| Metadata field | Required value |
|---|---|
| Official URL | Exact VTU URL |
| Document name | Exact PDF filename/document title |
| PDF page | Page number where code/title/details are verified |
| Scheme | Physics or Chemistry cycle, or current CSE scheme |
| Scheme/version | Current inspected version where published |
| Evidence status | `DISCOVERED`, `PAGE_VERIFIED`, `DETAILS_VERIFIED`, `APPLICABILITY_VERIFIED`, `IMPORT_READY`, `INCOMPLETE`, or `AMBIGUOUS` |
| Specification creation date | `2026-12-29` |
| Source evidence last checked date | Exact date per record; audit-derived evidence is `2026-12-28`; the PSC/PSCL source-list count was rechecked on the official VTU landing page on `2026-12-29` |
| Source rechecked date | Only when the official source was actually rechecked in a later review |
| Exact VTU code | Printed code/pair |
| Exact printed title | Printed course title |
| Scheme/index title | Retained when different |
| Filename discrepancy | Exact basename discrepancy |
| CSE applicability evidence | Explicit source evidence or unresolved |
| Cycle/semester placement | Exact cycle and semester |
| Required type | Mandatory fixed, optional alternative, required selection slot, project |
| Credits/hours/assessment | Verified where required; unknown remains unknown |

Missing metadata must remain unknown. It must not be inferred.

## 10. Unresolved decisions requiring official VTU clarification

1. Exact CSE first-year PSC code.
2. Exact CSE first-year PSCL code.
3. Official CSE-specific ESC-I eligible subset.
4. Official CSE-specific ESC-II eligible subset.
5. Authoritative resolution of `1BPRJ258`:
   - `Interdisciplinary Project-Based Learning`, or
   - `Interdisciplinary Project Work`.
6. Which CSE cohort/institution is assigned to Physics cycle versus Chemistry cycle.
7. Individual student eligibility rule for `1BKSK109` versus `1BKBK109`.
8. Whether `1BEIT105/205` is CSE PSC.
9. Whether `1BPOPL107/207` is CSE PSCL.
10. Official CSE eligibility for each ESC option, especially `1BESC104E/204E`.
11. Authoritative resolution of the leading `1` discrepancy for `BESC104E/204E`.
12. Approved local subject-code sequence and local subject-ID allocation policy.
13. Approved future schema extension/staging approach for source metadata and requirement-class representation.

## 11. Proposed review outcome

This proposal is ready for review as a specification, but not for import.

The proposed import-ready set is 13 records:

- 11 mandatory fixed CSE/common records.
- 2 optional HSMS language alternatives.

The proposal excludes:

- `1BPRJ258`.
- all 10 ESC I/II exact codes.
- all 22 PSC/PSCL exact codes.

No unresolved course is assigned to CSE by assumption.
