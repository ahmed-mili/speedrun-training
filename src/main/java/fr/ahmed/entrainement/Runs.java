package fr.ahmed.entrainement;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Les runs des maps qui ne gardent pas leurs temps, une par ligne dans config/speedrun-training/runs.jsonl.
 *  Toutes sont écrites, même celles qui ne comptent pas : changer un critère refait les records sans rien perdre. */
public final class Runs {
    static final int PERLES = 10, OBSIDIENNES = 10, BATONS = 6;

    public static final class Run {
        String date, map, type;
        int ticks, perles, obsidiennes, batons;

        boolean compte() {
            if (map.equals("bastions")) return perles >= PERLES && obsidiennes >= OBSIDIENNES;
            if (map.equals("blazes")) return batons >= BATONS;
            return true;
        }
    }

    private static final Path FICHIER = FabricLoader.getInstance().getConfigDir().resolve("speedrun-training").resolve("runs.jsonl");
    private static final List<Run> RUNS = Collections.synchronizedList(lire());

    private Runs() { }

    private static List<Run> lire() {
        List<Run> l = new ArrayList<>();
        if (!Files.exists(FICHIER)) return l;
        try {
            for (String s : Files.readAllLines(FICHIER, StandardCharsets.UTF_8)) {
                try {
                    Run r = new Gson().fromJson(s, Run.class);
                    if (r != null && r.map != null && r.type != null) l.add(r);
                } catch (RuntimeException e) {
                    System.err.println("[Speedrun Training] ligne illisible ignorée : " + s);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return l;
    }

    static void ajouter(Run r) {
        RUNS.add(r);
        try {
            Files.createDirectories(FICHIER.getParent());
            // Le saut de ligne du début isole une ligne coupée par un arrêt brutal.
            Files.write(FICHIER, ("\n" + new Gson().toJson(r) + "\n").getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Nombre d'essais, comptés ou non. */
    static int essais(String map, String type) {
        int n = 0;
        synchronized (RUNS) {
            for (Run r : RUNS) if (r.map.equals(map) && r.type.equals(type)) n++;
        }
        return n;
    }

    /** Moyenne en ticks des dix derniers essais comptés, 0 s'il y en a moins de deux. */
    static int moyenne(String map, String type) {
        int n = 0, total = 0;
        synchronized (RUNS) {
            for (int i = RUNS.size() - 1; i >= 0 && n < 10; i--) {
                Run r = RUNS.get(i);
                if (!r.map.equals(map) || !r.type.equals(type) || !r.compte()) continue;
                n++;
                total += r.ticks;
            }
        }
        return n < 2 ? 0 : Math.round(total / (float) n);
    }

    /** « moyenne 1:40.20 · 14 essais », vide tant qu'il n'y a pas d'essai. */
    static String progres(String map, String type) {
        int n = essais(map, type), m = moyenne(map, type);
        if (n == 0) return "";
        return (m == 0 ? "" : Langue.t("moyenne ", "average ") + Maps.temps(m) + " · ") + n + (n > 1 ? Langue.t(" essais", " runs") : Langue.t(" essai", " run"));
    }

    /** Meilleur temps en ticks, 0 s'il n'y en a pas. */
    static int record(String map, String type) {
        int m = 0;
        synchronized (RUNS) {
            for (Run r : RUNS) if (r.map.equals(map) && r.type.equals(type) && r.compte() && (m == 0 || r.ticks < m)) m = r.ticks;
        }
        return m;
    }
}
