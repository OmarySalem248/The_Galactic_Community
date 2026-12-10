# Building system & Engineering Hub

How the build pipeline works. Checked against `EngineeringHub`, `BuildingProject`, `EngineerCheckAction`, `TileWindow` and `Colony` after the macro/micro rework. Section 8 lists what is still missing.

## 1. Overview

The player never places a building directly. They put the map in build mode from an Engineering Hub, click an empty tile and pick a building. That creates a `BuildingProject` and registers it with that hub. Colonists with the Builder profession (`BuildJob`) then move the project through its stages: gather materials, recruit builders, build on site, finish.

Hierarchy rule: colonists must not reference `Colony` or the real `GameMap` directly. They act through their `ActionManager`, the event bus, and their own `MemoryMap`.

## 2. Player flow

1. Player clicks an **Engineering Hub** tile. This opens its `TileWindow` and enters `BuildMode` with that hub as the active hub (`BuildMode.enter(hub)`); `GameWindow.updateBuildModeIndicator()` shows it.
2. While build mode is active, `MapPanel` highlights empty tiles (no building, no environmental object).
3. Clicking an empty tile in build mode opens the building picker: a menu of `BuildCategory` values, each listing its `BuildableBuilding` prototypes with their cost.
4. Picking a building calls `Colony.addProject(project, activeHub)`. It refuses if the tile already has a building, an environmental object or a project, or if `ColonyInvMap.canAfford` says the colony's stored materials can't cover the cost. On success the hub gets the project (`EngineeringHub.addProject`), the tile gets it (`Tile.setBuildProject`) and build mode exits.
5. Escape or "Cancel Build Mode" exits build mode.
6. A tile with a project shows a WIP marker on the map (`MapPanel`) and a "WIP" label in its `TileWindow`. There is no hub-specific stat panel yet: the hub uses the default `BuildingStatPanel`.

## 3. Core classes

- **`EngineeringHub`** (an `EmployingBuilding`, 4 builders). Keeps projects in a `Map<Progress, List<BuildingProject>>` plus a completed list. All methods are `synchronized`.
  - `addProject(project)`: adds to COLLECTING.
  - `advanceProject(project, Progress)`: moves it to another list (DONE delegates to `completeProject`).
  - `completeProject(project)`: removes it from the lists, sets DONE, records it as completed.
  - `hasProjects()`, `isRecruting()`, `getHighPriorityProject(Progress)`, `getProjects(Progress)`, `getCompletedProjects()`.
  - `getProjectToHaulFor()`: highest-priority COLLECTING project with a material nobody is fetching.
  - `getProjectNeedingBuilders()`: highest-priority RECRUITING project with a builder vacancy, else a BUILDING one.
- **`BuildingProject`**. Name, target tile, resulting building, priority.
  - Materials: required totals come from the building's `getNeededResources()` and are never mutated. Delivered goods go into a **partition** inventory (`getPartition()`), sized to the recipe's weight. `getStillNeeded()` compares the two using `Inventory.getByClass`; `isFullyStocked()` is true when nothing is missing.
  - Claims are per item **class**: `claimNextMaterial()`, `claimMaterial(Class)`, `releaseMaterial(Class)`, `hasUnclaimedMaterial()`. A claim stops two builders fetching the same material.
  - Builders: `addBuilder`, `removeBuilder`, `hasBuilderVacancy()`. Maximum builders is recipe weight / 50 (at least 1).
  - Work: `doWork()` adds one unit and returns true when done; `getWorkProgress()` is a percentage. Required work is recipe weight × 0.5 (at least 60 ticks).
  - State: `getProgress()` / `setProgress()`, `isCompleted()`.
