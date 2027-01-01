package fr.ahmed.entrainement;

import net.fabricmc.api.ClientModInitializer;

public final class Entrainement implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MiseAJour.chercher();
    }
}
