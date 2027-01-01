package fr.ahmed.entrainement;

import net.minecraft.client.MinecraftClient;

import java.util.Locale;

/** Français si l'ordinateur ou le jeu est en français, anglais sinon. */
public final class Langue {
    private Langue() { }

    public static String t(String fr, String en) {
        return Locale.getDefault().getLanguage().equals("fr") || MinecraftClient.getInstance().options.language.startsWith("fr") ? fr : en;
    }
}
