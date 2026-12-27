package ru.wilyfox.client.protocol;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ru.wilyfox.boss.BossInfo;
import ru.wilyfox.boss.BossTimerMath;
import ru.wilyfox.client.boss.BossDamageInfo;
import ru.wilyfox.client.miner.ActiveMinerInfo;
import ru.wilyfox.client.pet.ActivePetInfo;
import ru.wilyfox.client.rune.RuneSetCooldownStore;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static ru.wilyfox.FrogHelper.LOGGER;
import static ru.wilyfox.client.debug.DebugLogger.info;
import static ru.wilyfox.client.debug.DebugLogger.warn;
import static ru.wilyfox.client.debug.DebugLogger.isEnabled;

final class ProtocolPayloadHandlers {
    private static final int BOSSTIMER_PREVIEW_LIMIT = 8;
    private static final int BOSSTYPE_PREVIEW_LIMIT = 6;
    private static final int ACTIVE_RUNES_PREVIEW_LIMIT = 5;
    private static final int PETTYPE_PREVIEW_LIMIT = 6;
    private static final int ACTIVE_PETS_PREVIEW_LIMIT = 6;
    private static final int ABILITY_PREVIEW_LIMIT = 6;
    private static final int STAFF_PREVIEW_LIMIT = 6;
    private static final int POTION_PREVIEW_LIMIT = 6;
    private static final int BOOSTER_PREVIEW_LIMIT = 6;
    private static final int BOSSCOLLECT_GROUP_PREVIEW_LIMIT = 6;
    private static final int BOSSCOLLECT_VALUE_PREVIEW_LIMIT = 4;
    private static final long RUNE_SET_COOLDOWN_MILLIS = 10_000L;

    private ProtocolPayloadHandlers() {
    }

    static boolean handleDungeonPosition(ProtocolState state, byte[] data) {
        try {
            state.dungeonPosition = DwDungeonPositionDecoder.decode(data);
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse dungeonpos payload", exception);
            return false;
        }
    }

    static boolean handleBossTimers(ProtocolState state, byte[] data) {
        try {
            DwBossTimersPacket packet = DwBossTimersDecoder.decode(data);
            applyBossTimers(state, packet);

            if (!isEnabled()) {
                return true;
            }

            if (packet.timers().isEmpty()) {
                info(LOGGER, "DW protocol: bosstimers parsed successfully, entries=0");
                return true;
            }

            long min = packet.timers().values().stream().min(Long::compareTo).orElse(0L);
            long max = packet.timers().values().stream().max(Long::compareTo).orElse(0L);
            String preview = isEnabled() ? packet.timers().entrySet().stream()
                    .sorted(Map.Entry.comparingByValue())
                    .limit(BOSSTIMER_PREVIEW_LIMIT)
                    .map(entry -> entry.getKey() + "=" + ProtocolPayloadSupport.formatRemainingMillis(entry.getValue()))
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: bosstimers parsed successfully, entries={}, min={}, max={}, first={}",
                    packet.timers().size(),
                    ProtocolPayloadSupport.formatRemainingMillis(min),
                    ProtocolPayloadSupport.formatRemainingMillis(max),
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse bosstimers payload", exception);
            return false;
        }
    }

    static boolean handleBossTypes(ProtocolState state, byte[] data) {
        try {
            DwBossTypesPacket packet = DwBossTypesDecoder.decode(data);
            applyBossTypes(state, packet);

            if (!isEnabled()) {
                return true;
            }

            if (packet.types().isEmpty()) {
                info(LOGGER, "DW protocol: bosstypes parsed successfully, entries=0");
                return true;
            }

            String preview = isEnabled() ? packet.types().values().stream()
                    .sorted(Comparator.comparingInt(DwBossType::level))
                    .limit(BOSSTYPE_PREVIEW_LIMIT)
                    .map(type -> type.id() + "=" + type.name() + " lvl " + type.level())
                    .collect(Collectors.joining(", ")) : "";

            String iconPreview = isEnabled() ? packet.types().values().stream()
                    .sorted(Comparator.comparingInt(DwBossType::level))
                    .limit(BOSSTYPE_PREVIEW_LIMIT)
                    .map(type -> type.id() + "={" + type.material() + ", cmd=" + type.customModelData() + "}")
                    .collect(Collectors.joining(", ")) : "";

            long raidCount = packet.types().values().stream().filter(DwBossType::raid).count();
            info(
                    LOGGER,
                    "DW protocol: bosstypes parsed successfully, entries={}, raids={}, first={}",
                    packet.types().size(),
                    raidCount,
                    preview
            );
            info(LOGGER, "DW protocol: bosstypes icon preview={}", iconPreview);
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse bosstypes payload", exception);
            return false;
        }
    }

