package studio.modroll.critfall.combat;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import studio.modroll.critfall.Critfall;
import studio.modroll.critfall.RollRuntime;

/**
 * {@code attack_rolls.far_attacks_alert_target}: a mob attacked from beyond its follow range turns on its attacker,
 * then vanilla's target goal drops the attacker for being too far. Here its follow range grows by the distance to
 * that attacker, also for an attack from just inside it, which the hit's knockback or a step back would undo. The
 * range shrinks back once the mob neither targets nor remembers that attacker.
 */
public final class FarAttacks {

    private static final ResourceLocation STRETCH =
            ResourceLocation.fromNamespaceAndPath(Critfall.MOD_ID, "far_attack");

    private static final Map<Mob, UUID> PURSUED = new WeakHashMap<>();

    private FarAttacks() {}

    /** After {@code setLastHurtByMob}: every hit, rolled miss and spell that alerts a mob passes through it. */
    public static void attacked(LivingEntity victim, LivingEntity attacker) {
        if (victim instanceof Mob mob
                && attacker != null
                && !mob.level().isClientSide()
                && RollRuntime.rules().attackRolls().farAttacksAlertTarget()) {
            AttributeInstance range = mob.getAttribute(Attributes.FOLLOW_RANGE);
            if (range != null) {
                range.removeModifier(STRETCH);
                range.addTransientModifier(new AttributeModifier(
                        STRETCH, mob.distanceTo(attacker), AttributeModifier.Operation.ADD_VALUE));
                PURSUED.put(mob, attacker.getUUID());
                return;
            }
        }
        settle(victim);
    }

    /** After {@code setTarget} too: the stretch lasts while the mob targets or remembers the attacker. */
    public static void settle(LivingEntity entity) {
        if (!(entity instanceof Mob mob)) {
            return;
        }
        UUID pursued = PURSUED.get(mob);
        if (pursued == null || is(mob.getTarget(), pursued) || is(mob.getLastHurtByMob(), pursued)) {
            return;
        }
        PURSUED.remove(mob);
        AttributeInstance range = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (range != null) {
            range.removeModifier(STRETCH);
        }
    }

    private static boolean is(LivingEntity entity, UUID id) {
        return entity != null && entity.getUUID().equals(id);
    }
}
