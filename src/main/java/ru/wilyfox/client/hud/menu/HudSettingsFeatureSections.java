package ru.wilyfox.client.hud.menu;

import net.minecraft.client.Minecraft;
import ru.wilyfox.client.chat.LowHpMessageFormatter;
import ru.wilyfox.client.discord.DiscordRpcService;
import ru.wilyfox.client.hud.config.ConfigManager;
import ru.wilyfox.client.hud.config.LowHpMessageElement;
import ru.wilyfox.client.hud.config.ThemePreset;
import ru.wilyfox.client.quickaccess.QuickAccessScreen;
import ru.wilyfox.client.calculator.LevelCalculatorScreen;

import java.util.List;
import java.util.Map;

final class HudSettingsFeatureSections {
    private HudSettingsFeatureSections() {
    }

    static void populate(
            Map<SettingsCategory, List<SettingsComponent>> componentsByCategory,
            Runnable rebuildAutoMessageComponents
    ) {
        componentsByCategory.get(SettingsCategory.LEVEL_CALCULATOR).add(new ActionSettingsComponent(
                "Open level calculator", () -> {
                    Minecraft minecraft = Minecraft.getInstance();
                    minecraft.gui.setScreen(new LevelCalculatorScreen(minecraft.gui.screen()));
                }));
        componentsByCategory.get(SettingsCategory.RUNES_BAG_KEYBINDS).add(
                new DragNumberSettingsComponent(0, 0, 0, 0, "Rune set stats scale %",
                        () -> ConfigManager.get().runesBag.setEffectOverlayScalePercent,
                        value -> ConfigManager.get().runesBag.setEffectOverlayScalePercent = value,
                        50, 300).withFormatter(value -> value + "%")
        );
        for (int i = 0; i < 9; i++) {
            final int index = i;
            componentsByCategory.get(SettingsCategory.RUNES_BAG_KEYBINDS).add(
                    new KeybindSettingsComponent(
                            0, 0, 0, 0,
                            "Select Rune Set " + (i + 1),
                            () -> ConfigManager.get().runesBag.setSelectorKeys[index],
                            key -> ConfigManager.get().runesBag.setSelectorKeys[index] = key
                    )
            );
        }

        componentsByCategory.get(SettingsCategory.ALCHEMY).add(new BreakLineSettingsComponent("World"));
        componentsByCategory.get(SettingsCategory.ALCHEMY).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Ingredient markers",
                        () -> ConfigManager.get().render.showAlchemyIngredientMarkers,
                        value -> ConfigManager.get().render.showAlchemyIngredientMarkers = value
                )
        );
        componentsByCategory.get(SettingsCategory.ALCHEMY).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Auto-brewing cost",
                        () -> ConfigManager.get().alchemy.autoBrewingCost,
                        value -> ConfigManager.get().alchemy.autoBrewingCost = value
                )
        );
        componentsByCategory.get(SettingsCategory.ALCHEMY).add(
                new DragNumberSettingsComponent(0, 0, 0, 0, "Auto-brewing cost scale %",
                        () -> ConfigManager.get().alchemy.autoBrewingCostScalePercent,
                        value -> ConfigManager.get().alchemy.autoBrewingCostScalePercent = value,
                        50, 300).withFormatter(value -> value + "%")
                        .withVisibility(() -> ConfigManager.get().alchemy.autoBrewingCost)
        );
        componentsByCategory.get(SettingsCategory.ALCHEMY).add(new BreakLineSettingsComponent("Recipe alerts"));
        componentsByCategory.get(SettingsCategory.ALCHEMY).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Action alerts",
                        () -> ConfigManager.get().alchemy.recipeActionAlerts,
                        value -> ConfigManager.get().alchemy.recipeActionAlerts = value
                )
        );
        componentsByCategory.get(SettingsCategory.ALCHEMY).add(
                new DragNumberSettingsComponent(
                        0, 0, 0, 0,
                        "Alert lead (ms)",
                        () -> ConfigManager.get().alchemy.recipeActionLeadMillis,
                        value -> ConfigManager.get().alchemy.recipeActionLeadMillis = value,
                        100, 2_000, 100
                ).withVisibility(() -> ConfigManager.get().alchemy.recipeActionAlerts)
        );
        componentsByCategory.get(SettingsCategory.ALCHEMY).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Alert sound",
                        () -> ConfigManager.get().alchemy.recipeActionSound,
                        value -> ConfigManager.get().alchemy.recipeActionSound = value
                ).withVisibility(() -> ConfigManager.get().alchemy.recipeActionAlerts)
        );
        componentsByCategory.get(SettingsCategory.ALCHEMY).add(new BreakLineSettingsComponent("Potion effects"));
        componentsByCategory.get(SettingsCategory.ALCHEMY).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Active potions in TAB",
                        () -> ConfigManager.get().alchemy.potionsInTab,
                        value -> ConfigManager.get().alchemy.potionsInTab = value
                )
        );
        componentsByCategory.get(SettingsCategory.ALCHEMY).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Expiration message in chat",
                        () -> ConfigManager.get().alchemy.potionExpirationChat,
                        value -> ConfigManager.get().alchemy.potionExpirationChat = value
                )
        );

        componentsByCategory.get(SettingsCategory.QUICK_ACCESS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Active",
                        () -> ConfigManager.get().quickAccess.active,
                        value -> ConfigManager.get().quickAccess.active = value
                )
        );

        componentsByCategory.get(SettingsCategory.QUICK_ACCESS).add(
                new ActionSettingsComponent(
                        "Open Editor",
                        () -> {
                            Minecraft minecraft = Minecraft.getInstance();
                            minecraft.gui.setScreen(QuickAccessScreen.editor(minecraft.gui.screen()));
                        }
                )
        );

        rebuildAutoMessageComponents.run();

        componentsByCategory.get(SettingsCategory.BOSS_RESPAWN_MESSAGES).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Pre-respawn message",
                        () -> ConfigManager.get().bossRespawnMessages.preRespawnMessage,
                        value -> ConfigManager.get().bossRespawnMessages.preRespawnMessage = value
                )
        );
        componentsByCategory.get(SettingsCategory.BOSS_RESPAWN_MESSAGES).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Pre-respawn clan message",
                        () -> ConfigManager.get().bossRespawnMessages.preRespawnClanMessage,
                        value -> ConfigManager.get().bossRespawnMessages.preRespawnClanMessage = value
                )
        );

        componentsByCategory.get(SettingsCategory.BOSS_RESPAWN_MESSAGES).add(
                new DragNumberSettingsComponent(
                        0, 0, 0, 0,
                        "Pre-respawn seconds",
                        () -> ConfigManager.get().bossRespawnMessages.preRespawnSeconds,
                        value -> ConfigManager.get().bossRespawnMessages.preRespawnSeconds = value,
                        0, 360, 5
                )
        );

        componentsByCategory.get(SettingsCategory.BOSS_RESPAWN_MESSAGES).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Spawned message",
                        () -> ConfigManager.get().bossRespawnMessages.spawnMessage,
                        value -> ConfigManager.get().bossRespawnMessages.spawnMessage = value
                )
        );
        componentsByCategory.get(SettingsCategory.BOSS_RESPAWN_MESSAGES).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Spawned clan message",
                        () -> ConfigManager.get().bossRespawnMessages.spawnClanMessage,
                        value -> ConfigManager.get().bossRespawnMessages.spawnClanMessage = value
                )
        );

        componentsByCategory.get(SettingsCategory.BOSS_RESPAWN_MESSAGES).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Curse message",
                        () -> ConfigManager.get().bossRespawnMessages.curseMessage,
                        value -> ConfigManager.get().bossRespawnMessages.curseMessage = value
                )
        );
        componentsByCategory.get(SettingsCategory.BOSS_RESPAWN_MESSAGES).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Curse clan message",
                        () -> ConfigManager.get().bossRespawnMessages.curseClanMessage,
                        value -> ConfigManager.get().bossRespawnMessages.curseClanMessage = value
                )
        );

        componentsByCategory.get(SettingsCategory.LOW_HP_MESSAGES).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Low HP message",
                        () -> ConfigManager.get().bossRespawnMessages.lowHealthMessage,
                        value -> ConfigManager.get().bossRespawnMessages.lowHealthMessage = value
                )
        );
        componentsByCategory.get(SettingsCategory.LOW_HP_MESSAGES).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Low HP clan message",
                        () -> ConfigManager.get().bossRespawnMessages.lowHealthClanMessage,
                        value -> ConfigManager.get().bossRespawnMessages.lowHealthClanMessage = value
                )
        );

        componentsByCategory.get(SettingsCategory.LOW_HP_MESSAGES).add(
                new DragNumberSettingsComponent(
                        0, 0, 0, 0,
                        "Low HP percent",
                        () -> ConfigManager.get().bossRespawnMessages.lowHealthPercent,
                        value -> ConfigManager.get().bossRespawnMessages.lowHealthPercent = value,
                        1, 100, 1
                )
        );

        componentsByCategory.get(SettingsCategory.LOW_HP_MESSAGES).add(
                new DragNumberSettingsComponent(
                        0, 0, 0, 0,
                        "Low HP cooldown",
                        () -> ConfigManager.get().bossRespawnMessages.lowHealthCooldownSeconds,
                        value -> ConfigManager.get().bossRespawnMessages.lowHealthCooldownSeconds = value,
                        1, 60, 1
                )
        );

        var lowHpComponents = componentsByCategory.get(SettingsCategory.LOW_HP_MESSAGES);
        lowHpComponents.add(new BreakLineSettingsComponent("Message builder"));
        lowHpComponents.add(new LowHpMessagePreviewComponent(
                () -> ConfigManager.get().bossRespawnMessages.lowHealthFormat));
        lowHpComponents.add(new StatusSettingsComponent("Colors: &0 - &f", () -> {
            for (LowHpMessageElement part : LowHpMessageElement.values()) {
                var style = ConfigManager.get().bossRespawnMessages.lowHealthFormat.element(part);
                if (style.visible && !LowHpMessageFormatter.isValidColor(style.colorCode)) return "Invalid code: default color";
            }
            return "Also accepts section-sign codes";
        }));
        for (LowHpMessageElement part : LowHpMessageElement.values()) {
            lowHpComponents.add(new ToggleSettingsComponent(0, 0, 0, 0, part.title(),
                    () -> ConfigManager.get().bossRespawnMessages.lowHealthFormat.element(part).visible,
                    value -> ConfigManager.get().bossRespawnMessages.lowHealthFormat.element(part).visible = value));
            lowHpComponents.add(new TextInputSettingsComponent(0, 0, 0, 0, "Color code",
                    () -> ConfigManager.get().bossRespawnMessages.lowHealthFormat.element(part).colorCode.replace('§', '&'),
                    value -> ConfigManager.get().bossRespawnMessages.lowHealthFormat.element(part).colorCode = value.replace('§', '&'), 2)
                    .withIndent(12)
                    .withVisibility(() -> ConfigManager.get().bossRespawnMessages.lowHealthFormat.element(part).visible));
        }

        componentsByCategory.get(SettingsCategory.PLAYER_HEALTH_BARS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Active",
                        () -> ConfigManager.get().playerHealthBars.active,
                        value -> ConfigManager.get().playerHealthBars.active = value
                )
        );

        componentsByCategory.get(SettingsCategory.PLAYER_HEALTH_BARS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Show numeric HP",
                        () -> ConfigManager.get().playerHealthBars.showNumericHp,
                        value -> ConfigManager.get().playerHealthBars.showNumericHp = value
                )
        );

        componentsByCategory.get(SettingsCategory.PLAYER_HEALTH_BARS).add(
                new DragNumberSettingsComponent(
                        0, 0, 0, 0,
                        "Offset",
                        () -> ConfigManager.get().playerHealthBars.verticalOffset,
                        value -> ConfigManager.get().playerHealthBars.verticalOffset = value,
                        -60, 60
                )
        );

        componentsByCategory.get(SettingsCategory.PLAYER_HEALTH_BARS).add(
                new DragNumberSettingsComponent(
                        0, 0, 0, 0,
                        "Opacity %",
                        () -> ConfigManager.get().playerHealthBars.opacityPercent,
                        value -> ConfigManager.get().playerHealthBars.opacityPercent = value,
                        10, 100
                )
        );

        componentsByCategory.get(SettingsCategory.PLAYER_HEALTH_BARS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Distance fade",
                        () -> ConfigManager.get().playerHealthBars.distanceFade,
                        value -> ConfigManager.get().playerHealthBars.distanceFade = value
                )
        );

        componentsByCategory.get(SettingsCategory.PLAYER_HEALTH_BARS).add(
                new DragNumberSettingsComponent(
                        0, 0, 0, 0,
                        "Bar size %",
                        () -> ConfigManager.get().playerHealthBars.sizePercent,
                        value -> ConfigManager.get().playerHealthBars.sizePercent = value,
                        50, 250
                )
        );

        componentsByCategory.get(SettingsCategory.PLAYER_HEALTH_BARS).add(
                new DragNumberSettingsComponent(
                        0, 0, 0, 0,
                        "Hard accent threshold %",
                        () -> ConfigManager.get().playerHealthBars.hardAccentThresholdPercent,
                        value -> ConfigManager.get().playerHealthBars.hardAccentThresholdPercent = value,
                        0, 100
                )
        );

        componentsByCategory.get(SettingsCategory.PLAYER_HEALTH_BARS).add(
                new DragNumberSettingsComponent(
                        0, 0, 0, 0,
                        "Accent strength %",
                        () -> ConfigManager.get().playerHealthBars.accentStrengthPercent,
                        value -> ConfigManager.get().playerHealthBars.accentStrengthPercent = value,
                        0, 100
                )
        );

        componentsByCategory.get(SettingsCategory.CLICKER).add(new CycleSettingsComponent<>(0, 0, 0, 0,
                "Clicker activation", () -> ConfigManager.get().clicker.activation,
                value -> ConfigManager.get().clicker.activation = value,
                ru.wilyfox.client.hud.config.ClickerConfig.Activation.values(),
                value -> value == ru.wilyfox.client.hud.config.ClickerConfig.Activation.HOLD ? "Hold" : "Toggle"));
        componentsByCategory.get(SettingsCategory.CLICKER).add(new CycleSettingsComponent<>(0, 0, 0, 0,
                "Clicker action", () -> ConfigManager.get().clicker.actionMode,
                value -> ConfigManager.get().clicker.actionMode = value,
                ru.wilyfox.client.hud.config.ClickerConfig.ActionMode.values(),
                value -> value == ru.wilyfox.client.hud.config.ClickerConfig.ActionMode.HOLD ? "Hold mouse button" : "Repeated clicks"));
        componentsByCategory.get(SettingsCategory.CLICKER).add(
                new DragNumberSettingsComponent(
                        0, 0, 0, 0,
                        "CPS",
                        () -> ConfigManager.get().clicker.cps,
                        value -> ConfigManager.get().clicker.cps = value,
                        1, 20
                ).withVisibility(() -> ConfigManager.get().clicker.actionMode == ru.wilyfox.client.hud.config.ClickerConfig.ActionMode.CLICK)
        );

        componentsByCategory.get(SettingsCategory.CLICKER).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Use item",
                        () -> ConfigManager.get().clicker.useItem,
                        value -> ConfigManager.get().clicker.useItem = value
                )
        );

        componentsByCategory.get(SettingsCategory.FISHING).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Pet experience in inventory",
                        () -> ConfigManager.get().fishing.showPetExperienceOverlay,
                        value -> ConfigManager.get().fishing.showPetExperienceOverlay = value
                )
        );

        componentsByCategory.get(SettingsCategory.FISHING).add(
                new DragNumberSettingsComponent(0, 0, 0, 0, "Fish experience scale %",
                        () -> ConfigManager.get().fishing.petExperienceOverlayScalePercent,
                        value -> ConfigManager.get().fishing.petExperienceOverlayScalePercent = value,
                        50, 300).withFormatter(value -> value + "%")
                        .withVisibility(() -> ConfigManager.get().fishing.showPetExperienceOverlay)
        );

        componentsByCategory.get(SettingsCategory.FISHING).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Show markers",
                        () -> ConfigManager.get().fishing.showFishingMarkers,
                        value -> ConfigManager.get().fishing.showFishingMarkers = value
                )
        );
        var markers = componentsByCategory.get(SettingsCategory.FISHING);
        markers.add(new CycleSettingsComponent<>(0, 0, 0, 0, "Marker shape",
                () -> ConfigManager.get().fishing.markerShape, v -> ConfigManager.get().fishing.markerShape = v,
                ru.wilyfox.client.hud.config.FishingConfig.MarkerShape.values(),
                v -> v == ru.wilyfox.client.hud.config.FishingConfig.MarkerShape.BOX ? "Box" : "Ring")
                .withVisibility(() -> ConfigManager.get().fishing.showFishingMarkers));
        markers.add(new CycleSettingsComponent<>(0, 0, 0, 0, "Marker width",
                () -> ConfigManager.get().fishing.markerWidth, v -> ConfigManager.get().fishing.markerWidth = v,
                new Integer[]{1, 2, 3, 4, 5}, v -> v + " px")
                .withVisibility(() -> ConfigManager.get().fishing.showFishingMarkers));
        markers.add(new ToggleSettingsComponent(0, 0, 0, 0, "Marker theme color",
                () -> ConfigManager.get().fishing.markerTheme, v -> ConfigManager.get().fishing.markerTheme = v)
                .withVisibility(() -> ConfigManager.get().fishing.showFishingMarkers));
        markers.add(new ColorPickerSettingsComponent("Marker color", () -> ConfigManager.get().fishing.markerColor,
                v -> ConfigManager.get().fishing.markerColor = v)
                .withVisibility(() -> ConfigManager.get().fishing.showFishingMarkers && !ConfigManager.get().fishing.markerTheme));

        componentsByCategory.get(SettingsCategory.FISHING).add(
                new ToggleSettingsComponent(0, 0, 0, 0, "Cast preview",
                        () -> ConfigManager.get().fishing.showCastPreview,
                        value -> ConfigManager.get().fishing.showCastPreview = value)
                        .withWarningTooltip("Approximate landing point; casts have a small random spread.")
        );

        componentsByCategory.get(SettingsCategory.FISHING).add(
                new ToggleSettingsComponent(0, 0, 0, 0, "Higher nibble notification",
                        () -> ConfigManager.get().fishing.higherBitingNotification,
                        value -> ConfigManager.get().fishing.higherBitingNotification = value)
        );

        componentsByCategory.get(SettingsCategory.FISHING).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "AutoFish",
                        () -> ConfigManager.get().fishing.autoFish,
                        value -> ConfigManager.get().fishing.autoFish = value
                )
        );

        componentsByCategory.get(SettingsCategory.FISHING).add(
                new DragNumberSettingsComponent(
                        0, 0, 0, 0,
                        "AutoFish delay",
                        () -> ConfigManager.get().fishing.autoFishDelayTicks,
                        value -> ConfigManager.get().fishing.autoFishDelayTicks = value,
                        0, 40
                )
        );

        for (ThemePreset preset : ThemePreset.values()) {
            componentsByCategory.get(SettingsCategory.THEME).add(
                    new ThemePresetSettingsComponent(0, 0, 0, 0, preset)
            );
        }

        componentsByCategory.get(SettingsCategory.THEME).add(
                new ColorPickerSettingsComponent(
                        "Primary color",
                        () -> rgb(
                                ConfigManager.get().theme.customAccentRed,
                                ConfigManager.get().theme.customAccentGreen,
                                ConfigManager.get().theme.customAccentBlue
                        ),
                        color -> {
                            ConfigManager.get().theme.customAccentRed = red(color);
                            ConfigManager.get().theme.customAccentGreen = green(color);
                            ConfigManager.get().theme.customAccentBlue = blue(color);
                        }
                )
        );
        componentsByCategory.get(SettingsCategory.THEME).add(
                new ColorPickerSettingsComponent(
                        "Secondary color",
                        () -> rgb(
                                ConfigManager.get().theme.customSecondaryRed,
                                ConfigManager.get().theme.customSecondaryGreen,
                                ConfigManager.get().theme.customSecondaryBlue
                        ),
                        color -> {
                            ConfigManager.get().theme.customSecondaryRed = red(color);
                            ConfigManager.get().theme.customSecondaryGreen = green(color);
                            ConfigManager.get().theme.customSecondaryBlue = blue(color);
                        }
                )
        );

        componentsByCategory.get(SettingsCategory.THEME).add(new BreakLineSettingsComponent("Hard Accent"));
        componentsByCategory.get(SettingsCategory.THEME).add(
                new ColorPickerSettingsComponent(
                        "Hard accent",
                        () -> rgb(
                                ConfigManager.get().theme.hardAccentRed,
                                ConfigManager.get().theme.hardAccentGreen,
                                ConfigManager.get().theme.hardAccentBlue
                        ),
                        color -> {
                            ConfigManager.get().theme.hardAccentRed = red(color);
                            ConfigManager.get().theme.hardAccentGreen = green(color);
                            ConfigManager.get().theme.hardAccentBlue = blue(color);
                        }
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Chat copied",
                        () -> ConfigManager.get().popUps.chatCopyEvent,
                        value -> ConfigManager.get().popUps.chatCopyEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Private message",
                        () -> ConfigManager.get().popUps.privateMessageEvent,
                        value -> ConfigManager.get().popUps.privateMessageEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(0, 0, 0, 0, "Event: FH message",
                        () -> ConfigManager.get().popUps.fhMessageEvent,
                        value -> ConfigManager.get().popUps.fhMessageEvent = value)
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Boss spawned",
                        () -> ConfigManager.get().popUps.bossSpawnEvent,
                        value -> ConfigManager.get().popUps.bossSpawnEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Boss captured",
                        () -> ConfigManager.get().popUps.bossCaptureEvent,
                        value -> ConfigManager.get().popUps.bossCaptureEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Game event",
                        () -> ConfigManager.get().popUps.gameEvent,
                        value -> ConfigManager.get().popUps.gameEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Ability ready",
                        () -> ConfigManager.get().popUps.abilityReadyEvent,
                        value -> ConfigManager.get().popUps.abilityReadyEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Staff ready",
                        () -> ConfigManager.get().popUps.wandReadyEvent,
                        value -> ConfigManager.get().popUps.wandReadyEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Wind Staff",
                        () -> ConfigManager.get().popUps.windStaffReadyEvent,
                        value -> ConfigManager.get().popUps.windStaffReadyEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Seller ready",
                        () -> ConfigManager.get().popUps.sellerReadyEvent,
                        value -> ConfigManager.get().popUps.sellerReadyEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Miner returned",
                        () -> ConfigManager.get().popUps.minerReturnedEvent,
                        value -> ConfigManager.get().popUps.minerReturnedEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Level requirements",
                        () -> ConfigManager.get().popUps.levelReadyEvent,
                        value -> ConfigManager.get().popUps.levelReadyEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Rune set ready",
                        () -> ConfigManager.get().popUps.runeSetReadyEvent,
                        value -> ConfigManager.get().popUps.runeSetReadyEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Potion expired",
                        () -> ConfigManager.get().popUps.potionExpiredEvent,
                        value -> ConfigManager.get().popUps.potionExpiredEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Booster expired",
                        () -> ConfigManager.get().popUps.boosterExpiredEvent,
                        value -> ConfigManager.get().popUps.boosterExpiredEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Barrel found",
                        () -> ConfigManager.get().popUps.barrelFoundEvent,
                        value -> ConfigManager.get().popUps.barrelFoundEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.POP_UPS).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Event: Golden crystal found",
                        () -> ConfigManager.get().popUps.goldenCrystalFoundEvent,
                        value -> ConfigManager.get().popUps.goldenCrystalFoundEvent = value
                )
        );

        componentsByCategory.get(SettingsCategory.DISCORD).add(
                new StatusSettingsComponent(
                        "RPC status",
                        DiscordRpcService::getStatus
                )
        );
        componentsByCategory.get(SettingsCategory.DISCORD).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Privacy mode",
                        () -> ConfigManager.get().discordRpc.privacyMode,
                        value -> ConfigManager.get().discordRpc.privacyMode = value
                )
        );
        componentsByCategory.get(SettingsCategory.DISCORD).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Show elapsed time",
                        () -> ConfigManager.get().discordRpc.showElapsedTime,
                        value -> ConfigManager.get().discordRpc.showElapsedTime = value
                )
        );
        componentsByCategory.get(SettingsCategory.DISCORD).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Show server",
                        () -> ConfigManager.get().discordRpc.showServer,
                        value -> ConfigManager.get().discordRpc.showServer = value
                )
        );
        componentsByCategory.get(SettingsCategory.DISCORD).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Show mirror",
                        () -> ConfigManager.get().discordRpc.showMirror,
                        value -> ConfigManager.get().discordRpc.showMirror = value
                ).withIndent(18).withVisibility(() -> ConfigManager.get().discordRpc.showServer)
        );
        componentsByCategory.get(SettingsCategory.DISCORD).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Show location",
                        () -> ConfigManager.get().discordRpc.showLocation,
                        value -> ConfigManager.get().discordRpc.showLocation = value
                )
        );
        componentsByCategory.get(SettingsCategory.DISCORD).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Show level",
                        () -> ConfigManager.get().discordRpc.showLevel,
                        value -> ConfigManager.get().discordRpc.showLevel = value
                )
        );
        componentsByCategory.get(SettingsCategory.DISCORD).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Show combo",
                        () -> ConfigManager.get().discordRpc.showCombo,
                        value -> ConfigManager.get().discordRpc.showCombo = value
                )
        );
        componentsByCategory.get(SettingsCategory.DISCORD).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Show game event",
                        () -> ConfigManager.get().discordRpc.showGameEvent,
                        value -> ConfigManager.get().discordRpc.showGameEvent = value
                )
        );
        componentsByCategory.get(SettingsCategory.DISCORD).add(
                new ToggleSettingsComponent(
                        0, 0, 0, 0,
                        "Enable auto RPC",
                        () -> ConfigManager.get().discordRpc.active,
                        value -> ConfigManager.get().discordRpc.active = value
                )
        );
    }

    private static int rgb(int red, int green, int blue) {
        return (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
    }

    private static int red(int color) {
        return color >> 16 & 0xFF;
    }

    private static int green(int color) {
        return color >> 8 & 0xFF;
    }

    private static int blue(int color) {
        return color & 0xFF;
    }
}
