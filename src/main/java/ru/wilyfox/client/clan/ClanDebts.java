package ru.wilyfox.client.clan;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import ru.wilyfox.client.chat.ChatTimestampFormatter;
import ru.wilyfox.client.moduser.BackendSocialClient;
import ru.wilyfox.client.protocol.DiamondWorldProtocolClient;
import ru.wilyfox.utils.Formatting;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

public final class ClanDebts {
    private static final Gson JSON = new Gson();
    private static final Pattern EDIT = Pattern.compile("(?i)^/clandebts\\s+(add|repay)\\s+([a-z0-9_]{1,16})\\s+(\\S+)$");
    record Edit(String kind, String nick, long amount) {
        static Edit parse(String line) {
            var m = EDIT.matcher(line);
            if (!m.matches()) return null;
            long amount = DebtMoney.parse(m.group(3));
            return amount == 0 ? null : new Edit(m.group(1).toLowerCase(java.util.Locale.ROOT), m.group(2), amount);
        }
    }
    private static final Pattern CUSTOM = Pattern.compile("(?i)^/clan\\s+withdraw\\s+money\\s+\\S+\\s+.+$");
    private record Context(String scope, String clan, String player) {}
    private record Request(String scope, String clan, String kind, String nick, long amount, String nonce) {}
    record Loan(String nick, long amount, DebtMessage.Kind waiting, long deadline) {
        // Only a matching server reply advances the operation. Completion consumes it.
        Loan advance(DebtMessage event, String moderator, long now) {
            if (waiting == null || now >= deadline) return this;
            if (waiting == DebtMessage.Kind.WITHDRAW && event.confirms(waiting, moderator, amount))
                return new Loan(nick, amount, DebtMessage.Kind.PAY, now + 12_000_000_000L);
            if (waiting == DebtMessage.Kind.PAY && event.confirms(waiting, nick, amount)) return null;
            return this;
        }
    }
    private static final ArrayDeque<Request> writes = new ArrayDeque<>();
    private static Context active;
    private static Loan loan;
    private static boolean opening;
    private static String historyNick;
    private static long refreshAt, retryAt;
    private static int retries;
    private static CompletableFuture<Map<String, Long>> pending;
    private static Request sending;
    private static Map<String, Long> balances = Map.of();

