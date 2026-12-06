# SourceGames 1.4.2 — Validación previa a la beta pública

## Estado de validación automatizada
- [x] Compilación Maven con Java 21 en GitHub Actions.
- [x] Empaquetado del JAR y comprobación de `plugin.yml`, clase principal, driver SQLite y recursos esenciales.
- [x] Pull Request con endurecimiento de recuperación de jugadores y validación de snapshots de mapas.

La compilación correcta demuestra que el código compila y que los recursos esenciales están dentro del JAR. **No demuestra** que todos los flujos funcionen en un servidor real. La beta debe comenzar en un servidor de pruebas o una copia del servidor, con backup previo.

## Instalación
1. Usa Paper 1.21.11 y Java 21.
2. Descarga `SourceGames-1.4.2.jar` de la Release o extrae el JAR del artefacto de GitHub Actions.
3. Copia el JAR a `plugins/` y arranca el servidor.
4. Comprueba que la consola muestre `SourceGames 1.4.2 habilitado` y que no haya excepciones asociadas al plugin.
5. Vault es opcional para dinero; PlaceholderAPI es opcional para placeholders.
6. En `/games admin`, configura el lobby general, crea arenas y pulsa **Verificar arena** antes de habilitarlas.

## Pruebas recomendadas antes de abrir a todos

### Flujo básico
- [ ] Abrir `/games` y navegar todas las opciones del menú.
- [ ] Abrir `/games admin` con OP y comprobar que un jugador normal no puede abrirlo ni ejecutar sus acciones.
- [ ] Crear una arena por cada modalidad habilitada, verificarla y comenzar una partida manual.
- [ ] Probar inscripción, salida, cuenta regresiva, cancelación y evento automático.
- [ ] Probar los ocho modos: Sumo, Knockback, Boxing, Parkour, Dropper, TNT Run, Spleef y Block Party.

### Integridad del jugador
- [ ] Entrar con inventario, armadura, mano secundaria, barra rápida, experiencia, efectos, hambre, vida y modo de juego personalizados.
- [ ] Completar y cancelar una partida; verificar que se restaura el estado original y la ubicación configurada.
- [ ] Desconectarse durante inscripción y durante una partida; volver y verificar la recuperación.
- [ ] Reiniciar el servidor durante una partida y comprobar recuperación de jugadores y bloques.
- [ ] Probar una recompensa con inventario lleno y otra con jugador desconectado.

### Seguridad
- [ ] Probar `/home`, `/warp`, `/spawn`, `/tp`, perlas y portales durante la partida.
- [ ] Probar cubos, cofres, yunques, mesas, camas, marcos, soportes de armadura y explosiones en las arenas.
- [ ] Confirmar que los jugadores no pueden editar arenas ni usar `/games admin` sin `sourcegames.admin`.
- [ ] Verificar que un jugador no puede entrar a una arena incompleta o que está regenerándose.

### Mapas, persistencia y rendimiento
- [ ] Guardar y restaurar mapas de TNT Run, Spleef y Block Party.
- [ ] Cambiar límites después de guardar un mapa: la copia anterior debe rechazarse y la arena no debe jugarse hasta guardar de nuevo.
- [ ] Confirmar que estadísticas y récords sobreviven al reinicio.
- [ ] Probar con la concurrencia esperada del servidor y observar TPS/MSPT, memoria y consola.
- [ ] Revisar `plugins/SourceGames/logs/` y `plugins/SourceGames/backups/`.

## Criterio de salida de beta
Abrir el evento a toda la comunidad solo después de completar los flujos críticos: inventario/experiencia, desconexión, reinicio, recompensas, mapas y permisos. Mantén una copia de `plugins/SourceGames/` y del mundo de arenas antes de la primera prueba. Si aparece una excepción, desactiva `events.enabled`, conserva los logs y reporta el stack trace.

## Limitaciones conocidas
- Las estadísticas no incluyen protección contra farming con cuentas alternas.
- Los comandos de recompensa configurados como `as: console` se ejecutan con permisos de consola; configura únicamente comandos de confianza.
- La regeneración de mapas presupone que el mundo de la arena está cargado y que el mapa guardado corresponde exactamente a sus límites.
