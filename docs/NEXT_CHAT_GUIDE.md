# The Age of Machinery — fresh-chat continuation guide

> **Append-only campaign continuation candidate:** developer started the real 19-quest survival draft and felt progression was a little fast; review pacing and rewards later rather than rewriting the active campaign. Added explicit startup-only exact-prefix extension, persistent contract lineage, staged completed-player resumption and retained reward claim intents. Standalone filesystem regression passed; Windows Gradle and controlled live upgrade pending. [Append-only upgrade](tests/2.20.3-append-campaign.md). No new quests or modifications to the existing draft. Chapter V follows after validation.

> **2.20.3 Chapter IV — The Factory Network:** developer confirmed `f1e903e` Windows build and HUD behavior, and chose to resume the playable campaign. Six appended quests, 21 objectives and 63 hints; complete combined draft has 19 quests, 59 objectives and 177 hints. Earlier 13 quest files unchanged. Static recipe/checklist audit and all 13 Python tests passed; new Windows runtime parser/capacity build and live survival verification pending. [Chapter IV](campaign/2.20.3-factory-network.md). Use only the combined Factory Network ZIP in a fresh survival world. Rewards remain provisional; no runtime or save changes.

> **Live acceptance HUD refinement:** developer screenshot confirmed the compact tracker at the right-center anchor and requested smaller lettering plus collapse to a book icon. Quest HUD now defaults to 67% of vanilla GUI scale, snapped to whole framebuffer font pixels; `K` (remappable Minimize / Expand Quest Tracker) switches to a book icon at the same anchor and persists the preference. Existing full-hide control and `J` Journal remain separate. Standalone HUD regression passed; developer confirmed Windows build and behavior at `f1e903e`. No campaign or reward changes in that UI commit.

> **Live acceptance UI correction:** developer confirmed Windows Gradle at `d092e0b`; initial Core Acceptance screenshots showed blurred custom Journal content and an oversized top-left tracker. Journal now renders its panel after vanilla background blur; compact 168-GUI-pixel tracker defaults to middle-right, with at most two unfinished objectives and independent notice placement. Existing client configs may retain `rightAligned = false`; close Minecraft and set `questHud.rightAligned = true` and `centerVertically = true` in `run-createplus/config/theageofmachinery-client.toml`. Standalone HUD regression passed; Windows build and visual retest pending. Feature development paused until live acceptance.

> **2.20.3 Encased Fan candidate:** developer confirmed Pump/Spout Windows build at `463b4ab`. Added actual washing, smoking, blasting and haunting output evidence on loose items, belts and depots, attributed to the finishing installed fan. Existing item processing trigger and editor; dedicated four-mode fixture; JDK-only and 12 Python tests passed. Windows build confirmed at `d092e0b`; live checks pending. [Fan acceptance](tests/2.20.3-fan-processing.md). The 13-quest campaign is unchanged; Chapter IV next.

> **2.20.3 Mechanical Pump/Spout candidate:** developer confirmed Mechanical Arm Windows build at `25cf613`. Added `MACHINE_FLUID_TRANSFER` mB evidence from actual network destination fills with unambiguous upstream pump attribution, Spout item output commitment, and explicit nonkinetic Spout ownership. Schema/editor and focused acceptance pack updated; JDK-only and 11 Python tests passed. Windows build confirmed at `463b4ab`; live acceptance pending. [Fluid acceptance](tests/2.20.3-fluid-processing.md). The 13-quest draft is unchanged; Fan candidate implemented; Chapter IV next.

> **2.20.3 Mechanical Arm transfer candidate:** developer confirmed Chapter III Windows build at `b40a378`. New `MACHINE_TRANSFER` observes actual accepted Arm deposits, including partial quantities; separate from processing, pickup and rotation. Owner/workshop attribution, schema, editor and dedicated fixture integrated. JDK-only and Python regressions passed; Windows Gradle confirmed at `25cf613`; live checks pending. [Arm acceptance](tests/2.20.3-arm-transfer.md). The 13-quest campaign is unchanged; fluid adapters implemented candidate; fan adapter next.

