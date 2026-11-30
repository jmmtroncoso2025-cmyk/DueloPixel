package com.duelopixel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Pantalla de inicio. */
public class MenuScreen extends BaseScreen {
    private final Button play, arcade, settings, quit;

    public MenuScreen(FightGame game) {
        super(game);
        game.audio.playMusic("arcade_bgm", game.settings.musicEnabled);
        play = new Button("JUGAR", () -> game.setScreen(new SelectScreen(game)));
        arcade = new Button("MODO ARCADE", () -> game.setScreen(new SelectScreen(game, true)));
        settings = new Button("CONFIGURACIÓN", () -> game.setScreen(new SettingsScreen(game)));
        quit = new Button("SALIR", () -> Gdx.app.exit());
        buttons.add(play);
        buttons.add(arcade);
        buttons.add(settings);
        buttons.add(quit);
    }

    @Override
    protected void layout() {
        float cx = ww() / 2f, bw = 520f, bh = 72f;
        play.set(cx - bw / 2f, 360f, bw, bh);
        arcade.set(cx - bw / 2f, 265f, bw, bh);
        settings.set(cx - bw / 2f, 170f, bw, bh);
        quit.set(cx - bw / 2f, 75f, bw, bh);
    }

    @Override
    protected void draw(SpriteBatch b) {
        Assets a = game.assets;
        float ww = ww();
        b.draw(a.bg, (ww - FightGame.MAX_W) / 2f, 0f, FightGame.MAX_W, FightGame.H);
        Ui.rect(b, a.white, 0f, 0f, ww, FightGame.H, 0f, 0f, 0.05f, 0.40f);
        Ui.text(b, a.font, "DUELO PIXEL", ww / 2f + 5f, 555f - 5f, 7f, new com.badlogic.gdx.graphics.Color(0f, 0f, 0f, 0.8f));
        Ui.text(b, a.font, "DUELO PIXEL", ww / 2f, 555f, 7f, Ui.GOLD);
        Ui.text(b, a.font, "1 VS 1", ww / 2f, 470f, 3f, Ui.CREAM);
        drawButtons(b);
    }

    @Override
    protected void onBack() {
        Gdx.app.exit();
    }
}
