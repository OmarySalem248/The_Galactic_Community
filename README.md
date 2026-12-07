# Utopia

[![CI](https://github.com/OmarySalem248/The_Galactic_Community/actions/workflows/ci.yml/badge.svg)](https://github.com/OmarySalem248/The_Galactic_Community/actions/workflows/ci.yml)

A text-based colony simulation in Java. Colonists farm, build, cut wood and mine. Each one makes its own decisions from what it has seen, and their ticks run in parallel.

![img.png](img.png)<!-- TODO: add a screenshot or GIF, e.g. docs/images/screenshot.png -->
<!-- ![Utopia screenshot](docs/images/screenshot.png) -->

## About

Say hello to the Utopians! A village of hard-working individuals for you care for and manage. Delve into the mechanics of utopia as the utopians collect, resources, socialise and maybe even take a life of their own.

Inspired by life sim games and RTSs I started Utopia under the name "The Galactic Community" (A reference to my favourite show that is reflected in the names of the beginner utopians). I used this project as an arena to practice my object oriented programming skills and backend architecture. After pouring so much effort into it, I intergrated AI agents into the  workflow to onto my architecture using my own carefully thought out engineering and design skills.

I am  very excited to show this project, alongside all future features and additions I plan on making! This is only the beginning for the utopians.

## Features


- **Farming:** planting, tending and harvesting crops in farms and incubators.
- **Building:** a build mode, an Engineering Hub and building projects that colonists construct.
- **Woodcutting and mining:** gathering lumber and digging through an underground mine map.
- **Colonist lives:** needs (hunger, sleep), jobs, relationships, families and pregnancy.

## Engineering highlights


- **Parallel colonist ticks.** Every tick, a `ConflictGraph` groups colonists that could touch the same tile or building. Each group runs on its own thread, and the colonists inside a group run in order. That avoids locking everything while still preventing races.
- **Per-colonist memory and fog of war.** Each colonist acts on its own `MemoryMap`, built from its field of view, rather than on the real world map. Colonists can therefore be wrong about the world.
- **Action system.** Macro actions such as "farm" or "deliver" break down into micro actions such as move, pick up or harvest, queued per colonist by its `ActionManager`.
- **Event bus.** Colonists and systems communicate through events instead of calling each other directly.

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the full design.

## Running it

You need **JDK 25 or newer**. The code uses statements before `super(...)` in constructors.

Download `utopia.jar` from the latest release or CI run and start it:

```bash
java -jar utopia.jar
```

Or build it from source with Maven:

```bash
mvn verify                  # compiles, runs the tests, builds target/utopia.jar
java -jar target/utopia.jar
```

## Controls

**Time**
- **End Turn** advances the simulation by one tick (one in-game minute).
- **Auto Run** plays the simulation continuously; press **Stop** to pause.

**Map**
- **Drag** to pan around the map.
- **Click a tile** to open its details: coordinates, any trees or rocks on it, and the building's stats and inventory. Farms and incubators have their own panels.

**Building**
- **Click an Engineering Hub** to enter build mode. Empty tiles are highlighted in green.
- **Click a highlighted tile**, pick a category, then a building. Its cost is shown next to it. Colonists gather the materials and construct it.
- **Esc** or **Cancel Build Mode** leaves build mode.

**Colonists** (left panel)
- **Select Colonist** shows their age, occupation, energy, HP, inventory and current deliveries.
- **Assigned Building** and **Profession** change where they work and what job they do.

**Views**
- The **View** dropdown (top right) switches between the map and the colonists' relationships.

Click on the buildings and explore for yourself :)

## Farming

Food comes from the Farm, which grows plants in **incubators**. A farmer only looks after the incubators assigned to them.

1. **Make someone a farmer.** In the colonist panel, set their **Profession** to Farmer and their **Assigned Building** to the Farm. A farm takes two farmers. (Assigning is done on loading for default utopians, you may change professions freely)
2. **Assign incubators.** Click the Farm on the map. Each incubator slot has a dropdown: pick a farmer for it, or set it back to **Unassigned**.
3. **Watch them work.** During work hours each farmer:
   - plants a seed from the farm's inventory into a free incubator. If there are no seeds anywhere, they search storage for more;
   - tends their plants on schedule. A plant left untended for a full day dies;
   - harvests mature plants into the farm's inventory;
   - carries food (and spare seeds) to storage when the farm is about 85% full.

Incubator colours in the Farm panel show their state: **Growing**, **Needs tending**, **Ready** to harvest, **Dead** or **Empty**.

If a farmer is moved off the farm, their incubators are shared out among the remaining farmers.

## Tests

`mvn test` runs:
- unit tests for the inventory and the conflict graph, including a concurrent read/write test;
- a soak test that runs the game headless for a week of in-game time and fails on any exception.

CI runs these on every push.

## Design docs

- [Architecture overview](docs/ARCHITECTURE.md)
- [Colonist actions](docs/COLONIST_ACTIONS.md)
- [Building system](docs/BUILDING_SYSTEM.md)
- [Lumber system](docs/LUMBER_SYSTEM.md)
- [Mining system](docs/MINING_SYSTEM.md)

## Roadmap

-Flesh out social systems for utopians (friends, family, marriage, religion)

-Add government and leadership into the village.

-Add a away for players to maketheir own utopians.
