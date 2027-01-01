package fr.ahmed.entrainement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.RotatingCubeMapRenderer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;

/** Nos écrans ont leur propre taille, quel que soit le réglage du jeu, et le panorama du Nether derrière. */
abstract class EcranMod extends Screen {
    private final RotatingCubeMapRenderer panorama = new RotatingCubeMapRenderer(TitleScreen.PANORAMA_CUBE_MAP);

    EcranMod(String titre) {
        super(new LiteralText(titre));
    }

    /** Échelle voulue, entre 1 et la plus grande que permet la fenêtre. */
    abstract int echelle(int large, int haut, int max);

    @Override
    public void init(MinecraftClient c, int w, int h) {
        client = c; // echelle() peut en avoir besoin
        Window f = c.getWindow();
        int max = f.calculateScaleFactor(0, c.forcesUnicodeFont());
        f.setScaleFactor(echelle(f.getFramebufferWidth(), f.getFramebufferHeight(), max));
        super.init(c, f.getScaledWidth(), f.getScaledHeight());
    }

    @Override
    public void removed() {
        Window f = client.getWindow();
        f.setScaleFactor(f.calculateScaleFactor(client.options.guiScale, client.forcesUnicodeFont()));
    }

    void fond(MatrixStack m, float d, int voile) {
        panorama.render(d, 1);
        fill(m, 0, 0, width, height, voile);
    }

    void bouton(int x, int y, int w, String nom, Runnable action) {
        addButton(new Habillage.Bouton(x, y, w, nom, action));
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
