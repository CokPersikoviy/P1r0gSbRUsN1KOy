package ru.wilyfox.client.protocol;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.minecraft.world.phys.Vec3;
import ru.wilyfox.client.hud.config.ConfigManager;
import ru.wilyfox.client.popup.*;

import static ru.wilyfox.client.protocol.DwProtocolCodec.*;

public final class DwWorldData {
    public enum Decoration { COMMON, STURDY, LARGE_STURDY }
    public record Reward(String id, String dungeon, int items, long expiresAt) {}

    private Map<Integer, Decoration> models;
    private Map<String, List<Vec3>> positions = Map.of();
    private final Map<String, Reward> rewards = new HashMap<>();
    private final Map<String, Integer> warned = new HashMap<>();
    private List<Reward> ordered = List.of();

    public List<Reward> rewards() { return ordered; }

    public Decoration decoration(int id) {
        if (models != null) return models.get(id);
        return (id >= 10271 && id <= 10282) || (id >= 10311 && id <= 10327) ? Decoration.COMMON : null;
    }

    public List<Vec3> spots(String location) {
        return location == null ? List.of() : positions.getOrDefault(location.toLowerCase(Locale.ROOT), List.of());
    }

    boolean receive(String type, byte[] body) {
        ByteBuf b = Unpooled.wrappedBuffer(body);
        try {
            switch (type) {
                case "dungeon_rewards_expiring" -> {
                    var reward = new Reward(readString(b, 256), readString(b, 1024), readVarInt(b), readLong(b));
                    if (reward.id().isBlank() || reward.items() < 0) return false;
                    var old = rewards.get(reward.id());
                    if (reward.items() == 0 || reward.expiresAt() <= System.currentTimeMillis()) {
                        rewards.remove(reward.id());
                        warned.remove(reward.id());
                    } else {
                        if (old == null && rewards.size() >= 256) return false;
                        if (old == null || reward.expiresAt() != old.expiresAt()) warned.remove(reward.id());
                        rewards.put(reward.id(), reward);
                    }
                    sortRewards();
                }
                case "dungeon_decorations" -> {
                    int size = readCollectionSize(b);
                    if (size > 4096) return false;
                    var next = new HashMap<Integer, Decoration>();
                    var types = Decoration.values();
                    for (int i = 0; i < size; i++) {
                        int id = readVarInt(b), ordinal = readVarInt(b);
                        if (ordinal < 0 || ordinal >= types.length) return false;
                        next.put(id, types[ordinal]);
                    }
                    models = next;
                }
                case "fishing_spot_positions" -> {
                    int size = readCollectionSize(b);
                    if (size > 1024) return false;
                    var next = new HashMap<String, List<Vec3>>();
                    for (int i = 0; i < size; i++) {
                        String id = readString(b, 256).toLowerCase(Locale.ROOT);
                        double x = readDouble(b), y = readDouble(b), z = readDouble(b);
                        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) return false;
                        next.computeIfAbsent(id, key -> new ArrayList<>()).add(new Vec3(x, y, z));
                    }
                    next.replaceAll((id, points) -> List.copyOf(points));
                    positions = next;
                }
                default -> { return false; }
            }
            return true;
        } catch (IllegalArgumentException | IndexOutOfBoundsException invalid) {
            return false;
        } finally {
            b.release();
        }
    }

    private void sortRewards() {
        ordered = rewards.values().stream().sorted(Comparator.comparingLong(Reward::expiresAt)
                .thenComparing(Reward::id)).toList();
    }

    int reminder(Reward reward, long now) {
        long left = reward.expiresAt() - now;
        if (left <= 0 || left > 600_000) return 0;
        int minutes = left <= 60_000 ? 1 : left <= 300_000 ? 5 : 10;
        if (warned.getOrDefault(reward.id(), 11) <= minutes) return 0;
        warned.put(reward.id(), minutes);
        return minutes;
    }

    public void tick(long now) {
        if (ordered.isEmpty()) return;
        for (var reward : ordered) {
            if (reward.expiresAt() <= now) {
                rewards.remove(reward.id());
                warned.remove(reward.id());
            } else if (ConfigManager.get().render.dungeonRewardAlerts && reminder(reward, now) > 0) {
                long seconds = (reward.expiresAt() - now + 999) / 1000;
                PopUpManager.getInstance().publish(PopUpRequest.of("dungeon.rewards", "Dungeon rewards",
                        reward.dungeon() + " ×" + reward.items() + " · " + seconds / 60 + "m " + seconds % 60 + "s left",
                        PopUpSeverity.WARNING));
            }
        }
        if (ordered.size() != rewards.size()) sortRewards();
    }
}
