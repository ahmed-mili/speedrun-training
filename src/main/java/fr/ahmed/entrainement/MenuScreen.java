package fr.ahmed.entrainement;

import com.mojang.blaze3d.systems.RenderSystem;
import fr.ahmed.entrainement.Telechargement.Carte;
import fr.ahmed.entrainement.Telechargement.Etat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.SaveLevelScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.options.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.TranslatableText;
import net.minecraft.util.Identifier;
import net.minecraft.world.level.storage.LevelStorageException;
import net.minecraft.world.level.storage.LevelSummary;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Écran d'accueil : une carte par map, un clic la lance. S'ouvre à la place de l'écran titre, qui reste accessible. */
public class MenuScreen extends EcranMod {
    private static final int LARGE = 190, ECART = 10, PETITE = 44;
    /** Le logo s'arrête là ; le contenu commence 10 plus bas et finit 10 au-dessus du premier bouton. */
    private static final int SOUS_LOGO = 24 + Habillage.LOGO_HAUT + 10, BAS = 84;

    /** Une map d'entraînement, installée ou non, ou un autre monde. */
    private static final class Fiche {
        Carte carte;
        LevelSummary niveau;
        String nom, sousTitre = "";
        List<String[]> lignes = new ArrayList<>();
        Identifier icone;
    }

    /** L'écran titre demandé par « Back to Main Menu » : le seul que MinecraftClientMixin laisse passer. */
    public static Screen titre;

    /** Les quatre maps, puis les autres mondes, du plus récent au plus ancien. */
    private List<Fiche> maps, autres;
    private int installees, logoY;
    private float logoE;

    public MenuScreen() {
        super("Speedrun Training");
    }

    private int hauteurCarte() {
        int lignes = 11; // la map des portails : la taille ne bouge pas quand elle arrive
        for (Fiche f : maps) lignes = Math.max(lignes, f.lignes.size());
        return 110 + lignes * 11;
    }

    private boolean complet(int w, int h) {
        return maps.size() * (LARGE + ECART) + ECART <= w && hauteurCarte() <= h - SOUS_LOGO - BAS;
    }

    @Override
    int echelle(int large, int haut, int max) {
        if (maps == null) lire();
        for (int e = max; e > 1; e--) if (complet(large / e, haut / e)) return e;
        return max > 2 && haut / 3 < 300 ? 2 : Math.min(3, max);
    }

    @Override
    protected void init() {
        boolean complet = complet(width, height);
        int place = height - SOUS_LOGO - BAS;
        logoY = 24;
        logoE = Math.min(1, (width - 16F) / Habillage.LOGO_LARGE);
        if (complet) {
            int h = hauteurCarte(), total = h + (autres.isEmpty() || h + ECART + PETITE > place ? 0 : ECART + PETITE);
            int y = SOUS_LOGO + (place - total) / 2;
            ranger(maps, maps.size(), y, h, 1);
            if (total > h) ranger(autres, 4, y + h + ECART, PETITE, 1);
        } else {
            // Petite fenêtre : deux colonnes, le détail au survol, et le logo prend ce qui reste.
            List<Fiche> tout = new ArrayList<>(maps);
            tout.addAll(autres);
            int rangs = Math.min((tout.size() + 1) / 2, Math.max(2, (height - SOUS_LOGO - BAS + ECART) / (PETITE + ECART)));
            int cartes = rangs * (PETITE + ECART) - ECART, libre = height - BAS - cartes;
            logoE = Math.max(0.2F, Math.min(logoE, (libre - 16F) / Habillage.LOGO_HAUT));
            int logo = (int) (Habillage.LOGO_HAUT * logoE);
            logoY = Math.max(4, Math.min(24, (libre - logo) / 2));
            ranger(tout, 2, logoY + logo + (libre - logoY - logo) / 2, PETITE, rangs);
        }
        // Mêmes places et mêmes noms que dans MCSR Ranked et MCSR Unranked (skill minecraft-main-menu).
        bouton(30, height - 74, 140, "Settings", () -> client.openScreen(new OptionsScreen(this, client.options)));
        bouton(30, height - 50, 140, "Back to Main Menu", () -> client.openScreen(titre = new TitleScreen()));
    }

    private void ranger(List<Fiche> l, int colonnes, int y, int h, int rangs) {
        int w = Math.min(LARGE, (width - 20 - ECART * (colonnes - 1)) / colonnes), n = Math.min(l.size(), colonnes * rangs);
        for (int i = 0; i < n; i++) {
            int dansLeRang = Math.min(colonnes, n - i / colonnes * colonnes);
            int x = (width - dansLeRang * (w + ECART) + ECART) / 2;
            addButton(new Tuile(x + i % colonnes * (w + ECART), y + i / colonnes * (h + ECART), w, h, l.get(i)));
        }
    }

