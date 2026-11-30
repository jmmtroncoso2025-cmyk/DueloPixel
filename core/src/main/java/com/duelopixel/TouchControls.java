package com.duelopixel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * Controles en pantalla: joystick O flechas (según Configuración) + botones de salto, ataque, defensa y especial.
 * Soporta varios dedos a la vez.
 */
public class TouchControls {
    private final FightGame game;
    private final Viewport vp;
    private final Rectangle rLeft = new Rectangle(), rRight = new Rectangle(), rDown = new Rectangle();
    private final Rectangle rJump = new Rectangle(), rAtk = new Rectangle(), rDef = new Rectangle(), rSpecial = new Rectangle();
    private final Vector2 v = new Vector2();
    private final Cmd cmd = new Cmd();
    private final Cmd none = new Cmd();
    private float stickCx, stickCy, stickR, knobX, knobY, sc = 1f;
    private int stickPtr = -1;
    private boolean fl, fr, fd, fj, fa, fdef, fs, prevJ, prevA, prevS;

    public TouchControls(FightGame game, Viewport vp) {
        this.game = game;
        this.vp = vp;
    }

    /** Recalcula las posiciones según Configuración y el ancho de la pantalla. */
    public void layout(float ww) {
        Settings s = game.settings;
        sc = s.scale();
        float m = 36f;
        boolean moveLeft = !s.flip;
        float bs = 120f * sc, gap = 14f * sc;
        stickR = 120f * sc;
        float moveW = s.arrows ? bs * 3f + gap * 2f : stickR * 2f;
        float x0 = moveLeft ? m : ww - m - moveW;
        stickCx = x0 + stickR;
        stickCy = m + stickR;
        knobX = stickCx;
        knobY = stickCy;
        rLeft.set(x0, m, bs, bs);
        rDown.set(x0 + bs + gap, m, bs, bs);
        rRight.set(x0 + 2f * (bs + gap), m, bs, bs);

        float atk = 160f * sc, jmp = 125f * sc, def = 125f * sc, sp = 125f * sc;
        float btnGap = 18f * sc;

        if (moveLeft) {
            // Columna derecha (Ataque abajo, Especial arriba)
            rAtk.set(ww - m - atk, m, atk, atk);
            rSpecial.set(rAtk.x + (atk - sp) / 2f, m + atk + btnGap, sp, sp);
            // Salto abajo, Defensa arriba
            rJump.set(rAtk.x - jmp - btnGap, m, jmp, jmp);
            rDef.set(rJump.x, m + jmp + btnGap, def, def);
        } else {
            // Columna izquierda (Ataque abajo, Especial arriba)
            rAtk.set(m, m, atk, atk);
            rSpecial.set(m + (atk - sp) / 2f, m + atk + btnGap, sp, sp);
            // Salto abajo, Defensa arriba
            rJump.set(m + atk + btnGap, m, jmp, jmp);
            rDef.set(rJump.x, m + jmp + btnGap, def, def);
        }
    }

    public void release() {
        stickPtr = -1;
        fl = fr = fd = fj = fa = fdef = fs = false;
        prevJ = prevA = prevS = false;
        knobX = stickCx;
        knobY = stickCy;
    }

    public Cmd idle() {
        none.clear();
        return none;
    }

    private boolean hit(Rectangle r, float pad) {
        return v.x >= r.x - pad && v.x <= r.x + r.width + pad && v.y >= r.y - pad && v.y <= r.y + r.height + pad;
    }

