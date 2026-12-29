# Pathfinder Phase 2E.6 — Human Approval Readiness for VTU 2025 CSE First-Year Curriculum

**Status:** Human decision register; proposal only
**Approval granted:** No
**Scope:** Read-only review of the proposed CSE first-year curriculum
**Source documents:** [`PHASE_2E4_CSE_FIRST_YEAR_IMPORT_READINESS_SPEC.md`](./PHASE_2E4_CSE_FIRST_YEAR_IMPORT_READINESS_SPEC.md), [`VTU_2025_CURRICULUM_AUDIT.md`](./VTU_2025_CURRICULUM_AUDIT.md), [`BRANCH_CURRICULUM_REGISTER.md`](./BRANCH_CURRICULUM_REGISTER.md)

## 1. Executive summary

The proposed import-ready set remains 13 course identities/records:

- 11 mandatory fixed CSE/common records.
- 2 optional HSMS language alternatives.

The 11 mandatory fixed records have verified CSE applicability and source-evidence `IMPORT_READY` status. Their VTU course identity/title is ready for human approval as a proposed curriculum record.

Approval of a VTU course identity/title is separate from approval of the Pathfinder branch/semester placement. The 13 records are course identities/records, not necessarily 13 database placement rows. A paired VTU identity can require one or two Pathfinder placement rows, and each placement row receives its own local `subject_id`.

The 2 HSMS alternatives have verified course identity/title and source-evidence `IMPORT_READY` status as alternatives. They are not mandatory particular subjects. They are not automatically eligible for all CSE students. Their individual eligibility/choice rule is unresolved, so approval of the alternative records can proceed only with a clear scope: the record identity/title is ready, but the student eligibility rule remains pending official VTU clarification.

The following remain outside the 13-record set:

- 10 ESC-I/II exact codes / 5 paired alternatives.
- 22 PSC/PSCL source-listed entries / 22 paired identities / 44 exact I/II codes.
- `1BPRJ258`.

No unresolved PSC, PSCL or ESC option is assigned to CSE.

The existing database baseline contains eight illustrative CSE S1 rows with subject IDs 41–48. These rows must not be automatically deleted, replaced, relabeled or repurposed. The project owner must choose a reconciliation approach after foreign-key impact review.

## 2. Decision labels

- `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` — evidence supports human review/approval of the VTU course identity/title.
- `PENDING_OFFICIAL_VTU_CLARIFICATION — CYCLE_OR_SEMESTER_PLACEMENT` — official VTU clarification is required for the institution/cohort cycle or semester placement.
- `PENDING_OFFICIAL_VTU_CLARIFICATION — ELIGIBILITY` — official VTU clarification is required for eligibility or choice rules.
- `PENDING_PROJECT_OWNER_DECISION — EXISTING_DATA_RECONCILIATION` — project-owner decision is required for existing Pathfinder data reconciliation.
- `PENDING_PROJECT_OWNER_DECISION — PATHFINDER_PLACEMENT` — project-owner approval is required for the Pathfinder branch/semester placement after source placement is known.
- `NOT_READY_FOR_APPROVAL` — required evidence or reconciliation is missing.

These labels describe readiness only. They do not imply that approval has already been granted.

## 3. Record-by-record approval table

### 3.1 Mandatory fixed records

