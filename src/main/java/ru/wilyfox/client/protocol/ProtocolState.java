package ru.wilyfox.client.protocol;

import ru.wilyfox.boss.BossRepository;
import ru.wilyfox.client.ability.AbilityCooldownStore;
import ru.wilyfox.client.boss.BossDamageStore;
import ru.wilyfox.client.booster.BoosterStore;
import ru.wilyfox.client.combo.ComboProgressStore;
import ru.wilyfox.client.level.LevelProgressStore;
import ru.wilyfox.client.miner.ActiveMinersStore;
import ru.wilyfox.client.pet.ActivePetsStore;
import ru.wilyfox.client.potion.PotionStore;
import ru.wilyfox.client.rune.ActiveRunesStore;
import ru.wilyfox.client.seller.SellerCooldownStore;
import ru.wilyfox.client.statistic.DailyBlocksStore;
import ru.wilyfox.client.wand.WandCooldownTracker;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

final class ProtocolState {
    static final int PAYLOAD_SAMPLE_LIMIT_PER_SUBCHANNEL = 3;

    String gameToken; // Memory only; never included in diagnostics or persisted.
    boolean initialized;
    boolean loggedFirstMinerPayload;
    boolean receivedEvoPlusPayload;
    long lastHandshakeAt;
    long lastPayloadAt;
    long worldContextRevision;
    long gameLocationRevision;
    final RaidMineAnnouncer raidMine = new RaidMineAnnouncer();
    boolean worldRefreshPending;
    DwGameLocation locationBeforeWorldRefresh;

    Map<String, DwBossType> bossTypes = new LinkedHashMap<>();
    Map<String, DwPetType> petTypes = new LinkedHashMap<>();
    Map<String, DwAbilityType> abilityTypes = new LinkedHashMap<>();
    Map<Integer, DwStaffType> staffTypes = new LinkedHashMap<>();
    Map<String, Integer> payloadSampleCounts = new LinkedHashMap<>();
    ProtocolDiagnostics diagnostics = new ProtocolDiagnostics();

    BossRepository bossRepository;
    ActiveRunesStore activeRunesStore;
    ActivePetsStore activePetsStore;
    ActiveMinersStore activeMinersStore;
    AbilityCooldownStore abilityCooldownStore;
    BossDamageStore bossDamageStore;
    LevelProgressStore levelProgressStore;
    DailyBlocksStore dailyBlocksStore;
    PotionStore potionStore;
    SellerCooldownStore sellerCooldownStore;
    ComboProgressStore comboProgressStore;
    BoosterStore boosterStore;
    WandCooldownTracker wandCooldownTracker;

    CurrentServerInfo currentServerInfo = CurrentServerInfo.unknown();
    ServerDisplayState serverDisplay = new ServerDisplayState();
    DwGameEvent currentGameEvent = DwGameEvent.NONE;
    DwClanState clanInfo = DwClanState.empty();
    Set<Integer> capturedBossLevels = Set.of();
    DwClanSiegePosition clanSiegePosition = DwClanSiegePosition.UNAVAILABLE;
    DwDungeonPosition dungeonPosition;
    Map<String, Set<String>> bossCollectibles = new LinkedHashMap<>();
    Map<String, Long> externalCooldownEndsAt = new LinkedHashMap<>();
    Map<String, Long> externalCooldownRevisions = new LinkedHashMap<>();
    DwGameLocation currentGameLocation;
    Set<String> fishingLocationIds = new LinkedHashSet<>();
    Map<String, String> fishingLocationNames = new LinkedHashMap<>();
    long fishingRevision;
    Map<String, Double> fishingNibbles = new LinkedHashMap<>();
    Map<Integer, DwHourlyQuestType> hourlyQuestTypes = new LinkedHashMap<>();
    Map<Integer, DwHourlyQuestProgress> hourlyQuestProgress = new LinkedHashMap<>();
    Map<String, DwQuest> quests = new LinkedHashMap<>();

    DwWorldData worldData = new DwWorldData();

    void resetRuntimeState() {
        worldData = new DwWorldData();
        raidMine.reset();
        gameToken = null;
        worldContextRevision++;
        gameLocationRevision++;
        receivedEvoPlusPayload = false;
        worldRefreshPending = false;
        locationBeforeWorldRefresh = null;
        lastHandshakeAt = 0L;
        lastPayloadAt = 0L;
        loggedFirstMinerPayload = false;

        bossTypes = new LinkedHashMap<>();
        petTypes = new LinkedHashMap<>();
        abilityTypes = new LinkedHashMap<>();
        staffTypes = new LinkedHashMap<>();
        payloadSampleCounts = new LinkedHashMap<>();
        diagnostics = new ProtocolDiagnostics();

        currentServerInfo = CurrentServerInfo.unknown();
        serverDisplay = new ServerDisplayState();
        currentGameEvent = DwGameEvent.NONE;
        clanInfo = DwClanState.empty();
        capturedBossLevels = Set.of();
        clanSiegePosition = DwClanSiegePosition.UNAVAILABLE;
        dungeonPosition = null;
        bossCollectibles = new LinkedHashMap<>();
        externalCooldownEndsAt = new LinkedHashMap<>();
        externalCooldownRevisions = new LinkedHashMap<>();
        currentGameLocation = null;
        fishingLocationIds = new LinkedHashSet<>();
        fishingLocationNames = new LinkedHashMap<>();
        fishingNibbles = new LinkedHashMap<>();
        fishingRevision++;
        hourlyQuestTypes = new LinkedHashMap<>();
        hourlyQuestProgress = new LinkedHashMap<>();
        quests = new LinkedHashMap<>();
    }

}
