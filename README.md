# MeliUtils

Mod de utilidades para Minecraft **1.20.1 · Forge 47.4.10** (Java 17).

Requiere el mod [MeliCore](../MeliCore) **en el servidor**. Sin MeliCore, MeliUtils queda desactivado.

## Instalacion
| Mod | Servidor | Clientes |
|---|---|---|
| MeliUtils | si | **si (obligatorio para entrar)** |
| MeliCore | si | no |

Servidor y clientes deben tener la misma version de MeliUtils.

## Comandos (OP nivel 2) — todos son `/meliutils ...`
- `ragelock on|off <@a | @s | nick>`: el jugador sigue pudiendo usar Escape, pero el boton de **desconexion** del menu de pausa
  queda deshabilitado y **Alt+F4 / cerrar la ventana** no funciona. Se mantiene aunque se desconecte y vuelva a entrar.
- `ragelock list`: quien tiene ragelock.
- `window on|off`: **tu** (cada admin para si mismo) activas o desactivas los avisos en el chat cuando un jugador sale o vuelve a la ventana del juego. Solo los ven OPs.
- `scan <@a | @s | nick>`: repite la verificacion anti-cliente y te dice el resultado en el chat (limpio o detectado).
- `keywords`: palabras bloqueadas en uso.
- `mods <nick>`: muestra en el chat los mods del jugador (nombre del jar -> ids).

## Texto "Estas en otra ventana"
Siempre activo para todos los jugadores: mientras la ventana del juego no tiene el foco, se dibuja ese texto en una esquina de la pantalla (sin actionbar).
La esquina se configura para todos en `config/meliutils-common.toml`: `window.textPosition` = `bottom_left`, `bottom_right`, `top_left` o `top_right`.
Si editas el archivo con el server encendido, se aplica al instante.

## Verificacion anti-cliente (scan)
Al entrar, el servidor pide al cliente una revision: mods cargados, archivos de la instancia, contenido de los jars de `mods/`,
argumentos de Java, classpath, hilos y clases en ejecucion. Si encuentra algo o no responde a tiempo, expulsa y avisa a los OPs.
Configuracion: `anticheat.blockedKeywords`, `anticheat.timeoutSeconds`, `anticheat.enabled`. Es de mejor esfuerzo.

## Compilar
Con Java 17 y Gradle 8.x:

    gradle build

El jar queda en `build/libs/`. En GitHub se compila solo con cada push (pestana **Actions** -> descargar el artefacto).
