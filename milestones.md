### 2.11 — Server Campaign Runtime
- [x] Create the server-scoped ownership and initialization layer for quest definitions, reward definitions, and advancement services.
- [x] 2.11.1 — Server Runtime Lifecycle
- [x] 2.11.2 — Campaign Definition Registration
- [x] 2.11.3 — Unified Service Access
- [x] 2.11.4 — Player Campaign Lifecycle
- [x] 2.11.5 — Server Authority and Validation
- [x] 2.11.6 — End-to-End Runtime Integration Tests

### 2.12 — Minecraft Gameplay Integration
- [x] 2.12.1 — Crafting Detection
- [x] 2.12.2 — Item Acquisition Detection
- [x] 2.12.3 — Objective Event Routing
- [x] 2.12.4 — End-to-End Gameplay Test

### 2.13 — Data-driven quest definitions (JSON)
- [x] 2.13.1 — JSON Schema Design
- [x] 2.13.2 — JSON Parsing and Model Conversion
- [x] 2.13.3 — Campaign Registry and Cross-Definition Validation
- [x] 2.13.4 — Data Pack Loading and Runtime Integration
- [x] 2.13.5 — Safe Campaign Reloading and Save Compatibility
- [x] 2.13.6 — End-to-End JSON Campaign Testing

### 2.14 — Objective Event Integration
- [x] 2.14.1 — Create Dependency and Development Environment
- [x] 2.14.2 — Create Objective Contracts and Attribution Rules
- [x] 2.14.2.1 — Define server-side Create event types and immutable event records
- [x] 2.14.2.2 — Design persistent machine ownership and registration
- [x] 2.14.2.3 — Automatic Machine Ownership
- [x] 2.14.2.4.1 — Resolve owners for machine events
- [x] 2.14.2.4.2 — Create Objective Definitions, Matching and Routing
- [x] 2.14.3 — Kinetic Power Detection
- [x] 2.14.4 — First Mechanical Processing Objective
- [x] 2.14.5 — Generic Machine Processing and Automation (basic in-world progress confirmed by user, 2026-10-28)
- [x] 2.14.6 — Campaign-system fixture and progression smoke test (user confirmed, 2026-10-28; final campaign design deferred)
- [x] 2.14.7 — Basic Create integration checkpoint accepted (ownership confirmed by user, 2026-10-28; new restart/multiplayer checks remain unverified)

### 2.15 — Client Synchronization and Visibility
- [x] 2.15.1 — Authorized Player State Model: active quest, objective progress, ingredient quantities, completed history and earned rewards; exclude future quests and unearned rewards. Completed; automatic checks passed, accepted for commit without a manual game test.
- [x] 2.15.2 — Server-to-Client Synchronization: player-scoped delivery, batching, join/rejoin and reload refresh (automatic and full Create+ live checks passed; user confirmed 2026-10-28).
- [ ] 2.15.3 — Client Action Requests: server-validated Advance and Claim requests bound to the packet sender; no client-supplied progress or target UUID. Implemented; automatic checks passed, live acceptance deferred to 2.15.6 by developer.
- [ ] 2.15.4 — Client State Consistency: monotonic revisions, correlated action/snapshot reconciliation, connection clearing. Implemented; expanded automatic checks passed at `6dbd576`, grouped live acceptance at 2.15.6.
- [ ] 2.15.5 — Restrained Progress Feedback: shared committed objective-completion feedback; ordinary progress stays in synced state. Implemented; Gradle and committed-progress regression passed at `6dbd576`; live acceptance pending.
- [ ] 2.15.6 — Practical Synchronization Tests: check authorized visibility, progress updates, advance/claim, duplicate rejection and reconnect using small fixtures. Combined Windows build and all nine regression suites passed (2026-12-27, `64f84b0`); live acceptance pending. Two-account testing remains a separate gate until available.

### 2.16 — Quest and Reward UI
- [ ] Player-facing journal, ingredient lists, manual advancement and reward claiming — implemented candidate (Active Quest, History, Rewards); full Windows Gradle and projection regression passed at `64f84b0`; live checks pending.
- [ ] Graduated hints — implemented candidate; server-disclosed progressive hints and full pack/schema regression passed; Windows Gradle passed at `64f84b0`; live acceptance pending.
- [ ] Active quest HUD and player-facing milestone notifications — implemented candidate; functional HUD regression and full Windows Gradle passed at `64f84b0`. Actual GUI-scale, other overlay compatibility and visual polish remain.
- [ ] Combined playable journal and synchronization acceptance — manual testing deferred by developer.


### 2.17 — Cooperative Workshops
- [ ] Bounded area registration item and explicit enrollment — implemented candidate; closed by default, equal member permissions and no overlapping areas.
- [ ] Persistent workshop membership and effective Create ownership — implemented candidate; separate NBT, immediate departure revocation and individual campaign attribution. Standalone Java 21 directory and Gradle NBT regressions passed at `40331f3` (all ten suites).
- [ ] Two-account acceptance (joining, closing, independent credit, restart, leaving and Crushing Wheel deduplication) — deferred; see `docs/tests/2.17-workshops.md`.


### 2.18 — Campaign Authoring Tools
- [ ] 2.18.1 — Strict JSON and actionable resource/field diagnostics, aggregated invalid/missing quest resources, explicit startup error — implemented; Python checks and Windows build passed; Minecraft live acceptance pending.
- [ ] 2.18.2 — Standalone native-format desktop editor and CLI — implemented; offline regression and Windows build passed; editor approved by developer.
- [ ] 2.18.3 — Ordered progression, mandatory/optional requirements, materials and reward visualization — implemented, offline report verified on eight quests.
- [ ] 2.18.4 — Validated full datapack export/draft copies and runtime-parser preflight — Python roundtrip and Windows build passed. See `docs/tests/2.18-authoring.md`.

