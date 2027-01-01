package fr.ahmed.entrainement.mixin;

import fr.ahmed.entrainement.MenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    protected TitleScreenMixin(Text t) {
        super(t);
    }

    /** Le chemin du retour, au-dessus de Singleplayer. */
    @Inject(method = "init", at = @At("TAIL"))
    private void entrainement$bouton(CallbackInfo ci) {
        addButton(new ButtonWidget(width / 2 - 100, height / 4 + 24, 200, 20, new LiteralText("§aSpeedrun Training"), b -> client.openScreen(new MenuScreen())));
    }
}
