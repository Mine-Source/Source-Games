# SourceGames 1.4.4 — Candidata de preproducción

## Estado comprobado
- [x] Compilación Maven con Java 21 en GitHub Actions.
- [x] Validación del JAR: descriptor, clase principal, SQLite y recursos esenciales.
- [x] Recuperación de bloques antes de restaurar mapas de arenas tras un reinicio.
- [x] Journal corrupto o con bloques irrecuperables: se conserva y bloquea el inicio de eventos; no se descarta silenciosamente.
- [x] Arenas sucias/en regeneración y nombres inválidos: no se consideran utilizables.
- [x] Teletransportes externos fuera de una partida: bloqueados por defecto.
- [x] Guardado atómico de snapshots de jugador, recompensas pendientes y journal.
- [x] Archivos de recuperación corruptos o no escribibles: se conservan, se informa el error y se bloquean nuevos eventos.
- [x] Protección de arenas contra fuego, fluidos, crecimiento, pistones, explosiones y cambios de bloques por entidades.
- [x] Cierre de SQLite endurecido para evitar cerrar la conexión mientras una tarea la utiliza.
- [x] SQLite JDBC actualizado a 3.54.1.0.
- [x] Workflow CI con permisos de lectura por defecto; solo el job de publicación recibe permiso de escritura.
- [x] Suite JUnit implementada para reglas críticas: rutas de datos, nombres de arena, horarios, rangos numéricos y bloqueo de horarios programados.
- [x] GitHub Actions run #128 aprobado sobre la candidata integrada: Java 21, `mvn clean verify`, 5 tests JUnit (0 fallos), validación del JAR y artefacto publicado.
- [x] Rutas SQLite confinadas a la carpeta del plugin.
- [x] `arenas.yml` corrupto, vacío o sobredimensionado se conserva y bloquea la recuperación; no se sobrescribe con una lista vacía.
- [x] Eventos automáticos y control de hora/clima desactivados por defecto.
- [x] La migración desde config-version 2 desarma una sola vez eventos automáticos y control horario/climático, preservando sus valores previos en `_migration`.
- [x] Los horarios fijos obedecen el interruptor maestro `events.enabled`; si falta la clave, los eventos automáticos permanecen desarmados.
- [x] Los límites de arena cargados desde YAML se validan antes de recorrer bloques: coordenadas finitas, rangos X/Z seguros y altura válida del mundo.
- [x] Block Party recorre el suelo sin construir una lista completa y elige el bloque objetivo con reservoir sampling.

La compilación, los cinco tests unitarios y las comprobaciones del JAR pasaron en GitHub Actions sobre Java 21. Estas comprobaciones validan reglas puras y empaquetado, pero no sustituyen pruebas dentro de un servidor Paper real. Esta versión es una candidata de preproducción: debe pasar primero por una beta controlada, con copia de seguridad completa del servidor y del mundo de arenas. No se debe anunciar como release estable hasta completar las pruebas de aceptación.

## Instalación
1. Usa Paper 1.21.11 y Java 21.
2. **Migración de mapas:** vuelve a guardar los snapshots de todas las arenas con `reset-map: true` desde Administración antes de habilitarlas. Se corrigió el límite máximo exclusivo de las regiones; los snapshots antiguos se rechazan deliberadamente para no restaurar bloques fuera de la arena.
3. Descarga `SourceGames-1.4.4.jar` del artefacto de GitHub Actions correspondiente al commit validado del PR de preproducción. No uses assets de Releases anteriores.
4. Copia el JAR a `plugins/` y arranca el servidor.
5. Comprueba que la consola muestre `SourceGames 1.4.4 habilitado` sin excepciones del plugin.
6. Vault es opcional para dinero; PlaceholderAPI es opcional para placeholders.
7. En `/games admin`, configura el lobby general, crea arenas y pulsa **Verificar arena** antes de habilitarlas.
8. Los eventos automáticos y el control horario/climático están desactivados por defecto. Activa `Eventos → Automático` solo después de completar la lista de verificación. Los horarios fijos tampoco se ejecutan mientras `events.enabled` esté desactivado.

## Pruebas de aceptación para preproducción