| # | VTU code | Exact printed title | Semester / paired identity | Evidence status | CSE applicability | Source document and page | Course identity/title approval | Pathfinder placement approval | Remaining concern |
|---|---|---|---|---|---|---|---|---|---|
| 1 | `1BMATS101` | `CALCULUS AND LINEAR ALGEBRA` | Both cycles, S1 | `IMPORT_READY` source-evidence | Verified CSE-stream Mathematics I | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BMATS101.pdf#page=1); [Physics mapping p. 2](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=2); [Chemistry mapping p. 2](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=2) | `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` | `PENDING_PROJECT_OWNER_DECISION — PATHFINDER_PLACEMENT` | Existing illustrative CSE S1 row `ENG-MATH1` requires explicit reconciliation |
| 2 | `1BMATS201` | `NUMERICAL METHODS` | Both cycles, S2 | `IMPORT_READY` source-evidence | Verified CSE-stream Mathematics II | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BMATS201.pdf#page=1); [Physics mapping p. 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=6); [Chemistry mapping p. 5](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=5) | `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` | `PENDING_PROJECT_OWNER_DECISION — PATHFINDER_PLACEMENT` | No existing CSE S2 illustrative row is identified in the exact baseline review |
| 3 | `1BPHYS102/202` | `QUANTUM PHYSICS AND APPLICATIONS` | Physics cycle S1 `1BPHYS102`; Chemistry cycle S2 `1BPHYS202` | `IMPORT_READY` source-evidence | Verified CSE stream | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BPHYS102.pdf#page=1); [Physics mapping p. 2](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=2); [Chemistry S2 scheme p. 4](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=4) | `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` | `PENDING_OFFICIAL_VTU_CLARIFICATION — CYCLE_OR_SEMESTER_PLACEMENT` | Institution/cohort cycle assignment remains unresolved |
| 4 | `1BCHES102/202` | `APPLIED CHEMISTRY FOR SMART SYSTEMS` | Chemistry cycle S1 `1BCHES102`; Physics cycle S2 `1BCHES202` | `IMPORT_READY` source-evidence | Verified CSE stream | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BCHES102.pdf#page=1); [Chemistry mapping p. 2](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=2); [Physics S2 mapping p. 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=6) | `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` | `PENDING_OFFICIAL_VTU_CLARIFICATION — CYCLE_OR_SEMESTER_PLACEMENT` | Institution/cohort cycle assignment remains unresolved |
| 5 | `1BCEDS103/203` | `Computer Aided Engineering Drawing for CS Stream` | Physics cycle S1 `1BCEDS103`; Chemistry cycle S2 `1BCEDS203` | `IMPORT_READY` source-evidence | Verified CSE-stream drawing | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BCEDS103.pdf#page=1); [Physics mapping p. 2](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=2); [Chemistry mapping p. 5](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=5) | `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` | `PENDING_OFFICIAL_VTU_CLARIFICATION — CYCLE_OR_SEMESTER_PLACEMENT` | Institution/cohort cycle assignment remains unresolved; exact syllabus title says `CS Stream`; scheme/index says `CSE stream`; preserve both |
| 6 | `1BAIA103/203` | `Introduction to AI and Applications` | Chemistry cycle S1 `1BAIA103`; Physics cycle S2 `1BAIA203` | `IMPORT_READY` source-evidence | Verified `Any Dept`; CSE included | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BAIA103.pdf#page=1); [Chemistry S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=1); [Physics S2 mapping p. 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=6) | `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` | `PENDING_OFFICIAL_VTU_CLARIFICATION — CYCLE_OR_SEMESTER_PLACEMENT` | Institution/cohort cycle assignment remains unresolved; generic syllabus template header is not used as category |
| 7 | `1BPLC105B/205B` | `PYTHON PROGRAMMING` | Chemistry cycle S1 `1BPLC105B`; Physics cycle S2 `1BPLC205B` | `IMPORT_READY` source-evidence | Verified `CSE & Allied Dept` | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BPLC105B.pdf#page=1); [Chemistry mapping p. 2](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=2); [Physics S2 mapping p. 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=6) | `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` | `PENDING_OFFICIAL_VTU_CLARIFICATION — CYCLE_OR_SEMESTER_PLACEMENT` | Institution/cohort cycle assignment remains unresolved; C-programming option is for non-IT programmes and is not the CSE option |
| 8 | `1BSKS106/206` | `Soft Skills` | Physics cycle S1 `1BSKS106`; Chemistry cycle S2 `1BSKS206` | `IMPORT_READY` source-evidence | Verified common Humanities/NCMC | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BSKS106.pdf#page=1); [Physics S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=1); [Chemistry S2 scheme p. 4](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=4) | `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` | `PENDING_OFFICIAL_VTU_CLARIFICATION — CYCLE_OR_SEMESTER_PLACEMENT` | Institution/cohort cycle assignment remains unresolved |
| 9 | `1BENG106/206` | `Communication Skills` | Chemistry cycle S1 `1BENG106`; Physics cycle S2 `1BENG206` | `IMPORT_READY` source-evidence | Verified common Humanities | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BENGL106.pdf#page=1); [Chemistry S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=1); [Physics S2 scheme p. 5](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=5) | `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` | `PENDING_OFFICIAL_VTU_CLARIFICATION — CYCLE_OR_SEMESTER_PLACEMENT` | Institution/cohort cycle assignment remains unresolved; URL basename has extra `L`; printed/scheme code is `1BENG106/206`; preserve filename discrepancy |
| 10 | `1BICO107/207` | `Indian Constitution and Engineering Ethics` | Chemistry cycle S1 `1BICO107`; Physics cycle S2 `1BICO207` | `IMPORT_READY` source-evidence | Verified common Humanities/NCMC | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BICO107.pdf#page=1); [Chemistry S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=1); [Physics S2 scheme p. 5](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=5) | `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` | `PENDING_OFFICIAL_VTU_CLARIFICATION — CYCLE_OR_SEMESTER_PLACEMENT` | Institution/cohort cycle assignment remains unresolved |
| 11 | `1BIDTL158` | `Innovation & Design Thinking Lab` | Both cycles, S1 | `IMPORT_READY` source-evidence | Verified `Any Dept`; mandatory S1 | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BIDTL158.pdf#page=1); [Physics S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=1); [Chemistry S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=1) | `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` | `PENDING_PROJECT_OWNER_DECISION — PATHFINDER_PLACEMENT` | Scheme/index title differs: `Innovation and Design Thinking Lab (Project-based learning)`; preserve both |

