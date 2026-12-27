package ru.wilyfox.client.hud.config;

import org.junit.jupiter.api.Test;
import ru.wilyfox.client.booster.BoosterStore;
import ru.wilyfox.client.booster.BoosterStore.Kind;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BoostersConfigTest {
    @Test void existingConfigsShowAllTypesAndFiltersSurviveReload() {
        var gson = HudConfigCodec.createGson();
        var config = gson.fromJson("{\"compact\":false}", BoostersConfig.class);
        for (Kind kind : Kind.values()) assertTrue(config.shows(kind));
        config.setShown(Kind.CRAFT, false);
        config.setShown(Kind.NIBBLE, false);
        var saved = gson.fromJson(gson.toJson(config), BoostersConfig.class);
        assertFalse(saved.compact);
        for (Kind kind : Kind.values())
            assertEquals(kind != Kind.CRAFT && kind != Kind.NIBBLE, saved.shows(kind));
    }

    @Test void hiddenTimersStayAvailableToOtherConsumers() {
        var config = new BoostersConfig();
        var store = new BoosterStore();
        var timers = List.of(new BoosterStore.ProtocolEntry(1.5, 60000));
        store.replace(Kind.TREASURE, timers);
        config.setShown(Kind.TREASURE, false);
        assertFalse(store.hasAnyActive(config::shows));
        assertTrue(store.hasAnyActive());
        store.replace(Kind.SHARD, timers);
        assertTrue(store.hasAnyActive(config::shows));
        for (Kind kind : Kind.values()) config.setShown(kind, false);
        assertFalse(config.showsAny());
        assertFalse(store.hasAnyActive(config::shows));
        config.setShown(Kind.TREASURE, true);
        assertTrue(config.showsAny());
        assertTrue(store.hasAnyActive(config::shows));
        assertTrue(store.getSnapshot(Kind.TREASURE).hasAny());
    }
}
