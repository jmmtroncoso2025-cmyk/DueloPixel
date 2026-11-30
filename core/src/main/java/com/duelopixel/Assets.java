package com.duelopixel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ObjectMap;

/** Texturas, fuente y marcos de la interfaz. Todo en filtro "Nearest" (pixel art nitido). */
public class Assets implements Disposable {
    private final ObjectMap<String, Texture> cache = new ObjectMap<>();
    public BitmapFont font;
    public NinePatch panel, button, bar;
    public Texture white, bg;

    public Texture tex(String path) {
        Texture t = cache.get(path);
        if (t == null) {
            t = new Texture(Gdx.files.internal(path));
            t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            cache.put(path, t);
        }
        return t;
    }

    public Texture ui(String name) {
        return tex("ui/" + name + ".png");
    }

    public void loadBase() {
        font = new BitmapFont(Gdx.files.internal("font/pixel.fnt"));
        font.getRegion().getTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        white = ui("white");
        panel = new NinePatch(ui("panel"), 16, 16, 16, 16);
        button = new NinePatch(ui("button"), 16, 16, 16, 16);
        bar = new NinePatch(ui("bar"), 16, 16, 16, 16);
    }

    public void loadUi() {
        String[] names = {"joy_base", "joy_knob", "btn_left", "btn_right", "btn_down",
                "btn_jump", "btn_attack", "btn_gear", "shadow"};
        for (String n : names) ui(n);
    }

    public void loadBg() {
        bg = tex("bg/forest.png");
    }

    @Override
    public void dispose() {
        for (Texture t : cache.values()) t.dispose();
        cache.clear();
        if (font != null) font.dispose();
    }
}
