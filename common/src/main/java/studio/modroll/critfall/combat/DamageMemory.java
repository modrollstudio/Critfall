package studio.modroll.critfall.combat;

import net.minecraft.world.damagesource.DamageSource;

/**
 * Each loader's {@code LivingEntity} mixin implements this, since vanilla sets an entity's last damage source only
 * inside {@code hurt}. {@link Misses} uses it.
 */
public interface DamageMemory {

    /** Sets the last damage source and its time, as a hurt that dealt damage does. */
    void critfall$rememberDamage(DamageSource source);
}
