package com.duelopixel;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

/** Un luchador (jugador o bot): fisica, estados, animacion y dibujo. */
public class Fighter {
    public enum State { IDLE, WALK, RUN, JUMP, CROUCH, ATTACK, HURT, DOWN, GETUP, SPECIAL, DEAD }

    public static final int MAX_HP = 100;
    static final float GRAVITY = -2800f, JUMP_V = 1120f, WALK = 250f, RUN = 400f;
    static final float ATK_FRAME = 0.07f, HURT_TIME = 0.28f;
    /** Golpes seguidos (sin cubrirse) que tumban al personaje. */
    static final int HITS_TO_KNOCKDOWN = 3;
    /** Si pasa este tiempo sin recibir golpes, la cuenta de golpes se reinicia. */
    static final float COMBO_WINDOW = 2.0f;
    /** Tiempo total tirado en el piso y tiempo que tarda en levantarse. */
    static final float DOWN_TIME = 1.2f, GETUP_TIME = 0.45f;
    private static final Cmd EMPTY = new Cmd();

    public final CharacterData cd;
    public final String name;
    private final float groundY;

    public float x, y, vx, vy, minX, maxX;
    public int facing = 1;
    public boolean onGround = true;
    public int jumpsLeft = 2;
    public int hp = MAX_HP;
    public State state = State.IDLE;
    public float stateTime;

    /** Proyectil recién disparado. */
    public Projectile shot;
    /** Segundos que faltan para poder usar otra vez el ataque especial. */
    public float specialCd;
    private boolean hitDone, specialFired;
    private float runHold, jumpBuf, atkBuf, specialBuf, flash, comboT, blockT, landT;
    /** true si el golpe en curso se lanzo en el aire (usa la animacion 10_ATTACK2). */
    private boolean airAtk;
    /** El ganador festeja (11_WIN) cuando termina la pelea. */
    public boolean celebrate;
    private int comboHits;

    public Fighter(Roster.Entry e, CharacterData cd, float groundY) {
        this.name = e.name;
        this.cd = cd;
        this.groundY = groundY;
    }

    public void reset(float x, int facing) {
        this.x = x;
        this.y = groundY;
        vx = vy = 0f;
        this.facing = facing;
        onGround = true;
        jumpsLeft = 2;
        hp = MAX_HP;
        state = State.IDLE;
        stateTime = 0f;
        hitDone = false;
        runHold = jumpBuf = atkBuf = specialBuf = flash = comboT = blockT = landT = 0f;
        airAtk = false;
        celebrate = false;
        comboHits = 0;
        specialCd = 0f;
        specialFired = false;
        shot = null;
    }

    public CharacterData activeCd() {
        return cd;
    }

    private void setState(State s) {
        if (state != s) {
            state = s;
            stateTime = 0f;
        }
    }

    public float attackDuration() {
        CharacterData curr = activeCd();
        return (airAtk ? curr.airAttack.size : curr.attack.size) * ATK_FRAME + 0.10f;
    }

