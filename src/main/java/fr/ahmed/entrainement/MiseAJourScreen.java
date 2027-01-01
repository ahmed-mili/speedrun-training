package fr.ahmed.entrainement;

import net.minecraft.client.util.math.MatrixStack;

/** La nouvelle version est là : elle s'installe dès que le jeu se ferme. */
final class MiseAJourScreen extends EcranMod {
    private final MenuScreen menu;

    MiseAJourScreen(MenuScreen menu) {
        super("Speedrun Training " + MiseAJour.prete);
        this.menu = menu;
    }

    @Override
    int echelle(int large, int haut, int max) {
        return Math.min(3, max);
    }

    @Override
    protected void init() {
        bouton(width / 2 - 123, height - 74, 246, "Close This Instance", () -> client.scheduleStop());
        bouton(width / 2 - 123, height - 50, 246, "Later", () -> client.openScreen(menu));
    }

    @Override
    public void render(MatrixStack m, int sx, int sy, float d) {
        fond(m, d, 0xB0000000);
        drawCenteredText(m, textRenderer, title, width / 2, 24, Habillage.OR);
        drawCenteredString(m, textRenderer, Langue.t("La nouvelle version est prête !", "Done! The new version is ready."), width / 2, height / 2 - 16, Habillage.BLANC);
        drawCenteredString(m, textRenderer, Langue.t("Ferme le jeu puis relance cette instance pour l'utiliser.", "Re-launch this instance for the updated version."), width / 2, height / 2 - 2, Habillage.BLANC);
        super.render(m, sx, sy, d);
    }
}
