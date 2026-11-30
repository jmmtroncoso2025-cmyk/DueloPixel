package com.duelopixel;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** Punto de entrada del juego (compartido). Aqui se guardan los objetos globales. */
public class FightGame extends Game {
    /** Mundo virtual: 1280x720 (se extiende a lo ancho hasta MAX_W en pantallas alargadas). */
    public static final float W = 1280f, H = 720f, MAX_W = 1664f;

    public SpriteBatch batch;
    public Assets assets;
    public Settings settings;
    public Roster roster;
    public Stages stages;
    public AudioManager audio;

    @Override
    public void create() {
        batch = new SpriteBatch();
        settings = new Settings();
        audio = new AudioManager();
        assets = new Assets();
        assets.loadBase();          // fuente + marcos (lo minimo para dibujar la pantalla de carga)
        roster = new Roster();
        stages = new Stages();
        setScreen(new LoadingScreen(this, "CARGANDO",
                () -> setScreen(new MenuScreen(FightGame.this)),
                () -> assets.loadUi(),
                () -> assets.loadBg()));
    }

    @Override
    public void dispose() {
        super.dispose();
        batch.dispose();
        assets.dispose();
        if (audio != null) audio.dispose();
    }
}
