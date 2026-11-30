package com.duelopixel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

/** Base de todas las pantallas: camara, viewport, botones y entrada tactil. */
public abstract class BaseScreen extends InputAdapter implements Screen {
    protected final FightGame game;
    protected final OrthographicCamera cam = new OrthographicCamera();
    protected final ExtendViewport vp =
            new ExtendViewport(FightGame.W, FightGame.H, FightGame.MAX_W, FightGame.H, cam);
    protected final Array<Button> buttons = new Array<>();
    private final Vector2 tmp = new Vector2();
    private Button downBtn;
    private int downPtr = -1;

    protected BaseScreen(FightGame game) {
        this.game = game;
    }

    protected float ww() {
        return vp.getWorldWidth();
    }

    /** Coloca los botones segun el ancho actual de la pantalla. */
    protected abstract void layout();

    protected void update(float dt) {}

    protected abstract void draw(SpriteBatch b);

    protected void onBack() {}

    protected void drawButtons(SpriteBatch b) {
        for (Button btn : buttons) btn.draw(b, game.assets);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(this);
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
    }

    @Override
    public void render(float dt) {
        update(Math.min(dt, 1f / 20f));
        Gdx.gl.glClearColor(0.04f, 0.05f, 0.09f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        vp.apply();
        game.batch.setProjectionMatrix(cam.combined);
        game.batch.begin();
        draw(game.batch);
        game.batch.end();
    }

    @Override
    public void resize(int width, int height) {
        vp.update(width, height, true);
        layout();
    }

    @Override
    public boolean touchDown(int sx, int sy, int pointer, int button) {
        if (downBtn != null) return false;
        tmp.set(sx, sy);
        vp.unproject(tmp);
        for (int i = buttons.size - 1; i >= 0; i--) {
            Button b = buttons.get(i);
            if (b.canTouch() && b.r.contains(tmp.x, tmp.y)) {
                downBtn = b;
                downPtr = pointer;
                b.pressed = true;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean touchUp(int sx, int sy, int pointer, int button) {
        if (downBtn == null || pointer != downPtr) return false;
        tmp.set(sx, sy);
        vp.unproject(tmp);
        Button b = downBtn;
        downBtn = null;
        downPtr = -1;
        b.pressed = false;
        if (b.canTouch() && b.r.contains(tmp.x, tmp.y) && b.onClick != null) b.onClick.run();
        return true;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) {
            onBack();
            return true;
        }
        return false;
    }

    @Override public void pause() {}
    @Override public void resume() {}
    @Override public void hide() {}
    @Override public void dispose() {}
}
