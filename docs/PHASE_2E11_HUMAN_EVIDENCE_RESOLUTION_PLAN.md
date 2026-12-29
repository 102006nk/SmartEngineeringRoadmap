# Pathfinder Phase 2E.11 — Human Evidence Resolution Plan

**Status:** Evidence-resolution preparation only
**Approval granted:** No
**Import granted:** No
**Current gate:** `BLOCKED — INSUFFICIENT EVIDENCE`

## 1. Phase objective

This plan prepares a controlled process for obtaining missing official VTU evidence, institutional confirmations and authorized Pathfinder project decisions for the 63 Phase 2E.7 decision IDs.

It does not approve any decision, resolve any contradiction, authorize curriculum import, modify the database, create migrations or change application code.

## 2. Current blocked gate status

Phase 2E.10 concluded:

`BLOCKED — INSUFFICIENT EVIDENCE`

The Phase 2E.7 register contains 63 pending decisions:

- 63 pending.
- 0 approved.
- 0 rejected.
- 0 deferred.
- No authorized reviewer is identified.
- No explicit human approval evidence is documented.

The current evidence review classified:

| Classification | Count |
|---|---:|
| `OFFICIAL_VTU_EVIDENCE` | 14 |
| `INSTITUTIONAL_CONFIRMATION` | 0 |
| `AUTHORIZED_PROJECT_DECISION` | 0 |
| `INTERNAL_REFERENCE_ONLY` | 17 |
| `MISSING` | 27 |
| `CONFLICTING` | 5 |
| `NOT_APPLICABLE_WITH_JUSTIFICATION` | 0 |

## 3. Documents reviewed

- [`VTU_2025_CURRICULUM_AUDIT.md`](./VTU_2025_CURRICULUM_AUDIT.md)
- [`BRANCH_CURRICULUM_REGISTER.md`](./BRANCH_CURRICULUM_REGISTER.md)
- [`PHASE_2E4_CSE_FIRST_YEAR_IMPORT_READINESS_SPEC.md`](./PHASE_2E4_CSE_FIRST_YEAR_IMPORT_READINESS_SPEC.md)
- [`PHASE_2E6_HUMAN_APPROVAL_READINESS.md`](./PHASE_2E6_HUMAN_APPROVAL_READINESS.md)
- [`PHASE_2E7_HUMAN_DECISION_REGISTER.md`](./PHASE_2E7_HUMAN_DECISION_REGISTER.md)
- [`PHASE_2E9_APPROVAL_EVIDENCE_CHECKLIST.md`](./PHASE_2E9_APPROVAL_EVIDENCE_CHECKLIST.md)
- [`PHASE_2E9_READ_ONLY_DATABASE_PREFLIGHT.md`](./PHASE_2E9_READ_ONLY_DATABASE_PREFLIGHT.md)
- [`PHASE_2E10_EVIDENCE_REVIEW_AND_IMPORT_GATE.md`](./PHASE_2E10_EVIDENCE_REVIEW_AND_IMPORT_GATE.md)

## 4. Evidence classification definitions

- `OFFICIAL_VTU_EVIDENCE` — traceable official VTU document/source establishes the stated fact.
- `INSTITUTIONAL_CONFIRMATION` — authorized institution record confirms cohort/cycle or institutional applicability.
- `AUTHORIZED_PROJECT_DECISION` — identified authorized project reviewer explicitly recorded a decision.
- `INTERNAL_REFERENCE_ONLY` — internal audit/spec/register/reference supports a proposal but is not official VTU evidence or human approval.
- `MISSING` — required evidence is absent.
- `CONFLICTING` — evidence conflicts and the affected decision remains blocked.
- `NOT_APPLICABLE_WITH_JUSTIFICATION` — a documented reason establishes that the decision is not applicable.

Internal documents are not official VTU evidence. A verbal statement without traceable written confirmation is not documented approval.

## 5. Complete 63-ID evidence-resolution matrix

