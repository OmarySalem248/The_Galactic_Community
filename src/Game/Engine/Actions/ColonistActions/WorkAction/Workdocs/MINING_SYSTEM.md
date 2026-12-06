# Mining system: architecture brief

Design intent from the game's author. Follow it as written. Anything not stated is under "Open points" for the author to decide. Do not invent behaviour for those. Read the Colonist Actions Sheet, `BUILDING_SYSTEM.md` and `LUMBER_SYSTEM.md` first. Mining reuses the same macro/micro, search, delivery and store patterns as woodcutting.

## 1. The MineMap

- An invisible 3D map of mine tiles, **35 x 25 x 50** (x, y, z, with z as depth/level). It is separate from the visible game map.
- It is created at map generation, and only accessed when miners go to mine.
- A mine tile is a class that extends a general "mine" base. It is a mine **tile**, not an environmental object on the visible map.
- Mined-out tiles become **cave tiles**. Miners can walk through cave tiles freely on future expeditions.

## 2. Mine tile drops (MineTileGen)

- A separate class, `MineTileGen`, uses a tile's coordinates to generate that tile's list of drops (an item stack list) **as the MineMap is made**.
- Every mine tile holds **25 total items**. Anything that is not ore or gems is **stone**.
- When a tile is mined, drops are taken off its stack into the miner's inventory.
- The z coordinate is the level. The chance table is chosen by level.
- **Each tile rolls once.** A random value from 0 to 1 is picked and mapped onto the level's table in order. For levels 1-25: 0 to 0.30 is copper, 0.30 to 0.55 is iron, 0.55 to 0.70 is gold. The remainder is stone.
- **Even when the roll lands on an ore or gem, only 5 of the tile's 25 drops are ore/gem.** The other 20 are stone.
- **If the roll lands in the stone remainder, the tile holds 25 stone and no ore.**
- Tile types (guaranteed drops such as 5 iron ore) are a **future feature** and are not part of this build.

Chances by level (z):

| Levels | Cumulative roll order |
|---|---|
| 1-25 | 30% copper, 25% iron, 15% gold |
| 26-50 | 20% diamond, 10% ruby, 15% gold, 15% iron |

## 3. Mining

- A `MineAction` (micro) reduces a mine tile's health each execution, until the tile is broken and left as a cave tile.
- A **basic miner takes 2 in-game days to break one mine tile**. Tile health and damage per tick are tuned to that.
- **Several miners can mine the same tile** for higher efficiency, sharing one health pool.
- Mine tile health and drops are stored on the tile itself.

## 4. Miner work loop (a `WorkAction` / macro)

1. Go to the mine (the work building).
2. Enter the MineMap at **(mineCoordX, mineCoordY, 0)**. All miners start there.
3. Choose where to mine: a miner follows the path of their **previous mining** until they reach a dead end, then mines at **random**. Miners forced down the same route (for example at the beginning) end up on the same tiles.
4. To reach their tile they **walk through all the cave tiles already mined out**, so travel gets longer as the mine gets deeper.
5. Mine the tile with `MineAction`. The drops go into the miner's inventory.
6. Carry stone, ore and gems out. They are dropped off **in the mine first, then at storage buildings**, the same way woodcutters use the lumber mill and then storage.
   - Items move on to storage when the mine reaches **50% capacity**.
   - **Applies to both miners and woodcutters:** at the end of their work time, they drop off their carried resources at storage regardless.

## 5. Fit with existing systems

- **Miner memory:** miners keep a memory map of the cave tiles they have **mined out or seen**, not the whole MineMap.
- Mining is a micro action queued by the miner macro with the usual `isQueued` guards. Pathing through cave tiles uses the same movement style as `MoveAction`.
- Stone, ore and gems are items with `ItemType`s, carried in `Delivery` objects with the existing transport-claim system.
- The miner implements the standard `WorkAction` hooks: `hasNothingLeftToDo()`, `canStopNow()` (not while carrying goods), and `setReminder()`.
- Colonists must not touch `Colony` or the real map directly. Changes (a tile broken, drops added to storage) go through the event bus.
- Colonists tick in parallel groups, so tiles several miners can affect need thread-safe health and drop handling.

## 6. Decisions on the previously open points

- Rolls are per tile (once), with 5 ore/gem and 20 stone per tile. See section 2.
- Z coordinates are the levels, and the level chooses the chance table.
- Tile types are ignored for now (future feature).
- Entry is at (mineCoordX, mineCoordY, 0). Several miners may share a tile and its health pool. Paths follow the miner's previous mining until a dead end, then random.
- Miners remember cave tiles they have mined out or seen.
- Skill and tools ("basic miner" vs better) are a future feature.
- Drop-off from the mine to storage at 50% capacity, plus an end-of-shift drop-off for miners and woodcutters.

## 7. Still open

- Nothing currently open.