### 3.2 Optional HSMS alternatives

| # | VTU code | Exact printed title | Semester / paired identity | Evidence status | CSE applicability | Source document and page | Course identity/title approval | Eligibility approval | Pathfinder placement approval | Remaining concern |
|---|---|---|---|---|---|---|---|---|---|---|
| 12 | `1BKSK109` | `ಸಾಂಸ್ಕೃತಿಕ ಕನ್ನಡ` (`Samskrutika Kannada`) | Physics cycle S1 or Chemistry cycle S2; one language choice | `IMPORT_READY` as an alternative | Verified common HSMS; CSE applicability established at cycle level | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BKSK109.pdf#page=1); [Physics S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=1); [Chemistry S2 scheme p. 4](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=4) | `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` | `PENDING_OFFICIAL_VTU_CLARIFICATION — ELIGIBILITY` | `PENDING_OFFICIAL_VTU_CLARIFICATION — CYCLE_OR_SEMESTER_PLACEMENT` | Optional alternative only; do not imply all CSE students are automatically eligible |
| 13 | `1BKBK109` | `ಬಳಕೆ ಕನ್ನಡ - balake Kannada (Kannada for Usage)` | Physics cycle S1 or Chemistry cycle S2; one language choice | `IMPORT_READY` as an alternative | Verified common HSMS; CSE applicability established at cycle level | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BKBK109.pdf#page=1); [Physics S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=1); [Chemistry S2 scheme p. 4](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=4) | `READY_FOR_HUMAN_APPROVAL — COURSE_IDENTITY` | `PENDING_OFFICIAL_VTU_CLARIFICATION — ELIGIBILITY` | `PENDING_OFFICIAL_VTU_CLARIFICATION — CYCLE_OR_SEMESTER_PLACEMENT` | Optional alternative only; do not imply all CSE students are automatically eligible; full header vs table-title field differs |

The 2 HSMS records must remain alternatives. They must not be represented as two mandatory subjects.

## 4. Unresolved VTU curriculum questions