    public void update(float dt, Cmd c, Fighter foe) {
        if (c == null) c = EMPTY;
        stateTime += dt;
        flash = Math.max(0f, flash - dt);
        jumpBuf = Math.max(0f, jumpBuf - dt);
        atkBuf = Math.max(0f, atkBuf - dt);
        specialBuf = Math.max(0f, specialBuf - dt);
        blockT = Math.max(0f, blockT - dt);
        landT = Math.max(0f, landT - dt);
        specialCd = Math.max(0f, specialCd - dt);

        if (comboHits > 0) {
            comboT -= dt;
            if (comboT <= 0f) comboHits = 0;
        }
        if (c.jump) jumpBuf = 0.15f;
        if (c.attack) atkBuf = 0.15f;
        if (c.special) specialBuf = 0.15f;

        switch (state) {
            case DEAD:
                vx *= Math.max(0f, 1f - 5f * dt);
                break;
            case HURT:
                vx *= Math.max(0f, 1f - 6f * dt);
                if (stateTime >= HURT_TIME) setState(onGround ? State.IDLE : State.JUMP);
                break;
            case DOWN:     // tirado en el piso; queda quieto hasta levantarse
                if (onGround) vx *= Math.max(0f, 1f - 7f * dt);
                if (onGround && stateTime >= DOWN_TIME) setState(State.GETUP);
                break;
            case GETUP:    // se levanta
                vx *= Math.max(0f, 1f - 8f * dt);
                if (stateTime >= GETUP_TIME) setState(State.IDLE);
                break;
            case SPECIAL:   // ataque especial
                CharacterData curr = activeCd();
                if (!specialFired && stateTime >= curr.spec.fire * curr.spec.frameTime) fireSpecial();
                if (stateTime >= curr.special.size * curr.spec.frameTime + 0.14f) {
                    setState(onGround ? State.IDLE : State.JUMP);
                } else if (onGround) {
                    float t0 = curr.spec.fire * curr.spec.frameTime;
                    vx = curr.spec.dash > 0f && stateTime >= t0 && stateTime < t0 + 3f * curr.spec.frameTime
                            ? facing * curr.spec.dash : 0f;
                }
                break;
            case ATTACK:
                if (stateTime >= attackDuration()) {
                    setState(onGround ? State.IDLE : State.JUMP);
                } else if (onGround) {
                    vx = stateTime < ATK_FRAME * 3f ? facing * 80f : 0f;
                }
                break;
            default:
                control(dt, c, foe);
        }

        x += vx * dt;
        if (!onGround) {
            vy += GRAVITY * dt;
            y += vy * dt;
            if (y <= groundY && vy <= 0f) {
                y = groundY;
                vy = 0f;
                onGround = true;
                jumpsLeft = 2;
                if (state == State.JUMP) {
                    setState(State.IDLE);
                    landT = 0.10f;      // cuadro de aterrizaje (5.º de 4_JUMP_FALL)
                }
            }
        }
        if (x < minX) x = minX;
        if (x > maxX) x = maxX;
    }

    private void control(float dt, Cmd c, Fighter foe) {
        float mx = Math.abs(c.moveX) > 0.25f ? c.moveX : 0f;

        if (specialBuf > 0f && onGround && activeCd().hasSpecial && specialCd <= 0f) {   // ATAQUE ESPECIAL
            if (mx != 0f) facing = mx > 0f ? 1 : -1;
            else if (foe != null) facing = foe.x >= x ? 1 : -1;
            specialBuf = 0f;
            atkBuf = 0f;
            specialFired = false;
            specialCd = activeCd().spec.cooldown;
            setState(State.SPECIAL);
            vx = 0f;
            return;
        }
        if (atkBuf > 0f) {          // ATAQUE NORMAL
            if (mx != 0f) facing = mx > 0f ? 1 : -1;
            else if (foe != null) facing = foe.x >= x ? 1 : -1;
            atkBuf = 0f;
            hitDone = false;
            airAtk = !onGround;
            setState(State.ATTACK);
            if (onGround) vx = 0f;     // en el aire conserva el impulso del salto
            return;
        }
        if (jumpBuf > 0f) {
            if (onGround) {                                    // SALTAR
                jumpBuf = 0f;
                vy = JUMP_V;
                onGround = false;
                jumpsLeft = 1;
                setState(State.JUMP);
            } else if (jumpsLeft > 0) {                        // DOBLE SALTO EN EL AIRE
                jumpBuf = 0f;
                vy = JUMP_V * 0.92f;
                jumpsLeft--;
                setState(State.JUMP);
                stateTime = 0f;
            }
        }
        if (onGround) {
            if (c.down) {                                       // AGACHARSE / DEFENSA
                vx = 0f;
                runHold = 0f;
                setState(State.CROUCH);
            } else if (mx != 0f) {                              // CAMINAR / CORRER
                facing = mx > 0f ? 1 : -1;
                runHold += dt;
                boolean run = runHold > 0.6f;
                vx = facing * (run ? RUN : WALK);
                setState(run ? State.RUN : State.WALK);
            } else {                                            // QUIETO: mira al rival
                runHold = 0f;
                vx = 0f;
                if (foe != null) facing = foe.x >= x ? 1 : -1;
                setState(State.IDLE);
            }
        } else {                                                // EN EL AIRE
            if (mx != 0f) {
                facing = mx > 0f ? 1 : -1;
                vx = facing * WALK;
            } else {
                vx *= 0.98f;
            }
        }
    }

