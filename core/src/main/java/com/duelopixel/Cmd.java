package com.duelopixel;

/** Ordenes de un luchador en este fotograma (las genera el jugador tactil o el bot). */
public class Cmd {
    public float moveX;                    // -1..1
    public boolean down, jump, attack, special;   // recién presionados

    public void clear() {
        moveX = 0f;
        down = jump = attack = special = false;
    }
}
