# Easy Storage Expanded

All of your storage in one place: one terminal, one crystal. No power, no cables, no channels.

For NeoForge on Minecraft 26.1.2. Made with the All the Mods 11 modpack in mind.

## How it works

1. Craft a **Storage Terminal** and place it. It is two blocks wide: a see-through screen, with a crystal holder at its right side.
2. Craft a **Storage Crystal** and put it in the holder. The screen lights up.
3. Open the terminal to store, search, take and craft.

The items belong to the crystal. Take it out and they go with it. Upgrade it at a crafting table and they stay on it.

## Recipes

| Item | Recipe |
| --- | --- |
| Storage Terminal | 4 iron blocks in the corners, 2 diamonds left and right, 3 redstone down the middle |
| Storage Crystal I | 4 diamonds in a 2x2 square |
| Fluid Tank I | 1 diamond with 4 buckets around it |
| Gas Tank I (only with Mekanism) | 1 diamond with 4 glass blocks around it |
| Any of these, one tier up | the crystal or tank plus the material below, in any order |

## Tiers

Crystals and tanks share one upgrade ladder.

| Tier | Material | Crystal: kinds of item | Stacks of each | Tank: kinds | Buckets of each |
| --- | --- | --- | --- | --- | --- |
| I | - | 64 | 4 | 8 | 32 |
| II | 4 gold blocks | 128 | 32 | 12 | 256 |
| III | 4 emerald blocks | 256 | 256 | 16 | 2,048 |
| IV | 4 netherite ingots | 512 | 2,048 | 24 | 16,384 |
| V | 1 nether star | 1,024 | 16,384 | 32 | 131,072 |

The numbers are at the top of `storage/StoreType.java`.

## Upgrade slots

The holder has 8 slots. Workstations are the ordinary blocks, so they need no new recipes.

- **Crafting table**: a 3x3 grid that refills itself from the crystal. JEI's + button lays out recipes from what is stored.
- **Furnace, blast furnace, smoker**: ordinary fuel, and results go into the crystal. Extra ones of the same kind add speed.
  With one showing, shift-click a stored item to send it in to cook or burn.
- **Fluid tank, gas tank**: click the list with a bucket or portable tank to empty or fill it.

## Pipes

Hoppers, pipes and conduits work on either half, from any side, for items, fluids and Mekanism gases. They see everything
that is stored, so use a filter on the pipe to choose what comes out.

## Good to know

- Right-click the holder with a crystal, tank or workstation to put it in. Sneak and right-click it with an empty hand to
  take the crystal out.
- Breaking the terminal drops the crystal and the upgrades. Nothing is lost.
- Contents are saved with the world, not on the item. A crystal copied in creative mode opens the same contents as the original.
- If a mod is removed, its stored items are kept and come back when the mod does.

## Checks

`./gradlew runGameTestServer` runs the in-game checks in `test/StorageGameTests.java`. GitHub runs them on every push.
