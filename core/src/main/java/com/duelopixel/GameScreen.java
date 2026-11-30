package com.duelopixel;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

/** El escenario de pelea: luchadores, HUD, controles táctiles, pausa y resultado. */
public class GameScreen extends BaseScreen {
    static final float GROUND_Y = 132f;     // altura (en el mundo) donde pisan los luchadores en el suelo
    static final float INTRO = 1.2f;        // tiempo de "LISTOS / PELEA" antes de poder moverse

    private final CharacterData pData, bData;
    private final boolean arcade;
    private Fighter.State lastPlayerState = Fighter.State.IDLE, lastBotState = Fighter.State.IDLE;
    private int lastPlayerHp = Fighter.MAX_HP, lastBotHp = Fighter.MAX_HP;
    private int arcadeScore;
    private final Fighter player, bot;
    private final BotBrain brain;
    private final TouchControls controls;
    private final Cmd botCmd = new Cmd();
    private final Array<Projectile> projs = new Array<>();
    /** Efectos de impacto de los proyectiles (x, y, direccion, tiempo, dibujo). */
    private final Array<float[]> hits = new Array<>();
    private final Array<com.badlogic.gdx.graphics.g2d.TextureRegion> hitRegions = new Array<>();
    private final Rectangle projR = new Rectangle();
    private com.badlogic.gdx.graphics.Texture bgTex;
    private final Rectangle atk = new Rectangle(), hurt = new Rectangle();
    private final Button gear, btnResume, btnQuit, btnRematch, btnMenu;
    private final SettingsPanel sp;
    private boolean paused, over, result, playerWon, spawned;
    private float introT, overT;

    public GameScreen(FightGame game, Roster.Entry pe, CharacterData pd, Roster.Entry be, CharacterData bd) {
        this(game, pe, pd, be, bd, false);
    }

    public GameScreen(FightGame game, Roster.Entry pe, CharacterData pd, Roster.Entry be, CharacterData bd, boolean arcade) {
        super(game);
        this.arcade = arcade;
        game.audio.playMusic("fight_bgm", game.settings.musicEnabled);
        pData = pd;
        bData = bd;
        player = new Fighter(pe, pd, GROUND_Y);
        bot = new Fighter(be, bd, GROUND_Y);
        brain = new BotBrain(bot, player);
        controls = new TouchControls(game, vp);
        gear = new Button("", () -> setPaused(true));
        gear.plain = true;
        btnResume = new Button("CONTINUAR", () -> setPaused(false));
        btnQuit = new Button("SALIR AL MENÚ", this::quit);
        btnRematch = new Button("REVANCHA", this::resetMatch);
        btnMenu = new Button("MENÚ PRINCIPAL", this::quit);
        sp = new SettingsPanel(game, () -> controls.layout(ww()));
        buttons.add(gear);
        buttons.add(btnResume);
        buttons.addAll(sp.buttons);
        buttons.add(btnQuit);
        buttons.add(btnRematch);
        buttons.add(btnMenu);
        refreshButtons();
    }

    private void resetMatch() {
        float w = Math.max(ww(), FightGame.W);
        player.reset(w * 0.30f, 1);
        lastPlayerState = lastBotState = Fighter.State.IDLE;
        lastPlayerHp = lastBotHp = Fighter.MAX_HP;
        bot.reset(w * 0.70f, -1);
        brain.reset();
        projs.clear();
        hits.clear();
        hitRegions.clear();
        bgTex = game.assets.tex(game.stages.resolve(game.settings.stage).path());   // ALEATORIO: uno nuevo en cada revancha
        controls.release();
        paused = false;
        over = false;
        result = false;
        introT = 0f;
        overT = 0f;
        refreshButtons();
    }

    private void setPaused(boolean p) {
        paused = p;
        if (p) controls.release();
        refreshButtons();
    }

    private void quit() {
        game.setScreen(new MenuScreen(game));
    }

    private void refreshButtons() {
        gear.visible = !paused && !result;
        btnResume.visible = paused;
        sp.setVisible(paused);
        btnQuit.visible = paused;
        btnRematch.visible = result;
        btnMenu.visible = result;
    }

