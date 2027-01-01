package fr.ahmed.entrainement;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Les quatre maps, prises chez leurs auteurs et posées dans saves. Elles n'ont pas de licence : on ne les redistribue pas. */
public final class Telechargement {
    enum Etat { ABSENTE, ATTENTE, TELECHARGE, INSTALLE, PRETE, ERREUR }

    /** Dans l'ordre d'une vraie run. L'empreinte porte sur le contenu, pas sur le zip, que GitHub peut recompresser. */
    enum Carte {
        PORTAIL("portal", "Portal Practice", "Mescht", "Portail du Nether", "Nether Portal", "flint_and_steel",
                "https://github.com/Mescht/Portal-Practice/archive/33d277472751deb001587d6c5c7025d73c9d54f2.zip", 4483224,
                "bef42a891daaad36821c31e3cf16d49d6e08535889d26088dd2fa731e90922a9"),
        BASTIONS("LBP3", "Bastion Practice", "LlamaPag", "Bastions", "Bastions", "gold_ingot",
                "https://github.com/LlamaPag/bastion/releases/download/3.15.0/LBP.3.15.0.zip", 26327558,
                "5efbae840a873138f8f4363a53b1147823b3f940a0d11e6cb6d611cbf03b109a"),
        BLAZES("blaze", "Blaze Practice", "Mescht", "Blazes", "Blazes", "blaze_rod",
                "https://github.com/Mescht/Blaze-Practice/releases/download/v1.1.0/Blaze.Practice.v1.1.0.zip", 3742011,
                "3c1b983a7ac02106ad382bd6ac67ba5295d89fe6560a0e4fc861f3e3ce55404a"),
        DRAGON("end-practice-map", "End Practice", "ryguy2k4", "Dragon", "Dragon", "ender_eye",
                "https://github.com/ryguy2k4/ryguy2k4endpractice/releases/download/v3.4.0/_Ryguy2k4_End_Practice_v3.4.0-1.16.1.zip", 15571365,
                "1c570b6ddb4edfb1a6be24d91e516cb13d0d2bd805fbd8de96fa8d7b77b542fb");

        /** Datapack qui permet de reconnaître la map, quel que soit le nom du monde. */
        final String datapack;
        final String dossier, auteur, fr, en, objet;
        private final String url, empreinte;
        final int taille;
        volatile Etat etat = Etat.ABSENTE;
        volatile int pourcent;

        Carte(String datapack, String dossier, String auteur, String fr, String en, String objet, String url, int taille, String empreinte) {
            this.datapack = datapack;
            this.dossier = dossier;
            this.auteur = auteur;
            this.fr = fr;
            this.en = en;
            this.objet = objet;
            this.url = url;
            this.taille = taille;
            this.empreinte = empreinte;
        }
    }