### 2.19 — Release hardening and integrated acceptance
- [x] 2.18 Windows build and editor approved by developer at `732bc00`.
- [ ] 2.19.1 — World structural contract, legacy adoption, history/reward validation and corrupt-list refusal — implemented candidate; real filesystem regression and Windows build passed at `13ad4f7`; live verification pending.
- [ ] 2.19.2 — Durable reward claim-intent review and conservative anti-replay — implemented candidate; refused/reopened/uncertain filesystem cases passed. Windows build passed; actual player/campaign crash durability and compensation remain open.
- [ ] 2.19.3 — Production command gating and operator-only recovery, snapshot capacity preflight — implemented candidate; Windows build passed at `13ad4f7`, live checks pending.
- [ ] 2.19.4 — Consolidated live acceptance, performance/compatibility and remaining release risks (including pagination if needed, packaging, final content distribution) — implementation candidate (external acceptance fixture, actual JAR verification, deterministic packaging and isolated server profile); Windows release candidate build passed at `5605da5`; consolidated live gate pending. See `docs/tests/2.19.4-integrated-acceptance.md`.

### 2.20 — Campaign design and content production
- [x] 2.19.4 automated build/staging confirmed at `5605da5` (user report); separate live gate remains open.
- [ ] 2.20.1 — First chapter Foundations: five native draft quests, 14 objectives, progressive hints, modest rewards, external ZIP and runtime authoring regression; offline source/export checks passed, new Windows build and design approval pending.
- [x] 2.20.2 — Installed Create+ static content catalog and dependency audit: actual profile export supplied (149 JARs, 7,601 candidates, 5,804 language entries); 107 selected recipes mapped, full derived inventory and revised campaign proposal recorded. **Design approval, active recipe/registry and nested Aeronautics inspection remain pending.** See `docs/campaign/2.20.2-createplus-audit.md`.
- [ ] 2.20.3 — Scale and Heat: four appended quests, 13 new objectives and 39 new hints, combined 9-quest draft and external ZIP preserving Foundations; static recipe/checklist correspondence and offline pack checks passed; new Windows build and survival acceptance pending. See `docs/campaign/2.20.3-scale-and-heat.md`.
- [ ] 2.20.3 follow-up — Movement and Precision: Saw/Deployer belt/depot and final sequenced-assembly operation support implemented candidate; JDK-only scope regression and offline fixture validation passed. Windows build confirmed by developer at `16153fc`; live Mixin/recipe acceptance pending. See `docs/tests/2.20.3-precision-processing.md`.
- [ ] 2.20.3 — Chapter III Movement and Precision: four appended quests, 11 objectives, 33 hints; combined 13-quest native draft, source/ZIP and static catalog checks passed; Windows Gradle confirmed at `b40a378`; live acceptance pending. See `docs/campaign/2.20.3-movement-and-precision.md`.
- [ ] 2.20.3 follow-up — Mechanical Arm: distinct MACHINE_TRANSFER objective, accepted quantities, owner/workshop routing, native schema/editor and focused acceptance pack implemented; JDK-only and Python regressions passed. Windows build confirmed at `25cf613`; live checks pending. See `docs/tests/2.20.3-arm-transfer.md`.
- [ ] 2.20.3 follow-up — Pump/Spout: MACHINE_FLUID_TRANSFER and accepted filling, explicit Spout ownership, authoring schema/editor and focused fixture implemented. JDK-only and Python regressions passed; Windows build confirmed at `463b4ab`; live checks pending. See `docs/tests/2.20.3-fluid-processing.md`.
- [ ] 2.20.3 follow-up — Encased Fan: existing MACHINE_PROCESS trigger for actual washing/smoking/blasting/haunting output, loose items and Belt/Depot acceptance, finishing-fan ownership, editor support and dedicated four-mode fixture. JDK-only and 12 Python tests passed; Windows build confirmed at `d092e0b`; live checks pending. See `docs/tests/2.20.3-fan-processing.md`. Chapter IV subsequently authored after developer resumed campaign development.
- [ ] Live acceptance correction — reported Journal blur fixed by ordering the background phase before custom drawing; compact right-centered HUD defaults and independent notice placement implemented. Standalone HUD regression passed; developer screenshot confirmed tracker anchor, Journal blur retest not separately confirmed.
- [ ] Live acceptance HUD refinement — independent pixel-aligned 67% HUD scale and persisted K-to-book minimize/expand, independent hide and Journal controls. Standalone geometry and existing HUD regressions passed; developer confirmed Windows build and HUD works perfectly at `f1e903e`. Broader live gates remain open.
- [ ] 2.20.3 — Chapter IV The Factory Network: six appended quests, 21 objectives, 63 hints; 19-quest combined native draft and external ZIP, 13 Python tests and source/static catalog checks passed. New Windows parser/capacity build and real survival balance pending. See `docs/campaign/2.20.3-factory-network.md`.
- [ ] 2.20.3 follow-up — append-only campaign continuation: exact locked prefix, explicit one-startup approval, atomic contract lineage, completed-prefix resumption and retained claim intent storage; standalone filesystem tests passed; Windows build and controlled copy upgrade pending. Developer requested deferring pacing/reward review until later. See `docs/tests/2.20.3-append-campaign.md`.
- [ ] 2.20.4 — Final chapter flow and reward balance, schema/runtime capacity, fresh survival playthrough and final distribution review. See `docs/campaign/2.20-campaign-design.md`.
