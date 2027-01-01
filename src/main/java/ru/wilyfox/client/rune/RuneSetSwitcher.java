package ru.wilyfox.client.rune;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import ru.wilyfox.client.hud.config.ConfigManager;
import ru.wilyfox.client.hud.config.RunesBagConfig;
import ru.wilyfox.client.profiler.ModProfiler;

import java.util.List;

public final class RuneSetSwitcher {

    private RuneSetSwitcher() {
    }

    public static void register() {
    }

    public static boolean handleScreenKeyPressed(Component title, AbstractContainerMenu menu, int keyCode, int scanCode) {
        try (ModProfiler.Scope ignored = ModProfiler.getInstance().scope("ui/RuneSetSwitcher/handleScreenKeyPressed")) {
            if (!RuneSetEffectOverlay.isRuneBagScreen(title)) {
                return false;
            }

            int directIndex = matchDirectSelection(keyCode, scanCode);
            if (directIndex >= 0) {
                return switchToSet(Minecraft.getInstance(), menu, directIndex);
            }

            Minecraft client = Minecraft.getInstance();

            if (matches(client.options.keyLeft, keyCode, scanCode)) {
                return moveSelection(Minecraft.getInstance(), menu, -1);
            }

            if (matches(client.options.keyRight, keyCode, scanCode)) {
                return moveSelection(Minecraft.getInstance(), menu, 1);
            }

            return false;
        }
    }

    /** Mouse-button selectors (mouse4 / mouse5 / middle) from the same "Runes Bag Keybinds" binds. */
    public static boolean handleScreenMouseClicked(Component title, AbstractContainerMenu menu, int button) {
        try (ModProfiler.Scope ignored = ModProfiler.getInstance().scope("ui/RuneSetSwitcher/handleScreenMouseClicked")) {
            if (!RuneSetEffectOverlay.isRuneBagScreen(title)) {
                return false;
            }

            int directIndex = matchDirectSelectionMouse(button);
            if (directIndex >= 0) {
                return switchToSet(Minecraft.getInstance(), menu, directIndex);
            }

            return false;
        }
    }

    private static boolean matches(KeyMapping mapping, int keyCode, int scanCode) {
        return mapping.matches(new net.minecraft.client.input.KeyEvent(keyCode, scanCode, 0));
    }

    private static int matchDirectSelection(int keyCode, int scanCode) {
        // Custom keys from the "Runes Bag Keybinds" settings tab (default 1-9). Read only here, inside
        // the rune-bag screen, so they never collide with the vanilla hotbar keys during gameplay. A raw
        // keyCode is always < MOUSE_CODE_OFFSET, so it never matches a slot bound to a mouse button.
        int[] keys = ConfigManager.get().runesBag.setSelectorKeys;
        for (int i = 0; i < keys.length; i++) {
            if (keys[i] != GLFW.GLFW_KEY_UNKNOWN && keys[i] == keyCode) {
                return i;
            }
        }
        return -1;
    }

    private static int matchDirectSelectionMouse(int button) {
        int code = RunesBagConfig.MOUSE_CODE_OFFSET + button;
        int[] keys = ConfigManager.get().runesBag.setSelectorKeys;
        for (int i = 0; i < keys.length; i++) {
            if (keys[i] == code) {
                return i;
            }
        }
        return -1;
    }

    private static boolean moveSelection(Minecraft client, AbstractContainerMenu menu, int direction) {
        if (menu == null) {
            return false;
        }

        var slots = selectors(menu);
        if (slots.isEmpty()) return false;
        int current = findSelectedSetIndex(menu, slots);
        if (current < 0) {
            current = 0;
        }

        int target = current + direction;
        if (target < 0) {
            target = slots.size() - 1;
        } else if (target >= slots.size()) {
            target = 0;
        }

        return switchToSet(client, menu, target, slots);
    }

    private static boolean switchToSet(Minecraft client, AbstractContainerMenu menu, int targetIndex) {
        return menu != null && switchToSet(client, menu, targetIndex, selectors(menu));
    }

    private static boolean switchToSet(Minecraft client, AbstractContainerMenu menu, int targetIndex, List<Integer> slots) {
        MultiPlayerGameMode gameMode = client.gameMode;
        if (menu == null || gameMode == null || client.player == null) {
            return false;
        }

        if (targetIndex < 0 || targetIndex >= slots.size()) {
            return false;
        }

        int slotIndex = slots.get(targetIndex);
        if (slotIndex < 0 || slotIndex >= menu.slots.size()) {
            return false;
        }

        Slot slot = menu.getSlot(slotIndex);
        if (!slot.hasItem()) {
            return false;
        }

        String status = selectorStatus(slot.getItem());
        if (!RuneLore.canUseSet(status)) {
            return false;
        }

        gameMode.handleContainerInput(menu.containerId, slotIndex, 0, ContainerInput.PICKUP, client.player);
        return true;
    }

    static List<Integer> selectors(AbstractContainerMenu menu) {
        List<Integer> indices = new java.util.ArrayList<>(9);
        for (int i = 0; i < menu.slots.size() && indices.size() < 9; i++) {
            Slot slot = menu.getSlot(i);
            if (!slot.hasItem() || slot.container instanceof net.minecraft.world.entity.player.Inventory) continue;
            String line = selectorStatus(slot.getItem());
            if (RuneLore.isActiveSet(line) || RuneLore.canUseSet(line)) indices.add(i);
        }
        return indices;
    }

    private static int findSelectedSetIndex(AbstractContainerMenu menu, List<Integer> slots) {
        for (int i = 0; i < slots.size(); i++) {
            int slotIndex = slots.get(i);
            if (slotIndex < 0 || slotIndex >= menu.slots.size()) {
                continue;
            }

            Slot slot = menu.getSlot(slotIndex);
            if (!slot.hasItem()) {
                continue;
            }

            String status = selectorStatus(slot.getItem());
            if (RuneLore.isActiveSet(status)) {
                return i;
            }
        }

        return -1;
    }

    private static String selectorStatus(ItemStack stack) {
        List<String> loreLines = getLoreLines(stack);
        for (String line : loreLines) {
            if (RuneLore.isActiveSet(line) || RuneLore.canUseSet(line)) return line;
        }
        return null;
    }

    private static List<String> getLoreLines(ItemStack stack) {
        return ItemLoreReader.read(stack);
    }
}
