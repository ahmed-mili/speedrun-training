package fr.ahmed.entrainement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;

/** Le logo et les boutons, aux couleurs du Nether. */
final class Habillage {
    static final int BLANC = 0xFFF8F0, OR = 0xFFE08A, VERT = 0x55FF55, GRIS = 0xC0B0A8, ETEINT = 0x90807A;
    static final int LOGO_LARGE = 424, LOGO_HAUT = 74;
    private static final int FOND = 0xFF2A0B09, CARTOUCHE = 0xFFB8401C, VIF = 0xFFFF9A3C;

    private Habillage() { }

    private static final class Pinceau extends DrawableHelper {
        void degrade(MatrixStack m, int x, int y, int x2, int y2, int haut, int bas) {
            fillGradient(m, x, y, x2, y2, haut, bas);
        }
    }

    private static final Pinceau PINCEAU = new Pinceau();

    static final class Bouton extends ButtonWidget {
        Bouton(int x, int y, int w, String nom, Runnable action) {
            super(x, y, w, 20, new LiteralText(nom), b -> action.run());
        }

        @Override
        public void renderButton(MatrixStack m, int sx, int sy, float d) {
            plaque(m, x, y, x + width, y + height, isHovered(), 0xF2);
            drawCenteredText(m, MinecraftClient.getInstance().textRenderer, getMessage(), x + width / 2, y + 6, isHovered() ? OR : BLANC);
        }
    }

    /** Fond et contour d'un bouton ou d'une carte, coins rognés. */
    static void plaque(MatrixStack m, int x, int y, int x2, int y2, boolean survol, int opaque) {
        int bord = survol ? 0xFFFFB347 : 0xFF1A0605, o = opaque << 24;
        DrawableHelper.fill(m, x + 1, y, x2 - 1, y + 1, bord);
        DrawableHelper.fill(m, x + 1, y2 - 1, x2 - 1, y2, bord);
        DrawableHelper.fill(m, x, y + 1, x + 1, y2 - 1, bord);
        DrawableHelper.fill(m, x2 - 1, y + 1, x2, y2 - 1, bord);
        PINCEAU.degrade(m, x + 1, y + 1, x2 - 1, y2 - 1, o | (survol ? 0xA04420 : 0x74291A), o | (survol ? 0x6E2A16 : 0x4A1812));
        if (!survol) DrawableHelper.fill(m, x + 2, y + 1, x2 - 2, y + 2, 0x30FFFFFF);
    }

    /** Deux cartouches blancs côte à côte, même construction que le logo de MCSR Unranked. */
    static void logo(MatrixStack m, int largeur, int y, float e) {
        int g = 247, x2 = g + 5, d = LOGO_LARGE - x2;
        m.push();
        m.translate((int) ((largeur - LOGO_LARGE * e) / 2), y, 0);
        m.scale(e, e, 1);
        DrawableHelper.fill(m, 0, 0, g, 74, 0xFFFFFFFF);
        DrawableHelper.fill(m, 4, 4, g - 4, 70, FOND);
        lettres(m, "MINECRAFT", 14, 10, 4, 219, VIF);
        lettres(m, "SPEEDRUNNING", 14, 43, 3, 219, VIF);
        DrawableHelper.fill(m, x2 + 2, 0, x2 + d - 2, 74, 0xFFFFFFFF); // coins rognés
        DrawableHelper.fill(m, x2, 2, x2 + d, 72, 0xFFFFFFFF);
        DrawableHelper.fill(m, x2 + 4, 4, x2 + d - 4, 70, FOND);
        DrawableHelper.fill(m, x2 + 8, 8, x2 + d - 8, 66, CARTOUCHE);
        lettres(m, "TRAINING", x2 + 14, 26, 3, d - 28, 0xFFFFFFFF);
        m.pop();
    }

    /** Nos lettres épaisses : sept rangs de carrés chacune, dans l'ordre de ALPHABET. */
    private static final String ALPHABET = "MINECRAFTSPDUG";
    private static final String[] LETTRES = {
            "##...## ###.### ####### ####### ##.#.## ##...## ##...##",
            "#### .##. .##. .##. .##. .##. ####",
            "##..## ###.## ###### ###### ##.### ##..## ##..##",
            "##### ##### ##... ####. ##... ##### #####",
            ".#### ##### ##... ##... ##... ##### .####",
            "####. ##### ##.## ####. ####. ##.## ##.##",
            ".###. ##### ##.## ##.## ##### ##.## ##.##",
            "##### ##### ##... ####. ####. ##... ##...",
            "###### ###### ..##.. ..##.. ..##.. ..##.. ..##..",
            ".#### ##### ##... ##### ...## ##### ####.",
            "####. ##### ##.## ##### ####. ##... ##...",
            "####. ##### ##.## ##.## ##.## ##### ####.",
            "##.## ##.## ##.## ##.## ##.## ##### #####",
            ".#### ##### ##... ##.## ##.## ##### .####"};

    /** Écrit un mot en carrés de côté c, étalé sur toute la largeur donnée. */
    private static void lettres(MatrixStack m, String mot, int x, int y, int c, int largeur, int couleur) {
        int pleine = 0;
        for (char l : mot.toCharArray()) pleine += LETTRES[ALPHABET.indexOf(l)].indexOf(' ') * c;
        int avant = 0;
        for (int n = 0; n < mot.length(); n++) {
            String[] rangs = LETTRES[ALPHABET.indexOf(mot.charAt(n))].split(" ");
            int x0 = x + avant + Math.round((largeur - pleine) * n / (mot.length() - 1F));
            for (int r = 0; r < rangs.length; r++) {
                for (int i = 0, j; i < rangs[r].length(); i = j + 1) {
                    for (j = i; j < rangs[r].length() && rangs[r].charAt(j) == '#'; ) j++;
                    if (j > i) DrawableHelper.fill(m, x0 + i * c, y + r * c, x0 + j * c, y + (r + 1) * c, couleur);
                }
            }
            avant += rangs[0].length() * c;
        }
    }
}
