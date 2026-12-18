package studio.modroll.critfall.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import studio.modroll.critfall.api.AttackContext;
import studio.modroll.critfall.api.RollService;
import studio.modroll.critfall.api.combat.AttackOutcome;
import studio.modroll.critfall.api.combat.AttackResult;
import studio.modroll.critfall.combat.Rules;

/**
 * {@code attack_rolls.misses_alert_target}: a rolled miss tells its target who attacked it, as a hit does. The
 * player attacks through a real {@code Player.attack}; the player gets +7 to hit (see {@link JumpAttackScenarios}),
 * the husk +3, and the pig's profile AC is 10, the wolf's 12.
 */
public final class MissScenarios {

    private static final float VANILLA_HIT = 3.0F;

    private static final Rules MISSES_UNNOTICED = withMissesAlertTarget(false);

    private static final Rules NO_PLAYER_BONUS =
            CombatScenarios.withBalance(Rules.DEFAULTS, new Rules.Balance(1.0, false, 4, 4, 0));

    public static void aMissedSwingTurnsTheTargetOnThePlayer(GameTestHelper helper) {
        Player player = JumpAttackScenarios.attacker(helper, false);
        Pig pig = CombatScenarios.spawnCalm(helper, EntityType.PIG, 3, 3);
        CombatScenarios.withRolls(
                helper,
                Rules.DEFAULTS,
                () -> {
                    // 2+7=9 vs AC 10 misses
                    player.attack(pig);
                    expectUnhurt(helper, pig);
                    expectAlerted(helper, pig, player);
                },
                2);
        helper.succeed();
    }