    private ClanDebts() {}

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(ClanDebts::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset(client));
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            String text = Formatting.stripMinecraftFormatting(message.getString());
            if (!text.contains("хранилищ") && !text.contains("отправлены игроку")) return;
            DebtMessage event = DebtMessage.parse(ChatTimestampFormatter.stripTimestampPrefix(text));
            if (event != null) receive(Minecraft.getInstance(), event);
        });
    }

    private static Context context(Minecraft mc) {
        var server = DiamondWorldProtocolClient.getCurrentServerInfo();
        String clan = DiamondWorldProtocolClient.getCurrentClanName();
        if (mc.player == null || mc.getConnection() == null || !server.isKnown() || clan.isBlank()) return null;
        return new Context(server.family() + server.serverNumber() + ":" + server.mirror(), clan,
                mc.player.getGameProfile().name());
    }

    private static void reset(Minecraft mc) {
        if (loan != null || !writes.isEmpty()) tell("Смена подключения. Проверьте незавершённые операции и долги.");
        if (mc.gui.screen() instanceof ClanDebtScreen || mc.gui.screen() instanceof DebtHistoryScreen) mc.gui.setScreen(null);
        active = null;
        pending = null;
        loan = null;
        opening = false;
        historyNick = null;
        balances = Map.of();
        writes.clear();
        retries = 0;
        retryAt = 0;
    }

    private static boolean ready(Minecraft mc) {
        Context now = context(mc);
        if (active != null && !active.equals(now)) reset(mc);
        active = now;
        return now != null;
    }

    public static boolean handle(String input, boolean history) {
        String line = input.strip();
        boolean list = line.equalsIgnoreCase("/clandebts") || line.equalsIgnoreCase("/clan debts");
        boolean edit = line.matches("(?i)^/clandebts\\s+.*");
        if (!list && !edit && !CUSTOM.matcher(line).matches()) return false;
        Minecraft mc = Minecraft.getInstance();
        if (history) mc.gui.hud.getChat().addRecentChat(line);
        if (!ready(mc)) {
            tell("Нет данных о сервере или клане.");
        } else if (list || line.matches("(?i)^/clandebts\\s+history\\s+[a-z0-9_]{1,16}$")) {
            opening = true;
            historyNick = list ? null : line.split("\\s+")[2];
        } else if (loan != null || !writes.isEmpty()) {
            tell("Предыдущая операция ещё не завершена.");
        } else if (edit) {
            Edit change = Edit.parse(line);
            if (change == null) tell("Используйте /clandebts <add|repay> <ник> <сумма>, например 1.25T");
            else enqueue(change.kind, change.nick, change.amount);
        } else {
            String[] args = line.split("\\s+");
            long sum = args.length == 5 ? DebtMoney.parse(args[3]) : 0;
            if (sum == 0 || !args[4].matches("[a-zA-Z0-9_]{1,16}") || args[4].equalsIgnoreCase(active.player)) {
                tell("Используйте /clan withdraw money <сумма> <ник другого игрока>, например 1.25T Alex");
            } else {
                loan = new Loan(args[4], sum, null, System.nanoTime() + 10_000_000_000L);
            }
        }
        return true;
    }

    private static void receive(Minecraft mc, DebtMessage event) {
        if (!ready(mc)) return;
        if (event.kind() == DebtMessage.Kind.DEPOSIT) {
            enqueue("deposit", event.nick(), event.amount());
            return;
        }
        if (loan == null) return;
        Loan previous = loan;
        loan = previous.advance(event, active.player, System.nanoTime());
        if (loan == previous) return;
        if (loan == null) enqueue("loan", previous.nick, previous.amount);
        else mc.getConnection().sendCommand("pay " + loan.nick + " " + loan.amount);
    }

    static CompletableFuture<java.util.List<DebtHistoryScreen.Entry>> history(String nick, long before) {
        if (active == null) return CompletableFuture.failedFuture(new IllegalStateException("No clan"));
        var body = Map.of("scope", active.scope, "clan", active.clan, "kind", "history", "nick", nick, "before", before);
        return BackendSocialClient.requestDebts(active.scope, JSON.toJson(body))
                .thenApply(json -> java.util.List.copyOf(JSON.fromJson(json,
                        new TypeToken<java.util.List<DebtHistoryScreen.Entry>>() {})));
    }

    private static void enqueue(String kind, String nick, long amount) {
        writes.add(new Request(active.scope, active.clan, kind, nick, amount, UUID.randomUUID().toString()));
    }

    private static void tick(Minecraft mc) {
        if (active == null || !ready(mc)) return;
        long now = System.nanoTime();
        if (loan != null && now >= loan.deadline) {
            tell(loan.waiting == DebtMessage.Kind.PAY ? "Снятие подтверждено, перевод нет. Проверьте /pay вручную."
                    : "Нет подтверждения снятия. Перевод не отправлен. Проверьте казну.");
            loan = null;
        }
        if (pending != null) {
            if (!pending.isDone()) return;
            boolean failed = pending.isCompletedExceptionally();
            boolean denied = failed && pending.handle((value, error) ->
                    error instanceof SecurityException || error.getCause() instanceof SecurityException).join();
            if (!failed) balances = pending.join();
            pending = null;
            refreshAt = now + 5_000_000_000L;
            if (!sending.kind.equals("list")) {
                if (failed && !denied && retries++ < 2) {
                    retryAt = now + 2_000_000_000L;
                    return;
                }
                writes.remove();
                retries = 0;
                if (denied) tell("Нет прав на ручное изменение долгов этого клана.");
                else if (failed) tell("Запись не подтверждена. Сверьте операцию для "
                        + sending.nick + " на " + DebtMoney.format(sending.amount) + " в /clandebts.");
                else if (sending.kind.equals("loan")) tell("Записан долг " + sending.nick + " на " + DebtMoney.format(sending.amount) + ".");
                else if (sending.kind.equals("add") || sending.kind.equals("repay")) {
                    tell("Остаток долга " + sending.nick + " — " + DebtMoney.format(balanceOf(sending.nick)) + ".");
                }
            } else {
                if (failed) {
                    tell("Список долгов недоступен. Проверьте подключение к FH.");
                    if (mc.gui.screen() instanceof ClanDebtScreen) mc.gui.setScreen(null);
                    if (loan != null && loan.waiting == null) loan = null;
                } else {
                    if (opening) {
                        var list = new ClanDebtScreen(active.clan, () -> balances);
                        if (historyNick == null) mc.gui.setScreen(list);
                        else mc.gui.setScreen(new DebtHistoryScreen(list, historyNick, balanceOf(historyNick), ClanDebts::history));
                    }
                    if (loan != null && loan.waiting == null) {
                        loan = new Loan(loan.nick, loan.amount, DebtMessage.Kind.WITHDRAW, now + 12_000_000_000L);
                        mc.getConnection().sendCommand("clan withdraw money " + loan.amount);
                    }
                }
                opening = false;
                historyNick = null;
            }
        }
        if (retryAt != 0 && now < retryAt) return;
        if (!writes.isEmpty()) sending = writes.getFirst();
        else if (opening || loan != null && loan.waiting == null || mc.gui.screen() instanceof ClanDebtScreen && now >= refreshAt)
            sending = new Request(active.scope, active.clan, "list", "", 0, "");
        else return;
        pending = BackendSocialClient.requestDebts(active.scope, JSON.toJson(sending))
                .thenApply(body -> Map.copyOf(JSON.fromJson(body, new TypeToken<Map<String, Long>>() {})));
    }

    private static long balanceOf(String nick) {
        return balances.entrySet().stream().filter(e -> e.getKey().equalsIgnoreCase(nick))
                .mapToLong(Map.Entry::getValue).findFirst().orElse(0);
    }

    private static void tell(String message) {
        Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(Component.literal("[FH] " + message));
    }
}
