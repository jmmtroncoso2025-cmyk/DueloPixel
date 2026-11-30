package com.duelopixel;

import java.util.Random;

/** Inteligencia del bot: se acerca, ataca, se cubre, retrocede o salta según la dificultad seleccionada. */
public class BotBrain {
    private enum Mode { APPROACH, ATTACK, RETREAT, GUARD, HOP }

    private final Fighter me, foe;
    private final Random rnd = new Random();
    private Mode mode = Mode.APPROACH;
    private float modeT, atkCd = 1.0f;
    private boolean fireAttack, fireJump;

    public BotBrain(Fighter me, Fighter foe) {
        this.me = me;
        this.foe = foe;
    }

    public void reset() {
        mode = Mode.APPROACH;
        modeT = 0f;
        atkCd = 1.0f;
        fireAttack = fireJump = false;
    }

    public void update(float dt, Cmd c, int difficulty) {
        c.clear();
        if (me.state == Fighter.State.DEAD || foe.state == Fighter.State.DEAD) return;
        atkCd -= dt;
        modeT -= dt;

        float dx = foe.x - me.x;
        float dist = Math.abs(dx);
        float dir = dx >= 0f ? 1f : -1f;
        float range = me.cd.reach + foe.cd.bodyW * 0.45f;

        // Si el oponente está tirado en el suelo (DOWN), el bot se acerca y espera a que se levante
        if (foe.state == Fighter.State.DOWN) {
            c.moveX = dir;
            if (dist <= range * 0.9f) {
                c.down = true;
            }
            return;
        }

        // ATAQUE ESPECIAL: de lejos (proyectil) o de cerca; mas seguido cuanto mas dificil
        if (me.canUseSpecial() && foe.canBeStruck()) {
            float p = difficulty == 0 ? 0.25f : difficulty == 2 ? 1.1f : 0.55f;   // veces por segundo
            p *= dist > range * 1.3f ? 1.6f : dist < range * 0.6f ? 0.7f : 1f;
            if (rnd.nextFloat() < p * dt) {
                c.special = true;
                c.moveX = dir * 0.6f;
                return;
            }
        }

        // En dificultad DIFÍCIL (2), reaccionar instantáneamente a los ataques del jugador
        if (difficulty == 2 && foe.state == Fighter.State.ATTACK && dist <= range * 1.15f) {
            if (rnd.nextFloat() < 0.75f) {
                c.down = true; // Bloqueo de guardia
            }
            if (atkCd <= 0.1f) {
                fireAttack = true; // Contraataque veloz
            }
            c.moveX = dir;
            return;
        }

        if (modeT <= 0f) pick(dist, range, difficulty);

        switch (mode) {
            case APPROACH:
                c.moveX = dir;
                if (dist <= range * 0.85f) modeT = 0f;
                break;
            case RETREAT:
                c.moveX = -dir;
                if (me.x < me.minX + 40f || me.x > me.maxX - 40f) modeT = 0f;
                break;
            case GUARD:
                c.down = true;
                break;
            case HOP:
                c.moveX = dir;
                break;
            default:
                break;
        }

        if (fireAttack) {
            fireAttack = false;
            c.attack = true;
            c.moveX = dir * 0.6f;
            float cdBase = difficulty == 0 ? 1.5f : difficulty == 2 ? 0.05f : 0.60f;
            atkCd = cdBase + rnd.nextFloat() * (difficulty == 0 ? 0.90f : difficulty == 2 ? 0.15f : 0.50f);
        }
        if (fireJump) {
            fireJump = false;
            c.jump = true;
        }
    }

    private void pick(float dist, float range, int difficulty) {
        float r = rnd.nextFloat();

        if (difficulty == 2) { // DIFÍCIL: Ultra implacable, persecución activa y ataques constantes
            modeT = 0.02f + rnd.nextFloat() * 0.05f;
            if (dist > range * 0.85f) {
                if (r < 0.22f && dist > range * 1.4f) {
                    mode = Mode.HOP;
                    fireJump = true;
                } else {
                    mode = Mode.APPROACH;
                }
            } else if (atkCd <= 0f) {
                mode = Mode.APPROACH;
                fireAttack = true;
            } else if (r < 0.15f) {
                mode = Mode.GUARD;
            } else {
                mode = Mode.APPROACH;
            }
            return;
        }

        // NORMAL (1) y FÁCIL (0)
        float reactionT = difficulty == 0 ? (0.40f + rnd.nextFloat() * 0.45f) : (0.18f + rnd.nextFloat() * 0.25f);
        float guardChance = difficulty == 0 ? 0.10f : 0.32f;

        if (dist > range * 0.85f) {
            if (r < 0.10f) {
                mode = Mode.HOP;
                fireJump = true;
            } else {
                mode = Mode.APPROACH;
            }
            modeT = reactionT;
        } else if (foe.state == Fighter.State.ATTACK && r < guardChance) {
            mode = Mode.GUARD;
            modeT = 0.35f;
        } else if (atkCd <= 0f && r < (difficulty == 0 ? 0.50f : 0.70f)) {
            mode = Mode.APPROACH;
            fireAttack = true;
            modeT = reactionT;
        } else if (r < 0.85f) {
            mode = Mode.RETREAT;
            modeT = reactionT;
        } else {
            mode = Mode.GUARD;
            modeT = reactionT;
        }
    }
}
