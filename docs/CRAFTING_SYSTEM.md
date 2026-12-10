# Crafting, Internal Markets and Desires

Dec 10, 2026

Raw materials become goods at **workshops**; Utopians buy goods at **Internal Markets** when a **desire** (an indefinite mental note) sends them shopping. Code: `engine.crafting`, `engine.buildings.workplaces` (`Workshop`, `Factory`, `CraftsArea`, `Market`, `InternalMarket`), `engine.colonist.desires`, `workAction.crafting`.

## Workshops

| Building | Cost | Staff | Profession | Makes |
| --- | --- | --- | --- | --- |
| Factory | 60 Wood, 120 Stone | 2 | Smelter | Copper/Iron/Gold ingot from 1 matching ore, 30 ticks each |
| Crafts Area | 100 Wood, 20 Stone | 2 | Craftsman | Wooden chair (10 Wood, 60 ticks), Wooden table (20 Wood, 120 ticks) |

- `Recipe` (output supplier, inputs, ticks); `RecipeBook.FACTORY` / `CRAFTS_AREA` hold the lists. Add a recipe there to make it available. Tools go in `CRAFTS_AREA` once skills exist.
- `Workshop.getSpeedMultiplier()` (1.0, a `shortcut:` for upgrades) divides the ticks: `craftTicks(recipe)`.
- The player places `CraftOrder`s (recipe, quantity; cancellable) in the `WorkshopPanel`, like sell orders.
- `Smelter` and `Craftsman` extend the abstract `Artisan`: `JobType.CRAFT`, paid by the **Manufacturing** industry, default weekday 08-18 hours. Both run `ArtisanAction`.

### ArtisanAction decides

1. Assigned building isn't a `Workshop` → done. A fetch, store, move or `CraftAction` is running → wait. Shift over → nothing new.
2. Not reported yet → Move to the workshop.
3. Output (`getOutputTypes()`: INGOT, FURNITURE) in the workshop, and it is 85% full or no orders are left → `StoreAction` of that type (to remembered storage). Storage full → retry in 120 ticks.
4. Oldest open order whose inputs for one unit are here → `CraftAction`: takes the inputs at the start, counts down `craftTicks`, puts the output in the workshop and `addMade(1)`. Otherwise fetch the first missing input for the rest of the order (`FetchAction(ClassSearch)`), skipping inputs whose search is on cooldown; then the next order.
5. Nothing to do → "Waiting for work orders" / "Waiting for materials". `canStopNow()` is false while carrying, storing or mid-craft.

## Markets

`Market` (abstract) holds sell orders, the split and `canAssign` (Traders). The same `TraderAction` works both kinds:

- **Exomarket** (WORKPLACE): outside buyers pay list price + `EXPORT_TAX_PCT` (10%); the whole amount goes through the split. The trader sells as goods arrive.
- **Internal Market** (`BuildingType.MARKET`, 70 Wood, 70 Stone, 2 traders): the trader only stocks the shelf (fetches what open orders lack) and waits. Utopians buy one item at a time at the list price, paid from their wallet (`InternalMarket.buy`), through a `BuyInteraction` with an on-duty trader; the sale fires `SALE` with that trader as seller.

## Desires

An indefinite mental note: something a Utopian wants beyond survival, kept in `ColonistMemory.getDesires()` until fulfilled or no longer wanted. Unlike a `ToDo` it has no due time, and nothing is queued when it is noticed: a Utopian can want a table long before any market exists.

| Piece | What it does |
| --- | --- |
| `Desire` | `key()` (no duplicates), `describe()`, `urgency(now)` = base + growth per day, capped at 250; `stillWanted(am)` and `currentBlocker(am)` judged from their own memory and wallet; `pursue(am)` returns the action; `failedAt(tick, ticks)` sets a cooldown. |
| `Blocker` | Why it can't be pursued now: `NeedsBuilding(type)`, `NeedsCredits(n)`, `Cooldown(until)`. Open: new kinds are allowed. |
| `DesireSet` / `BucketedDesireSet` | Files each desire in one bucket by its blocker: by building type, by price (`TreeMap`), by wake tick, or ready (by urgency). Only the matching bucket is touched when something changes, and choosing is a peek. Removal and staleness are lazy. Unknown blockers fall back to a re-check list. |
| `Noticer` / `NoticerRegistry` | Creates desires from what a Utopian perceives. Event-driven, never polling: each declares its `NoticeTrigger`s (ARRIVED_HOME, HOME_CONTENTS_CHANGED, BUILDING_REMEMBERED, WALLET_CHANGED). |
| `DesireArbiter` | Off duty: the most urgent ready desire is pursued if its urgency ≥ the raw social battery; otherwise recreation. One place to change the rule. |
| `DesireAction` | An action pursuing a desire: ends like recreation (tired, or work due) once `canStopNow()`. |

Triggers are collected by `ActionManager` (the wallet and memory map call back, possibly from other threads) and handled at the start of the colonist's next tick: blocked desires are re-filed, then the noticers for each trigger run.

To add a want: a `Desire` subclass, a `Noticer` that creates it, and a line in `NoticerRegistry`.

### Home furniture (the first want)

- `HomeFurnishingNoticer` (ARRIVED_HOME, HOME_CONTENTS_CHANGED): standing at home, the Utopian refreshes their memory of its contents and notes a `FurnishHomeDesire` per shortfall: 1 table per house (urgency 20), 1 chair per resident (urgency 15), each +10 a day. A piece already there drops the note.
- `FurnishHomeDesire`: blocked until a MARKET is remembered and the wallet covers the list price (Chair 300, Table 600).
- `ShopAction`: walk to the nearest remembered Internal Market → wait for an on-duty trader (patience as at the café) → `BuyInteraction` → carry it home (`DeliverAction` into the house) → desire removed. Not for sale, no trader or can't pay → the desire cools down for 360 ticks.
- The house panel (`DwellingPanel`) lists residents, each piece of furniture placed against how many the home wants (e.g. "Wooden chair 1 / 2 wanted"), and other belongings.
- Furniture has no effect yet beyond being owned. Known gap (`shortcut:`): housemates can both buy the last missing chair, since each only re-checks their own memory of the house.
