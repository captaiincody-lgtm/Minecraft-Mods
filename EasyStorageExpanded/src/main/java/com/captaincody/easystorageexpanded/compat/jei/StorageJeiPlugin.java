package com.captaincody.easystorageexpanded.compat.jei;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.captaincody.easystorageexpanded.EasyStorageExpanded;
import com.captaincody.easystorageexpanded.block.Station;
import com.captaincody.easystorageexpanded.client.TerminalScreen;
import com.captaincody.easystorageexpanded.menu.TerminalMenu;
import com.captaincody.easystorageexpanded.net.ModNetwork;
import com.captaincody.easystorageexpanded.registry.ModMenus;
import com.captaincody.easystorageexpanded.storage.StoreType;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.resource.Resource;

/** JEI's + button lays recipes out in the terminal from what is stored. Only loaded when JEI is installed. */
@JeiPlugin
public class StorageJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return EasyStorageExpanded.id("jei");
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new CraftFromStorage(registration.getTransferHelper()), RecipeTypes.CRAFTING);
    }

    /** Lets JEI's recipe and uses keys work on the stored items, which aren't slots. */
    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(TerminalScreen.class, new IGuiContainerHandler<TerminalScreen>() {
            @Override
            public Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(IClickableIngredientFactory factory,
                    TerminalScreen screen, double mouseX, double mouseY) {
                ItemResource item = screen.storedAt(mouseX, mouseY);
                return item == null ? Optional.empty()
                        : factory.createBuilder(item.toStack()).buildWithArea((int) mouseX - 8, (int) mouseY - 8, 16, 16);
            }
        });
    }

    private record CraftFromStorage(IRecipeTransferHandlerHelper helper)
            implements IRecipeTransferHandler<TerminalMenu, RecipeHolder<CraftingRecipe>> {
        @Override
        public Class<? extends TerminalMenu> getContainerClass() {
            return TerminalMenu.class;
        }

        @Override
        public Optional<MenuType<TerminalMenu>> getMenuType() {
            return Optional.of(ModMenus.TERMINAL.get());
        }

        @Override
        public IRecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
            return RecipeTypes.CRAFTING;
        }

        @Override
        public IRecipeTransferError transferRecipe(TerminalMenu menu, RecipeHolder<CraftingRecipe> recipe, IRecipeSlotsView view,
                Player player, boolean maxTransfer, boolean doTransfer) {
            if (!menu.isInstalled(Station.CRAFTING)) {
                return this.helper.createUserErrorWithTooltip(Component.translatable("gui.easystorageexpanded.jei.no_table"));
            }
            if (doTransfer) {
                menu.setStation(Station.CRAFTING);
                ClientPacketDistributor.sendToServer(new ModNetwork.FillGrid(menu.containerId, recipe.id().identifier()));
                return null;
            }
            List<IRecipeSlotView> missing = missing(menu, view, player);
            return missing.isEmpty() ? null
                    : this.helper.createUserErrorForMissingSlots(Component.translatable("gui.easystorageexpanded.jei.missing"), missing);
        }

        /** The recipe's slots that nothing in the crystal, the grid or the player's inventory can fill. */
        private static List<IRecipeSlotView> missing(TerminalMenu menu, IRecipeSlotsView view, Player player) {
            Map<Resource, Long> left = new HashMap<>(menu.shown(StoreType.ITEM));
            for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
                add(left, stack);
            }
            for (int i = 0; i < 9; i++) {
                add(left, menu.getSlot(TerminalMenu.GRID_START + i).getItem());
            }
            List<IRecipeSlotView> missing = new ArrayList<>();
            for (IRecipeSlotView slot : view.getSlotViews(RecipeIngredientRole.INPUT)) {
                if (slot.isEmpty()) {
                    continue;
                }
                Optional<ItemResource> found = slot.getItemStacks().map(ItemResource::of).filter(item -> left.getOrDefault(item, 0L) > 0).findFirst();
                if (found.isPresent()) {
                    left.merge(found.get(), -1L, Long::sum);
                } else {
                    missing.add(slot);
                }
            }
            return missing;
        }

        private static void add(Map<Resource, Long> left, ItemStack stack) {
            if (!stack.isEmpty()) {
                left.merge(ItemResource.of(stack), (long) stack.getCount(), Long::sum);
            }
        }
    }
}
