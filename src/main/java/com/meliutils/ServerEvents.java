package com.meliutils;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.Collection;
import java.util.UUID;

public class ServerEvents {

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        d.register(Commands.literal("meliutils")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("ragelock")
                        .then(Commands.literal("on")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(c -> setLock(c, true))))
                        .then(Commands.literal("off")
                                .then(Commands.argument("targets", EntityArgument.players())
                                        .executes(c -> setLock(c, false))))
                        .then(Commands.literal("list").executes(this::listLocks)))
                .then(Commands.literal("scan")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(this::scan)))
                .then(Commands.literal("keywords").executes(this::keywords))
                .then(Commands.literal("mods")
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(this::mods)))
                .then(Commands.literal("window")
                        .then(Commands.literal("on").executes(c -> setWatch(c, true)))
                        .then(Commands.literal("off").executes(c -> setWatch(c, false)))));
    }

    private static boolean coreOff(CommandContext<CommandSourceStack> c) {
        if (CoreApi.ok()) return false;
        c.getSource().sendFailure(Component.literal("MeliUtils esta desactivado: falta MeliCore en el servidor."));
        return true;
    }

    // ---------- ragelock ----------
    private int setLock(CommandContext<CommandSourceStack> c, boolean value) throws CommandSyntaxException {
        if (coreOff(c)) return 0;
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "targets");
        LockData data = LockData.get(c.getSource().getServer());
        for (ServerPlayer p : players) {
            data.set(p.getUUID(), value);
            Net.CH.send(PacketDistributor.PLAYER.with(() -> p), new LockPacket(value));
        }
        c.getSource().sendSuccess(() -> Component.literal(
                "Ragelock " + (value ? "ACTIVADO" : "DESACTIVADO") + " para " + players.size() + " jugador(es)"), true);
        return players.size();
    }

    private int listLocks(CommandContext<CommandSourceStack> c) {
        if (coreOff(c)) return 0;
        MinecraftServer server = c.getSource().getServer();
        LockData data = LockData.get(server);
        StringBuilder sb = new StringBuilder();
        for (UUID id : data.all()) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (sb.length() > 0) sb.append(", ");
            sb.append(p != null ? p.getGameProfile().getName() : id + " (offline)");
        }
        String out = sb.length() == 0 ? "Nadie tiene ragelock" : "Con ragelock: " + sb;
        c.getSource().sendSuccess(() -> Component.literal(out), false);
        return data.all().size();
    }

    // ---------- scan / keywords / mods ----------
    private int scan(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        if (coreOff(c)) return 0;
        if (!MeliConfig.ANTICHEAT_ENABLED.get()) {
            c.getSource().sendFailure(Component.literal(
                    "El anticheat esta desactivado en config/meliutils-common.toml (anticheat.enabled)."));
            return 0;
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "targets");
        UUID who = c.getSource().getEntity() instanceof ServerPlayer sp ? sp.getUUID() : AntiCheat.CONSOLE;
        for (ServerPlayer p : players) AntiCheat.request(p, who);
        c.getSource().sendSuccess(() -> Component.literal(
                "Revisando " + players.size() + " jugador(es)... el resultado sale aqui en unos segundos."), false);
        return players.size();
    }

    private int keywords(CommandContext<CommandSourceStack> c) {
        if (coreOff(c)) return 0;
        c.getSource().sendSuccess(() -> Component.literal("Palabras bloqueadas: " + MeliConfig.KEYWORDS.get()), false);
        return 1;
    }

    private int mods(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        if (coreOff(c)) return 0;
        return ModsCheck.request(c.getSource(), EntityArgument.getPlayer(c, "target"));
    }

    // ---------- window on/off (cada admin para si mismo) ----------
    private int setWatch(CommandContext<CommandSourceStack> c, boolean value) throws CommandSyntaxException {
        if (coreOff(c)) return 0;
        ServerPlayer admin = c.getSource().getPlayerOrException();
        LockData.get(c.getSource().getServer()).setWatcher(admin.getUUID(), value);
        c.getSource().sendSuccess(() -> Component.literal(
                "Avisos de cambio de ventana " + (value ? "ACTIVADOS" : "DESACTIVADOS") + " para ti"), false);
        return 1;
    }

    // ---------- texto "Estas en otra ventana" ----------
    public static void sendHud(ServerPlayer p) {
        Net.CH.send(PacketDistributor.PLAYER.with(() -> p), new HudConfigPacket(MeliConfig.WINDOW_TEXT_POSITION.get()));
    }

    public static void broadcastHud(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) sendHud(p);
    }

    // ---------- eventos ----------
    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        sendHud(p); // el texto de ventana funciona siempre
        if (!CoreApi.ok()) return;
        if (LockData.get(p.server).isLocked(p.getUUID())) {
            Net.CH.send(PacketDistributor.PLAYER.with(() -> p), new LockPacket(true));
        }
        AntiCheat.request(p);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            AntiCheat.tick(e.getServer());
            ModsCheck.tick(e.getServer());
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        AntiCheat.forget(p.getUUID());
        ModsCheck.forget(p.getUUID());
        WindowWatch.forget(p.getUUID());
        if (CoreApi.ok() && LockData.get(p.server).isLocked(p.getUUID())) {
            Component msg = Component.literal("[MeliUtils] " + p.getGameProfile().getName()
                    + " se desconecto estando con ragelock.");
            for (ServerPlayer op : p.server.getPlayerList().getPlayers()) {
                if (op.hasPermissions(2)) op.sendSystemMessage(msg);
            }
        }
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent e) {
        if (!CoreApi.ok()) {
            LogUtils.getLogger().error("[MeliUtils] DESACTIVADO: falta MeliCore en el servidor.");
        }
    }
}
