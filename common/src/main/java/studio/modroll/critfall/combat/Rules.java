package studio.modroll.critfall.combat;

import studio.modroll.critfall.api.dice.DiceExpression;

/**
 * Feature flags for every combat mechanic, loaded from {@code config/critfall/rules.json} (see
 * docs/rules-config.md). Turning any flag off must cleanly restore vanilla behavior for that
 * mechanic only — GameTests enforce this per flag.
 *
 * <p>Defaults are conservative about fumble frequency: real-time combat rolls
 * 30+ attacks/minute, so raw 5% nat-1 consequences would fire constantly. Confirmation roll is ON
 * and a 10s cooldown applies out of the box.
 */
public record Rules(
        AttackRolls attackRolls,
        boolean damageDice,
        Crits crits,
        Fumbles fumbles,
        Spells spells,
        Fallbacks fallbacks,
        Feedback feedback,
        Balance balance,
        DryRun dryRun,
        ModifierProviders modifierProviders,
        AdvantageSources advantageSources) {

    /** 2 since 0.2.18; a file below it is migrated once when loaded ({@code RulesMigration}). */
    public static final int FORMAT_VERSION = 2;

    /** For call sites that predate advantage sources, which default on. */
    public Rules(
            AttackRolls attackRolls,
            boolean damageDice,
            Crits crits,
            Fumbles fumbles,
            Spells spells,
            Fallbacks fallbacks,
            Feedback feedback,
            Balance balance,
            DryRun dryRun,
            ModifierProviders modifierProviders) {
        this(
                attackRolls,
                damageDice,
                crits,
                fumbles,
                spells,
                fallbacks,
                feedback,
                balance,
                dryRun,
                modifierProviders,
                AdvantageSources.DEFAULTS);
    }

    /** For call sites that predate modifier providers, which default on. */
    public Rules(
            AttackRolls attackRolls,
            boolean damageDice,
            Crits crits,
            Fumbles fumbles,
            Spells spells,
            Fallbacks fallbacks,
            Feedback feedback,
            Balance balance,
            DryRun dryRun) {
        this(
                attackRolls,
                damageDice,
                crits,
                fumbles,
                spells,
                fallbacks,
                feedback,
                balance,
                dryRun,
                ModifierProviders.DEFAULTS);
    }

    /**
     * Convenience constructor for call sites that predate dry-run (all tests/GameTests build
     * combat rules without it) — dry-run defaults off, so behaviour is unchanged.
     */
    public Rules(
            AttackRolls attackRolls,
            boolean damageDice,
            Crits crits,
            Fumbles fumbles,
            Spells spells,
            Fallbacks fallbacks,
            Feedback feedback,
            Balance balance) {
        this(attackRolls, damageDice, crits, fumbles, spells, fallbacks, feedback, balance, DryRun.DEFAULTS);
    }

    /**
     * @param missesAlertTarget a rolled miss still tells its target who attacked it, as a hit's hurt does, so the
     *     target turns on its attacker ({@link Misses}). Off leaves the target unaware, as before 0.2.27.
     * @param farAttacksAlertTarget a mob attacked from beyond its follow range still goes after its attacker
     *     ({@link FarAttacks}). Off, it turns and at once gives up, as before 0.2.27.
     */
    public record AttackRolls(
            boolean enabled,
            boolean players,
            boolean mobs,
            boolean projectiles,
            boolean spells,
            boolean missesAlertTarget,
            boolean farAttacksAlertTarget) {
        public static final AttackRolls DEFAULTS = new AttackRolls(true, true, true, true, true);

        /** For call sites that predate {@code misses_alert_target} and {@code far_attacks_alert_target}, both on. */
        public AttackRolls(boolean enabled, boolean players, boolean mobs, boolean projectiles, boolean spells) {
            this(enabled, players, mobs, projectiles, spells, true, true);
        }
    }

    /** How a critical hit computes damage. */
    public enum CritRule {
        /** Dice maximized, modifiers unchanged. */
        MAX_DICE,
        /** Dice rolled twice, modifiers added once (5e style). */
        DOUBLE_DICE,
        /** Roll once, double everything. */
        DOUBLE_TOTAL
    }

    /**
     * @param applyEffect gates the {@code critfall:apply_effect} outcome effect (status effect on
     *     the target, e.g. the nat-20 "shot in the eye" slowness)
     * @param knockback gates the {@code critfall:knockback} outcome effect
     */
    public record Crits(
            boolean enabled, CritRule rule, boolean nat20AlwaysHits, boolean applyEffect, boolean knockback) {
        public static final Crits DEFAULTS = new Crits(true, CritRule.MAX_DICE, true, true, true);
    }

    /** How a fumble damages the attacker's weapon. */
    public enum DurabilityMode {
        /** Drop remaining durability to 1 — dramatic, one fumble nearly trashes the tool. */
        SET_TO_1,
        /** Lose {@code durabilityPercent}% of max durability — repeated fumbles wear instead. */
        PERCENT_LOSS
    }

    /** Whose nat 1s can trigger fumble consequences at all. */
    public enum AppliesTo {
        PLAYERS,
        MOBS,
        PLAYERS_AND_MOBS
    }

    /**
     * Gate + defaults for the {@code critfall:hit_nearest_ally} effect: the fumbled swing lands
     * on the nearest bystander around the attacker instead. {@code canHitPlayers} and
     * {@code respectPvpRules} are server policy, never overridable from datapack tables.
     */
    public record HitNearestAlly(boolean enabled, int radius, boolean canHitPlayers, boolean respectPvpRules) {
        public static final HitNearestAlly DEFAULTS = new HitNearestAlly(true, 4, true, true);
    }

    /** Gate + default dice for the {@code critfall:self_damage} effect. */
    public record SelfDamage(boolean enabled, DiceExpression dice) {
        public static final SelfDamage DEFAULTS = new SelfDamage(false, DiceExpression.parse("1d4"));
    }

    /** Gate + default duration for the {@code critfall:stumble} effect (slowness on the attacker). */
    public record Stumble(boolean enabled, int slownessTicks) {
        public static final Stumble DEFAULTS = new Stumble(false, 40);
    }

    /**
     * @param confirmationRoll a nat 1 only triggers consequences if a second d20 rolls below
     *     {@code confirmationDc} — roughly halves real-time fumble frequency
     * @param cooldownTicks after a triggered fumble, further nat 1s are plain misses this long
     * @param durabilityBreak gates the {@code critfall:damage_durability} outcome effect; off by
     *     default since 0.2.17, so a fumble never wears gear down unless the server opts in
     * @param dropWeapon gates the {@code critfall:drop_weapon} outcome effect
     */
    public record Fumbles(
            boolean enabled,
            boolean nat1AlwaysMisses,
            boolean confirmationRoll,
            int confirmationDc,
            int cooldownTicks,
            boolean durabilityBreak,
            DurabilityMode durabilityMode,
            int durabilityPercent,
            HitNearestAlly hitNearestAlly,
            SelfDamage selfDamage,
            boolean dropWeapon,
            Stumble stumble,
            AppliesTo appliesTo) {
        public static final Fumbles DEFAULTS = new Fumbles(
                true,
                true,
                true,
                10,
                200,
                false,
                DurabilityMode.SET_TO_1,
                25,
                HitNearestAlly.DEFAULTS,
                SelfDamage.DEFAULTS,
                false,
                Stumble.DEFAULTS,
                AppliesTo.PLAYERS_AND_MOBS);
    }

    /** What a successful saving throw leaves of the damage. */
    public enum SaveOutcome {
        /** Half damage (rounded down for rolled dice) — the 5e AoE default. */
        HALF,
        /** No damage at all. */
        NEGATE
    }

    /**
     * The save-based spell resolution: a spell profile with {@code "resolution": "save"} has
     * the TARGET roll d20 + save bonus vs a DC instead of the caster rolling to hit — AoE spells
     * feel wrong with to-hit. {@code defaultDc}/{@code onSuccess} apply when the profile does not
     * override them. With {@code enabled} off, save-profiles resolve as attack rolls instead.
     */
    public record SpellSaves(boolean enabled, int defaultDc, SaveOutcome onSuccess) {
        public static final SpellSaves DEFAULTS = new SpellSaves(true, 13, SaveOutcome.HALF);
    }

    public record Spells(SpellSaves saves) {
        public static final Spells DEFAULTS = new Spells(SpellSaves.DEFAULTS);
    }

    /** What happens for entities/items no profile matches. */
    public enum FallbackMode {
        /** Derive plausible stats from vanilla attributes. */
        DERIVE,
        /** Leave the damage event entirely vanilla. */
        VANILLA_PASSTHROUGH
    }

    /** {@code unknownSpell} decides spell-classified damage whose type no spell profile matches. */
    public record Fallbacks(FallbackMode unknownEntity, FallbackMode unknownWeapon, FallbackMode unknownSpell) {
        public static final Fallbacks DEFAULTS =
                new Fallbacks(FallbackMode.DERIVE, FallbackMode.DERIVE, FallbackMode.DERIVE);
    }

    /** Who sees the roll readout. */
    public enum FeedbackVisibility {
        EVERYONE,
        ATTACKER_ONLY,
        OFF
    }

    /**
     * Server-side feedback policy. {@code visibility} gates who receives roll feedback at all;
     * {@code flavor} is the server-authoritative anti-spam gate for narrative flavor lines.
     * Sounds/particles/flavor-display toggles live in the CLIENT config, not here — rendering is
     * client-side.
     */
    public record Feedback(FeedbackVisibility visibility, Flavor flavor) {
        /**
         * @param enabled server master switch for sending flavor lines
         * @param cooldownTicks per-target minimum ticks between non-priority flavor lines
         * @param killChancePercent how likely an ordinary kill is to get a line, 0 to 100; a named mob
         *     or a boss ({@code #c:bosses}) always gets one
         */
        public record Flavor(boolean enabled, int cooldownTicks, int killChancePercent) {
            public static final int DEFAULT_KILL_CHANCE = 25;
            public static final Flavor DEFAULTS = new Flavor(true, 20, DEFAULT_KILL_CHANCE);

            /** For call sites that predate the kill chance, which defaults to 1 in 4. */
            public Flavor(boolean enabled, int cooldownTicks) {
                this(enabled, cooldownTicks, DEFAULT_KILL_CHANCE);
            }
        }

        public static final Feedback DEFAULTS = new Feedback(FeedbackVisibility.EVERYONE, Flavor.DEFAULTS);
    }

    /**
     * @param disableVanillaArmorReduction rolled hits skip vanilla's armor reduction, leaving armor to AC
     *     alone (the rule before 0.2.18)
     * @param armorAcDivisor armor points per point of derived AC: {@code AC = 10 + armor / armorAcDivisor +
     *     toughness / toughnessAcDivisor}
     * @param playerAttackBonus added to a player's derived attack bonus (one with no profile value)
     */
    public record Balance(
            double globalDamageMultiplier,
            boolean disableVanillaArmorReduction,
            int armorAcDivisor,
            int toughnessAcDivisor,
            int playerAttackBonus) {
        public static final int DEFAULT_ARMOR_AC_DIVISOR = 4;
        public static final int DEFAULT_TOUGHNESS_AC_DIVISOR = 4;
        public static final int DEFAULT_PLAYER_ATTACK_BONUS = 5;
        public static final Balance DEFAULTS = new Balance(1.0, false);

        /** The divisors and player bonus at their defaults, as a file that leaves them out reads. */
        public Balance(double globalDamageMultiplier, boolean disableVanillaArmorReduction) {
            this(
                    globalDamageMultiplier,
                    disableVanillaArmorReduction,
                    DEFAULT_ARMOR_AC_DIVISOR,
                    DEFAULT_TOUGHNESS_AC_DIVISOR,
                    DEFAULT_PLAYER_ATTACK_BONUS);
        }
    }

    /** Dry-run: rolls are computed and shown but vanilla damage still applies. */
    public record DryRun(boolean enabled) {
        public static final DryRun DEFAULTS = new DryRun(false);
    }

    /** Off ignores any registered {@link studio.modroll.critfall.api.ModifierProvider}. */
    public record ModifierProviders(boolean enabled) {
        public static final ModifierProviders DEFAULTS = new ModifierProviders(true);
    }

    /**
     * Situations that grant a real-time attack roll advantage.
     *
     * @param jumpAttack a player melee hit that meets vanilla's critical-hit conditions (falling,
     *     fully charged, not sprinting...) rolls with advantage instead of taking vanilla's crit
     *     damage multiplier. Off leaves jump crits exactly as before: a normal roll, and the vanilla
     *     multiplier on the vanilla amount.
     */
    public record AdvantageSources(boolean jumpAttack) {
        public static final AdvantageSources DEFAULTS = new AdvantageSources(true);
    }

    public static final Rules DEFAULTS = new Rules(
            AttackRolls.DEFAULTS,
            true,
            Crits.DEFAULTS,
            Fumbles.DEFAULTS,
            Spells.DEFAULTS,
            Fallbacks.DEFAULTS,
            Feedback.DEFAULTS,
            Balance.DEFAULTS);
}