    @Override
    protected void layout() {
        float ww = ww(), cx = ww / 2f;
        controls.layout(ww);
        gear.set(cx - 45f, FightGame.H - 110f, 90f, 90f);
        float bw = 540f, bh = 60f, gap = 10f, top = 640f - 60f;
        btnResume.set(cx - bw / 2f, top - bh, bw, bh);
        sp.layout(cx, top - bh - gap, bw, bh, gap);
        btnQuit.set(cx - bw / 2f, top - bh - gap - 4f * (bh + gap) - bh, bw, bh);
        btnRematch.set(cx - 250f, 345f, 500f, 76f);
        btnMenu.set(cx - 250f, 250f, 500f, 76f);

        if (!spawned) {
            spawned = true;
            resetMatch();
        }
    }

    @Override
    protected void update(float dt) {
        float ww = ww();
        player.minX = bot.minX = 90f;
        player.maxX = bot.maxX = ww - 90f;

        if (paused || !spawned) return;
        introT += dt;
        boolean fight = introT >= INTRO && !over;
        Cmd pc = fight ? controls.poll() : controls.idle();
        if (fight) brain.update(dt, botCmd, game.settings.botDifficulty); else botCmd.clear();
        player.update(dt, pc, bot);
        bot.update(dt, botCmd, player);
        separate();
        strike(player, bot);
        strike(bot, player);
        collect(player);
        collect(bot);
        moveProjectiles(dt, ww);
        for (int i = hits.size - 1; i >= 0; i--) {
            hits.get(i)[3] += dt;
            if (hits.get(i)[3] > 0.30f) {
                hits.removeIndex(i);
                hitRegions.removeIndex(i);
            }
        }
        if (!over && (player.state == Fighter.State.DEAD || bot.state == Fighter.State.DEAD)) {
            over = true;
            overT = 0f;
            playerWon = bot.state == Fighter.State.DEAD;
            if (player.state != Fighter.State.DEAD) player.celebrate = true;
            if (bot.state != Fighter.State.DEAD) bot.celebrate = true;
            controls.release();
        }
        if (over && !result) {
            overT += dt;
            if (overT > 1.6f) {
                result = true;
                if (arcade) {
                    arcadeScore = playerWon ? 1000 + player.hp * 10 : 0;
                    if (playerWon) game.settings.arcadeWins++;
                    if (arcadeScore > game.settings.arcadeBestScore) game.settings.arcadeBestScore = arcadeScore;
                    game.settings.save();
                }
                refreshButtons();
            }
        }
    }

    private void playCharacterEvents(Fighter f, String id, boolean isPlayer) {
        Fighter.State old = isPlayer ? lastPlayerState : lastBotState;
        int oldHp = isPlayer ? lastPlayerHp : lastBotHp;
        if (f.hp < oldHp) game.audio.effect(id, f.state == Fighter.State.DEAD ? "ko" : "hit", game.settings.effectsEnabled);
        if (f.state != old) {
            String action = null;
            switch (f.state) {
                case WALK: case RUN: action = "walk"; break;
                case JUMP: action = "jump"; break;
                case ATTACK: action = "attack"; break;
                case SPECIAL: action = "special"; break;
                case CROUCH: action = "defend"; break;
                case DEAD: action = "ko"; break;
                default: break;
            }
            if (action != null) game.audio.effect(id, action, game.settings.effectsEnabled);
        }
        if (isPlayer) { lastPlayerState = f.state; lastPlayerHp = f.hp; }
        else { lastBotState = f.state; lastBotHp = f.hp; }
    }

