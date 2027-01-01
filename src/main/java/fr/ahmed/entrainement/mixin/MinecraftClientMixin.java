package fr.ahmed.entrainement.mixin;

import fr.ahmed.entrainement.MenuScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Shadow
    public ClientWorld world;

    @Shadow
    public abstract void openScreen(Screen screen);

    /** Partout où le jeu reviendrait de lui-même à l'écran titre. */
    @Inject(method = "openScreen", at = @At("HEAD"), cancellable = true)
    private void entrainement$menu(Screen s, CallbackInfo ci) {
        if (s instanceof TitleScreen && s != MenuScreen.titre || s == null && this.world == null) {
            ci.cancel();
            this.openScreen(new MenuScreen());
        }
    }
}