    static void applyBossTypes(ProtocolState state, DwBossTypesPacket packet) {
        // BossTypes is a registry update. The server may send it in parts, and EvoPlus keeps
        // previous entries with putAll rather than treating every packet as a full snapshot.
        state.bossTypes.putAll(packet.types());
        BossTypeCatalog.update(packet.types());
        state.capturedBossLevels = DwClanBossResolver.resolveLevels(state.clanInfo, state.bossTypes);
        if (state.bossRepository != null) {
            packet.types().forEach((id, type) ->
                    state.bossRepository.updateProtocolMetadata(id, type.name(), type.level()));
        }
    }

    static boolean handleActiveRunes(ProtocolState state, byte[] data) {
        try {
            DwActiveRunesPacket packet = DwActiveRunesDecoder.decode(data);

            if (state.activeRunesStore != null) {
                state.activeRunesStore.replace(packet.runes());
            }

            String preview = isEnabled() ? packet.runes().stream()
                    .limit(ACTIVE_RUNES_PREVIEW_LIMIT)
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: activerunes parsed successfully, entries={}, first={}",
                    packet.runes().size(),
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse activerunes payload", exception);
            return false;
        }
    }

    static boolean handleServerInfo(ProtocolState state, byte[] data) {
        try {
            CurrentServerInfo serverInfo = DwServerInfoDecoder.decode(data);
            applyServerInfo(state, serverInfo);
            info(
                    LOGGER,
                    "DW protocol: serverinfo parsed successfully, family={}, server={}, mirror={}, display={}",
                    serverInfo.family(),
                    serverInfo.serverNumber(),
                    serverInfo.mirror(),
                    serverInfo.displayName()
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse serverinfo payload", exception);
            return false;
        }
    }

    static void applyServerInfo(ProtocolState state, CurrentServerInfo serverInfo) {
        state.serverDisplay.protocolUpdated(serverInfo);
        if (!serverInfo.equals(state.currentServerInfo)) {
            if (state.currentServerInfo.isKnown()) state.raidMine.reset();
            state.currentServerInfo = serverInfo;
            state.worldContextRevision++;
        }
    }

    static boolean handlePetTypes(ProtocolState state, byte[] data) {
        try {
            DwPetTypesPacket packet = DwPetTypesDecoder.decode(data);
            applyPetTypes(state, packet);

            if (packet.types().isEmpty()) {
                info(LOGGER, "DW protocol: pettypes parsed successfully, entries=0");
                return true;
            }

            String preview = isEnabled() ? packet.types().values().stream()
                    .limit(PETTYPE_PREVIEW_LIMIT)
                    .map(type -> type.id() + "=" + type.name())
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: pettypes parsed successfully, entries={}, first={}",
                    packet.types().size(),
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse pettypes payload", exception);
            return false;
        }
    }

    static void applyPetTypes(ProtocolState state, DwPetTypesPacket packet) {
        state.petTypes.putAll(packet.types());
        if (state.activePetsStore != null && !state.activePetsStore.isEmpty()) {
            state.activePetsStore.replace(state.activePetsStore.getAll().stream()
                    .map(pet -> ProtocolPayloadSupport.enrichActivePet(state, pet))
                    .toList());
        }
    }

    static boolean handlePotionTypes(ProtocolState state, byte[] data) {
        try {
            DwPotionTypesPacket packet = DwPotionTypesDecoder.decode(data);

            if (state.potionStore != null) {
                state.potionStore.updateTypes(packet.entries());
            }

            String preview = isEnabled() ? packet.entries().stream()
                    .limit(PETTYPE_PREVIEW_LIMIT)
                    .map(entry -> entry.id() + "={" + entry.modelId() + ", " + entry.name() + "}")
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: potiontypes parsed successfully, entries={}, first={}",
                    packet.entries().size(),
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse potiontypes payload", exception);
            return false;
        }
    }

    static boolean handleSellers(ProtocolState state, byte[] data) {
        try {
            DwSellersPacket packet = DwSellersDecoder.decode(data);

            if (state.sellerCooldownStore != null) {
                state.sellerCooldownStore.replace(packet.entries());
            }

            String preview = isEnabled() ? packet.entries().stream()
                    .limit(6)
                    .map(entry -> entry.id() + "=" + entry.name() + " (" + (entry.remainingMillis() < 0L ? "ready" : ProtocolPayloadSupport.formatRemainingMillis(entry.remainingMillis())) + ")")
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: sellers parsed successfully, entries={}, first={}",
                    packet.entries().size(),
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse sellers payload", exception);
            return false;
        }
    }

    static boolean handleCombo(ProtocolState state, byte[] data) {
        try {
            DwComboPacket packet = DwComboDecoder.decode(data);

            if (state.comboProgressStore != null) {
                state.comboProgressStore.updateCombo(packet.booster(), packet.nextBooster(), packet.blocks(), packet.requiredBlocks());
            }

            info(
                    LOGGER,
                    "DW protocol: combo parsed successfully, booster=x{}, next=x{}, blocks={}/{}, progress={}%",
                    ProtocolPayloadSupport.formatCompactMultiplier(packet.booster()),
                    ProtocolPayloadSupport.formatCompactMultiplier(packet.nextBooster()),
                    packet.blocks(),
                    packet.requiredBlocks(),
                    packet.requiredBlocks() <= 0 ? 0 : Math.round(packet.blocks() * 100.0D / packet.requiredBlocks())
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse combo payload", exception);
            return false;
        }
    }

    static boolean handleComboBlocks(ProtocolState state, byte[] data) {
        try {
            DwComboBlocksPacket packet = DwComboBlocksDecoder.decode(data);

            if (state.comboProgressStore != null) {
                state.comboProgressStore.updateBlocks(packet.blocks(), packet.totalBlocks());
            }

            info(LOGGER, "DW protocol: comboblocks parsed successfully, blocks={}", packet.blocks());
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse comboblocks payload", exception);
            return false;
        }
    }

    static boolean handlePotionTimers(ProtocolState state, byte[] data) {
        try {
            DwPotionTimersPacket packet = DwPotionTimersDecoder.decode(data);

            if (state.potionStore != null) {
                state.potionStore.applyUpdate(packet.entries());
            }

            String preview = isEnabled() ? packet.entries().stream()
                    .limit(8)
                    .map(entry -> entry.id() + "=" + ProtocolPayloadSupport.formatRemainingMillis(entry.remainedMillis()) + " (" + entry.quality() + "%)")
                    .collect(Collectors.joining(", ")) : "";

            long activeCount = packet.entries().stream()
                    .filter(entry -> entry.remainedMillis() > 0L && entry.quality() > 0)
                    .count();

            info(
                    LOGGER,
                    "DW protocol: potiontimers parsed successfully, entries={}, active={}, first={}",
                    packet.entries().size(),
                    activeCount,
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse potiontimers payload", exception);
            return false;
        }
    }

    static boolean handleStatisticInfo(ProtocolState state, byte[] data) {
        try {
            DwStatisticInfoPacket packet = DwStatisticInfoDecoder.decode(data);
            // Location must not wait for (or be discarded by) unrelated pets/miners JSON.
            updateGameLocation(state, packet);
            var statistics = ProtocolPayloadSupport.parseStatistics(packet);
            state.raidMine.statistic(statistics);
            java.util.Optional<List<ActivePetInfo>> activePetsUpdate = ProtocolPayloadSupport.extractActivePets(state, packet);
            List<ActivePetInfo> activePets = activePetsUpdate.orElseGet(List::of);
            java.util.Optional<List<ActiveMinerInfo>> activeMinersUpdate = ProtocolPayloadSupport.extractActiveMiners(state, packet);
            List<ActiveMinerInfo> activeMiners = activeMinersUpdate.orElseGet(List::of);
            String keysPreview = isEnabled() ? packet.values().keySet().stream()
                    .sorted()
                    .collect(Collectors.joining(", ")) : "";
            Integer currentBlocks = packet.values().containsKey("blocks")
                    ? ProtocolPayloadSupport.getInt(packet.values(), "blocks")
                    : null;

            if (state.activePetsStore != null) {
                activePetsUpdate.ifPresent(state.activePetsStore::replace);
            }

            if (state.activeMinersStore != null) {
                activeMinersUpdate.ifPresent(state.activeMinersStore::replace);
            }

            if (state.levelProgressStore != null) {
                state.levelProgressStore.updateCurrent(
                        packet.values().containsKey("level") ? ProtocolPayloadSupport.getInt(packet.values(), "level") : null,
                        currentBlocks,
                        packet.values().containsKey("balance") ? ProtocolPayloadSupport.getDouble(packet.values(), "balance") : null
                );
            }

            if (state.dailyBlocksStore != null) {
                state.dailyBlocksStore.update(currentBlocks, ProtocolPayloadSupport.dailyBlocks(statistics));
            }

            String preview = isEnabled() ? activePets.stream()
                    .limit(ACTIVE_PETS_PREVIEW_LIMIT)
                    .map(pet -> pet.name() + " [" + pet.level() + "] " + ProtocolPayloadSupport.formatEnergy(pet.energy()) + "\u26a1")
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: statisticinfo parsed successfully, keys={}, activePets={}, activeMiners={}, first={}",
                    packet.values().size(),
                    activePets.size(),
                    activeMiners.size(),
                    preview
            );
            info(LOGGER, "DW protocol: statisticinfo keys=[{}]", keysPreview);
            if (state.currentGameLocation != null) {
                info(LOGGER, "DW protocol: statisticinfo location={}", state.currentGameLocation.id());
            }
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse statisticinfo payload", exception);
            return false;
        }
    }

    static void updateGameLocation(ProtocolState state, DwStatisticInfoPacket packet) {
        String value = packet.values().get("gameLocation");
        if (value == null) {
            return;
        }

        DwGameLocation location = ProtocolPayloadSupport.parseGameLocation(value);
        state.raidMine.location(location);
        if (location != null) {
            // Freshness is separate from a transition: highlights use this receipt revision.
            state.gameLocationRevision++;
            if (!location.equals(state.currentGameLocation)) {
                state.currentGameLocation = location;
                state.worldContextRevision++;
            }
        }
    }

    static boolean handleLevelInfo(ProtocolState state, byte[] data) {
        try {
            DwLevelInfoPacket packet = DwLevelInfoDecoder.decode(data);

            if (state.levelProgressStore != null) {
                state.levelProgressStore.updateFromLevelInfo(
                        packet.level(),
                        packet.blocks(),
                        packet.money(),
                        packet.requiredBlocks(),
                        packet.requiredMoney(),
                        packet.maxLevel()
                );
            }

            if (state.dailyBlocksStore != null) {
                state.dailyBlocksStore.update(packet.blocks(), java.util.OptionalInt.empty());
            }

            info(
                    LOGGER,
                    "DW protocol: levelinfo parsed successfully, level={}, blocks={}, money={}, requiredBlocks={}, requiredMoney={}, max={}",
                    packet.level(),
                    packet.blocks(),
                    ProtocolPayloadSupport.formatCompactMoney(packet.money()),
                    packet.requiredBlocks(),
                    ProtocolPayloadSupport.formatCompactMoney(packet.requiredMoney()),
                    packet.maxLevel()
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse levelinfo payload", exception);
            return false;
        }
    }

    static boolean handleFishingSpots(ProtocolState state, byte[] data) {
        try {
            DwFishingSpotsPacket packet = DwFishingSpotsDecoder.decode(data);
            applyFishingSpots(state, packet);

            String preview = isEnabled() ? packet.locations().entrySet().stream()
                    .limit(8)
                    .map(entry -> entry.getKey() + "=" + entry.getValue())
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: fishingpots parsed successfully, entries={}, first={}",
                    packet.locations().size(),
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse fishingpots payload", exception);
            return false;
        }
    }

    static boolean handleSpotNibbles(ProtocolState state, byte[] data) {
        try {
            DwSpotNibblesPacket packet = DwSpotNibblesDecoder.decode(data);
            applySpotNibbles(state, packet);

            String preview = isEnabled() ? state.fishingNibbles.entrySet().stream()
                    .limit(8)
                    .map(entry -> entry.getKey() + "=" + String.format(java.util.Locale.ROOT, "%.3f", entry.getValue()))
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: spotnibbles parsed successfully, entries={}, first={}",
                    packet.nibbles().size(),
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse spotnibbles payload", exception);
            return false;
        }
    }

    static boolean handleHourlyQuestTypes(ProtocolState state, byte[] data) {
        try {
            DwHourlyQuestTypesPacket packet = DwHourlyQuestTypesDecoder.decode(data);
            state.hourlyQuestTypes.putAll(packet.types());
            info(LOGGER, "DW protocol: hourlyquestypes parsed successfully, entries={}", packet.types().size());
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse hourlyquestypes payload", exception);
            return false;
        }
    }

    static void applyFishingSpots(ProtocolState state, DwFishingSpotsPacket packet) {
        state.fishingRevision++;
        packet.locations().forEach((rawId, rawName) -> {
            String id = DiamondWorldProtocolClient.normalizeLocationId(rawId);
            if (id == null) {
                return;
            }
            String name = ProtocolPayloadSupport.normalizeStatisticString(rawName);
            state.fishingLocationIds.add(id);
            state.fishingLocationNames.put(id, name == null ? id : name);
        });
    }

    static void applySpotNibbles(ProtocolState state, DwSpotNibblesPacket packet) {
        state.fishingRevision++;
        packet.nibbles().forEach((rawId, value) -> {
            String id = DiamondWorldProtocolClient.normalizeLocationId(rawId);
            if (id != null) {
                state.fishingNibbles.put(id, value == null ? 0.0D : value);
            }
        });
    }

    static boolean handleHourlyQuestInfo(ProtocolState state, byte[] data) {
        try {
            DwHourlyQuestInfoPacket packet = DwHourlyQuestInfoDecoder.decode(data);
            long receivedAt = System.currentTimeMillis();
            Map<Integer, DwHourlyQuestProgress> progress = new LinkedHashMap<>();
            for (DwHourlyQuestInfoPacket.Entry entry : packet.quests().values()) {
                long remained = Math.max(0L, entry.remainedMillis());
                long expiresAt = remained > Long.MAX_VALUE - receivedAt ? Long.MAX_VALUE : receivedAt + remained;
                progress.put(entry.id(), new DwHourlyQuestProgress(entry.id(), entry.progress(), expiresAt));
            }
            state.hourlyQuestProgress = progress;
            info(LOGGER, "DW protocol: hourlyquestinfo parsed successfully, entries={}", progress.size());
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse hourlyquestinfo payload", exception);
            return false;
        }
    }

    static boolean handleQuestsSetup(ProtocolState state, byte[] data) {
        try {
            state.quests = new LinkedHashMap<>(DwQuestsSetupDecoder.decode(data));
            info(LOGGER, "DW protocol: questssetup parsed successfully, entries={}, fishing={}", state.quests.size(),
                    state.quests.values().stream().filter(quest -> quest.category() == DwQuest.Category.FISHING).count());
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse questssetup payload", exception);
            return false;
        }
    }

    static boolean handleQuestUpdate(ProtocolState state, byte[] data) {
        try {
            DwQuestUpdateDecoder.Update update = DwQuestUpdateDecoder.decode(data);
            state.quests.computeIfPresent(update.id(), (id, quest) -> quest.withProgress(update.progress()));
            info(LOGGER, "DW protocol: questupdate parsed successfully, id={}, known={}", update.id(), state.quests.containsKey(update.id()));
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse questupdate payload", exception);
            return false;
        }
    }

    static boolean handleStaffTypes(ProtocolState state, byte[] data) {
        try {
            DwStaffTypesPacket packet = DwStaffTypesDecoder.decode(data);
            applyStaffTypes(state, packet);

            String preview = isEnabled() ? packet.types().values().stream()
                    .limit(STAFF_PREVIEW_LIMIT)
                    .map(type -> type.id() + "=" + type.name() + " (cmd=" + type.modelId() + ")")
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: stafftypes parsed successfully, entries={}, first={}",
                    packet.types().size(),
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse stafftypes payload", exception);
            return false;
        }
    }

    static void applyStaffTypes(ProtocolState state, DwStaffTypesPacket packet) {
        state.staffTypes.putAll(packet.types());
        if (state.wandCooldownTracker != null) {
            state.wandCooldownTracker.replaceTypes(
                    state.staffTypes.values().stream().collect(Collectors.toMap(DwStaffType::id, DwStaffType::name)),
                    state.staffTypes.values().stream().collect(Collectors.toMap(DwStaffType::id, DwStaffType::modelId))
            );
        }
    }

    static boolean handleStaffTimers(ProtocolState state, byte[] data) {
        try {
            DwStaffTimersPacket packet = DwStaffTimersDecoder.decode(data);
            if (state.wandCooldownTracker != null) {
                state.wandCooldownTracker.replaceProtocol(packet.timers());
            }

            String preview = isEnabled() ? packet.timers().entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .limit(STAFF_PREVIEW_LIMIT)
                    .map(entry -> entry.getKey() + "=" + ProtocolPayloadSupport.formatRemainingMillis(entry.getValue()))
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: stafftimers parsed successfully, entries={}, first={}",
                    packet.timers().size(),
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse stafftimers payload", exception);
            return false;
        }
    }

    static boolean handleAbilityTypes(ProtocolState state, byte[] data) {
        try {
            DwAbilityTypesPacket packet = DwAbilityTypesDecoder.decode(data);
            applyAbilityTypes(state, packet);

            String preview = isEnabled() ? packet.types().values().stream()
                    .limit(ABILITY_PREVIEW_LIMIT)
                    .map(type -> type.id() + "=" + type.name())
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: abilitytypes parsed successfully, entries={}, first={}",
                    packet.types().size(),
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse abilitytypes payload", exception);
            return false;
        }
    }

    static void applyAbilityTypes(ProtocolState state, DwAbilityTypesPacket packet) {
        state.abilityTypes.putAll(packet.types());
        if (state.abilityCooldownStore != null) {
            state.abilityCooldownStore.replaceTypes(
                    state.abilityTypes.values().stream().collect(Collectors.toMap(DwAbilityType::id, DwAbilityType::name))
            );
        }
    }

    static boolean handleAbilityTimers(ProtocolState state, byte[] data) {
        try {
            DwAbilityTimersPacket packet = DwAbilityTimersDecoder.decode(data);
            boolean swapTriggered = ProtocolPayloadSupport.shouldTriggerRuneSetCooldown(packet.timers());
            if (swapTriggered) {
                RuneSetCooldownStore.update(RUNE_SET_COOLDOWN_MILLIS);
            }

            if (isEnabled()) {
                StringBuilder dump = new StringBuilder("\n=== ABILITYTIMERS (swap-cd trigger=")
                        .append(swapTriggered).append(") ===");
                for (Map.Entry<String, Long> entry : packet.timers().entrySet()) {
                    dump.append("\n  ").append(entry.getKey())
                            .append(" current=").append(entry.getValue());
                }
                info(LOGGER, "{}", dump.toString());
            }

            if (state.abilityCooldownStore != null) {
                state.abilityCooldownStore.replaceCooldowns(packet.timers());
            }

            String preview = isEnabled() ? packet.timers().entrySet().stream()
                    .sorted(Map.Entry.comparingByValue())
                    .limit(ABILITY_PREVIEW_LIMIT)
                    .map(entry -> entry.getKey() + "=" + ProtocolPayloadSupport.formatRemainingMillis(entry.getValue()))
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: abilitytimers parsed successfully, entries={}, first={}",
                    packet.timers().size(),
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse abilitytimers payload", exception);
            return false;
        }
    }

    static boolean handleBossDamage(ProtocolState state, byte[] data) {
        try {
            DwBossDamagePacket packet = DwBossDamageDecoder.decode(data);
            if (!applyBossDamage(state, packet, System.currentTimeMillis())) {
                info(LOGGER, "DW protocol: bossdamage ignored for unknown boss id={}", packet.bossId());
                return true;
            }

            DwBossType type = state.bossTypes.get(packet.bossId());

            info(
                    LOGGER,
                    "DW protocol: bossdamage parsed successfully, boss={} [{}], damage={}",
                    type.name(),
                    type.level(),
                    packet.damage()
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse bossdamage payload", exception);
            return false;
        }
    }

    static boolean applyBossDamage(ProtocolState state, DwBossDamagePacket packet, long updatedAt) {
        DwBossType type = state.bossTypes.get(packet.bossId());
        if (type == null) {
            return false;
        }

        if (state.bossDamageStore != null) {
            state.bossDamageStore.update(new BossDamageInfo(
                    packet.bossId(),
                    type.name(),
                    type.level(),
                    packet.damage(),
                    updatedAt
            ));
        }
        return true;
    }

    static boolean handleBossCollect(ProtocolState state, byte[] data) {
        try {
            DwBossCollectPacket packet = DwBossCollectDecoder.decode(data);
            state.bossCollectibles = new LinkedHashMap<>(packet.collectibles());

            if (!isEnabled()) {
                return true;
            }

            long nonEmptyGroups = packet.collectibles().values().stream()
                    .filter(values -> !values.isEmpty())
                    .count();
            long totalEntries = packet.collectibles().values().stream()
                    .mapToLong(Set::size)
                    .sum();
            String preview = packet.collectibles().entrySet().stream()
                    .limit(BOSSCOLLECT_GROUP_PREVIEW_LIMIT)
                    .map(entry -> {
                        String valuesPreview = entry.getValue().stream()
                                .sorted()
                                .limit(BOSSCOLLECT_VALUE_PREVIEW_LIMIT)
                                .collect(Collectors.joining(", "));
                        String suffix = entry.getValue().size() > BOSSCOLLECT_VALUE_PREVIEW_LIMIT ? ", ..." : "";
                        return entry.getKey() + "=" + entry.getValue().size() + (valuesPreview.isBlank() ? "" : " [" + valuesPreview + suffix + "]");
                    })
                    .collect(Collectors.joining(", "));

            info(
                    LOGGER,
                    "DW protocol: bosscollect parsed successfully, groups={}, nonEmptyGroups={}, totalEntries={}, first={}",
                    packet.collectibles().size(),
                    nonEmptyGroups,
                    totalEntries,
                    preview.isBlank() ? "<empty>" : preview
            );

            if (!packet.collectibles().isEmpty()) {
                String emptyGroups = packet.collectibles().entrySet().stream()
                        .filter(entry -> entry.getValue().isEmpty())
                        .map(Map.Entry::getKey)
                        .sorted()
                        .limit(BOSSCOLLECT_GROUP_PREVIEW_LIMIT)
                        .collect(Collectors.joining(", "));
                if (!emptyGroups.isBlank()) {
                    info(LOGGER, "DW protocol: bosscollect empty groups preview={}", emptyGroups);
                }
            }

            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse bosscollect payload", exception);
            return false;
        }
    }

    static boolean handleGourmetCooldown(ProtocolState state, byte[] data) {
        try {
            DwCooldownValuePacket packet = DwCooldownValueDecoder.decode(data);
            long remaining = Math.max(0L, packet.remainingMillis());

            if (state.abilityCooldownStore != null) {
                state.abilityCooldownStore.replaceExternalCooldown("gourmetcd", "Gourmet", remaining);
            }

            info(
                    LOGGER,
                    "DW protocol: gourmetcd parsed successfully, remaining={}, raw={}",
                    remaining > 0L ? ProtocolPayloadSupport.formatRemainingMillis(remaining) : "ready",
                    packet.remainingMillis()
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse gourmetcd payload", exception);
            return false;
        }
    }

    static boolean handleHarpoonCooldown(ProtocolState state, byte[] data) {
        try {
            DwCooldownValuePacket packet = DwCooldownValueDecoder.decode(data);
            long remaining = Math.max(0L, packet.remainingMillis());

            if (state.wandCooldownTracker != null) {
                state.wandCooldownTracker.replaceSpecialCooldown(
                        "harpooncd",
                        new ItemStack(Items.TRIDENT),
                        "Harpoon",
                        remaining
                );
            }

            info(
                    LOGGER,
                    "DW protocol: harpooncd parsed successfully, remaining={}, raw={}",
                    remaining > 0L ? ProtocolPayloadSupport.formatRemainingMillis(remaining) : "ready",
                    packet.remainingMillis()
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse harpooncd payload", exception);
            return false;
        }
    }

    static boolean handlePotionCooldowns(ProtocolState state, byte[] data) {
        try {
            DwPotionCooldownsPacket packet = DwPotionCooldownsDecoder.decode(data);

            if (state.potionStore != null) {
                state.potionStore.applyCooldownUpdate(packet.cooldowns());
            }

            String preview = isEnabled() ? packet.cooldowns().entrySet().stream()
                    .limit(POTION_PREVIEW_LIMIT)
                    .map(entry -> entry.getKey() + "=" + ProtocolPayloadSupport.formatRemainingMillis(entry.getValue()))
                    .collect(Collectors.joining(", ")) : "";
            info(
                    LOGGER,
                    "DW protocol: potioncd parsed successfully, entries={}, first={}",
                    packet.cooldowns().size(),
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse potioncd payload", exception);
            return false;
        }
    }

    static boolean handleNamedCooldown(ProtocolState state, String typeId, String displayName, byte[] data) {
        try {
            DwCooldownValuePacket packet = DwCooldownValueDecoder.decode(data);
            long remaining = Math.max(0L, packet.remainingMillis());
            applyNamedCooldown(state, typeId, remaining, System.currentTimeMillis());
            info(
                    LOGGER,
                    "DW protocol: {} parsed successfully, displayName={}, remaining={}, raw={}",
                    typeId,
                    displayName,
                    remaining > 0L ? ProtocolPayloadSupport.formatRemainingMillis(remaining) : "ready",
                    packet.remainingMillis()
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse {} payload", typeId, exception);
            return false;
        }
    }

    static boolean handleToken(ProtocolState state, byte[] data) {
        try {
            DwTokenPacket packet = DwTokenDecoder.decode(data);
            state.gameToken = packet.value();
            info(
                    LOGGER,
                    "DW protocol: token parsed successfully, present={}, length={}",
                    packet.value() != null,
                    packet.value() != null ? packet.value().length() : 0
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse token payload", exception);
            return false;
        }
    }

    static boolean handleGameEvent(ProtocolState state, byte[] data) {
        try {
            DwGameEventPacket packet = DwGameEventDecoder.decode(data);
            state.currentGameEvent = packet.event();
            info(
                    LOGGER,
                    "DW protocol: gameevent parsed successfully, event={}, display={}",
                    packet.event().name(),
                    packet.event().displayName()
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse gameevent payload", exception);
            return false;
        }
    }

    static boolean handleClanInfo(ProtocolState state, byte[] data) {
        try {
            DwClanInfoPacket packet = DwClanInfoDecoder.decode(data);
            state.clanInfo = state.clanInfo.applyPartial(packet.values());
            state.capturedBossLevels = DwClanBossResolver.resolveLevels(state.clanInfo, state.bossTypes);

            String preview = isEnabled() ? packet.values().entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .limit(12)
                    .map(entry -> entry.getKey() + "=" + entry.getValue())
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: claninfo parsed successfully, entries={}, first={}",
                    packet.values().size(),
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse claninfo payload", exception);
            return false;
        }
    }

    static boolean handleClanSiegePosition(ProtocolState state, byte[] data) {
        try {
            state.clanSiegePosition = DwClanSiegePositionDecoder.decode(data);
            info(
                    LOGGER,
                    "DW protocol: siegepos parsed successfully, x={}, y={}, available={}",
                    state.clanSiegePosition.x(),
                    state.clanSiegePosition.y(),
                    state.clanSiegePosition.isAvailable()
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse siegepos payload", exception);
            return false;
        }
    }

    static void applyNamedCooldown(ProtocolState state, String typeId, long remainingMillis, long now) {
        long remaining = Math.max(0L, remainingMillis);
        state.externalCooldownEndsAt.put(typeId, now + remaining);
        state.externalCooldownRevisions.merge(typeId, 1L, Long::sum);
    }

    static boolean handleBoosters(ProtocolState state, byte[] data) {
        try {
            DwBoostersPacket packet = DwBoostersDecoder.decode(data);

            if (state.boosterStore != null) {
                state.boosterStore.replaceAll(packet.boosters());
            }

            long totalEntries = packet.boosters().values().stream()
                    .mapToLong(List::size)
                    .sum();
            String preview = isEnabled() ? packet.boosters().entrySet().stream()
                    .flatMap(entry -> entry.getValue().stream()
                            .map(value -> entry.getKey() + "=x" + ProtocolPayloadSupport.formatCompactMultiplier(value.multiplier()) + " " + ProtocolPayloadSupport.formatRemainingMillis(value.remainingMillis())))
                    .limit(BOOSTER_PREVIEW_LIMIT)
                    .collect(Collectors.joining(", ")) : "";

            info(
                    LOGGER,
                    "DW protocol: boosters parsed successfully, groups={}, entries={}, first={}",
                    packet.boosters().size(),
                    totalEntries,
                    preview
            );
            return true;
        } catch (Exception exception) {
            warn(LOGGER, "DW protocol: failed to parse boosters payload", exception);
            return false;
        }
    }

    static void applyBossTimers(ProtocolState state, DwBossTimersPacket packet) {
        if (state.bossRepository == null) {
            return;
        }

        long now = System.currentTimeMillis();
        Map<String, BossInfo> updates = new LinkedHashMap<>();

        for (Map.Entry<String, Long> entry : packet.timers().entrySet()) {
            long rawDuration = entry.getValue();
            if (!state.bossRepository.acceptsProtocolDuration(rawDuration)) {
                continue;
            }
            String bossId = entry.getKey();
            DwBossType type = state.bossTypes.get(bossId);

            String bossName = bossId;
            int level = 0;
            if (type != null) {
                bossName = type.name();
                level = type.level();
            }

            BossTypeCatalog.observe(bossId, bossName, level);
            long duration = BossTimerMath.adjustDurationMillis(
                    rawDuration, state.currentGameEvent == DwGameEvent.MYTHICAL_EVENT, type != null && type.raid());
            updates.put(bossId, new BossInfo(bossId, bossName, now + duration, level));
        }

        state.bossRepository.mergeProtocol(updates);
    }

}
