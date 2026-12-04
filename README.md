# SourceGames

Eventos automáticos y minijuegos para Paper 1.21.11. Todo se configura con menús (`/games admin`); los archivos YAML son para ajustes avanzados.

## Requisitos
- Java 21 y Paper 1.21.11
- Opcionales: Vault (dinero en recompensas), PlaceholderAPI

## Estructura de la carpeta `plugins/SourceGames/`

```
config.yml        Ajustes generales: idioma, eventos, horarios, lobby, clima, hologramas,
                  barra de progreso, SONIDOS, multiplicador de recompensas, registros y copias
menus.yml         Posición e iconos de los botones (material o cabeza con textura)
games/            Un archivo por minijuego: ajustes, RECOMPENSAS y bloques peligrosos
  sumo.yml  knockback.yml  boxing.yml  parkour.yml
  dropper.yml  tntrun.yml  spleef.yml  blockparty.yml
lang/             Textos: es.yml y en.yml (MiniMessage)
data/             Datos del plugin: arenas.yml, stats.db, pendientes  (no editar a mano)
logs/             admin.log (acciones de administración) y events.log (resultados de partidas)
backups/          Copias automáticas de config.yml y arenas.yml antes de cada cambio
```

Versiones anteriores tenían `sounds.yml`, `cosmetics.yml`, `rewards.yml` y `menu.yml` en la raíz. Los sonidos pasaron a `config.yml`, la barra a `config.yml` (bossbar), las recompensas a cada `games/<juego>.yml`, y `menu.yml` se llama `menus.yml`. Si tenías recompensas en `rewards.yml`, cópialas a cada juego.

## Primer uso
1. Crea un mundo para minijuegos (puedes usar Multiverse; el mundo debe cargarse al arrancar).
2. `/games admin` → **Arenas → + Nueva arena** → elige el minijuego.
3. En la arena, parado en cada punto, pulsa: **Spawns**, **Límite 1**, **Límite 2**, **Aplicar límites**, y **Meta** si el juego la necesita.
4. **Verificar arena** (botón del detalle) te dice qué falta antes de abrir inscripciones.
5. **Minijuegos**: activa los que quieras. **Eventos → Iniciar evento ahora**.

## Validaciones
- Una arena no se abre si le falta algo, si su juego está desactivado o si el mínimo de jugadores del juego es mayor que su capacidad. El motivo aparece en el panel y en la consola al arrancar.
- Los valores fuera de rango (por ejemplo, la duración de una arena) se rechazan con un aviso; no se cambian en silencio.
- `arenas.yml` se guarda en un archivo temporal, se verifica y solo entonces reemplaza al original. Si falla, el archivo anterior se conserva.

## Arenas
Cada arena tiene: límites, spawns, lobby propio (opcional), meta, checkpoints, teletransportes, bloques peligrosos y duración propia.

- **Duración:** botón *Duración* (±30 s). Si no la cambias, se usa la del juego.
- **Teletransportes:** *Origen* (párate donde empieza) y *Destino* (donde aparece; puede estar en otro mundo o más arriba). Dentro de la partida, el jugador sigue jugando al cruzar.
- **Bloques peligrosos:** *Bloque bajo mis pies* marca solo ese bloque; *Material bajo mis pies* marca todo ese tipo de bloque dentro de la arena. Qué pasa al pisarlos lo decide `on-hazard` en `games/<juego>.yml`: `none`, `checkpoint`, `spawn` o `eliminate`.

## Minijuegos
Cada modo tiene su archivo en `games/`. Campos comunes: `enabled`, `name`, `min-players`, `max-players`, `max-duration-seconds`, `rewards-enabled`, `on-hazard`, y `rewards`.

| Juego | Cómo se gana | Ajustes propios |
|---|---|---|
| Sumo | Último sobre la plataforma | `knockback-multiplier` |
| Knockback FFA | Primero en `kills-to-win` bajas | `kills-to-win`, `stick-knockback` |
| Boxing | Más golpes (1 contra 1) | `hits-to-win` |
| Parkour Race | Primero en llegar a la meta | `fall-action` (checkpoint, spawn, eliminate), `allow-block-break/place` |
| Dropper | Primero en aterrizar en la meta | `fall-action` (spawn, eliminate), `allow-block-break/place` |
| TNT Run | Último en pie; el suelo bajo tus pies se borra aunque estés quieto | `break-delay-ticks` |
| Spleef | Último en pie; solo se rompe el material del suelo | `block-material` |
| Block Party | Último en pie; cada ronda borra lo que no es del color | `round-seconds`, `rounds-min-seconds-floor`, `colors` |