### Funciones
- [ ] Abrir `/games` y navegar todas las opciones del menú.
- [ ] Abrir el catálogo de modalidades, probar `/games play <minijuego>` y confirmar que solo se inicia si hay una arena lista y no existe otro evento.
- [ ] Verificar permisos de `/games play` y que los modos desactivados o sin arena no puedan iniciar inscripciones.
- [ ] Verificar que un jugador normal no puede abrir Administración ni ejecutar comandos administrativos.
- [ ] Crear y verificar una arena por cada modalidad que se vaya a habilitar.
- [ ] Probar inscripción, salida, cuenta regresiva, cancelación, inicio manual y evento automático.
- [ ] Probar Sumo, Knockback, Boxing, Parkour, Dropper, TNT Run, Spleef y Block Party.

### Estado del jugador
- [ ] Entrar con inventario, armadura, mano secundaria, ranura seleccionada, experiencia, efectos, hambre, vida y modo personalizados.
- [ ] Completar y cancelar una partida; comprobar que se restaura el estado y el destino configurado.
- [ ] Desconectarse durante inscripción y partida; volver y comprobar la recuperación.
- [ ] Reiniciar el servidor durante una partida; comprobar recuperación de jugador y bloques.
- [ ] Probar recompensas con inventario lleno y con el jugador desconectado.

### Seguridad
- [ ] Probar `/home`, `/warp`, `/spawn`, `/tp`, perlas y portales durante una partida.
- [ ] Probar cubos, cofres, yunques, mesas, camas, marcos, soportes de armadura y explosiones.
- [ ] Confirmar que jugadores sin permiso no pueden editar arenas ni ejecutar comandos de administración.
- [ ] Confirmar que arenas incompletas, sucias o en regeneración no admiten partidas.

### Persistencia, mapas y rendimiento
- [ ] Guardar y restaurar mapas de TNT Run, Spleef y Block Party.
- [ ] Cambiar los límites tras guardar un mapa; el snapshot anterior debe rechazarse.
- [ ] Confirmar que estadísticas y récords sobreviven al reinicio.
- [ ] Simular cierre inesperado y comprobar que el journal se restaura antes que los mapas.
- [ ] Probar la concurrencia esperada y observar TPS/MSPT, memoria, consola y tiempos de regeneración.
- [ ] Revisar `plugins/SourceGames/logs/` y `plugins/SourceGames/backups/`.

## Comportamiento seguro y limitaciones
- Si `data/arenas.yml` está vacío, corrupto o supera 8 MiB, se conserva sin sobrescribir y se bloquean los eventos hasta restaurar una copia válida. Tras reparar el archivo, reinicia el servidor para repetir la validación.
- `stats.database-file` solo admite rutas relativas dentro de `plugins/SourceGames/`; rutas absolutas y recorridos `..` se rechazan.
- Si `data/pending-blocks.yml`, `data/pending.yml` o `data/pending-rewards.yml` está corrupto o no se puede escribir, SourceGames conserva los datos, bloquea nuevos eventos y registra el error. No borres esos archivos: respáldalos y revisa la consola antes de intervenir.
- Si un mundo referenciado por el journal no está cargado, la recuperación reintenta cada 10 segundos. Mientras tanto, no se inician eventos ni se regeneran mapas que puedan pisar esos cambios.
- Los comandos de recompensa se ejecutan como jugador si no se indica `as`. Usa `as: console` explícitamente solo cuando sea imprescindible; esos comandos tienen permisos de consola y deben ser de confianza.
- La entrega de recompensas pendientes es de tipo *al menos una vez*: un cierre abrupto en el instante entre la entrega y el borrado de la cola podría repetir una recompensa no idempotente. No uses comandos de recompensa que no toleren repetición si necesitas garantías de una sola ejecución.
- Las estadísticas no incluyen protección contra farming con cuentas alternas.
- Guardar snapshots de mapas, capturar los cambios del journal y comenzar su recuperación usan acceso al mundo en el hilo principal. El límite está fijado en 300.000 bloques; aun así, realiza guardados y pruebas de restauración en horas de baja actividad y vigila MSPT.

## Criterio de salida de preproducción
No abrir los eventos a toda la comunidad ni crear una Release estable hasta completar las pruebas críticas de estado del jugador, desconexión, reinicio, recompensas, mapas y permisos. Mantén copia de `plugins/SourceGames/` y del mundo de arenas antes de probar. Si aparece una excepción, deja `events.enabled: false`, conserva los logs, `data/` y el journal y comparte el stack trace. No elimines archivos `pending*.yml` ni `arenas.yml` corruptos: primero realiza una copia y analiza su contenido.
