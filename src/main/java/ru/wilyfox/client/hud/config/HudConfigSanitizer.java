package ru.wilyfox.client.hud.config;

import ru.wilyfox.client.quickaccess.QuickAccessConfig;

/** Normalizes persisted settings without loading Minecraft or mutating the live theme. */
final class HudConfigSanitizer {
    private HudConfigSanitizer() {}

    static HudConfig sanitize(HudConfig config) {
        HudConfig sanitized = config != null ? config : new HudConfig();
        if (sanitized.snapping == null) sanitized.snapping = new HudSnapConfig();
        sanitized.snapping.sanitize();
        if (sanitized.widgetListSort == null) sanitized.widgetListSort = WidgetListSort.ALPHABETICAL;

        if (sanitized.visuals == null) sanitized.visuals = new VisualsConfig();
        sanitized.visuals.sanitize();
        if (sanitized.render == null) sanitized.render = new RenderConfig();
        if (sanitized.render.timestamp == null) sanitized.render.timestamp = new ChatTimestampConfig();
        sanitized.render.timestamp.sanitize();
        if (sanitized.render.widgetChrome == null) sanitized.render.widgetChrome = WidgetChrome.FROST;
        if (sanitized.autoMessages == null) sanitized.autoMessages = new AutoMessagesConfig();
        if (sanitized.bossWidget == null) sanitized.bossWidget = new BossWidgetConfig();
        if (sanitized.clicker == null) sanitized.clicker = new ClickerConfig();
        sanitized.clicker.sanitize();
        if (sanitized.levelGoal == null) sanitized.levelGoal = new LevelGoalConfig();
        sanitized.levelGoal.sanitize();
        if (sanitized.nearbyWorms == null) sanitized.nearbyWorms = new NearbyMineWidgetConfig();
        if (sanitized.nearbyBarrels == null) sanitized.nearbyBarrels = new NearbyMineWidgetConfig();
        if (sanitized.nearbyCrystals == null) sanitized.nearbyCrystals = new NearbyMineWidgetConfig();
        sanitized.nearbyWorms.sanitize(); sanitized.nearbyBarrels.sanitize(); sanitized.nearbyCrystals.sanitize();
        if (sanitized.miningStatistics == null) sanitized.miningStatistics = new MiningStatisticsConfig();
        sanitized.miningStatistics.sanitize();
        if (sanitized.blocksPerSecondWidget == null) sanitized.blocksPerSecondWidget = new BlocksPerSecondWidgetConfig();
        if (sanitized.dailyBlocks == null) sanitized.dailyBlocks = new DailyBlocksConfig();
        if (sanitized.estimatedTps == null) sanitized.estimatedTps = new EstimatedTpsConfig();
        if (sanitized.fpsWidget == null) sanitized.fpsWidget = new FpsWidgetConfig();
        if (sanitized.imageWidget == null) sanitized.imageWidget = new ImageWidgetConfig();
        sanitized.imageWidget.sanitize();
        if (sanitized.resourceTimers == null) sanitized.resourceTimers = new ResourceTimersConfig();
        sanitized.resourceTimers.reminderMinutes = Math.clamp(sanitized.resourceTimers.reminderMinutes, 1, 1440);
        if (sanitized.dailyCreditsTimer == null) sanitized.dailyCreditsTimer = new ResourceTimersConfig();
        sanitized.dailyCreditsTimer.reminderMinutes = Math.clamp(sanitized.dailyCreditsTimer.reminderMinutes, 1, 1440);
        if (sanitized.fishing == null) sanitized.fishing = new FishingConfig();
        sanitized.fishing.petExperienceOverlayScalePercent = Math.clamp(sanitized.fishing.petExperienceOverlayScalePercent, 50, 300);
        if (sanitized.fishing.markerShape == null) sanitized.fishing.markerShape = FishingConfig.MarkerShape.RING;
        sanitized.fishing.markerWidth = Math.clamp(sanitized.fishing.markerWidth, 1, 5);
        if (sanitized.fishing.nibblesVisibility == null) sanitized.fishing.nibblesVisibility = FishingWidgetVisibility.FISHING_WARP;
        if (sanitized.fishing.nibblesSort == null) sanitized.fishing.nibblesSort = FishingNibblesSort.DIMENSION;
        if (sanitized.fishing.questsVisibility == null) sanitized.fishing.questsVisibility = FishingWidgetVisibility.FISHING_WARP;
        if (sanitized.fishing.questsTypeFilter == null) sanitized.fishing.questsTypeFilter = FishingQuestTypeFilter.ALL;
        if (sanitized.fishing.questsDescription == null) sanitized.fishing.questsDescription = FishingQuestDescriptionMode.FISHING_ROD;
        sanitized.fishing.autoFishDelayTicks = Math.max(0, Math.min(40, sanitized.fishing.autoFishDelayTicks));
        if (sanitized.bossBar == null) sanitized.bossBar = new BossBarConfig();
        if (sanitized.scoreboard == null) sanitized.scoreboard = new ScoreboardConfig();
        if (sanitized.playerHealthBars == null) sanitized.playerHealthBars = new PlayerHealthBarsConfig();
        if (sanitized.alchemy == null) sanitized.alchemy = new AlchemyConfig();
        sanitized.alchemy.autoBrewingCostScalePercent = Math.clamp(sanitized.alchemy.autoBrewingCostScalePercent, 50, 300);
        sanitized.alchemy.recipeActionLeadMillis = Math.max(100, Math.min(2_000, sanitized.alchemy.recipeActionLeadMillis));
        if (sanitized.craftRecipe == null) sanitized.craftRecipe = new CraftRecipeConfig();
        if (sanitized.potionTimers == null) sanitized.potionTimers = new PotionTimersConfig();
        if (sanitized.sellerCooldown == null) sanitized.sellerCooldown = new SellerCooldownConfig();
        if (sanitized.sellerCooldown.filter == null) sanitized.sellerCooldown.filter = SellerCooldownFilter.ALL;
        if (sanitized.comboProgress == null) sanitized.comboProgress = new ComboProgressConfig();
        if (sanitized.wandCooldown == null) sanitized.wandCooldown = new WandCooldownConfig();
        if (sanitized.abilityCooldown == null) sanitized.abilityCooldown = new AbilityCooldownConfig();
        if (sanitized.activeEffects == null) sanitized.activeEffects = new ActiveEffectsConfig();
        if (sanitized.activeRunes == null) sanitized.activeRunes = new ActiveRunesConfig();
        if (sanitized.activePets == null) sanitized.activePets = new ActivePetsConfig();
        if (sanitized.activeMiners == null) sanitized.activeMiners = new ActiveMinersConfig();
        if (sanitized.bossDamage == null) sanitized.bossDamage = new BossDamageConfig();
        if (sanitized.visibilityStatus == null) sanitized.visibilityStatus = new VisibilityStatusConfig();
        if (sanitized.dungeonMap == null) sanitized.dungeonMap = new DungeonMapConfig();
        sanitized.dungeonMap.dungeonZoomPercent = Math.max(100, Math.min(310, sanitized.dungeonMap.dungeonZoomPercent));
        sanitized.dungeonMap.siegeZoomPercent = Math.max(100, Math.min(310, sanitized.dungeonMap.siegeZoomPercent));
        if (sanitized.entityInspect == null) sanitized.entityInspect = new EntityInspectConfig();
        if (sanitized.outgoingChatQueue == null) sanitized.outgoingChatQueue = new OutgoingChatQueueConfig();
        if (sanitized.protocolGraphWidget == null) sanitized.protocolGraphWidget = new ProtocolGraphWidgetConfig();
        if (sanitized.levelProgress == null) sanitized.levelProgress = new LevelProgressConfig();
        if (sanitized.popUps == null) sanitized.popUps = new PopUpsConfig();
        if (sanitized.timeline == null) sanitized.timeline = new TimelineConfig();
        sanitized.timeline.sanitize();
        if (sanitized.boosters == null) sanitized.boosters = new BoostersConfig();
        if (sanitized.bossRespawnMessages == null) sanitized.bossRespawnMessages = new BossRespawnMessagesConfig();
        if (sanitized.bossRespawnMessages.lowHealthFormat == null) {
            sanitized.bossRespawnMessages.lowHealthFormat = new LowHpMessageFormatConfig();
        }
        sanitized.bossRespawnMessages.lowHealthFormat.sanitize();
        if (sanitized.discordRpc == null) sanitized.discordRpc = new DiscordRpcConfig();
        if (sanitized.quickAccess == null) sanitized.quickAccess = new QuickAccessConfig();
        if (sanitized.theme == null) sanitized.theme = new ThemeConfig();
        if (sanitized.theme.preset == null) sanitized.theme.preset = ThemePreset.LINGONBERRY_PIE;
        if (sanitized.widgetLayouts == null) sanitized.widgetLayouts = new java.util.LinkedHashMap<>();
        sanitized.widgetLayouts.remove("PotionRecipeWidget");
        if (sanitized.widgetAppearance == null) sanitized.widgetAppearance = new java.util.LinkedHashMap<>();
        sanitized.widgetAppearance.entrySet().removeIf(entry -> entry.getKey() == null || WidgetCatalog.find(entry.getKey()) == null || entry.getValue() == null);
        sanitized.widgetAppearance.values().forEach(WidgetAppearanceConfig::sanitize);
        if (sanitized.quickAccess.sections == null) sanitized.quickAccess.sections = QuickAccessConfig.createDefaultSections();
        if (sanitized.quickAccess.sections.isEmpty()) sanitized.quickAccess.sections = QuickAccessConfig.createDefaultSections();
        QuickAccessConfig.sanitizeSections(sanitized.quickAccess.sections);
        if (sanitized.autoMessages.entries == null) {
            sanitized.autoMessages.entries = AutoMessagesConfig.createDefaultEntries();
        }
        while (sanitized.autoMessages.entries.size() < 1) {
            sanitized.autoMessages.entries.add(new AutoMessageEntryConfig());
        }
        for (int i = 0; i < sanitized.autoMessages.entries.size(); i++) {
            if (sanitized.autoMessages.entries.get(i) == null) {
                sanitized.autoMessages.entries.set(i, new AutoMessageEntryConfig());
            }
            AutoMessageEntryConfig entry = sanitized.autoMessages.entries.get(i);
            if (entry.message == null) entry.message = "";
            entry.delaySeconds = Math.max(1, entry.delaySeconds);
        }

        if (sanitized.discordRpc.clientId == null) sanitized.discordRpc.clientId = "";
        if (sanitized.discordRpc.largeImageKey == null) sanitized.discordRpc.largeImageKey = "froghelper";
        if (sanitized.discordRpc.largeImageText == null) sanitized.discordRpc.largeImageText = "FrogHelper";
        sanitized.discordRpc.updateIntervalSeconds = Math.max(1, Math.min(60, sanitized.discordRpc.updateIntervalSeconds));
        sanitized.render.extraChatHistoryLines = Math.max(0, Math.min(10000, sanitized.render.extraChatHistoryLines));
        sanitized.theme.widgetBackgroundOpacityPercent = Math.max(0, Math.min(50, sanitized.theme.widgetBackgroundOpacityPercent));
        sanitized.potionTimers.maxEntries = Math.max(1, Math.min(15, sanitized.potionTimers.maxEntries));
        sanitized.potionTimers.belowZeroSeconds = Math.max(0, Math.min(60, sanitized.potionTimers.belowZeroSeconds));
        if (sanitized.bossWidget != null) {
            sanitized.bossWidget.postSpawnShowSeconds = Math.max(0, Math.min(600, sanitized.bossWidget.postSpawnShowSeconds));
            if (sanitized.bossWidget.blacklist == null) {
                sanitized.bossWidget.blacklist = new java.util.LinkedHashSet<>();
            } else {
                java.util.Set<String> normalizedBlacklist = new java.util.LinkedHashSet<>();
                for (String bossId : sanitized.bossWidget.blacklist) {
                    String normalized = ru.wilyfox.client.protocol.BossTypeCatalog.normalizeId(bossId);
                    if (!normalized.isEmpty()) {
                        normalizedBlacklist.add(normalized);
                    }
                }
                sanitized.bossWidget.blacklist = normalizedBlacklist;
            }
        }
        for (WidgetLayoutConfig layout : sanitized.widgetLayouts.values()) {
            if (layout == null) continue;
            layout.sanitizeOffsets();
            if ("PotionRecipeWidget".equals(layout.snapTarget)) {
                layout.snapTarget = null;
                layout.snapOwnCorner = null;
                layout.snapTargetCorner = null;
            }
            if (layout.scale != null) {
                layout.scale = Float.isFinite(layout.scale) ? Math.max(0.5f, Math.min(3f, layout.scale)) : 1f;
            }
            if (layout.xFraction != null) layout.xFraction = finiteFraction(layout.xFraction);
            if (layout.yFraction != null) layout.yFraction = finiteFraction(layout.yFraction);
        }
        // Migrate legacy absolute widget positions to resolution-independent fractions, using the
        // window size they were last saved at (correct reference, before any resize can chain-corrupt).
        if (sanitized.widgetLayouts != null
                && sanitized.lastWindowWidth != null && sanitized.lastWindowHeight != null
                && sanitized.lastWindowWidth > 0 && sanitized.lastWindowHeight > 0) {
            for (WidgetLayoutConfig layout : sanitized.widgetLayouts.values()) {
                if (layout == null) {
                    continue;
                }
                if (layout.xFraction == null && layout.x != null) {
                    layout.xFraction = clampFraction(layout.x / (double) sanitized.lastWindowWidth);
                }
                if (layout.yFraction == null && layout.y != null) {
                    layout.yFraction = clampFraction(layout.y / (double) sanitized.lastWindowHeight);
                }
            }
        }
        if (sanitized.runesBag == null) sanitized.runesBag = new RunesBagConfig();
        sanitized.runesBag.setEffectOverlayScalePercent = Math.clamp(sanitized.runesBag.setEffectOverlayScalePercent, 50, 300);
        if (sanitized.runesBag.setSelectorKeys == null || sanitized.runesBag.setSelectorKeys.length != 9) {
            int[] old = sanitized.runesBag.setSelectorKeys;
            int[] keys = RunesBagConfig.defaultSelectorKeys();
            if (old != null && old.length == 7) System.arraycopy(old, 0, keys, 0, old.length);
            sanitized.runesBag.setSelectorKeys = keys;
        }
        sanitized.theme.customAccentRed = clampColorChannel(sanitized.theme.customAccentRed);
        sanitized.theme.customAccentGreen = clampColorChannel(sanitized.theme.customAccentGreen);
        sanitized.theme.customAccentBlue = clampColorChannel(sanitized.theme.customAccentBlue);
        sanitized.theme.customSecondaryRed = clampColorChannel(sanitized.theme.customSecondaryRed);
        sanitized.theme.customSecondaryGreen = clampColorChannel(sanitized.theme.customSecondaryGreen);
        sanitized.theme.customSecondaryBlue = clampColorChannel(sanitized.theme.customSecondaryBlue);
        sanitized.theme.hardAccentRed = Math.max(0, Math.min(255, sanitized.theme.hardAccentRed));
        sanitized.theme.hardAccentGreen = Math.max(0, Math.min(255, sanitized.theme.hardAccentGreen));
        sanitized.theme.hardAccentBlue = Math.max(0, Math.min(255, sanitized.theme.hardAccentBlue));
        sanitized.playerHealthBars.sizePercent = Math.max(50, Math.min(250, sanitized.playerHealthBars.sizePercent));
        sanitized.playerHealthBars.hardAccentThresholdPercent = Math.max(0, Math.min(100, sanitized.playerHealthBars.hardAccentThresholdPercent));
        sanitized.playerHealthBars.accentStrengthPercent = Math.max(0, Math.min(100, sanitized.playerHealthBars.accentStrengthPercent));

        WidgetCatalog.sanitize(sanitized);
        if (sanitized.chatWidgets == null) sanitized.chatWidgets = new java.util.LinkedHashMap<>();
        sanitized.chatWidgets.entrySet().removeIf(entry -> WidgetCatalog.find(entry.getKey()) == null
                || WidgetCatalog.find(entry.getKey()).chatChannel() == null);
        int customTabs = 0;
        var tabIterator = sanitized.chatWidgets.entrySet().iterator();
        while (tabIterator.hasNext()) {
            var entry = tabIterator.next();
            if (!WidgetCatalog.isCustomChatKey(entry.getKey())) continue;
            if (++customTabs > ChatWidgetConfig.MAX_CUSTOM_TABS) { tabIterator.remove(); continue; }
            if (entry.getValue() == null) entry.setValue(new ChatWidgetConfig(ru.wilyfox.client.chat.ChatTab.ALL));
            entry.getValue().sanitize(ru.wilyfox.client.chat.ChatTab.ALL);
        }
        for (var widget : WidgetCatalog.values()) {
            if (widget.chatChannel() == null) continue;
            var settings = sanitized.chatWidgets.computeIfAbsent(widget.key(), ignored -> new ChatWidgetConfig(widget.chatChannel()));
            if (widget == WidgetCatalog.CHAT_ALL || widget == WidgetCatalog.CHAT_FH) {
                settings.channel = widget.chatChannel();
                settings.title = widget.chatChannel().getTitle(); settings.textFilter = ""; settings.deleted = false;
                if (widget == WidgetCatalog.CHAT_ALL) {
                    settings.detached = false; settings.width = 280; settings.rows = 10; settings.showTitle = true;
                }
                settings.skipOthers = false;
            }
            settings.sanitize(widget.chatChannel());
            if (settings.deleted) settings.detached = false;
        }
        var order = new java.util.LinkedHashSet<String>();
        order.add(WidgetCatalog.CHAT_ALL.key()); order.add(WidgetCatalog.CHAT_FH.key());
        if (sanitized.chatTabOrder != null) for (String key : sanitized.chatTabOrder) {
            var settings = sanitized.chatWidgets.get(key);
            if (settings != null && !settings.deleted) order.add(key);
        }
        for (var widget : WidgetCatalog.values()) if (widget.chatChannel() != null && !sanitized.chatWidgets.get(widget.key()).deleted)
            order.add(widget.key());
        for (var entry : sanitized.chatWidgets.entrySet()) if (!entry.getValue().deleted) order.add(entry.getKey());
        sanitized.chatTabOrder = new java.util.ArrayList<>(order);
        HudLayoutResolver.sanitize(sanitized);
        for (var entry : sanitized.chatWidgets.entrySet()) if (entry.getValue().deleted
                || entry.getKey().equals(WidgetCatalog.CHAT_ALL.key())) {
            String key = entry.getKey();
            sanitized.mainLayout.widgets.remove(key);
            sanitized.widgetLayouts.remove(key); sanitized.widgetLocations.remove(key); sanitized.widgetAppearance.remove(key);
            for (var layout : sanitized.locationLayouts.values()) { layout.widgets.remove(key); layout.placements.remove(key); }
        }
        return sanitized;
    }

    private static int clampColorChannel(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private static Double finiteFraction(double value) {
        return Double.isFinite(value) ? clampFraction(value) : null;
    }

    private static double clampFraction(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
