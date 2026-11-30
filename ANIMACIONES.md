# Animaciones por personaje (`assets/characters/<id>/`)

Cada carpeta lleva `frame_01.png`, `frame_02.png`... recortados al contorno del sprite (fondo transparente), mirando a la derecha.

- **Pivote:** borde inferior de cada cuadro (los pies tocan el suelo) y, en horizontal, el centro de la cabeza (lo calcula `CharacterData.headCenter`), así que los cuadros pueden tener tamaños distintos.
- **Escala:** se dibujan a 0,5x (`CharacterData.SCALE`). Cada hoja se normalizó al tamaño de cabeza de su IDLE, y el IDLE a la altura que ya tenía el personaje (Jason 344 px, Springtrap 326, Anya 318, Duck Dodger 291).
- Las animaciones que faltan en un personaje caen a otra: sin 8_DEFEND usa 5_CROUCH, sin 10_ATTACK2 usa 6_ATTACK, sin 11_WIN se queda en idle.

| Carpeta | Estado del juego | Cuadros (jason / springtrap / duckdodger / anya) | Tiempo y FPS |
|---|---|---|---|
| `1_IDLE` | Idle | 4 / 4 / 4 / 4 | 0.18 s por cuadro (5,6 FPS), en bucle |
| `2_WALK` | Walk | 6 / 6 / 6 / 6 | 0.12 s (8,3 FPS), en bucle |
| `3_RUN` | Run | 6 / 6 / 6 / 6 | 0.08 s (12,5 FPS), en bucle; se activa tras 0,6 s caminando |
| `4_JUMP_FALL` | Jump Start / In-Air / Fall / Land | 5 / 5 / 5 / 5 | cuadros 1-4 según la velocidad vertical (el 1.º dura 0,07 s); el 5.º es el aterrizaje (0,10 s al tocar el suelo) |
| `5_CROUCH` | Crouch (hitbox al agacharse) | 3 / 3 / 3 / 3 | 0,08 s por cuadro; se queda en el último. Solo se ve si el personaje no tiene 8_DEFEND |
| `6_ATTACK` | Attack 1 | 6 / 6 / 5 / 6 | 0,07 s (14,3 FPS); hacen daño los cuadros 3 y 4 |
| `7_DAMAGE_DIE` | Hurt (cuadros 1-2) / Knockdown y Death (resto) | 6 / 6 / 6 / 6 | Hurt 0,28 s; caída y muerte 0,12 s por cuadro (8,3 FPS); al levantarse se reproduce al revés en 0,45 s |
| `8_DEFEND` | Defense / Block (al agacharse o botón DEF) | 4 / 3 / 3 / 3 | intro 0,05 s por cuadro, guardia alterna cada 0,30 s, el ÚLTIMO cuadro es el destello al bloquear un golpe |
| `9_SPECIAL` | Special | 5 / 5 / 6 / 5 | 0,08-0,11 s por cuadro según special.txt; el proyectil sale en el cuadro "fire" |
| `10_ATTACK2` | Attack 2 = ataque en el aire | 4 / 4 / 4 / 4 | 0,07 s (14,3 FPS); se usa si atacas mientras saltas |
| `11_WIN` | Victory | – / 4 / 4 / 4 | 0,15 s por cuadro (6,7 FPS), en bucle; lo hace el ganador al terminar la pelea (Jason no tiene) |
| `12_PREP` | Postura con machete (solo Jason) | 3 / – / – / – | extra, todavía sin usar en el código |

## Tamaño del primer cuadro de cada animación (px del archivo)

**jason**: 1_IDLE 213x352; 2_WALK 207x359; 3_RUN 207x359; 4_JUMP_FALL 214x334; 5_CROUCH 226x394; 6_ATTACK 296x428; 7_DAMAGE_DIE 254x319; 8_DEFEND 229x344; 9_SPECIAL 326x416; 10_ATTACK2 303x407; 12_PREP 226x358

**springtrap**: 1_IDLE 182x326; 2_WALK 176x326; 3_RUN 175x324; 4_JUMP_FALL 177x286; 5_CROUCH 183x326; 6_ATTACK 214x311; 7_DAMAGE_DIE 169x293; 8_DEFEND 182x326; 9_SPECIAL 180x309; 10_ATTACK2 182x249; 11_WIN 194x322

**duckdodger**: 1_IDLE 164x284; 2_WALK 143x278; 3_RUN 169x269; 4_JUMP_FALL 175x254; 5_CROUCH 179x278; 6_ATTACK 183x249; 7_DAMAGE_DIE 204x277; 8_DEFEND 179x278; 9_SPECIAL 198x259; 10_ATTACK2 146x286; 11_WIN 174x278

**anya**: 1_IDLE 181x321; 2_WALK 181x325; 3_RUN 181x331; 4_JUMP_FALL 197x335; 5_CROUCH 182x318; 6_ATTACK 181x318; 7_DAMAGE_DIE 181x318; 8_DEFEND 182x318; 9_SPECIAL 259x380; 10_ATTACK2 174x290; 11_WIN 181x321

## Ataque especial

Cada personaje define `special.txt` (fire = cuadro de disparo contando desde 0, frame = segundos por cuadro, damage, speed, cooldown) y `proj.png` (proyectil).
- **jason:** lanza su machete (5 cuadros, dispara en el 4.º).
- **springtrap:** lanza un cuchillo (5 cuadros, dispara en el 3.º; `impact.png` son las chispas al golpear).
- **duckdodger:** pistola ACME, bola de energía (6 cuadros, dispara en el 3.º).
- **anya:** invoca a Loid, que dispara (5 cuadros, dispara en el 3.º; `proj.png` es el de la versión anterior).

## Cómo se generaron

Las hojas originales están en `personajes.zip` (una hoja = una animación). `tools/split_sheets.py` define qué hoja es cada animación (`PLAN`) y las recorta; `tools/build_new.py` las escala e instala. Desde la raíz del proyecto, con la carpeta `personajes/` al lado: `python3 tools/build_new.py`.
