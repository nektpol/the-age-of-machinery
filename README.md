# The Age of Machinery

> **Append-only campaign continuation candidate:** developer started the real 19-quest survival draft and felt progression was a little fast; review pacing and rewards later rather than rewriting the active campaign. Added explicit startup-only exact-prefix extension, persistent contract lineage, staged completed-player resumption and retained reward claim intents. Standalone filesystem regression passed; Windows Gradle and controlled live upgrade pending. [Append-only upgrade](docs/tests/2.20.3-append-campaign.md). No new quests or modifications to the existing draft. Chapter V follows after validation.

> **2.20.3 Chapter IV — The Factory Network:** developer confirmed `f1e903e` Windows build and HUD behavior, and chose to resume the playable campaign. Six appended quests, 21 objectives and 63 hints; complete combined draft has 19 quests, 59 objectives and 177 hints. Earlier 13 quest files unchanged. Static recipe/checklist audit and all 13 Python tests passed; new Windows runtime parser/capacity build and live survival verification pending. [Chapter IV](docs/campaign/2.20.3-factory-network.md). Use only the combined Factory Network ZIP in a fresh survival world. Rewards remain provisional; no runtime or save changes.

> **Live acceptance HUD refinement:** developer screenshot confirmed the compact tracker at the right-center anchor and requested smaller lettering plus collapse to a book icon. Quest HUD now defaults to 67% of vanilla GUI scale, snapped to whole framebuffer font pixels; `K` (remappable Minimize / Expand Quest Tracker) switches to a book icon at the same anchor and persists the preference. Existing full-hide control and `J` Journal remain separate. Standalone HUD regression passed; developer confirmed Windows build and behavior at `f1e903e`. No campaign or reward changes in that UI commit.

> **Live acceptance UI correction:** developer confirmed Windows Gradle at `d092e0b`; initial Core Acceptance screenshots showed blurred custom Journal content and an oversized top-left tracker. Journal now renders its panel after vanilla background blur; compact 168-GUI-pixel tracker defaults to middle-right, with at most two unfinished objectives and independent notice placement. Existing client configs may retain `rightAligned = false`; close Minecraft and set `questHud.rightAligned = true` and `centerVertically = true` in `run-createplus/config/theageofmachinery-client.toml`. Standalone HUD regression passed; Windows build and visual retest pending. Feature development paused until live acceptance.

> **2.20.3 Encased Fan candidate:** developer confirmed Pump/Spout Windows build at `463b4ab`. Added actual washing, smoking, blasting and haunting output evidence on loose items, belts and depots, attributed to the finishing installed fan. Existing item processing trigger and editor; dedicated four-mode fixture; JDK-only and 12 Python tests passed. Windows build confirmed at `d092e0b`; live checks pending. [Fan acceptance](docs/tests/2.20.3-fan-processing.md). The 13-quest campaign is unchanged; Chapter IV next.

> **2.20.3 Mechanical Pump/Spout candidate:** developer confirmed Mechanical Arm Windows build at `25cf613`. Added `MACHINE_FLUID_TRANSFER` mB evidence from actual network destination fills with unambiguous upstream pump attribution, Spout item output commitment, and explicit nonkinetic Spout ownership. Schema/editor and focused acceptance pack updated; JDK-only and 11 Python tests passed. Windows build confirmed at `463b4ab`; live acceptance pending. [Fluid acceptance](docs/tests/2.20.3-fluid-processing.md). The 13-quest draft is unchanged; Fan candidate implemented; Chapter IV next.

> **2.20.3 Mechanical Arm transfer candidate:** developer confirmed Chapter III Windows build at `b40a378`. New `MACHINE_TRANSFER` observes actual accepted Arm deposits, including partial quantities; separate from processing, pickup and rotation. Owner/workshop attribution, schema, editor and dedicated fixture integrated. JDK-only and Python regressions passed; Windows Gradle confirmed at `25cf613`; live checks pending. [Arm acceptance](docs/tests/2.20.3-arm-transfer.md). The 13-quest campaign is unchanged; fluid adapters implemented candidate; fan adapter next.

> **2.20.3 Chapter III — Movement and Precision:** developer confirmed the full Windows Saw/Deployer build at `16153fc`. Four new quests extend the native draft to 13 quests, 38 objectives and 114 hints, preserving all nine preceding definitions. Static catalog and offline source/ZIP checks passed; combined draft Windows Gradle confirmed at `b40a378`; live acceptance pending. [Chapter III design and workflow](docs/campaign/2.20.3-movement-and-precision.md). The Arm transfer candidate is now implemented.

> **2.20.3 Movement and Precision processing candidate:** Mechanical Saw, Deployer belt/depot and final sequenced-assembly outputs now route through real processing evidence. Incomplete assembly, saw packages, unprocessed input and unretained depot overflow are excluded. JDK-only regression and offline fixture checks passed; Windows Gradle confirmed at `16153fc`; live Mixin/gameplay validation pending. [Focused acceptance fixture and guide](docs/tests/2.20.3-precision-processing.md). No schema or protocol change; Chapter III is now authored, actual Arm transfer candidate now implemented.