| Decision ID | Category | Exact unresolved question | Current evidence classification | Evidence required | Acceptable evidence source | Responsible role | VTU confirmation required? | Institutional confirmation required? | Authorized project decision required? | Reviewer decision pending? | Next action |
|---|---|---|---|---|---|---|---|---|---|---|---|
| D-C01 | Course identity/title | Approve exact VTU identity/title `1BMATS101` / `CALCULUS AND LINEAR ALGEBRA`? | `OFFICIAL_VTU_EVIDENCE` | Official syllabus p. 1 and CSE-stream mapping evidence | Official VTU syllabus/scheme | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Review official evidence; record reviewer name/date/decision |
| D-C02 | Course identity/title | Approve exact VTU identity/title `1BMATS201` / `NUMERICAL METHODS`? | `OFFICIAL_VTU_EVIDENCE` | Official syllabus p. 1 and CSE-stream mapping evidence | Official VTU syllabus/scheme | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Review official evidence; record reviewer name/date/decision |
| D-C03 | Course identity/title | Approve paired identity/title `1BPHYS102/202` / `QUANTUM PHYSICS AND APPLICATIONS`? | `OFFICIAL_VTU_EVIDENCE` | Official syllabus p. 1 and Physics/Chemistry mapping evidence | Official VTU syllabus/scheme | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Review paired identity/title; record separate placement decision later |
| D-C04 | Course identity/title | Approve paired identity/title `1BCHES102/202` / `APPLIED CHEMISTRY FOR SMART SYSTEMS`? | `OFFICIAL_VTU_EVIDENCE` | Official syllabus p. 1 and Chemistry/Physics mapping evidence | Official VTU syllabus/scheme | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Review paired identity/title; record separate placement decision later |
| D-C05 | Course identity/title | Approve exact title `Computer Aided Engineering Drawing for CS Stream` and preserve `CS Stream`/`CSE stream` discrepancy? | `CONFLICTING` | Official clarification resolving title/form discrepancy | Official VTU correction/circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Obtain official title clarification; then record reviewer decision |
| D-C06 | Course identity/title | Approve paired identity/title `1BAIA103/203` / `Introduction to AI and Applications`? | `OFFICIAL_VTU_EVIDENCE` | Official syllabus p. 1 and cycle mapping evidence | Official VTU syllabus/scheme | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Review identity/title; record separate placement decision later |
| D-C07 | Course identity/title | Approve paired identity/title `1BPLC105B/205B` / `PYTHON PROGRAMMING`? | `OFFICIAL_VTU_EVIDENCE` | Official syllabus p. 1 and CSE & Allied mapping evidence | Official VTU syllabus/scheme | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Review identity/title; record separate placement decision later |
| D-C08 | Course identity/title | Approve paired identity/title `1BSKS106/206` / `Soft Skills`? | `OFFICIAL_VTU_EVIDENCE` | Official syllabus p. 1 and common cycle evidence | Official VTU syllabus/scheme | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Review identity/title; record separate placement decision later |
| D-C09 | Course identity/title | Approve exact code/title `1BENG106/206` / `Communication Skills` and preserve filename `1BENGL106.pdf` discrepancy? | `OFFICIAL_VTU_EVIDENCE` | Official syllabus p. 1, scheme code and filename discrepancy evidence | Official VTU syllabus/scheme | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Review exact code/title and filename discrepancy |
| D-C10 | Course identity/title | Approve paired identity/title `1BICO107/207` / `Indian Constitution and Engineering Ethics`? | `OFFICIAL_VTU_EVIDENCE` | Official syllabus p. 1 and common cycle evidence | Official VTU syllabus/scheme | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Review identity/title; record separate placement decision later |
| D-C11 | Course identity/title | Approve exact printed title `Innovation & Design Thinking Lab` and preserve scheme/index title discrepancy? | `CONFLICTING` | Official clarification resolving syllabus vs scheme/index title | Official VTU correction/circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Obtain official title clarification; then record reviewer decision |
| D-C12 | Course identity/title | Approve alternative identity/title `1BKSK109` / `ಸಾಂಸ್ಕೃತಿಕ ಕನ್ನಡ` (`Samskrutika Kannada`) as optional? | `OFFICIAL_VTU_EVIDENCE` | Official syllabus p. 1 and HSMS option evidence | Official VTU syllabus/scheme | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Approve identity/title only; eligibility and placement remain separate |
| D-C13 | Course identity/title | Approve exact title/form `1BKBK109` / `ಬಳಕೆ ಕನ್ನಡ - balake Kannada (Kannada for Usage)` and preserve full header/table-title discrepancy? | `CONFLICTING` | Official clarification resolving exact title/form | Official VTU correction/circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Obtain official title/form clarification; then record reviewer decision |
| D-P01 | Pathfinder placement | Approve CSE branch 1 / semester 1 placement for `1BMATS101`? | `OFFICIAL_VTU_EVIDENCE` | Source placement both cycles S1; existing illustrative reconciliation evidence | Official VTU scheme + project-owner decision | Authorized Pathfinder project owner | No | No | Yes | Yes | Record separate placement approval; reconcile existing `ENG-MATH1` |
| D-P02 | Pathfinder placement | Approve CSE branch 1 / semester 2 placement for `1BMATS201`? | `OFFICIAL_VTU_EVIDENCE` | Source placement both cycles S2 | Official VTU scheme + project-owner decision | Authorized Pathfinder project owner | No | No | Yes | Yes | Record separate placement approval |
| D-P03 | Pathfinder placement | Which exact code/semester applies to the institution/cohort: `1BPHYS102` Physics S1 or `1BPHYS202` Chemistry S2? | `MISSING` | Institution/cohort cycle assignment evidence | Institution-issued confirmation or official VTU clarification | Institution curriculum coordinator + authorized VTU reviewer | Yes | Yes | Yes | Yes | Request cohort/cycle confirmation; then approve selected placement |
| D-P04 | Pathfinder placement | Which exact code/semester applies: `1BCHES102` Chemistry S1 or `1BCHES202` Physics S2? | `MISSING` | Institution/cohort cycle assignment evidence | Institution-issued confirmation or official VTU clarification | Institution curriculum coordinator + authorized VTU reviewer | Yes | Yes | Yes | Yes | Request cohort/cycle confirmation; then approve selected placement |
| D-P05 | Pathfinder placement | Which exact code/semester applies: `1BCEDS103` Physics S1 or `1BCEDS203` Chemistry S2? | `MISSING` | Institution/cohort cycle assignment evidence | Institution-issued confirmation or official VTU clarification | Institution curriculum coordinator + authorized VTU reviewer | Yes | Yes | Yes | Yes | Request cohort/cycle confirmation; then approve selected placement |
| D-P06 | Pathfinder placement | Which exact code/semester applies: `1BAIA103` Chemistry S1 or `1BAIA203` Physics S2? | `MISSING` | Institution/cohort cycle assignment evidence | Institution-issued confirmation or official VTU clarification | Institution curriculum coordinator + authorized VTU reviewer | Yes | Yes | Yes | Yes | Request cohort/cycle confirmation; then approve selected placement |
| D-P07 | Pathfinder placement | Which exact code/semester applies: `1BPLC105B` Chemistry S1 or `1BPLC205B` Physics S2? | `MISSING` | Institution/cohort cycle assignment evidence | Institution-issued confirmation or official VTU clarification | Institution curriculum coordinator + authorized VTU reviewer | Yes | Yes | Yes | Yes | Request cohort/cycle confirmation; then approve selected placement |
| D-P08 | Pathfinder placement | Which exact code/semester applies: `1BSKS106` Physics S1 or `1BSKS206` Chemistry S2? | `MISSING` | Institution/cohort cycle assignment evidence | Institution-issued confirmation or official VTU clarification | Institution curriculum coordinator + authorized VTU reviewer | Yes | Yes | Yes | Yes | Request cohort/cycle confirmation; then approve selected placement |
| D-P09 | Pathfinder placement | Which exact code/semester applies: `1BENG106` Chemistry S1 or `1BENG206` Physics S2? | `MISSING` | Institution/cohort cycle assignment evidence | Institution-issued confirmation or official VTU clarification | Institution curriculum coordinator + authorized VTU reviewer | Yes | Yes | Yes | Yes | Request cohort/cycle confirmation; then approve selected placement |
| D-P10 | Pathfinder placement | Which exact code/semester applies: `1BICO107` Chemistry S1 or `1BICO207` Physics S2? | `MISSING` | Institution/cohort cycle assignment evidence | Institution-issued confirmation or official VTU clarification | Institution curriculum coordinator + authorized VTU reviewer | Yes | Yes | Yes | Yes | Request cohort/cycle confirmation; then approve selected placement |
| D-P11 | Pathfinder placement | Approve CSE branch 1 / semester 1 placement for `1BIDTL158`? | `OFFICIAL_VTU_EVIDENCE` | Source placement both cycles S1; existing illustrative reconciliation evidence | Official VTU scheme + project-owner decision | Authorized Pathfinder project owner | No | No | Yes | Yes | Record placement approval; reconcile existing subject references |
| D-P12 | Pathfinder placement | Which cycle/semester applies to `1BKSK109` for the institution/cohort? | `MISSING` | Institution/cohort cycle assignment evidence | Institution-issued confirmation or official VTU clarification | Institution curriculum coordinator + authorized VTU reviewer | Yes | Yes | Yes | Yes | Request cycle/semester confirmation; then approve placement |
| D-P13 | Pathfinder placement | Which cycle/semester applies to `1BKBK109` for the institution/cohort? | `MISSING` | Institution/cohort cycle assignment evidence | Institution-issued confirmation or official VTU clarification | Institution curriculum coordinator + authorized VTU reviewer | Yes | Yes | Yes | Yes | Request cycle/semester confirmation; then approve placement |
| D-H01 | HSMS eligibility | Who may choose/select `1BKSK109` and under what conditions? | `MISSING` | Official eligibility rule | Official VTU circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request official eligibility clarification |
| D-H02 | HSMS eligibility | Who may choose/select `1BKBK109` and under what conditions? | `MISSING` | Official eligibility rule | Official VTU circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request official eligibility clarification |
| D-PSC01 | PSC mapping | What is the exact CSE first-year PSC code and title? | `MISSING` | Official CSE-to-PSC mapping | Official VTU CSE first-year mapping/circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request exact CSE PSC code/title |
| D-PSC02 | PSCL mapping | What is the exact CSE first-year PSCL code and title? | `MISSING` | Official CSE-to-PSCL mapping | Official VTU CSE first-year mapping/circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request exact CSE PSCL code/title |
| D-PSC03 | PSC/PSCL count | Confirm current official index count: 11 PSC + 11 PSCL entries, 22 paired identities, 44 exact I/II codes? | `OFFICIAL_VTU_EVIDENCE` | Current official VTU landing page source inventory | Official VTU landing page | Authorized curriculum reviewer | Yes | No | Yes | Yes | Record reviewer confirmation; count is not CSE applicability |
| D-ESC01 | ESC eligibility | What is the exact CSE-specific ESC-I eligible subset? | `MISSING` | Official CSE-specific ESC-I list | Official VTU circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request official CSE ESC-I subset |
| D-ESC02 | ESC eligibility | What is the exact CSE-specific ESC-II eligible subset? | `MISSING` | Official CSE-specific ESC-II list | Official VTU circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request official CSE ESC-II subset |
| D-ESC03 | ESC eligibility | Is `1BESC104A/204A` eligible for CSE ESC-I/II selection? | `MISSING` | Official CSE eligibility evidence | Official VTU clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request CSE eligibility confirmation |
| D-ESC04 | ESC eligibility | Is `1BESC104B/204B` eligible for CSE ESC-I/II selection? | `MISSING` | Official CSE eligibility evidence | Official VTU clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request CSE eligibility confirmation |
| D-ESC05 | ESC eligibility | Is `1BESC104C/204C` eligible for CSE ESC-I/II selection? | `MISSING` | Official CSE eligibility evidence | Official VTU clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request CSE eligibility confirmation |
| D-ESC06 | ESC eligibility | Is `1BESC104D/204D` eligible for CSE ESC-I/II selection? | `MISSING` | Official CSE eligibility evidence | Official VTU clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request CSE eligibility confirmation |
| D-ESC07 | ESC eligibility/code | Is `1BESC104E/204E` eligible for CSE and what is authoritative code form? | `CONFLICTING` | Official CSE eligibility evidence + code clarification | Official VTU clarification/correction | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request CSE eligibility and code-form clarification |
| D-PRJ01 | Project title | What is official title/applicability of `1BPRJ258`? | `CONFLICTING` | Approved corrected syllabus/final scheme/circular/clarification | Official VTU correction/circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request official final title and applicability |
| D-CYCLE01 | Cycle assignment | Which cycle applies to the relevant CSE cohort/institution? | `MISSING` | Institution/cohort cycle assignment evidence | Institution-issued confirmation or official VTU clarification | Institution curriculum coordinator + authorized VTU reviewer | Yes | Yes | Yes | Yes | Request written cohort/cycle confirmation |
| D-I105 | Candidate PSC applicability | Is `1BEIT105` CSE PSC applicability? | `MISSING` | Official CSE PSC mapping | Official VTU CSE first-year mapping/circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request official CSE applicability confirmation |
| D-I205 | Candidate PSC applicability | Is `1BEIT205` CSE PSC applicability? | `MISSING` | Official CSE PSC mapping | Official VTU CSE first-year mapping/circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request official CSE applicability confirmation |
| D-P107 | Candidate PSCL applicability | Is `1BPOPL107` CSE PSCL applicability? | `MISSING` | Official CSE PSCL mapping | Official VTU CSE first-year mapping/circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request official CSE applicability confirmation |
| D-P207 | Candidate PSCL applicability | Is `1BPOPL207` CSE PSCL applicability? | `MISSING` | Official CSE PSCL mapping | Official VTU CSE first-year mapping/circular/clarification | Authorized VTU curriculum reviewer | Yes | No | Yes | Yes | Request official CSE applicability confirmation |
| D-X41 | Existing data reconciliation | Keep `ENG-ENV`, manually map, or future replace after explicit approval/FK review? | `INTERNAL_REFERENCE_ONLY` | Static subject row + live FK/reference counts | Project-owner decision + live target-schema FK inventory | Authorized Pathfinder project owner + database/application owner | No | No | Yes | Yes | Request explicit reconciliation decision; run live FK review later |
| D-X42 | Existing data reconciliation | Keep `ENG-WORK`, manually map, or future replace after explicit approval/FK review? | `INTERNAL_REFERENCE_ONLY` | Static subject row + live FK/reference counts | Project-owner decision + live target-schema FK inventory | Authorized Pathfinder project owner + database/application owner | No | No | Yes | Yes | Request explicit reconciliation decision; run live FK review later |
| D-X43 | Existing data reconciliation | Keep `ENG-MECH`, manually map, or future replace after explicit approval/FK review? | `INTERNAL_REFERENCE_ONLY` | Static subject row + live FK/reference counts | Project-owner decision + live target-schema FK inventory | Authorized Pathfinder project owner + database/application owner | No | No | Yes | Yes | Request explicit reconciliation decision; run live FK review later |
| D-X44 | Existing data reconciliation | Keep `ENG-ELECT`, manually map, or future replace after explicit approval/FK review? | `INTERNAL_REFERENCE_ONLY` | Static subject row + live FK/reference counts | Project-owner decision + live target-schema FK inventory | Authorized Pathfinder project owner + database/application owner | No | No | Yes | Yes | Request explicit reconciliation decision; run live FK review later |
| D-X45 | Existing data reconciliation | Keep `ENG-PS`, manually map, or future replace after explicit approval/FK review? | `INTERNAL_REFERENCE_ONLY` | Static subject row + live FK/reference counts | Project-owner decision + live target-schema FK inventory | Authorized Pathfinder project owner + database/application owner | No | No | Yes | Yes | Request explicit reconciliation decision; run live FK review later |
| D-X46 | Existing data reconciliation | Keep `ENG-CHEM`, manually map, or future replace after explicit approval/FK review? | `INTERNAL_REFERENCE_ONLY` | Static subject row + live FK/reference counts | Project-owner decision + live target-schema FK inventory | Authorized Pathfinder project owner + database/application owner | No | No | Yes | Yes | Request explicit reconciliation decision; run live FK review later |
| D-X47 | Existing data reconciliation | Keep `ENG-PHY`, manually map, or future replace after explicit approval/FK review? | `INTERNAL_REFERENCE_ONLY` | Static subject row + live FK/reference counts | Project-owner decision + live target-schema FK inventory | Authorized Pathfinder project owner + database/application owner | No | No | Yes | Yes | Request explicit reconciliation decision; run live FK review later |
| D-X48 | Existing data reconciliation | Keep `ENG-MATH1`, manually map, or future replace after explicit approval/FK review? | `INTERNAL_REFERENCE_ONLY` | Static subject row + live FK/reference counts | Project-owner decision + live target-schema FK inventory | Authorized Pathfinder project owner + database/application owner | No | No | Yes | Yes | Request explicit reconciliation decision; run live FK review later |
| D-XDF | Application display/filtering | Keep illustrative rows visible, filter one set, display both with labels, or separate views? | `INTERNAL_REFERENCE_ONLY` | Project-owner/application policy decision | Written project-owner/application decision | Authorized Pathfinder project owner + application owner | No | No | Yes | Yes | Request explicit display/filtering decision |
| D-M01 | Local subject-code policy | Approve stable sequence allocation for `CSE25-1Y-<SEQ>`? | `INTERNAL_REFERENCE_ONLY` | Proposed format and policy requirements | Written project-owner/data steward decision | Authorized Pathfinder project owner + data steward | No | No | Yes | Yes | Request allocation/uniqueness/collision policy decision |
| D-M02 | Paired-course local code | Approve one source identity with separate placement rows/local subject_ids? | `INTERNAL_REFERENCE_ONLY` | Proposed paired-course policy | Written project-owner/data steward decision | Authorized Pathfinder project owner + data steward | No | No | Yes | Yes | Request paired-course mapping policy decision |
| D-M03 | Source metadata | Approve staging/schema storage for exact VTU identity, URL/page, evidence status/date, requirement class, discrepancies? | `INTERNAL_REFERENCE_ONLY` | Current subject table lacks metadata fields | Written project-owner/data steward decision | Authorized Pathfinder project owner + data steward | No | No | Yes | Yes | Request source metadata storage policy decision |
| D-M04 | Duplicate detection | Approve exact source identity key and existing placement reconciliation policy? | `INTERNAL_REFERENCE_ONLY` | Proposed exact source identity duplicate policy | Written project-owner/data steward decision | Authorized Pathfinder project owner + data steward | No | No | Yes | Yes | Request duplicate/preflight policy decision |
| D-M05 | Foreign-key discovery | Approve dynamic discovery of all actual target-schema FKs to subject_id? | `MISSING` | Live target-schema FK inventory unavailable | Live SELECT-only FK inventory + written project-owner decision | Database/application owner + project owner | No | No | Yes | Yes | Obtain live FK inventory; then approve discovery policy |
| D-M06 | Rerun/idempotency | Approve stable source key, partial-import state, ambiguity stop and existing ID preservation policy? | `INTERNAL_REFERENCE_ONLY` | Proposed rerun/idempotency requirements | Written project-owner/data steward decision | Authorized Pathfinder project owner + data steward | No | No | Yes | Yes | Request rerun/idempotency policy decision |
| D-B01 | Branch identity | Preserve existing CSE branch ID 1 / CSE / Computer Science and Engineering? | `INTERNAL_REFERENCE_ONLY` | Branch register and static database.sql baseline | Written project-owner branch decision | Authorized Pathfinder project owner + branch reviewer | No | No | Yes | Yes | Request explicit branch identity decision |
| D-B02 | Branch IDs | Preserve existing branch IDs 1–12 meanings? | `INTERNAL_REFERENCE_ONLY` | Branch register and static database.sql baseline | Written project-owner ID-allocation decision | Authorized Pathfinder project owner | No | No | Yes | Yes | Request explicit existing-ID preservation decision |
| D-B03 | New branch additions | Which proposed additional branches are approved for future consideration? | `INTERNAL_REFERENCE_ONLY` | Branch register lists 22 proposed additions; official identity/curriculum evidence incomplete | Official VTU programme identity/curriculum evidence + project-owner decision | Authorized VTU curriculum reviewer + project owner | Yes | No | Yes | Yes | Request individual official identity/curriculum evidence and project decision |
| D-B04 | New branch IDs | Which new branch IDs are available/approved after actual target database review? | `MISSING` | Actual target database review unavailable; IDs 13–34 in seed are not assumed available | Live target database review + approved ID-allocation policy | Database/application owner + project owner | No | No | Yes | Yes | Request actual target database review and ID-allocation decision |