**Parkour y Dropper** guardan el mejor tiempo de cada arena (récord) y lo muestran en el holograma de META.

## Recompensas (en `games/<juego>.yml` → `rewards`)
- `participation`: premio por jugar.
- `positions.1`, `2`, `3`: premio por puesto. Sin configurar, se usa `participation`.
- Cada premio puede tener `money` (requiere Vault), `points` (GamePoints), `items` y `commands`.
- Comando: `{ run: "give {player} minecraft:diamond 1", as: console }`. `as: console` equivale a un operador sin dar OP real; `as: player` lo ejecuta el jugador con sus permisos.
- `random-bonus`: premio aleatorio con probabilidad `chance`.
- Si el jugador está desconectado, los objetos y comandos se guardan en `data/pending-rewards.yml` y se entregan al volver.
- `rewards.multiplier` en `config.yml` multiplica todo.

## Seguridad y lobby
- **Lobby:** nadie recibe daño, ni pierde hambre, ni tira objetos. Una caída al vacío devuelve al lobby.
- **En partida:** no se abren cofres, cofres de ender, mesas ni yunques; no se usan camas; cubos, cuadros y entidades están bloqueados; solo funcionan los comandos de `/games`; perlas de ender, frutos de coral y portales no pueden sacarte de la arena.
- **Arenas:** no aparecen mobs (salvo los creados por plugins), no hay explosiones, fuego ni cambios de bloque por entidades.
- **Desconexión:** tu inventario y posición originales se restauran al volver.

## Opciones (config.yml)
- `events.*`: intervalos, inscripción, cuenta regresiva, capacidad, mundos permitidos.
- `schedule.enabled` y `schedule.times`: eventos a horas fijas (opcional, apagado por defecto).
- `sounds.*`: cada sonido con `sound`, `volume`, `pitch` y `enabled`.
- `bossbar.*`: color y estilo de la barra.
- `world-control.*`: hora y clima fijos en los mundos de juego.
- `holograms.*`: hologramas de inicio y meta.
- `extras.verify`: botón de verificación de arenas.
- `logs.enabled` y `backups.enabled`/`backups.keep`.
- `language`: `es` o `en`.

## Registros y copias
- `logs/admin.log`: quién cambió qué (arenas, lobby, tiempos, juegos, idioma, eventos).
- `logs/events.log`: resultado de cada partida (juego, arena, ganador, tiempo).
- `backups/`: copia de `config.yml` y `arenas.yml` antes de cada cambio; se conservan las últimas `backups.keep`.

## Reglas y horarios (panel)
Desde `/games admin` → **Reglas y horarios**:
- **Comandos en partida:** cambia el modo y marca o quita comandos de las listas. Puedes añadir uno propio escribiéndolo en el chat (sin barra). Escribe `cancelar` para salir.
- **Hologramas:** elige si se ven solo durante la partida o siempre.
- **Horarios fijos:** activa o desactiva los horarios, marca horas de 12:00 a 23:00 o escribe una hora (HH:mm).
- **Sonidos:** activa o desactiva cada uno; clic derecho para probarlo.

Validaciones: `/games` no se puede bloquear ni quitar de los permitidos; los horarios no se activan sin horas; las listas y horarios tienen tope; los nombres de comando y las horas se revisan antes de guardar.

## Comandos durante una partida
- `match-commands.mode: all` (por defecto): solo se permiten los comandos de `allowed` (por defecto `/games`).
- `match-commands.mode: listed`: se permiten todos, excepto los de `blocked` (por ejemplo `fly`, `tp`).
- Los administradores con `sourcegames.admin` no tienen restricción.

## Comandos
- `/games` menú · `/games join` · `/games leave` · `/games lobby` · `/games profile` · `/games top [métrica] [juego]`
- `/games admin` panel · `/games admin start [arena]` · `cancel` · `toggle <juego> on|off` · `reload`

## Rendimiento
Hologramas y hora/clima se actualizan cada pocos segundos. Los guardados de estadísticas van en segundo plano. Revisa `PRODUCCION.md` antes de abrir el servidor.

## Migración de configuración a mano
- Panel → **Migrar configuración**: la primera pulsación muestra la vista previa (hasta 10 cambios); la segunda la aplica.
- Comando: `/games admin migrate` muestra la vista previa; `/games admin migrate apply` aplica los cambios.
- Las claves que la versión nueva ya no usa se mueven a la sección `_obsolete` de cada archivo.

