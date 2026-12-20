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
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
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

    /** Tier 8-10 built-in bonuses, per bonus level (1-3). */
    public static final float BONUS_DAMAGE_PER_LEVEL = 1.0F;
    public static final float BONUS_MINING_PER_LEVEL = 0.10F;
    private static final Identifier BONUS_DAMAGE_ID = EasyToolsExpanded.id("tier_bonus_damage");
    private static final Identifier BONUS_MINING_ID = EasyToolsExpanded.id("tier_bonus_mining");

    private ToolBuilder() {}

    // ---------------------------------------------------------------- parts

    public static ItemStack buildPart(PartType part, EteMaterial material, int count) {
        ItemStack stack = new ItemStack(part.item(), count);
        stack.set(ModDataComponents.MATERIAL.get(), material.id());
        stack.set(DataComponents.ITEM_NAME,
                Component.translatable("item.easytoolsexpanded." + part.id() + ".named", material.displayName()));
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(material.id()), List.of()));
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
        return type.baseDamage(head) + head.attackDamageBonus();
    }

    /** Attack-speed modifier: the rod's speed bonus scales the final attack speed. */
    public static float attackSpeedModifier(ToolType type, EteMaterial head, EteMaterial rod) {
        float total = (PLAYER_ATTACK_SPEED + type.baseAttackSpeed(head)) * (1.0F + rod.rodSpeedBonus());
        return total - PLAYER_ATTACK_SPEED;
    }

    // ---------------------------------------------------------------- tools

    public static ItemStack buildTool(ToolType type, EteMaterial head, EteMaterial rod, HolderLookup.Provider registries) {
        ItemStack stack = new ItemStack(type.item());
        stack.set(ModDataComponents.MATERIAL.get(), head.id());
        stack.set(ModDataComponents.ROD_MATERIAL.get(), rod.id());
        stack.set(DataComponents.ITEM_NAME,
                Component.translatable("item.easytoolsexpanded." + type.id() + ".named", head.displayName()));
        stack.set(DataComponents.MAX_DAMAGE, durability(head, rod));
        stack.set(DataComponents.DAMAGE, 0);
        if (head.fireproof()) {
            stack.set(DataComponents.DAMAGE_RESISTANT,
                    new DamageResistant(registries.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypeTags.IS_FIRE)));
        }
        applyWorkingStats(stack, type, head, rod, registries);
        // Repairs happen only at the Workbench, never in an anvil.
        stack.remove(DataComponents.REPAIRABLE);
        return stack;
    }

    /** Whether this stack is an assembled ETE tool. */
    public static boolean isTool(ItemStack stack) {
        return ToolType.of(stack.getItem()) != null && materialOf(stack).isPresent();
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
        stack.set(DataComponents.CUSTOM_MODEL_DATA,
                new CustomModelData(List.of(), List.of(false), List.of(head.id(), rod.id()), List.of()));
        stack.set(DataComponents.TOOL, toolRules(type, head, rod, blocks));
        ItemAttributeModifiers.Builder modifiers = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, attackDamage(type, head), AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, attackSpeedModifier(type, head, rod), AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND);
        int bonus = head.builtInBonus();
        if (bonus > 0 && type.bonusIsDamage()) {
            modifiers.add(Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(BONUS_DAMAGE_ID, bonus * BONUS_DAMAGE_PER_LEVEL, AttributeModifier.Operation.ADD_VALUE),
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
     * Turn a tool Broken: it mines like a bare hand (10% faster), deals hand damage, takes no more wear,
     * and shows the cracked model. Its head, rod and durability stay, so a repair restores it.
     */
    public static void applyBrokenStats(ItemStack stack) {
        stack.set(ModDataComponents.BROKEN.get(), true);
        stack.set(DataComponents.TOOL, new Tool(List.of(), 1.1F, 0, true));
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        CustomModelData model = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        List<String> strings = model != null ? model.strings() : List.of();
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(true), strings, List.of()));
    }

    private static Tool toolRules(ToolType type, EteMaterial head, EteMaterial rod, HolderGetter<Block> blocks) {
        if (type == ToolType.SWORD) {
            // Vanilla sword rules: fast on cobwebs and sword-efficient blocks, never breaks blocks in creative.
            return new Tool(List.of(
                    Tool.Rule.minesAndDrops(HolderSet.direct(Blocks.COBWEB.builtInRegistryHolder()), 15.0F),
                    Tool.Rule.overrideSpeed(blocks.getOrThrow(BlockTags.SWORD_EFFICIENT), 1.5F)),
                    1.0F, 2, false);
        }
        return new Tool(List.of(
                Tool.Rule.deniesDrops(blocks.getOrThrow(head.incorrectForDrops())),
                Tool.Rule.minesAndDrops(blocks.getOrThrow(type.mineable()), miningSpeed(head, rod))),
                1.0F, 1, true);
    }
}
