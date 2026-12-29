# Pathfinder Canonical Branch and Curriculum Register

**Status date:** 2026-12-28
**Register status:** Working evidence register; all unresolved choices are pending user approval.
**Scope:** Branch identity and curriculum-source readiness only. This document does not approve a branch migration or curriculum import.

## Purpose and source limitations

The current branch master is represented by the 12-branch seed in [`database/database.sql`](../database/database.sql). A separate 34-branch seed proposes additional branch rows and differs at six existing IDs in [`database/smart_engineering_roadmap_complete_34_branches_seed.sql`](../database/smart_engineering_roadmap_complete_34_branches_seed.sql).

The official VTU references reviewed for this register are the [UG Engineering Scheme & Syllabus page](https://vtu.ac.in/b-e-scheme-syllabus/) and its linked [Engineering Stream-wise Programs List](https://vtu.ac.in/pdf/UG2024/stream.pdf). Programme-title similarity or a link on the VTU page is not, by itself, proof that a Pathfinder branch identity is correct or that a syllabus is complete, final, or approved for import. Scheme and syllabus PDFs cited below are source links listed by VTU; their complete contents and approval status have not been re-verified as part of this register.

The branch codes shown here are Pathfinder-local seed codes. They are not asserted to be official VTU programme codes.

## A. Existing canonical branches

Preserve these IDs and their current meanings unless a separately reviewed and approved migration explicitly changes them. The 34-branch seed must not be used to silently repurpose IDs 1–12.

| Branch ID | Current Pathfinder code | Current Pathfinder name | Default register status |
|---:|---|---|---|
| 1 | `CSE` | Computer Science and Engineering | Retain existing identity |
| 2 | `IT` | Information Technology | Retain existing identity |
| 3 | `ECE` | Electronics and Communication Engineering | Retain existing identity |
| 4 | `EEE` | Electrical and Electronics Engineering | Retain existing identity |
| 5 | `MECH` | Mechanical Engineering | Retain existing identity |
| 6 | `CIVIL` | Civil Engineering | Retain existing identity |
| 7 | `AIDS` | Artificial Intelligence and Data Science | Retain existing identity |
| 8 | `CSEAI` | Computer Science and Engineering - AI | Retain existing identity |
| 9 | `CHE` | Chemical Engineering | Retain existing identity |
| 10 | `BIOTECH` | Biotechnology | Retain existing identity |
| 11 | `AERO` | Aerospace Engineering | Retain existing identity |
| 12 | `INSTRU` | Instrumentation Engineering | Retain existing identity |

## B. Identity conflicts

The 34-branch seed uses explicit IDs and an upsert that updates branch names and codes. Do not run it as a way to choose between these identities. No conflict is resolved by this register.

| ID | Existing identity in 12-branch seed | Conflicting identity in 34-branch seed | Register decision |
|---:|---|---|---|
| 5 | `MECH` — Mechanical Engineering | `ME` — Mechanical Engineering | Preserve ID 5 and `MECH` by default. Code change requires approval. |
| 6 | `CIVIL` — Civil Engineering | `CE` — Civil Engineering | Preserve ID 6 and `CIVIL` by default. Code change requires approval. |
| 8 | `CSEAI` — Computer Science and Engineering - AI | `AIML` — Artificial Intelligence and Machine Learning | Keep the identities distinct. Do not replace, merge, or alias automatically. |
| 9 | `CHE` — Chemical Engineering | `CHEM` — Chemical Engineering | Preserve ID 9 and `CHE` by default. Code change requires approval. |
| 10 | `BIOTECH` — Biotechnology | `BT` — Biotechnology Engineering | Keep the labels distinct. Do not replace or merge automatically. |
| 12 | `INSTRU` — Instrumentation Engineering | `ICE` — Instrumentation and Control Engineering | Keep the labels distinct. Do not replace or merge automatically. |

## C. Proposed additional programmes

The local code and name columns below are copied from IDs 13–34 of the 34-branch seed; they are proposals, not approved canonical values. “Identity confirmed” asks whether the proposed Pathfinder mapping has been approved, not merely whether a similar VTU title is listed. None of these mappings has user approval. “Curriculum sufficient for import” is **No** for every candidate: a branch-level match or a PDF link is not course-level evidence.

| Proposed local code — proposed name | VTU title match status | Available official source evidence listed by VTU | Pathfinder identity confirmed? | Curriculum evidence sufficient for import? | Outstanding question / register status |
|---|---|---|---|---|---|
| `DSE` — Data Science Engineering | **Ambiguous**: possible match to “Data Science” or “CSE(Data Science)” | [Data Science scheme](https://vtu.ac.in/pdf/2025syll3to8/34dssch.pdf); [CSE(Data Science) scheme](https://vtu.ac.in/pdf/2025syll3to8/34csedssch.pdf). VTU lists shared CSE/allied S3 and programme-specific S4 syllabus links for both. | No — pending approval | No | Which VTU programme is intended? **Requires human confirmation.** |
| `CYBER` — Cyber Security Engineering | **Possible match** to “CSE (Cyber Security)” | [CSE (Cyber Security) scheme](https://vtu.ac.in/pdf/2025syll3to8/34cscybersch.pdf); VTU lists shared CSE/allied S3 and specific S4 syllabus links. | No — pending approval | No | Confirm whether omitting the CSE parent changes the intended identity. **Requires human confirmation.** |
| `CSBS` — Computer Science and Business Systems | **Possible match** to “Computer Science & Business System” | [VTU scheme](https://vtu.ac.in/pdf/2025syll3to8/34csbssch.pdf); VTU lists shared CSE/allied S3 and specific S4 syllabus links. | No — pending approval | No | The seed uses plural “Systems”; VTU lists singular “System.” Confirm canonical display name/code. **Requires human confirmation.** |
| `SE` — Software Engineering | **Not confirmed** | [Official programme listing](https://vtu.ac.in/b-e-scheme-syllabus/); no confirmed matching programme-specific source found in the reviewed listing. | No | No | Provide authoritative VTU programme evidence before inclusion. **Exclude pending evidence.** |
| `EE` — Electrical Engineering | **Not confirmed** as a separate match | VTU lists [Electrical & Electronics Engineering scheme](https://vtu.ac.in/pdf/2025syll3to8/34eeesch.pdf), which does not establish equivalence to “Electrical Engineering.” | No | No | Do not assume equivalence to the existing `EEE` identity. **Requires human confirmation.** |
| `ELEX` — Electronics Engineering | **Ambiguous** | The [official listing](https://vtu.ac.in/b-e-scheme-syllabus/) contains multiple electronics programmes, including ECE, Electronics & Telecommunication, and [Electronics Engg (VLSI Design and Technology)](https://vtu.ac.in/pdf/2025syll3to8/34vlsisch.pdf). | No | No | Which specific VTU programme is intended? **Requires human confirmation.** |
| `VLSI` — VLSI Design and Technology | **Possible match** to “Electronics Engg (VLSI Design and Technology)” | [VTU scheme](https://vtu.ac.in/pdf/2025syll3to8/34vlsisch.pdf) and a syllabus link are listed. | No — pending approval | No | VTU title includes an Electronics Engineering parent. Confirm whether this is a separate Pathfinder branch. **Requires human confirmation.** |
| `RAE` — Robotics and Automation Engineering | **Possible match** to “Robotics & Automation”; VTU also lists “Automation and Robotics” | [Robotics & Automation scheme](https://vtu.ac.in/pdf/2025syll3to8/34rasch.pdf) and [Automation and Robotics scheme](https://vtu.ac.in/pdf/2025syll3to8/34arsch.pdf); S3–S4 syllabus links are listed for both. | No — pending approval | No | Confirm which programme is meant; do not merge the differently titled programmes. **Requires human confirmation.** |
| `MTR` — Mechatronics Engineering | **Possible match** to “Mechatronics” | [VTU scheme](https://vtu.ac.in/pdf/2025syll3to8/34mechatsch.pdf); S3–S4 syllabus link is listed. | No — pending approval | No | Confirm the title and whether “Engineering” is appropriate for the canonical name. **Requires human confirmation.** |
| `AUTO` — Automobile Engineering | **Exact title match** | [VTU scheme](https://vtu.ac.in/pdf/2025syll3to8/34autosch.pdf); S3–S4 syllabus link is listed. | No — candidate only | No | Verify source PDFs and curriculum before any import. **Proposed new branch for consideration.** |
| `AERON` — Aeronautical Engineering | **Exact title match** | [VTU scheme](https://vtu.ac.in/pdf/2025syll3to8/34aeronsch.pdf); the listing shows an S3 syllabus link. | No — candidate only | No | The listed syllabus evidence is partial; verify S4 and later semesters. Keep distinct from Aerospace Engineering. **Proposed new branch for consideration; curriculum incomplete.** |
| `ENV` — Environmental Engineering | **Exact title match** | “Environmental Engineering” appears in the Civil Engineering Board section of the [official listing](https://vtu.ac.in/b-e-scheme-syllabus/), but that row has no linked scheme or syllabus. | No — title only | No | Find and verify an applicable programme-specific scheme/syllabus. **Proposed identity only; source verification required.** |
| `BME` — Biomedical Engineering | **Exact title match** | [VTU scheme](https://vtu.ac.in/pdf/2025syll3to8/34biomedcsch.pdf); S3–S4 syllabus link is listed. | No — candidate only | No | Verify PDFs and any later-semester coverage. **Proposed new branch for consideration.** |
| `AGRI` — Agricultural Engineering | **Exact title match** | [VTU scheme](https://vtu.ac.in/pdf/2025syll3to8/34agrisch.pdf); S3–S4 syllabus link is listed. | No — candidate only | No | Verify PDFs and curriculum applicability. **Proposed new branch for consideration.** |
| `FOOD` — Food Technology | **Not confirmed** | [Official programme listing](https://vtu.ac.in/b-e-scheme-syllabus/); no confirmed matching programme-specific source found in the reviewed listing. | No | No | Provide authoritative VTU programme evidence before inclusion. **Exclude pending evidence.** |
| `MIN` — Mining Engineering | **Exact title match** | [VTU scheme](https://vtu.ac.in/pdf/2025syll3to8/38miningsch.pdf); scheme is labelled S3–S8, while the linked syllabus shown is S3–S4. | No — candidate only | No | Verify course-level source evidence and the missing later-semester syllabus. **Proposed new branch for consideration; curriculum incomplete.** |
| `MME` — Metallurgical and Materials Engineering | **Not confirmed** | [Official programme listing](https://vtu.ac.in/b-e-scheme-syllabus/); no confirmed matching programme-specific source found in the reviewed listing. | No | No | Do not infer a match from general materials-related titles. **Exclude pending evidence.** |
| `PETRO` — Petroleum Engineering | **Not confirmed** | VTU lists Petrochem Engineering in the [official listing](https://vtu.ac.in/b-e-scheme-syllabus/), which is not the same title; no matching Petroleum Engineering source was confirmed. | No | No | Do not treat Petroleum and Petrochem Engineering as equivalent. **Exclude pending evidence.** |
| `TEXT` — Textile Technology | **Exact title match** | [VTU scheme](https://vtu.ac.in/pdf/2025syll3to8/34textsch.pdf); S3–S4 syllabus link is listed. | No — candidate only | No | Verify PDFs and later-semester coverage. **Proposed new branch for consideration.** |
| `MAR` — Marine Engineering | **Exact title match** | [VTU scheme](https://vtu.ac.in/pdf/2025syll3to8/34marinesch.pdf); S3–S4 syllabus link is listed. | No — candidate only | No | Verify PDFs and later-semester coverage. **Proposed new branch for consideration.** |
| `IPE` — Industrial and Production Engineering | **Possible match** to “Industrial & Production Engineering (Auto)” | The title appears on the [official listing](https://vtu.ac.in/b-e-scheme-syllabus/) without a linked scheme or syllabus in that row. | No — title only | No | Confirm the `(Auto)` qualifier and locate applicable curriculum sources. **Proposed identity only; source verification required.** |
| `MME2` — Mining Machinery Engineering | **Not confirmed** | [Official programme listing](https://vtu.ac.in/b-e-scheme-syllabus/); no confirmed matching programme-specific source found in the reviewed listing. | No | No | Provide authoritative VTU programme evidence before inclusion. **Exclude pending evidence.** |

## D. Curriculum verification status

The detailed, page-referenced audit is in [`VTU_2025_CURRICULUM_AUDIT.md`](./VTU_2025_CURRICULUM_AUDIT.md). It records the exact status levels `DISCOVERED`, `PAGE_VERIFIED`, `DETAILS_VERIFIED`, `APPLICABILITY_VERIFIED`, `IMPORT_READY`, `INCOMPLETE`, and `AMBIGUOUS`.

The detailed audit now contains a 14-record CSE first-year inventory: 14 are `PAGE_VERIFIED`, `DETAILS_VERIFIED`, and `APPLICABILITY_VERIFIED`; 13 are `IMPORT_READY` at the source-evidence level. The remaining `1BPRJ258` record is ambiguous because the syllabus title differs from the current scheme/index title. Phase 2E.3 page-verified all ten ESC-I/II exact course codes, but CSE applicability remains unresolved because the current first-year scheme does not publish a CSE-specific ESC subset. The current cycle schemes do not explicitly map CSE to exact first-year PSC/PSCL codes; `1BEIT105/205` and `1BPOPL107/207` remain exact source-listed candidates only. These statuses do not authorize a database import. The proposed additional branches in Section C remain without import-ready curriculum evidence.

Phase 2E.3 closure counts are: 12 mandatory fixed CSE/common records (11 import-ready, `1BPRJ258` ambiguous); 2 optional HSMS language alternatives (both import-ready as alternatives); 10 exact ESC-I/II codes / 5 paired records (0 CSE import-ready); 22 source-listed PSC/PSCL entries / 22 paired identities / 44 exact I/II codes (11 PSC + 11 PSCL, 0 CSE import-ready); and 2 project-course-list records (1 import-ready, `1BPRJ258` ambiguous). The project-course list is a category view; `1BIDTL158` and `1BPRJ258` also occur in the mandatory schedule.

VTU-listed links, placeholder scheme codes, or representative seed subjects must not be treated as verified course records. Programme-specific source coverage is partial; missing semesters and applicability gaps are recorded in the detailed audit.

## E. ID allocation policy

- Never reuse an existing branch ID for a different programme identity.
- Preserve IDs 1–12 and their meanings unless a separately approved migration is prepared.
- Allocate IDs for approved additions only after reviewing the actual target database through an approved staging process.
- Do not assume IDs 13–34 are available because they appear in a seed file.
- Treat Pathfinder branch codes as local identifiers, not official VTU codes.

## F. Import-readiness rules

A course may be considered import-ready only when authoritative source evidence establishes all of:

- the programme to which the course applies;
- its semester;
- its exact course code and title; and
- the applicable scheme and confirmation that no reviewed official update supersedes the evidence.

Credits and assessment fields must also be verified from authoritative source evidence before those fields are imported. Do not invent or infer missing values, mappings, or applicability. Keep draft, feedback, provisional, superseded, or otherwise unclear sources out of approved records until their status is resolved.

For optional ESC alternatives, a verified PDF and verified credits/assessment fields are not enough. The applicable programme subset must also be explicit or established by an authoritative CSE eligibility rule. For PSC/PSCL, a source-listed candidate title or programming similarity does not establish CSE eligibility. A CSE PSC/PSCL assignment requires an official CSE-stream first-year mapping/circular or an official VTU clarification.

## Decision log

All decisions below are **PENDING USER APPROVAL**. This register does not select a branch master, change an existing identity, approve a new branch, or approve course imports.

| Decision | Status | Required approval |
|---|---|---|
| Preserve IDs 1–12 with their existing names and meanings as the default | **PENDING USER APPROVAL** | Confirm this default or provide a separately scoped migration decision. |
| Resolve code conflicts at IDs 5 (`MECH`/`ME`), 6 (`CIVIL`/`CE`), and 9 (`CHE`/`CHEM`) | **PENDING USER APPROVAL** | Confirm whether existing codes remain or are changed; do not update automatically. |
| Distinguish `CSEAI` from `AIML` | **PENDING USER APPROVAL** | Confirm whether AIML is separate, an alias, or not to be added; do not merge or replace automatically. |
| Distinguish `BIOTECH` from `BT` | **PENDING USER APPROVAL** | Confirm whether the names represent separate identities; do not merge or replace automatically. |
| Distinguish `INSTRU` from `ICE` | **PENDING USER APPROVAL** | Confirm whether the names represent separate identities; do not merge or replace automatically. |
| Select any of the 22 proposed additional programmes for a future new-ID migration | **PENDING USER APPROVAL** | Approve individual identities and local codes only after resolving the source questions in Section C. |
| Approve any VTU course records for import | **PENDING USER APPROVAL** | Require course-level source/page evidence and verified applicable scheme; verify credits and assessment fields separately. |
| Resolve CSE first-year PSC/PSCL exact codes | **PENDING USER APPROVAL / SOURCE EVIDENCE REQUIRED** | Obtain an official CSE-stream first-year mapping/circular or VTU clarification; do not infer from `1BEIT105/205` or `1BPOPL107/207` titles. |
| Resolve CSE ESC-I/ESC-II eligible subset | **PENDING USER APPROVAL / SOURCE EVIDENCE REQUIRED** | Obtain an official CSE-specific eligibility list or clarification; the general unrelated-course rule alone is not an explicit CSE subset. |
| Resolve `1BPRJ258` title | **PENDING USER APPROVAL / SOURCE EVIDENCE REQUIRED** | Obtain an approved corrected syllabus sheet, final scheme/index correction, or VTU clarification resolving `Interdisciplinary Project Work` versus `Interdisciplinary Project-Based Learning`. |

## Audit boundary

This is a documentation register based on the branch seeds and official VTU listing links. It does not assert that all cited PDFs are final or that each contains the advertised semester coverage. It does not modify or authorize modifications to branch data, subject data, application code, or database schema.
