package fr.ahmed.entrainement.mixin;

import fr.ahmed.entrainement.Maps;
import fr.ahmed.entrainement.Suivi;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Inject(method = "tickWorlds", at = @At("TAIL"))
    private void entrainement$relever(BooleanSupplier b, CallbackInfo ci) {
        Maps.relever((MinecraftServer) (Object) this);
    }

    @Inject(method = "shutdown", at = @At("HEAD"))
    private void entrainement$quitter(CallbackInfo ci) {
        Maps.oublier();
        Suivi.oublier();
    }
}