| Question | Evidence currently available | Missing evidence | Official VTU clarification needed? | Decision label |
|---|---|---|---|---|
| Exact CSE first-year PSC code | Cycle schedules contain generic `1Bxxx105x`; general rule says PSC corresponds to admitted programme; official index lists 11 PSC entries | Exact CSE-to-PSC code mapping | Yes | `PENDING_OFFICIAL_VTU_CLARIFICATION` |
| Exact CSE first-year PSCL code | Cycle schedules contain generic `1BxxxL107x`; general rule says PSCL corresponds to admitted programme; official index lists 11 PSCL entries | Exact CSE-to-PSCL code mapping | Yes | `PENDING_OFFICIAL_VTU_CLARIFICATION` |
| CSE-specific ESC-I eligible subset | Five ESC-I/II pairs are listed; general rule says select two courses not belonging to admitted programme/stream | Explicit CSE subset or authoritative CSE eligibility rule | Yes | `PENDING_OFFICIAL_VTU_CLARIFICATION` |
| CSE-specific ESC-II eligible subset | Same general rule and five pairs; no CSE subset published | Explicit CSE subset or authoritative CSE eligibility rule | Yes | `PENDING_OFFICIAL_VTU_CLARIFICATION` |
| `1BPRJ258` title | Scheme/index `Interdisciplinary Project-Based Learning`; course sheet `Interdisciplinary Project Work`; code `1BPRJ258` is clear | Approved correction/final title authority | Yes | `PENDING_OFFICIAL_VTU_CLARIFICATION` |
| Physics-cycle versus Chemistry-cycle assignment | Both cycle documents list CSE; each cycle schedules a different semester order | Which CSE cohort/institution uses which cycle | Yes | `PENDING_OFFICIAL_VTU_CLARIFICATION` |
| HSMS language eligibility rules | Both language sheets are listed as one choice; individual rule is not stated | Who may select which language and under what conditions; do not assume all CSE students are eligible for either | Yes | `PENDING_OFFICIAL_VTU_CLARIFICATION — ELIGIBILITY` |
| `1BEIT105/205` applicability | Exact source-listed PSC entry; course sheet confirms code/title/details; no CSE mapping | Official CSE PSC mapping | Yes | `PENDING_OFFICIAL_VTU_CLARIFICATION` |
| `1BPOPL107/207` applicability | Exact source-listed PSCL entry; course sheet confirms code/title/details; no CSE mapping | Official CSE PSCL mapping | Yes | `PENDING_OFFICIAL_VTU_CLARIFICATION` |
| `BESC104E/204E` leading-code discrepancy | Course sheet prints `BESC104E/204E`; current scheme/index prints `1BESC104E/204E`; filename is `1BESC104E.pdf` | Authoritative code correction/clarification | Yes | `PENDING_OFFICIAL_VTU_CLARIFICATION` |

The 10 ESC exact codes remain unresolved alternatives. The 22 PSC/PSCL source-listed entries remain unresolved options. No title similarity or programming similarity is sufficient to assign CSE eligibility.

## 5. Existing illustrative CSE S1 data decisions

The exact baseline contains eight CSE branch 1 / semester 1 illustrative rows:

| Subject ID | Subject code | Subject name | Credits | Description |
|---|---|---|---|---|
| 41 | `ENG-ENV` | `Environmental Studies` | 2.0 | Illustrative environmental engineering and sustainability subject |
| 42 | `ENG-WORK` | `Engineering Workshop` | 2.0 | Illustrative workshop and practical skills subject |
| 43 | `ENG-MECH` | `Engineering Mechanics` | 3.0 | Illustrative introductory mechanics subject |
| 44 | `ENG-ELECT` | `Basic Electrical Engineering` | 3.0 | Illustrative introductory electrical engineering subject |
| 45 | `ENG-PS` | `Problem Solving and Programming` | 3.0 | Introductory programming and problem-solving subject |
| 46 | `ENG-CHEM` | `Engineering Chemistry` | 3.0 | Illustrative engineering chemistry subject |
| 47 | `ENG-PHY` | `Engineering Physics` | 3.0 | Illustrative engineering physics subject |
| 48 | `ENG-MATH1` | `Engineering Mathematics I` | 4.0 | Illustrative first-year engineering mathematics subject |

