# Easy Tools Expanded (ETE)

A simpler replacement for Tinkers' Construct and Silent Gear: one Workbench, vanilla-shaped part recipes,
a clear tier ladder, and repairs that never waste materials.

- Mod ID: `easytoolsexpanded`
- Minecraft 26.1.2, NeoForge 26.1.2.130, Java 25

## Status

**Guide book (current)**

The *Easy Tools Guide* explains the whole mod in the game: tools, materials and where to find them, weapons, armor,
repairs, levels and gems. You get one with your first Tool Bench. More can be crafted from a book and a stick.

- **Chapters are files:** `assets/easytoolsexpanded/guide/en_us/<chapter>.json`. Add a file to add a chapter; `order`
  sets its place. Text wraps and flows over pages by itself. A resource pack can replace a chapter, and a translation
  goes in a folder named after its language code.
- **Numbers come from the mod:** material, tool, gem, level and bench tables are built from the same data the game
  uses. In text, `{rapier_pierce}` becomes the real value. The names are listed in `GuideValues`.
- **Tool Bench recipes are checked:** the result shown is what the bench really makes from that shape. A shape it
  doesn't accept is left out and logged. (Crafting table recipes, with a `result`, are typed in by hand.)

| Block in `content` | Shows |
| --- | --- |
| `"text"` | A paragraph. `*word*` is highlighted, `{name}` is a number from the mod |
| `heading` | `text`, optional `icon` |
| `list` | `entries`: bullet points |
| `item` | An `item` with `text` beside it |
| `recipe` | `rows` of a 3x3 grid, optional `key`, `text` and `result` |
| `tool` | A `tool` with the `rows` of its head, its stats in every material, and `text` |
| `materials`, `gem_slots`, `bench_tiers` | Tables built from the mod's data |
| `gems` | Every gem that fits tools, or with `"armor": true` the armor-only ones; `from` says what each is made from |
| `page_break` | Starts a new page |

Items are written as `minecraft:flint`, `#c:ingots/iron`, `tool:drill:iron`, `part:rod:steel`, `armor:helmet:mithril`
or `gem:speed:1`.

**Weapon moves (current)**

Each melee weapon handles in its own way. Moves need the weapon in the main hand and not Broken.

| Weapon | Swing | Move |
| --- | --- | --- |
| Dagger | quick stabs that can land every 3 ticks and barely push the target | right-click: dash backward |
| Rapier | a stab | right-click: dash forward |
| Longsword | slashes one way, then back | a full-strength hit makes the next swing take 5 ticks instead of 18 |
| Claymore | a slow chop from overhead | hold right-click: block 60% of damage from the front; no shield in the other hand |
| Polearm | a long thrust | right-click: leap 4.5 blocks up, then slam down for 125% damage to everything within 3 blocks |

- A dash covers about 4 blocks from a standstill and 6 to 7 after a jump. Cooldown 1.5 s; the polearm's is 4 s.
- A slam makes 10 blocks of falling safe. Dashes and leaps cost as much hunger as a sprinting jump.
- With a shield in the other hand, a rapier, dagger or polearm uses its move first; the shield works while that recharges.
- Weapons made before this keep their old damage and speed until a gem or rod is changed, but have the new moves.
- The numbers are constants at the top of `WeaponMoves`; damage and speed are in `ToolType`.

**Armor levels and gems (current)**

