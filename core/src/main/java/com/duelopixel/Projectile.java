package com.duelopixel;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;

/**
 * Proyectil del ataque especial (piedra, cuchillo, rayo laser, bala...).
 * Sale de la mano / arma del personaje y golpea al rival tanto de lejos como de cerca
 * (si el rival ya esta pegado, lo alcanza en el primer fotograma).
 */
public class Projectile {
    public final Fighter owner;
    public final int dir, damage;
    public float x, y;
    public boolean dead;
    private float vx, vy, gravity, spin, rot, life;
    private final CharacterData.SpecialDef sd;
    private final float w, h;

    public Projectile(Fighter owner, float muzzleX, float muzzleY, int dir, CharacterData.SpecialDef sd) {
        this.owner = owner;
        this.dir = dir;
        this.sd = sd;
        this.damage = sd.damage;
        w = sd.region.getRegionWidth() * CharacterData.SCALE;
        h = sd.region.getRegionHeight() * CharacterData.SCALE;
        x = muzzleX + dir * w / 2f;     // la cola del proyectil nace en la boca del arma
        y = muzzleY;
        vx = dir * sd.speed;
        vy = sd.vy;
        gravity = sd.gravity;
        spin = sd.spin;
    }

    public void update(float dt, float groundY) {
        life += dt;
        x += vx * dt;
        vy += gravity * dt;
        y += vy * dt;
        rot += -spin * dir * dt;
        if (y < groundY - 8f || life > 3f) dead = true;   // la piedra se estrella contra el piso
    }

    public CharacterData.SpecialDef def() {
        return sd;
    }

    /** Zona que golpea: la parte delantera del dibujo (las estelas de velocidad no hacen dano). */
    public void box(Rectangle r) {
        float bw = sd.region2 != null ? w * 0.5f : w * 0.85f, bh = Math.max(h * 0.8f, 22f);
        float cx = sd.region2 != null ? x + dir * (w / 2f - bw / 2f) : x;
        r.set(cx - bw / 2f, y - bh / 2f, bw, bh);
    }

    public void draw(SpriteBatch b) {
        com.badlogic.gdx.graphics.g2d.TextureRegion reg =
                (sd.region2 != null && ((int) (life / 0.06f)) % 2 == 1) ? sd.region2 : sd.region;
        if (spin == 0f) {
            if (dir > 0) b.draw(reg, x - w / 2f, y - h / 2f, w, h);
            else b.draw(reg, x + w / 2f, y - h / 2f, -w, h);
        } else {
            b.draw(reg, x - w / 2f, y - h / 2f, w / 2f, h / 2f, w, h, dir, 1f, rot);
        }
    }
}
