# Easy Storage Expanded

All of your storage in one place: one terminal, and crystals to hold it. No power, no cables, no channels.

For NeoForge on Minecraft 26.1.2. Made with the All the Mods 11 modpack in mind.

## How it works

1. Craft a **Storage Terminal** and place it. It is a table two blocks wide, with a see-through screen on one half and a
   crystal holder on the other.
2. Craft a **Storage Crystal** and put it in the holder. The screen lights up.
3. Open the terminal to store, search, take and craft.
4. Need more room? Upgrade the crystal, or put a **Crystal Extender** against the terminal and fill it with more crystals.

The items belong to the crystal. Take it out and they go with it. Upgrade it and they stay on it.

## Recipes

| Item | Recipe |
| --- | --- |
| Storage Terminal | 4 iron blocks in the corners, 2 diamonds left and right, 3 redstone down the middle |
| Crystal Extender | 4 iron blocks in the corners, 4 redstone on the sides, 1 diamond in the middle |
| Storage Crystal I | 4 diamonds in a 2x2 square |
| Fluid Tank I | 1 diamond with 4 buckets around it |
| Gas Tank I (only with Mekanism) | 1 diamond with 4 glass blocks around it |
| Any crystal or tank, one tier up | the crystal or tank plus the material below, in any order |

## Tiers

Crystals and tanks share one ladder. Every upgrade doubles the types and holds 8 times as many stacks per slot.

| Tier | Material | Crystal: types of item | Stacks per slot | Tank: types | Buckets per slot |
| --- | --- | --- | --- | --- | --- |
| I | - | 64 | 4 | 8 | 32 |
| II | 4 coal blocks | 128 | 32 | 16 | 256 |
| III | 4 copper blocks | 256 | 256 | 32 | 2,048 |
| IV | 4 iron blocks | 512 | 2,048 | 64 | 16,384 |
| V | 4 gold blocks | 1,024 | 16,384 | 128 | 131,072 |
| VI | 4 diamonds | 2,048 | 131,072 | 256 | 1 million |
| VII | 4 diamond blocks | 4,096 | 1 million | 512 | 8.4 million |
| VIII | 4 emeralds | 8,192 | 8.4 million | 1,024 | 67 million |
| IX | 4 emerald blocks | 16,384 | 67 million | 2,048 | 537 million |
| X | 4 netherite ingots | 32,768 | 537 million | 4,096 | 4.3 billion |
| XI | 1 nether star | 65,536 | 4.3 billion | 8,192 | 34 billion |

The numbers are at the top of `storage/StoreType.java`.

## Crystal Extender

Holds 9 more crystals. It joins the terminal when it touches either half, on any side, so up to 10 extenders fit around one
terminal. An extender that only touches another extender isn't connected.

- All crystals work as one storage. An item stays in the crystal that already has it and spills into another when that is full.
  It then counts as a type in both.
- Crystals slot in from the top. Click a socket with a crystal to put it there, or sneak and click with an empty hand to take
  it out.
- Every crystal has its own tier. Put the next material in the slot beside a crystal to upgrade it where it is.
- Pipes can use the extender just like the terminal.

## Finding things

- **Search**: a name, `@mod` or `#tag`.
- **Sort**: name, amount, newest, oldest or mod. Clicking the same one again turns it around. With ProjectE installed there is
  also EMC value, and tooltips show it. The order is remembered.
- **Filter**: show only blocks, tools and armor, food, enchanted items or what is nearly full, and only what is in the crystals
  you tick. While some are ticked, what you store by hand goes into those. Pipes always use all crystals.

## Crystal Drive

The Crystal Drive button on the terminal opens the statistics: types, items, stacks per slot and how full it is, for
every crystal and tank or all crystals together. It also lists what there is most of, what is closest to full, and how much
comes from each mod. Choose a crystal or tank and type in the box above its numbers to name it.

"Full" compares what is stored with every type being in use and filled to its limit.

## Upgrade slots

The holder has 8 slots. Workstations are the ordinary blocks, so they need no new recipes.

- **Crafting table**: a 3x3 grid that refills itself from the crystal. JEI's + button lays out recipes from what is stored.
- **Furnace, blast furnace, smoker**: ordinary fuel, and results go into the crystal. Extra ones of the same kind add speed.
  With one showing, shift-click a stored item to send it in to cook or burn.
- **Fluid tank, gas tank**: click the list with a bucket or portable tank to empty or fill it.

## Pipes

Hoppers, pipes and conduits work on either half and on connected extenders, from any side, for items, fluids and Mekanism gases. They see everything
that is stored, so use a filter on the pipe to choose what comes out.

## Good to know

- Right-click the holder with a crystal, tank or workstation to put it in. Sneak and right-click it with an empty hand to
  take the crystal out.
- Breaking a terminal or extender drops the crystals and upgrades in it. Nothing is lost.
- Contents are saved with the world, not on the item. A crystal copied in creative mode opens the same contents as the original.
- If a mod is removed, its stored items are kept and come back when the mod does.

## Guide book

The *Easy Storage Guide* explains the whole mod in the game. You get one with your first Storage Terminal. More can be crafted from a book and a chest.

- **Chapters are files:** `assets/easystorageexpanded/guide/en_us/<chapter>.json`. `order` sets the place. Text wraps and flows over pages by
  itself. A resource pack can replace a chapter, and a translation goes in a folder named after its language code.
- **Numbers come from the mod:** the tables are built from the same data the game uses, and in text `{crystal_types}` becomes the real
  value. The names are listed in `GuideValues`.
- **Recipes are typed in by hand,** and the `guide_book` game test checks that each one really makes what the book says. A new
  chapter has to be added to the list in `GuideBookTests`.

| Block in `content` | Shows |
| --- | --- |
| `"text"` | A paragraph. `*word*` is highlighted, `{name}` is a number from the mod |
| `heading` | `text`, optional `icon` |
| `list` | `entries`: bullet points |
| `item` | An `item` with `text` beside it |
| `recipe` | `rows` of a 3x3 grid, `key`, `result` and optional `text` |
| `upgrades`, `tiers` | Tables built from the mod's data. `tiers` takes `"of": "crystals"` or `"tanks"` |
| `page_break` | Starts a new page |

A block with `"requires": "<mod id>"` only shows with that mod installed. Items are written as `minecraft:bucket` or
`#c:ingots/iron`.

## Checks

`./gradlew runGameTestServer` runs the in-game checks in `test/StorageGameTests.java`. GitHub runs them on every push.
