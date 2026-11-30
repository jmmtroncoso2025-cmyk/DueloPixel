package com.duelopixel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ObjectMap;

/** Música y efectos sintetizados, diferenciados por personaje. */
public class AudioManager implements Disposable {
    private final ObjectMap<String, Sound> sounds = new ObjectMap<>();
    private Music music;
    private String current = "";
    private final String[] characters = {"jason", "duckdodger", "springtrap", "anya"};

    public void playMusic(String file, boolean enabled) {
        if (!enabled) { stopMusic(); return; }
        if (file.equals(current) && music != null && music.isPlaying()) return;
        stopMusic();
        try {
            music = Gdx.audio.newMusic(Gdx.files.internal("audio/" + file + ".wav"));
            music.setLooping(true);
            music.setVolume(0.28f);
            music.play();
            current = file;
        } catch (Exception ignored) { current = ""; }
    }

    public void refreshMusic(boolean enabled) {
        if (!enabled) stopMusic();
        else if (!current.isEmpty()) playMusic(current, true);
    }

    public void stopMusic() {
        if (music != null) { music.stop(); music.dispose(); music = null; }
        current = "";
    }

    public void effect(String character, String action, boolean enabled) {
        if (!enabled) return;
        String id = safe(character) + "_" + action;
        Sound s = sounds.get(id);
        if (s == null) {
            try {
                s = Gdx.audio.newSound(Gdx.files.internal("audio/" + id + ".wav"));
                sounds.put(id, s);
            } catch (Exception ignored) { return; }
        }
        s.play(0.55f);
    }

    private String safe(String id) {
        if (id == null) return "jason";
        for (String c : characters) if (c.equalsIgnoreCase(id)) return c;
        return "jason";
    }

    @Override public void dispose() {
        stopMusic();
        for (Sound s : sounds.values()) s.dispose();
        sounds.clear();
    }
}