Every plated armor piece (vanilla, modded or ETE's) levels up like a tool, with the same levels, slots and Gems tab.

- **XP:** each worn piece gets 2 per point of damage in a hit, counted before armor and gems reduce it, so better armor
  doesn't level slower. Only hits from a mob, another player or their explosions count; falls, fire, cactus and hits
  blocked by a shield give none. Broken pieces earn none.
- **Armor gems** look like small shields. Four of the material in a diamond shape make tier I; two of the same tier,
  anywhere in the grid, make the next, up to tier III. One of each type per piece. The numbers are
  **per piece**, and the pieces you wear add up.

| Gem | Made from | I | II | III | Full set of III | Effect |
| --- | --- | --- | --- | --- | --- | --- |
| Vitality | glistering melon | +1 | +2 | +3 | +12 | health points (2 = 1 heart) |
| Guard | obsidian | -2% | -4% | -6% | -24% | damage taken from everything but the void, /kill and starving |
| Thorns | cactus | 5% | 10% | 15% | 60% | of each hit, before armor, goes back to the attacker |
| Swiftness | sugar | +2% | +4% | +6% | +24% | movement speed |
| Fire Ward | magma cream | -8% | -17% | -25% | -100% | fire and lava damage |
| Feather | feathers | -8% | -17% | -25% | -100% | fall damage |

- **Durability** and **Self-Repair** gems fit armor too, with the same numbers as on tools.
- A Broken piece's gems do nothing until it is repaired. Re-plating keeps the level and gems.
- **Durability:** a plated piece lasts at least as long as a tool with a head and rod of the plate's material (a steel
  piece has 1,040, was 396 to 576; a Dragonsteel one 11,700, was 1,815 to 2,640). If the piece's own durability plus the
  plate's bonus is higher, that counts instead. Older armor picks this up when it is repaired, re-plated or gets a gem.

**Gems and leveling (done)**

Tools level up by doing their job, weapons by fighting, and levels open gem slots.

| Level | 1 | 10 | 25 | 50 | 100 |
| --- | --- | --- | --- | --- | --- |
| Gem slots | 1 | 2 | 3 | 4 | 5 |
| Total XP | 0 | 315 | 1,740 | 6,615 | 25,740 |

- **XP for tools:** 1 per block the tool is made for (its `mineable/...` tag: stone for a pickaxe, logs for an axe, dirt for
  a shovel) and 1 per log stripped, path made or soil tilled. The Drill counts all nine blocks. Hitting mobs gives none.
  An axe counts as a tool, so it learns from wood and not from fighting.
- **XP for weapons:** 1 per point of damage dealt, with melee weapons, bows and slingshots. Level L to L + 1 takes `10 + 5 x L` XP. Broken gear earns none.
- **Gems tab** at the Tool Bench: put in a tool, then add gems or take them out, for free. One gem of each type per tool,
  whatever its tier.
- **Crafting:** four of the material in a diamond (`.X.` / `X.X` / `.X.`) in a crafting table. Two gems of one tier in
  any arrangement make the next, up to tier V, or III for Luck and Reach. Tier V takes 64 of the material. Upgrading is
  the only way to get more of one effect.

| Gem | Made from | I | II | III | IV | V | Effect |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Speed | redstone dust | +25% | +50% | +80% | +115% | +150% | mining speed |
| | | +10% | +20% | +30% | +40% | +50% | attack and draw speed |
| Luck | lapis | +1 | +2 | +3 | | | extra levels of Fortune and Looting, on top of enchantments |
| Durability | diamonds | +25% | +50% | +100% | +150% | +200% | maximum durability |
| Self-Repair | emeralds | 6 | 12 | 18 | 24 | 30 | durability per minute, while carried anywhere in the inventory |
| | | 0.25% | 0.5% | 0.75% | 1% | 1.25% | ...or this share of the maximum durability, if that is more |
| Power | nether quartz | +10% | +20% | +30% | +40% | +50% | damage of hits, arrows and pebbles |
| Reach | ender pearls | +0.5 | +1 | +1.5 | | | blocks of reach for mining and hitting; not for bows or slingshots |

- Changing gems keeps the same share of durability, so it never repairs anything.
- Self-Repair does not fix a Broken tool: that still takes the bench.
- Swapping a rod keeps the level and gems. The numbers are constants in `GemType` and `Leveling`.

**Weapon types (done)**

Five melee weapons (head + rod, like every other tool) and two ranged ones (handle or frame + **string**, no rod).
Each has one trait, shown in its tooltip. `X` is any material.