> **2.20.3 Chapter III — Movement and Precision:** developer confirmed the full Windows Saw/Deployer build at `16153fc`. Four new quests extend the native draft to 13 quests, 38 objectives and 114 hints, preserving all nine preceding definitions. Static catalog and offline source/ZIP checks passed; combined draft Windows Gradle confirmed at `b40a378`; live acceptance pending. [Chapter III design and workflow](campaign/2.20.3-movement-and-precision.md). The Arm transfer candidate is now implemented.

> **2.20.3 Movement and Precision processing candidate:** Mechanical Saw, Deployer belt/depot and final sequenced-assembly outputs now route through real processing evidence. Incomplete assembly, saw packages, unprocessed input and unretained depot overflow are excluded. JDK-only regression and offline fixture checks passed; Windows Gradle confirmed at `16153fc`; live Mixin/gameplay validation pending. [Focused acceptance fixture and guide](tests/2.20.3-precision-processing.md). No schema or protocol change; Chapter III is now authored, actual Arm transfer candidate now implemented.

> **2.20.3 Scale and Heat draft:** four appended quests for brass, steel, wheel operation/sand and bronze; combined 9-quest external native pack preserves the five Foundations files and IDs. All 13 new objectives match the supplied catalog, source/ZIP validation passed; included in developer-confirmed Windows build at `16153fc`, in-game acceptance pending. See [chapter workflow](campaign/2.20.3-scale-and-heat.md). No runtime or schema changes.

> **2.20.2 content audit:** developer supplied the actual Create+ catalog: 149 JARs, 7,601 static recipe candidates, 5,804 language entries and one language read warning. [Installed content and revised campaign proposal](campaign/2.20.2-createplus-audit.md) and 107 selected dependency recipes mapped. Foundations Create recipes match static evidence; Aeronautics active/nested content is still unknown. No new runtime code; design approval, survival balance, live integration and 2.20.1 full Windows build remain unconfirmed.

> **2.19.4 verified build:** developer confirmed `prepareReleaseCandidate` succeeded at `5605da5` after correcting Windows checkout line-ending parity. Consolidated live acceptance, dedicated-server compatibility and actual crash investigation remain pending. [Integrated acceptance](tests/2.19.4-integrated-acceptance.md). Protocol 4; update both sides.

> **2.18 verified:** developer confirmed the full Windows Gradle build at `732bc00` and approved the standalone editor. Minecraft live acceptance remains deferred.

> **2.18 authoring tools candidate — 27 December 2026:** native JSON desktop editor and CLI validation, linear progression report, safe draft/ZIP export, shared strict Java document reader and aggregated resource diagnostics. Python functional regression and the eight-quest folder/ZIP validation passed; Java syntax checked, full Windows Gradle build and desktop/live acceptance pending. [Authoring guide](tests/2.18-authoring.md).

> **2.17 build verification:** Windows Gradle build at `40331f3` succeeded in 11s on 27 December 2026; all ten regression tasks passed, including workshop NBT roundtrip and malformed save rejection. Live multiplayer acceptance remains deferred.

> **2.17 cooperative workshops candidate — 27 December 2026:** implemented voluntary area registration and equal membership, separate persistent workshop data, and membership-aware Create objective credit. Standalone Java 21 directory regression passed; Windows Gradle including NBT regression passed at `40331f3`; combined live acceptance remains pending. [Workshop acceptance guide](tests/2.17-workshops.md).

> **Build-verified playable checkpoint — 27 December 2026:** developer confirmed `git pull --ff-only` to `64f84b0` and Windows `gradlew.bat build`: BUILD SUCCESSFUL in 7s, all nine regression suites passed (16 actionable tasks: 13 executed, 3 up-to-date). Compilation reported two non-blocking removal warnings for the explicit MOD bus annotation in `JournalKeyMappings`, plus the existing Gradle 10 deprecation warning. Actual in-world Journal, hints, HUD, Create+ overlay compatibility and combined 2.15.6 acceptance remain pending; do not infer them from the build. No source changes were made to this verified checkpoint.

