# Evento Científico (Fabric 1.20.1)

Mod cinemático para el server de zombies. Con un comando, **a todos los jugadores** les pasa esto:

1. El cielo se vuelve verde oscuro y empieza a girar una **espiral** (como el "Cielo Rojo" de Revil, pero verde).
2. Latidos, truenos y **rayos verdes**; se abre una **grieta** en el centro de la pantalla.
3. Por la grieta asoma el **Científico mutado** (bata rota, piel verde, lentes rotos, ojos brillantes y una **jeringa clavada en la cabeza**) con borde brillante, glitches y rayos alrededor.
4. Suena su voz y debajo salen los **subtítulos** sincronizados.
5. Al terminar, la grieta se cierra y el cielo vuelve a la normalidad.

## Comandos (requieren OP, nivel 2)

| Comando | Qué hace |
|---|---|
| `/evento cientifico bienvenida` | Lanza el evento con el audio de bienvenida |
| `/evento cientifico detener` | Corta el evento en curso |

El autocompletado sugiere los diálogos disponibles, así que cuando agregues más aparecerán solos.

## Compilar

Necesitas **Java 17** y conexión a internet (la primera vez baja Minecraft y Fabric).

```bash
./gradlew build          # Windows: gradlew.bat build
```

El mod queda en `build/libs/cientifico-evento-1.0.0.jar` (no uses el `-sources.jar`).

Para probarlo sin instalar nada: `./gradlew runClient`, entra a un mundo con trampas activadas y escribe el comando.

## Instalar

- Pon el `.jar` en `mods/` del **servidor** y de **cada jugador** (la animación se dibuja en el cliente, el servidor solo manda la orden).
- Requiere **Fabric Loader 0.14.21+** y **Fabric API** para 1.20.1.
- Un jugador sin el mod no verá nada, pero tampoco se rompe.

## Agregar más diálogos

1. Convierte el audio a OGG **mono** y ponlo en
   `src/main/resources/assets/cientifico/sounds/dialogo/<nombre>.ogg`
   ```bash
   ffmpeg -i audio.mp3 -ac 1 -ar 44100 -c:a libvorbis -q:a 5 nombre.ogg
   ```
2. En `assets/cientifico/sounds.json` copia el bloque de `dialogo.bienvenida` con el nombre nuevo.
3. En `ModSonidos.java` agrega `public static final SoundEvent VOZ_NOMBRE = crear("dialogo.nombre");`
4. En `Dialogos.java` agrega otro `registrar(new Dialogo("nombre", ModSonidos.VOZ_NOMBRE, <duración del audio>, 6.5f, List.of(...subtítulos...)))`.
   Cada subtítulo es `s(inicio, fin, "texto")` en **segundos desde que empieza la voz**.
5. Compila. Ya funciona `/evento cientifico nombre`.

### Ajustar la sincronización de los subtítulos

Los tiempos de `bienvenida` los saqué de las pausas reales del audio (calzan una a una con tus frases), pero si alguno te queda adelantado o atrasado, cambia sus dos números en `Dialogos.java`.

## Cambiar la skin del científico

La imagen es `src/main/resources/assets/cientifico/textures/gui/cientifico.png` (formato skin 64×64 clásico, brazos de 4 px). Puedes **reemplazarla por cualquier skin tuya** y el mod la usa igual (cara, capa de lentes/pelo, torso y brazos).
La jeringa es otra imagen aparte (`jeringa.png`).

Para regenerar las que vienen por defecto: `python3 tools/generar_texturas.py` (necesita `pillow`).

## Ajustes rápidos (en `EventoRender.java`)

- Tamaño del científico: `float u = h * 0.085f * escala;`
- Grosor de los brazos de la espiral: `kw` / `w0` en `vortice(...)`
- Colores: los `0f..1f` de cada `Pincel.vtx(...)` (verde = segundo valor)
- Tiempos de la intro y del cierre: `Dialogo.java` (`intro`, `inicioCierre`, `total`) y las rampas al inicio de `render(...)`
- Sonidos: la lista `programar(...)` en `EventoCliente.java`