    private void fireSpecial() {
        specialFired = true;
        CharacterData curr = activeCd();
        CharacterData.Frame f = curr.special.get(Math.min(curr.spec.fire, curr.special.size - 1));
        float mx = Math.max((f.tipX - f.anchorX) * curr.scale, curr.bodyW * 0.5f);
        float my = f.tipY * curr.scale;
        shot = new Projectile(this, x + facing * mx, y + my, facing, curr.spec);
    }

    /** true si puede lanzar el especial ahora mismo (lo usa el bot). */
    public boolean canUseSpecial() {
        CharacterData curr = activeCd();
        return curr.hasSpecial && specialCd <= 0f && onGround
                && (state == State.IDLE || state == State.WALK || state == State.RUN || state == State.CROUCH);
    }

    /** 0 = recién usado ... 1 = listo. */
    public float specialReadyFrac() {
        CharacterData curr = activeCd();
        if (!curr.hasSpecial) return 0f;
        return 1f - Math.min(1f, specialCd / curr.spec.cooldown);
    }

    /** dir = direccion del golpe (+1 / -1). */
    public void takeHit(int dir) {
        takeHit(dir, 10);
    }

    /** Golpe con daño propio (proyectiles). Cubrirse (agachado) lo reduce al 30 %. */
    public void takeHit(int dir, int dmg) {
        if (state == State.DEAD || state == State.DOWN || state == State.GETUP) return;
        boolean guard = state == State.CROUCH;
        hp = Math.max(0, hp - (guard ? Math.max(2, dmg * 3 / 10) : dmg));
        flash = 0.12f;
        if (hp == 0) {
            setState(State.DEAD);
            vx = dir * 300f;
            vy = 450f;
            onGround = false;
            return;
        }
        if (guard) {
            vx = dir * 140f;
            blockT = 0.2f;      // destello de la defensa (chispas) al bloquear un golpe
            return;
        }
        comboHits++;
        comboT = COMBO_WINDOW;
        if (comboHits >= HITS_TO_KNOCKDOWN) {   // demasiados golpes seguidos: cae al piso
            comboHits = 0;
            facing = -dir;
            setState(State.DOWN);
            vx = dir * 340f;
            vy = 380f;
            onGround = false;
            return;
        }
        facing = -dir;
        setState(State.HURT);
        vx = dir * 380f;
    }

    /** Un golpe normal puede alcanzarlo (no si ya esta KO, tirado o levantandose). */
    public boolean canBeStruck() {
        return state != State.DEAD && state != State.DOWN && state != State.GETUP;
    }

    public float hurtH() {
        CharacterData curr = activeCd();
        return state == State.CROUCH ? curr.crouchH : (state == State.DEAD || state == State.DOWN) ? 40f : curr.standH;
    }

    public void hurtBox(Rectangle r) {
        CharacterData curr = activeCd();
        boolean lying = state == State.DEAD || state == State.DOWN;
        float w = lying ? Math.max(curr.bodyW, 120f) : curr.bodyW;
        r.set(x - w / 2f, y, w, hurtH());
    }

    /** Devuelve true (y rellena r) solo mientras el arma está "activa" y aún no ha golpeado. */
    public boolean attackBox(Rectangle r) {
        if (state != State.ATTACK || hitDone) return false;
        CharacterData curr = activeCd();
        int n = airAtk ? curr.airAttack.size : curr.attack.size;
        float t0 = CharacterData.atkStart(n) * ATK_FRAME, t1 = (CharacterData.atkEnd(n) + 1) * ATK_FRAME;
        if (stateTime < t0 || stateTime >= t1) return false;
        float x0 = x + facing * curr.bodyW * 0.25f, x1 = x + facing * curr.reach;
        r.set(Math.min(x0, x1), y + 8f, Math.abs(x1 - x0), curr.standH * 0.85f);
        return true;
    }