> **2.16 HUD and notifications implementation candidate — 27 December 2026:** active quest tracker uses accepted authorized snapshots, with mandatory-first unfinished objective rows, quantities, progress bars, advancement readiness and earned unclaimed reward count. Routine progress/new-quest chat is replaced by brief observed-transition notices; Journal actions report inside the Journal, explicit diagnostic commands retain their result chat. Initial/reconnect and same-revision refreshes do not replay notices. Persisted client-only settings control tracker, notifications, anchor and offsets; `/tamclient hud` or remappable Toggle Quest Tracker controls the tracker. Standalone HUD, journal and hint regressions passed; full Windows Gradle build now confirmed at `64f84b0`; real Create+ rendering/overlay compatibility remains pending. [Grouped acceptance](tests/2.16-hud.md).

> **2.16 progressive hints implementation candidate — 27 December 2026:** active incomplete objectives may author three ordered hints; the server reveals only the requested next tier, through the existing sender/session/revision/rate/replay action path. Hints are free, session-scoped, do not advance progression, and reset on logout/advancement. Unrevealed tiers and historical/future hints are omitted from ordinary snapshots. All 27 provisional objectives have hints. Protocol version is now 3; both sides must update. Standalone disclosure/journal regressions and complete pack/schema validation passed; full Windows Gradle build confirmed at `64f84b0`; live acceptance remains pending. [Combined acceptance](tests/2.16-hints.md).

> **2.16 Quest Journal implementation candidate — 27 December 2026:** implemented Active Quest, History and Rewards tabs using only the authorized client snapshot; remappable **J** key, `/tamclient journal`, live objective quantities, authored ingredient requirements, manual Advance and earned-only Claim controls. Shared action requests retain server authority and existing session/revision checks. The journal projection regression and full Windows Gradle build passed at `64f84b0`; in-game UI validation remains pending. The developer requested postponing manual tests, including 2.15.6, until a larger playable checkpoint. See [combined journal acceptance](tests/2.16-journal.md). The latest developer-confirmed full build is `64f84b0`.

> **2.15.5 implementation candidate — 27 December 2026:** removed per-item progress chat; all runtime objective sources now announce only a committed incomplete-to-complete transition, while progress continues to synchronize normally. Developer-confirmed Windows Gradle build at `6dbd576` passed on 27 December 2026, including all six regression suites; combined live checks remain pending. The 2.15.6 acceptance guide is [ready](tests/2.15.6-sync-acceptance.md); preserve the prior successful build evidence without claiming subsequent candidates are fully validated.

> **2.15.4 implementation candidate — 27 December 2026:** continued from the developer’s build-passing 2.15.3 checkpoint `a5e565f`. Client state now reconciles action replies with authoritative revisions, blocks overlapping requests, rejects revision rollback and clears invalid sessions. Developer-confirmed Windows Gradle build and expanded action/network regressions passed at `6dbd576`; no live acceptance yet. The developer deferred manual checks until the combined 2.15.6 acceptance. See [the consistency guide](tests/2.15.4-consistency.md). Do not mark either live gate passed yet.

> **Current work — 2.15.3 implemented, live acceptance pending (28 October 2026):** 2.15.2 was accepted, committed and pushed as `b2246eb`. New `CampaignActionPayload`, result packet, server policy/ledger/handler and `/tamclient advance` / `claim <questId> <rewardId>` route actions through the authoritative runtime. The player comes only from the packet context. Automatic codec/freshness/replay/rate/reply-correlation regressions and null analysis pass. Use [the short guide](tests/2.15.3-actions.md) to test early denial, valid client advancement and one-time claim after restarting the full Create+ client. Do not mark the new live path passed yet. No machines/datapack are needed. User authorizes commit/push after completed checks; include commit title/description after acceptance, then proceed to 2.16 after the combined 2.15.6 live gate. Campaign design remains deferred.

