package com.duelopixel;

import android.os.Bundle;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;

/** Lanzador de Android: arranca libGDX con FightGame. */
public class AndroidLauncher extends AndroidApplication {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useImmersiveMode = true;      // oculta barras del sistema
        config.useAccelerometer = false;
        config.useCompass = false;
        initialize(new FightGame(), config);
    }
}
