package studio.modroll.critfall.combat;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;

/**
 * A rolled miss never reaches the target's {@code hurt}, so on its own the target would never learn it was
 * attacked. With {@code attack_rolls.misses_alert_target} on, it learns what a hit's {@code hurt} tells it: its
 * last attacker, which target goals and pack alerts read, and the last damage source, which panic and the
 * brains' hurt sensors read. Mobs that turn hostile only in their own {@code hurt} after taking damage, such as
 * piglins, hoglins and the warden, stay as they are, as they do when a shield blocks.
 */
public final class Misses {

    private Misses() {}

    public static void alertTarget(Rules rules, LivingEntity attacker, LivingEntity target, DamageSource source) {
        if (!rules.attackRolls().missesAlertTarget()
                || source == null
                || target.level().isClientSide()
                || !target.isAlive()) {
            return;
        }
        // The same exceptions as vanilla's hurt.
        if (!source.is(DamageTypeTags.NO_ANGER)
                && !(source.is(DamageTypes.WIND_CHARGE)
                        && target.getType().is(EntityTypeTags.NO_ANGER_FROM_WIND_CHARGE))) {
            target.setLastHurtByMob(attacker);
        }
        ((DamageMemory) target).critfall$rememberDamage(source);
    }
}