**Checkpoint:** 2026-12-27 · **2.20.3 fluid-processing candidate; latest confirmed full Windows build `25cf613`; grouped live acceptance deferred**
**Working branch:** `feature/2.15.3-local-candidate` (do not switch to develop or merge until ready).
**Repo (local):** `C:\the-age-of-machinery`  
**Minecraft:** 1.21.1 · **NeoForge:** 21.1.233 · **Java:** 21  
**Full pack:** Create+ Modrinth `6.0.0-alpha-f` in an **isolated Gradle development client** `run-createplus/`  
**Create:** 6.0.10 (Maven `6.0.10-280`); Ponder 1.0.82, Flywheel 1.0.6, Registrate MC1.21-1.3.0+67  
**Mod ID:** `theageofmachinery` · **Java root:** `com.TheAgeOfMachinery`

> This guide consolidates the available 2.14.2 documentation, recovered test datapack and the 2.14.3/2.14.4 work discussed in chat. The current local source tree, exact latest commit SHA, and full test log are **not accessible from this document**, so confirm class/package names and recent edits against the checked-out project before refactoring. The developer reports successful build and tests for 2.14.4 and confirms it was committed. Do **not** ask to rebuild/retest the completed milestone without a concrete regression reason.

## 1. Context and completed architecture

The project is a spoiler-conscious quest/progression addon for Create/Create+, not a standalone new progression engine. Server-side `CampaignRuntime`, `CampaignSavedData` (NBT FormatVersion 3), `QuestManager` and an ordered JSON server data-pack campaign are the only authoritative quest state. One active quest per player, mandatory objectives gate **manual** advancement, optional objectives remain until advancement, earned rewards then become independently claimable. Do not disclose future quests or the current quest's unearned rewards in player-facing UI.

**2.12:** `CRAFT_ITEM`, `PICKUP_ITEM` route real crafting and ground-item pickup events into active quest objectives; debug `/tamruntime` supports controlled testing.

**2.13:** data-pack quest JSON with `formatVersion: 1`, `campaigns/main.json` ordered manifest, strict parser/assembler/registry validation, ingredient metadata, server data-pack loading, presentation-only in-session `/reload`. Structural live changes are rejected; structural modifications across restarts are **not** yet migration-safe (P-003). `requiredAmount: 0` previously caused a poorly diagnosed failure (I-011).

**2.14.1:** Gradle dependency/runtime integration for Create 6.0.10; development runs the **entire Create+ modpack** directly via `runClient` into isolated `run-createplus/` with IDE debugging. A separate agent resolved a previous **Java environment issue** that prevented launch. Its precise settings are not recorded; preserve the working Java/Gradle setup. Do not advise replacing it with manual JAR copying into Modrinth.

**2.14.2:** machine event data contracts and player attribution:

- `MachineLocation` uses dimension + block coordinates; persisted machine/installation ownership with `MachineOwnershipRegistry` and `MachineOwnershipSavedData`.
- Initial registered owner = the server-verified placing player. Store ownership as a set of UUIDs for future cooperative credit; no proximity or item-holder heuristics.
- Event types include `KineticPowerEvent`, `ProcessingCompletedEvent` and a common `CreateMachineEvent` contract.
- `CreateEventAttribution.resolve(ServerLevel, CreateMachineEvent)` resolves trusted installed machine and owner set.
- `CreateObjectiveRouter.route(ServerLevel, CreateMachineEvent)` matches **only each registered owner's own active quest** and applies server-authoritative, deduplicated progress.
- JSON objectives include `KINETIC_ACTIVE` (machine registry ID + minimum absolute RPM) and `MACHINE_PROCESS` (machine ID + item output ID).
- `/tamowner` and `/tamcreate` provide developer diagnostics and synthetic routing tests; synthetic events are not proof of actual production.

**2.14.3:** `CreateKineticMonitor` samples registered kinetic installations once per 10 server ticks; checks loaded, matching installation and valid `KineticBlockEntity`, nonzero finite effective RPM, no overstress and speed requirement. Valid activity produces a `KineticPowerEvent`. `/tamkinetic inspect` reports effective/theoretical RPM, overstress, speed requirements and registered installation ownership. Milestone was developer-reported built, tested and committed.

**2.14.4:** Mechanical Press real item processing on Create 6.0.10:

