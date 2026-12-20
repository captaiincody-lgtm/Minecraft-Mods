# Easy Tools Expanded (ETE)

A simpler replacement for Tinkers' Construct and Silent Gear: one Workbench, vanilla-shaped part recipes,
a clear tier ladder, and repairs that never waste materials.

- Mod ID: `easytoolsexpanded`
- Minecraft 26.1.2, NeoForge 26.1.2.130, Java 25

## Status

**Milestone 6 — JEI and Jade (current)**

- **JEI** (optional): two Tool Bench categories. *Parts & armor* shows every grid shape in every material;
  *Assembly* shows head + rod = tool, with the rod and result cycling together through every material.
  The Tool Bench is the catalyst for both and has an info page (bank, shredding, repairs, upgrades).
- **Jade** (optional): looking at a Tool Bench shows its tier and how much it holds per material.
- Both load in the dev client (`./gradlew runClient`) so they can be tested there; neither is required.
- **EMI:** no 26.1.2 build of EMI exists yet, so there is no EMI support for now.

**Milestone 5 — Armor, plus UI feedback (done)**

- **Armor** from copper up, crafted straight from material in the grid in the vanilla shapes (no parts).
  Vanilla materials keep vanilla stats and looks; steel sits between iron and diamond; Mithril, Adamant and
  Dragonsteel go past netherite and add max health (+1.25 / 2.5 / 3.75 per piece: a full set is +25 / 50 / 75%
  of base health). Netherite and up are fireproof. Same bank repairs and Broken state as tools.
- **Repair armor** button repairs everything you're wearing in one go (hover it for the total cost).
- **Tool Bench** (renamed from Workbench; the internal ID is still `workbench`, so existing benches stay).
- **Bigger, clearer screen** (240 × 230): labelled "Make parts" / "Assemble" sections, framed result slots,
  and on the Repair tab a bank panel with one bar per material showing its grams.
- **Steeper top-tier bonuses:** tiers 8 / 9 / 10 give +25 / 50 / 75% mining speed or +3 / 6 / 9 attack damage.

**Milestone 4 — Full tier ladder, ores, bench upgrades (done)**

| Tier | Material | Durability | Speed | Rod bonus | Built-in bonus | Source |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | Wood | 59 | 2 | — | — | planks |
| 2 | Stone | 131 | 4 | — | — | cobblestone |
| 3 | Copper | 190 | 5 | +10% / +5% | — | copper ingots |
| 4 | Iron | 250 | 6 | +20% / +10% | — | iron ingots |
| 5 | Steel | 800 | 7 | +30% / +15% | — | blast an iron ingot, or any mod's steel |
| 6 | Diamond | 1,561 | 8 | +40% / +20% | — | diamonds |
| 7 | Netherite | 2,031 | 9 | +50% / +25% | fireproof | netherite ingots |
| 8 | Mithril | 3,000 | 10 | +60% / +30% | +25% mining or +3 damage | ore deep in the overworld (y −64 to −16), needs netherite |
| 9 | Adamant | 4,500 | 11 | +70% / +35% | +50% mining or +6 damage | ore in the Nether, needs mithril |
| 10 | Dragonsteel | 6,500 | 12 | +80% / +40% | +75% mining or +9 damage | ore in the End, needs adamant |
| — | Gold | 32 | 12 | +0% / +20% | — | gold ingots (fast but fragile) |

- **Hoe** added (head: 2 side by side). Tilling works as in vanilla.
- **Bench upgrades** on the Repair tab: 900 g of iron → tier 1, gold → tier 2, diamond → tier 3. Each doubles
  capacity (2,000 → 16,000 g) and changes the bench's trim.
- Repair tab now shows one meter: the material of the tool being repaired, else of the item being shredded,
  else whichever you pick with the arrows.

**Milestone 3 — Material bank, repairs, Broken state (done)**

- Repair tab: put materials in the shred slot and press **Shred** to add grams to the bench's bank
  (nugget 10 g, ingot/plank/cobblestone 90 g, block 810 g). Each material has its own meter, capped at 2,000 g.
- Put a tool in the repair slot: the screen shows the exact cost; **Repair** spends it. If the bank is short,
  it repairs as much as the grams cover.
  `cost (g) = ceil(damage / max durability × items in head × 90)`
- The bank lives in the bench and stays in its item when you break it.
- At 0 durability tools turn **Broken** instead of disappearing: they keep 1 durability, mine like a bare
  hand (+10% speed), deal hand damage, take no more wear, get a cracked look and a red tooltip.
  Any repair brings them back.

**Milestone 2 — Parts and assembly (done)**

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
  tool/                      materials, part/tool types, part recipes, tool builder, repairs
  block/                     WorkbenchBlock, WorkbenchPart, WorkbenchBlockEntity (bank)
  item/                      tool and armor item classes (Broken rule)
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