    public static void aMissedWolfTurnsOnItsAttacker(GameTestHelper helper) {
        Husk husk = CombatScenarios.spawnCalm(helper, EntityType.HUSK, 1, 1);
        // Above the floor layer at y 1, where a mob that ticks takes suffocation damage.
        Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(3, 2, 3));
        helper.startSequence()
                // A target goal skips an attack stamped with tick 0, the age of a wolf that has never ticked.
                .thenIdle(5)
                .thenExecute(() -> CombatScenarios.withRolls(
                        helper,
                        Rules.DEFAULTS,
                        () -> {
                            // 8+3=11 vs AC 12 misses
                            wolf.hurt(helper.getLevel().damageSources().mobAttack(husk), VANILLA_HIT);
                            expectUnhurt(helper, wolf);
                        },
                        8))
                .thenWaitUntil(() -> {
                    if (wolf.getTarget() != husk) {
                        helper.fail("the missed wolf must go after the husk, its target is " + wolf.getTarget());
                    }
                })
                .thenSucceed();
    }

    public static void aFumbleAlsoTurnsTheTarget(GameTestHelper helper) {
        Husk husk = CombatScenarios.spawnCalm(helper, EntityType.HUSK, 1, 1);
        Pig pig = CombatScenarios.spawnCalm(helper, EntityType.PIG, 3, 3);
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        CombatScenarios.withRolls(
                helper,
                Rules.DEFAULTS,
                () -> {
                    // nat 1, confirmation 5 < 10 fumbles, the table's pick 1 is weapon damage, which ships off
                    pig.hurt(helper.getLevel().damageSources().mobAttack(husk), VANILLA_HIT);
                    expectUnhurt(helper, pig);
                    expectAlerted(helper, pig, husk);
                },
                1,
                5,
                1);
        helper.succeed();
    }

    public static void aDrivenMissTurnsTheTarget(GameTestHelper helper) {
        Husk husk = CombatScenarios.spawnCalm(helper, EntityType.HUSK, 1, 1);
        Pig pig = CombatScenarios.spawnCalm(helper, EntityType.PIG, 3, 3);
        RollService.suppress(husk);
        RollService.suppress(pig);
        try {
            CombatScenarios.withRolls(
                    helper,
                    Rules.DEFAULTS,
                    () -> {
                        // 5+3=8 vs AC 10 misses
                        AttackResult result = RollService.performAttack(husk, pig, melee(helper, husk));
                        if (result.outcome() != AttackOutcome.MISS) {
                            helper.fail("expected a miss, got " + result.outcome());
                        }
                        expectUnhurt(helper, pig);
                        expectAlerted(helper, pig, husk);
                    },
                    5);
        } finally {
            RollService.release(husk);
            RollService.release(pig);
        }
        helper.succeed();
    }

    public static void aMissThatAngersNobodyLeavesTheTargetCalm(GameTestHelper helper) {
        Husk husk = CombatScenarios.spawnCalm(helper, EntityType.HUSK, 1, 1);
        Pig pig = CombatScenarios.spawnCalm(helper, EntityType.PIG, 3, 3);
        CombatScenarios.withRolls(
                helper,
                Rules.DEFAULTS,
                () -> {
                    // #minecraft:no_anger, as on a hit: 5+3=8 vs AC 10 misses
                    pig.hurt(helper.getLevel().damageSources().noAggroMobAttack(husk), VANILLA_HIT);
                    expectUnhurt(helper, pig);
                    if (pig.getLastHurtByMob() != null) {
                        helper.fail("a source in #minecraft:no_anger must not set the last attacker");
                    }
                },
                5);
        helper.succeed();
    }

    public static void aMobKeepsChasingAnAttackerWhoStepsBackOutOfItsFollowRange(GameTestHelper helper) {
        Husk husk = helper.spawn(EntityType.HUSK, new Vec3(1.5, 2, 3.3));
        husk.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(2.0);
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 near = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
        player.moveTo(near.x, near.y, near.z, 0.0F, 0.0F);
        player.setOnGround(true);
        helper.getLevel().addFreshEntity(player);
        helper.startSequence()
                .thenIdle(5)
                .thenExecute(() -> {
                    player.setOnGround(true);
                    player.fallDistance = 0.0F;
                    // 2 with no player bonus misses AC 9
                    CombatScenarios.withRolls(helper, NO_PLAYER_BONUS, () -> player.attack(husk), 2);
                    Vec3 back = helper.absoluteVec(new Vec3(1.5, 2, 0.7));
                    player.teleportTo(back.x, back.y, back.z);
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    if (husk.getTarget() != player) {
                        helper.fail("a step back past its follow range must not shake the husk off, its target is "
                                + husk.getTarget());
                    }
                    player.discard();
                })
                .thenSucceed();
    }

    public static void missesAlertTargetOffLeavesTheTargetUnaware(GameTestHelper helper) {
        Player player = JumpAttackScenarios.attacker(helper, false);
        Husk husk = CombatScenarios.spawnCalm(helper, EntityType.HUSK, 1, 1);
        Pig swung = CombatScenarios.spawnCalm(helper, EntityType.PIG, 3, 3);
        Pig driven = CombatScenarios.spawnCalm(helper, EntityType.PIG, 5, 5);
        RollService.suppress(husk);
        RollService.suppress(driven);
        try {
            CombatScenarios.withRolls(
                    helper,
                    MISSES_UNNOTICED,
                    () -> {
                        // 2+7=9 and 5+3=8, both against AC 10, miss
                        player.attack(swung);
                        RollService.performAttack(husk, driven, melee(helper, husk));
                        for (Pig pig : new Pig[] {swung, driven}) {
                            expectUnhurt(helper, pig);
                            if (pig.getLastHurtByMob() != null || pig.getLastDamageSource() != null) {
                                helper.fail("with the switch off, a miss must leave the target unaware");
                            }
                        }
                    },
                    2,
                    5);
        } finally {
            RollService.release(husk);
            RollService.release(driven);
        }
        helper.succeed();
    }

    private static AttackContext melee(GameTestHelper helper, LivingEntity attacker) {
        return AttackContext.melee(helper.getLevel().damageSources().mobAttack(attacker), attacker.getMainHandItem());
    }

    private static void expectUnhurt(GameTestHelper helper, LivingEntity target) {
        if (target.getHealth() < target.getMaxHealth() || target.hurtTime > 0) {
            helper.fail(
                    "a miss must neither damage nor hurt the target: health " + target.getHealth() + " of "
                            + target.getMaxHealth() + ", hurt time " + target.hurtTime + ", last damage "
                            + target.getLastDamageSource(),
                    target);
        }
    }

    private static void expectAlerted(GameTestHelper helper, LivingEntity target, LivingEntity attacker) {
        if (target.getLastHurtByMob() != attacker) {
            helper.fail("the target's last attacker must be " + attacker + ", was " + target.getLastHurtByMob());
        }
        DamageSource last = target.getLastDamageSource();
        if (last == null || last.getEntity() != attacker) {
            helper.fail("the target's last damage source must come from its attacker, was " + last);
        }
    }

    private static Rules withMissesAlertTarget(boolean alert) {
        Rules base = Rules.DEFAULTS;
        Rules.AttackRolls rolls = base.attackRolls();
        return new Rules(
                new Rules.AttackRolls(
                        rolls.enabled(),
                        rolls.players(),
                        rolls.mobs(),
                        rolls.projectiles(),
                        rolls.spells(),
                        alert,
                        rolls.farAttacksAlertTarget()),
                base.damageDice(),
                base.crits(),
                base.fumbles(),
                base.spells(),
                base.fallbacks(),
                base.feedback(),
                base.balance(),
                base.dryRun(),
                base.modifierProviders(),
                base.advantageSources());
    }
}
