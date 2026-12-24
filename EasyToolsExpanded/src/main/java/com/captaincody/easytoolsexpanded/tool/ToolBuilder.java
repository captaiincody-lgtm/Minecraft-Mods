package com.captaincody.easytoolsexpanded.tool;

import java.util.List;
import java.util.Optional;

import com.captaincody.easytoolsexpanded.EasyToolsExpanded;
import com.captaincody.easytoolsexpanded.registry.ModDataComponents;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Builds part and tool stacks. A finished tool is a normal vanilla-style tool: its stats live in standard
 * data components (tool rules, max damage, attribute modifiers), so mining, wear and combat work like vanilla
 * and other mods see a regular tool.
 */
public final class ToolBuilder {
    /** The player's base attack speed; vanilla tool modifiers are relative to it. */
    private static final float PLAYER_ATTACK_SPEED = 4.0F;
    /** The damage of a bare hand, which weapon damage is added to. */
    private static final float PLAYER_ATTACK_DAMAGE = 1.0F;

    /** Tier 8-10 built-in bonuses, per bonus level (1-3). */
    public static final float BONUS_DAMAGE_PER_LEVEL = 3.0F;
    public static final float BONUS_MINING_PER_LEVEL = 0.25F;
    /** Armor: extra max health per piece and bonus level (a full tier-8 set = +5 health = 2.5 hearts, 25% of base). */
    public static final float BONUS_HEALTH_PER_PIECE_LEVEL = 1.25F;
    private static final int RANGED_BASE_DURABILITY = 325;
    /** The Drill mines nine blocks at once, a bit slower. */
    public static final float DRILL_SPEED = 0.75F;
    private static final Identifier REACH_ID = EasyToolsExpanded.id("weapon_reach");
    private static final Identifier GEM_REACH_ID = EasyToolsExpanded.id("gem_reach");
    private static final Identifier SWEEP_ID = EasyToolsExpanded.id("weapon_sweep");
    private static final Identifier BONUS_DAMAGE_ID = EasyToolsExpanded.id("tier_bonus_damage");
    private static final Identifier BONUS_MINING_ID = EasyToolsExpanded.id("tier_bonus_mining");

    private ToolBuilder() {}

    // ---------------------------------------------------------------- parts

    public static ItemStack buildPart(PartType part, EteMaterial material, int count) {
        ItemStack stack = new ItemStack(part.item(), count);
        stack.set(ModDataComponents.MATERIAL.get(), material.id());
        stack.set(DataComponents.ITEM_NAME,
                Component.translatable("item.easytoolsexpanded." + part.id() + ".named", material.displayName()));
        stack.set(DataComponents.CUSTOM_MODEL_DATA,
                new CustomModelData(List.of(), List.of(), List.of(material.id()), List.of(material.color())));
        return stack;
    }

    public static Optional<EteMaterial> materialOf(ItemStack stack) {
        return EteMaterial.byId(stack.get(ModDataComponents.MATERIAL.get()));
    }

    public static Optional<EteMaterial> rodMaterialOf(ItemStack stack) {
        return EteMaterial.byId(stack.get(ModDataComponents.ROD_MATERIAL.get()));
    }

    // ---------------------------------------------------------------- stats

    public static int durability(EteMaterial head, EteMaterial rod) {
        return Math.round(head.durability() * (1.0F + rod.rodDurabilityBonus()));
    }

    public static float miningSpeed(EteMaterial head, EteMaterial rod) {
        return head.miningSpeed() * (1.0F + rod.rodSpeedBonus());
    }

    public static float attackDamage(ToolType type, EteMaterial head) {
        return type.baseDamage(head) + head.attackDamageBonus() * type.damageScale();
    }

    /** Tier 8-10 extra attack damage for this weapon (0 below tier 8). */
    public static float bonusDamage(ToolType type, EteMaterial head) {
        return head.builtInBonus() * BONUS_DAMAGE_PER_LEVEL * type.damageScale();
    }

    // Ranged weapons have no rod: everything comes from the handle's (or frame's) material.

    /** A wooden bow lasts as long as a vanilla one (384); better materials add their own durability on top. */
    public static int rangedDurability(EteMaterial handle) {
        return RANGED_BASE_DURABILITY + handle.durability();
    }

