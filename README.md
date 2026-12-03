# SourceGames

Eventos automáticos y minijuegos para servidores Paper 1.21.11. Todo se configura desde menús con `/games admin`.

## Requisitos

- Java 21
- Paper 1.21.11
- Opcionales: Vault (dinero en recompensas), PlaceholderAPI

## Instalación

1. Descargá `SourceGames-<versión>.jar` desde la pestaña **Releases** de este repositorio.
2. Ponelo en la carpeta `plugins/` del servidor y reiniciá.
3. Se crean `plugins/SourceGames/` con todos los archivos de configuración.

## Primer uso (sin comandos)

1. **Mundo:** usá un mundo para minijuegos. Si usás Multiverse, configurá la autocarga al arrancar. Si el mundo se descarga o se renombra, la arena deja de funcionar.
2. **Panel:** escribí `/games admin` (necesitás `sourcegames.admin`; los OP lo tienen).
3. **Arena:** **Arenas → + Nueva arena** → elegí el minijuego. Se crea con nombre automático.
4. **Configurar la arena** (parado en cada lugar, y tocar el botón):
   - **Spawns** (clic izquierdo): donde aparecen los jugadores. Mínimo uno.
   - **Límite 1** y **Límite 2**: dos esquinas del área de juego, en el mismo mundo. Después **Aplicar límites**. La altura más baja de los límites es el suelo.
   - **Meta / aterrizaje**: obligatoria en Parkour y Dropper.
   - **Lobby**: opcional, donde esperan los inscritos.
   - **Checkpoints**: opcional, solo Parkour.
   - Cuando el detalle diga **"✔ Lista para jugar"**, ya está.
5. **Minijuegos:** **Minijuegos** → activá los que quieras.
6. **Jugar:** **Eventos → Iniciar evento ahora**, o **Iniciar esta arena** desde el detalle. Los jugadores escriben `/games` (o `/games join`) para inscribirse.
7. **Automático:** **Eventos → Eventos automáticos** (ACTIVADOS). El servidor programa eventos solo, en las arenas listas.

**Probar solo:** en `games/<juego>.yml` poné `min-players: 1`. Dejalo en 2 para jugar de verdad.

**El plugin no construye mapas.** Armás el suelo, las plataformas y los obstáculos con bloques. El plugin solo marca límites, spawns, lobby, meta y checkpoints. Fuera de una partida, los admins pueden construir libremente; los jugadores no pueden romper ni poner bloques dentro de una arena.

## Modalidades

Cada una se configura en `games/<id>.yml`. Campos comunes: `enabled`, `name` (MiniMessage), `min-players`, `max-players`, `max-duration-seconds` (al agotarse, gana quien tenga más puntos si hay sistema de puntos; si no, se cancela), `rewards-enabled`.

| Modalidad | Qué armás | Cómo se gana | Claves propias |
|---|---|---|---|
| **Sumo** | Plataforma con 2+ spawns. Bajar del suelo elimina. | Último en la plataforma. | `knockback-multiplier` (1.6) |
| **Knockback FFA** | Mapa amplio con varios spawns (6+). | Primero en `kills-to-win` bajas. | `kills-to-win` (10), `stick-knockback` (2) |
| **Boxing** | 2 spawns frente a frente, plataforma chica. | Más golpes (`hits-to-win`, 100). Al acabar el tiempo, más golpes. | `hits-to-win`, `max-players: 2` |
| **Parkour Race** | Recorrido de bloques. Meta obligatoria. Checkpoints opcionales. | Primero en llegar a la meta. Caer vuelve al último checkpoint. | — |
| **Dropper** | Torre vertical. Spawn arriba, meta abajo. | Primero que aterriza en la meta. Caer al vacío vuelve arriba. | — |
| **TNT Run** | Suelo de bloques en el nivel más bajo de los límites. | Último en pie. El suelo bajo los pies se borra. | `break-delay-ticks` (10) |
| **Spleef** | Suelo hecho del material `block-material` (nieve por defecto). | Último en pie. Solo se rompe ese material. | `block-material` |
| **Block Party** | Suelo de bloques sólidos. El plugin lo pinta. | Último en pie. Cada ronda borra lo que no es del color objetivo. | `colors`, `round-seconds` (10), `rounds-min-seconds-floor` (3) |

