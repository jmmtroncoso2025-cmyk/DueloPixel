package com.duelopixel;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;

/** Boton rectangular de madera. */
public class Button {
    public final Rectangle r = new Rectangle();
    public String label;
    public float fontScale = 2f;
    public boolean pressed;
    public boolean visible = true;   // si es false: ni se dibuja ni se toca
    public boolean enabled = true;   // si es false: se dibuja apagado y no se toca
    public boolean plain;            // true: la pantalla lo dibuja ella misma (solo sirve de zona tactil)
    public Runnable onClick;

    public Button(String label, Runnable onClick) {
        this.label = label;
        this.onClick = onClick;
    }

    public void set(float x, float y, float w, float h) {
        r.set(x, y, w, h);
    }

    public boolean canTouch() {
        return visible && enabled;
    }

    public void draw(SpriteBatch b, Assets a) {
        if (!visible || plain) return;
        float c = !enabled ? 0.45f : pressed ? 0.72f : 1f;
        b.setColor(c, c, c, 1f);
        a.button.draw(b, r.x, r.y, r.width, r.height);
        b.setColor(1f, 1f, 1f, 1f);
        Ui.text(b, a.font, label, r.x + r.width / 2f, r.y + r.height / 2f + (pressed ? -3f : 0f),
                fontScale, enabled ? Ui.CREAM : Ui.GREY);
    }
}