### 5.1 Approach A — Keep illustrative rows unchanged now; add VTU records alongside later

Impact:

- Preserves all existing subject IDs and existing FKs.
- Creates additional CSE S1/S2 subject placements.
- Existing application behavior may continue to see illustrative rows.
- The project owner must decide whether both sets should appear to users or whether one set should be filtered.
- Duplicate-looking titles may remain, such as illustrative `Engineering Mathematics I` and VTU `CALCULUS AND LINEAR ALGEBRA`.

Immediate safe decision: keep all eight illustrative rows unchanged. This preserves existing IDs and FKs.

Adding VTU records alongside them is a separate future decision that requires an application display/filtering decision. It must not be conflated with the immediate safe decision to keep existing rows unchanged.

### 5.2 Approach B — Require manual mapping between illustrative and VTU subjects

Impact:

- Preserves existing IDs.
- Requires a project-owner mapping decision for each illustrative row.
- A mapping may be one-to-one, one-to-many, or no mapping.
- Existing FKs remain attached to the illustrative subject IDs until explicitly remapped.
- Manual mapping does not prove curriculum equivalence.
- It may require a source metadata/staging record to document the mapping.

Safest when the project owner wants to preserve existing rows but reconcile curriculum meaning. It requires explicit human review.

### 5.3 Approach C — Retire or replace an illustrative row

Impact:

- Could remove or relabel an existing subject.
- Existing FKs to the subject ID may break or require remapping.
- Existing roadmap items, learning resources, study tasks and other references may be affected.
- Existing subject IDs could be repurposed or reassigned.
- A replacement could silently change the meaning of existing application data.

Not safe as an automatic operation. Only explicit approval plus complete foreign-key impact review could authorize a future approved reconciliation.

### 5.4 Recommended approval process

The safest process is:

1. Immediate safe decision: keep all eight illustrative rows unchanged.
2. Require explicit project-owner reconciliation decisions.
3. Review every existing FK to subject IDs 41–48.
4. If VTU records are added alongside, make a separate application display/filtering decision.
5. Do not delete, replace, relabel or repurpose any illustrative row without explicit approval.
6. If a future approved replacement is chosen, preserve an audit trail and remap FKs only after impact review.

Decision label: `PENDING_PROJECT_OWNER_DECISION — EXISTING_DATA_RECONCILIATION`.

## 6. Identity and import-readiness safeguards

### 6.1 Identity distinctions

- **VTU source course identity:** source-listed course record, such as `1BPHYS102/202`.
- **Exact VTU semester-specific code:** code used in one cycle/semester placement, such as `1BPHYS102` or `1BPHYS202`.
- **Pathfinder branch/semester subject placement:** CSE branch 1 / semester 1 or 2 placement row.
- **Local `subject_id`:** existing auto-increment primary key assigned to that placement row.

One paired VTU source identity may require two Pathfinder placement rows. Each placement row receives its own local `subject_id`. Source metadata must link both placement rows to the same source identity.

### 6.2 Local subject-code allocation

The proposed format `CSE25-1Y-<SEQ>` is compatible with `varchar(30)`, but exact sequence allocation remains unresolved.

Required safeguards:

- stable sequence assigned to one exact VTU source identity;
- global/local registry prevents sequence reuse;
- existing subject-table uniqueness `(branch_id, semester_id, subject_code)` is enforced;
- paired-course handling keeps one source identity while permitting separate placement rows;
- collision stops for human review;
- no automatic reassignment;
- no use of VTU code as local `subject_id`.

### 6.3 Source metadata

The current `branch_semester_subjects` schema has no columns for:

- exact VTU source identity;
- exact semester-specific code;
- official URL;
- document name;
- PDF page;
- scheme/version;
- evidence status;
- date checked;
- requirement class;
- option group;
- cycle placement;
- filename/code discrepancy;
- source-title discrepancy.

The current schema cannot adequately represent source metadata or requirement class. A future approved staging table or schema extension is required. This register does not propose SQL or migration.

### 6.4 Duplicate checks