    private void lire() {
        installees = Telechargement.installees;
        Map<Carte, Fiche> trouvees = new EnumMap<>(Carte.class);
        autres = new ArrayList<>();
        Path saves = client.getLevelStorage().getSavesDirectory();
        try {
            List<LevelSummary> niveaux = client.getLevelStorage().getLevelList();
            Collections.sort(niveaux); // le plus récent d'abord
            for (LevelSummary s : niveaux) {
                Path dossier = saves.resolve(s.getName());
                Fiche f = new Fiche();
                f.niveau = s;
                f.carte = Maps.carte(dossier);
                f.nom = s.getDisplayName();
                f.lignes = Maps.monde(dossier);
                f.icone = icone(dossier.resolve("icon.png"), s.getName());
                if (f.carte == null || trouvees.containsKey(f.carte)) autres.add(f);
                else trouvees.put(f.carte, f);
            }
        } catch (LevelStorageException e) {
            e.printStackTrace(); // Singleplayer, dans le menu du jeu, affichera l'erreur du jeu
        }
        Telechargement.premierLancement(trouvees.keySet(), saves);
        maps = new ArrayList<>();
        for (Carte c : Carte.values()) {
            Fiche f = trouvees.getOrDefault(c, new Fiche());
            if (f.niveau == null && c.etat == Etat.PRETE) c.etat = Etat.ABSENTE; // supprimée depuis
            f.carte = c;
            f.nom = Langue.t(c.fr, c.en);
            f.sousTitre = c.dossier + Langue.t(" par ", " by ") + c.auteur;
            maps.add(f);
        }
    }

