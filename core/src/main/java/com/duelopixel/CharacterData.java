package com.duelopixel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;

/**
 * Carga TODOS los fotogramas de un personaje desde assets/characters/<id>/ con la estructura:
 *   1_IDLE  2_WALK  3_RUN  4_JUMP_FALL  5_CROUCH  6_ATTACK  7_DAMAGE_DIE   (frame_01.png, frame_02.png ...)
 * Opcional: 8_DEFEND = defensa (5 fotogramas: guardia, chispas al bloquear, machete arriba, bajando, regreso).
 * Opcional: 9_SPECIAL = ataque especial (+ proj.png y special.txt).
 * Los fotogramas pueden tener tamanos distintos: se alinean por los pies y por el centro de la cabeza.
 */
public class CharacterData implements Disposable {
    /** Tamano en pantalla: los sprites originales usan pixeles de 4x4, asi quedan de 2x2. */
    public static final float SCALE = 0.5f;

    public static class Frame {
        public TextureRegion region;
        public float anchorX, w, h;   // en pixeles del sprite original
        public float tipX, tipY;      // punta mas a la derecha (boca del arma / mano): de ahi sale el proyectil
    }

    public final String id;
    public final Array<Frame> idle, walk, run, jump, crouch, attack, defend, hurt, die, special;
    /** Opcionales: 10_ATTACK2 = ataque en el aire (si falta, se usa 6_ATTACK) y 11_WIN = festejo del ganador (vacio si falta). */
    public final Array<Frame> airAttack, win;
    /** true si el personaje trae su propia animacion de defensa (carpeta 8_DEFEND, 3 o mas fotogramas). */
    public final boolean defendOwn;
    /** true si trae la carpeta 9_SPECIAL (ataque especial). */
    public final boolean hasSpecial;
    /** Parametros del ataque especial (special.txt + proj.png); null si no tiene. */
    public final SpecialDef spec;
    public final float scale, bodyW, standH, crouchH, reach;
    private final Array<Texture> textures = new Array<>();

    /** Ajustes del ataque especial: se leen de special.txt (clave=valor) y del dibujo proj.png. */
    public static class SpecialDef {
        public int fire = 2;               // fotograma (desde 0) en el que sale el proyectil
        public float frameTime = 0.09f;    // segundos por fotograma
        public int damage = 12;
        public float speed = 900f, vy = 0f, gravity = 0f, spin = 0f, cooldown = 3f;
        public float dash = 0f;            // embestida hacia delante (px/s) durante 3 fotogramas desde "fire"
        public TextureRegion region;       // dibujo del proyectil (mira a la derecha)
        public TextureRegion region2;      // opcional (proj2.png): segundo dibujo; el proyectil alterna entre los dos
        public TextureRegion impact;       // opcional (impact.png): efecto que aparece donde golpea
    }

    public CharacterData(String id) {
        this.id = id;
        String base = "characters/" + id + "/";
        idle = load(base + "1_IDLE");
        if (idle.size == 0) throw new GdxRuntimeException("Falta la carpeta 1_IDLE en " + base);
        walk = or(load(base + "2_WALK"), idle);
        run = or(load(base + "3_RUN"), walk);
        jump = or(load(base + "4_JUMP_FALL"), idle);
        crouch = or(load(base + "5_CROUCH"), idle);
        attack = or(load(base + "6_ATTACK"), idle);
        airAttack = or(load(base + "10_ATTACK2"), attack);
        win = load(base + "11_WIN");
        Array<Frame> dfn = load(base + "8_DEFEND");
        defendOwn = dfn.size > 0;
        defend = or(dfn, crouch);
        special = load(base + "9_SPECIAL");
        hasSpecial = special.size > 0;
        spec = hasSpecial ? loadSpec(base) : null;
        Array<Frame> dd = or(load(base + "7_DAMAGE_DIE"), idle);
        Array<Frame> h = new Array<>();
        Array<Frame> d = new Array<>();
        for (int i = 0; i < dd.size; i++) {
            if (i < 2) h.add(dd.get(i)); else d.add(dd.get(i));
        }
        hurt = h;
        die = d.size > 0 ? d : h;

        scale = SCALE;
        Frame i0 = idle.get(0);
        bodyW = i0.w * scale * 0.55f;
        standH = i0.h * scale;
        crouchH = crouch.get(crouch.size - 1).h * scale;   // el ultimo cuadro del agachado es el ya agachado
        float sum = 0f;
        int cnt = 0;
        for (int i = atkStart(); i <= atkEnd(); i++) {
            Frame f = attack.get(i);
            sum += (f.w - f.anchorX) * scale;
            cnt++;
        }
        reach = Math.max(bodyW, sum / cnt * 0.9f);
    }

    /** Fotogramas del golpe que hacen dano (el barrido del arma). */
    public int atkStart() { return atkStart(attack.size); }
    public int atkEnd() { return atkEnd(attack.size); }
    public static int atkStart(int n) { return n >= 4 ? 2 : Math.min(1, n - 1); }
    public static int atkEnd(int n) { return n >= 4 ? 3 : n - 1; }

