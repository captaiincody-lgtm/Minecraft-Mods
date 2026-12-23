package com.captaincody.easytoolsexpanded.tool;

import java.util.Optional;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.registry.ModDataComponents;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Armor plates: rods upgrade tools, plates upgrade armor.
 *
 * <p>Any armor piece (vanilla, another mod's, or ETE's own) can take one plate, put together in the Tool
 * Bench's assembly slots. A plated piece:
 * <ul>
 *   <li>gets the plate's bonuses: more durability, armor and toughness, plus max health for tiers 8-10;</li>
 *   <li>lasts at least as long as a tool made of the plate's material;</li>
 *   <li>levels up as its wearer is hit, and takes gems (see {@link Leveling} and {@link Gems});</li>
 *   <li>is repaired at the Tool Bench with the plate's material;</li>
 *   <li>turns Broken at 0 durability instead of being destroyed.</li>
 * </ul>
 * Re-plating replaces the old plate and keeps the level, gems and share of durability left. Stats are always rebuilt from the piece's own base values, so bonuses
 * never stack.
 */
public final class Plating {
    private Plating() {}

    /** Armor that can take a plate: anything worn on head, chest, legs or feet that wears down. */
    public static boolean isPlateable(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        return equippable != null && ArmorPiece.forSlot(equippable.slot()) != null && stack.isDamageableItem();
    }

    public static boolean isPlated(ItemStack stack) {
        return plateOf(stack).isPresent();
    }

    public static Optional<EteMaterial> plateOf(ItemStack stack) {
        return EteMaterial.byId(stack.get(ModDataComponents.PLATE.get()));
    }

    public static ArmorPiece pieceOf(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        return equippable == null ? null : ArmorPiece.forSlot(equippable.slot());
    }

    /** A copy of {@code armor} with a plate of {@code material} on it. */
    public static ItemStack plated(ItemStack armor, EteMaterial material, HolderLookup.Provider registries) {
        ItemStack stack = armor.copyWithCount(1);
        apply(stack, material, registries);
        return stack;
    }

