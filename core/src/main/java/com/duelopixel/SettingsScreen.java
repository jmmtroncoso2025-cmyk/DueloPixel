package com.duelopixel;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Pantalla de configuracion (lo basico: tipo de control, lado y tamano). */
public class SettingsScreen extends BaseScreen {
    private final SettingsPanel panel;
    private final Button back, music, effects;

    public SettingsScreen(FightGame game) {
        super(game);
        panel = new SettingsPanel(game, null);
        music = new Button("", this::toggleMusic);
        effects = new Button("", this::toggleEffects);
        refreshAudioLabels();
        back = new Button("ATRÁS", this::goBack);
        buttons.addAll(panel.buttons);
        buttons.add(music);
        buttons.add(effects);
        buttons.add(back);
    }

    private void toggleMusic() { game.settings.musicEnabled = !game.settings.musicEnabled; game.settings.save(); if (game.settings.musicEnabled) game.audio.playMusic("arcade_bgm", true); else game.audio.stopMusic(); refreshAudioLabels(); }
    private void toggleEffects() { game.settings.effectsEnabled = !game.settings.effectsEnabled; game.settings.save(); refreshAudioLabels(); }
    private void refreshAudioLabels() { music.label = "MÚSICA: " + (game.settings.musicEnabled ? "ACTIVADA" : "DESACTIVADA"); effects.label = "EFECTOS: " + (game.settings.effectsEnabled ? "ACTIVADOS" : "DESACTIVADOS"); }

    private void goBack() {
        game.setScreen(new MenuScreen(game));
    }

    @Override
    protected void layout() {
        float cx = ww() / 2f;
        panel.layout(cx, 560f, 580f, 80f, 24f);
        music.set(cx - 300f, 90f, 280f, 64f);
        effects.set(cx + 20f, 90f, 280f, 64f);
        back.set(cx - 150f, 18f, 300f, 62f);
    }

    @Override
    protected void draw(SpriteBatch b) {
        Assets a = game.assets;
        float ww = ww(), cx = ww / 2f;
        b.draw(a.bg, (ww - FightGame.MAX_W) / 2f, 0f, FightGame.MAX_W, FightGame.H);
        Ui.rect(b, a.white, 0f, 0f, ww, FightGame.H, 0f, 0f, 0.05f, 0.55f);
        Ui.text(b, a.font, "CONFIGURACIÓN", cx, 660f, 4f, Ui.GOLD);
        a.panel.draw(b, cx - 340f, 165f, 680f, 425f);
        Ui.text(b, a.font, "AUDIO Y CONTROLES", cx, 195f, 1.5f, Ui.GREY);
        drawButtons(b);
    }

    @Override
    protected void onBack() {
        goBack();
    }
}