    private Identifier icone(Path f, String monde) {
        if (!Files.exists(f)) return new Identifier("textures/misc/unknown_server.png");
        try (InputStream in = Files.newInputStream(f)) {
            Identifier id = new Identifier("speedrun-training", "monde/" + Integer.toHexString(monde.hashCode()));
            client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(NativeImage.read(in)));
            return id;
        } catch (IOException e) {
            return new Identifier("textures/misc/unknown_server.png");
        }
    }

    private void choisir(Fiche f) {
        if (f.niveau == null) {
            Telechargement.demander(f.carte, client.getLevelStorage().getSavesDirectory());
            return;
        }
        LevelSummary s = f.niveau;
        // Monde d'une autre version ou déjà ouvert ailleurs : la liste du jeu sait avertir.
        if (s.isDifferentVersion() || s.isLocked() || s.requiresConversion() || !client.getLevelStorage().levelExists(s.getName())) {
            client.openScreen(new SelectWorldScreen(this));
            return;
        }
        client.method_29970(new SaveLevelScreen(new TranslatableText("selectWorld.data_read")));
        client.startIntegratedServer(s.getName());
    }

    @Override
    public void tick() {
        if (installees != Telechargement.installees) {
            maps = null;
            init(client, width, height);
        }
        if (MiseAJour.prete != null && !MiseAJour.annoncee && !Telechargement.enCours()) {
            MiseAJour.annoncee = true;
            client.openScreen(new MiseAJourScreen(this));
        }
    }

    @Override
    public void render(MatrixStack m, int sx, int sy, float d) {
        fond(m, d, 0x70000000);
        Habillage.logo(m, width, logoY, logoE);
        String v = "Speedrun Training 1.16.1  v" + VERSION;
        textRenderer.drawWithShadow(m, v, width - 8 - textRenderer.getWidth(v), height - 17, Habillage.BLANC);
        super.render(m, sx, sy, d);
        for (Object o : buttons) if (o instanceof Tuile) ((Tuile) o).infobulle(m, sx, sy);
    }

    private static final String VERSION = FabricLoader.getInstance().getModContainer("speedrun-training")
            .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");

    /** Le même état, raccourci s'il ne tient pas dans une petite carte. */
    private String etat(Carte c, int place) {
        String s = etat(c);
        if (textRenderer.getWidth(s) <= place) return s;
        return c.etat == Etat.TELECHARGE ? c.pourcent + " %" : c.etat == Etat.ERREUR ? Langue.t("Réessayer", "Retry") : Langue.t("Télécharger", "Download");
    }

    private static String etat(Carte c) {
        String mo = String.valueOf(Math.round(c.taille / 1e6));
        switch (c.etat) {
            case ATTENTE: return Langue.t("En attente", "Waiting");
            case TELECHARGE: return Langue.t("Téléchargement ", "Downloading ") + c.pourcent + " %";
            case INSTALLE:
            case PRETE: return Langue.t("Installation", "Installing");
            case ERREUR: return Langue.t("Échec, clique pour réessayer", "Failed, click to retry");
            default: return Langue.t("Télécharger (" + mo + " Mo)", "Download (" + mo + " MB)");
        }
    }

    private final class Tuile extends ButtonWidget {
        private final Fiche fiche;
        private final boolean complet;

        Tuile(int x, int y, int l, int h, Fiche fiche) {
            super(x, y, l, h, new LiteralText(fiche.nom), b -> choisir(fiche));
            this.fiche = fiche;
            this.complet = h > PETITE;
        }

        @Override
        public void renderButton(MatrixStack m, int sx, int sy, float d) {
            Habillage.plaque(m, x, y, x + width, y + height, isHovered(), 0xC8);
            int t = complet ? 64 : 32, ix = complet ? x + (width - t) / 2 : x + 6, iy = y + (complet ? 10 : 6);
            boolean absente = fiche.niveau == null;
            if (absente) fill(m, ix, iy, ix + t, iy + t, 0x60000000);
            int marge = absente ? t / 8 : 0;
            client.getTextureManager().bindTexture(absente ? new Identifier("textures/item/" + fiche.carte.objet + ".png") : fiche.icone);
            RenderSystem.color4f(1, 1, 1, 1);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            int c = t - 2 * marge;
            DrawableHelper.drawTexture(m, ix + marge, iy + marge, 0, 0, c, c, c, c);
            int couleurNom = isHovered() ? Habillage.OR : Habillage.BLANC;
            if (!complet) {
                int place = width - 50, faits = Maps.faits(fiche.lignes).size();
                int yn = y + (absente || faits > 0 ? 7 : 12);
                textRenderer.drawWithShadow(m, textRenderer.trimToWidth(fiche.nom, place), x + 44, yn, couleurNom);
                textRenderer.drawWithShadow(m, textRenderer.trimToWidth(fiche.carte == null ? "" : fiche.carte.dossier, place), x + 44, yn + 11, Habillage.GRIS);
                if (absente) textRenderer.drawWithShadow(m, etat(fiche.carte, place), x + 44, y + 29, Habillage.OR);
                else if (faits > 0) textRenderer.drawWithShadow(m, Maps.nombre(faits), x + 44, y + 29, Habillage.VERT);
                if (absente) barre(m, x + 44, y + 39, place);
                return;
            }
            centrer(m, fiche.nom, y + 80, couleurNom);
            centrer(m, fiche.sousTitre, y + 91, Habillage.GRIS);
            if (absente) {
                centrer(m, etat(fiche.carte), y + 124, Habillage.OR);
                barre(m, x + 20, y + 138, width - 40);
                return;
            }
            int yl = y + 106;
            for (String[] s : fiche.lignes) {
                boolean fait = !s[1].equals("-");
                textRenderer.drawWithShadow(m, s[0], x + 8, yl, fait ? Habillage.BLANC : Habillage.ETEINT);
                textRenderer.drawWithShadow(m, s[1], x + width - 8 - textRenderer.getWidth(s[1]), yl, fait ? Habillage.VERT : Habillage.ETEINT);
                yl += 11;
                if (s.length < 3 || s[2].isEmpty()) continue;
                textRenderer.drawWithShadow(m, s[2], x + 14, yl - 1, Habillage.GRIS);
                yl += 13;
            }
        }

        private void barre(MatrixStack m, int bx, int by, int large) {
            Etat e = fiche.carte.etat;
            if (e != Etat.TELECHARGE && e != Etat.INSTALLE && e != Etat.PRETE) return;
            int p = e == Etat.TELECHARGE ? fiche.carte.pourcent : 100;
            fill(m, bx, by, bx + large, by + 2, 0x80000000);
            fill(m, bx, by, bx + large * p / 100, by + 2, 0xFFFF9A3C);
        }

        private void centrer(MatrixStack m, String s, int y, int couleur) {
            String t = textRenderer.trimToWidth(s, width - 12);
            textRenderer.drawWithShadow(m, t, x + (width - textRenderer.getWidth(t)) / 2f, y, couleur);
        }

        void infobulle(MatrixStack m, int sx, int sy) {
            List<String[]> faits = Maps.faits(fiche.lignes);
            if (!complet && isMouseOver(sx, sy) && !faits.isEmpty()) renderTooltip(m, Maps.aligner(faits, "", textRenderer), sx, sy);
        }
    }
}