    private static final Path DOSSIER = FabricLoader.getInstance().getConfigDir().resolve("speedrun-training");
    /** Présent quand les maps ont toutes été là une fois : ensuite, une map supprimée ne revient que si on la demande. */
    private static final Path FAIT = DOSSIER.resolve("maps-installees");
    private static final ExecutorService FILE = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Téléchargement des maps");
        t.setDaemon(true);
        return t;
    });
    /** Change à chaque map installée : le menu sait alors qu'il doit relire les mondes. */
    static volatile int installees;
    private static boolean commence;

    private Telechargement() { }

    /** À l'ouverture du menu. */
    static void premierLancement(Set<Carte> presentes, Path saves) {
        if (Files.exists(FAIT)) return;
        if (presentes.size() == Carte.values().length) {
            try {
                Files.createDirectories(DOSSIER);
                Files.createFile(FAIT);
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else if (!commence) {
            for (Carte c : Carte.values()) if (!presentes.contains(c)) demander(c, saves);
        }
        commence = true;
    }

    static boolean enCours() {
        for (Carte c : Carte.values()) if (occupee(c)) return true;
        return false;
    }

    static boolean occupee(Carte c) {
        return c.etat == Etat.ATTENTE || c.etat == Etat.TELECHARGE || c.etat == Etat.INSTALLE;
    }

    static void demander(Carte c, Path saves) {
        if (occupee(c)) return;
        c.pourcent = 0;
        c.etat = Etat.ATTENTE;
        FILE.execute(() -> {
            Path zip = DOSSIER.resolve("maps").resolve(c.name() + ".zip"), brut = DOSSIER.resolve("maps").resolve(c.name());
            try {
                supprimer(brut); // reste d'un téléchargement interrompu
                Files.createDirectories(brut);
                c.etat = Etat.TELECHARGE;
                telecharger(c, zip);
                c.etat = Etat.INSTALLE;
                if (!extraire(zip, brut).equals(c.empreinte)) throw new IOException("contenu différent de celui attendu");
                Files.createDirectories(saves);
                Path monde = saves.resolve(c.dossier);
                for (int i = 2; Files.exists(monde); i++) monde = saves.resolve(c.dossier + " (" + i + ")");
                deplacer(brut, monde);
                c.etat = Etat.PRETE;
                installees++;
            } catch (IOException | RuntimeException e) {
                System.err.println("[Speedrun Training] " + c.dossier + " : " + e);
                c.etat = Etat.ERREUR;
            }
            try {
                Files.deleteIfExists(zip);
                supprimer(brut);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    private static void telecharger(Carte c, Path zip) throws IOException {
        try (InputStream in = MiseAJour.ouvrir(c.url); OutputStream out = Files.newOutputStream(zip)) {
            byte[] b = new byte[65536];
            long fait = 0;
            for (int n; (n = in.read(b)) > 0; ) {
                out.write(b, 0, n);
                fait += n;
                if (fait > c.taille * 2L) throw new IOException("fichier bien plus gros que prévu");
                c.pourcent = (int) Math.min(99, fait * 100 / c.taille);
            }
        }
    }

    /** Sort le contenu du seul dossier que contient le zip et rend son empreinte. */
    private static String extraire(Path zip, Path ou) throws IOException {
        MessageDigest tout = Remplacer.condense();
        try (ZipFile z = new ZipFile(zip.toFile())) {
            List<String> noms = new ArrayList<>();
            for (ZipEntry e : Collections.list(z.entries())) if (!e.isDirectory()) noms.add(e.getName());
            Collections.sort(noms);
            for (String nom : noms) {
                String court = nom.substring(nom.indexOf('/') + 1);
                Path f = ou.resolve(court).normalize();
                if (!f.startsWith(ou)) throw new IOException("chemin interdit : " + nom);
                Files.createDirectories(f.getParent());
                MessageDigest d = Remplacer.condense();
                try (InputStream in = new DigestInputStream(z.getInputStream(z.getEntry(nom)), d)) {
                    Files.copy(in, f);
                }
                tout.update((court + "\n").getBytes(StandardCharsets.UTF_8));
                tout.update(d.digest());
            }
        }
        return Remplacer.hexa(tout);
    }

    /** L'antivirus garde parfois un fichier tout neuf quelques instants. */
    private static void deplacer(Path de, Path vers) throws IOException {
        for (int i = 0; ; i++) {
            try {
                Files.move(de, vers);
                return;
            } catch (AccessDeniedException e) {
                if (i == 20) throw e;
                try {
                    Thread.sleep(500);
                } catch (InterruptedException x) {
                    throw new IOException(x);
                }
            }
        }
    }

    private static void supprimer(Path d) throws IOException {
        if (!Files.exists(d)) return;
        List<Path> l = new ArrayList<>();
        try (java.util.stream.Stream<Path> s = Files.walk(d)) {
            s.forEach(l::add);
        }
        for (int i = l.size() - 1; i >= 0; i--) Files.delete(l.get(i));
    }
}
