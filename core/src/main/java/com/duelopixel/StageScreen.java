package com.duelopixel;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Array;

/**
 * Segunda pantalla del flujo JUGAR: ya elegido el personaje, pregunta el escenario de la pelea
 * (o ALEATORIO: uno distinto al azar en cada pelea). La eleccion se guarda en Settings.
 */
public class StageScreen extends BaseScreen {
    private static final float CARD_W = 280f, CARD_H = 180f, GAP = 20f;
    private final Roster.Entry player;
    private final boolean arcade;
    private final Button[] cards;
    private final Button play, back;

    public StageScreen(FightGame game, Roster.Entry player) { this(game, player, false); }
    public StageScreen(FightGame game, Roster.Entry player, boolean arcade) {
        super(game);
        this.player = player;
        this.arcade = arcade;
        int n = game.stages.list.size;
        cards = new Button[n + 1];   // los escenarios + la casilla ALEATORIO
        for (int i = 0; i <= n; i++) {
            final String id = i < n ? game.stages.list.get(i).id : Stages.RANDOM;
            cards[i] = new Button("", () -> choose(id));
            cards[i].plain = true;
            buttons.add(cards[i]);
        }
        play = new Button("¡PELEAR!", this::startMatch);
        back = new Button("ATRÁS", this::goBack);
        buttons.add(play);
        buttons.add(back);
    }

    private void choose(String id) {
        game.settings.stage = id;
        game.settings.save();
    }

    private void goBack() {
        game.setScreen(new SelectScreen(game, player, arcade));
    }

    /** El rival es un bot: uno al azar entre los demas personajes (de cualquier categoria). */
    private void startMatch() {
        final Roster.Entry p = player;
        Array<Roster.Entry> others = new Array<>();
        for (Roster.Entry e : game.roster.entries) if (e != p) others.add(e);
        final Roster.Entry bot = others.size > 0 ? others.random() : p;
        final CharacterData[] hold = new CharacterData[2];
        game.setScreen(new LoadingScreen(game, "PREPARANDO PELEA",
                () -> game.setScreen(new GameScreen(game, p, hold[0], bot, hold[1], arcade)),
                () -> hold[0] = new CharacterData(p.id),
                () -> hold[1] = new CharacterData(bot.id)));
    }

    @Override
    protected void layout() {
        float ww = ww(), x0 = (ww - (4 * CARD_W + 3 * GAP)) / 2f;
        for (int i = 0; i < cards.length; i++) {
            int col = i % 4, row = i / 4;
            cards[i].set(x0 + col * (CARD_W + GAP), 350f - row * (CARD_H + GAP), CARD_W, CARD_H);
        }
        back.set(40f, 28f, 300f, 76f);
        play.set(ww - 40f - 380f, 28f, 380f, 76f);
    }

    @Override
    protected void draw(SpriteBatch b) {
        Assets a = game.assets;
        float ww = ww();
        String cur = game.settings.stage;
        b.draw(a.bg, (ww - FightGame.MAX_W) / 2f, 0f, FightGame.MAX_W, FightGame.H);
        Ui.rect(b, a.white, 0f, 0f, ww, FightGame.H, 0f, 0f, 0.05f, 0.65f);
        Ui.text(b, a.font, arcade ? "ARCADE - ELIGE EL ESCENARIO" : (arcade ? "ARCADE - ELIGE EL ESCENARIO" : "ELIGE EL ESCENARIO"), ww / 2f, 668f, 3f, Ui.GOLD);
        Ui.text(b, a.font, "TU PERSONAJE: " + player.name + "   ESCENARIO: " + game.stages.label(cur), ww / 2f, 585f, 1.8f, Ui.CREAM);

        int n = game.stages.list.size;
        for (int i = 0; i < cards.length; i++) {
            Button s = cards[i];
            boolean random = i >= n;
            boolean on = random ? Stages.RANDOM.equals(cur) : game.stages.list.get(i).id.equals(cur);
            if (on) b.setColor(1f, 0.82f, 0.30f, 1f);
            else if (s.pressed) b.setColor(0.8f, 0.8f, 0.8f, 1f);
            else b.setColor(1f, 1f, 1f, 1f);
            a.panel.draw(b, s.r.x, s.r.y, s.r.width, s.r.height);
            b.setColor(1f, 1f, 1f, 1f);
            float cx = s.r.x + s.r.width / 2f;
            float tw = s.r.width - 32f, th = tw * 720f / 1664f, ty = s.r.y + s.r.height - th - 18f;
            if (!random) {
                Stages.Entry e = game.stages.list.get(i);
                Texture t = a.tex(e.path());
                b.draw(t, cx - tw / 2f, ty, tw, th);
                Ui.text(b, a.font, e.name, cx, s.r.y + 26f, 1.5f, on ? Ui.GOLD : Ui.CREAM);
            } else {
                Ui.rect(b, a.white, cx - tw / 2f, ty, tw, th, 0.10f, 0.10f, 0.18f, 1f);
                Ui.text(b, a.font, "?", cx, ty + th / 2f + 4f, 6f, Ui.GOLD);
                Ui.text(b, a.font, "ALEATORIO", cx, s.r.y + 26f, 1.5f, on ? Ui.GOLD : Ui.CREAM);
            }
        }
        Ui.text(b, a.font, "ALEATORIO: UN ESCENARIO DISTINTO EN CADA PELEA", ww / 2f, 125f, 1.3f, Ui.GREY);
        drawButtons(b);
    }

    @Override
    protected void onBack() {
        goBack();
    }
}
