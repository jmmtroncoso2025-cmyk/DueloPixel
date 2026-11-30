# DueloPixel - actualización JVM 25

## Cambios
- Menú con acceso a **JUGAR** y **MODO ARCADE**.
- Modo Arcade: puntuación por victoria (1.000 + vida restante x 10), contador de victorias y récord persistente.
- Música de fondo chiptune para menú y combate.
- Efectos de sonido diferenciados por personaje (Jason, Duck Dodger, Springtrap y Anya): caminar/correr, salto, ataque, recibir golpe, defensa, especial y K.O.
- Preferencias para activar/desactivar música y efectos.
- Se conserva el flujo de selección de personajes, escenarios y combate.

## Android Studio / JVM 25
1. Instala un JDK 25.
2. En Android Studio abre Settings > Build, Execution, Deployment > Build Tools > Gradle.
3. En **Gradle JDK**, selecciona JDK 25.
4. Abre este proyecto desde la carpeta raíz `DueloPixel` y sincroniza Gradle.
5. Si Android Studio solicita instalar el Android SDK Platform requerido por el proyecto, acepta la instalación.

La distribución configurada en `gradle/wrapper/gradle-wrapper.properties` es Gradle 9.1 y el proyecto usa Android Gradle Plugin 9.0.1. El JDK que ejecuta Gradle puede ser 25; el bytecode de las aplicaciones se mantiene en Java 17 para compatibilidad con Android/AGP.

## Nota de alcance del modo Arcade
Esta entrega añade una modalidad Arcade de puntuación y récord para cada combate. La progresión de una torre de rivales consecutivos / jefes finales no forma parte de esta versión.
