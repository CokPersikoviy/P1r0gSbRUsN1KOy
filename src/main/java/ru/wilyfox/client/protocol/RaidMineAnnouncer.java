package ru.wilyfox.client.protocol;

import com.google.gson.JsonElement;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ru.wilyfox.client.chat.ChatDispatchQueue;
import ru.wilyfox.client.hud.config.ConfigManager;

/** Client-thread raid detection. Only entity metadata updates inspect an item, never a world scan. */
final class RaidMineAnnouncer {
    private static final int GUARD = 101218;
    private static final int CLAN_INDEX = 21;
    private int lastMine;
    private int mine;
    private double clan = -1;
    private long revision;
    private Notice pending;

    record Notice(String text, int mine, long revision) {}

    void reset() {
        invalidateLocation();
        lastMine = 0;
        clan = -1;
    }

    void invalidateLocation() {
        location(null);
    }

    void location(DwGameLocation location) {
        int level = location == null ? -1 : location.shaftLevel();
        if (mine != level) {
            mine = level;
            revision++;
            pending = null;
        }
    }

    void statistic(JsonElement stats) {
        JsonElement value = null;
        if (stats.isJsonObject()) {
            value = stats.getAsJsonObject().get("CLAN");
            if (value == null) value = stats.getAsJsonObject().get("clan");
        } else if (stats.isJsonArray() && stats.getAsJsonArray().size() > CLAN_INDEX) {
            value = stats.getAsJsonArray().get(CLAN_INDEX);
        }
        if (value == null) return; // Partial updates can omit clan membership.
        double next = -1;
        if (value.isJsonPrimitive()) {
            try {
                double id = value.getAsDouble();
                if (Double.isFinite(id) && id >= 0) next = id;
            } catch (NumberFormatException ignored) {
                // Invalid membership must not authorize a clan message.
            }
        }
        if (clan != next) {
            clan = next;
            revision++;
            pending = null;
        }
    }

    static int model(ItemStack stack) {
        if (!stack.is(Items.LEATHER_HORSE_ARMOR)) return -1;
        var data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return data == null || data.floats().isEmpty() ? -1 : data.floats().getFirst().intValue();
    }

    Notice detect(CurrentServerInfo server, int model) {
        if (mine <= 0 || mine == lastMine || pending != null || clan < 0
                || !"PRISONEVO".equals(server.family()) || !server.hasMirror()) return null;
        String suffix = switch (model) {
            case 100857, 100880, 100889 -> "";
            case GUARD -> "&8[&aСтраж&8] ";
            default -> null;
        };
        if (suffix == null) return null;
        String text = "@&8[&e#" + server.mirror() + "&8] &3Обнаружена рейдовая шахта "
                + suffix + "&8[&e/mine " + mine + "&8]";
        return pending = new Notice(text, mine, revision);
    }

    // Invoked again when the chat queue retries a server cooldown.
    boolean beforeSend(Notice notice, boolean enabled) {
        if (notice.revision() != revision) return false;
        if (pending == notice) pending = null;
        if (!enabled) return false;
        lastMine = notice.mine();
        return true;
    }

    void entityUpdated(CurrentServerInfo server, int entityId) {
        if (mine <= 0 || mine == lastMine || pending != null || clan < 0
                || !ConfigManager.get().autoMessages.raidMineClanMessage) return;
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || !(client.level.getEntity(entityId) instanceof Display.ItemDisplay display)
                || !ProtocolTransport.isDiamondWorldConnection(client)) return;
        Notice notice = detect(server, model(display.getItemStack()));
        if (notice != null) {
            ChatDispatchQueue.enqueueChat(notice.text(), 1_000L, () -> beforeSend(notice,
                    ConfigManager.get().autoMessages.raidMineClanMessage
                            && ProtocolTransport.isDiamondWorldConnection(client)));
        }
    }
}