    /** Put (or replace) a plate on this stack and rebuild its stats. Also used to un-break plated armor. */
    public static void apply(ItemStack stack, EteMaterial material, HolderLookup.Provider registries) {
        ArmorPiece piece = pieceOf(stack);
        if (piece == null) {
            return;
        }
        MaterialData.PlateStats plate = material.plateStats();
        stack.set(ModDataComponents.PLATE.get(), material.id());
        stack.remove(ModDataComponents.BROKEN.get());

        updateDurability(stack, piece, material);

        // Attributes: the piece's own base, plus the plate's armor, toughness and (tiers 8-10) health.
        ItemAttributeModifiers base = baseModifiers(stack, piece);
        ItemAttributeModifiers.Builder modifiers = ItemAttributeModifiers.builder();
        for (ItemAttributeModifiers.Entry entry : base.modifiers()) {
            modifiers.add(entry.attribute(), entry.modifier(), entry.slot());
        }
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(piece.slot());
        Identifier id = EasyToolsExpanded.id("plate." + piece.id());
        if (plate.armor() > 0) {
            modifiers.add(Attributes.ARMOR, new AttributeModifier(id, plate.armor(), AttributeModifier.Operation.ADD_VALUE), slot);
        }
        if (plate.toughness() > 0) {
            modifiers.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, plate.toughness(), AttributeModifier.Operation.ADD_VALUE), slot);
        }
        if (material.builtInBonus() > 0) {
            modifiers.add(Attributes.MAX_HEALTH, new AttributeModifier(id,
                    material.builtInBonus() * ToolBuilder.BONUS_HEALTH_PER_PIECE_LEVEL, AttributeModifier.Operation.ADD_VALUE), slot);
        }
        addGem(modifiers, stack, piece, GemType.VITALITY, Attributes.MAX_HEALTH,
                GemType.VITALITY_PER_TIER, AttributeModifier.Operation.ADD_VALUE);
        addGem(modifiers, stack, piece, GemType.SWIFTNESS, Attributes.MOVEMENT_SPEED,
                GemType.SWIFTNESS_PER_TIER, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        addGem(modifiers, stack, piece, GemType.FEATHER, Attributes.FALL_DAMAGE_MULTIPLIER,
                -GemType.FEATHER_PER_TIER, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers.build());
        ToolBuilder.setWorkingModel(stack);
        ToolBuilder.setFireproofIf(stack, material, registries);
        // Plated armor is repaired at the Tool Bench, not in an anvil.
        stack.remove(DataComponents.REPAIRABLE);
    }

    private static void addGem(ItemAttributeModifiers.Builder modifiers, ItemStack stack, ArmorPiece piece, GemType gem,
            Holder<Attribute> attribute, float perTier, AttributeModifier.Operation operation) {
        int tier = Gems.tier(stack, gem);
        if (tier > 0) {
            Identifier id = EasyToolsExpanded.id("gem_" + gem.id() + "." + piece.id());
            modifiers.add(attribute, new AttributeModifier(id, tier * perTier, operation), EquipmentSlotGroup.bySlot(piece.slot()));
        }
    }

    /** Rewrite a plated piece's stats after its gems changed. A Broken piece stays Broken. */
    static void refresh(ItemStack stack, HolderLookup.Provider registries) {
        EteMaterial material = plateOf(stack).orElse(null);
        ArmorPiece piece = pieceOf(stack);
        if (material == null || piece == null) {
            return;
        }
        if (ToolBuilder.isBroken(stack)) {
            updateDurability(stack, piece, material);
            stack.setDamageValue(stack.getMaxDamage() - 1);
        } else {
            apply(stack, material, registries);
        }
    }

    /** Durability of a tool with a head and rod of this material: the least a piece plated with it has. */
    public static int minDurability(EteMaterial plate) {
        return ToolBuilder.durability(plate, plate);
    }

    /** Set the maximum durability from the piece, its plate and its gems, keeping the share that is left. */
    private static void updateDurability(ItemStack stack, ArmorPiece piece, EteMaterial plate) {
        int oldMax = Math.max(1, stack.getMaxDamage());
        int oldDamage = stack.getDamageValue();
        float base = Math.max(baseDurability(stack, piece) * (1.0F + plate.plateStats().durabilityBonus()), minDurability(plate));
        int newMax = Math.round(base * Gems.durabilityMultiplier(stack));
        stack.set(DataComponents.MAX_DAMAGE, newMax);
        stack.setDamageValue(Math.min(newMax - 1, (int) Math.round((double) oldDamage / oldMax * newMax)));
    }

    /** ETE armor uses its material's stats; anything else uses the item's own defaults. */
    private static int baseDurability(ItemStack stack, ArmorPiece piece) {
        if (ArmorPiece.of(stack.getItem()) != null) {
            EteMaterial material = ToolBuilder.materialOf(stack).orElse(null);
            ArmorStats stats = material == null ? null : ArmorStats.of(material);
            if (stats != null) {
                return stats.durability(piece);
            }
        }
        Integer prototype = stack.getPrototype().get(DataComponents.MAX_DAMAGE);
        return prototype != null ? prototype : stack.getMaxDamage();
    }

    private static ItemAttributeModifiers baseModifiers(ItemStack stack, ArmorPiece piece) {
        if (ArmorPiece.of(stack.getItem()) != null) {
            EteMaterial material = ToolBuilder.materialOf(stack).orElse(null);
            if (material != null && ArmorStats.of(material) != null) {
                return ToolBuilder.eteArmorModifiers(piece, material);
            }
        }
        return stack.getPrototype().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
    }

    /** The slot an equipped piece sits in, or null. */
    public static EquipmentSlot slotOf(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        return equippable == null ? null : equippable.slot();
    }
}