Future duplicate checks must use exact source identity and exact semester-specific code. Title similarity is a warning only.

The existing subject-table unique key `(branch_id, semester_id, subject_code)` is a placement collision key, not proof of VTU source identity.

### 6.5 Foreign-key discovery

Future preflight must discover all current foreign-key references to `branch_semester_subjects.subject_id` in the actual target schema.

AI generated content, AI quizzes and AI conversations are conditional target-schema references. They must not be assumed.

The exact baseline review confirms subject FKs in:

- learning resources;
- roadmap items;
- study tasks.

Other actual target-schema FKs must be discovered dynamically/read-only.

### 6.6 Rerun/idempotency

Future rerun behavior requires:

- stable exact source identity key;
- source metadata/staging reconciliation;
- partial-import recorded state;
- existing placement matching by exact source identity + exact semester-specific code;
- ambiguity stops for human review;
- no title/description-only identity match;
- no overwrite/delete/reassignment of existing subject IDs;
- no duplicate placement row for an existing exact source/semester placement.

No database or import safety is established beyond static inspection.

## 7. Project-owner decision checklist

### Record approval

- [ ] Approve the 11 mandatory fixed record identities/titles for human review.
- [ ] Approve `1BKSK109` as an optional HSMS alternative.
- [ ] Approve `1BKBK109` as an optional HSMS alternative.
- [ ] Confirm that the 2 HSMS alternatives are not mandatory particular subjects.
- [ ] Confirm that `1BPRJ258` remains excluded.
- [ ] Confirm that unresolved ESC options remain excluded from CSE.
- [ ] Confirm that unresolved PSC/PSCL options remain excluded from CSE.

### Official VTU clarification

- [ ] Obtain exact CSE first-year PSC code.
- [ ] Obtain exact CSE first-year PSCL code.
- [ ] Obtain CSE-specific ESC-I eligible subset.
- [ ] Obtain CSE-specific ESC-II eligible subset.
- [ ] Resolve `1BPRJ258` title.
- [ ] Resolve Physics-cycle versus Chemistry-cycle assignment.
- [ ] Resolve HSMS individual eligibility rules.
- [ ] Resolve `1BEIT105/205` CSE applicability.
- [ ] Resolve `1BPOPL107/207` CSE applicability.
- [ ] Resolve `BESC104E/204E` leading-code discrepancy.

### Existing Pathfinder data

- [ ] Keep illustrative rows and add VTU records alongside.
- [ ] Require manual mapping between illustrative and VTU subjects.
- [ ] Consider future approved retirement/replacement only after FK impact review.
- [ ] Confirm no existing subject ID will be deleted, reassigned or repurposed automatically.

### Identity/import safeguards

- [ ] Approve local subject-code sequence allocation.
- [ ] Approve paired-course source identity handling.
- [ ] Approve source metadata/staging approach.
- [ ] Approve exact source identity duplicate key.
- [ ] Approve dynamic FK discovery.
- [ ] Approve rerun/idempotency and partial-import reconciliation rules.
- [ ] Approve title-collision warning behavior.

## 8. Final recommendation

**Final recommendation:** The 11 mandatory fixed records are ready for human approval of their VTU course identity/title. Their Pathfinder branch/semester placement approval remains separate. Cycle-dependent records remain pending official VTU clarification for institution/cohort cycle or semester placement.

The 2 HSMS alternatives are ready for human approval only as alternative record identities/titles. They are not automatically eligible for all CSE students. Their individual eligibility rule remains pending official VTU clarification.

The project owner should not approve:

- any unresolved ESC option as CSE-eligible;
- any unresolved PSC/PSCL option as CSE-specific;
- `1BPRJ258` with either title;
- automatic replacement of existing illustrative CSE S1 subjects.

The safest next step is a human decision meeting that separates:

1. VTU course identity/title approval;
2. Pathfinder branch/semester placement approval;
3. official VTU clarification;
4. existing Pathfinder data reconciliation;
5. future approved import design.

No implementation or curriculum import should proceed from this register.
