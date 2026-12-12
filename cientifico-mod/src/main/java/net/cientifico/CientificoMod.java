package net.cientifico;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.util.Identifier;

/**
 * Parte comun (servidor + cliente): registra sonidos y el comando
 * /evento cientifico <dialogo>
 */
public class CientificoMod implements ModInitializer {
    public static final String MOD_ID = "cientifico";

    /** Canal de red servidor -> cliente. */
    public static final Identifier PAQUETE_EVENTO = id("evento");

    public static Identifier id(String ruta) {
        return new Identifier(MOD_ID, ruta);
    }

    @Override
    public void onInitialize() {
        ModSonidos.registrar();
        Dialogos.registrarTodos();
        CommandRegistrationCallback.EVENT.register(ComandoEvento::registrar);
    }
}