    private SpecialDef loadSpec(String base) {
        SpecialDef d = new SpecialDef();
        FileHandle cfg = Gdx.files.internal(base + "special.txt");
        if (cfg.exists()) {
            for (String line : cfg.readString("UTF-8").split("\\r?\\n")) {
                line = line.trim();
                int eq = line.indexOf('=');
                if (line.isEmpty() || line.startsWith("#") || eq < 0) continue;
                String k = line.substring(0, eq).trim();
                float v;
                try {
                    v = Float.parseFloat(line.substring(eq + 1).trim());
                } catch (NumberFormatException e) {
                    continue;
                }
                if (k.equals("fire")) d.fire = (int) v;
                else if (k.equals("frame")) d.frameTime = v;
                else if (k.equals("damage")) d.damage = (int) v;
                else if (k.equals("speed")) d.speed = v;
                else if (k.equals("vy")) d.vy = v;
                else if (k.equals("gravity")) d.gravity = v;
                else if (k.equals("spin")) d.spin = v;
                else if (k.equals("cooldown")) d.cooldown = v;
                else if (k.equals("dash")) d.dash = v;
            }
        }
        d.fire = Math.max(0, Math.min(d.fire, special.size - 1));
        FileHandle pf = Gdx.files.internal(base + "proj.png");
        Texture t = new Texture(pf.exists() ? pf : Gdx.files.internal("ui/white.png"));
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        textures.add(t);
        d.region = new TextureRegion(t);
        d.region2 = optionalRegion(base + "proj2.png");
        d.impact = optionalRegion(base + "impact.png");
        return d;
    }

    private TextureRegion optionalRegion(String path) {
        FileHandle fh = Gdx.files.internal(path);
        if (!fh.exists()) return null;
        Texture t = new Texture(fh);
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        textures.add(t);
        return new TextureRegion(t);
    }

    private static Array<Frame> or(Array<Frame> a, Array<Frame> fallback) {
        return a.size > 0 ? a : fallback;
    }

    public static Pixmap cleanPixmap(Pixmap src) {
        Pixmap pm = src;
        if (src.getFormat() != Pixmap.Format.RGBA8888) {
            pm = new Pixmap(src.getWidth(), src.getHeight(), Pixmap.Format.RGBA8888);
            pm.setBlending(Pixmap.Blending.None);
            pm.drawPixmap(src, 0, 0);
            src.dispose();
        }
        pm.setBlending(Pixmap.Blending.None);
        int w = pm.getWidth(), h = pm.getHeight();
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                int pixel = pm.getPixel(px, py);
                int r = (pixel >>> 24) & 0xff;
                int g = (pixel >>> 16) & 0xff;
                int b = (pixel >>> 8) & 0xff;
                int a = pixel & 0xff;

                // Si el píxel es transparente o semi-transparente (borde anti-alias blanco), o es blanco brillante en el borde
                if (a < 235) {
                    pm.drawPixel(px, py, 0x00000000);
                } else if (r > 190 && g > 190 && b > 190 && isEdgePixel(pm, px, py, w, h)) {
                    pm.drawPixel(px, py, 0x00000000);
                }
            }
        }
        return pm;
    }

    private Array<Frame> load(String dir) {
        Array<Frame> out = new Array<>();
        for (int i = 1; i < 100; i++) {
            FileHandle fh = Gdx.files.internal(dir + "/frame_" + (i < 10 ? "0" : "") + i + ".png");
            if (!fh.exists()) break;
            Pixmap pm = cleanPixmap(new Pixmap(fh));
            Frame f = new Frame();
            f.w = pm.getWidth();
            f.h = pm.getHeight();
            f.anchorX = headCenter(pm);
            int w = pm.getWidth(), h = pm.getHeight();

            // punta mas a la derecha del sprite (para saber donde nace el proyectil)
            int tx = -1;
            outer:
            for (int qx = w - 1; qx >= 0; qx--) {
                for (int qy = 0; qy < h; qy++) {
                    if ((pm.getPixel(qx, qy) & 0xff) > 200) { tx = qx; break outer; }
                }
            }
            float ty = h * 0.5f;
            if (tx >= 0) {
                long sy = 0, cn = 0;
                for (int qx = tx; qx >= Math.max(0, tx - 5); qx--) {
                    for (int qy = 0; qy < h; qy++) {
                        if ((pm.getPixel(qx, qy) & 0xff) > 200) { sy += qy; cn++; }
                    }
                }
                if (cn > 0) ty = h - sy / (float) cn;
            }
            f.tipX = tx >= 0 ? tx : w;
            f.tipY = ty;

            Texture t = new Texture(pm);
            t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            pm.dispose();
            textures.add(t);
            f.region = new TextureRegion(t);
            out.add(f);
        }
        return out;
    }

    private static boolean isEdgePixel(Pixmap pm, int x, int y, int w, int h) {
        int[] dx = {-1, 1, 0, 0, -1, 1, -1, 1};
        int[] dy = {0, 0, -1, 1, -1, -1, 1, 1};
        for (int i = 0; i < 8; i++) {
            int nx = x + dx[i], ny = y + dy[i];
            if (nx < 0 || nx >= w || ny < 0 || ny >= h) return true;
            if ((pm.getPixel(nx, ny) & 0xff) < 50) return true;
        }
        return false;
    }

    /** Centro horizontal de la cabeza (parte alta del sprite): sirve de "eje" del cuerpo. */
    private static float headCenter(Pixmap pm) {
        int w = pm.getWidth(), h = pm.getHeight();
        int rows = (int) (h * 0.4f);
        long sum = 0, cnt = 0;
        for (int y = 0; y < rows; y += 4) {
            for (int x = 0; x < w; x += 4) {
                if ((pm.getPixel(x, y) & 0xff) > 40) { sum += x; cnt++; }
            }
        }
        return cnt > 0 ? sum / (float) cnt : w / 2f;
    }

    @Override
    public void dispose() {
        for (Texture t : textures) t.dispose();
        textures.clear();
    }
}
