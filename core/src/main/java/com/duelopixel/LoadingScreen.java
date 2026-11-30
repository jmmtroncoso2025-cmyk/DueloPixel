package com.duelopixel;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Array;

/** Pantalla de carga: ejecuta los pasos uno por fotograma para que la barra avance. */
public class LoadingScreen extends BaseScreen {
    private static final float MIN_TIME = 0.8f;
    private final Array<Runnable> steps = new Array<>();
    private final Runnable done;
    private final String text;
    private int index, frames;
    private float time;
    private boolean finished;

    public LoadingScreen(FightGame game, String text, Runnable done, Runnable... steps) {
        super(game);
        this.text = text;
        this.done = done;
        for (Runnable r : steps) this.steps.add(r);
    }

    @Override
    protected void layout() {}

    @Override
    protected void update(float dt) {
        time += dt;
        if (frames < 2 || finished) return;       // deja dibujar la pantalla antes de cargar
        if (index < steps.size) {
            steps.get(index++).run();
        } else if (time >= MIN_TIME) {
            finished = true;
            done.run();
        }
    }

    @Override
    protected void draw(SpriteBatch b) {
        frames++;
        Assets a = game.assets;
        float cx = ww() / 2f;
        Ui.text(b, a.font, "DUELO PIXEL", cx, 480f, 6f, Ui.GOLD);
        float prog = steps.size == 0 ? 1f : Math.min(1f, index / (float) steps.size);
        prog = Math.min(prog, Math.max(0.05f, time / MIN_TIME));
        float bw = 600f, bh = 52f, bx = cx - bw / 2f, by = 300f;
        a.bar.draw(b, bx, by, bw, bh);
        float in = 12f;
        b.setColor(0.35f, 0.8f, 0.3f, 1f);
        b.draw(a.white, bx + in, by + in, (bw - 2 * in) * prog, bh - 2 * in);
        b.setColor(Color.WHITE);
        int dots = (int) (time * 3f) % 4;
        Ui.text(b, a.font, text + "...".substring(0, dots), cx, 230f, 2f, Ui.CREAM);
    }
}
