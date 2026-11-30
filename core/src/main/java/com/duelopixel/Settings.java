package com.duelopixel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** Configuracion basica del usuario (se guarda en el telefono). */
public class Settings {
    private final Preferences prefs = Gdx.app.getPreferences("duelo_pixel");

    /** false = joystick, true = botones de flechas. */
    public boolean arrows;
    /** false = movimiento a la izquierda / acciones a la derecha. true = al reves. */
    public boolean flip;
    /** 0 = pequeno, 1 = mediano, 2 = grande. */
    public int size;
    /** Dificultad del Bot: 0 = FÁCIL, 1 = NORMAL, 2 = DIFÍCIL. */
    public int botDifficulty;
    /** Escenario elegido: id de un escenario o "random" (uno al azar en cada pelea). */
    public String stage;
    public boolean musicEnabled;
    public boolean sfxEnabled;
    public boolean effectsEnabled;
    public int arcadeWins;
    public int arcadeBestScore;

    public Settings() {
        arrows = prefs.getBoolean("arrows", false);
        flip = prefs.getBoolean("flip", false);
        size = prefs.getInteger("size", 1);
        botDifficulty = prefs.getInteger("botDifficulty", 1);
        stage = prefs.getString("stage", Stages.RANDOM);
        musicEnabled = prefs.getBoolean("musicEnabled", true);
        sfxEnabled = prefs.getBoolean("sfxEnabled", true);
        effectsEnabled = prefs.getBoolean("effectsEnabled", true);
        arcadeWins = prefs.getInteger("arcadeWins", 0);
        arcadeBestScore = prefs.getInteger("arcadeBestScore", 0);
    }

    public float scale() {
        return size == 0 ? 0.85f : size == 2 ? 1.2f : 1f;
    }

    public void save() {
        prefs.putBoolean("arrows", arrows);
        prefs.putBoolean("flip", flip);
        prefs.putInteger("size", size);
        prefs.putInteger("botDifficulty", botDifficulty);
        prefs.putString("stage", stage);
        prefs.putBoolean("musicEnabled", musicEnabled);
        prefs.putBoolean("sfxEnabled", sfxEnabled);
        prefs.putBoolean("effectsEnabled", effectsEnabled);
        prefs.putInteger("arcadeWins", arcadeWins);
        prefs.putInteger("arcadeBestScore", arcadeBestScore);
        prefs.flush();
    }
}
