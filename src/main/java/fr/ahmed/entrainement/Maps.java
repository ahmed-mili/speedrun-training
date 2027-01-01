package fr.ahmed.entrainement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.text.LiteralText;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Ce que l'on sait des records et la façon de les montrer. */
public final class Maps {
    // Les noms sont ceux des lignes de menu des maps : ils servent aussi à retrouver la ligne à compléter.
    static final String[] BASTIONS = {"Bridge", "Stables", "Treasure", "Housing"};
    static final String[] BLAZES = {"Open", "Enclosed (Netherrack)", "Enclosed (Basalt)"};
    static final String[] DRAGON = {"One cycle", "Perch"};

    static final class Variante {
        String nom;
        int record;
        boolean active;
    }

    static final class Niveau {
        String nom;
        final List<Variante> variantes = new ArrayList<>();

        Variante meilleure() {
            Variante m = null;
            for (Variante v : variantes) if (v.record > 0 && (m == null || v.record < m.record)) m = v;
            return m;
        }
    }

    /** Portails du monde ouvert : relevés par le serveur, lus par l'affichage. */
    private static volatile List<Niveau> portails = Collections.emptyList();

    private Maps() { }

    public static void relever(MinecraftServer s) {
        if (s.getTicks() % 10 == 0) portails = niveaux(s.getDataCommandStorage().get(new Identifier("portal", "levels")));
    }

    public static void oublier() {
        portails = Collections.emptyList();
    }

    private static List<Niveau> niveaux(CompoundTag t) {
        List<Niveau> l = new ArrayList<>();
        ListTag levels = t.getList("levels", 10);
        for (int i = 0; i < levels.size(); i++) {
            CompoundTag c = levels.getCompound(i);
            Niveau n = new Niveau();
            n.nom = texte(c);
            ListTag structures = c.getList("structures", 10);
            for (int k = 0; k < structures.size(); k++) {
                CompoundTag d = structures.getCompound(k);
                Variante v = new Variante();
                v.nom = texte(d);
                v.record = d.getInt("pb");
                v.active = d.getInt("disabled") == 0;
                n.variantes.add(v);
            }
            l.add(n);
        }
        return l;
    }

    private static String texte(CompoundTag c) {
        try {
            Text t = Text.Serializer.fromJson(c.getString("text"));
            if (t != null) return t.getString().replace("Bucktless", "Bucketless"); // faute de la map
        } catch (RuntimeException e) {
            // nom mal écrit dans une map importée : on garde l'identifiant
        }
        return c.getString("name");
    }

    /** Complète l'infobulle d'une case de menu. */
    public static void completer(ItemStack pile, List<Text> lignes) {
        MinecraftClient c = MinecraftClient.getInstance();
        CompoundTag tag = pile.getTag();
        if (tag == null || lignes.isEmpty() || c.getServer() == null || !(c.currentScreen instanceof GenericContainerScreen)) return;
        if (pile.getItem() == Items.RESPAWN_ANCHOR && tag.contains("menu")) annoter(lignes, "bastions", BASTIONS);
        else if (pile.getItem() == Items.NETHERRACK && tag.contains("index") && tag.getCompound("display").contains("LoreColor")) annoter(lignes, "blazes", BLAZES);
        else if (tag.contains("index") && !tag.getCompound("display").contains("Lore")) { // le menu des variantes, lui, a déjà ses temps
            List<Niveau> p = portails;
            int i = tag.getInt("index");
            if (i >= 0 && i < p.size()) lignes.addAll(1, details(p.get(i), c.textRenderer));
        }
    }

    private static void annoter(List<Text> lignes, String map, String[] types) {
        for (int i = 1; i < lignes.size(); i++) {
            for (String t : types) {
                int r = lignes.get(i).getString().equals(t) ? Runs.record(map, t) : 0;
                if (r > 0) lignes.set(i, lignes.get(i).copy().append(new LiteralText("  " + temps(r)).formatted(Formatting.GREEN)));
            }
        }
    }

