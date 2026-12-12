package net.cientifico;

import java.util.List;
import net.minecraft.sound.SoundEvent;

/**
 * Un evento del cientifico.
 *
 * @param nombre       lo que se escribe en el comando (/evento cientifico <nombre>)
 * @param voz          sonido de la voz
 * @param duracionVoz  duracion del audio en segundos
 * @param intro        segundos de animacion (cielo + grieta) antes de que empiece la voz
 * @param subtitulos   lineas con tiempos RELATIVOS al inicio de la voz
 */
public record Dialogo(String nombre, SoundEvent voz, float duracionVoz, float intro,
                      List<Subtitulo> subtitulos) {

    /** Un subtitulo: aparece en [inicio, fin] segundos desde que empieza la voz. */
    public record Subtitulo(float inicio, float fin, String texto) {}

    /** Segundo (desde que se lanza el evento) en que empieza la voz. */
    public float inicioVoz() { return intro; }

    public float finVoz() { return intro + duracionVoz; }

    /** Cuando empieza a cerrarse la grieta. */
    public float inicioCierre() { return finVoz() + 0.6f; }

    /** Duracion total: cierre de la grieta (3.2 s) + desvanecer el cielo (2.6 s). */
    public float total() { return inicioCierre() + 3.2f + 2.6f; }
}