> **2.20.3 Scale and Heat draft:** four appended quests for brass, steel, wheel operation/sand and bronze; combined 9-quest external native pack preserves the five Foundations files and IDs. All 13 new objectives match the supplied catalog, source/ZIP validation passed; included in developer-confirmed Windows build at `16153fc`, in-game acceptance pending. See [chapter workflow](docs/campaign/2.20.3-scale-and-heat.md). No runtime or schema changes.

> **2.20.2 content audit:** developer supplied the actual Create+ catalog: 149 JARs, 7,601 static recipe candidates, 5,804 language entries and one language read warning. [Installed content and revised campaign proposal](docs/campaign/2.20.2-createplus-audit.md) and 107 selected dependency recipes mapped. Foundations Create recipes match static evidence; Aeronautics active/nested content is still unknown. No new runtime code; design approval, survival balance, live integration and 2.20.1 full Windows build remain unconfirmed.

> **2.19.4 verified build:** developer confirmed `prepareReleaseCandidate` succeeded at `5605da5` after correcting Windows checkout line-ending parity. Consolidated live acceptance, dedicated-server compatibility and actual crash investigation remain pending. [Integrated acceptance](docs/tests/2.19.4-integrated-acceptance.md). Protocol 4; update both sides.

> **2.18 verification:** developer confirmed the full Gradle build at `732bc00` and approved the standalone editor. Minecraft live acceptance remains deferred.

> **2.18 authoring tools candidate — 27 December 2026:** native JSON desktop editor and CLI validation, linear progression report, safe draft/ZIP export, shared strict Java document reader and aggregated resource diagnostics. Python functional regression and the eight-quest folder/ZIP validation passed; Java syntax checked, full Windows Gradle build and desktop/live acceptance pending. [Authoring guide](docs/tests/2.18-authoring.md).

> **2.17 build verification:** Windows Gradle build at `40331f3` succeeded in 11s on 27 December 2026; all ten regression tasks passed, including workshop NBT roundtrip and malformed save rejection. Live multiplayer acceptance remains deferred.

> **2.17 cooperative workshops candidate — 27 December 2026:** implemented voluntary area registration and equal membership, separate persistent workshop data, and membership-aware Create objective credit. Standalone Java 21 directory regression passed; Windows Gradle including NBT regression passed at `40331f3`; combined live acceptance remains pending. [Workshop acceptance guide](docs/tests/2.17-workshops.md).

> **Build-verified playable checkpoint — 27 December 2026:** developer confirmed `git pull --ff-only` to `64f84b0` and Windows `gradlew.bat build`: BUILD SUCCESSFUL in 7s, all nine regression suites passed (16 actionable tasks: 13 executed, 3 up-to-date). Compilation reported two non-blocking removal warnings for the explicit MOD bus annotation in `JournalKeyMappings`, plus the existing Gradle 10 deprecation warning. Actual in-world Journal, hints, HUD, Create+ overlay compatibility and combined 2.15.6 acceptance remain pending; do not infer them from the build. No source changes were made to this verified checkpoint.

> **2.16 HUD and notifications implementation candidate — 27 December 2026:** active quest tracker uses accepted authorized snapshots, with mandatory-first unfinished objective rows, quantities, progress bars, advancement readiness and earned unclaimed reward count. Routine progress/new-quest chat is replaced by brief observed-transition notices; Journal actions report inside the Journal, explicit diagnostic commands retain their result chat. Initial/reconnect and same-revision refreshes do not replay notices. Persisted client-only settings control tracker, notifications, anchor and offsets; `/tamclient hud` or remappable Toggle Quest Tracker controls the tracker. Standalone HUD, journal and hint regressions passed; full Windows Gradle build now confirmed at `64f84b0`; real Create+ rendering/overlay compatibility remains pending. [Grouped acceptance](docs/tests/2.16-hud.md).

> **2.16 progressive hints implementation candidate — 27 December 2026:** active incomplete objectives may author three ordered hints; the server reveals only the requested next tier, through the existing sender/session/revision/rate/replay action path. Hints are free, session-scoped, do not advance progression, and reset on logout/advancement. Unrevealed tiers and historical/future hints are omitted from ordinary snapshots. All 27 provisional objectives have hints. Protocol version is now 3; both sides must update. Standalone disclosure/journal regressions and complete pack/schema validation passed; full Windows Gradle build confirmed at `64f84b0`; live acceptance remains pending. [Combined acceptance](docs/tests/2.16-hints.md).

> **2.16 Quest Journal implementation candidate — 27 December 2026:** implemented Active Quest, History and Rewards tabs using only the authorized client snapshot; remappable **J** key, `/tamclient journal`, live objective quantities, authored ingredient requirements, manual Advance and earned-only Claim controls. Shared action requests retain server authority and existing session/revision checks. The journal projection regression and full Windows Gradle build passed at `64f84b0`; in-game UI validation remains pending. The developer requested postponing manual tests, including 2.15.6, until a larger playable checkpoint. See [combined journal acceptance](docs/tests/2.16-journal.md). The latest developer-confirmed full build is `64f84b0`.