    /** 1.0 = vanilla. The same speed bonus the material gives as a rod. */
    public static float drawSpeed(EteMaterial handle) {
        return 1.0F + handle.rodSpeedBonus();
    }

    /** Draw speed of a finished bow or slingshot, with its speed gems. */
    public static float drawSpeed(ItemStack stack) {
        return materialOf(stack).map(ToolBuilder::drawSpeed).orElse(1.0F) * Gems.attackSpeedMultiplier(stack);
    }

    /** Multiplies the damage of any arrow the bow fires; 1.0 = vanilla. */
    public static float arrowDamageMultiplier(EteMaterial handle) {
        return 1.0F + 0.1F * handle.attackDamageBonus() + 0.25F * handle.builtInBonus();
    }

    /** Damage of each pebble at full pull. */
    public static float pebbleDamage(EteMaterial frame) {
        return 1.25F + 0.25F * frame.attackDamageBonus() + 0.6F * frame.builtInBonus();
    }

    /** Arrow damage multiplier of a finished bow, with its power gem. */
    public static float arrowDamageMultiplier(ItemStack stack) {
        return materialOf(stack).map(ToolBuilder::arrowDamageMultiplier).orElse(1.0F) * Gems.powerMultiplier(stack);
    }

    /** Pebble damage of a finished slingshot, with its power gem. */
    public static float pebbleDamage(ItemStack stack) {
        return materialOf(stack).map(ToolBuilder::pebbleDamage).orElse(1.0F) * Gems.powerMultiplier(stack);
    }

    /** What an arrow's or pebble's material multiplies its damage by; 1.0 = wood, vanilla arrows and other mods' ammo. */
    public static float ammoMultiplier(ItemStack ammo) {
        return materialOf(ammo).map(material -> 1.0F + 0.1F * material.attackDamageBonus()).orElse(1.0F);
    }

    /** Attack-speed modifier: the rod's speed bonus scales the final attack speed. */
    public static float attackSpeedModifier(ToolType type, EteMaterial head, EteMaterial rod) {
        float total = (PLAYER_ATTACK_SPEED + type.baseAttackSpeed(head)) * (1.0F + rod.rodSpeedBonus());
        return total - PLAYER_ATTACK_SPEED;
    }

    // ---------------------------------------------------------------- tools

    /** Assemble a tool. Ranged weapons have no rod: {@code rod} is ignored for them. */
    public static ItemStack buildTool(ToolType type, EteMaterial head, EteMaterial rod, HolderLookup.Provider registries) {
        ItemStack stack = new ItemStack(type.item());
        stack.set(ModDataComponents.MATERIAL.get(), head.id());
        if (!type.isRanged()) {
            stack.set(ModDataComponents.ROD_MATERIAL.get(), rod.id());
        }
        stack.set(DataComponents.ITEM_NAME,
                Component.translatable("item.easytoolsexpanded." + type.id() + ".named", head.displayName()));
        stack.set(DataComponents.MAX_DAMAGE, maxDurability(stack, type, head, rod));
        stack.set(DataComponents.DAMAGE, 0);
        setFireproof(stack, head, registries);
        applyWorkingStats(stack, type, head, rod, registries);
        // Repairs happen only at the Workbench, never in an anvil.
        stack.remove(DataComponents.REPAIRABLE);
        return stack;
    }

