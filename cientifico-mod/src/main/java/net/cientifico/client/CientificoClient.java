package net.cientifico.client;

import net.cientifico.CientificoMod;
import net.cientifico.Dialogo;
import net.cientifico.Dialogos;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class CientificoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(CientificoMod.PAQUETE_EVENTO,
            (client, handler, buf, responseSender) -> {
                byte accion = buf.readByte();
                String nombre = accion == 0 ? buf.readString() : "";
                client.execute(() -> {
                    if (accion == 0) {
                        Dialogo d = Dialogos.get(nombre);
                        if (d != null) EventoCliente.iniciar(d);
                    } else {
                        EventoCliente.detener();
                    }
                });
            });

        ClientTickEvents.END_CLIENT_TICK.register(EventoCliente::tick);
        HudRenderCallback.EVENT.register(EventoRender::render);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> EventoCliente.detener());
    }
}