> **2.15.5 implementation candidate — 27 December 2026:** removed per-item progress chat; all runtime objective sources now announce only a committed incomplete-to-complete transition, while progress continues to synchronize normally. Developer-confirmed Windows Gradle build at `6dbd576` passed on 27 December 2026, including all six regression suites; combined live checks remain pending. The 2.15.6 acceptance guide is [ready](docs/tests/2.15.6-sync-acceptance.md); preserve the prior successful build evidence without claiming subsequent candidates are fully validated.

> **2.15.4 implementation candidate — 27 December 2026:** continued from the developer’s build-passing 2.15.3 checkpoint `a5e565f`. Client state now reconciles action replies with authoritative revisions, blocks overlapping requests, rejects revision rollback and clears invalid sessions. Developer-confirmed Windows Gradle build and expanded action/network regressions passed at `6dbd576`; no live acceptance yet. The developer deferred manual checks until the combined 2.15.6 acceptance. See [the consistency guide](docs/tests/2.15.4-consistency.md). Do not mark either live gate passed yet.

> **2.15.3 implemented — 28 October 2026, live test pending:** client Advance/Claim requests now use the connected sender, session/revision guards, bounded replay/rate protection and correlated replies. Build/regression checks and null analysis passed. Follow the [short client action test](docs/tests/2.15.3-actions.md) after restarting Create+. **2.15.2 passed and is pushed as `b2246eb`**. Campaign design remains provisional until the mod systems are complete.

*A spoiler-conscious, Create-focused quest and progression mod for Minecraft Java Edition 1.21.1 (NeoForge).*

> **Development checkpoint — 27 October 2026 · 2.14.4 completed, tested, and committed (developer report).** The Age of Machinery now supports server-authoritative quest progression, JSON/data-pack campaigns, builder-attributed Create machine ownership, live kinetic operation detection (2.14.3), and observed Mechanical Press item processing (2.14.4). The developer reports a successful build, 100% success on the milestone checks, and a Git commit for 2.14.4. This document is a retrospective update from the 2.14.2 documentation snapshot and the 2.14.3–2.14.4 implementation discussed in development; it is **not a direct audit of the current local Git working tree or commit hash**. **Current checkpoint: 2.14.6 system test accepted; final campaign design deferred.**
>
> **Development launch:** the full Create+ 6.0.0-alpha-f pack is run through Gradle `runClient` in isolated `run-createplus`, with The Age of Machinery loaded from the development source set for IDE debugging. A previous launch blocker was resolved by correcting the local Java environment; exact changes from that external fix were not recorded here. Do not revert to a reduced Create setup or manual Modrinth JAR-copy workflow.
>
> **Open release risks:** two-player simultaneous testing remains **pending**; crash-atomic reward delivery, cross-restart campaign-definition migration, malformed-data error diagnostics (I-011), frequent quest chat notifications (I-012), and comprehensive automation/batch/idempotency coverage (I-014) are not production-verified. See [`docs/FUTURE_CORRECTIONS.md`](docs/FUTURE_CORRECTIONS.md).

## Project vision and gameplay rules

The Age of Machinery is intended to guide players through a discovery-oriented Create/Create+ engineering campaign rather than generic grinding. The bundled default remains the two-quest vanilla prototype. The updated [Create+ Workshop hint datapack](docs/datapacks/The_Age_of_Machinery_2.16_Create_Workshop_Hints.zip) adds six provisional quests after that prelude; its campaign-system smoke test passed. Neither the prelude nor this fixture is the final campaign. The separate [Foundations draft](docs/campaign/2.20-campaign-design.md) is the first proposed player-oriented chapter; use fresh worlds only.

- **Exactly one active quest per player.** Completed quests remain in history; future quests are not populated as active progress records.
- **Mandatory and optional objectives.** Mandatory progress unlocks the right to **manually advance**; optional tasks remain available until advancement and may grant extra rewards.
- **Spoiler-conscious progression.** Future quests and the current quest's rewards must not appear in ordinary player UI. Only earned rewards become discoverable after quest finalization. Operator diagnostic commands are not player-visible policy.
- **Independent claims.** Earned XP/item rewards are claimable individually, without partial item delivery; unclaimed rewards survive quest transitions and ordinary world restarts.
- **Ingredient checklists.** First-time crafting/building tasks should show required ingredient quantities. JSON stores this metadata; the journal displays authored requirements (not inventory possession or recipe verification).
- **Server-authoritative progress.** Minecraft server events drive supported objective types. The client must never submit arbitrary progress amounts or another player's UUID.
- **Three progressively more specific hints** are offered per authored, incomplete active objective; reveal the nudge, guidance, then solution on demand. No cost or progression changes.

The complete [quest authoring schema](docs/schemas/quest.schema.json) supports optional `hints` (exactly three nonblank strings, up to 512 characters each). Use the updated full ZIP in place of the older workshop pack, not alongside it.

