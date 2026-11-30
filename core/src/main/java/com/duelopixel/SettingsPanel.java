package com.duelopixel;

import com.badlogic.gdx.utils.Array;

/** Los ajustes del juego (control, lado, tamaño y dificultad del bot). */
public class SettingsPanel {
    public final Array<Button> buttons = new Array<>();
    private final Settings s;
    private final Runnable onChange;
    private final Button bControl, bSide, bSize, bDiff;

    public SettingsPanel(FightGame g, Runnable onChange) {
        this.s = g.settings;
        this.onChange = onChange;
        bControl = new Button("", () -> { s.arrows = !s.arrows; changed(); });
        bSide = new Button("", () -> { s.flip = !s.flip; changed(); });
        bSize = new Button("", () -> { s.size = (s.size + 1) % 3; changed(); });
        bDiff = new Button("", () -> { s.botDifficulty = (s.botDifficulty + 1) % 3; changed(); });
        buttons.add(bControl);
        buttons.add(bSide);
        buttons.add(bSize);
        buttons.add(bDiff);
        refresh();
    }

    private void changed() {
        s.save();
        refresh();
        if (onChange != null) onChange.run();
    }

    private void refresh() {
        bControl.label = "CONTROL: " + (s.arrows ? "FLECHAS" : "JOYSTICK");
        bSide.label = "MOVIMIENTO: " + (s.flip ? "DERECHA" : "IZQUIERDA");
        bSize.label = "TAMAÑO: " + (s.size == 0 ? "PEQUEÑO" : s.size == 1 ? "MEDIANO" : "GRANDE");
        String diffStr = s.botDifficulty == 0 ? "FÁCIL" : s.botDifficulty == 2 ? "DIFÍCIL" : "NORMAL";
        bDiff.label = "DIFICULTAD BOT: " + diffStr;
    }

    public void setVisible(boolean v) {
        for (Button b : buttons) b.visible = v;
    }

    /** Apila los botones hacia abajo; topY = borde superior del primero. */
    public void layout(float cx, float topY, float bw, float bh, float gap) {
        float y = topY - bh;
        for (Button b : buttons) {
            b.set(cx - bw / 2f, y, bw, bh);
            y -= bh + gap;
        }
    }
}