## Recompensas (`rewards.yml`)

- `participation`: premio por jugar.
- `positions.1`, `positions.2`, `positions.3`: premio por puesto. Puede incluir `money` (requiere Vault), `points` (GamePoints), `items` y `commands`.
- En los comandos, `{player}` se reemplaza por el nombre del jugador.
- `random-bonus`: premio aleatorio con cierta probabilidad.

## Configuración general (`config.yml`)

| Clave | Función |
|---|---|
| `events.enabled` | Eventos automáticos encendidos o apagados (también desde el panel). |
| `events.interval-min-minutes` / `interval-max-minutes` | Tiempo entre eventos automáticos, al azar. |
| `events.signup-seconds` | Tiempo de inscripción. |
| `events.countdown-seconds` | Cuenta regresiva antes de empezar. |
| `events.max-players` | Capacidad máxima por evento (además del límite de cada arena). |
| `events.allowed-worlds` | Lista de mundos donde se permiten eventos automáticos. Vacía = todos. |
| `rewards.multiplier` | Multiplica todas las recompensas. |
| `stats.database-file` | Archivo SQLite de estadísticas. |
| `stats.async` | Guardar estadísticas en segundo plano (recomendado). |
| `session-recovery` | Al volver a entrar, restaura el inventario y posición de una partida interrumpida. |
| `bossbar` | Muestra la barra de progreso del evento.
| `language` | Idioma de los textos: `es` o `en`. |
| `debug` | Registra en consola los cambios de fase. |

Si cambiás un archivo a mano, usá **Panel → Recargar**, o reiniciá el servidor.

## Lobby global

Un único lugar de espera para todo el servidor, sin crear modalidades.

- **Poner:** `/games admin` → **Lobby global** (clic izquierdo) parado en el lugar.
- **Quitar:** mismo botón, clic derecho.
- **Uso:** los jugadores van con `/games lobby` o con el botón **Lobby** del menú `/games`.
- **Prioridad:** cada arena usa su propio lobby si lo tiene; si no, el global. Los eliminados también vuelven al lobby que corresponda.
- El lobby global no se puede usar mientras se está en partida.

## Protección y reglas de bloques

- **Lobby protegido** (`config.yml` → `lobby.protect`, `lobby.radius`): nadie que no esté en partida puede romper ni poner bloques cerca de un lobby (global o de arena). Los admins sí pueden construir fuera de partida.
- **Arenas:** fuera de partida no se puede modificar una arena.
- **Dentro de partida** (`games/<id>.yml`):
  - `allow-block-break` / `allow-block-place`: true permite romper o poner bloques dentro de la arena. Todo lo modificado se restaura al terminar la partida.
  - `fall-action`: qué pasa al caer. Parkour: `checkpoint`, `spawn` o `eliminate`. Dropper: `spawn` o `eliminate`. Sumo, Boxing y Block Party eliminan al caer.

Ejemplo de parkour con interacción: `allow-block-break: true`, `allow-block-place: true`, `fall-action: checkpoint`.

## Seguridad

- Los menús de administración verifican el permiso `sourcegames.admin` en cada clic.
- Los textos que vienen de la configuración se escapan antes de mostrarse en los menús.
- Las consultas SQL usan sentencias preparadas.

## Idioma