    private void collect(Fighter f) {
        if (f.shot == null) return;
        Projectile p = f.shot;
        f.shot = null;
        projs.add(p);
        // De cerca: si el rival esta pegado (entre el cuerpo del tirador y la punta del proyectil),
        // el proyectil nace "detras" de el y nunca lo tocaba; asi que lo golpea en el acto.
        Fighter target = p.owner == player ? bot : player;
        if (target.canBeStruck()) {
            target.hurtBox(hurt);
            p.box(projR);
            float x0 = Math.min(p.owner.x, projR.x), x1 = Math.max(p.owner.x, projR.x + projR.width);
            projR.set(x0, projR.y, x1 - x0, projR.height);
            if (projR.overlaps(hurt)) {
                target.takeHit(p.dir, p.damage);
                p.dead = true;
                if (p.def().impact != null) {
                    hits.add(new float[]{target.x - p.dir * target.cd.bodyW * 0.25f, p.y, p.dir, 0f});
                    hitRegions.add(p.def().impact);
                }
            }
        }
    }

    /** Mueve los proyectiles del especial y aplica el dano (de lejos o de cerca). */
    private void moveProjectiles(float dt, float ww) {
        for (int i = projs.size - 1; i >= 0; i--) {
            Projectile p = projs.get(i);
            p.update(dt, GROUND_Y);
            Fighter target = p.owner == player ? bot : player;
            if (!p.dead && target.canBeStruck()) {
                target.hurtBox(hurt);
                p.box(projR);
                if (projR.overlaps(hurt)) {
                    target.takeHit(p.dir, p.damage);
                    p.dead = true;
                    if (p.def().impact != null) {
                        hits.add(new float[]{p.x, p.y, p.dir, 0f});
                        hitRegions.add(p.def().impact);
                    }
                }
            }
            if (p.dead || p.x < -300f || p.x > ww + 300f) projs.removeIndex(i);
        }
    }

    /** Evita que los luchadores se atraviesen (si uno salta alto, puede pasar por encima). */
    private void separate() {
        if (player.state == Fighter.State.DEAD || bot.state == Fighter.State.DEAD) return;
        // Quien esta tirado en el piso no empuja.
        if (player.state == Fighter.State.DOWN || bot.state == Fighter.State.DOWN) return;
        float dx = bot.x - player.x, min = 64f;
        float vert = Math.min(player.hurtH(), bot.hurtH()) * 0.6f;
        if (Math.abs(dx) < min && Math.abs(player.y - bot.y) < vert) {
            float push = (min - Math.abs(dx)) / 2f, dir = dx >= 0f ? 1f : -1f;
            player.x = MathUtils.clamp(player.x - dir * push, player.minX, player.maxX);
            bot.x = MathUtils.clamp(bot.x + dir * push, bot.minX, bot.maxX);
        }
    }

    private void strike(Fighter a, Fighter d) {
        if (d.canBeStruck() && a.attackBox(atk)) {          // golpe normal
            d.hurtBox(hurt);
            if (atk.overlaps(hurt)) {
                a.markHit();
                d.takeHit(a.facing);
            }
        }
    }

