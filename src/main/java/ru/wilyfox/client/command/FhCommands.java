package ru.wilyfox.client.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import ru.wilyfox.client.profiler.ProfilerDebugCommand;
import ru.wilyfox.client.protocol.ProtocolDebugCommand;
import ru.wilyfox.client.protocol.AuctionDebug;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

/**
 * Registers FrogHelper's client-side pseudo-commands with Brigadier so they get proper tab
 * autocomplete (subcommands + argument suggestions). Execution still flows through the chat-input
 * intercept in {@code ChatScreenMixin} (which fires first and cancels), so the executors here are a
 * correct fallback that normally never runs.
 */
public final class FhCommands {
    private FhCommands() {
    }

    public static void register() {
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> AuctionDebug.stop());
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(AuctionDebug::tick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(literal("fhauctiondebug")
                    .then(literal("probe").executes(ctx -> {
                        ctx.getSource().sendFeedback(net.minecraft.network.chat.Component.literal(AuctionDebug.startProbe()));
                        return 1;
                    })).executes(ctx -> {
                ctx.getSource().sendFeedback(net.minecraft.network.chat.Component.literal(AuctionDebug.toggle()));
                return 1;
            }));
            dispatcher.register(literal("fhcombo").executes(ctx -> {
                long total = ru.wilyfox.client.protocol.DiamondWorldProtocolClient.currentComboTotal();
                ctx.getSource().sendFeedback(net.minecraft.network.chat.Component.literal(total < 0
                        ? "The server has not reported the combo total yet."
                        : "Blocks mined this combo: " + total));
                return 1;
            }));
            var debts = literal("clandebts").executes(ctx -> {
                ru.wilyfox.client.clan.ClanDebts.handle("/clandebts", false);
                return 1;
            });
            for (String action : new String[]{"add", "repay"}) {
                debts.then(literal(action).then(argument("nick", StringArgumentType.word())
                        .then(argument("amount", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    ru.wilyfox.client.clan.ClanDebts.handle("/clandebts " + action + " "
                                            + StringArgumentType.getString(ctx, "nick") + " "
                                            + StringArgumentType.getString(ctx, "amount"), false);
                                    return 1;
                                }))));
            }
            debts.then(literal("history").then(argument("nick", StringArgumentType.word()).executes(ctx -> {
                ru.wilyfox.client.clan.ClanDebts.handle("/clandebts history " + StringArgumentType.getString(ctx, "nick"), false);
                return 1;
            })));
            dispatcher.register(debts);
            // /fhprof <status|start|stop|reset|report [prefix]|dump [prefix]>
            dispatcher.register(literal("fhprof")
                    .executes(ctx -> run("/fhprof"))
                    .then(literal("status").executes(ctx -> run("/fhprof status")))
                    .then(literal("start").executes(ctx -> run("/fhprof start")))
                    .then(literal("stop").executes(ctx -> run("/fhprof stop")))
                    .then(literal("reset").executes(ctx -> run("/fhprof reset")))
                    .then(literal("report").executes(ctx -> run("/fhprof report"))
                            .then(argument("prefix", StringArgumentType.greedyString())
                                    .executes(ctx -> run("/fhprof report " + StringArgumentType.getString(ctx, "prefix")))))
                    .then(literal("dump").executes(ctx -> run("/fhprof dump"))
                            .then(argument("prefix", StringArgumentType.greedyString())
                                    .executes(ctx -> run("/fhprof dump " + StringArgumentType.getString(ctx, "prefix"))))));

            // /fhproto <stats|anomalies|reset>
            dispatcher.register(literal("fhproto")
                    .executes(ctx -> run("/fhproto"))
                    .then(literal("stats").executes(ctx -> run("/fhproto stats")))
                    .then(literal("anomalies").executes(ctx -> run("/fhproto anomalies")))
                    .then(literal("reset").executes(ctx -> run("/fhproto reset"))));

        });
    }

    /** Fallback executor - the ChatScreenMixin intercept normally handles these first. Each handler
     *  only acts on its own prefix. */
    private static int run(String command) {
        if (ProtocolDebugCommand.handleOutgoingCommand(command, false)
                || ProfilerDebugCommand.handleOutgoingCommand(command, false)) {
            return 1;
        }
        return 1;
    }
}