| Weapon | Grid shape | Items | Iron, wood rod | Trait |
| --- | --- | --- | --- | --- |
| Sword | 2 stacked (top + middle) | 2 | 6 damage, 1.6 speed | sweeps, as in vanilla |
| Longsword | a full column of 3 | 3 | 5.5 damage, 1.1 speed, every second swing much faster | +0.5 blocks reach, sweeps |
| Rapier | a diagonal of 3 | 3 | 4.6 damage, 1.9 speed | ignores 30% of armor |
| Dagger | a diagonal of 2 | 2 | 2.8 damage, 3.2 speed | +50% damage from behind |
| Claymore | 2 full columns side by side | 6 | 11 damage, 0.9 speed | its sweep deals 75% of the damage to nearby mobs |
| Polearm | `.X.` over `XXX` | 4 | 7.6 damage, 1.1 speed | +1.5 blocks reach |
| Bow | `.X` / `X.` / `.X` (the vanilla bow without its string) | 3 | arrows +20% damage, draws 10% faster | works with any arrow (see Ammo) |
| Slingshot | `X.X` / `.X.` / `.X.` | 4 | 11 pebbles, 1.75 damage each | scatter shot about 34° wide and 12° tall: the closer a mob is, the more pebbles hit it; further out they hit a group |

- Material damage and the tier 8-10 bonus are scaled to each weapon's swing speed, so fast and slow weapons keep
  pace with the sword at every tier.
