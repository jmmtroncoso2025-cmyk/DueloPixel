package com.duelopixel;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Ayudas para dibujar texto y rectangulos de color. */
public final class Ui {
    public static final Color CREAM = new Color(0.94f, 0.89f, 0.75f, 1f);
    public static final Color GOLD = new Color(1f, 0.82f, 0.30f, 1f);
    public static final Color RED = new Color(0.90f, 0.25f, 0.20f, 1f);
    public static final Color GREY = new Color(0.62f, 0.60f, 0.58f, 1f);
    private static final GlyphLayout gl = new GlyphLayout();

    private Ui() {}

    /** Texto centrado en (cx, cy). */
    public static void text(SpriteBatch b, BitmapFont f, String s, float cx, float cy, float scale, Color c) {
        f.getData().setScale(scale);
        gl.setText(f, s);
        f.setColor(c);
        f.draw(b, s, cx - gl.width / 2f, cy + gl.height / 2f);
    }

    public static void textLeft(SpriteBatch b, BitmapFont f, String s, float x, float cy, float scale, Color c) {
        f.getData().setScale(scale);
        gl.setText(f, s);
        f.setColor(c);
        f.draw(b, s, x, cy + gl.height / 2f);
    }

    public static void textRight(SpriteBatch b, BitmapFont f, String s, float x, float cy, float scale, Color c) {
        f.getData().setScale(scale);
        gl.setText(f, s);
        f.setColor(c);
        f.draw(b, s, x - gl.width, cy + gl.height / 2f);
    }

    public static void rect(SpriteBatch b, Texture white, float x, float y, float w, float h,
                            float r, float g, float bl, float a) {
        b.setColor(r, g, bl, a);
        b.draw(white, x, y, w, h);
        b.setColor(1f, 1f, 1f, 1f);
    }
}
