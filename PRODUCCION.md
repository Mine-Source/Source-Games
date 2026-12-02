# SourceGames 1.0.6 — Lista antes de publicar en producción

El código se revisó estáticamente. Antes de abrirlo a jugadores, prueba esto en un servidor de pruebas con Paper 1.21.11.

## Compilación
- [ ] `mvn clean package` sin errores (o el workflow de GitHub en verde).
- [ ] La consola no muestra errores ni advertencias al arrancar.

## Pérdida de objetos
- [ ] Desconectarse en inscripciones, en cuenta regresiva y en partida; volver a entrar y comprobar el inventario original.
- [ ] Reiniciar el servidor en plena partida; comprobar que el inventario se restaura al volver.
- [ ] Ganar un premio con objetos estando desconectado; al volver deben aparecer.
- [ ] Recargar la configuración con `/games admin reload` durante una partida (no debe tocar la arena en uso).

## Ventajas y vulnerabilidades
- [ ] Dentro de una arena: no abrir cofres, cofres de ender, mesas ni yunques; no usar camas.
- [ ] No poner agua ni lava con cubo; no colgar cuadros ni colocar soportes de armadura.
- [ ] Probar `/home`, `/warp`, `/spawn` y `/tp` durante una partida: deben estar bloqueados.
- [ ] Perlas de ender hacia afuera de la arena: deben estar bloqueadas.
- [ ] En el lobby: nadie recibe daño, ni pierde hambre, ni tira objetos; una caída devuelve al lobby.

## Rendimiento
- [ ] Con 20 jugadores conectados y un evento activo, el TPS se mantiene en 20 (`/tps` o un perfilador).
- [ ] Hologramas: se ven y se actualizan; no se duplican al reiniciar.

## Límites conocidos
- Las estadísticas se pueden manipular con cuentas alternas. Si importa, usa solo cuentas verificadas.
- El fuego que se propaga por sí solo no está cubierto; solo se bloquea el que enciende un jugador o una entidad dentro de la arena.
- Los comandos de la consola pueden mover jugadores; es intencional.