- Español e inglés incluidos. Cambia desde **Administración → Idioma**, o con `language: es|en` en `config.yml`.
- Textos en `plugins/SourceGames/lang/es.yml` y `lang/en.yml`. Son MiniMessage: colores, degradados, `<click>`, `<hover>`, etc.
- Si agregas una clave que falta, el plugin usa la del jar y, si tampoco existe, la del inglés.
- Para crear otro idioma: copia `en.yml` como `xx.yml`, traduce los valores y añade `xx` a `MessageService.SUPPORTED` (código).

## Iconos y cabezas de los menús (`menu.yml`)

Todo lo visual de los botones está en `menu.yml`:

- `main.items`: los botones del menú del jugador (`/games`), con su posición.
- `buttons.<pantalla>.<botón>`: el icono de cada botón del panel de administración.

Cada botón acepta una de estas dos opciones:

```yaml
buttons:
  admin:
    events:   { material: NETHER_STAR }    # un material cualquiera
    lobby:
      texture: "eyJ0ZXh0dXJlcyI6..."      # cabeza con textura (base64)
```

`texture` tiene prioridad sobre `material`. Si pones un valor que no es válido, el botón muestra una cabeza genérica y avisa en la consola.

Para obtener el base64 de una skin, usa un sitio de cabezas (por ejemplo minecraft-heads.com, que lo da ya listo) o arma el JSON:

```bash
echo -n '{"textures":{"SKIN":{"url":"http://textures.minecraft.net/texture/HASH"}}}' | base64 -w0
```

Los textos (nombres, descripciones) no están aquí: están en `lang/es.yml` y `lang/en.yml`.

## Sonidos

`sounds.yml`: cada sonido tiene `sound`, `volume`, `pitch` y `enabled`. Los identificadores son de Minecraft (por ejemplo `minecraft:block.bell.use`).

## Lobby seguro

Con `lobby.safe: true` (por defecto), en cualquier lobby (general o de arena) fuera de partida:
- Nadie recibe daño (ni caídas, ni de jugadores), ni pierde hambre, ni tira objetos.
- Si alguien cae al vacío, vuelve al lobby al instante.

## Hora y clima (`world-control`)

Fija la hora y el clima de los mundos de juego para que no cambien durante los eventos:

```yaml
world-control:
  enabled: true
  time: 6000          # 0 amanecer, 6000 mediodía, 12000 atardecer, 18000 noche
  lock-time: true     # false = el ciclo de día sigue normal
  weather: clear      # clear | rain | thunder
  lock-weather: true  # false = el clima cambia solo
  worlds: []          # vacío = mundos donde hay arenas
```

## Hologramas

Cada arena lista muestra un letrero **INICIO** en el punto de salida y **META** en la meta. El texto cambia según el estado de la arena (libre, con inscripciones abiertas o en partida). Se configura con `holograms.enabled` y `holograms.height`. Los textos están en `hologram.*` de `lang/*.yml`.

## Teletransportes entre secciones

Sirven para conectar partes de un recorrido, subir a una plataforma o pasar a otra sección sin caminar por el medio.

En **Arenas → tu arena**:
1. Párate sobre la placa o zona de origen y pulsa **Teletransporte: origen**.
2. Párate en el punto de llegada (puede estar más arriba) y pulsa **Teletransporte: destino**.
3. Repite para cada conexión. Clic derecho en destino borra todos.

Mientras el jugador esté en partida, al pisar el origen aparece en el destino. Hay una pausa de 2 segundos entre teletransportes para evitar bucles.

## Teletransportes entre mundos

Un teletransporte puede llevar a otro mundo o dimensión; el jugador sigue en la partida. Cualquier bloque sirve como origen (no hace falta una placa): basta con pisar cerca del punto (radio de 1 bloque).

Si cae al vacío en un mundo distinto al de la arena, vuelve a su último punto seguro (el spawn o el último teletransporte).

## Seguridad durante partidas y lobbies