    /**
     * Replace the rod on an existing ETE tool, preserving enchantments, custom name, damage ratio,
     * and Broken state (swapping a rod never free-repairs a broken tool).
     */
    public static ItemStack swapRod(ItemStack toolStack, EteMaterial newRod, HolderLookup.Provider registries) {
        ToolType type = ToolType.of(toolStack.getItem());
        EteMaterial head = materialOf(toolStack).orElse(null);
        if (type == null || type.isRanged() || head == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = toolStack.copyWithCount(1);
        int oldMax = Math.max(1, result.getMaxDamage());
        int oldDamage = result.getDamageValue();
        boolean wasBroken = isBroken(result);

        int newMax = maxDurability(result, type, head, newRod);
        result.set(ModDataComponents.ROD_MATERIAL.get(), newRod.id());
        result.set(DataComponents.MAX_DAMAGE, newMax);
        result.remove(DataComponents.REPAIRABLE);

        if (wasBroken) {
            result.setDamageValue(Math.max(0, newMax - 1));
            result.set(DataComponents.CUSTOM_MODEL_DATA,
                    new CustomModelData(List.of(), List.of(true), List.of(head.id(), newRod.id()), List.of(head.color(), newRod.color())));
            applyBrokenStats(result);
        } else {
            int newDamage = Math.min(Math.max(0, newMax - 1), (int) Math.round((double) oldDamage / oldMax * newMax));
            result.setDamageValue(newDamage);
            applyWorkingStats(result, type, head, newRod, registries);
        }
        return result;
    }

    /** Maximum durability of this stack, with its durability gems. */
    private static int maxDurability(ItemStack stack, ToolType type, EteMaterial head, EteMaterial rod) {
        int base = type.isRanged() ? rangedDurability(head) : durability(head, rod);
        return Math.round(base * Gems.durabilityMultiplier(stack));
    }

    /**
     * Rewrite a tool's or armor piece's stats after its gems changed. The share of durability left stays the same, so moving gems in
     * and out never repairs anything, and a Broken tool stays Broken.
     */
    public static void refreshStats(ItemStack stack, HolderLookup.Provider registries) {
        if (Plating.isPlated(stack)) {
            Plating.refresh(stack, registries);
            return;
        }
        ToolType type = ToolType.of(stack.getItem());
        EteMaterial head = materialOf(stack).orElse(null);
        if (type == null || head == null) {
            return;
        }
        EteMaterial rod = rodMaterialOf(stack).orElse(head);
        int oldMax = Math.max(1, stack.getMaxDamage());
        int oldDamage = stack.getDamageValue();
        int newMax = maxDurability(stack, type, head, rod);
        stack.set(DataComponents.MAX_DAMAGE, newMax);
        if (isBroken(stack)) {
            stack.setDamageValue(newMax - 1);
            return;
        }
        stack.setDamageValue(Math.min(newMax - 1, (int) Math.round((double) oldDamage / oldMax * newMax)));
        applyWorkingStats(stack, type, head, rod, registries);
    }

    private static void setFireproof(ItemStack stack, EteMaterial material, HolderLookup.Provider registries) {
        setFireproofIf(stack, material, registries);
    }

    /** Fireproof (survives lava and fire) when the material says so. */
    public static void setFireproofIf(ItemStack stack, EteMaterial material, HolderLookup.Provider registries) {
        if (material.fireproof()) {
            stack.set(DataComponents.DAMAGE_RESISTANT,
                    new DamageResistant(registries.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypeTags.IS_FIRE)));
        }
    }