    public void markHit() {
        hitDone = true;
    }

    private CharacterData.Frame loop(Array<CharacterData.Frame> a, float d) {
        return a.get((int) (stateTime / d) % a.size);
    }

    private CharacterData.Frame frame() {
        CharacterData curr = activeCd();
        switch (state) {
            case WALK:
                return loop(curr.walk, 0.12f);
            case RUN:
                return loop(curr.run, 0.08f);
            case JUMP: {
                int i;
                if (stateTime < 0.07f) i = 0;
                else if (vy > 250f) i = 1;
                else if (vy > -250f) i = 2;
                else i = 3;
                return curr.jump.get(Math.min(i, curr.jump.size - 1));
            }
            case CROUCH:
                if (curr.defendOwn && curr.defend.size >= 3) {
                    // Defensa propia (3 o mas cuadros): entrada (todos menos los 3 ultimos), guardia (los 2 anteultimos,
                    // alternan lento) y destello al bloquear un golpe (el ultimo cuadro)
                    Array<CharacterData.Frame> d = curr.defend;
                    int n = d.size, intro = n - 3;
                    if (blockT > 0f) return d.get(n - 1);
                    if (stateTime < intro * 0.05f) return d.get((int) (stateTime / 0.05f));
                    return d.get(((int) (stateTime / 0.30f)) % 4 == 3 ? n - 2 : n - 3);
                }
                // Defensa propia corta: se repite. Sin defensa propia: se agacha y se queda en el ultimo cuadro
                // (antes siempre caia en el bucle de arriba y el agachado parpadeaba entre sus cuadros)
                if (curr.defendOwn) {
                    return loop(curr.defend, 0.08f);
                }
                return curr.crouch.get(Math.min((int) (stateTime / 0.08f), curr.crouch.size - 1));
            case ATTACK: {
                Array<CharacterData.Frame> at = airAtk ? curr.airAttack : curr.attack;
                return at.get(Math.min((int) (stateTime / ATK_FRAME), at.size - 1));
            }
            case HURT:
                return curr.hurt.get(Math.min((int) (stateTime / (HURT_TIME * 0.5f)), curr.hurt.size - 1));
            case DEAD:
                return curr.die.get(Math.min((int) (stateTime / 0.14f), curr.die.size - 1));
            case DOWN:
                return curr.die.get(Math.min((int) (stateTime / 0.12f), curr.die.size - 1));
            case GETUP: {   // la caida al reves: del piso a de pie
                int n = curr.die.size;
                int i = Math.min((int) (stateTime / (GETUP_TIME / n)), n - 1);
                return curr.die.get(n - 1 - i);
            }
            case SPECIAL:
                return curr.special.get(Math.min((int) (stateTime / curr.spec.frameTime), curr.special.size - 1));
            default:
                if (celebrate && state == State.IDLE && curr.win.size > 0) return loop(curr.win, 0.15f);
                if (landT > 0f && state == State.IDLE && curr.jump.size >= 5) return curr.jump.get(4);
                return loop(curr.idle, 0.18f);
        }
    }

    public void draw(SpriteBatch b) {
        CharacterData curr = activeCd();
        CharacterData.Frame f = frame();
        float s = curr.scale, w = f.w * s, h = f.h * s;
        if (flash > 0f) b.setColor(1f, 0.55f, 0.55f, 1f);
        if (facing > 0) {
            b.draw(f.region, x - f.anchorX * s, y, w, h);
        } else {
            b.draw(f.region, x + f.anchorX * s, y, -w, h);   // ancho negativo = espejo
        }
        b.setColor(Color.WHITE);
    }
}
