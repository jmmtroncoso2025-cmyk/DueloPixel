package com.duelopixel;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Array;

/**
 * Lista de personajes por categoria. Se lee de assets/characters/roster.txt:
 *
 *   [SLASHER]
 *   jason;JASON
 *   [SUPERS]
 *   [ANIME]
 *
 * Cada encabezado [CATEGORIA] abre una categoria; debajo van sus personajes (id;NOMBRE).
 * Para agregar uno: copia su carpeta a assets/characters/<id>/ y anade la linea bajo su categoria.
 */
public class Roster {
    /** Categorias (pestanas) de la pantalla de seleccion. Las vacias muestran casillas VACIO. */
    public static final String[] CATEGORIES = {"SLASHER", "SUPERS", "ANIME"};
    /** Casillas por categoria (las libres salen como VACIO). */
    public static final int SLOTS = 8;

    public static class Entry {
        public final String id, name;
        public final int category;
        public Entry(String id, String name, int category) {
            this.id = id;
            this.name = name;
            this.category = category;
        }
    }

    /** Todos los personajes (de todas las categorias): de aqui se elige el rival. */
    public final Array<Entry> entries = new Array<>();
    private final Array<Array<Entry>> byCategory = new Array<>();

    public Roster() {
        for (int i = 0; i < CATEGORIES.length; i++) byCategory.add(new Array<Entry>());
        FileHandle f = Gdx.files.internal("characters/roster.txt");
        if (!f.exists()) return;
        int cur = 0;   // las lineas sin encabezado van a la primera categoria
        for (String line : f.readString("UTF-8").split("\\r?\\n")) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("[") && line.endsWith("]")) {
                cur = indexOf(line.substring(1, line.length() - 1).trim());
                continue;
            }
            if (cur < 0) continue;   // categoria desconocida: se ignora
            String[] p = line.split(";");
            String id = p[0].trim();
            String name = p.length > 1 ? p[1].trim() : id.toUpperCase();
            Array<Entry> list = byCategory.get(cur);
            if (list.size < SLOTS) {
                Entry e = new Entry(id, name, cur);
                list.add(e);
                entries.add(e);
            }
        }
    }

    public Array<Entry> inCategory(int c) {
        return byCategory.get(c);
    }

    private static int indexOf(String name) {
        for (int i = 0; i < CATEGORIES.length; i++) if (CATEGORIES[i].equalsIgnoreCase(name)) return i;
        return -1;
    }
}
