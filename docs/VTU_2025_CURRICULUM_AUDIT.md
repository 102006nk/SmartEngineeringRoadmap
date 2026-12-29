# VTU 2025 Engineering Curriculum Verification Audit

**Audit date:** 2026-12-28

**Type:** Read-only source review; documentation only

**Related register:** [`BRANCH_CURRICULUM_REGISTER.md`](./BRANCH_CURRICULUM_REGISTER.md)

## Scope and evidence limits

This audit reviews official VTU listing pages, source links, and selected PDF pages relevant to Pathfinder's existing 12 branch identities. It is a bounded audit, not an exhaustive extraction of every course link or every page in all programme syllabi. No course, credit, assessment value, or programme applicability is inferred from a filename, generic scheme placeholder, or similar title.

The official landing page is [VTU UG Engineering Scheme and Syllabus](https://vtu.ac.in/b-e-scheme-syllabus/). It links the [Engineering Stream-wise Programs List](https://vtu.ac.in/pdf/UG2024/stream.pdf), first-year sources, circulars, and the 2025 S3–S8 scheme and syllabus section.

### Audit counts

The programme-entry count is limited to the 12 VTU programme entries or closest title candidates reviewed for Pathfinder's 12 existing branches. The CSE first-year inventory counts one official syllabus record per linked course document; paired I/II codes in one PDF count as one record, while the two Kannada alternatives count separately. Mandatory PSC/PSCL choices without a source-confirmed CSE code and the ESC option pool are reported separately, not counted as CSE-applicable course records.

| Measure | Count | Scope |
|---|---:|---|
| VTU programme entries inspected | 12 | Branch-relevant listing entries/candidates, not every programme on the VTU site |
| Exact Pathfinder title matches | 9 | Exact title after punctuation/abbreviation normalization |
| Possible Pathfinder title matches | 3 | `IT`, `CSEAI`, and `INSTRU`; no automatic identity changes |
| CSE first-year syllabus records discovered | 14 | Distinct official syllabus documents with CSE/common cycle applicability |
| `DISCOVERED` | 14 | Cumulative: official syllabus references found |
| `PAGE_VERIFIED` | 14 | Cumulative: code and title visually checked on syllabus p. 1 |
| `DETAILS_VERIFIED` | 14 | Cumulative: credits and assessment details checked where stated |
| `APPLICABILITY_VERIFIED` | 14 | Cumulative: CSE stream or a cycle-wide/common applicability is established |
| `IMPORT_READY` | 13 | Cumulative source-evidence status; `1BPRJ258` remains ambiguous due to title mismatch |

The counts are for the CSE first-year inventory in Section 4 and are cumulative evidence milestones. `IMPORT_READY` is not authorization to write to a database. The earlier four-record sample in Section 3 is retained for audit continuity: `1BMATS101` overlaps this inventory; `BESC104E/204E` and `1BEMEL107/207` are not confirmed as CSE selections; `1BMATSC301` is S3, not first year. None of those three is included in the 14-record CSE count.

### Phase 2E.3 closure counts

| Category | Count | Import-ready CSE result |
|---|---:|---|
| Mandatory fixed CSE/common first-year records | 12 | 11 import-ready; `1BPRJ258` remains ambiguous |
| Optional HSMS language alternatives | 2 | 2 import-ready as alternatives; neither is a mandatory particular course |
| Optional ESC-I/II alternatives | 10 exact course codes / 5 paired records | 0 CSE import-ready; CSE applicability unresolved |
| PSC/PSCL source-listed options | 22 source-listed entries / 22 paired identities / 44 exact I/II codes; 11 PSC + 11 PSCL | 0 CSE import-ready; exact CSE mapping unresolved |
| Project-course list | 2 records: `1BIDTL158`, `1BPRJ258` | 1 import-ready; `1BPRJ258` ambiguous |

The 12 mandatory fixed records are the 12 CSE/common schedule requirements that are not a language choice: the 11 fixed import-ready records plus the ambiguous `1BPRJ258`. The 14-record CSE inventory is therefore 12 fixed records plus two optional HSMS language alternatives. The project-course list is a category view, not a separate 2-record curriculum addition: `1BIDTL158` and `1BPRJ258` already occur in the mandatory schedule.

## 1. Official source register

`DISCOVERED` below means an official link or course reference was found but the document was not inspected sufficiently to verify its contents.

| Source | Official evidence and URL | Inspection and status |
|---|---|---|
| VTU UG Engineering Scheme and Syllabus page | [Landing page](https://vtu.ac.in/b-e-scheme-syllabus/) | Page listing inspected. It identifies the 2025 S1/S2 section and 2025 S3–S8 section, with later updates visible on the page. A landing-page link alone does not verify PDF content. |
| 2025 scheme notification 1861 | [1861 notification PDF](https://vtu.ac.in/wp-content/uploads/2025/07/1861-24.07.2025-2025-Scheme-Notification-1.pdf) | Link discovered on VTU page. Browser PDF load failed in this audit; notification contents not verified. `DISCOVERED`. |
| Updated first-year syllabus circular 2975 | [2975 circular PDF, p. 1](https://vtu.ac.in/wp-content/uploads/2025/09/2975.-2025-scheme-n-syllabus-updated-cir.pdf#page=1) | Full one-page scanned circular visually inspected. Dated 15 September 2025; says the Basic Science syllabi and the Electrical & Electronics Engineering syllabus were reviewed and updated, and that updated syllabus files replaced earlier files on the University website. It instructs users to refresh and download the latest files. It does not list course codes or describe individual changes, so it proves replacement of earlier online files within its stated scope, not a course-by-course content diff. |
| Physics cycle scheme | [phycyc.pdf](https://vtu.ac.in/pdf/UG2024/phycyc.pdf) | All six pages inspected. It identifies the 2025 Physics Group scheme, effective from AY 2025–26, version `01.09.2026 V10`. Pages 1/5 give the S1/S2 schedules; pages 2/6 map stream-specific codes and options; pages 3/4 contain applicability and programme-list notes. Generic placeholders are not treated as course codes. |
| Chemistry cycle scheme | [chemcyc.pdf](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf) | All six pages inspected. It identifies the 2025 Chemistry Group scheme, effective from AY 2025–26, version `01.09.2026 V10`. Pages 1/4 give the S1/S2 schedules; pages 2/5 map stream-specific codes and options; pages 3/6 contain programme-list and applicability notes. |
| Engineering stream-wise programme list | [stream.pdf](https://vtu.ac.in/pdf/UG2024/stream.pdf) | Link discovered on VTU page. Programme titles were cross-checked against the VTU web listing; the PDF itself was not visually verified in this audit. `DISCOVERED`. |
| 2025 S3–S8 updated scheme and syllabus | [3076.pdf](https://vtu.ac.in/pdf/2025syll3to8/3076.pdf) | Link discovered on VTU page. Browser PDF load failed; its contents were not verified. `DISCOVERED`. |
| CIE methods for IPCC courses, circular 3748 | [3748.pdf](https://vtu.ac.in/pdf/UG2024/3748.pdf) | Link discovered on VTU page; circular contents not inspected. `DISCOVERED`. |
| SEE details for 2025 scheme courses, circular 4065 | [4065.pdf](https://vtu.ac.in/pdf/UG2024/4065.pdf) | Link discovered on VTU page; circular contents not inspected. `DISCOVERED`. |
| Current CSE scheme source | [34csesch.pdf](https://vtu.ac.in/pdf/2025syll3to8/34csesch.pdf) | Official programme-specific link discovered. The rendered first page was a cover page; course tables were not inspected. `DISCOVERED` for course content. |
| Shared CSE/allied S3 syllabus | [34cscommsyll.pdf](https://vtu.ac.in/pdf/2025syll3to8/34cscommsyll.pdf) | Page 1 visually inspected for the course record in Section 4. Other pages/programme applicability were not exhaustively reviewed. |
| First-year individual course pages | The 14 CSE inventory PDFs are listed individually in Section 4; the earlier sample also includes [`1BESC104E.pdf`](https://vtu.ac.in/pdf/UG2024/1BESC104E.pdf) and [`1BEMEL105.pdf`](https://vtu.ac.in/pdf/UG2024/1BEMEL105.pdf). | Page 1 of each CSE inventory PDF and earlier sample PDF was visually inspected. |
| Circular 5018 (2026) | [Circular PDF](https://vtu.ac.in/wp-content/uploads/2026/11/5018-CIR-Python-Data-Structure-Using-C-.pdf) | Page 1 header and subject were visually inspected. It concerns a specific transition cohort: students admitted under the 2022 scheme and later readmitted to the 2025 scheme. It references exemption from Python Programming `1BEC305` and an alternative Data Structures Using C `1BET305`. Full circular and applicability details were not audited; these are not treated as general 2025 curriculum records. |
| CSE-allied feedback document dated 2 January 2026 | Located in the previous source audit; no final-approved replacement was established there | Retain **DRAFT/FEEDBACK** status unless an official final version is located. It is not used as an approved syllabus in this audit. |

The 2975 circular supersedes the earlier online files for the syllabus areas it identifies (Basic Science and Electrical & Electronics Engineering). The currently linked `1BMATS101.pdf` is dated `15.09.2025`, matching the circular date; its page is therefore treated as the replacement syllabus, while the exact changes from the unavailable earlier copy remain unknown. The circular does not enumerate `1BESC104E/204E` or `1BEMEL107/207`; it is not evidence that either was changed or untouched. Other circulars and update PDFs listed above remain uninspected, so this audit does not certify every possible correction.

## 2. Existing Pathfinder branch mapping and semester-source coverage

The classifications below concern **title matching only**. They do not certify a current or complete curriculum for that branch. Section 4 maps the CSE S1/S2 inventory; outside that CSE inventory, stream/cycle applicability for the other Pathfinder branches remains incomplete. S5–S8 course syllabi are not verified by this audit.

| Pathfinder ID/code | Closest VTU title | Match | Official programme source and listing coverage | Unresolved mapping/coverage |
|---|---|---|---|---|
| 1 `CSE` | Computer Science & Engineering | Exact | [Scheme](https://vtu.ac.in/pdf/2025syll3to8/34csesch.pdf); shared [S3 syllabus](https://vtu.ac.in/pdf/2025syll3to8/34cscommsyll.pdf) and [S4 syllabus](https://vtu.ac.in/pdf/2025syll3to8/4csesyll.pdf) listed. | Listing exposes S3/S4 syllabus links; S5–S8 course syllabus coverage not verified. |
| 2 `IT` | Information Technology and Engineering | Possible | Title appears on the [VTU listing](https://vtu.ac.in/b-e-scheme-syllabus/) without a linked scheme or syllabus in that row. | Confirm whether this title is the intended Pathfinder identity; no programme syllabus verified. |
| 3 `ECE` | Electronics & Communication Engg | Exact | [Scheme](https://vtu.ac.in/pdf/2025syll3to8/34ecsch.pdf); [S3 syllabus](https://vtu.ac.in/pdf/2025syll3to8/3ecsyll.pdf) listed. | S4 and later detailed syllabus links not established by the listing row reviewed. |
| 4 `EEE` | Electrical & Electronics Engineering | Exact | [3–4 scheme](https://vtu.ac.in/pdf/2025syll3to8/34eeesch.pdf); [3–4 syllabus link](https://vtu.ac.in/pdf/2025syll3to8/34eeeyll.pdf) listed. | Filename `34eeeyll.pdf` is unusual; contents not inspected. No S5–S8 syllabus verified. |
| 5 `MECH` | Mechanical Engineering | Exact | [3–4 scheme](https://vtu.ac.in/pdf/2025syll3to8/34mecsch.pdf); [3–4 syllabus](https://vtu.ac.in/pdf/2025syll3to8/34mecsyll.pdf) listed. | Later semester syllabi not verified. |
| 6 `CIVIL` | Civil Engineering | Exact | [Scheme](https://vtu.ac.in/pdf/2025syll3to8/34civilsch.pdf), [S3 syllabus](https://vtu.ac.in/pdf/2025syll3to8/3civilsyll.pdf), and [S4 syllabus](https://vtu.ac.in/pdf/2025syll3to8/4civilsyll.pdf) listed. | Later semester syllabi not verified. |
| 7 `AIDS` | Artificial Intelligence & Data Science | Exact | [Scheme](https://vtu.ac.in/pdf/2025syll3to8/34aidssch.pdf); shared [S3 syllabus](https://vtu.ac.in/pdf/2025syll3to8/34cscommsyll.pdf) and [S4 syllabus](https://vtu.ac.in/pdf/2025syll3to8/4aidssyll.pdf) listed. | Do not merge with the separately listed CSE (Artificial Intelligence & Data Science) programme. Later semesters not verified. |
| 8 `CSEAI` | CSE (Artificial Intelligence) | Possible | [Scheme](https://vtu.ac.in/pdf/2025syll3to8/34csai.pdf); shared [S3 syllabus](https://vtu.ac.in/pdf/2025syll3to8/34cscommsyll.pdf) and [S4 syllabus](https://vtu.ac.in/pdf/2025syll3to8/4csaisyll.pdf) listed. | Keep distinct from Artificial Intelligence and Machine Learning and CSE (AI & ML); title similarity does not resolve the existing `CSEAI`/`AIML` conflict. |
| 9 `CHE` | Chemical Engineering | Exact | [Scheme](https://vtu.ac.in/pdf/2025syll3to8/34chemsch.pdf) and [S3–S4 syllabus](https://vtu.ac.in/pdf/2025syll3to8/34chemsyll.pdf) listed. | Later semesters not verified. |
| 10 `BIOTECH` | Biotechnology | Exact | [Scheme](https://vtu.ac.in/pdf/2025syll3to8/34biotecsch.pdf) and [S3–S4 syllabus](https://vtu.ac.in/pdf/2025syll3to8/34biotecsyll.pdf) listed. | Keep distinct from the seed label “Biotechnology Engineering” (`BT`) unless approved. Later semesters not verified. |
| 11 `AERO` | Aerospace Engineering | Exact | [3–4 scheme](https://vtu.ac.in/pdf/2025syll3to8/34assch.pdf); [S3 syllabus](https://vtu.ac.in/pdf/2025syll3to8/34assyll.pdf) listed. | S4 syllabus and later semesters not verified. Aeronautical Engineering is a separate VTU title. |
| 12 `INSTRU` | Electronics & Instrumentation Engineering | Possible | [Scheme](https://vtu.ac.in/pdf/2025syll3to8/34eiesch.pdf) and a [syllabus link](https://vtu.ac.in/pdf/2025syll3to8/34eiesyll.pdf) are listed. | The VTU title is not identical to Instrumentation Engineering or Instrumentation and Control Engineering. Confirm identity; semester coverage not verified from the linked PDF. |

**Mapping count:** 9 exact-title matches and 3 possible matches among the existing 12. No mapping decision is approved by this source audit.

## 3. Earlier bounded course-record sample

These four records were retained from the previous audit. The CSE inventory is in Section 4. `BESC104E/204E` and `1BEMEL107/207` remain unresolved candidates, not confirmed CSE selections; `1BMATSC301` is an S3 record.

| Pathfinder mapping | Official VTU programme/stream | Scheme year; semester | Course code exactly as printed | Course title exactly as printed | Category/type | Credits | Weekly hours exactly as shown | CIE / SEE; total | Exam duration | Official source and PDF page | Status and qualification |
|---|---|---|---|---|---|---:|---|---|---|---|---|
| `CSE` (CSE stream only) | CSE stream | 2025; Semester 1 | `1BMATS101` | `CALCULUS AND LINEAR ALGEBRA` | `ASC` in the Physics Group scheme; theory in syllabus | 4 | L:T:P:S `3:2:0:0` | 50 / 50; 100 | 3 hours | [Course PDF, p. 1](https://vtu.ac.in/pdf/UG2024/1BMATS101.pdf#page=1); [Physics Group scheme, p. 1](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=1); [2975 circular, p. 1](https://vtu.ac.in/wp-content/uploads/2025/09/2975.-2025-scheme-n-syllabus-updated-cir.pdf#page=1); [VTU index](https://vtu.ac.in/b-e-scheme-syllabus/) | **IMPORT_READY** for this CSE-stream S1 record only. The VTU index explicitly maps `1BMATS101` to the CSE stream; the course PDF confirms code, title, semester, credits, hours and assessment on p. 1. The 2025 Physics Group scheme confirms the applicable scheme/category and assessment structure on p. 1. The current course PDF bears the 2975 circular's date (`15.09.2025`), and the circular says updated files replaced earlier online copies. The exact prior-to-current content changes are not available. This status is not database-import authorization. |
| No Pathfinder branch assigned; applicability unresolved | Engineering Science Courses I/II option; eligible programmes not established | 2025; Semesters I/II | `BESC104E/204E` | `ESSENTIALS OF INFORMATION TECHNOLOGY` | VTU index section: Engineering Science Courses I/II; course PDF header says `PCC-PE-OC (3 Credits) template`, so the category label is inconsistent | 3 | L:T:P:S `3:0:0:0` | 50 / 50; 100 | 3 hours; theory | [Course PDF, p. 1](https://vtu.ac.in/pdf/UG2024/1BESC104E.pdf#page=1); [Physics Group scheme, p. 1](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=1); [VTU index](https://vtu.ac.in/b-e-scheme-syllabus/) | **INCOMPLETE**. The official index prints `BESC104E/204E` and links `1BESC104E.pdf`; the syllabus page itself prints the code without the leading `1`. This resolves the code to use while identifying the URL-basename difference. The index and scheme place it in Engineering Science, but the course PDF's template header conflicts and the eligible programmes are not established. The 2975 circular does not name this code. |
| No Pathfinder branch assigned; programme applicability unresolved | Programme-specific course laboratory entry; exact eligible programmes not established | 2025; Semesters I/II | `1BEMEL107/207` | `Elements of Mechanical Engineering Lab` | VTU index section: Programme Specific Courses Laboratory I/II | 1 | L:T:P:S `0:0:2:0` | 50 / 50; 100 | 3 hours; practical | [Course PDF, p. 1](https://vtu.ac.in/pdf/UG2024/1BEMEL105.pdf#page=1); [Physics Group scheme, p. 1](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=1); [VTU index](https://vtu.ac.in/b-e-scheme-syllabus/) | **INCOMPLETE**. The official VTU index itself prints `1BEMEL107/207` and links a filename ending `1BEMEL105.pdf`; p. 1 of that file confirms code, title, semesters, hours, credits and assessment. The code is taken from the printed syllabus and index, not inferred from the filename. Its exact eligible programmes remain unspecified; do not assign it to Pathfinder `MECH` based on its title. The 2975 circular does not name this code. |
| CSE/allied shared source; individual branch mapping not established | Shared CSE/allied S3 syllabus source | 2025; Semester 3 | `1BMATSC301` | `Probability, Distributions and Statistics` | `ASC` | 4 | L:T:P `3:2:0` | 50 / 50; 100 | 3 hours | [Shared course PDF, p. 1](https://vtu.ac.in/pdf/2025syll3to8/34cscommsyll.pdf#page=1); [VTU programme listing](https://vtu.ac.in/b-e-scheme-syllabus/) | **AMBIGUOUS** (unchanged). This is a shared S3 CSE/allied course, not a first-year course. The page confirms its details but this audit has not established which individual programmes/Pathfinder branches receive it. Circular 2975 is limited to first-year syllabi and does not affect this S3 record. |

The course detail values above are transcribed from the visible PDF tables. `Total hours of pedagogy` is not substituted for weekly teaching hours. Fields absent from a course page or not established by the official index are left unresolved rather than inferred.

### Phase 2E.1 verification status changes

| Course record | Previous status | Current status | Evidence and reason |
|---|---|---|---|
| `1BMATS101` — CSE stream, S1 | `APPLICABILITY_VERIFIED` | `IMPORT_READY` | The official index explicitly identifies the code/title as CSE-stream Mathematics; its current syllabus page 1 confirms the code, title, semester, weekly hours, credits and assessment. The 2025 Physics Group scheme page 1 confirms the applicable scheme/category and structure. The syllabus page is dated 15.09.2025, matching the inspected circular's date; circular 2975 page 1 says the updated Basic Science files replaced earlier online files. |
| `BESC104E/204E` — Engineering Science option | `INCOMPLETE` | `INCOMPLETE` | Official index and syllabus page 1 confirm code/title and establish that the leading `1` in the filename is not part of the printed code. The eligible programmes remain unspecified, and the index's Engineering Science category conflicts with the syllabus template header. Circular 2975 does not enumerate this code. |
| `1BEMEL107/207` — programme-specific lab | `INCOMPLETE` | `INCOMPLETE` | Official index and syllabus page 1 confirm the printed code/title and detailed fields, while the official link filename ending `105.pdf` remains inconsistent. Eligible programmes are not identified; do not map it to Pathfinder `MECH` by title alone. Circular 2975 does not enumerate this code. |
| `1BMATSC301` — shared CSE/allied S3 | `AMBIGUOUS` | `AMBIGUOUS` | Shared syllabus page 1 confirms course details and Scheme 2025/Semester 3. Exact programme-to-Pathfinder applicability remains unresolved. It is not a first-year course and is outside circular 2975's stated scope. |

## 4. CSE 2025 first-year inventory

### Cycle applicability and counting

The official stream list in [phycyc.pdf, p. 4](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=4) and [chemcyc.pdf, p. 3](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=3) places Computer Science and Engineering in the CSE stream. The course tables explicitly map CSE stream mathematics, physics, chemistry and drawing codes in [Physics Group pp. 2, 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=2) and [Chemistry Group pp. 2, 5](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=2). The schemes also designate courses as `Any Dept`, `CSE & Allied Dept`, Humanities, or common to the cycle.

The cycle order is an alternative pathway, not a claim that every CSE student takes both semester orders. The Physics Group scheme schedules Physics in S1 and the stream-specific Chemistry course in S2; its note says students with Applied Physics in S1 select the prescribed Chemistry course in S2 ([phycyc.pdf, pp. 1, 3, 5](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=1)). The Chemistry Group schedules Chemistry in S1 and the stream-specific Physics course in S2 ([chemcyc.pdf, pp. 1, 2, 4](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=1)). VTU lists CSE in both group documents, but the inspected sources do not say which CSE cohort or institution is assigned to which cycle.

Each syllabus PDF below was visually inspected on page 1. Scheme pages supply the cycle placement, course category, and generic/common-department applicability. All figures are copied from those pages; `—` means the source does not state the value or uses no SEE/exam.

| Official course code and syllabus title | CSE cycle/semester placement | Scheme role and applicability | Credits | Weekly L:T:P:S | CIE / SEE | Exam duration/type | Official PDF evidence and status |
|---|---|---|---:|---|---|---|---|
| `1BMATS101` — `CALCULUS AND LINEAR ALGEBRA` | Both cycles, S1 | ASC; CSE-stream Mathematics I | 4 | `3:2:0:0` | 50 / 50 | 3 h | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BMATS101.pdf#page=1); [Physics mapping p. 2](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=2), [Chemistry mapping p. 2](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=2). **IMPORT_READY** |
| `1BMATS201` — `NUMERICAL METHODS` | Both cycles, S2 | ASC; CSE-stream Mathematics II | 4 | `3:2:0:0` | 50 / 50 | 3 h | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BMATS201.pdf#page=1); [Physics mapping p. 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=6), [Chemistry mapping p. 5](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=5). **IMPORT_READY** |
| `1BPHYS102/202` — `QUANTUM PHYSICS AND APPLICATIONS` | Physics cycle S1: `1BPHYS102`; Chemistry cycle S2: `1BPHYS202` | ASC(IC); explicitly CSE stream | 4 | `3:0:2:0` | 50 / 50 | 3 h | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BPHYS102.pdf#page=1); [Physics mapping p. 2](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=2), [Chemistry S2 scheme p. 4](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=4). **IMPORT_READY** |
| `1BCHES102/202` — `APPLIED CHEMISTRY FOR SMART SYSTEMS` | Chemistry cycle S1: `1BCHES102`; Physics cycle S2: `1BCHES202` | ASC(IC); explicitly CSE stream | 4 | `3:0:2:0` | 50 / 50 | 3 h | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BCHES102.pdf#page=1); [Chemistry mapping p. 2](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=2), [Physics S2 mapping p. 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=6). **IMPORT_READY** |
| `1BCEDS103/203` — `Computer Aided Engineering Drawing for CS Stream` | Physics cycle S1: `1BCEDS103`; Chemistry cycle S2: `1BCEDS203` | ESC; stream-specific, CSE row in cycle mappings | 3 | `2:0:2:0` | 50 / 50 | 3 h | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BCEDS103.pdf#page=1); [Physics mapping p. 2](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=2), [Chemistry mapping p. 5](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=5). VTU index/scheme says “CSE stream”; syllabus says “CS Stream.” **IMPORT_READY** using the printed syllabus title and mapped code. |
| `1BAIA103/203` — `Introduction to AI and Applications` | Chemistry cycle S1: `1BAIA103`; Physics cycle S2: `1BAIA203` | ETC; `Any Dept`, so includes CSE | 3 | `3:0:0:0` | 50 / 50 | 3 h | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BAIA103.pdf#page=1); [Chemistry S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=1), [Physics S2 mapping p. 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=6). Scheme category is ETC; the syllabus page's generic `PCC-PEC-OC (3 Credits) template` header is not used as the course category. **IMPORT_READY** |
| `1BPLC105B/205B` — `PYTHON PROGRAMMING` | Chemistry cycle S1: `1BPLC105B`; Physics cycle S2: `1BPLC205B` | PLC(IC); scheme explicitly says `CSE & Allied Dept` | 4 | `3:0:2:0` | 50 / 50 | 3 h | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BPLC105B.pdf#page=1); [Chemistry mapping p. 2](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=2), [Physics S2 mapping p. 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=6). The C-programming PLC option is identified by the scheme as for non-IT programmes, not as the CSE option. **IMPORT_READY** |
| `1BSKS106/206` — `Soft Skills` | Physics cycle S1: `1BSKS106`; Chemistry cycle S2: `1BSKS206` | AEC(NCMC); Humanities Dept in the common cycle scheme | `PP` | `1:0:0:0` | 100 / — | — | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BSKS106.pdf#page=1); [Physics S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=1), [Chemistry S2 scheme p. 4](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=4). **IMPORT_READY** |
| `1BENG106/206` — `Communication Skills` | Chemistry cycle S1: `1BENG106`; Physics cycle S2: `1BENG206` | AEC; Humanities Dept in the common cycle scheme | 1 | `1:0:0:0` | 50 / 50 | 1 h | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BENGL106.pdf#page=1); [Chemistry S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=1), [Physics S2 scheme p. 5](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=5). The PDF basename has an extra `L`; the printed and scheme course code is `1BENG106/206`. **IMPORT_READY** |
| `1BICO107/207` — `Indian Constitution and Engineering Ethics` | Chemistry cycle S1: `1BICO107`; Physics cycle S2: `1BICO207` | AEC(NCMC); Humanities Dept; non-credit | 0 | `1:0:0:0` | 100 / — | — | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BICO107.pdf#page=1); [Chemistry S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=1), [Physics S2 scheme p. 5](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=5). **IMPORT_READY** |
| `1BIDTL158` — `Innovation & Design Thinking Lab` | Both cycles, S1 | AEC/SDC; `Any Dept` | 1 | `0:0:2:0` | 50 / 50 | 3 h (scheme) | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BIDTL158.pdf#page=1); [Physics S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=1), [Chemistry S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=1). Scheme/index title uses “and” and adds “Project-based learning”; syllabus title is retained here exactly. **IMPORT_READY** |
| `1BPRJ258` — syllabus title `Interdisciplinary Project Work`; scheme/index title `Interdisciplinary Project-Based Learning` | Both cycles, S2 | AEC/SDC; Combination of Departments | 1 (scheme) | `0:0:2:0` | 50 / 50 | 2 h (scheme); PDF says Presentation/Practical/MCQ | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BPRJ258.pdf#page=1); [Physics S2 scheme p. 5](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=5), [Chemistry S2 scheme p. 4](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=4). **AMBIGUOUS**: official syllabus and current scheme/index give different titles; resolve before import. |
| `1BKSK109` — `ಸಾಂಸ್ಕೃತಿಕ ಕನ್ನಡ` (`Samskrutika Kannada`) | Physics cycle S1 or Chemistry cycle S2; one language option | HSMS; Humanities Dept; conditional choice | 1 | `1:0:0:0` | 50 / 50 | 1 h theory | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BKSK109.pdf#page=1); [Physics S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=1), [Chemistry S2 scheme p. 4](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=4). **IMPORT_READY** as an option; individual eligibility/choice rule is not specified in these sources. |
| `1BKBK109` — `ಬಳಕೆ ಕನ್ನಡ - balake Kannada (Kannada for Usage)` (the syllabus table's Course Title field is `ಬಳಕೆ ಕನ್ನಡ`) | Physics cycle S1 or Chemistry cycle S2; one language option | HSMS; Humanities Dept; conditional choice | 1 | `1:0:0:0` | 50 / 50 | 1 h theory | [Syllabus p. 1](https://vtu.ac.in/pdf/UG2024/1BKBK109.pdf#page=1); [Physics S1 scheme p. 1](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=1), [Chemistry S2 scheme p. 4](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=4). **IMPORT_READY** as an option; individual eligibility/choice rule is not specified in these sources. |

### Mandatory schedule and required-choice lists

The fixed CSE/common course entries in the table are schedule requirements, with the semester order shown separately for each cycle. In concise form:

- **Physics cycle, S1:** `1BMATS101`, `1BPHYS102`, `1BCEDS103`, `1BSKS106`, `1BIDTL158`, and one HSMS language choice; plus the required ESC-I, PSC, and PSCL slots.
- **Physics cycle, S2:** `1BMATS201`, `1BCHES202`, `1BAIA203`, `1BPLC205B`, `1BENG206`, `1BICO207`, and `1BPRJ258`; plus ESC-II.
- **Chemistry cycle, S1:** `1BMATS101`, `1BCHES102`, `1BAIA103`, `1BPLC105B`, `1BENG106`, `1BICO107`, and `1BIDTL158`; plus ESC-I.
- **Chemistry cycle, S2:** `1BMATS201`, `1BPHYS202`, `1BCEDS203`, `1BSKS206`, and `1BPRJ258`; plus one HSMS language choice, ESC-II, PSC, and PSCL.
- The scheme says CSE students must take the CSE-stream mathematics and stream-specific science/drawing variants. The actual assigned cycle for an individual CSE cohort is not established by the reviewed documents.

**Required but unresolved CSE course identities:** the Physics-cycle S1 and Chemistry-cycle S2 schedules contain PSC and PSCL slots. The scheme says each must correspond to the student's admitted programme, but the inspected current first-year tables do not identify a specific CSE PSC or CSE PSCL code. Do not assign `1BEIT105` or `1BPOPL107` to CSE merely because their titles mention programming.

**Optional/choice pool:** ESC-I and ESC-II are required selection slots, not courses students may omit. The scheme says students must select two different courses that do not belong to their admitted programme/stream. The current official index lists five ESC-I/II pairs, but it does not publish a CSE-specific subset. The ten exact I/II course codes below are therefore separate optional alternatives, not five additional verified CSE course records.

| Exact printed I/II code pair | Exact printed course title on course sheet | Scheme/index title | Semester/cycle | CSE applicability | Required type | Credits / weekly hours | CIE / SEE / duration | Official source and PDF page | Status |
|---|---|---|---|---|---|---|---|---|---|
| `1BESC104A/204A` | `BUILDING SCIENCE AND MECHANICS` | `Building Sciences & Mechanics` | ESC-I S1 or ESC-II S2; either cycle | **UNRESOLVED**. VTU does not explicitly list CSE as an eligible subset. Under the general “not belonging to admitted programme/stream” rule, CSE eligibility is an interpretation, not an explicit VTU statement. | Required choice among alternatives; not mandatory as a particular course | 3 / `3:0:0:0` | 50 / 50 / 3 h theory | [Course sheet p. 1](https://vtu.ac.in/pdf/UG2024/1BESC104A.pdf#page=1); [Physics mapping pp. 2, 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=2); [Chemistry mapping pp. 2, 5](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=2); [VTU index](https://vtu.ac.in/b-e-scheme-syllabus/) | `PAGE_VERIFIED`, `DETAILS_VERIFIED`; CSE applicability unresolved; not import-ready |
| `1BESC104B/204B` | `Introduction to Electrical Engineering` | `Introduction to Electrical Engineering` | ESC-I S1 or ESC-II S2; either cycle | **UNRESOLVED**. No explicit CSE subset is published. CSE eligibility under the general unrelated-course rule is an interpretation. | Required choice among alternatives; not mandatory as a particular course | 3 / `3:0:0:0` | 50 / 50 / 3 h theory | [Course sheet p. 1](https://vtu.ac.in/pdf/UG2024/1BESC104B.pdf#page=1); [Physics mapping pp. 2, 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=2); [Chemistry mapping pp. 2, 5](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=2); [VTU index](https://vtu.ac.in/b-e-scheme-syllabus/) | `PAGE_VERIFIED`, `DETAILS_VERIFIED`; CSE applicability unresolved; not import-ready |
| `1BESC104C/204C` | `Introduction to Electronics and Communication Engineering` | `Introduction to Electronics & Communication Engineering` | ESC-I S1 or ESC-II S2; either cycle | **UNRESOLVED**. No explicit CSE subset is published. CSE eligibility under the general unrelated-course rule is an interpretation. | Required choice among alternatives; not mandatory as a particular course | 3 / `3:0:0:0` | 50 / 50 / 3 h theory | [Course sheet p. 1](https://vtu.ac.in/pdf/UG2024/1BESC104C.pdf#page=1); [Physics mapping pp. 2, 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=2); [Chemistry mapping pp. 2, 5](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=2); [VTU index](https://vtu.ac.in/b-e-scheme-syllabus/) | `PAGE_VERIFIED`, `DETAILS_VERIFIED`; CSE applicability unresolved; not import-ready |
| `1BESC104D/204D` | `Introduction to Mechanical Engineering` | `Introduction to Mechanical Engineering` | ESC-I S1 or ESC-II S2; either cycle | **UNRESOLVED**. No explicit CSE subset is published. CSE eligibility under the general unrelated-course rule is an interpretation. | Required choice among alternatives; not mandatory as a particular course | 3 / `3:0:0:0` | 50 / 50 / 3 h theory | [Course sheet p. 1](https://vtu.ac.in/pdf/UG2024/1BESC104D.pdf#page=1); [Physics mapping pp. 2, 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=2); [Chemistry mapping pp. 2, 5](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=2); [VTU index](https://vtu.ac.in/b-e-scheme-syllabus/) | `PAGE_VERIFIED`, `DETAILS_VERIFIED`; CSE applicability unresolved; not import-ready |
| `1BESC104E/204E` | `ESSENTIALS OF INFORMATION TECHNOLOGY` | `Essentials of Information Technology` | ESC-I S1 or ESC-II S2; either cycle | **UNRESOLVED**. The current index and scheme list it as an ESC option, but do not explicitly state CSE eligibility. The general unrelated-course rule makes CSE eligibility uncertain because the title is information technology and CSE/IT are related; this is an interpretation, not an explicit VTU statement. | Required choice among alternatives; not mandatory as a particular course | 3 / `3:0:0:0` | 50 / 50 / 3 h theory | [Course sheet p. 1](https://vtu.ac.in/pdf/UG2024/1BESC104E.pdf#page=1); [Physics mapping pp. 2, 6](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=2); [Chemistry mapping pp. 2, 5](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=2); [VTU index](https://vtu.ac.in/b-e-scheme-syllabus/) | `PAGE_VERIFIED`, `DETAILS_VERIFIED`; exact code discrepancy remains: the course sheet prints `BESC104E/204E` without a leading `1`, while the current index/scheme print `1BESC104E/204E`; not import-ready |

The exact course-sheet code/title values above are preserved separately from the scheme/index title. The A title differs between `BUILDING SCIENCE AND MECHANICS` on the course sheet and `Building Sciences & Mechanics` in the scheme/index. The C title differs by `and` versus `&`. The E code has a leading-`1` discrepancy. These differences are not merged or normalized for import.

The general ESC rule is explicit in [Chemistry Group p. 2](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=2): students must select two courses that do not belong to their admitted programme/stream. It does not publish the CSE-eligible subset. The CSE stream list is explicit in [Chemistry Group p. 3](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=3), but that list does not map individual ESC options to CSE. Therefore CSE applicability for A–E remains unresolved; an interpretation from the general rule is not an explicit VTU eligibility statement.

### Phase 2E.3 closure: CSE PSC/PSCL, ESC and project evidence

The current official VTU index lists 11 programme-specific courses and 11 programme-specific course laboratories. It also lists `1BPRJ258` as `Interdisciplinary Project-Based Learning`. The current Physics/Chemistry cycle schemes list the CSE stream and the general PSC/PSCL rule, but they do not publish an exact CSE-to-PSC or CSE-to-PSCL code mapping.

**CSE-specific PSC/PSCL requirement:** VTU explicitly says each student must select and pass the PSC and PSCL that correspond to the student's admitted programme stream. It also says interdisciplinary programmes may choose PSC/PSCL from relevant streams, including CSE, as applicable. These statements establish the requirement category, not an exact CSE course code. The current first-year cycle schemes use generic `1Bxxx105x` / `1BxxxL107x` placeholders in the schedule and list all PSC/PSCL options without a CSE mapping. The current CSE S3–S8 scheme is a later-semester source and does not establish a first-year CSE PSC/PSCL code.

The official index's exact candidate course identities are:

| Category | Exact printed code pair | Exact printed title | CSE mapping evidence | Status |
|---|---|---|---|---|
| Programme-specific course | `1BEIT105/205` | `Programming in C` | Listed under Programme Specific Courses I/II. The course sheet confirms code/title/details on p. 1. No official source maps CSE to this code. | `PAGE_VERIFIED`, `DETAILS_VERIFIED`; CSE applicability unresolved; not import-ready |
| Programme-specific course lab | `1BPOPL107/207` | `C Programming Lab` | Listed under Programme Specific Courses Laboratory I/II. The course sheet confirms code/title/details on p. 1. No official source maps CSE to this code. | `PAGE_VERIFIED`, `DETAILS_VERIFIED`; CSE applicability unresolved; not import-ready |

These two exact candidate codes are not assigned to CSE. `1BEIT105/205` and `1BPOPL107/207` remain source-listed programme-specific options only. The evidence needed to establish CSE-specific codes is an official CSE-stream first-year mapping/circular that explicitly maps CSE to the exact PSC and PSCL codes, or an official VTU clarification. A title-only inference is not accepted.

**Common, programme-specific and interdisciplinary distinction**

- **Common:** `1BIDTL158` is `Any Dept` in the cycle schemes and is mandatory S1. `1BPRJ258` is a combination-of-departments/interdisciplinary project course in the scheme and is mandatory S2.
- **Programme-specific:** the official index lists 11 PSC and 11 PSCL options. CSE's exact PSC/PSCL code is unresolved.
- **Interdisciplinary:** `1BPRJ258` is the interdisciplinary project course. The PSC/PSCL note allows interdisciplinary programmes to select from relevant streams, including CSE, but that rule does not make CSE an interdisciplinary programme or assign CSE an exact PSC/PSCL code.

**`1BPRJ258` title discrepancy:** the current [Physics Group p. 5](https://vtu.ac.in/pdf/UG2024/phycyc.pdf#page=5), [Chemistry Group p. 4](https://vtu.ac.in/pdf/UG2024/chemcyc.pdf#page=4), and current official index print `Interdisciplinary Project-Based Learning`. The [course sheet p. 1](https://vtu.ac.in/pdf/UG2024/1BPRJ258.pdf#page=1) prints `Interdisciplinary Project Work`. The sheet's code `1BPRJ258`, semester `1/2`, credits 1, hours `0:0:2`, CIE/SEE 50/50 and examination type `Presentation/Practical/MCQ` are clear. No authoritative source resolves which title is final. Do not select a preferred title. Evidence needed: an approved corrected syllabus sheet or final scheme/index correction, or a VTU circular/clarification explicitly resolving the title. Until then retain `AMBIGUOUS`.

**Duplicate check:** `1BIDTL158` appears in the mandatory S1 schedule and the project-course list; `1BPRJ258` appears in the mandatory S2 schedule and the project-course list. These are intentional cross-list references to the same exact code, not separate records. `1BESC104A–E` are separate ESC alternatives; I/II codes are paired identities in one course sheet, not duplicate records. `1BEIT105/205` and `1BPOPL107/207` appear only in the PSC/PSCL option lists and remain unresolved CSE candidates. No exact code is duplicated across the mandatory, ESC, PSC/PSCL and project-course lists except the intentional mandatory/project references above. Exact printed codes are preserved; titles are not used to merge records.

### Source verification limits

- The official current VTU page lists 14 syllabus documents mapped by the two cycle schemes to CSE/common cycle slots. Each linked syllabus page 1 was visually checked. The 2025 cycle schemes are version `01.09.2026 V10`; their schedule and mapping pages are cited above.
- Circular 2975 applies to the updated Basic Science and Electrical & Electronics Engineering files and says those files replaced earlier web copies. The current CSE mathematics/Physics/Chemistry links are the replacement sources where applicable. It does not enumerate individual course changes.
- Course-sheet template labels are not substituted for scheme categories: e.g. the `1BAIA103/203` sheet has a generic template header while the scheme classifies it as ETC.
- The previous sample's `BESC104E/204E` is not automatically a CSE ESC selection; `1BEMEL107/207` is not a confirmed CSE PSC/PSCL; neither is included in the 14-record CSE count.

## 5. First-year source and applicability gaps

- Generic codes such as `1BMATx101`, `1BPHYx102`, `1BXXX104x`, and `1Bxxx105x` are scheme placeholders, not importable course codes. The CSE codes are taken from the stream-specific mapping tables and linked syllabus PDFs.
- The official schemes establish both Physics- and Chemistry-cycle CSE paths but do not assign an individual CSE cohort/institution to a path.
- The mandatory CSE PSC/PSCL code assignments remain unresolved; ESC options are listed but their permitted CSE subset is not stated. Do not use representative option subjects as confirmed CSE subjects.
- The current cycle schemes and course-group mapping notes do not explicitly map CSE to exact first-year PSC/PSCL codes. `1BEIT105/205` and `1BPOPL107/207` are exact source-listed candidates only, not CSE assignments.
- The current CSE S3–S8 scheme does not establish first-year CSE PSC/PSCL eligibility.
- The ten ESC-I/II exact course codes are page-verified and detail-verified, but CSE applicability remains unresolved. No ESC option is import-ready for CSE without an explicit CSE subset or authoritative CSE eligibility rule.
- `1BPRJ258` remains ambiguous because the current scheme/index title differs from the course-sheet title.
- The two Kannada documents are conditional alternatives; the reviewed source pages do not state the individual student eligibility rule.
- The CSE-specific PDF `1BPRJ258` and scheme/index title mismatch remains unresolved.
- The `1BESC104E/204E` code is confirmed by the official index and printed syllabus; the leading `1` in the PDF filename is not part of the printed course code. Its index category and syllabus template header conflict, and eligible programmes remain unknown. The official index also links `1BEMEL107/207` to a PDF whose filename ends in `105.pdf`; the printed code is clear, but the link/file naming discrepancy and eligible programmes remain unresolved. The EEE syllabus filename `34eeeyll.pdf` is unusual and remains uninspected.
- Circular 5018 references Python Programming `1BEC305` and alternative Data Structures Using C `1BET305` for a specified 2022-scheme/readmitted cohort. Do not treat this as a general course replacement for all 2025-scheme students without reviewing the full circular and confirming applicability.
- Notification 1861, circulars 3748/4065, and the 3076 S3–S8 update remain link-discovered but not content-verified. Circular 2975 is verified at page 1, but it does not enumerate the updated subject codes or individual content changes.
- The CSE-allied feedback document dated 2 January 2026 remains **DRAFT/FEEDBACK** unless an official final-approved replacement is found. It is not used as final syllabus evidence here.

## 6. Missing programme and semester coverage

- S1/S2: the CSE stream has a 14-record verified syllabus inventory. Required ESC/PSC/PSCL selections are not fully mapped to CSE, and no rule assigns a particular CSE cohort to Physics versus Chemistry cycle. Other Pathfinder branches remain unverified.
- S3/S4: official scheme/syllabus links exist for many mapped programmes, but most linked PDFs were not inspected page by page. ECE has an S3 link with no S4 link in the listing row reviewed; Aerospace and Aeronautical list S3 syllabus links with S3–S4 schemes; IT has a listed programme title with no linked scheme or syllabus; Environmental Engineering and Industrial & Production Engineering (Auto) appear without programme-specific links in their rows.
- S5–S8: no complete set of detailed programme-specific course syllabi was verified. A scheme labelled S3–S8 is not evidence that the detailed syllabus pages for all those semesters are present or verified.
- Shared CSE/allied S3 documents and programme-specific S4 links require per-programme course applicability checks. No generic placeholder may be substituted for a missing course code or course.
- The current official page has subsequent updates and circulars; not every notice or superseding document has been inspected.

## 7. Import-readiness and verification status rules

Use these exact statuses:

- `DISCOVERED` — official link or course reference found, document not inspected.
- `PAGE_VERIFIED` — course code and title visually confirmed on an official document page.
- `DETAILS_VERIFIED` — credits and assessment details also confirmed.
- `APPLICABILITY_VERIFIED` — programme and semester applicability confirmed.
- `IMPORT_READY` — all required fields and applicability sufficiently verified.
- `INCOMPLETE` — required evidence is missing.
- `AMBIGUOUS` — multiple programme or course interpretations remain.

A course is not import-ready merely because VTU links a PDF. Before any future import, authoritative evidence must establish the programme, semester, course code, title, applicable scheme, and source currency against relevant updates. Credits and assessment fields must be verified before those fields are imported. Draft, feedback, provisional, or superseded material must not be used as final curriculum.

## 8. Decisions still pending

- Confirm the intended VTU mapping for `IT`, `CSEAI`, and `INSTRU`; keep the six existing branch conflicts unresolved pending approval.
- Confirm which cycle applies to each CSE cohort/institution.
- Obtain an official CSE-stream first-year mapping/circular for the exact CSE PSC and PSCL course codes.
- Obtain an official CSE-specific ESC-I/ESC-II eligibility list or clarification.
- Resolve the `1BPRJ258` title discrepancy and the HSMS language-choice eligibility rule.
- Approve any future import separately; `IMPORT_READY` is source evidence only and no import is authorized by this audit.

## Audit boundary

Only documentation was updated. No database was accessed, no SQL or migration was executed, no application source was modified, and no branch or subject IDs were changed.