- En partida no se pueden abrir cofres ni usar camas (cambiarían el punto de reaparición).
- En partida solo funcionan los comandos de `/games`. Los administradores quedan exentos.
- Perlas de ender y frutas de coral no pueden sacar a nadie de la arena.
- Al empezar, todos los participantes pierden el vuelo.
- Si el mundo de la arena se descarga durante una partida, la partida se cancela y el inventario se restaura.
- Recargar la configuración no cambia las arenas mientras hay un evento activo.
- Si un jugador se desconecta, su inventario y posición originales se guardan en `pending.yml` y se restauran al volver a entrar.

## Récords y hologramas

En los minijuegos de Parkour y Dropper se guarda el mejor tiempo de cada arena (quién y cuánto). El hologram de META muestra el récord; el de INICIO muestra el tiempo en vivo cuando hay partida. Los récords se anuncian en el chat.

## Protección extra

- **Recompensas pendientes:** si un jugador está desconectado al terminar la partida, sus objetos se guardan en `data/pending-rewards.yml` y se entregan al volver a entrar (el dinero y los puntos se pagan igual).
- **Teletransportes externos bloqueados:** en partida, comandos de otros plugins (`/home`, `/warp`, `/spawn`, `/tp`), perlas de ender, frutos de coral y portales no pueden sacar al jugador de la arena. Los destinos de los teletransportes de la arena sí están permitidos.
- **Arenas protegidas:** dentro de una arena no aparecen mobs (salvo los creados por plugins), no hay explosiones, fuego ni cambios de bloque por entidades.
- **Récords precisos:** los tiempos se miden en milisegundos y se muestran con centésimas (`m:ss.cc`).

## Personalización (`cosmetics.yml`)

- `bossbar.color` y `bossbar.style`: color y forma de la barra del evento (ver comentarios del archivo).

Los mensajes están en `messages.yml` (MiniMessage: colores, degradados, negrita, etc.). Los sonidos en `sounds.yml` (identificador, volumen, tono y activación). El menú de jugador en `menu.yml`.

## Estadísticas y rankings

- `/games profile`: tus partidas, victorias, derrotas, puntuación, GamePoints y rachas.
- `/games top [wins|score|points|played] [minijuego]`: rankings globales o por minijuego. `played` es el ranking de participación; los demás son competitivos.

## Placeholders (PlaceholderAPI)

`%sourcegames_state%`, `%sourcegames_game%`, `%sourcegames_participants%`, `%sourcegames_max%`, `%sourcegames_timeleft%`, `%sourcegames_played%`, `%sourcegames_wins%`, `%sourcegames_losses%`, `%sourcegames_score%`, `%sourcegames_points%`, `%sourcegames_streak%`.

## Comandos

- `/games` — menú del jugador
- `/games join` / `/games leave`
- `/games profile` / `/games top`
- `/games admin` — panel de administración
- `/games admin start [arena]`, `cancel`, `toggle <juego> on|off`, `reload`

## Compilar y publicar

- Local: `mvn clean package` → `target/SourceGames-<versión>.jar`.
- GitHub Actions (`.github/workflows/build.yml`):
  - Cada push a `main` compila y, si la versión de `pom.xml` no tiene release, crea `v<versión>` con el JAR.
  - Cada etiqueta `v*` compila y publica su release.
  - Para una versión nueva, cambiá `<version>` en `pom.xml`.

## Problemas frecuentes

- **Arena "Faltan: ..."**: completá lo que dice ese mensaje.
- **No arranca el evento**: falta una arena lista y activa, o el minijuego está desactivado, o no hay suficientes inscritos (`min-players`).
- **Parkour o Dropper sin ganador**: falta la meta.
- **Un jugador quedó con inventario raro**: se restaura al desconectarse y volver, si `session-recovery` está activado.

## Estado

Versión 1.0.0. El proyecto compila en el CI, pero el comportamiento de cada minijuego (empuje, ritmo, detección de meta) todavía no se validó en servidor de pruebas.

## Antes de publicar

Revisa la lista de `PRODUCCION.md` en un servidor de pruebas antes de abrirlo a jugadores.
