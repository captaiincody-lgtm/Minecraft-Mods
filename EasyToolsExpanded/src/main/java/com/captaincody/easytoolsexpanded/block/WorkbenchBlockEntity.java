package com.captaincody.easytoolsexpanded.block;

import java.util.HashMap;
import java.util.Map;

import com.captaincody.easytoolsexpanded.registry.ModBlockEntities;
import com.captaincody.easytoolsexpanded.registry.ModDataComponents;
import com.captaincody.easytoolsexpanded.tool.EteMaterial;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The Workbench's material bank: grams per material, stored on the MAIN half.
 * Capacity per material doubles with each bench tier (2,000 g at tier 0, 16,000 g at tier 3). The grams
 * travel with the bench's item when it is broken.
 *
 * <p>Upgrades are paid from the bank itself: 900 g of iron, then gold, then diamond (10 ingots / gems each).
 */
public class WorkbenchBlockEntity extends BlockEntity {
    public static final int BASE_CAPACITY = 2000;
    public static final int UPGRADE_GRAMS = 900;

    /** What the next upgrade costs, by the bench's current tier. */
    public record UpgradeCost(EteMaterial material, int grams) {}

    private static final com.mojang.serialization.Codec<Map<String, Integer>> BANK_CODEC =
            com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING, com.mojang.serialization.Codec.INT);

    private final Map<String, Integer> grams = new HashMap<>();

    public WorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WORKBENCH.get(), pos, state);
    }

    // ---------------------------------------------------------------- bank

    public int tier() {
        return this.getBlockState().hasProperty(WorkbenchBlock.TIER) ? this.getBlockState().getValue(WorkbenchBlock.TIER) : 0;
    }

    public int capacity() {
        return BASE_CAPACITY << this.tier();
    }

    /** The cost of upgrading from {@code tier}, or null at the top tier. */
    public static UpgradeCost upgradeCost(int tier) {
        String materialId = switch (tier) {
            case 0 -> EteMaterial.IRON_ID;
            case 1 -> EteMaterial.GOLD_ID;
            case 2 -> EteMaterial.DIAMOND_ID;
            default -> null;
        };
        // If a pack removed the material, that upgrade isn't available.
        return EteMaterial.byId(materialId).map(m -> new UpgradeCost(m, UPGRADE_GRAMS)).orElse(null);
    }

    /** Pay for and apply the next upgrade. Both halves change look; capacity doubles. */
    public boolean tryUpgrade() {
        UpgradeCost cost = upgradeCost(this.tier());
        if (cost == null || this.level == null || this.getGrams(cost.material()) < cost.grams()) {
            return false;
        }
        this.spendGrams(cost.material(), cost.grams());
        int newTier = this.tier() + 1;
        BlockState state = this.getBlockState();
        BlockPos otherPos = this.worldPosition.relative(WorkbenchBlock.directionToOtherHalf(state));
        BlockState other = this.level.getBlockState(otherPos);
        this.level.setBlock(this.worldPosition, state.setValue(WorkbenchBlock.TIER, newTier), net.minecraft.world.level.block.Block.UPDATE_ALL);
        if (other.getBlock() instanceof WorkbenchBlock) {
            this.level.setBlock(otherPos, other.setValue(WorkbenchBlock.TIER, newTier), net.minecraft.world.level.block.Block.UPDATE_ALL);
        }
        this.setChanged();
        return true;
    }

    public int getGrams(EteMaterial material) {
        return this.grams.getOrDefault(material.id(), 0);
    }

    public int spaceFor(EteMaterial material) {
        return Math.max(0, this.capacity() - this.getGrams(material));
    }

    public void addGrams(EteMaterial material, int amount) {
        this.grams.put(material.id(), Math.min(this.capacity(), this.getGrams(material) + amount));
        this.setChanged();
    }

    public void spendGrams(EteMaterial material, int amount) {
        this.grams.put(material.id(), Math.max(0, this.getGrams(material) - amount));
        this.setChanged();
    }

    /**
     * Read-only view for the menu: one slot per material (in {@link EteMaterial#ALL} order), then capacity, then tier.
     * Values sync to the client as shorts, so capacity must stay under 32,768 g.
     */
    public ContainerData dataAccess() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index < EteMaterial.all().size()) {
                    return WorkbenchBlockEntity.this.getGrams(EteMaterial.all().get(index));
                }
                return index == EteMaterial.all().size() ? WorkbenchBlockEntity.this.capacity() : WorkbenchBlockEntity.this.tier();
            }

            @Override
            public void set(int index, int value) {}

            @Override
            public int getCount() {
                return EteMaterial.all().size() + 2;
            }
        };
    }

    // ---------------------------------------------------------------- saving

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        // Stored as one map so grams of any material (including pack-added ones) are kept.
        output.store("bank", BANK_CODEC, Map.copyOf(this.grams));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.grams.clear();
        input.read("bank", BANK_CODEC).ifPresent(this.grams::putAll);
        // Benches saved before milestone 7 stored one "grams_<material>" value per material.
        for (EteMaterial material : EteMaterial.all()) {
            int legacy = input.getIntOr("grams_" + material.id(), 0);
            if (legacy > 0) {
                this.grams.merge(material.id(), legacy, Math::max);
            }
        }
    }

    // ---------------------------------------------------------------- item <-> block

    /** Copies the bank onto the bench item when it drops (the loot table uses copy_components). */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!this.grams.isEmpty()) {
            components.set(ModDataComponents.BANK.get(), Map.copyOf(this.grams));
        }
    }

    /** Restores the bank from the bench item when it is placed. */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        Map<String, Integer> stored = components.get(ModDataComponents.BANK.get());
        this.grams.clear();
        if (stored != null) {
            this.grams.putAll(stored);
        }
    }
}
