package com.duelopixel;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;

/** Plataforma u obstáculo sobre el cual los luchadores pueden saltar y pelear. */
public class Platform {
    public final Rectangle bounds = new Rectangle();
    public final boolean isSky;
    public final String name;

    public Platform(float x, float y, float w, float h, boolean isSky, String name) {
        this.bounds.set(x, y, w, h);
        this.isSky = isSky;
        this.name = name;
    }

    public float top() {
        return bounds.y + bounds.height;
    }

    public void draw(SpriteBatch b, Assets a) {
        if (isSky) {
            // Plataformas del cielo (nubes / estructura flotante celestial)
            b.setColor(0.70f, 0.88f, 1.00f, 0.92f);
            a.panel.draw(b, bounds.x, bounds.y, bounds.width, bounds.height);
            b.setColor(1.00f, 1.00f, 1.00f, 0.60f);
            b.draw(a.white, bounds.x + 8f, bounds.y + bounds.height - 6f, bounds.width - 16f, 4f);
        } else {
            // Obstáculos terrestres (madera / piedra)
            b.setColor(0.75f, 0.52f, 0.32f, 1.00f);
            a.button.draw(b, bounds.x, bounds.y, bounds.width, bounds.height);
            b.setColor(0.95f, 0.80f, 0.50f, 0.80f);
            b.draw(a.white, bounds.x + 6f, bounds.y + bounds.height - 5f, bounds.width - 12f, 3f);
        }
        b.setColor(Color.WHITE);
    }
}
