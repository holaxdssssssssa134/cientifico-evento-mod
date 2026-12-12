package net.cientifico;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.cientifico.Dialogo.Subtitulo;

/**
 * Catalogo de dialogos del cientifico. Para agregar uno nuevo basta con
 * otra llamada a registrar(...) con su audio y sus subtitulos.
 *
 * Los tiempos de cada subtitulo son segundos desde que empieza la voz.
 * Si algun subtitulo te queda adelantado o atrasado, solo cambia sus numeros aqui.
 */
public final class Dialogos {
    private static final Map<String, Dialogo> MAPA = new LinkedHashMap<>();

    private Dialogos() {}

    public static Dialogo get(String nombre) {
        return MAPA.get(nombre);
    }

    public static List<String> nombres() {
        return new ArrayList<>(MAPA.keySet());
    }

    private static void registrar(Dialogo d) {
        MAPA.put(d.nombre(), d);
    }

    private static Subtitulo s(float inicio, float fin, String texto) {
        return new Subtitulo(inicio, fin, texto);
    }

    public static void registrarTodos() {
        if (!MAPA.isEmpty()) return;

        // ---------------------------------------------------------------
        //  /evento cientifico bienvenida      (audio: 51.5 s, habla de 0 a 50.9 s)
        // ---------------------------------------------------------------
        registrar(new Dialogo("bienvenida", ModSonidos.VOZ_BIENVENIDA, 51.5f, 6.5f, List.of(
            s(0.00f, 0.95f, "Hola amigos,"),
            s(0.95f, 2.05f, "tanto tiempo,"),
            s(2.20f, 3.15f, "¿me recuerdan?"),
            s(3.75f, 4.95f, "Yo sí a ustedes,"),
            s(5.15f, 6.55f, "pongámonos al día,"),
            s(6.70f, 7.70f, "para empezar,"),
            s(7.80f, 9.05f, "Mario González,"),
            s(9.20f, 10.80f, "tú arruinaste el ciclo,"),
            s(10.95f, 13.65f, "todos los dos que siempre iban a la ciudad"),
            s(13.80f, 16.70f, "terminaban muriendo gracias a mi infección,"),
            s(16.85f, 22.85f, "resulta que tú tuviste compasión y no mataste a tus amigos "
                            + "pese a todo el poder que tenías,"),
            s(23.00f, 26.15f, "y como consecuencia conseguiste lo siguiente,"),
            s(26.30f, 27.70f, "sufrimiento eterno,"),
            s(27.80f, 31.95f, "en el anterior ciclo te juntaste con clones del pasado tuyos,"),
            s(32.10f, 32.65f, "ahora,"),
            s(32.75f, 34.65f, "lograron escapar de la ciudad,"),
            s(34.85f, 36.05f, "nuevas skins,"),
            s(36.20f, 37.25f, "cambios de humor,"),
            s(37.45f, 38.45f, "personalidad,"),
            s(38.60f, 39.35f, "gustos,"),
            s(39.50f, 41.70f, "pero siguen siendo los mismos,"),
            s(41.85f, 45.05f, "y ahora van a hacer lo que yo diga en este lugar,"),
            s(45.15f, 50.85f, "están encerrados en mi experimento hasta descubrir "
                            + "cómo hicieron para salir del bucle.")
        )));
    }
}
