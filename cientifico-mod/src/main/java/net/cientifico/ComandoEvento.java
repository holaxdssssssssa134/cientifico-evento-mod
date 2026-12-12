package net.cientifico;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.CommandSource;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/**
 * /evento cientifico <dialogo>   -> lanza el evento a TODOS los jugadores conectados
 * /evento cientifico detener     -> corta el evento en curso
 * Requiere permiso de operador (nivel 2).
 */
public final class ComandoEvento {
    private ComandoEvento() {}

    public static void registrar(CommandDispatcher<ServerCommandSource> dispatcher,
                                 CommandRegistryAccess registryAccess,
                                 CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal("evento")
            .requires(src -> src.hasPermissionLevel(2))
            .then(CommandManager.literal("cientifico")
                .then(CommandManager.literal("detener")
                    .executes(ctx -> detener(ctx.getSource())))
                .then(CommandManager.argument("dialogo", StringArgumentType.word())
                    .suggests((ctx, builder) -> CommandSource.suggestMatching(Dialogos.nombres(), builder))
                    .executes(ctx -> lanzar(ctx.getSource(),
                        StringArgumentType.getString(ctx, "dialogo"))))));
    }

    private static int lanzar(ServerCommandSource src, String nombre) {
        Dialogo d = Dialogos.get(nombre);
        if (d == null) {
            src.sendError(Text.literal("No existe el dialogo '" + nombre + "'. Disponibles: "
                + String.join(", ", Dialogos.nombres())));
            return 0;
        }
        int enviados = 0;
        for (ServerPlayerEntity jugador : src.getServer().getPlayerManager().getPlayerList()) {
            if (!ServerPlayNetworking.canSend(jugador, CientificoMod.PAQUETE_EVENTO)) continue;
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeByte(0);            // 0 = iniciar
            buf.writeString(nombre);
            ServerPlayNetworking.send(jugador, CientificoMod.PAQUETE_EVENTO, buf);
            enviados++;
        }
        final int n = enviados;
        src.sendFeedback(() -> Text.literal("Evento del cientifico '" + nombre
            + "' lanzado a " + n + " jugador(es)."), true);
        return n;
    }

    private static int detener(ServerCommandSource src) {
        int enviados = 0;
        for (ServerPlayerEntity jugador : src.getServer().getPlayerManager().getPlayerList()) {
            if (!ServerPlayNetworking.canSend(jugador, CientificoMod.PAQUETE_EVENTO)) continue;
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeByte(1);            // 1 = detener
            ServerPlayNetworking.send(jugador, CientificoMod.PAQUETE_EVENTO, buf);
            enviados++;
        }
        src.sendFeedback(() -> Text.literal("Evento del cientifico detenido."), true);
        return enviados;
    }
}
