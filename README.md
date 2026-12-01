# SourceGames

Sistema de eventos automáticos y minijuegos para servidores Paper 1.21.11.

## Requisitos
- Java 21
- Paper 1.21.11
- Opcionales: Vault, PlaceholderAPI

## Minijuegos (v1)
- PvP: Sumo, Knockback FFA, Boxing
- Parkour: Parkour Race, Dropper
- Arcade/Supervivencia: TNT Run, Spleef, Block Party

## Compilar
```
mvn clean package
```
El JAR se genera en `target/`.

## Configuración
- `config.yml`: intervalos, probabilidades, inscripción y ajustes generales.
- `messages.yml`: textos en MiniMessage.
- `menu.yml`: menús y botones.
- `sounds.yml`: sonidos centralizados.
- `cosmetics.yml`: gradientes, iconos, cabezas y temática.
- `rewards.yml`: recompensas.
- `arenas.yml`: arenas (también gestionables desde `/games admin`).
- `games/*.yml`: configuración individual de cada minijuego.

## Comandos
- `/games` — menú principal
- `/games join` / `/games leave`
- `/games profile` / `/games top`
- `/games admin` — administración (permiso `sourcegames.admin`)

## Releases
Crear una etiqueta `v*` (por ejemplo `v1.0.0`) y hacer push; GitHub Actions compila el JAR y crea el Release automáticamente. También puede ejecutarse manualmente desde la pestaña Actions.

## Estado
Versión 1.0.0. Revisión estática únicamente: pendiente de compilación y pruebas en servidor.