## 6. Prioritized evidence gaps

Priority 1 — official VTU clarification:

- Exact CSE PSC/PSCL codes.
- CSE ESC-I/II subsets.
- `1BPRJ258` final title.
- HSMS eligibility.
- `1BEIT105/205` and `1BPOPL107/207` applicability.
- `BESC104E/204E` code form.
- CSE eligibility for ESC options.

Priority 2 — institutional confirmation:

- Physics/Chemistry cycle assignment for the relevant cohort.
- Exact cycle/semester placement.

Priority 3 — project-owner decisions:

- Existing illustrative subject reconciliation.
- Application display/filtering.
- Local subject-code allocation.
- Source metadata storage.
- Duplicate detection.
- Rerun/idempotency.
- Branch identity/additions.

Priority 4 — live database verification:

- Current schema.
- FK/reference counts.
- Existing subject IDs 41–48 references.
- V13 application status.
- Duplicate rows.
- Current indexes/constraints.

## 7. Responsible reviewer roles

- Authorized VTU curriculum reviewer.
- Institution curriculum coordinator.
- Department/branch coordinator.
- Authorized Pathfinder project owner.
- Database/application owner.
- Data steward.
- Application owner.

Do not assign a real person without evidence.

## 8. Evidence acceptance criteria

Official VTU evidence is acceptable when:

- source is official VTU;
- academic year/scheme is identified;
- document title and URL/reference are traceable;
- page/section is identified;
- code/title/applicability is explicit;
- source currency/update status is clear.

Institutional confirmation is acceptable when:

- institution/department identity is explicit;
- reviewer role is explicit;
- cohort/programme and cycle are explicit;
- date and written confirmation are present;
- evidence is traceable.

Authorized project decision is acceptable when:

- reviewer name/role is explicit;
- review date is explicit;
- exact decision is explicit;
- evidence/reference is explicit;
- comments/reason are recorded;
- scope and conditions are clear.

Internal reference material is not official approval.

Verbal statements without traceable written confirmation are not documented approval.

## 9. Decision recording procedure

For each decision:

1. Record Decision ID.
2. Record final decision: `APPROVED`, `REJECTED`, `DEFERRED`, or `PENDING`.
3. Record reviewer name and role.
4. Record review date.
5. Record evidence/reference.
6. Record reviewer comments.
7. Record rejection/defer reason if applicable.
8. Record scope.
9. For course decisions, separately record identity/title approval and placement approval.
10. Keep unresolved items pending.

No approval is recorded without explicit human confirmation and supporting evidence/reference.

## 10. Identity-versus-placement approval rules

Course identity/title approval does not approve:

- branch placement;
- semester placement;
- cycle placement;
- eligibility;
- student selection.

Placement approval requires:

- exact branch;
- exact semester;
- exact cycle/semester code where applicable;
- institution/cohort confirmation where applicable.

## 11. Conflict-resolution procedure

When evidence conflicts:

1. Preserve both sources.
2. Identify exact conflicting fields.
3. Request official VTU clarification or authorized institutional confirmation.
4. Do not select a preferred value.
5. Keep affected decision pending.
6. Record conflict and next required action.

## 12. Phase completion criteria

This plan phase is complete when:

- all 63 IDs have an evidence-resolution row;
- every row has an unresolved question or justified no-action explanation;
- every row has evidence requirement and next action;
- responsible role is identified;
- official/institutional/project evidence categories are clear;
- request templates are available;
- no approval was recorded.

## 13. Explicit restrictions

This plan does not:

- modify the Phase 2E.7 decision register;
- modify Phase 2E.9 documents;
- modify Phase 2E.10 gate;
- modify curriculum audit/register;
- change decision statuses;
- approve evidence;
- connect to a database;
- execute SQL;
- create migrations;
- modify application source;
- import curriculum records.
