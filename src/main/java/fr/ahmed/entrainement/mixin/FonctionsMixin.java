package fr.ahmed.entrainement.mixin;

import fr.ahmed.entrainement.Suivi;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.function.CommandFunction;
import net.minecraft.server.function.CommandFunctionManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CommandFunctionManager.class)
public abstract class FonctionsMixin {
    @Shadow
    @Final
    private MinecraftServer server;

    @Inject(method = "execute", at = @At("HEAD"))
    private void entrainement$suivre(CommandFunction f, ServerCommandSource s, CallbackInfoReturnable<Integer> cir) {
        Suivi.fonction(this.server, f.getId());
    }
}
