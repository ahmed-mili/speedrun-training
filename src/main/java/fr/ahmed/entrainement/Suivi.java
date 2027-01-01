package fr.ahmed.entrainement;

import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.LiteralText;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** Repère la fin d'une run grâce aux fonctions que les maps appellent elles-mêmes. Tourne sur le fil du serveur. */
public final class Suivi {
    private static int depart = -1;
    private static String mode;

    private Suivi() { }

    public static void fonction(MinecraftServer s, Identifier id) {
        switch (id.toString()) {
            case "practice:previous_run_info/save": // pioche jetée debout ; l'inventaire et le chrono sont encore là
                int b = score(s, "bastion_type", "bastion.temp");
                if (b >= 1 && b <= 4) finir(s, "bastions", Maps.BASTIONS[b - 1], score(s, "tick", "timer.temp"));
                break;
            case "blaze:finish": // appelée plusieurs fois dans le même tick, seule la première compte
                int t = score(s, "terrain_act", "settings");
                if (score(s, "in_lobby", "flags") == 0 && t >= 0 && t <= 2) finir(s, "blazes", Maps.BLAZES[t], score(s, "timer", "timer"));
                break;
            case "end-practice:one_cycle_practice/one_cycle_practice_start":
                depart = s.getTicks();
                mode = Maps.DRAGON[0];
                break;
            case "end-practice:perch_practice/perch_practice_start_vanilla":
            case "end-practice:perch_practice/perch_practice_start_artificial":
                depart = s.getTicks();
                mode = Maps.DRAGON[1];
                break;
            case "end-practice:reset":
                depart = -1;
                break;
            default:
        }
    }

    public static void dragonMort(MinecraftServer s) {
        if (depart < 0) return;
        int ticks = s.getTicks() - depart;
        depart = -1;
        finir(s, "dragon", mode, ticks);
    }

    /** Nouveau serveur, nouveau compteur de ticks. */
    public static void oublier() {
        depart = -1;
    }

    private static void finir(MinecraftServer s, String map, String type, int ticks) {
        if (ticks <= 0 || s.getPlayerManager().getPlayerList().isEmpty()) return;
        ServerPlayerEntity j = s.getPlayerManager().getPlayerList().get(0);
        Runs.Run r = new Runs.Run();
        r.date = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString();
        r.map = map;
        r.type = type;
        r.ticks = ticks;
        r.perles = compter(j, Items.ENDER_PEARL);
        r.obsidiennes = compter(j, Items.OBSIDIAN);
        r.batons = compter(j, Items.BLAZE_ROD);
        int avant = Runs.record(map, type);
        Runs.ajouter(r);

        String nom = type + Langue.t(" : ", ": ") + Maps.temps(ticks);
        if (!r.compte()) {
            String manque = map.equals("blazes") ? r.batons + "/" + Runs.BATONS + Langue.t(" bâtons", " blaze rods")
                    : r.perles + "/" + Runs.PERLES + Langue.t(" perles, ", " pearls, ") + r.obsidiennes + "/" + Runs.OBSIDIENNES + Langue.t(" obsidiennes", " obsidian");
            j.sendMessage(new LiteralText(nom + Langue.t(", non compté (", ", not counted (") + manque + ")").formatted(Formatting.GRAY), false);
        } else if (avant == 0 || ticks < avant) {
            j.sendMessage(new LiteralText(Langue.t("Nouveau record ! ", "New record! ") + nom + (avant == 0 ? "" : Langue.t(" (avant : ", " (was ") + Maps.temps(avant) + ")")).formatted(Formatting.GREEN), false);
        } else {
            j.sendMessage(new LiteralText(nom + Langue.t(" (record : ", " (record: ") + Maps.temps(avant) + ")").formatted(Formatting.GRAY), false);
        }
        int m = r.compte() ? Runs.moyenne(map, type) : 0;
        if (m > 0) {
            j.sendMessage(new LiteralText(Langue.t("Moyenne des 10 derniers : ", "Average of the last 10: ") + Maps.temps(m)
                    + Langue.t(", essai n° ", ", run #") + Runs.essais(map, type)).formatted(Formatting.DARK_GRAY), false);
        }
    }

    private static int compter(ServerPlayerEntity j, Item i) {
        return j.inventory.count(i);
    }

    private static int score(MinecraftServer s, String nom, String objectif) {
        Scoreboard t = s.getScoreboard();
        ScoreboardObjective o = t.getNullableObjective(objectif);
        return o == null || !t.playerHasObjective(nom, o) ? -1 : t.getPlayerScore(nom, o).getScore();
    }
}
