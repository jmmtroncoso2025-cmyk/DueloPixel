package com.duelopixel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Array;

/**
 * Lista de escenarios (assets/bg/stages.txt, lineas  id;NOMBRE). El dibujo de cada uno es assets/bg/<id>.png.
 * La eleccion del jugador se guarda en Settings.stage: el id de un escenario o RANDOM (uno al azar en cada pelea).
 */
public class Stages {
    public static final String RANDOM = "random";
    public static final int MAX = 7;   // la casilla ALEATORIO es la octava de la pantalla

    public static class Entry {
        public final String id, name;
        public Entry(String id, String name) {
            this.id = id;
            this.name = name;
        }
        public String path() {
            return "bg/" + id + ".png";
        }
    }

    public final Array<Entry> list = new Array<>();

    public Stages() {
        FileHandle f = Gdx.files.internal("bg/stages.txt");
        if (f.exists()) {
            for (String line : f.readString("UTF-8").split("\\r?\\n")) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#") || list.size >= MAX) continue;
                String[] p = line.split(";");
                String id = p[0].trim();
                if (!Gdx.files.internal("bg/" + id + ".png").exists()) continue;
                list.add(new Entry(id, p.length > 1 ? p[1].trim() : id.toUpperCase()));
            }
        }
        if (list.size == 0) list.add(new Entry("forest", "BOSQUE"));
    }

    public Entry find(String id) {
        for (Entry e : list) if (e.id.equals(id)) return e;
        return null;
    }

    /** Escenario para esta pelea: el elegido, o uno al azar si la opcion es ALEATORIO (o el id ya no existe). */
    public Entry resolve(String choice) {
        Entry e = RANDOM.equals(choice) ? null : find(choice);
        return e != null ? e : list.random();
    }

    /** Nombre para mostrar de la eleccion actual. */
    public String label(String choice) {
        Entry e = RANDOM.equals(choice) ? null : find(choice);
        return e != null ? e.name : "ALEATORIO";
    }
}
