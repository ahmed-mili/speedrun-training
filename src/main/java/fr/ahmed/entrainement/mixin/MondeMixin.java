package fr.ahmed.entrainement.mixin;

import fr.ahmed.entrainement.Maps;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.screen.world.WorldListWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.StringRenderable;
import net.minecraft.world.level.storage.LevelStorage;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(WorldListWidget.Entry.class)
public abstract class MondeMixin {
    @Shadow
    @Final
    private MinecraftClient client;
    @Shadow
    @Final
    private SelectWorldScreen screen;
    @Shadow
    @Final
    private LevelSummary level;
    @Unique
    private List<String[]> entrainement$records;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void entrainement$lire(WorldListWidget a, WorldListWidget b, LevelSummary niveau, LevelStorage stockage, CallbackInfo ci) {
        this.entrainement$records = Maps.faits(Maps.monde(stockage.getSavesDirectory().resolve(niveau.getName())));
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void entrainement$montrer(MatrixStack m, int i, int y, int x, int large, int haut, int sx, int sy, boolean survol, float d, CallbackInfo ci) {
        int n = this.entrainement$records.size();
        if (n == 0) return;
        String s = Maps.nombre(n);
        int droite = x + large - this.client.textRenderer.getWidth(s) - 6, apresNom = x + 35 + this.client.textRenderer.getWidth(this.level.getDisplayName()) + 6;
        this.client.textRenderer.drawWithShadow(m, s, Math.max(droite, apresNom), y + 1, 0x55FF55);
        if (survol) this.screen.setTooltip(new ArrayList<StringRenderable>(Maps.aligner(this.entrainement$records, "", this.client.textRenderer)));
    }
}
