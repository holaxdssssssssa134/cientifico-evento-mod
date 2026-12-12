package net.cientifico;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/**
 * Sonidos propios del mod. Para agregar un dialogo nuevo:
 *  1) pon el .ogg (mono) en assets/cientifico/sounds/dialogo/<nombre>.ogg
 *  2) agregalo en assets/cientifico/sounds.json
 *  3) registra aqui el SoundEvent
 *  4) crea el Dialogo en Dialogos.java
 */
public final class ModSonidos {
    public static final SoundEvent VOZ_BIENVENIDA = crear("dialogo.bienvenida");

    private ModSonidos() {}

    private static SoundEvent crear(String nombre) {
        Identifier id = CientificoMod.id(nombre);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    /** Solo fuerza la carga de la clase (los campos estaticos hacen el registro). */
    public static void registrar() {}
}
