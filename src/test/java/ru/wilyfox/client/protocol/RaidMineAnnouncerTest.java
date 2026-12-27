package ru.wilyfox.client.protocol;

import io.netty.buffer.Unpooled;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import ru.wilyfox.client.hud.config.AutoMessagesConfig;

import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RaidMineAnnouncerTest {
    private static final CurrentServerInfo SERVER = CurrentServerInfo.fromProtocol("PRISONEVO7", 2);

    @BeforeAll static void bootstrap() { ru.wilyfox.MinecraftTestBootstrap.initialize(); }

    private static void update(ProtocolState state, String location, String stats) {
        var b = Unpooled.buffer();
        try {
            DwProtocolCodec.writeVarInt(b, 2);
            DwProtocolCodec.writeString(b, "gameLocation");
            DwProtocolCodec.writeString(b, "\"" + location + "\"");
            DwProtocolCodec.writeString(b, "statistic");
            DwProtocolCodec.writeString(b, stats);
            var bytes = new byte[b.readableBytes()];
            b.readBytes(bytes);
            assertTrue(ProtocolPayloadHandlers.handleStatisticInfo(state, bytes));
        } finally { b.release(); }
    }

    @Test void itemAndFirstFloatMustMatch() {
        var data = new CustomModelData(List.of(101218f, 100857f), List.of(), List.of(), List.of());
        var wrong = new ItemStack(Items.DIAMOND);
        wrong.set(DataComponents.CUSTOM_MODEL_DATA, data);
        assertEquals(-1, RaidMineAnnouncer.model(wrong));
        var correct = new ItemStack(Items.LEATHER_HORSE_ARMOR);
        assertEquals(-1, RaidMineAnnouncer.model(correct));
        correct.set(DataComponents.CUSTOM_MODEL_DATA, data);
        assertEquals(101218, RaidMineAnnouncer.model(correct));
    }

    @Test void exactMessagesAndOnlyOnePerMine() {
        for (int model : new int[]{100857,100880,100889,101218}) {
            var state = new ProtocolState();
            ProtocolPayloadHandlers.applyServerInfo(state, SERVER);
            update(state, "shaft_125", "{\"CLAN\":0}");
            var raid = state.raidMine;
            var notice = raid.detect(state.currentServerInfo, model);
            assertEquals("@&8[&e#2&8] &3Обнаружена рейдовая шахта "
                    + (model == 101218 ? "&8[&aСтраж&8] " : "") + "&8[&e/mine 125&8]", notice.text());
            assertNull(raid.detect(SERVER, 101218));
            assertTrue(raid.beforeSend(notice, true));
            update(state, "shaft_125", "{}");
            assertNull(raid.detect(SERVER, 100857));
            update(state, "shaft_130", "{}");
            assertNotNull(raid.detect(SERVER, 100857));
        }
    }

    @Test void requiresPrisonClanNumberedMineAndKnownMarker() {
        assertFalse(new AutoMessagesConfig().raidMineClanMessage);
        var state = new ProtocolState();
        var raid = state.raidMine;
        update(state, "shaft_125", "{}");
        assertNull(raid.detect(SERVER, 101218));
        update(state, "shaft_125", "{\"CLAN\":-1}");
        assertNull(raid.detect(SERVER, 101218));
        for (String id : List.of("shaft_clan", "shaft_elite", "shaft_0", "shaft_-1", "spawn", "mine")) {
            update(state, id, "{\"CLAN\":15}");
            assertNull(raid.detect(SERVER, 101218));
        }
        update(state, "shaft_300", "{}");
        assertNull(raid.detect(CurrentServerInfo.unknown(), 101218));
        assertNull(raid.detect(CurrentServerInfo.fromProtocol("HUB", 2), 101218));
        assertNull(raid.detect(SERVER, 101219));
        assertNotNull(raid.detect(SERVER, 101218));
    }

    @Test void cancelsInvalidatedNoticesAndResetsOnMirrorChange() {
        var state = new ProtocolState();
        ProtocolPayloadHandlers.applyServerInfo(state, SERVER);
        var raid = state.raidMine;
        update(state, "shaft_125", "[" + "0,".repeat(21) + "17]");
        var first = raid.detect(SERVER, 100857);
        update(state, "shaft_130", "{}");
        assertFalse(raid.beforeSend(first, true));
        var second = raid.detect(SERVER, 100857);
        update(state, "shaft_130", "{\"CLAN\":-1}");
        assertFalse(raid.beforeSend(second, true));
        update(state, "shaft_130", "{\"CLAN\":42}");
        assertFalse(raid.beforeSend(raid.detect(SERVER, 100857), false));
        var third = raid.detect(SERVER, 101218);
        assertTrue(raid.beforeSend(third, true));
        var mirror = CurrentServerInfo.fromProtocol("PRISONEVO7", 0);
        ProtocolPayloadHandlers.applyServerInfo(state, mirror);
        assertFalse(raid.beforeSend(third, true));
        assertNull(raid.detect(mirror, 100857));
        update(state, "shaft_130", "{\"CLAN\":42}");
        assertTrue(raid.detect(mirror, 101218).text().contains("#0"));
        state.resetRuntimeState();
        assertNull(raid.detect(mirror, 100857));
    }
}
