package ru.wilyfox.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.wilyfox.client.recipe.PotionRecipeTracker;
import ru.wilyfox.client.recipe.CraftRecipeTracker;
import ru.wilyfox.client.alchemy.AutoBrewingCostOverlay;
import ru.wilyfox.client.boss.BossMenuIconCollector;
import ru.wilyfox.client.hud.widget.HudBlur;
import ru.wilyfox.client.profiler.ModProfiler;
import ru.wilyfox.client.protocol.DiamondWorldProtocolClient;
import ru.wilyfox.client.protocol.AuctionMenu;
import ru.wilyfox.client.rune.PetExperienceOverlay;
import ru.wilyfox.client.rune.RuneSetEffectOverlay;
import ru.wilyfox.client.rune.RuneSetSwitcher;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    @org.spongepowered.asm.mixin.Unique
    private int froghelper$auctionButton = -1;

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void froghelper$finishAuctionClick(net.minecraft.client.input.MouseButtonEvent event,
                                               CallbackInfoReturnable<Boolean> cir) {
        if (froghelper$auctionButton == event.button()) {
            froghelper$auctionButton = -1;
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void froghelper$dragAuction(net.minecraft.client.input.MouseButtonEvent event, double dx, double dy,
                                        CallbackInfoReturnable<Boolean> cir) {
        if (froghelper$auctionButton == event.button()) cir.setReturnValue(true);
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void froghelper$closeAuction(CallbackInfo ci) {
        AuctionMenu.close((Screen) (Object) this);
    }

    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;

    @Shadow
    protected AbstractContainerMenu menu;

    @Shadow
    protected Slot hoveredSlot;

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void froghelper$inspectRecipes(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        double mouseX = event.x(), mouseY = event.y();
        int button = event.button();
        if (ru.wilyfox.client.protocol.AuctionBuyGuard.INSTANCE.click((Screen)(Object)this, menu.containerId, mouseX, mouseY, button)
                || AuctionMenu.click((Screen) (Object) this, mouseX, mouseY, button)) {
            froghelper$auctionButton = button;
            cir.setReturnValue(true);
            return;
        }
        if (button != 1) {
            return;
        }

        Screen screen = (Screen) (Object) this;
        boolean isAlchemyPotionList = ru.wilyfox.client.hud.config.ConfigManager.get().alchemy.recipeActionAlerts
                && screen instanceof ContainerScreen
                && screen.getTitle().getString().contains(PotionRecipeTracker.ALCHEMY_POTION_LIST_TITLE);
        if (isAlchemyPotionList && hoveredSlot != null && hoveredSlot.hasItem()) {
            ItemStack stack = hoveredSlot.getItem();
            if (PotionRecipeTracker.getInstance().inspect(stack, Minecraft.getInstance().player)) {
                cir.setReturnValue(true);
                return;
            }
        }

        if (hoveredSlot == null || !hoveredSlot.hasItem()) {
            CraftRecipeTracker.getInstance().clear();
            return;
        }

        ItemStack stack = hoveredSlot.getItem();
        CraftRecipeTracker.getInstance().inspect(stack, Minecraft.getInstance().player);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void froghelper$handleRuneSetSwitch(net.minecraft.client.input.KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        int keyCode = event.key(), scanCode = event.scancode(), modifiers = event.modifiers();
        Screen screen = (Screen) (Object) this;
        if (RuneSetSwitcher.handleScreenKeyPressed(screen.getTitle(), menu, keyCode, scanCode)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void froghelper$handleRuneSetMouseSwitch(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        double mouseX = event.x(), mouseY = event.y();
        int button = event.button();
        Screen screen = (Screen) (Object) this;
        if (RuneSetSwitcher.handleScreenMouseClicked(screen.getTitle(), menu, button)) {
            cir.setReturnValue(true);
        }
    }

    // Recipe-book screens (including survival inventory) call extractContents
    // directly in 26.2, bypassing AbstractContainerScreen.extractRenderState.
    @Inject(method = "extractContents", at = @At("TAIL"))
    private void froghelper$renderRuneSetEffect(GuiGraphicsExtractor context, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        try (ModProfiler.Scope ignored = ModProfiler.getInstance().scope("ui/containerOverlay/render")) {
            froghelper$renderContainerOverlays(context);
            Screen screen = (Screen) (Object) this;
            ru.wilyfox.client.protocol.AuctionDebug.hover(menu.containerId, hoveredSlot == null ? -1 : hoveredSlot.index, context);
            AuctionMenu.render(screen, context, mouseX, mouseY);
            ru.wilyfox.client.protocol.AuctionBuyGuard.INSTANCE.render(screen, menu.containerId, context);
            if (AuctionMenu.covers(screen, mouseX, mouseY)) hoveredSlot = null;
        }
    }

    private void froghelper$renderContainerOverlays(GuiGraphicsExtractor context) {
        Screen screen = (Screen) (Object) this;
        BossMenuIconCollector.inspect(screen.getTitle(), menu);

        AutoBrewingCostOverlay.OverlayData brewingCost = AutoBrewingCostOverlay.collect(
                screen.getTitle().getString(),
                menu,
                Minecraft.getInstance().player
        );
        if (brewingCost != null) {
            HudBlur.beginFrame(context);
            AutoBrewingCostOverlay.render(context, leftPos + 184, topPos + 8, brewingCost);
        }

        // Rune-set buff info now lives in the rune-bag window itself (moved off the player inventory).
        if (RuneSetEffectOverlay.isRuneBagScreen(screen.getTitle())) {
            RuneSetEffectOverlay.updateCooldownStore(menu); // feeds RuneSetCooldownStore (ActiveRunes bar)
            // Optimistic HUD update: sync active runes straight from the bag (swap / add / remove /
            // set-select) so changes show immediately, without waiting for the load-delayed packet.
            // Gated on a loaded bag so it doesn't clear the HUD on the empty frames right after opening.
            if (RuneSetEffectOverlay.isRuneBagLoaded(menu)) {
                DiamondWorldProtocolClient.updateActiveRunesFromBag(RuneSetEffectOverlay.collectActiveRuneNames(menu));
            }
            RuneSetEffectOverlay.OverlayData data = RuneSetEffectOverlay.collect(menu);
            if (data != null) {
                int panelX = leftPos - 8;
                int panelY = topPos + 8;

                HudBlur.beginFrame(context); // container screen: capture here for the frosted plate's blur
                RuneSetEffectOverlay.render(context, panelX, panelY, data);
            }
            return;
        }

        // Player inventory: only the pet-experience plate (rune buffs moved to the rune bag).
        if (!ru.wilyfox.client.hud.config.ConfigManager.get().fishing.showPetExperienceOverlay
                || !RuneSetEffectOverlay.isPlayerInventoryScreen(screen)) {
            return;
        }

        PetExperienceOverlay.OverlayData petExpData = PetExperienceOverlay.collect(menu);
        if (petExpData == null) {
            return;
        }

        HudBlur.beginFrame(context);
        int rightPanelX = leftPos + 176 + 8;
        int rightPanelY = topPos + 8;
        PetExperienceOverlay.render(context, rightPanelX, rightPanelY, petExpData);
    }
}