    @Override
    protected void draw(SpriteBatch b) {
        Assets a = game.assets;
        float ww = ww(), cx = ww / 2f;
        b.setColor(Color.WHITE);

        // Fondo del escenario
        b.draw(bgTex != null ? bgTex : a.bg, (ww - FightGame.MAX_W) / 2f, 0f, FightGame.MAX_W, FightGame.H);

        shadow(b, bot);
        shadow(b, player);
        bot.draw(b);
        player.draw(b);
        for (int i = 0; i < projs.size; i++) projs.get(i).draw(b);
        for (int i = 0; i < hits.size; i++) {
            float[] h = hits.get(i);
            com.badlogic.gdx.graphics.g2d.TextureRegion r = hitRegions.get(i);
            float w = r.getRegionWidth() * CharacterData.SCALE, hh = r.getRegionHeight() * CharacterData.SCALE;
            b.setColor(1f, 1f, 1f, 1f - h[3] / 0.30f);
            if (h[2] > 0f) b.draw(r, h[0] - w / 2f, h[1] - hh / 2f, w, hh);
            else b.draw(r, h[0] + w / 2f, h[1] - hh / 2f, -w, hh);
            b.setColor(Color.WHITE);
        }
        b.setColor(Color.WHITE);

        hud(b);
        controls.draw(b, a, player.specialReadyFrac(), player.specialCd);
        if (gear.visible) {
            float c = gear.pressed ? 0.7f : 1f;
            b.setColor(c, c, c, 1f);
            b.draw(a.ui("btn_gear"), gear.r.x, gear.r.y, gear.r.width, gear.r.height);
            b.setColor(Color.WHITE);
        }
        if (!over && introT < INTRO + 0.5f) {
            Ui.text(b, a.font, introT < INTRO * 0.5f ? "¡LISTOS!" : "¡PELEA!", cx, 440f, 6f, Ui.GOLD);
        }
        if (over && !result) Ui.text(b, a.font, "K.O.", cx, 440f, 9f, Ui.RED);
        if (paused) {
            Ui.rect(b, a.white, 0f, 0f, ww, FightGame.H, 0f, 0f, 0f, 0.6f);
            a.panel.draw(b, cx - 330f, 80f, 660f, 580f);
            Ui.text(b, a.font, "PAUSA", cx, 630f, 4f, Ui.GOLD);
        }
        if (result) {
            Ui.rect(b, a.white, 0f, 0f, ww, FightGame.H, 0f, 0f, 0f, 0.6f);
            a.panel.draw(b, cx - 330f, 200f, 660f, 330f);
            Ui.text(b, a.font, playerWon ? "¡GANASTE!" : "PERDISTE", cx, 475f, 5f, playerWon ? Ui.GOLD : Ui.RED);
            if (arcade) {
                Ui.text(b, a.font, "PUNTOS: " + arcadeScore, cx, 395f, 2.5f, Ui.CREAM);
                Ui.text(b, a.font, "VICTORIAS: " + game.settings.arcadeWins + "   RÉCORD: " + game.settings.arcadeBestScore, cx, 350f, 1.5f, Ui.GOLD);
            }
        }
        drawButtons(b);
    }

    private void shadow(SpriteBatch b, Fighter f) {
        float k = MathUtils.clamp(1f - (f.y - GROUND_Y) / 500f, 0.4f, 1f);
        float w = 130f * k, h = 32f * k;
        b.draw(game.assets.ui("shadow"), f.x - w / 2f, GROUND_Y - h / 2f - 6f, w, h);
    }

    private void hud(SpriteBatch b) {
        Assets a = game.assets;
        float ww = ww(), bw = Math.min(480f, ww / 2f - 100f), bh = 44f, y = FightGame.H - 36f - bh;
        bar(b, a, 30f, y, bw, bh, player.hp / (float) Fighter.MAX_HP, false);
        bar(b, a, ww - 30f - bw, y, bw, bh, bot.hp / (float) Fighter.MAX_HP, true);
        Ui.textLeft(b, a.font, player.name, 34f, y + bh + 22f, 2f, Ui.CREAM);
        Ui.textRight(b, a.font, bot.name, ww - 34f, y + bh + 22f, 2f, Ui.CREAM);
    }

    private void bar(SpriteBatch b, Assets a, float x, float y, float w, float h, float frac, boolean rtl) {
        b.setColor(Color.WHITE);
        a.bar.draw(b, x, y, w, h);
        float in = 12f;
        frac = MathUtils.clamp(frac, 0f, 1f);
        float fw = (w - 2f * in) * frac;
        if (fw > 0f) {
            if (frac > 0.5f) b.setColor(0.35f, 0.80f, 0.30f, 1f);
            else if (frac > 0.25f) b.setColor(0.95f, 0.80f, 0.20f, 1f);
            else b.setColor(0.90f, 0.25f, 0.20f, 1f);
            float fx = rtl ? x + w - in - fw : x + in;
            b.draw(a.white, fx, y + in, fw, h - 2f * in);
            b.setColor(Color.WHITE);
        }
    }

    @Override
    protected void onBack() {
        if (result) quit(); else setPaused(!paused);
    }

    @Override
    public void pause() {
        if (!over) setPaused(true);
    }

    @Override
    public void hide() {
        pData.dispose();
        bData.dispose();
    }
}