**HUD controls:** Tracker enabled by default; `/tamclient hud` toggles and saves it. Bind **Toggle Quest Tracker** in Controls (unbound by default to avoid conflicts). Settings in `config/theageofmachinery-client.toml` also control notifications and HUD anchor/offsets. The compact tracker defaults to right-center; set `rightAligned = true` and `centerVertically = true` in existing client configs to use that anchor. Disable centering to use the top offset. The quest HUD uses a separate `scalePercent` (67 by default, snapped to whole physical pixels, with native scale retained at GUI scale 1). Press K (remappable) to collapse to a book icon or expand; the `minimized` preference persists. The HUD hides with F1, F3, player list and other screens.

## Current functionality

| Subsystem | Implementation status |
|---|---|
| Quest and reward domain | Implemented: one active quest per player, mandatory/optional objectives, manual advancement, completed history and independently claimable rewards |
| Per-player state | `CampaignSavedData` NBT `FormatVersion = 3`; UUID ownership, detached snapshots and revision checks |
| Advancement/reward authority | Server-scoped `CampaignRuntime`, staged commits, earned optional rewards frozen on advancement, guarded claims and actual Minecraft XP/item delivery |
| Vanilla event objectives | `PICKUP_ITEM` and `CRAFT_ITEM` matched against the active quest by `CampaignObjectiveRouter`; ground-pickup semantics remain limited |
| JSON campaigns | Versioned schema, strict parsing, ordered manifest, registry validation, ingredient metadata and server data-pack loading |
| Hot reload | Compatible text/presentation-only `/reload` accepted; structural changes refused within a running server session; cross-restart definition lock remains open |
| Create dependencies | Create 6.0.10 target (`6.0.10-280` development artifact), Ponder 1.0.82, Flywheel 1.0.6, Registrate MC1.21-1.3.0+67; full Create+ modpack launch now developer-reported working |
| Create machine ownership — 2.14.2 | Persisted server-side machine locations/installations with builder UUID as first owner, owner sets, ownership lookups and attribution through `MachineOwnershipRegistry` / `CreateEventAttribution` |
| Create objective contracts — 2.14.2 | `KINETIC_ACTIVE` / `MACHINE_PROCESS`, machine and output registry IDs, speed threshold, `CreateObjectiveRouter`, processing and kinetic event models; debug simulation commands for isolated testing |
| Live kinetic monitoring — 2.14.3 | `CreateKineticMonitor`: samples registered installed kinetic machines every 10 server ticks; verifies loaded/valid machine, nonzero finite speed, sufficient power and no overstress; routes `KineticPowerEvent`; `/tamkinetic inspect` diagnostics |
| Mechanical Press — 2.14.4 | Create 6.0.10 Mixins observe real belt, loose-world-item and basin item-output processing; a bridge aggregates outputs and feeds `ProcessingCompletedEvent` to the existing router; developer reports tests passed and committed |
| Full Create+ IDE debugging | Working per developer report in isolated `run-createplus` runtime; no manual JAR copying required |
| Other Create processing | **2.14.5 implemented; basic progress confirmed by user** — Millstone, Crushing Wheels and Mixer |
| Player journal, networking and hints | **2.15–2.16 implemented candidates:** authorized snapshots, restrained completion feedback, journal, reward actions, graduated hints, active quest HUD and restrained notifications; live acceptance pending |
| Two-player multiplayer and crash-atomic delivery | **Pending**; cannot infer correctness from single-player / normal-restart tests |

**Verification precision:** For 2.14.4 the developer reports a successful build, 100% success and a commit. No commit SHA, complete exact test log or independent repository inspection was supplied. Do not extrapolate that result into proven multi-account isolation, rare recipes, all item remainders or crash-safe exactly-once semantics. See I-014 and the next-chat handoff guide.

## Current JSON-defined prototype campaign and Create test fixture

The **default bundled server data pack** defines an ordered two-quest prototype. Quest IDs are persisted in player state; do not casually rename or reorder them in an existing save.

| Quest | Mandatory objective | Optional objective | Main rewards | Optional bonus before advancement |
|---|---|---|---|---|
| **The First Workshop** — `theageofmachinery:prototype_first_workshop` | Pick up 16 Cobblestone | Pick up 8 Oak Logs | 25 XP and 2 Iron Ingots | 10 XP |
| **The First Tools** — `theageofmachinery:prototype_first_tools` | Craft 1 Crafting Table | Craft 1 Furnace | 50 XP | 15 XP |

First-use ingredient metadata is authored in JSON, e.g. four planks for a Crafting Table and eight Cobblestone for a Furnace. The 2.16 journal displays authored ingredient requirements. Ground-item acquisition does not prove mining and does not include all inventory insertions.

A **separate development-only three-quest data pack**, `The_Age_of_Machinery_2.14.4_Test_Datapack.zip`, replaces the active campaign manifest in a disposable world and adds:

- **The First Powered Workshop** — `theageofmachinery:prototype_create_routing`.
- Mandatory `power_mechanical_press`: `KINETIC_ACTIVE`, machine `create:mechanical_press`, `minSpeed: 16`, `requiredAmount: 1`.
- Optional `press_iron_sheets`: `MACHINE_PROCESS`, machine `create:mechanical_press`, output `create:iron_sheet`, `requiredAmount: 3`.
- Rewards: 30 XP main and 15 XP optional, earned only when the optional objective is completed before manual advancement.