- `MechanicalPressBlockEntityMixin`: observes `onItemPressed` for loose-world-item outputs, `tryProcessOnBelt` for successful nonsimulated belt results, and establishes a scoped processing context for basin operations.
- `BasinBlockEntityMixin`: observes successful nonsimulated `acceptOutputs` while the press is applying a basin recipe.
- `MechanicalPressProcessingBridge`: validates the `ServerLevel`/installed press, aggregates `ItemStack` outputs by registry ID/count, emits `ProcessingCompletedEvent` and delegates to the existing ownership-aware router.
- The bridge avoids double counting Create's belt `onItemPressed` callback and the explicit belt processing output list.
- **Status:** developer reports build and 100% successful milestone tests, then committed. Final code may differ slightly from chat implementation; inspect actual committed source first.

## 2. Working commands, tests and data-pack content

Open PowerShell in the project root:

```powershell
cd C:\the-age-of-machinery
.\gradlew.bat build
.\gradlew.bat runClient
```

The `run-createplus` folder is a synchronized isolated development environment; the actual Modrinth Create+ profile must stay untouched. Use IDE breakpoints with source Gradle run/debug configuration. Do not propose excluding Fabric/Connector mods to make only a slim pack start. The previously encountered Connector clean-artifact failure was superseded by a Java environment fix.

Useful operator commands (confirm argument completion in the installed version):

```mcfunction
/tamruntime campaign
/tamruntime player
/tamruntime progress <objectiveId> <amount>
/tamruntime advance
/tamruntime reloadstatus
/tamowner info <x> <y> <z>
/tamkinetic inspect <x> <y> <z>
```

`/tamruntime progress` and `/tamcreate` are **synthetic** tests. Never use them when asserting that a real machine output completed an objective.

### Development-only 2.14.4 test datapack

Original file: `The_Age_of_Machinery_2.14.4_Test_Datapack.zip` (previously supplied; content verified). The ZIP contains:

```text
pack.mcmeta
 data/theageofmachinery/campaigns/main.json
 data/theageofmachinery/quests/prototype_first_workshop.json
 data/theageofmachinery/quests/prototype_first_tools.json
 data/theageofmachinery/quests/prototype_create_routing.json
```

The three-quest order is:

1. `theageofmachinery:prototype_first_workshop`: `gather_cobblestone` mandatory (16); `gather_logs` optional (8).
2. `theageofmachinery:prototype_first_tools`: `craft_crafting_table` mandatory (1); `craft_furnace` optional (1).
3. `theageofmachinery:prototype_create_routing` — **The First Powered Workshop**:
   - `power_mechanical_press`: mandatory, `KINETIC_ACTIVE`, `create:mechanical_press`, `minSpeed: 16`, amount 1.
   - `press_iron_sheets`: optional, `MACHINE_PROCESS`, machine `create:mechanical_press`, output `create:iron_sheet`, amount **3**.
   - Main reward 30 XP; optional press reward 15 XP.

Install the complete ZIP unextracted into `run-createplus/saves/<test-world>/datapacks/` and create/start a **disposable test world** with the pack active before gameplay. Verify `/datapack list enabled` and `/tamruntime campaign`; use a fresh player-state world when changing quest structures because live structural `/reload` is intentionally rejected. To reach the third quest in that fixture:

```mcfunction
/tamruntime progress gather_cobblestone 16
/tamruntime advance
/tamruntime progress craft_crafting_table 1
/tamruntime advance
/tamruntime player
```

For physical tests, place and power the press yourself, confirm ownership with `/tamowner info` and verify one actual produced Iron Sheet advances `press_iron_sheets` by exactly 1 (0/3, 1/3, 2/3, 3/3). Inspect actual Create recipe in Create+ if altered by the pack. Depot, moving belt, loose-world-item and item-producing basin compaction were included in the 2.14.4 test design. Do not infer that this fixture is the default released quest campaign: the built-in prototype has only two quests.

## 3. Historical 2.14.5 implementation plan — completed for basic progress detection