    private static List<Text> details(Niveau n, TextRenderer police) {
        List<Text> l = new ArrayList<>();
        Variante m = n.meilleure();
        if (n.nom.equals("Portal Break")) return l; // réussi ou raté, la map ne le chronomètre pas
        if (m == null) {
            l.add(new LiteralText(Langue.t("Pas encore de record", "No record yet")).formatted(Formatting.DARK_GRAY));
            return l;
        }
        l.add(new LiteralText(Langue.t("Record : ", "Record: ")).formatted(Formatting.GRAY).append(new LiteralText(temps(m.record)).formatted(Formatting.GREEN))
                .append(n.variantes.size() > 1 ? " (" + m.nom + ")" : ""));
        List<String[]> tableau = new ArrayList<>();
        for (Variante v : n.variantes) if (v.active || v.record > 0) tableau.add(new String[]{v.nom, v.record > 0 ? temps(v.record) : "-"});
        if (tableau.size() > 1) l.addAll(aligner(tableau, "  ", police));
        return l;
    }

    /** Deux colonnes, calées avec des espaces (4 pixels chacun). */
    public static List<Text> aligner(List<String[]> tableau, String retrait, TextRenderer police) {
        int large = 0;
        for (String[] s : tableau) large = Math.max(large, police.getWidth(s[0]));
        List<Text> l = new ArrayList<>();
        for (String[] s : tableau) {
            StringBuilder b = new StringBuilder(retrait).append(s[0]);
            for (int x = police.getWidth(s[0]); x < large + 8; x += 4) b.append(' ');
            MutableText t = new LiteralText(b.toString()).formatted(Formatting.GRAY);
            l.add(t.append(new LiteralText(s[1]).formatted(s[1].equals("-") ? Formatting.DARK_GRAY : Formatting.GREEN)));
        }
        return l;
    }

    /** Une ligne par entraînement d'un monde fermé : {nom, temps}, avec "-" quand il n'y a pas de record, et la moyenne en troisième si on la connaît. Vide si la map n'est pas connue. */
    public static List<String[]> monde(Path dossier) {
        List<String[]> t = new ArrayList<>();
        Path f = dossier.resolve("data").resolve("command_storage_portal.dat");
        if (Files.exists(f)) {
            try (InputStream in = Files.newInputStream(f)) {
                for (Niveau n : niveaux(NbtIo.readCompressed(in).getCompound("data").getCompound("contents").getCompound("levels"))) {
                    Variante m = n.meilleure();
                    if (m != null) t.add(new String[]{n.nom, temps(m.record)});
                    else if (!n.nom.equals("Portal Break") && !n.nom.equals("Custom")) t.add(new String[]{n.nom, "-"});
                }
            } catch (Exception e) {
                System.err.println("[Speedrun Training] records illisibles dans " + f + " : " + e);
            }
        }
        Path p = dossier.resolve("datapacks");
        if (Files.exists(p.resolve("LBP3"))) ajouter(t, "bastions", BASTIONS);
        if (Files.exists(p.resolve("blaze"))) ajouter(t, "blazes", BLAZES);
        if (Files.exists(p.resolve("end-practice-map"))) ajouter(t, "dragon", DRAGON);
        return t;
    }

    private static void ajouter(List<String[]> t, String map, String[] types) {
        for (String s : types) t.add(new String[]{s, Runs.record(map, s) > 0 ? temps(Runs.record(map, s)) : "-", Runs.progres(map, s)});
    }

    public static List<String[]> faits(List<String[]> t) {
        List<String[]> l = new ArrayList<>(t);
        l.removeIf(s -> s[1].equals("-"));
        return l;
    }

    public static String nombre(int n) {
        return n + (n > 1 ? " records" : " record");
    }

    /** La map d'entraînement que contient ce monde, null si c'est un autre monde. */
    static Telechargement.Carte carte(Path dossier) {
        for (Telechargement.Carte c : Telechargement.Carte.values()) if (Files.exists(dossier.resolve("datapacks").resolve(c.datapack))) return c;
        return null;
    }

    static String temps(int ticks) {
        int c = ticks * 5; // centièmes
        return c < 6000 ? String.format(Locale.ROOT, "%d.%02d s", c / 100, c % 100) : String.format(Locale.ROOT, "%d:%02d.%02d", c / 6000, c / 100 % 60, c % 100);
    }
}