These are not ordinary public-release quest chapters. Install the ZIP (without extracting) into `run-createplus/saves/<TestWorld>/datapacks/` **before starting a new disposable world/session**. Use `/datapack list enabled`, `/tamruntime campaign` and `/tamruntime player` to verify activation. To advance the first two quests through debug commands for the 2.14.4 test fixture:

```mcfunction
/tamruntime progress gather_cobblestone 16
/tamruntime advance
/tamruntime progress craft_crafting_table 1
/tamruntime advance
/tamruntime player
```

Then **do not use** `/tamruntime progress press_iron_sheets ...` for real processing tests: that simulates progress and bypasses Create integration. The earlier 2.13.6 Chest-based third-quest test remains a distinct historical fixture.

## JSON/data-pack layout

```text
src/main/resources/data/theageofmachinery/
├── campaigns/
│   └── main.json                  # explicit, stable quest order
└── quests/
    ├── prototype_first_workshop.json
    └── prototype_first_tools.json

docs/
├── QUEST_JSON_FORMAT_V1.md
├── schemas/
│   ├── campaign.schema.json
│   └── quest.schema.json
├── milestones/                  # implementation notes for 2.13.x and 2.14.x
├── tests/                       # development-only data-pack fixtures
└── NEXT_CHAT_GUIDE.md           # precise current checkpoint and 2.14.5 handoff
```

The manifest (`formatVersion: 1`) lists ordered quest resource IDs. Each quest JSON holds stable IDs, objectives, trigger types/targets, ingredient checklists, main rewards and optional rewards. The parser checks fields and model constraints; the assembler checks referenced quests, ordering and registered item IDs. Live loading also checks ingredient tags against the active resource/tag state.

**Runtime policy:** On server startup the active data packs are loaded and validated to produce a campaign, then registered once. During `/reload`, a replacement is accepted only if compatible with the running campaign: **titles and descriptions may change**; IDs, order, quantities, triggers, ingredient lists and rewards may **not**. A rejected replacement leaves the previous in-memory campaign active. A successful Minecraft `/reload` message does not necessarily mean our mod accepted the new campaign; inspect `/tamruntime reloadstatus`.

**Known incompatibility:** Structural changes can still become active on a later **world/server restart** because there is no persisted campaign-version lock. Treat live-reload safety and cross-restart migration as separate issues. Use disposable worlds to test different campaign structures; back up valuable saves.

**Invalid-data behavior requires improvement:** A pack with `"requiredAmount": 0` was observed to cause a game failure with insufficient visible explanation. The correct policy is to reject invalid quest content, **not** silently accept or substitute a fallback; however, validation errors must clearly identify the affected resource, field path, offending value and cause, and startup/reload handling must be documented and tested. See I-011.

## Architecture

```text
MinecraftServer
  └── active data packs / resource manager
        ├── CampaignDataPackLoader
        ├── CampaignJsonParser + CampaignManifest
        ├── CampaignDefinitionAssembler
        └── CampaignDefinition (immutable, ordered)
              └── CampaignRuntime (one per server session)
                    ├── CampaignAdvancementService + registered QuestManager
                    ├── RewardManager
                    └── CampaignSavedData (UUID-keyed authoritative NBT v3)

CampaignPlayerEvents            first-login initialization; preserve returning saves
CampaignCraftingEvents          server crafting event adapter
CampaignItemPickupEvents        successful ground-pickup event adapter
  └── CampaignObjectiveRouter   match only active-quest trigger/item; update runtime
CampaignReloadEvents            after data-pack reload, candidate + compatibility check
CampaignReloadCompatibility     text-only live replacement policy
MinecraftRewardDelivery         actual server-side XP/item reward delivery
command/*                       operator-only development testing/diagnostics
```

A compatible runtime reload replaces campaign definitions and the registered advancement service **without creating or resetting the player save store**. This is an in-session guarantee; it is not a persistent migration system.

**Reward durability caveat:** Minecraft XP/inventory and mod `SavedData` are not a single crash-atomic transaction. An unexpected crash after item/XP delivery but before durable claim state may produce an uncertain outcome. Exactly-once delivery is **not** guaranteed.

## Development requirements and reproducible runtime

- **Minecraft:** 1.21.1; **NeoForge:** 21.1.233; **JDK:** 21.
- **Project:** `C:\the-age-of-machinery`; **mod ID:** `theageofmachinery`; **current Java package:** `com.TheAgeOfMachinery` (case-sensitive).
- **Create:** 6.0.10; original Maven version `6.0.10-280`; Ponder `1.0.82`; Flywheel `1.0.6`; Registrate `MC1.21-1.3.0+67`.
- **Modpack:** Create+ `6.0.0-alpha-f`, run **inside isolated development directory `run-createplus`** via the project's Gradle sync/preparation tasks. Original Modrinth profile is not a development output folder.
- **Working setup:** the user fixed a Java-environment problem that prevented full Create+ IDE launches. The exact external-agent fix is not documented; preserve the current working Gradle/JVM settings. The earlier Connector clean-Minecraft-artifact error should not be treated as the current blocker.

