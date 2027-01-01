package fr.ahmed.entrainement;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;

/** Cherche la dernière version au lancement, la télécharge, et l'installe quand le jeu se ferme.
 *  Un fichier vide config/speedrun-training/no-update coupe tout. */
public final class MiseAJour {
    private static final String ID = "speedrun-training";
    private static final String DEPOT = "https://github.com/ahmed-mili/speedrun-training/releases/latest/download/";

    /** Version téléchargée et vérifiée, null tant qu'il n'y en a pas. */
    public static volatile String prete;
    /** L'écran « relance le jeu » n'est montré qu'une fois. */
    public static boolean annoncee;

    private static final class Version {
        String version, sha256;
    }

    private MiseAJour() { }

    public static void chercher() {
        ModContainer mod = FabricLoader.getInstance().getModContainer(ID).orElse(null);
        if (mod == null || mod.getOrigin().getKind() != ModOrigin.Kind.PATH) return;
        List<Path> chemins = mod.getOrigin().getPaths();
        Path dossier = FabricLoader.getInstance().getConfigDir().resolve(ID);
        if (chemins.size() != 1 || !chemins.get(0).toString().endsWith(".jar") || Files.exists(dossier.resolve("no-update"))) return;
        Thread t = new Thread(() -> {
            try {
                installer(mod.getMetadata().getVersion().getFriendlyString(), chemins.get(0), dossier);
            } catch (IOException | RuntimeException e) {
                System.out.println("[Speedrun Training] pas de mise à jour : " + e);
            }
        }, "Mise à jour " + ID);
        t.setDaemon(true);
        t.start();
    }

    private static void installer(String actuelle, Path jar, Path dossier) throws IOException {
        Version v;
        try (Reader r = new InputStreamReader(ouvrir(DEPOT + "version.json"), StandardCharsets.UTF_8)) {
            v = new Gson().fromJson(r, Version.class);
        }
        Path neuf = dossier.resolve("maj.jar");
        if (v == null || v.version == null || v.sha256 == null || !plusRecente(v.version, actuelle)) {
            Files.deleteIfExists(neuf);
            return;
        }
        Files.createDirectories(dossier);
        try (InputStream in = ouvrir(DEPOT + ID + ".jar")) {
            Files.copy(in, neuf, StandardCopyOption.REPLACE_EXISTING);
        }
        if (!Remplacer.sha256(neuf).equals(v.sha256)) throw new IOException("fichier reçu différent de celui annoncé");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                Path java = Paths.get(System.getProperty("java.home"), "bin");
                java = Files.exists(java.resolve("javaw.exe")) ? java.resolve("javaw.exe") : java.resolve("java");
                new ProcessBuilder(java.toString(), "-cp", neuf.toAbsolutePath().toString(), Remplacer.class.getName(),
                        neuf.toAbsolutePath().toString(), jar.toAbsolutePath().toString(), v.sha256)
                        .redirectErrorStream(true).redirectOutput(dossier.resolve("maj.log").toFile()).start();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }));
        prete = v.version;
        System.out.println("[Speedrun Training] version " + v.version + " prête, installée à la fermeture du jeu");
    }

    static InputStream ouvrir(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent", ID);
        if (c.getResponseCode() != 200) throw new IOException("réponse " + c.getResponseCode() + " de " + url);
        return c.getInputStream();
    }

    /** Compare deux versions du type 1.10.2, nombre par nombre. */
    static boolean plusRecente(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int d = (i < x.length ? Integer.parseInt(x[i]) : 0) - (i < y.length ? Integer.parseInt(y[i]) : 0);
            if (d != 0) return d > 0;
        }
        return false;
    }
}
