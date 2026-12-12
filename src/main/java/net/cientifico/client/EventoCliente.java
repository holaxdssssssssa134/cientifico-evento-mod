package net.cientifico.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.cientifico.Dialogo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

/**
 * Estado del evento en el cliente: reloj, rayos y efectos de sonido programados.
 * Todo se calcula con una semilla fija por dialogo, asi todos los jugadores ven
 * y oyen los mismos rayos al mismo tiempo.
 */
public final class EventoCliente {
    private EventoCliente() {}

    /** Un rayo: inicia en 'inicio' segundos, x relativa (0..1) en pantalla. */
    public static final class Rayo {
        public final float inicio;
        public final long semilla;
        public final float x;

        Rayo(float inicio, long semilla, float x) {
            this.inicio = inicio;
            this.semilla = semilla;
            this.x = x;
        }
    }

    /** Un efecto de sonido que se dispara en el segundo 't'. */
    private static final class Cue {
        final float t;
        final SoundEvent sonido;
        final float volumen;
        final float tono;
        boolean hecho;

        Cue(float t, SoundEvent sonido, float volumen, float tono) {
            this.t = t;
            this.sonido = sonido;
            this.volumen = volumen;
            this.tono = tono;
        }
    }

    public static final class Activo {
        public final Dialogo dialogo;
        public final float yaw0;
        public final List<Rayo> rayos = new ArrayList<>();
        private final List<Cue> cues = new ArrayList<>();
        private final long inicioNs = System.nanoTime();
        private boolean vozIniciada;
        private SoundInstance voz;

        Activo(Dialogo dialogo, float yaw0) {
            this.dialogo = dialogo;
            this.yaw0 = yaw0;
        }

        /** Segundos desde que se lanzo el evento. */
        public float tiempo() {
            return (System.nanoTime() - inicioNs) / 1_000_000_000f;
        }
    }

    private static Activo actual;

    public static Activo actual() {
        return actual;
    }

    public static void iniciar(Dialogo d) {
        detener();
        MinecraftClient mc = MinecraftClient.getInstance();
        float yaw = mc.player != null ? mc.player.getYaw() : 0f;
        actual = new Activo(d, yaw);
        programar(actual);
    }

    public static void detener() {
        if (actual == null) return;
        if (actual.voz != null) {
            MinecraftClient.getInstance().getSoundManager().stop(actual.voz);
        }
        actual = null;
    }

    public static void tick(MinecraftClient mc) {
        Activo e = actual;
        if (e == null) return;
        if (mc.world == null || mc.player == null) {
            detener();
            return;
        }
        float t = e.tiempo();

        // La voz empieza cuando termina la intro (cielo + grieta abriendose)
        if (!e.vozIniciada && t >= e.dialogo.inicioVoz()) {
            e.vozIniciada = true;
            e.voz = PositionedSoundInstance.master(e.dialogo.voz(), 1.0f, 1.0f);
            mc.getSoundManager().play(e.voz);
        }

        for (Cue c : e.cues) {
            if (!c.hecho && t >= c.t) {
                c.hecho = true;
                mc.getSoundManager().play(PositionedSoundInstance.master(c.sonido, c.tono, c.volumen));
            }
        }

        if (t >= e.dialogo.total()) {
            actual = null;
        }
    }

    // ------------------------------------------------------------------
    //  Guion de rayos y efectos de sonido
    // ------------------------------------------------------------------
    private static void programar(Activo e) {
        Dialogo d = e.dialogo;
        Random r = new Random(0xC1E7L + d.nombre().hashCode());
        float V = d.inicioVoz();
        float End = d.finVoz();
        float C = d.inicioCierre();

        // Latidos graves mientras el cielo cambia (cada vez mas rapidos)
        float t = 0.2f;
        float iv = 1.3f;
        while (t < V + 0.5f) {
            cue(e, t, SoundEvents.ENTITY_WARDEN_HEARTBEAT, 1.0f, 0.7f);
            t += iv;
            iv = Math.max(0.75f, iv - 0.06f);
        }

        // Apertura de la grieta
        cue(e, 2.0f, SoundEvents.BLOCK_GLASS_BREAK, 0.9f, 0.45f);
        cue(e, 2.6f, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 0.55f, 0.55f);
        cue(e, 3.9f, SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, 0.7f, 0.6f);
        cue(e, 4.4f, SoundEvents.ENTITY_WARDEN_ROAR, 0.6f, 0.85f);
        cue(e, V - 0.4f, SoundEvents.ENTITY_GENERIC_EXPLODE, 0.5f, 0.5f);

        // Gruñidos de zombie de fondo mientras habla
        for (float z = V + 3f; z < End - 2f; z += 4f + r.nextFloat() * 5f) {
            SoundEvent s = r.nextBoolean() ? SoundEvents.ENTITY_ZOMBIE_VILLAGER_AMBIENT
                                           : SoundEvents.ENTITY_ZOMBIE_AMBIENT;
            cue(e, z, s, 0.45f, 0.5f + r.nextFloat() * 0.3f);
        }
        cue(e, End + 0.2f, SoundEvents.ENTITY_WITHER_AMBIENT, 0.5f, 0.5f);

        // Cierre
        cue(e, C, SoundEvents.BLOCK_GLASS_BREAK, 0.9f, 0.5f);
        cue(e, C + 0.2f, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 0.55f);
        cue(e, C + 2.8f, SoundEvents.BLOCK_BEACON_DEACTIVATE, 0.8f, 0.5f);

        // Rayos (cada uno con su trueno)
        float rt = 0.6f;
        while (rt < C + 1.5f) {
            e.rayos.add(new Rayo(rt, r.nextLong(), 0.08f + r.nextFloat() * 0.84f));
            cue(e, rt, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.7f + r.nextFloat() * 0.3f,
                0.6f + r.nextFloat() * 0.35f);
            cue(e, rt + 0.05f, SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, 0.4f, 0.8f + r.nextFloat() * 0.3f);
            rt += (rt > V) ? 2.2f + r.nextFloat() * 2.8f : 1.0f + r.nextFloat() * 1.6f;
        }
    }

    private static void cue(Activo e, float t, SoundEvent s, float vol, float tono) {
        e.cues.add(new Cue(t, s, vol, tono));
    }
}