From the repository root:

```powershell
cd C:\the-age-of-machinery
.\gradlew.bat build
.\gradlew.bat runClient
```

**Optional Create+ client addon — JourneyMap:** Gradle downloads the pinned [JourneyMap 6.0.0 NeoForge release for Minecraft 1.21.1](https://modrinth.com/mod/journeymap/version/1.21.1-6.0.0%2Bneoforge) and synchronizes its JAR into `run-createplus/mods` during `runClient`. It provides a minimap, world map and waypoints. The original Create+ profile (including Map Atlases), existing saves, server profile and published TAM JAR are unchanged. The first launch needs access to Modrinth Maven.

In Minecraft's Controls → Key Binds, change JourneyMap's fullscreen map from J to M (or another free key), keeping J for the TAM Journal and K for its HUD toggle. Confirm the map and Journal both open in the existing world. To launch without the Gradle-managed addon, use `.\gradlew.bat runClient "-PtamMap=false"` (an existing JourneyMap JAR in the source profile is still copied normally). Do not manually copy the addon into `run-createplus/mods`: synchronization removes untracked runtime copies.

Use your IDE's Gradle run/debug configuration to debug source code. `run-createplus/` is an isolated generated runtime and should remain excluded from Git. Back up valuable worlds before testing incompatible packs or persistent campaign/schema changes.

## Operator-only development commands

These commands are for testing and diagnosis, **not** the finished player experience. They must be restricted or removed before a public release. Some command names may depend on which test harnesses remain registered in a branch.

| Command | Purpose |
|---|---|
| `/tamruntime status` / `campaign` / `player` | Inspect session, ordered quest IDs and active objectives |
| `/tamruntime progress <objectiveId> <amount>` | **Debug-only** simulated objective progress |
| `/tamruntime advance` | Finalize eligible active quest (manual advancement) |
| `/tamruntime rewards` | Inspect *unlocked* reward entries and claim states |
| `/tamruntime claim first <rewardId>` / `second <rewardId>` / `quest <questId> <rewardId>` | Claim earned rewards; the quest-ID form supports every chapter quest |
| `/tamruntime verify` / `audit` | Check rejected operations and read-only player diagnostics |
| `/tamjson test` | JSON parser and negative-case tests |
| `/tamregistry test` | Whole-campaign validation tests |
| `/tamreloadtest` | Compatible/incompatible definition policy test; **spelling is reload** |
| `/tamruntime reloadstatus` | Whether mod campaign reload was applied or rejected |
| `/tamowner info <x> <y> <z>` | Inspect installation identity and owner attribution for a machine position |
| `/tamkinetic inspect <pos>` | Diagnose current speed, speed requirements, overstress and machine installation ownership (consult in-game syntax/completions for coordinates) |
| `/tamcreate kinetic` / `process` | 2.14.2 development-only synthetic Create objective routing; **not valid proof** of live 2.14.3/2.14.4 hooks |
| `/datapack list enabled` | Inspect Minecraft-enabled packs (vanilla command) |

Additional test harness commands exist for persistence, staged advancement and reward failures. Operator commands that display full campaign IDs are spoiler-sensitive and must not be accessible to ordinary players.

**Progress feedback:** The 2.16 Journal and HUD display synchronized quantities. Observed committed completion, readiness, advancement and reward claim transitions produce one brief HUD notice per delivered snapshot; several changes may be summarized. No routine quest progress or action-result chat for Journal users. Diagnostic client commands retain explicit action results. Production `LOGGER` errors/warnings for administrators are a separate channel and should not be disabled with chat feedback.

## Create integration architecture and milestones (2.14)

**Design invariant:** credit **verified server-side machine behavior**, not merely placement, possession, inventory movement or proximity. Reuse `CampaignRuntime`, `CampaignSavedData`, the objective router, and per-player quest state. Ownership is independent of quest state; no second progression engine.

### Implemented 2.14.2–2.14.4 path

```text
Create block placement / teardown (server-side)
  -> MachineOwnershipRegistry / MachineOwnershipSavedData
  -> installation identity at MachineLocation (dimension + BlockPos)
  -> builder UUID initially, internally a set of owner UUIDs

CreateKineticMonitor (2.14.3; server-side, every 10 ticks)
  -> validate current kinetic block / speed / overstress
  -> KineticPowerEvent

Mechanical Press Mixins (2.14.4; Create 6.0.10)
  -> onItemPressed (loose-world-item primary output)
  -> tryProcessOnBelt (actual output list, skip simulation)
  -> BasinBlockEntity.acceptOutputs (successful, nonsimulated basin outputs)
  -> MechanicalPressProcessingBridge
  -> ProcessingCompletedEvent

CreateEventAttribution.resolve(ServerLevel, CreateMachineEvent)
  -> trusted machine/installation and ownership lookup
CreateObjectiveRouter.route(ServerLevel, CreateMachineEvent)
  -> active-quest matching for each eligible owner
  -> per-player authoritative progress / deduplication
```

The 2.14.4 bridge groups outputs by item registry ID and quantity; it intentionally avoids crediting belt output twice when Create also invokes the `onItemPressed` callback. A basin-only context guards attribution. The initial implementation was authored against Create 6.0.10; verify actual final source before changing method signatures or Mixins. The use of fresh UUIDs for emitted output events does **not by itself** establish replay-safe, operation-level idempotency (I-014).

### Milestone ledger

| Milestone | Result | Status |
|---|---|---|
| **2.14.1** | Create dependency/runtime baseline; Create+ client discovered the mod; full-pack Gradle workflow restored after Java fix | **Completed (developer report)** |
| **2.14.2** | Trusted machine event contracts, builder ownership, persistent installation association, schema/parser routing and debugging commands | **Completed in development / committed (developer report)** |
| **2.14.3** | Live `CreateKineticMonitor` for working kinetic devices, with `/tamkinetic inspect` diagnostics | **Completed / built, tested and committed (developer report)** |
| **2.14.4** | Actual Mechanical Press output observation for belt, loose items and basin; integrated with ownership-aware `MACHINE_PROCESS` | **Completed / successful build, 100% tests and commit (developer report)** |
| **2.14.5** | Millstone, Crushing Wheels and Mechanical Mixer processing | **Completed; basic in-world progress confirmed by user (2026-10-28)** |
| **2.14.6** | Actual Create quest chapter authored as data-pack JSON; first-use ingredients, optional engineering challenges and rewards | **Planned** |
| **2.14.7** | Comprehensive integrated gameplay/restart/negative-condition tests in real Create+ environment | **Planned** |

### Ownership policy (I-013)

**Implemented first step:** player who places a supported machine is its initial registered owner; ownership is stored authoritatively and can be resolved by installation. Internally preserve **UUID owner sets** so the model is compatible with future multiple owners. Never infer ownership from the closest player or the collector of a produced item.

**2.17 cooperative workshops:** the craftable **Workshop Registrar** (paper + copper ingot + stick) registers an inclusive three-dimensional area by sneak-right-clicking two opposite blocks. Registration starts closed; any member may open or close it. Players inside an open workshop can intentionally join by right-clicking the registrar. Joining shares the member's personally registered machines inside the area; a machine with any nonmember personal owner retains its original ownership credit. The machine registry and installation IDs are unchanged. Each online eligible owner independently receives matching Create objective progress on their active quest; no pooled quest state, shared rewards, proximity membership or offline accrual.

- Stand inside the area and use the registrar normally to inspect/join, or sneak-use in the air to toggle admission. For explicit control use `/tamworkshop open` and `/tamworkshop close`.
- `/tamworkshop info`, `/tamworkshop list`, `/tamworkshop cancel`, and `/tamworkshop leave [id]` inspect, cancel selection or leave voluntarily. The last member leaving dissolves the workshop; operators may use `/tamworkshop admin remove <id>`. Departing never deletes personal machine ownership.
- Bounds: up to 64 blocks per axis, 32 members per workshop, 8 workshops per player, and 4096 workshops per server world. Same-dimension intersecting areas are rejected; independent dimensions and vertically separate areas are permitted. These are initial conservative limits, not permanent design constraints.
- Workshops persist independently of campaign and machine data. No land claim, construction protection or physical machine access restriction is implied. Closing admission does not revoke existing memberships. See [2.17 workshop tests](docs/tests/2.17-workshops.md); full multiplayer acceptance remains deferred.

**Processing caveats (I-014):** the completed Mechanical Press integration establishes real processing paths in the tested scenarios, not a guarantee covering every modded recipe, byproduct, failed output transfer, nested basin callback, client/server lifecycle or crash replay. Future processing machines must select one authoritative success point each and avoid double counting.

**Release gates:** malformed JSON diagnostics (I-011), chat spam (I-012), cross-restart schema migration (P-003), exactly-once reward delivery after crashes (P-005), two-player isolation (I-003), automated tests (I-004), and debug command permissions (P-006) remain tracked in `docs/FUTURE_CORRECTIONS.md`.

## Campaign authoring tools (2.18)

Launch the standalone desktop editor after installing the existing schema-validation dependency:

```powershell
py -m pip install -r scripts/requirements-authoring.txt
py scripts/campaign_authoring.py edit datapacks/tam_create_workshop
```

The authoring-only editor edits native quest JSON, manages manifest order, inserts objective/hint/reward templates, validates draft content, shows the real linear progression chain and exports a complete datapack ZIP. Existing files are never overwritten by the editor. The CLI supports `validate`, `report` and `export` on a folder or ZIP; the Gradle `validateCampaignPack` task uses the actual runtime document parser. See the [complete authoring guide](docs/tests/2.18-authoring.md) for commands, known limits and deferred acceptance. Neither tool verifies actual Create+ recipe feasibility or active registry/tag availability offline. Keep authoring views separate from player-facing spoiler-safe UI.

## Release hardening (2.19)

**Use a fresh world for a different campaign.** Existing progress without a structural lock requires a deliberate one-time adoption of its original campaign after a full-world backup. If needed, use `gradlew.bat runClient "-PtamAdoptLegacyCampaign=true"` for only that startup; it cannot bypass incompatible history or a different existing lock. The campaign contract and durable claim intents live under `data/theageofmachinery_release/` in each world. Include them in backups.

Real claim delivery now blocks ambiguous retries via retained on-disk intent records; recovery is explicitly operator reviewed. This does not guarantee crash-atomic item/XP delivery across separate Minecraft saves. Synthetic commands are disabled in production by default; existing Gradle development runs enable them and `-PtamDevCommands=false` makes a release-like run. `/tamadmin reloadstatus` and permission-level-4 claim review remain available. The runtime Java authoring validator now preflights the existing bounded network codec. Read [the release-hardening guide](docs/tests/2.19-release-hardening.md) before opening legacy worlds.

Run `gradlew.bat prepareReleaseCandidate` to build, verify and stage the mod JAR with the separate acceptance-only datapack under `build/release-candidate/`. This is not a public release. Use `-PcreatePlusServerProfile=...` for a compatible isolated dedicated-server run. See [2.19.4 integrated acceptance](docs/tests/2.19.4-integrated-acceptance.md).

## Campaign content (2.20)

The editable `datapacks/tam_foundations` native draft introduces crafting tools, water power, pressing, milling and mixing across five quests. Open it with `py scripts/campaign_authoring.py edit datapacks/tam_foundations`. Collect the actual installed static recipe/addon catalog with `py scripts/campaign_catalog.py .\run-createplus .\createplus-catalog.zip` (no game launch). The developer supplied the catalog and the static content audit is complete: [2.20.2 audit](docs/campaign/2.20.2-createplus-audit.md). Runtime recipe review and design approval remain pending; the draft is not final and remains external to the client JAR. [Design and workflow](docs/campaign/2.20-campaign-design.md).

The combined second chapter is editable at `datapacks/tam_scale_and_heat` using the same editor. See [Scale and Heat](docs/campaign/2.20.3-scale-and-heat.md); the prior Foundations pack remains available. Enable only the combined ZIP in a fresh world. The newest combined draft, `datapacks/tam_movement_and_precision`, includes all three chapters and is editable with the same tool. [Movement and Precision](docs/campaign/2.20.3-movement-and-precision.md).

## Roadmap

- [x] **2.1–2.6:** Quest models, rewards, XP/item delivery.
- [x] **2.7–2.10:** Persistent data, revision-checked staged updates and guarded claims.
- [x] **2.11:** Server-scoped runtime, automatic player initialization and authoritative boundaries.
- [x] **2.12:** Vanilla crafting/pickup detection and active-quest event routing.
- [x] **2.13.1–2.13.6:** JSON schema, parsing, full campaign validation, server data packs and safe presentation-only live reload.
- [x] **2.14.1:** Create development dependencies and runtime.
- [x] **2.14.2:** Machine ownership, trusted Create event contracts, objective schema and router.
- [x] **2.14.3:** Live kinetic monitoring.
- [x] **2.14.4:** Mechanical Press real item processing; developer reports successful build, full milestone tests and commit.
- [x] **2.14.5:** Millstone, Crushing Wheels and Mixer; basic progress accepted; advanced automation tests remain.
- [x] **2.14.6:** Provisional Create campaign fixture accepted; final campaign authoring deferred.
- [x] **2.14.7:** Basic Create integration and ownership accepted; extended restart/multiplayer checks remain.
- [ ] **2.15:** Spoiler-safe sync and action protocol implemented; grouped live acceptance deferred.
- [ ] **2.16:** Quest Journal, graduated hints and active quest HUD/notifications implemented candidates; combined live acceptance and visual polish remain.
- [ ] **2.17:** Cooperative workshop registration, membership, persistence and Create attribution; implementation candidate, all ten Gradle regressions passed at `40331f3`; live acceptance pending.
- [ ] **2.18:** Campaign authoring editor, CLI, progression visualization, validated ZIP export and runtime diagnostics — full Windows build passed and editor approved; Minecraft live acceptance pending.
- [ ] **2.19:** Structural lock, claim-intent review, dev-gated diagnostics and capacity passed previous Windows build; 2.19.4 packaging build passed at `5605da5`; grouped live gate pending.
- [ ] **2.20:** Foundations and Scale and Heat combined draft implemented; static Create+ dependency audit complete; Movement and Precision draft appended, Saw/Deployer adapter build confirmed; new draft build/live checks and actual transfer evidence pending.
- [ ] **Release hardening:** Invalid data reporting, campaign schema/world-save migration, two-player verification, automated tests, crash recovery, packaging and permissions.

**Current development is not a claim of release readiness.** Exact next actions and reproducible test instructions are in [`docs/NEXT_CHAT_GUIDE.md`](docs/NEXT_CHAT_GUIDE.md).

## License

**All Rights Reserved** under the currently recorded project configuration. A public GitHub repository alone does not grant rights to redistribute or modify the code; explicitly choose a license if those rights should be granted.
