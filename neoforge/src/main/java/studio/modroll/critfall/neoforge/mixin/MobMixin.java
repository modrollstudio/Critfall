package studio.modroll.critfall.neoforge.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.modroll.critfall.combat.FarAttacks;

/** Tells {@link FarAttacks} when a mob's target changes, so a stretched follow range shrinks back. */
@Mixin(Mob.class)
public abstract class MobMixin {

    @Inject(method = "setTarget", at = @At("RETURN"))
    private void critfall$settleFarAttack(LivingEntity target, CallbackInfo ci) {
        FarAttacks.settle((Mob) (Object) this);
    }
}
