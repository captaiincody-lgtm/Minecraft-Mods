# Easy Tools Expanded (ETE)

A simpler replacement for Tinkers' Construct and Silent Gear: one Workbench, vanilla-shaped part recipes,
a clear tier ladder, and repairs that never waste materials.

- Mod ID: `easytoolsexpanded`
- Minecraft 26.1.2, NeoForge 26.1.2.130, Java 25

## Status

**Milestone 2 — Parts and assembly (current)**

- Craft tab: 3x3 grid makes parts in vanilla tool shapes; head + rod makes the tool.
- Materials: wood (planks), stone (any cobblestone), iron (ingots). Inputs are matched by tags.
- Iron rods give +20% durability and +10% speed; wood and stone rods are the no-penalty baseline.
- Tools are ordinary vanilla-style tools underneath (tool rules, durability and damage in standard data
  components), so mining, wear and combat behave like vanilla. Axes strip logs, shovels make paths.
- Tooltips show tier, rod bonus, mining speed, durability and repair material.

| Part | Grid shape | Notes |
| --- | --- | --- |
| Pickaxe head | 3 in a row | any row |
| Axe head | 2 on top, 1 below on either side | anywhere |
| Shovel head | 1 | anywhere |
| Sword blade | 2 stacked, top + middle row | any column |
| Rod | 2 stacked, middle + bottom row | any column; 2 sticks = 1 rod, 2 planks = 2 rods |

**Milestone 1 — Workbench (done)**

- 2-block-wide Workbench that places like a bed (second half goes to your right), breaks as one, and drops one item.
- Opens a screen with **Craft** and **Repair** tabs (placeholders until milestones 2 and 3).
- `tier` blockstate (0–3) with a different trim per tier: wood, iron, gold, diamond. Upgrades come later;
  to preview a tier now, use `/setblock` with `tier=1` etc.

Recipe:

```
P T P     P = any planks
C   C     T = crafting table
P   P     C = cobblestone (any c:cobblestones)
```

## Project layout

```
src/main/java/com/captaincody/easytoolsexpanded/
  EasyToolsExpanded.java     main mod class
  registry/                  blocks, items, menus, data components, creative tab
  tool/                      materials, part/tool types, part recipes, tool builder
  block/                     WorkbenchBlock, WorkbenchPart
  menu/                      WorkbenchMenu (server + client container)
  client/                    screen registration, WorkbenchScreen, tooltips
src/main/resources/
  assets/easytoolsexpanded/  blockstates, models, item models, textures, lang
  data/                      loot table, recipe, mineable tag
```

## Building

```sh
./gradlew build        # jar in build/libs/
./gradlew runClient    # test in a dev client
```