- Bow: damage x (1 + 10% per point of the material's `attack_damage_bonus`, + 25% per `built_in_bonus`). Draw speed
  is the material's rod `speed_bonus`. Durability is 325 + the material's, so a wooden bow matches vanilla's 384.
- All of them repair at the Tool Bench with the head's or handle's material, and turn Broken instead of vanishing.
- ETE swords now sweep like vanilla swords (they didn't before).

### Ammo

Both kinds are made in the Tool Bench grid from any material.

| Ammo | Grid shape | Makes | Fired by |
| --- | --- | --- | --- |
| Pebbles | `.X.` / `X.X` (3 of a material) | 24 | slingshots; one pebble per shot, which bursts into 11 |
| Arrows | material / stick / feather, top to bottom | 8 | any bow or crossbow, vanilla ones too |

| Material | Wood, Gold | Stone, Copper | Iron | Steel | Diamond | Netherite | Mithril | Adamant | Dragonsteel |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Extra damage | — | +10% | +20% | +25% | +30% | +40% | +50% | +60% | +70% |

- That is 10% per point of the material's `attack_damage_bonus`, on top of the bow's or slingshot's own damage.
- ETE bows also fire vanilla, spectral and tipped arrows. ETE arrows look like vanilla arrows in flight, and can be picked up.
- Slingshots fire what is in the tag `easytoolsexpanded:slingshot_ammo` (only pebbles by default; no longer cobblestone or flint).
- As in vanilla, ammo in the other hand is used first, then the first stack in the inventory.
- **Dry-firing:** with no ammo, both can still be drawn and let go. It makes a sound and costs no durability.

**Armor plates (done)**

Rods upgrade tools; **plates upgrade armor**. Craft a plate from a 2×2 of any material, then put **any armor**
(vanilla, another mod's, or ETE's) and a plate in the Tool Bench's assembly slots.

| Plate | Durability | Armor / piece | Toughness / piece | Extra |
| --- | --- | --- | --- | --- |
| Wood | +10% | +0.5 | — | |
| Stone | +15% | +1 | — | |
| Copper | +25% | +1 | — | |
| Iron | +35% | +1.5 | +0.5 | |
| Gold | +15% | +1 | — | |
| Steel | +50% | +2 | +1 | |
| Diamond | +65% | +2 | +1.5 | |
| Netherite | +80% | +2.5 | +2 | fireproof |
| Mithril | +100% | +3 | +2.5 | +25% health per set, fireproof |
| Adamant | +125% | +3.5 | +3 | +50% health per set, fireproof |
| Dragonsteel | +150% | +4 | +3.5 | +75% health per set, fireproof |

Plated armor is repaired at the Tool Bench with the plate's material and turns **Broken** at 0 durability
instead of being destroyed. Re-plating replaces the old plate (bonuses never stack) and keeps the share of durability left. ETE only makes armor itself
for materials nothing else does (steel, Mithril, Adamant, Dragonsteel); that armor comes plated with its own
material. Vanilla-material armor is crafted the vanilla way.

**Milestone 7 — Materials are data (done)**

Every material is a JSON file in a data pack, loaded into a synced registry. A data pack can rebalance ETE's
materials (put a file at the same path) or add new ones (any namespace). No code needed.

`data/<namespace>/easytoolsexpanded/material/<name>.json` — for example, a pack adding "obsidian":

```json
{
  "tier": 6,
  "order": 65,
  "color": "#3B2A54",
  "head_ingredient": "c:obsidians",
  "incorrect_for_drops": "minecraft:incorrect_for_diamond_tool",
  "tool": { "durability": 2000, "mining_speed": 7.0, "attack_damage_bonus": 3.0, "axe_damage": 5.0, "axe_speed": -3.0 },
  "rod": { "ingredients": ["c:obsidians"], "durability_bonus": 0.45, "speed_bonus": 0.0 },
  "fireproof": true,
  "shred": [ { "tag": "c:obsidians", "grams": 90 } ],
  "armor": { "durability_multiplier": 35, "defense": [3, 8, 6, 3], "toughness": 2.5,
             "knockback_resistance": 0.05, "asset": "minecraft:diamond" }
}
```

| Field | Meaning |
| --- | --- |
| `tier` | Shown in tooltips; 0 means "beside the ladder" (gold) |
| `order` | Position in lists and the bank (ETE uses 10, 20, … 100; gold 200) |
| `color` | Tints the generic textures, so new materials look right without new art |
| `head_ingredient` | Item tag used for heads, armor and repairs |
| `incorrect_for_drops` | Block tag of blocks this tier can't mine (vanilla `incorrect_for_*_tool` or your own) |
| `tool` | Durability, mining speed, attack bonus, axe damage/speed |
| `rod` | Rod ingredients and the bonuses a rod of this material gives (`double_yield`: a tag that makes 2 rods per craft) |
| `built_in_bonus` | 0–3; tiers 8–10 use 1–3 (+25/50/75% mining speed, +3/6/9 damage, +25/50/75% health per armor set) |
| `fireproof` | Tools and armor survive lava |
| `shred` | Grams per item of each tag when shredded |
| `plate` | What a plate of this material adds to armor: `durability_bonus`, `armor`, `toughness` (per piece) |
| `armor` | Optional: ETE makes armor of this material (leave it out if vanilla or another mod already does). Defense is helmet, chestplate, leggings, boots; `asset` picks the worn look |

The display name comes from the lang key `material.<namespace>.<name>`, falling back to the capitalised name.
The server log prints `Loaded N Easy Tools Expanded materials: [...]` at startup.

**Milestone 6 — JEI and Jade (done)**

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
  tool/                      materials (+ data format), part/tool/armor types, part recipes, builders, repairs, gems, leveling
  block/                     WorkbenchBlock, WorkbenchPart, WorkbenchBlockEntity (bank)
  item/                      tool, weapon and armor item classes (Broken rule)
  entity/                    the slingshot's pebble
  move/                      dashes, the longsword combo and the polearm slam
  event/                     plated armor wear, armor gems and XP, weapon traits and moves, gem effects and combat XP
  menu/                      WorkbenchMenu (server + client container)
  client/                    screen registration, WorkbenchScreen, tooltips, first-person weapon swings
  client/guide/              the guide book: reads the chapters, lays out the pages
src/main/resources/
  assets/easytoolsexpanded/  blockstates, models, item models, textures, lang, guide chapters
  data/                      materials, loot tables, recipes, tags, worldgen
```

## Building

```sh
./gradlew build        # jar in build/libs/
./gradlew runClient    # test in a dev client
```
