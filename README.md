# SourceGames — Wiki

Eventos automáticos y minijuegos para **Paper 1.21.11** (Java 21).

Esta wiki explica cómo instalar el plugin, crear arenas para cada minijuego, configurarlo y resolver los problemas más comunes. Todo se puede hacer desde el panel (`/games admin`); los archivos YAML son opcionales.

## Índice

1. [Requisitos e instalación](#1-requisitos-e-instalación)
2. [Primer arranque: checklist](#2-primer-arranque-checklist)
3. [Comandos](#3-comandos)
4. [Permisos](#4-permisos)
5. [Panel de administración](#5-panel-de-administración)
6. [Arenas](#6-arenas)
7. [Minijuegos paso a paso](#7-minijuegos-paso-a-paso)
8. [Recompensas](#8-recompensas)
9. [Eventos](#9-eventos)
10. [Reglas: comandos durante la partida](#10-reglas-comandos-durante-la-partida)
11. [Lobby, regreso al terminar y hologramas](#11-lobby-regreso-al-terminar-y-hologramas)
12. [Sonidos, barra y mensajes](#12-sonidos-barra-y-mensajes)
13. [Archivos y carpetas](#13-archivos-y-carpetas)
14. [Actualizar el plugin](#14-actualizar-el-plugin)
15. [Poka-Yoke: qué se bloquea y por qué](#15-poka-yoke-qué-se-bloquea-y-por-qué)
16. [Solución de problemas](#16-solución-de-problemas)
17. [PlaceholderAPI](#17-placeholderapi)

---

## 1. Requisitos e instalación

**Versiones:** cada etiqueta `vX.Y.Z` (con la misma versión que `pom.xml`) crea una release. Una release publicada no se reemplaza: para cambiar algo, sube una versión nueva. Los pushes a `main` solo generan un artefacto de desarrollo.

| Requisito | Versión |
|---|---|
| Servidor | Paper 1.21.11 |
| Java | 21 |
| Opcional | Vault (dinero en recompensas), PlaceholderAPI |

**Instalar:**
1. Descarga el ZIP del artefacto de GitHub Actions asociado al commit validado de la candidata 1.4.4 y extrae `SourceGames-1.4.4.jar`. No uses el JAR antiguo de la Release 1.4.2.
2. Copia únicamente el `.jar` en `plugins/`.
3. Arranca Paper 1.21.11 con Java 21. Se crea `plugins/SourceGames/` con sus archivos de configuración y datos.
4. Revisa la consola: si hay errores de configuración, aparecen con `config.yml:` o `Juego '...'`.
5. Configura el lobby y las arenas desde `/games admin` antes de activar eventos para jugadores.

**Modo seguro inicial:** los eventos automáticos y el control de hora/clima vienen desactivados. La migración desde configuraciones anteriores también los desactiva una sola vez y guarda los valores anteriores en `_migration`. Primero configura y verifica las arenas; activa los eventos automáticos explícitamente desde `/games admin` → Eventos.

**Importante:** Vault es opcional. Sin Vault, las recompensas de dinero se omiten; los puntos, objetos y comandos siguen funcionando. PlaceholderAPI también es opcional.

> Si Vault no está instalado, las recompensas de dinero se ignoran y el resto funciona igual.

---

## 2. Primer arranque: checklist

Haz estos pasos en orden la primera vez. Cada uno evita un error común. SourceGames arranca en modo seguro: no abrirá eventos automáticos hasta que un administrador los active.

- [ ] **Crea o carga un mundo para minijuegos.** Usa un mundo separado del principal. Debe estar cargado siempre; si se descarga, la arena se marca como incompleta.
- [ ] **Pon el lobby general.** Ve al lobby, abre `/games admin` → **Lobby general** y confirma. Sin este lobby, los jugadores no tienen a dónde volver si eliges esa opción.
- [ ] **Crea una arena** (sección 6).
- [ ] **Usa Verificar arena.** Debe responder `✔ Todo listo`. Si no, lee cada línea: cada una dice qué falta.
- [ ] **Activa el minijuego** en `/games admin` → **Minijuegos** (pulsa para activarlo o desactivarlo).
- [ ] **Prueba una partida:** `/games admin start <arena>` o espera un evento automático.
- [ ] **Revisa la consola** por si aparece algún aviso.

---

## 3. Comandos

### Jugadores

| Comando | Qué hace |
|---|---|
| `/games` | Abre el menú de minijuegos y eventos |
| `/games join` | Se inscribe en el evento actual |
| `/games play <minijuego>` | Abre inscripciones para una modalidad concreta, eligiendo una arena lista |
| `/games` → **Elegir minijuego** | Abre el catálogo visual de modalidades disponibles |
| `/games leave` | Sale del evento |
| `/games lobby` | Te envía al lobby general (si no estás en partida) |
| `/games profile` | Tu perfil: victorias, partidas, puntos, racha |
| `/games top [métrica] [juego]` | Ranking. Métricas: `wins`, `score`, `points`, `played` |

Alias: `/sg` y `/sourcegames` funcionan igual que `/games`.

### Administradores

| Comando | Qué hace |
|---|---|
| `/games admin` | Abre el panel |
| `/games admin start [arena]` | Inicia un evento en esa arena ahora |
| `/games admin cancel` | Cancela el evento o la partida en curso |
| `/games admin toggle <juego> on\|off` | Activa o desactiva un minijuego |
| `/games admin reload` | Recarga configuración, textos y menús |
| `/games admin migrate` | Muestra la vista previa de la migración de configuración |
| `/games admin migrate apply` | Aplica la migración |
| `/games admin arena list` | Lista las arenas |
| `/games admin arena create <nombre> <juego>` | Crea una arena. **El juego es obligatorio** |
| `/games admin arena delete <nombre>` | Borra una arena (no si está en partida) |
| `/games admin arena setgame <nombre> <juego>` | Cambia el juego de la arena |
| `/games admin arena pos1 <nombre>` | Guarda la esquina 1 de los límites (en tu posición) |
| `/games admin arena pos2 <nombre>` | Guarda la esquina 2 de los límites (en tu posición) |
| `/games admin arena setbounds <nombre>` | Aplica pos1 y pos2 como límites |
| `/games admin arena addspawn <nombre>` | Añade un spawn en tu posición |
| `/games admin arena clearspawns <nombre>` | Borra todos los spawns |
| `/games admin arena setexit <nombre>` | Pone la meta en tu posición (Parkour y Dropper) |
| `/games admin arena addcheckpoint <nombre>` | Añade un checkpoint en tu posición (Parkour) |
| `/games admin arena enable\|disable <nombre>` | Habilita o deshabilita la arena |

**Nombres de arena:** solo letras, números, `_` y `-` (máximo 32 caracteres).

---

## 4. Permisos

| Permiso | Por defecto | Permite |
|---|---|---|
| `sourcegames.use` | todos | Usar `/games`, unirse, ver estadísticas |
| `sourcegames.admin` | operadores | Panel, arenas, eventos y configuración. Los administradores no tienen límites de comandos durante una partida |
| `sourcegames.bypass` | operadores | Inscribirse cuando el cupo configurado está lleno, hasta el número de spawns de la arena. Nunca supera los spawns |

---

## 5. Panel de administración

Abre el panel con `/games admin`. Las pantallas principales son:

| Botón | Pantalla | Qué configuras |
|---|---|---|
| **Eventos** | Eventos | Estado, iniciar, cancelar, automático, tiempos, respaldo y destino al terminar |
| **Arenas** | Arenas | Lista de arenas, crear, detalle de cada una |
| **Minijuegos** | Minijuegos | Activar o desactivar cada modo |
| **Lobby general** | — | Pone el lobby en tu posición |
| **Recargar** | — | Recarga la configuración |
| **Idioma** | — | Cambia entre español e inglés |
| **Migrar configuración** | — | Vista previa y aplicación (pulsa dos veces) |
| **Reglas y horarios** | Reglas | Comandos en partida, hologramas, horarios fijos y sonidos |

Todos los cambios se guardan al momento, quedan en `logs/admin.log` y se validan antes de aplicarse.

### Pantalla de Eventos

- **Tiempos:** inscripción (10 s a 10 min), cuenta regresiva (3 a 30 s), intervalo mínimo (1 a 240 min) e intervalo máximo (1 a 720 min). Si ya estás en el límite, el panel lo avisa y no cambia nada.
- **Al terminar:** `original`, `lobby` o `spawn` (ver [sección 11](#11-lobby-regreso-al-terminar-y-hologramas)).
- **Respaldo:** `lobby` o `command` (ver sección 11).

---

## 6. Arenas

Una arena es un espacio de juego: límites, spawns y, según el modo, meta, checkpoints y suelo.

### 6.1 Crear una arena

**Desde el panel:**
1. `/games admin` → **Arenas** → **Nueva arena**.
2. Elige el minijuego en el selector.
3. Se crea con un nombre automático. Si quieres un nombre propio, usa el comando de la siguiente sección.

**Desde comando** (el nombre y el juego son obligatorios):
```
/games admin arena create mi-arena parkour
```

### 6.2 Marcar los límites

Los límites son un cubo que define dónde se puede jugar. **Todo lo que la partida usa debe estar dentro.**

1. Párate en una esquina del área y ejecuta `/games admin arena pos1 mi-arena`.
2. Párate en la esquina opuesta y ejecuta `/games admin arena pos2 mi-arena`.
3. Ejecuta `/games admin arena setbounds mi-arena` (o pulsa **Aplicar límites** en el panel).

> Ambas esquinas deben estar en el **mismo mundo**. Si no, el plugin lo rechaza.

### 6.3 Spawns

Los spawns son los puntos donde aparecen los jugadores al empezar.

- **Regla de oro:** pon **al menos un spawn por jugador mínimo** del minijuego. Con menos, dos jugadores comparten punto y el plugin bloquea la arena.
- Párate en cada punto y ejecuta `/games admin arena addspawn mi-arena`, o pulsa **Spawns** en el panel (clic izquierdo añade, clic derecho borra todos).
- Cada spawn debe estar **dentro de los límites**.

### 6.4 Meta (solo Parkour y Dropper)

- Párate en la meta y ejecuta `/games admin arena setexit mi-arena`, o pulsa **Meta** en el panel.
- Sin meta, el plugin no abre la arena.
- La meta debe estar dentro de los límites.

### 6.5 Checkpoints (Parkour)

- Ve a cada checkpoint, en orden desde el inicio, y ejecuta `/games admin arena addcheckpoint mi-arena` (o usa **Checkpoints** en el panel).
- Al tocar un checkpoint, el jugador ve un título y escucha un sonido, y aparece un holograma `✦ CHECKPOINT n`.
- Clic derecho en **Checkpoints** borra todos.

### 6.6 Teletransportes (opcional)

Un teletransporte mueve al jugador de una zona a otra durante la partida (por ejemplo, un ascensor). Se configura con **Origen** y **Destino** en el panel: párate donde empieza el teletransporte y luego en el punto de llegada. El destino puede estar en otro mundo, siempre que ese mundo esté cargado.

### 6.7 Duración de la arena

En el panel, **Duración** cambia el tiempo máximo de esa arena (±30 s). Si no la cambias, se usa el valor del minijuego (`max-duration-seconds` en `games/<juego>.yml`). Límite: 30 s a 2 h.

### 6.8 Bloques peligrosos

Un bloque peligroso aplica un castigo cuando el jugador queda encima. Se configuran en **Peligro: bloque bajo mis pies** (marca ese bloque), **Peligro: bloque en la mano** (todos los de ese material) y **Peligro: bloques del inventario** (todos los bloques que lleves).

Qué pasa al pisarlo lo decide `on-hazard` en `games/<juego>.yml`:

| Valor | Efecto |
|---|---|
| `none` | Nada |
| `checkpoint` | Vuelve al último checkpoint (o al inicio si no hay) |
| `spawn` | Vuelve al spawn |
| `eliminate` | Eliminado |

Clic derecho en un botón de peligro borra esa lista.

### 6.9 Habilitar la arena

Una arena se usa solo si está **habilitada** y **completa**. En el detalle, el botón de estado de la arena cambia si está habilitada. Una arena incompleta no aparece en eventos, aunque la habilites.

### 6.10 Verificar arena

Pulsa **Verificar arena** en el detalle o revisa la consola. Cada línea de error dice qué falta. La lista completa está en la [sección 15](#15-poka-yoke-qué-se-bloquea-y-por-qué).

### 6.11 Cambiar el juego de una arena

Con el panel: **Juego** (no disponible mientras la arena está en uso). Con comando: `/games admin arena setgame mi-arena sumo`. Revisa los límites y spawns después de cambiarlo; cada juego tiene requisitos distintos.

### 6.12 Borrar una arena

Con el panel: **Borrar** y confirma pulsando dos veces. Con comando: `/games admin arena delete mi-arena`. **No se puede borrar una arena en partida.** Se guarda una copia en `backups/`.

---

## 7. Minijuegos paso a paso

Cada juego tiene un archivo en `games/<juego>.yml`. Los valores que puedes cambiar desde el panel se describen en cada sección. Los demás requieren editar el archivo y usar `/games admin reload`.

Antes de cada juego, la regla común es: **1) activa el juego, 2) crea la arena, 3) marca límites, 4) pon spawns, 5) verifica, 6) habilita.**

### 7.1 Sumo

**Idea:** empujar a los rivales fuera de la plataforma. Sin daño; solo empujes.

| Dato | Valor |
|---|---|
| Jugadores | 2 a 8 |
| Duración | 180 s |
| Gana | El último que queda sobre la plataforma |

**Pasos:**
1. Crea una arena de Sumo.
2. Marca los límites cubriendo la plataforma **y el espacio alrededor** (el borde no debe quedar en los límites).
3. Pon **2 a 8 spawns** repartidos sobre la plataforma.
4. Verifica y habilita.

**Configuración** (`games/sumo.yml`):
- `knockback-multiplier` (0.5 a 3.0): cuánto empuja un golpe. Por defecto `1.6`.

**Cuidado:** Sumo no tiene bloques que romper ni poner. Si la plataforma tiene borde bajo, la caída elimina al jugador.

### 7.2 Knockback FFA

**Idea:** todos contra todos con un cetro de retroceso. Gana quien llegue a las bajas objetivo.

| Dato | Valor |
|---|---|
| Jugadores | 2 a 16 |
| Duración | 240 s |
| Gana | Quien llegue a `kills-to-win` bajas, o quien tenga más bajas al terminar el tiempo |

**Pasos:**
1. Crea la arena. Marca límites con **un suelo amplio** y, si quieres, obstáculos.
2. Pon **al menos 2 spawns** (uno por jugador mínimo; con 16 jugadores, pon 16 spawns).
3. Verifica y habilita.

**Cómo funciona:**
- Cada jugador recibe un **cetro de retroceso** en la ranura 0.
- Al morir, reaparece en un spawn al azar. Sin daño extra.
- **Solo la caída elimina.** Fuego, lava y asfixia están cancelados para evitar muertes injustas.
- Un jugador que cae al vacío reaparece en un spawn al azar.

**Configuración** (`games/knockback.yml`):
- `kills-to-win` (1 a 100): bajas para ganar. Por defecto `10`.
- `stick-knockback` (1 a 5): nivel de retroceso del cetro. Por defecto `2`. Niveles mayores a 2 empujan más, pero pueden resultar exagerados.

### 7.3 Boxing

**Idea:** 1 contra 1 a puños. Cada golpe suma un punto.

| Dato | Valor |
|---|---|
| Jugadores | **Exactamente 2** |
| Duración | 120 s |
| Gana | Quien llegue a `hits-to-win` golpes, o quien tenga más al terminar el tiempo. Si un jugador muere, gana el otro |

**Pasos:**
1. Crea la arena con una zona plana y cerrada.
2. Pon **2 spawns**, uno frente al otro.
3. Verifica y habilita.

**Cómo funciona:**
- Los jugadores pelean a puños, sin objetos.
- Solo cuentan los golpes entre los dos jugadores vivos, durante la partida.

**Configuración** (`games/boxing.yml`):
- `hits-to-win` (1 a 1000). Por defecto `100`.
- `max-players` debe ser **2**. Cualquier otro valor bloquea la arena.

### 7.4 Parkour Race

**Idea:** llegar primero a la meta por un recorrido de saltos. Hay checkpoints y caídas que devuelven a un punto seguro.

| Dato | Valor |
|---|---|
| Jugadores | 1 a 12 |
| Duración | 300 s |
| Gana | El primero que llegue a la meta. Si nadie llega, el juego termina con el mensaje *"Nadie llegó a la meta"* y no hay premios |

**Pasos:**
1. Construye el recorrido.
2. Marca los límites que cubran **todo el recorrido**.
3. Pon **al menos 1 spawn** en el inicio (con varios jugadores, pon uno por jugador o más).
4. Pon la **meta** (`setexit`).
5. Añade **checkpoints** en orden, desde el inicio hacia la meta.
6. Verifica y habilita.

**Cómo funciona:**
- Al tocar un checkpoint por primera vez, se guarda. Un checkpoint anterior no reemplaza uno posterior.
- Si caes al vacío o pisas un bloque peligroso, vuelves al último checkpoint. Si no has tocado ninguno, vuelves al inicio.
- No se puede romper ni poner bloques.

**Configuración** (`games/parkour.yml`):
- `fall-action`: `checkpoint` (volver al último), `spawn` (volver al inicio) o `eliminate` (eliminar).
- `on-hazard`: el mismo significado que en la sección 6.8.
- `allow-block-break` y `allow-block-place`: déjalos en `false` salvo que quieras que se pueda construir.

**Récord:** cada arena guarda el mejor tiempo y el jugador que lo logró. Aparece en el holograma de meta.

### 7.5 Dropper

**Idea:** caer por una torre de obstáculos hasta la zona de aterrizaje.

| Dato | Valor |
|---|---|
| Jugadores | 1 a 10 |
| Duración | 240 s |
| Gana | El primero en llegar a la meta |

**Pasos:**
1. Construye la torre de obstáculos debajo del spawn.
2. Marca los límites que cubran toda la torre.
3. Pon **1 spawn** arriba de la torre.
4. Pon la **meta** (`setexit`) en la zona de aterrizaje.
5. Verifica y habilita.

**Cómo funciona:**
- No hay daño por caída: caer no mata.
- Si caes al vacío, vuelves al spawn (`fall-action: spawn`).
- Sin llegada, el juego termina con *"Nadie llegó a la meta"*.

**Configuración** (`games/dropper.yml`):
- `fall-action`: `spawn` (por defecto) o `eliminate`.

### 7.6 TNT Run

**Idea:** el suelo se va borrando bajo tus pies. Gana el último que siga de pie.

| Dato | Valor |
|---|---|
| Jugadores | 2 a 16 |
| Duración | 240 s |
| Gana | El último en pie |

**Pasos:**
1. Construye un suelo sólido y plano dentro de los límites. **Sin suelo sólido, la arena no se abre.**
2. Pon spawns sobre el suelo (**al menos 2**).
3. Verifica y habilita.

**Cómo funciona:**
- El bloque bajo cada jugador desaparece tras un breve retraso, esté quieto o no.
- Caer al vacío elimina.
- Un jugador quieto también pierde el suelo, así que no hay forma de quedarse parado indefinidamente.

**Configuración** (`games/tntrun.yml`):
- `break-delay-ticks` (1 a 100): tiempo entre pisar y desaparecer. `10` son medio segundo. Más alto da más margen; más bajo hace el juego más rápido.

### 7.7 Spleef

**Idea:** romper el suelo para que los rivales caigan. Gana el último en pie.

| Dato | Valor |
|---|---|
| Jugadores | 2 a 12 |
| Duración | 240 s |
| Gana | El último en pie |

**Pasos:**
1. Construye el suelo con el **material configurado** (por defecto `SNOW_BLOCK`).
2. Marca los límites cubriendo el suelo.
3. Pon **al menos 2 spawns** sobre el suelo.
4. Verifica y habilita.

**Cómo funciona:**
- Cada jugador recibe una **pala de diamante indestructible** en la ranura 0.
- Solo se rompe el material del suelo, y solo **dentro de los límites**.
- Los bloques rotos no sueltan objetos.
- Caer al vacío elimina.

**Configuración** (`games/spleef.yml`):
- `block-material`: el material del suelo. Debe ser un bloque sólido. Por defecto `SNOW_BLOCK`.
- No puede ser el mismo material que un bloque peligroso (ver 6.8).

### 7.8 Block Party

**Idea:** en cada ronda aparece un color. Los bloques de otro color desaparecen. Quien quede sobre el color buscado sigue; quien no, cae.

| Dato | Valor |
|---|---|
| Jugadores | 2 a 16 |
| Duración | 300 s |
| Gana | El último en pie. Si no queda ningún bloque del color buscado, es **empate** |

**Pasos:**
1. Construye un suelo de bloques (cualquier material sólido).
2. Marca los límites cubriendo todo el suelo.
3. Pon spawns sobre el suelo (**al menos 2**).
4. Verifica y habilita.

**Cómo funciona:**
- Cada ronda, el suelo se colorea al azar con los colores de `colors` y aparece un color objetivo en la barra de acción.
- Al terminar la ronda, los bloques que no son del color objetivo desaparecen.
- Las rondas se acortan poco a poco, sin bajar de `rounds-min-seconds-floor`.

**Configuración** (`games/blockparty.yml`):
- `colors`: lanas (`*_WOOL`). Mínimo 2 válidas. Ejemplo: `[RED_WOOL, BLUE_WOOL, GREEN_WOOL]`.
- `round-seconds` (3 a 60): duración de la primera ronda.
- `rounds-min-seconds-floor` (1 a `round-seconds`): mínimo que puede durar una ronda.

---

## 8. Recompensas

Cada juego tiene sus recompensas en `games/<juego>.yml` → `rewards`:

```yaml
rewards:
  participation:              # todos los que jugaron
    money: 25
    points: 1
    items: []
    commands: []
  positions:                  # por puesto (1, 2, 3)
    1:
      money: 500
      points: 10
      items:
        - { material: DIAMOND, amount: 2 }
      commands:
        - { run: "give {player} minecraft:emerald 1", as: console }
    2: { money: 250, points: 6, items: [], commands: [] }
    3: { money: 100, points: 3, items: [], commands: [] }
  random-bonus:
    enabled: false
    chance: 0.10              # 0 a 1
    commands:
      - { run: "give {player} minecraft:gold_ingot 1", as: console }
```

**Reglas:**
- Un puesto sin configurar recibe `participation`.
- `{player}` se reemplaza por el nombre del jugador.
- `as: console` ejecuta el comando como consola. **No da permisos de operador al jugador.**
- `as: player` ejecuta el comando como el jugador y usa sus permisos.
- Si el jugador está desconectado, los objetos y comandos se guardan y se entregan al volver.
- `rewards.multiplier` en `config.yml` multiplica todo (dinero, puntos, objetos y comandos).
- Los materiales deben existir y cada cantidad debe estar entre 1 y 64. Si no, el juego no se usa y se muestra el error.

---

## 9. Eventos

### 9.1 Automáticos

Con `events.enabled: true`, el plugin inicia eventos cada cierto tiempo: un intervalo al azar entre `interval-min-minutes` y `interval-max-minutes`.

Fases de un evento:

1. **Inscripción:** `signup-seconds` (por defecto 45 s). Los jugadores usan `/games join`, `/games play <minijuego>` o el menú. La selección por modalidad solo inicia un evento público cuando hay una arena válida y el ciclo está libre.
2. **Cuenta regresiva:** `countdown-seconds` (por defecto 5 s).
3. **Partida:** el minijuego elegido al azar entre los habilitados y con arenas listas.
4. **Fin:** premios, mensajes, estadísticas y regreso según la sección 11.

Un evento solo empieza si hay **al menos el mínimo de jugadores** del minijuego inscritos.

### 9.2 Horarios fijos (opcional)

En **Reglas y horarios** → **Horarios fijos**, activa el interruptor y marca horas (12:00 a 23:00) o escribe una hora `HH:mm`.

- Activar sin horas está bloqueado.
- Máximo 12 horas.
- Los horarios fijos se suman a los automáticos; no los reemplazan.

### 9.3 Manuales

- `/games admin start <arena>` inicia un evento en esa arena ahora.
- `/games admin cancel` cancela el evento o la partida en curso.
- Pausa los automáticos con **Eventos** → **Automático** (apágalo).

---

## 10. Reglas: comandos en partida

Durante una partida, el jugador solo puede usar los comandos que permitas. Los administradores con `sourcegames.admin` no tienen límites.

Configúralo en **Reglas y horarios** → **Comandos en partida**:

| Modo | Qué pasa |
|---|---|
| **Solo permitidos** (`all`, por defecto) | Solo se usan los comandos de la lista **permitidos** (por defecto `/games`) |
| **Todos menos bloqueados** (`listed`) | Todos los comandos se permiten, excepto los de la lista **bloqueados** |

**Listas:**
- Marca los comandos comunes con un clic (verde = activo).
- Para uno que no aparece, pulsa **Añadir otro** y escríbelo en el chat, sin barra. Escribe `cancelar` para salir.
- Máximo 20 permitidos y 40 bloqueados.

**Protecciones:**
- `games` no se puede bloquear ni quitar de los permitidos. Sin él, nadie podría usar el menú durante una partida.

---

## 11. Lobby, regreso al terminar y hologramas

### 11.1 Lobby

Hay **un solo lobby**: el general. Las arenas no tienen lobby propio.

Ponlo en **Administración → Lobby general**, parado en el punto deseado.

Opciones del lobby en `config.yml`:
- `lobby.protect`: protege el lobby (nadie rompe ni pone bloques).
- `lobby.radius`: tamaño de la zona protegida (1 a 200 bloques).
- `lobby.safe`: sin daño, sin hambre, sin tirar objetos; caer al vacío devuelve al lobby.

### 11.2 Regreso al terminar

En **Eventos → Al terminar**:

| Opción | Qué pasa |
|---|---|
| `original` (por defecto) | Vuelve a donde estaba antes de inscribirse. Si esa posición está **dentro de la arena**, se aplica el respaldo |
| `lobby` | Lobby general para todos |
| `spawn` | Spawn del servidor para todos |

**Respaldo** (en **Eventos → Respaldo**), usado cuando la posición original no sirve:
- `lobby`: lobby general.
- `command`: ejecuta `match.command` (por defecto `spawn`) **como el jugador**. Cámbialo en `config.yml`.

> Si eliges `lobby` o `command` y no hay lobby general, el jugador recibe un aviso y vuelve a su posición.

Si un jugador se desconecta durante la partida y al volver su posición original estaba dentro de una arena, va al lobby general.

### 11.3 Hologramas

Muestran la información de cada arena: inicio, meta y checkpoints. Se configuran en **Reglas y horarios** → **Hologramas**:

- **Solo durante la partida** (`event`, por defecto): aparecen solo mientras la arena está en uso. Ahorra recursos.
- **Siempre visibles** (`always`): aparecen en todas las arenas listas.

`holograms.height` (0 a 10) ajusta la altura en `config.yml`.

---

## 12. Sonidos, barra y mensajes

### 12.1 Sonidos

Cada sonido tiene `sound`, `volume` (0 a 2), `pitch` (0.5 a 2) y `enabled`.

En **Reglas y horarios** → **Sonidos**: clic izquierdo activa o desactiva; clic derecho lo prueba (solo lo oyes tú).

Sonidos disponibles: `announce`, `signup`, `countdown`, `start`, `eliminated`, `victory`, `defeat`, `reward`, `notify`, `checkpoint`, `hazard`.

### 12.2 Barra de progreso

`bossbar.enabled`, `bossbar.color` (PINK, BLUE, RED, GREEN, YELLOW, PURPLE, WHITE) y `bossbar.style` (SOLID, SEGMENTED_6, SEGMENTED_10, SEGMENTED_12, SEGMENTED_20).

### 12.3 Idioma

`language: es` o `en` en `config.yml`. También en **Administración → Idioma**. Los textos están en `lang/es.yml` y `lang/en.yml`; puedes editarlos. Si falta una clave en tu idioma, se usa el texto por defecto.

---

## 13. Archivos y carpetas

```
plugins/SourceGames/
├── config.yml          Ajustes generales (idioma, eventos, lobby, sonidos, comandos…)
├── menus.yml           Posición e iconos de los botones del panel
├── games/              Un archivo por minijuego
│   ├── sumo.yml
│   ├── knockback.yml
│   ├── boxing.yml
│   ├── parkour.yml
│   ├── dropper.yml
│   ├── tntrun.yml
│   ├── spleef.yml
│   └── blockparty.yml
├── lang/               Textos: es.yml y en.yml
├── data/               Datos del plugin (no editar a mano)
│   ├── arenas.yml      Todas las arenas
│   ├── stats.db        Estadísticas
│   ├── pending.yml     Partidas interrumpidas
│   ├── pending-rewards.yml   Recompensas de jugadores desconectados
│   └── schema/         Referencia para actualizar la configuración
├── logs/
│   ├── admin.log       Quién cambió qué
│   ├── events.log      Resultado de cada partida
│   └── config-changes.log   Cambios automáticos de configuración
└── backups/            Copias de config.yml y arenas.yml antes de cada cambio
```

**Regla práctica:** edita `config.yml`, `menus.yml`, `lang/` y `games/`. Usa el panel para las arenas. No edites `data/` a mano.

---

## 14. Actualizar el plugin

1. Haz una copia de `plugins/SourceGames/` (o al menos de `data/` y `config.yml`).
2. Reemplaza el `.jar` y arranca.
3. Revisa la consola: las claves nuevas se agregan solas; las que ya no existen se mueven a `_obsolete` del mismo archivo, con su valor. No se borra nada.
4. Revisa `logs/config-changes.log` para ver qué cambió.
5. Abre **Verificar arena** en cada arena una vez.

**Actualización desde 1.4.3:** al subir a 1.4.4, el migrador desactiva una sola vez los eventos automáticos y el control de hora/clima, conservando los valores anteriores en `_migration`. Vuelve a guardar los snapshots de mapas regenerables después de actualizar.

**Lo que no se toca:** tus valores, tus claves propias y tus arenas, salvo los dos interruptores de seguridad descritos arriba.

**Limitaciones:** al guardar, los comentarios de los archivos YAML se pierden. Las copias de `backups/` los conservan.

---

## 15. Poka-Yoke: qué se bloquea y por qué

El plugin no deja abrir una arena que no puede funcionar. Cada motivo aparece en **Verificar arena** y en la consola al arrancar.

| Motivo | Qué significa | Cómo se arregla |
|---|---|---|
| `boundaries` | Faltan los límites | pos1, pos2 y `setbounds` |
| `spawns` | No hay spawns | `addspawn` en el inicio |
| `spawns-few` | Hay menos spawns que el mínimo de jugadores | Añade spawns |
| `exit` | Falta la meta (Parkour y Dropper) | `setexit` |
| `outside` | Un spawn o la meta están fuera de los límites | Ajusta los límites o mueve el punto |
| `overlap` | La región se superpone con otra arena | Separa los límites; cada arena necesita un volumen independiente |
| `players` | El mínimo de jugadores es mayor que la capacidad de la arena | Sube `max-players` de la arena o baja el mínimo |
| `game` | El minijuego está desactivado | **Minijuegos** → activar |
| `config` | El minijuego tiene errores de configuración | Revisa `games/<juego>.yml` y la consola |
| `world` | El mundo de la arena no está cargado | Carga el mundo |
| `world-not-allowed` | El mundo no está en `events.allowed-worlds` | Añádelo o vacía la lista |
| `warp` | Un teletransporte apunta a un mundo que no existe | Carga ese mundo o cambia el destino |
| `floor` | No hay suelo sólido (TNT Run, Spleef, Block Party) | Construye el suelo dentro de los límites |
| `hazard-floor` | En Spleef, el bloque peligroso es el mismo que el suelo | Cambia el bloque peligroso |

**Otras protecciones:**
- **Nombres de arena:** solo letras, números, `_` y `-`.
- **Crear arena por comando:** el juego es obligatorio.
- **Borrar:** no se puede borrar una arena en partida.
- **Valores del panel:** duración (30 s a 2 h), tiempos (con límites) y listas (con tope). Si estás fuera de rango, se avisa y no cambia nada.
- **Configuración:** `config.yml` y cada juego se revisan al arrancar y al recargar.
- **Recompensas:** materiales, cantidades y comandos se revisan; un error bloquea el juego.
- **Guardado seguro:** `arenas.yml` se escribe en un archivo temporal, se verifica y solo entonces reemplaza al original. Si algo falla, el archivo anterior se conserva.
- **Registro de arenas corrupto:** si `data/arenas.yml` está corrupto, vacío o sobredimensionado, el plugin lo conserva, bloquea eventos y no lo reemplaza por una lista vacía. Repara desde una copia de seguridad y reinicia.
- **Ruta SQLite:** `stats.database-file` solo admite rutas relativas dentro de `plugins/SourceGames/`; rutas absolutas o con `..` se rechazan.
- **Modo seguro:** los eventos automáticos y el control de hora/clima están desactivados al instalar o migrar desde una configuración antigua. El administrador debe armarlos explícitamente después de verificar las arenas.
- **Migración:** `/games admin migrate` muestra la vista previa; `apply` la aplica.

---

## Mapas regenerables

En juegos con `reset-map: true` (TNT Run, Spleef, Block Party), el mapa se regenera después de cada partida desde una copia guardada:

1. Construye el mapa tal como debe estar al empezar y define los límites.
2. Pulsa **Guardar mapa** en el detalle de la arena (o `/games admin arena savemap <nombre>`). Se guarda en `data/maps/`.
3. Después de cada partida, el plugin regenera la región bloque a bloque, por tramos (`maps.restore-per-tick`), para no provocar lag.

Reglas:
- El mapa guardado vale solo mientras no cambien los límites ni el mundo. Si cambian, la arena no se abre hasta guardar de nuevo.
- Mientras se regenera, la arena está ocupada.
- Si el servidor se cierra o cae durante una partida, el mapa se regenera al arrancar.
- `maps.max-blocks` limita el tamaño de un mapa (por defecto 300000 bloques).

## Recuperación tras una caída

Los bloques que una partida cambia se guardan en `data/pending-blocks.yml` (escritura como máximo cada 2 segundos). Si el servidor se cae a mitad de partida, al arrancar se restauran. Si el mundo de un bloque no está cargado, se reintenta cada 10 segundos durante unos 7 minutos. Si aún no se pudo, queda avisado en la consola y el archivo se conserva.

Colocar spawns, meta, checkpoints o bloques peligrosos **fuera de los límites** está bloqueado en el panel y en los comandos.

## 16. Solución de problemas

| Síntoma | Causa probable | Solución |
|---|---|---|
| La arena no aparece en eventos | No está habilitada, o está incompleta | **Verificar arena**; habilítala |
| "Nadie llegó a la meta" en Parkour | Nadie tocó la meta en el tiempo | Sube `max-duration-seconds` o simplifica el recorrido |
| Los jugadores no vuelven al lobby | No hay lobby general | **Administración → Lobby general** |
| Un comando no funciona durante la partida | Está fuera de `match-commands.allowed` (modo `all`) o está en `blocked` | **Reglas y horarios → Comandos en partida** |
| No suenan los sonidos | Están desactivados o el identificador es inválido | **Reglas y horarios → Sonidos**; revisa la consola |
| Mensaje `[clave]` en el juego | Falta un texto en el idioma | Revisa `lang/` y `logs/config-changes.log` |
| El plugin avisa de `config.yml:` al arrancar | Un valor está fuera de rango | Corrige el valor indicado y usa `/games admin reload` |
| Los hologramas no aparecen | Modo `event` y la arena no está en uso | Es lo esperado; usa `always` si los quieres siempre |
| Un jugador desconectado no recibió su premio | Se entrega al volver | Revisa `data/pending-rewards.yml` si tarda |
| El premio no tiene dinero | Vault no está instalado | Instala Vault |

**Antes de reportar un error, revisa:**
1. La consola del servidor.
2. `logs/admin.log` y `logs/events.log`.
3. **Verificar arena**.

---

## 17. PlaceholderAPI

Si tienes PlaceholderAPI, usa `%sourcegames_<dato>%`:

| Placeholder | Qué muestra |
|---|---|
| `state` | Estado del evento (inscripción, cuenta regresiva, partida) |
| `game` | Nombre del minijuego actual |
| `participants` | Jugadores en el evento |
| `max` | Capacidad del evento |
| `timeleft` | Tiempo restante de la partida |
| `played` | Partidas jugadas |
| `wins` | Victorias |
| `losses` | Derrotas |
| `score` | Puntos del minijuego |
| `points` | Puntos totales |
| `streak` | Racha actual |
| `rank` | Posición en el ranking (`-` si no tiene) |

Cuando no hay dato, el placeholder muestra `-`.
