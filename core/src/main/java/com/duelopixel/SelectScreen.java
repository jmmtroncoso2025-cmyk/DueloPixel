package com.duelopixel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;

/**
 * Seleccion de personaje con pestanas por categoria (SLASHER / SUPERS / ANIME).
 * Cada categoria tiene 8 casillas; las que no tienen personaje salen como VACIO.
 */
public class SelectScreen extends BaseScreen {
    private final ObjectMap<Roster.Entry, Texture> preview = new ObjectMap<>();
    private final Button[] slots = new Button[Roster.SLOTS];
    private final Button[] tabs = new Button[Roster.CATEGORIES.length];
    private final Button play, back;
    private int cat = 0;
    private Roster.Entry selected;
    private final boolean arcade;

    public SelectScreen(FightGame game) { this(game, null, false); }
    public SelectScreen(FightGame game, boolean arcade) { this(game, null, arcade); }

    /** pre: personaje que ya estaba elegido (al volver de la pantalla de escenarios). */
    public SelectScreen(FightGame game, Roster.Entry pre) { this(game, pre, false); }
    public SelectScreen(FightGame game, Roster.Entry pre, boolean arcade) {
        super(game);
        this.arcade = arcade;
        Roster roster = game.roster;
        for (Roster.Entry e : roster.entries) {
            try {
                FileHandle fh = Gdx.files.internal("characters/" + e.id + "/1_IDLE/frame_01.png");
                if (fh.exists()) {
                    Pixmap pm = CharacterData.cleanPixmap(new Pixmap(fh));
                    Texture t = new Texture(pm);
                    t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                    pm.dispose();
                    preview.put(e, t);
                }
            } catch (Exception ex) {
                // sin vista previa: la casilla sale solo con el nombre
            }
        }
        if (roster.entries.size > 0) {
            selected = pre != null ? pre : roster.entries.first();
            cat = selected.category;
        }
        for (int i = 0; i < tabs.length; i++) {
            final int idx = i;
            tabs[i] = new Button(Roster.CATEGORIES[i], () -> setCategory(idx));
            tabs[i].plain = true;
            buttons.add(tabs[i]);
        }
        for (int i = 0; i < Roster.SLOTS; i++) {
            final int idx = i;
            slots[i] = new Button("", () -> pick(idx));
            slots[i].plain = true;
            buttons.add(slots[i]);
        }
        play = new Button(arcade ? "ENTRAR AL ARCADE" : "SIGUIENTE", this::next);
        back = new Button("ATRÁS", () -> game.setScreen(new MenuScreen(game)));
        buttons.add(play);
        buttons.add(back);
        play.enabled = selected != null;
        refreshSlots();
    }

    private Array<Roster.Entry> list() {
        return game.roster.inCategory(cat);
    }

    private void setCategory(int c) {
        cat = c;
        refreshSlots();
    }

    private void refreshSlots() {
        for (int i = 0; i < Roster.SLOTS; i++) slots[i].enabled = i < list().size;
    }

    private void pick(int i) {
        if (i < list().size) selected = list().get(i);
    }

    /** Con el personaje elegido, la siguiente pantalla pregunta el escenario. */
    private void next() {
        if (selected != null) game.setScreen(new StageScreen(game, selected, arcade));
    }

    @Override
    protected void layout() {
        float ww = ww();
        // Pestanas de categoria en la parte superior
        float tw = 220f, tgap = 16f, th = 56f;
        float tx = (ww - (tabs.length * tw + (tabs.length - 1) * tgap)) / 2f;
        for (int i = 0; i < tabs.length; i++) tabs[i].set(tx + i * (tw + tgap), 575f, tw, th);

        // Casillas de personajes en 2 filas de 4 columnas (sin solapamiento)
        float size = 150f, gap = 18f;
        float x0 = (ww - (4 * size + 3 * gap)) / 2f;
        for (int i = 0; i < Roster.SLOTS; i++) {
            int col = i % 4, row = i / 4;
            slots[i].set(x0 + col * (size + gap), 380f - row * (size + gap), size, size);
        }

        // Botones inferiores de accion
        back.set(40f, 28f, 280f, 68f);
        play.set(ww - 40f - 360f, 28f, 360f, 68f);
    }

    @Override
    protected void draw(SpriteBatch b) {
        Assets a = game.assets;
        float ww = ww();
        b.draw(a.bg, (ww - FightGame.MAX_W) / 2f, 0f, FightGame.MAX_W, FightGame.H);
        Ui.rect(b, a.white, 0f, 0f, ww, FightGame.H, 0f, 0f, 0.05f, 0.55f);
        Ui.text(b, a.font, arcade ? "ARCADE - ELIGE TU LUCHADOR" : (arcade ? "ARCADE - ELIGE TU LUCHADOR" : "ELIGE TU PERSONAJE"), ww / 2f, 670f, 2.8f, Ui.GOLD);

        // Pestanas de categoria
        for (int i = 0; i < tabs.length; i++) {
            Button t = tabs[i];
            boolean on = i == cat;
            if (on) b.setColor(1f, 0.82f, 0.30f, 1f);
            else if (t.pressed) b.setColor(0.8f, 0.8f, 0.8f, 1f);
            else b.setColor(0.7f, 0.7f, 0.7f, 1f);
            a.panel.draw(b, t.r.x, t.r.y, t.r.width, t.r.height);
            b.setColor(1f, 1f, 1f, 1f);
            Ui.text(b, a.font, t.label, t.r.x + t.r.width / 2f, t.r.y + t.r.height / 2f, 1.8f, on ? Ui.CREAM : Ui.GREY);
        }

        // Casillas de la categoria elegida
        Array<Roster.Entry> list = list();
        for (int i = 0; i < Roster.SLOTS; i++) {
            Button s = slots[i];
            boolean filled = i < list.size;
            if (filled && list.get(i) == selected) b.setColor(1f, 0.82f, 0.30f, 1f);
            else if (filled) b.setColor(1f, 1f, 1f, 1f);
            else b.setColor(0.55f, 0.55f, 0.55f, 1f);
            a.panel.draw(b, s.r.x, s.r.y, s.r.width, s.r.height);
            b.setColor(1f, 1f, 1f, 1f);
            float cx = s.r.x + s.r.width / 2f;
            if (filled) {
                Roster.Entry e = list.get(i);
                Texture t = preview.get(e);
                if (t != null) {
                    float sc = Math.min(110f / t.getWidth(), 95f / t.getHeight());
                    float w = t.getWidth() * sc, h = t.getHeight() * sc;
                    b.draw(t, cx - w / 2f, s.r.y + 38f, w, h);
                }
                Ui.text(b, a.font, e.name, cx, s.r.y + 22f, 1.3f, Ui.CREAM);
            } else {
                Ui.text(b, a.font, "?", cx, s.r.y + s.r.height / 2f + 10f, 4.5f, Ui.GREY);
                Ui.text(b, a.font, "VACÍO", cx, s.r.y + 22f, 1.3f, Ui.GREY);
            }
        }

        if (selected != null) Ui.text(b, a.font, "TU PERSONAJE: " + selected.name + "   RIVAL: AL AZAR", ww / 2f, 135f, 1.4f, Ui.CREAM);
        drawButtons(b);
    }

    @Override
    public void hide() {
        for (Texture t : preview.values()) t.dispose();
        preview.clear();
    }

    @Override
    protected void onBack() {
        game.setScreen(new MenuScreen(game));
    }
}