    /** Lee los dedos y devuelve las órdenes de este fotograma. */
    public Cmd poll() {
        boolean arrows = game.settings.arrows;
        boolean l = false, r = false, d = false, j = false, a = false, def = false, sp = false, stickOn = false;
        float sx = 0f, sy = 0f;
        float maxTravel = stickR * 0.75f;
        for (int p = 0; p < 5; p++) {
            if (!Gdx.input.isTouched(p)) {
                if (stickPtr == p) stickPtr = -1;
                continue;
            }
            v.set(Gdx.input.getX(p), Gdx.input.getY(p));
            vp.unproject(v);
            if (!arrows) {
                float dx = v.x - stickCx, dy = v.y - stickCy;
                if (stickPtr == p || (stickPtr == -1 && dx * dx + dy * dy < stickR * stickR * 2.6f)) {
                    stickPtr = p;
                    float len = (float) Math.sqrt(dx * dx + dy * dy);
                    if (len > maxTravel) {
                        dx *= maxTravel / len;
                        dy *= maxTravel / len;
                    }
                    knobX = stickCx + dx;
                    knobY = stickCy + dy;
                    sx = dx / maxTravel;
                    sy = dy / maxTravel;
                    stickOn = true;
                    continue;
                }
            } else {
                if (hit(rLeft, 10f)) l = true;
                if (hit(rRight, 10f)) r = true;
                if (hit(rDown, 10f)) d = true;
            }
            if (hit(rJump, 10f)) j = true;
            if (hit(rAtk, 10f)) a = true;
            if (hit(rDef, 10f)) def = true;
            if (hit(rSpecial, 10f)) sp = true;
        }
        if (!stickOn) {
            knobX = stickCx;
            knobY = stickCy;
        }
        fl = l;
        fr = r;
        fd = d || (stickOn && sy < -0.6f);
        fj = j;
        fa = a;
        fdef = def;
        fs = sp;
        cmd.clear();
        cmd.moveX = arrows ? (l ? -1f : 0f) + (r ? 1f : 0f) : sx;
        cmd.down = fd || fdef;
        cmd.jump = j && !prevJ;
        cmd.attack = a && !prevA;
        cmd.special = sp && !prevS;
        prevJ = j;
        prevA = a;
        prevS = sp;
        return cmd;
    }

    /** spReady: 0..1 (1 = especial listo); spCd: segundos que faltan para el especial. */
    public void draw(SpriteBatch b, Assets as, float spReady, float spCd) {
        if (game.settings.arrows) {
            btn(b, as.ui("btn_left"), rLeft, fl);
            btn(b, as.ui("btn_down"), rDown, fd);
            btn(b, as.ui("btn_right"), rRight, fr);
        } else {
            b.setColor(1f, 1f, 1f, 0.85f);
            b.draw(as.ui("joy_base"), stickCx - stickR, stickCy - stickR, stickR * 2f, stickR * 2f);
            float ks = 100f * sc;
            b.draw(as.ui("joy_knob"), knobX - ks / 2f, knobY - ks / 2f, ks, ks);
        }
        btn(b, as.ui("btn_jump"), rJump, fj);
        btn(b, as.ui("btn_attack"), rAtk, fa);
        btn(b, as.ui("btn_down"), rDef, fdef);
        Ui.text(b, as.font, "DEF", rDef.x + rDef.width / 2f, rDef.y + rDef.height / 2f + 4f, 1.8f * sc, Ui.GOLD);

        // ESPECIAL (Machete)
        boolean ready = spReady >= 1f;
        float c = fs && ready ? 0.65f : 1f;
        if (ready) b.setColor(c, 0.85f * c, 0.35f * c, 0.95f);
        else b.setColor(0.45f, 0.45f, 0.5f, 0.85f);
        b.draw(as.ui("btn_down"), rSpecial.x, rSpecial.y, rSpecial.width, rSpecial.height);
        String lbl = ready ? "ESPECIAL" : String.valueOf((int) Math.ceil(spCd));
        Ui.text(b, as.font, lbl, rSpecial.x + rSpecial.width / 2f, rSpecial.y + rSpecial.height / 2f + 4f,
                (ready ? 1.0f : 2.2f) * sc, ready ? Ui.CREAM : Ui.GREY);
        b.setColor(1f, 1f, 1f, 1f);
    }

    private void btn(SpriteBatch b, Texture t, Rectangle r, boolean pressed) {
        float c = pressed ? 0.65f : 1f;
        b.setColor(c, c, c, 0.9f);
        b.draw(t, r.x, r.y, r.width, r.height);
    }
}
