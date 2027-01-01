package fr.ahmed.entrainement.mixin;

import fr.ahmed.entrainement.Suivi;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.entity.boss.dragon.phase.PhaseManager;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La map retire aussi le dragon quand la run est ratée : seul un vrai coup fatal passe par ici. */
@Mixin(EnderDragonEntity.class)
public abstract class EnderDragonEntityMixin {
    @Shadow
    @Final
    private PhaseManager phaseManager;

    @Inject(method = "damagePart", at = @At("RETURN"))
    private void entrainement$mort(EnderDragonPart p, DamageSource s, float d, CallbackInfoReturnable<Boolean> cir) {
        EnderDragonEntity e = (EnderDragonEntity) (Object) this;
        if (e.getServer() != null && (e.getHealth() <= 0 || this.phaseManager.getCurrent().getType() == PhaseType.DYING)) Suivi.dragonMort(e.getServer());
    }
}
