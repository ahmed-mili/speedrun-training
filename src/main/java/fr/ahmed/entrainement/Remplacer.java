package fr.ahmed.entrainement;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Petit programme lancé à la fermeture du jeu : Windows verrouille le jar du mod tant que le jeu tourne. N'utilise que Java. */
public final class Remplacer {
    private Remplacer() { }

    /** Arguments : nouveau jar, jar à remplacer, sha256 attendu. */
    public static void main(String[] a) throws Exception {
        Path neuf = Paths.get(a[0]), cible = Paths.get(a[1]), attente = Paths.get(a[1] + ".tmp");
        for (int i = 0; ; i++) {
            try {
                Files.copy(neuf, attente, StandardCopyOption.REPLACE_EXISTING);
                if (!sha256(attente).equals(a[2])) throw new IllegalStateException("fichier abimé : " + neuf);
                Files.move(attente, cible, StandardCopyOption.REPLACE_EXISTING);
                System.out.println("Mis à jour : " + cible);
                return;
            } catch (IOException e) {
                if (i == 120) {
                    Files.deleteIfExists(attente);
                    throw e; // une minute : une autre fenêtre du jeu garde le jar, ce sera pour la prochaine fois
                }
                Thread.sleep(500);
            }
        }
    }

    static String sha256(Path f) throws IOException {
        MessageDigest d = condense();
        try (InputStream in = Files.newInputStream(f)) {
            byte[] b = new byte[65536];
            for (int n; (n = in.read(b)) > 0; ) d.update(b, 0, n);
        }
        return hexa(d);
    }

    static MessageDigest condense() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // présent dans tout Java
        }
    }

    static String hexa(MessageDigest d) {
        StringBuilder s = new StringBuilder();
        for (byte b : d.digest()) s.append(String.format("%02x", b));
        return s.toString();
    }
}