    /** Clears the "Broken" look flag while keeping the material strings and tint colours. */
    public static void setWorkingModel(ItemStack stack) {
        CustomModelData model = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (model != null) {
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(false), model.strings(), model.colors()));
        }
    }

    // ---------------------------------------------------------------- armor

    /**
     * ETE's own armor (only for materials nothing else makes armor from: steel, Mithril, Adamant, Dragonsteel).
     * It comes plated with its own material.
     */
    public static ItemStack buildArmor(ArmorPiece piece, EteMaterial material, HolderLookup.Provider registries) {
        ArmorStats stats = ArmorStats.of(material);
        ItemStack stack = new ItemStack(piece.item());
        stack.set(ModDataComponents.MATERIAL.get(), material.id());
        stack.set(DataComponents.ITEM_NAME,
                Component.translatable("item.easytoolsexpanded." + piece.id() + ".named", material.displayName()));
        stack.set(DataComponents.DAMAGE, 0);
        stack.set(DataComponents.EQUIPPABLE, Equippable.builder(piece.slot())
                .setEquipSound(SoundEvents.ARMOR_EQUIP_IRON)
                .setAsset(stats.asset())
                .build());
        stack.set(DataComponents.CUSTOM_MODEL_DATA,
                new CustomModelData(List.of(), List.of(false), List.of(material.id()), List.of(material.color())));
        Plating.apply(stack, material, registries);
        return stack;
    }

    /** Whether this stack is one of ETE's own armor pieces. */
    public static boolean isArmor(ItemStack stack) {
        return ArmorPiece.of(stack.getItem()) != null && materialOf(stack).isPresent();
    }

    /** Base attributes of an ETE armor piece (before its plate): armor, toughness, knockback resistance. */
    public static ItemAttributeModifiers eteArmorModifiers(ArmorPiece piece, EteMaterial material) {
        ArmorStats stats = ArmorStats.of(material);
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(piece.slot());
        Identifier id = EasyToolsExpanded.id("armor." + piece.id());
        ItemAttributeModifiers.Builder modifiers = ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id, stats.defense(piece), AttributeModifier.Operation.ADD_VALUE), slot)
                .add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, stats.toughness(), AttributeModifier.Operation.ADD_VALUE), slot);
        if (stats.knockbackResistance() > 0) {
            modifiers.add(Attributes.KNOCKBACK_RESISTANCE,
                    new AttributeModifier(id, stats.knockbackResistance(), AttributeModifier.Operation.ADD_VALUE), slot);
        }
        return modifiers.build();
    }

    // ---------------------------------------------------------------- tools and armor together

    /** Things that wear, break and get repaired at the Tool Bench: ETE tools, ETE armor, and any plated armor. */
    public static boolean isGear(ItemStack stack) {
        return isTool(stack) || isArmor(stack) || Plating.isPlated(stack);
    }

    /** The material a piece of gear is repaired with: a tool's head, or an armor piece's plate. */
    public static Optional<EteMaterial> repairMaterialOf(ItemStack stack) {
        Optional<EteMaterial> plate = Plating.plateOf(stack);
        return plate.isPresent() ? plate : materialOf(stack);
    }

    /** Material items it took to make this gear's head or piece; a full repair costs the same. */
    public static int repairItemCost(ItemStack stack) {
        ToolType type = ToolType.of(stack.getItem());
        if (type != null) {
            return type.headCost();
        }
        ArmorPiece piece = Plating.pieceOf(stack);
        return piece != null ? piece.cost() : 0;
    }

    /** Bring Broken gear back to working order (after a repair). */
    public static void restoreWorkingStats(ItemStack stack, HolderLookup.Provider registries) {
        ToolType type = ToolType.of(stack.getItem());
        EteMaterial material = materialOf(stack).orElse(null);
        if (type != null && material != null) {
            applyWorkingStats(stack, type, material, rodMaterialOf(stack).orElse(material), registries);
            return;
        }
        Plating.plateOf(stack).ifPresent(plate -> Plating.apply(stack, plate, registries));
    }

    /** Whether this stack is an assembled ETE tool. */
    public static boolean isTool(ItemStack stack) {
        return ToolType.of(stack.getItem()) != null && materialOf(stack).isPresent();
    }

    /** Whether this stack is an assembled ETE tool for working blocks (not a weapon). */
    public static boolean isMiningTool(ItemStack stack) {
        ToolType type = ToolType.of(stack.getItem());
        return type != null && !type.isMelee() && !type.isRanged();
    }

    public static boolean isBroken(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(ModDataComponents.BROKEN.get()));
    }

    /**
     * Mining rules, attack stats and the normal (un-cracked) model. Used when a tool is built and when a
     * broken tool is repaired.
     */
    public static void applyWorkingStats(ItemStack stack, ToolType type, EteMaterial head, EteMaterial rod,
            HolderLookup.Provider registries) {
        HolderGetter<Block> blocks = registries.lookupOrThrow(Registries.BLOCK);
        stack.remove(ModDataComponents.BROKEN.get());
        if (type.isRanged()) {
            stack.set(DataComponents.CUSTOM_MODEL_DATA,
                    new CustomModelData(List.of(), List.of(false), List.of(head.id()), List.of(head.color())));
            stack.remove(DataComponents.TOOL);
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
            return;
        }
        float gemPower = Gems.powerMultiplier(stack);
        stack.set(DataComponents.CUSTOM_MODEL_DATA,
                new CustomModelData(List.of(), List.of(false), List.of(head.id(), rod.id()), List.of(head.color(), rod.color())));
        stack.set(DataComponents.TOOL, toolRules(type, miningSpeed(head, rod) * Gems.miningSpeedMultiplier(stack), head, blocks));
        ItemAttributeModifiers.Builder modifiers = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                                (PLAYER_ATTACK_DAMAGE + attackDamage(type, head)) * gemPower - PLAYER_ATTACK_DAMAGE, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, (PLAYER_ATTACK_SPEED + attackSpeedModifier(type, head, rod)) * Gems.attackSpeedMultiplier(stack) - PLAYER_ATTACK_SPEED, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND);
        if (type.extraReach() > 0) {
            modifiers.add(Attributes.ENTITY_INTERACTION_RANGE,
                    new AttributeModifier(REACH_ID, type.extraReach(), AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
        }
        float gemReach = Gems.extraReach(stack);
        if (gemReach > 0) {
            AttributeModifier reach = new AttributeModifier(GEM_REACH_ID, gemReach, AttributeModifier.Operation.ADD_VALUE);
            modifiers.add(Attributes.ENTITY_INTERACTION_RANGE, reach, EquipmentSlotGroup.MAINHAND);
            modifiers.add(Attributes.BLOCK_INTERACTION_RANGE, reach, EquipmentSlotGroup.MAINHAND);
        }
        if (type == ToolType.CLAYMORE) {
            modifiers.add(Attributes.SWEEPING_DAMAGE_RATIO,
                    new AttributeModifier(SWEEP_ID, ToolType.CLAYMORE_SWEEP, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
        }
        int bonus = head.builtInBonus();
        if (bonus > 0 && type.bonusIsDamage()) {
            modifiers.add(Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(BONUS_DAMAGE_ID, bonusDamage(type, head) * gemPower, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
        }
        if (bonus > 0 && type.bonusIsMining()) {
            modifiers.add(Attributes.BLOCK_BREAK_SPEED,
                    new AttributeModifier(BONUS_MINING_ID, bonus * BONUS_MINING_PER_LEVEL, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                    EquipmentSlotGroup.MAINHAND);
        }
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers.build());
    }

    /**
     * Turn gear Broken. A tool mines like a bare hand (10% faster) and deals hand damage; armor gives no
     * protection or bonuses but stays on. Either takes no more wear and shows the cracked model. Its
     * materials and durability stay, so a repair restores it.
     */
    public static void applyBrokenStats(ItemStack stack) {
        stack.set(ModDataComponents.BROKEN.get(), true);
        if (ToolType.of(stack.getItem()) != null) {
            stack.set(DataComponents.TOOL, new Tool(List.of(), 1.1F, 0, true));
        }
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        CustomModelData model = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        List<String> strings = model != null ? model.strings() : List.of();
        List<Integer> colors = model != null ? model.colors() : List.of();
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(true), strings, colors));
    }

    private static Tool toolRules(ToolType type, float speed, EteMaterial head, HolderGetter<Block> blocks) {
        if (type.isMelee()) {
            // Vanilla sword rules: fast on cobwebs and sword-efficient blocks, never breaks blocks in creative.
            return new Tool(List.of(
                    Tool.Rule.minesAndDrops(HolderSet.direct(Blocks.COBWEB.builtInRegistryHolder()), 15.0F),
                    Tool.Rule.overrideSpeed(blocks.getOrThrow(BlockTags.SWORD_EFFICIENT), 1.5F)),
                    1.0F, 2, false);
        }
        if (type == ToolType.DRILL) {
            return new Tool(List.of(
                    Tool.Rule.deniesDrops(blocks.getOrThrow(head.incorrectForDrops())),
                    Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_PICKAXE), speed * DRILL_SPEED),
                    Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_SHOVEL), speed * DRILL_SPEED)),
                    1.0F, 1, true);
        }
        if (type == ToolType.COMBI) {
            return new Tool(List.of(
                    Tool.Rule.deniesDrops(blocks.getOrThrow(head.incorrectForDrops())),
                    Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_PICKAXE), speed),
                    Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_AXE), speed),
                    Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_SHOVEL), speed),
                    Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_HOE), speed)),
                    1.0F, 1, true);
        }
        return new Tool(List.of(
                Tool.Rule.deniesDrops(blocks.getOrThrow(head.incorrectForDrops())),
                Tool.Rule.minesAndDrops(blocks.getOrThrow(type.mineable()), speed)),
                1.0F, 1, true);
    }
}