- **`Progress`** enum: `COLLECTING`, `RECRUITING`, `BUILDING`, `DONE`.
- **`BuildJob`** (the Builder's `Job`). The projects a builder is on: `addProject`, `removeProject`, `isAssigned()`, `getTopProj()` (null when empty).
- **`Builder`** profession: `super("Builder", EngineerCheckAction.class, JobType.BUILD)`.
- **`Restaurant`** (an `EmployingBuilding`, type RESTRAUNT) owns a **`Menu`**: entries of `(Preparable item, servings)`, servings at least `Menu.MIN_SERVINGS` (2), only items of the menu's kind (`PreparableCafe` for a `Cafe`). `ingredientTargets()` = servings × recipe, summed: what baristas keep in stock. Its panel (`RestaurantPanel`) edits the menu with dropdowns from `FoodRegistry` and shows stock against target. `Cafe` starts with Muffin and Smoothie and takes Baristas.
- **`ColonyInvMap`**. Colony-level view of stored items, used for the affordability check.
- **`BuildMode`**, owned by `Game` (`Game.getBuildMode()`). Whether build mode is on and which hub is active.

## 4. Project lifecycle

```
COLLECTING -> RECRUITING -> BUILDING -> DONE
```

- **COLLECTING.** Builders at the hub claim one missing material each and fetch it from storage into the project's partition. When a fetch finishes and the project `isFullyStocked()`, that builder advances it to RECRUITING.
- **RECRUITING.** A builder at the hub with no project of its own joins it (`addBuilder` + `job.addProject`). The first one to join advances it to BUILDING.
- **BUILDING.** More builders can still join while there is a vacancy. Assigned builders walk to the target tile and run a `ConstructAction` there, one `doWork()` per tick. The tile is the build site, not the hub.
- **DONE.** The builder whose `doWork()` finishes the project calls `hub.completeProject(project)` and fires `BUILDING_COMPLETE`. `EventManager` handles it with `Colony.completeProject`: the building is placed on the tile and added to the colony, the tile's project is cleared and the partition's materials are used up. Each builder then sees DONE on its next tick and removes the project from its job.

## 5. The builder's work loop (`EngineerCheckAction`)

`EngineerCheckAction` is the Builder's `WorkAction`, a `MacroAction`. Each tick `updateQueue()` does one of:

1. A `FetchAction` is running: wait. When it completes, release the material claim and advance the project to RECRUITING if it is now fully stocked.
2. A `ConstructAction` is queued: keep building (status shows the percentage). Any other micro (a `MoveAction`) queued: wait for it.
3. Own top project is BUILDING: move to the site, then queue a `ConstructAction`. DONE: leave the project.
4. No hub assigned: idle. Not at the hub: move there.
5. At the hub:
   - `getProjectToHaulFor()` returns a project: claim its next material. If a recent search for that class failed (memory cooldown), release the claim and skip. Otherwise queue a `FetchAction` with a `ClassSearch` for the deficit, delivering into the project's partition at the hub.
   - Else, with no project of its own, join `getProjectNeedingBuilders()`.
   - Else show "Waiting at hub" or "Idle at hub".

Shift handling: `canStopNow()` is false while a fetch is running, so a builder never walks home carrying a project's materials. If the action is completed before the fetch starts, the claim is released.

`WorkAction/BuilderAction` is an older empty stub and is not used.

## 6. Action architecture it plugs into

See `COLONIST_ACTIONS.md` for the full model.

- `MacroAction.execute()` ticks its micro queue first, then calls `updateQueue()`, which decides what to queue and calls `setComplete(true)` when finished. Macros can queue other macros.
- `MicroAction`s are single steps: `MoveAction`, `CollectDeliveryAction`, `DepositDeliveryAction`, `ConstructAction`.
- Hauling uses `FetchAction`: a `SearchAction` to collect the goods, then a `DeliverAction` to the hub's partition. Leftovers the partition can't take are carried back to the storage they came from.
- `Inventory` supports transport claims (`claimTransport`, `releaseTransportClaim`, `hasAvailableType`) and `Delivery` objects (items, source, destination).
- Colonists tick in parallel groups from a `ConflictGraph`. Colonists sharing a tile or assigned building tick sequentially; shared objects such as the hub and projects are `synchronized`.

## 7. Conventions

- Prefer small targeted changes over large rewrites.
- Colonists act through events or their `ActionManager`, never through `Colony` or the real map.
- UI updates off the Swing thread go through `SwingUtilities.invokeLater`.
- No debug `System.out.println`.

## 8. The Utopilab

A buildable building (`engine.buildings.misc.Utopilab`, type `LAB`, Misc category, 80 Wood + 80 Stone) where the player designs new utopians and grows them for credits. It employs nobody.

- **Design** (`UtopianDesign`): name, sex, sexuality and every `PersonalityTraits` value (−100..100, starting at 0). Age is always 18 and they come out Unemployed.
- **Price**: 1000 credits base (`BASE_PRICE`). Every positive trait point counts as used; every point a trait goes below 0 gives one back. Used points past the free points (`FREE_POINTS`, 0 for now) and the points given back are bought: point *k* costs `10 + 5 × ((k−1) / 25)`. Used points are capped at the lab's `getPointCap()` (200). Paid from the player pool with `Treasury.spend`.
- **Growth tubes** (`GrowthTube`, a `Tickable` like `PlantIncubater`): one utopian per tube, 1440 ticks (24 in-game hours). The lab starts with one tube. When done, the tube fires `UTOPIAN_READY`; `EventManager` calls `Game.spawnUtopian`, which builds the colonist with `ColonistGen.fromDesign`, places them on the lab's tile with an `ActionManager`, adds relationships, moves them into a free home and puts a Notable entry on the timeline.
- **Homes**: "Require a free home" (on by default). While on, Create needs a `Dwelling` with room, and a finished utopian waits in the tube (checking every hour) until a home is free or the player turns the requirement off.
- **Panel** (`UtopilabPanel`): needs the `Game`, so `TileWindow.resolveStatPanel` gets it through `Utopilab.getPanel(game)` instead of `buildPanel()`.
- **Later**: tube count and point cap are fields ready for building upgrades; skills can join the same points once skills are settled.

## 9. Known gaps

- No hub stat panel listing projects and their progress (the hub uses the default panel).
- Project priority (`setPriority`) is never set, so all projects have priority 0 and ties fall to list order.
- `WorkAction/BuilderAction` is a dead stub and can be deleted.
