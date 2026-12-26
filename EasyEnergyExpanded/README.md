# Easy Energy Expanded

Grow a star for power, and keep that power in giant crystals. For NeoForge on Minecraft 26.1.2.

The [design doc](https://claude.ai/artifact/XT8VHUaSTs8XoKsQqs5aAE) has every cost and number. In the code they are in
`reactor/StarTier.java` and `crystal/EnergyCrystalItem.java`.

## Star Reactor

1. Place a Star Reactor and give it water: a bucket, a pipe, or a water source that touches it.
2. Right-click it to heat it up with copper blocks, gold, diamonds and emeralds, from 100 to 5,000 FE per tick.
3. At full heat it can grow a casing. **Outline** shows the casing in the world, and **Grow** builds it from your inventory. The reactor
   stays where it is and the casing rises above it.
4. Keep growing: ember, red dwarf, yellow sun, white star, blue giant, neutron star, black hole. The last casing is 21 blocks wide and
   makes 200 million FE per tick.

Star Ports are the inputs and outputs. Use a port on any casing block of a finished casing to swap it in. **Pack up** gives the blocks
back, and a broken reactor remembers its tier. Glowstone dust, blaze rods and nether stars are optional boosters.

## Energy crystals

Crystal Holders are half blocks. Holders that touch share their power. A tier 2 crystal needs 2x2 holders, and so on up to 7x7.

- Use a crystal on a holder to put it in. Sneak and use an empty hand to take it out, charge included.
- Use an empty hand to see how much is stored.
- Power goes in through the top and sides, and comes out underneath. Cables that pull can take it from any side.

## Building and testing

```sh
./gradlew build               # jar lands in build/libs/
./gradlew runClient           # plays with JEI and Jade
./gradlew runGameTestServer   # runs the in-game checks in EnergyGameTests
```

Boosters are item tags: `easyenergyexpanded:star_boosters/small`, `medium` and `large`.