**Goal:** server-trusted `MACHINE_PROCESS` credit for **Millstone, Crushing Wheels and Mechanical Mixer**, including automation, batch sizes and byproducts, reusing the architecture that has already been tested with Mechanical Press.

### Implementation order

1. **Inspect live repository and APIs.** Read the current `build.gradle`, existing `MachineOwnershipRegistry`, `CreateObjectiveRouter`, all 2.14.4 bridge/Mixin sources, the Mixin JSON and the exact Create **6.0.10** classes. Do not guess API signatures, output timing or other-mod compatibility. Confirm which machine IDs the ownership registration currently supports before wiring any new adapters.
2. **Freeze 2.14.4 baseline.** Preserve existing Mechanical Press tests and ownership/kinetic checks. Establish debug log or breakpoint locations to confirm exactly one authoritative callback per successful operation.
3. **Map each machine's real success point.** For the Millstone and Crushing Wheels identify output creation or processing-finalization callbacks. For Mechanical Mixer distinguish its basin recipe success from Mechanical Press compacting and other basin machines. Record recipe input consumed, actual output list, quantities, position and server tick/operation identity.
4. **Choose a small shared processing-event adapter only after mapping.** Normalize trusted `(machine location, installation identity, machine block ID, output item ID, count, operation identity)` and feed `ProcessingCompletedEvent`/`CreateObjectiveRouter`; do not add a second quest manager or poll every inventory each tick. Make no assumptions that merely rotating machines guarantee a successful recipe.
5. **Address operation identity and scope safety.** Initial 2.14.4 draft used fresh UUIDs per output and a `ThreadLocal` with HEAD/RETURN cleanup for basin context. Review **committed** implementation and ensure no duplicate reports when different hooks fire, no stale context on exceptions or nested operations, no count for simulation, and no credit for leftovers/failed transfers.
6. **Tests in a dedicated data-pack world.** Build complete updated quest fixture with machine-specific optional outputs and `requiredAmount > 1`. If schema/datapack changes, provide the **full final `quest.schema.json`** and **ready-to-install whole ZIP**, not partial trigger fragments. Use a fresh test world for structural changes; `/reload` is text-only.
7. **Regression and commit.** Build, run the **full** Create+ `runClient` and manual tests; verify 2.14.4 press/2.14.3 kinetic still work. Then update README/FUTURE_CORRECTIONS and commit after user confirms results.

### Minimum acceptance matrix for 2.14.5

| Case | Expected |
|---|---|
| Millstone valid recipe completed | Credit produced item amount exactly once to registered owner if active objective matches |
| Crushing Wheels valid processing completed | Same, including whether bulk inputs generate multiple outputs |
| Mixer with Basin produces valid item output | Credit only actual successful mixing output to the correct mixer installation |
| Wrong item / wrong machine / inactive quest | No credit |
| Zero speed, overstress, no recipe, interrupted operation or simulation | No processing credit |
| Output count > 1, multiple distinct outputs/byproducts | Count precisely by item registry ID and actual quantity, not number of callbacks |
| Two or more production events in rapid succession | No duplicate credit and no missed results |
| Item pickup or `/give` of the same result | Does not masquerade as a processing event |
| Unregistered/destroyed/replaced machine | No arbitrary owner credit; installation identity checked |
| Full Create+ after changes | Existing Mechanical Press and live kinetic tests still pass, no Mixin conflicts |
| Save/restart and rejoin | No unexpected duplicate or lost quest progress; record precise limits of crash recovery |

**2.17 ownership overlay:** cooperative area registration, equal member admission control and membership-aware attribution are implemented. The personal machine installation registry is unchanged. Read [workshop acceptance](tests/2.17-workshops.md). Full build and two-player behavior remain explicit pending gates.

## 4. Other roadmap and risks not to forget

- **2.14.6:** author first genuine Create quest chapter via JSON/data packs, meaningful engineering tasks, first-use ingredient checklist **with quantities**, optional challenges/rewards and manual advancement.
- **2.14.7:** comprehensive Create+ in-world/regression testing, persistence, mods and world boundaries.
- **2.15:** spoiler-controlled client state/networking, Quest Journal/HUD, ingredient checklist UI, three graduated hints and independently claimable earned rewards. Replace noisy per-item quest messages (I-012).
- **I-011:** malformed pack (`requiredAmount: 0`) crashed/failed without useful visible diagnostics; determine startup vs `/reload` path, capture log and fix clear rejection.
- **I-003:** two player accounts simultaneously in one server **NOT TESTED**; do not mark passed.
- **P-003:** persisted campaign structural compatibility across world restarts not yet solved.
- **P-005:** XP/item reward delivery and `SavedData` write are not a crash-atomic transaction; no exactly-once guarantee after a crash.
- **I-014/I-015:** processing output fidelity, callback double-counting, stable operation ID and exception-safe basin scope still need scrutiny when generalizing beyond press.
- **I-004/P-006:** automated regressions and debug command authorization/release gating remain open.

See `docs/FUTURE_CORRECTIONS.md` for complete issue ledger; **preserve all existing issue IDs** when continuing.

## 5. Development style and collaboration rules

- Java code: **4 spaces**, **Allman** opening braces for classes, methods, loops and multi-statement blocks.
- Single-statement guard `if`s are one line with **no braces** (`if (x == null) return;`). For multi-statement conditionals, use braces with statements on their own lines.
- Keep function calls, constructor calls and assignments **on a single line**, even if long; avoid arbitrary wrapping to fit 80 columns.
- Prior sample classes `MachineOwnershipSavedData` and `MachineOwnershipRegistry` demonstrate **formatting only**, not required architecture, Optional usage or validation patterns.
- For Java changes, supply **complete runnable code** and clear compilation/in-game tests. Do not claim build success or commit before user confirmation.
- For JSON/schema/datapack modifications: user requires the **complete final schema and full installable ZIP**, never a snippet and a vague "activate a matching quest" instruction.
- Keep milestones bounded; explain the real hook/success point first, then implementation, then concise and reproducible tests with exact commands.
- User is comfortable with C++/Unreal Engine and wants technical precision without patronizing gloss or redundant setup questions.

## 6. Suggested first user message in a fresh chat

> Continue on `feature/2.15.3-local-candidate` from 2.20.3. Read milestones.md, README, FUTURE_CORRECTIONS, docs/campaign/2.20.2-createplus-audit.md and docs/campaign/2.20.3-movement-and-precision.md. Developer provided actual 149-JAR catalog; do not ask for another export without a profile change or actual evidence gap. Developer confirmed 2.19.4 build at `5605da5`; later adapter build at `16153fc` includes the first two chapters. All live gates remain unconfirmed. Combined Foundations/Scale and Heat draft has nine ordered quests and passed offline checks. Saw/Deployer/final assembly candidate is implemented with exact Create 6.0.10 source inspection and a focused fixture. Developer confirmed the adapter Windows build at `16153fc`. Chapter III is authored (13 total quests), Windows build confirmed at `b40a378`. Arm transfer build confirmed at `25cf613`; Pump/Spout build confirmed at `463b4ab`. Encased Fan loose/belt/depot acceptance candidate and four-mode fixture implemented; Windows build confirmed at `d092e0b`; Chapter IV now authored as the combined 19-quest Factory Network draft. Prioritize user survival feedback, deferred machine acceptance as needed, and plan Chapter V only after reviewing available railway/mobile evidence. New full Gradle and live acceptance remain pending. Preserve the editor and owner/runtime integrity. No speculative debug code or mutation of structurally locked worlds.

Combined acceptance instructions: [2.19.4 integrated session](tests/2.19.4-integrated-acceptance.md), [2.19 release hardening](tests/2.19-release-hardening.md), [2.18 authoring](tests/2.18-authoring.md), [2.17 workshops](tests/2.17-workshops.md), [2.16 HUD and notifications](tests/2.16-hud.md), [2.16 hints](tests/2.16-hints.md), [2.16 journal](tests/2.16-journal.md) and [2.15.6 synchronization](tests/2.15.6-sync-acceptance.md). Do not mark either passed until confirmed.
