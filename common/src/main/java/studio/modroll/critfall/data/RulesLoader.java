package studio.modroll.critfall.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;
import java.util.function.Consumer;
import studio.modroll.critfall.Critfall;
import studio.modroll.critfall.api.dice.DiceExpression;
import studio.modroll.critfall.api.dice.DiceParseException;
import studio.modroll.critfall.combat.Rules;

/**
 * Reads {@code config/critfall/rules.json}. A missing file is created with the defaults; a
 * malformed or partial file NEVER crashes the server — bad values fall back to their default with
 * a warning, unknown keys warn, keys spec'd for later milestones are recognized but inert.
 */
public final class RulesLoader {

    /** Written verbatim when no config exists. Keep in sync with {@link Rules#DEFAULTS}. */
    public static final String DEFAULT_FILE = """
            {
              "format_version": 2,
              "attack_rolls": { "enabled": true, "players": true, "mobs": true, "projectiles": true, "spells": true, "misses_alert_target": true, "far_attacks_alert_target": true },
              "damage_dice": { "enabled": true },
              "crits": {
                "enabled": true,
                "rule": "max_dice",
                "nat20_always_hits": true,
                "apply_effect": { "enabled": true },
                "knockback": { "enabled": true }
              },
              "fumbles": {
                "enabled": true,
                "nat1_always_misses": true,
                "confirmation_roll": { "enabled": true, "dc": 10 },
                "cooldown_ticks": 200,
                "durability_break": { "enabled": false, "mode": "set_to_1", "percent": 25 },
                "hit_nearest_ally": { "enabled": true, "radius": 4, "can_hit_players": true, "respect_pvp_rules": true },
                "self_damage": { "enabled": false, "dice": "1d4" },
                "drop_weapon": { "enabled": false },
                "stumble": { "enabled": false, "slowness_ticks": 40 },
                "applies_to": "players_and_mobs"
              },
              "spells": {
                "saves": { "enabled": true, "default_dc": 13, "on_success": "half" }
              },
              "fallbacks": { "unknown_entity": "derive", "unknown_weapon": "derive", "unknown_spell": "derive" },
              "feedback": { "roll_visibility": "everyone", "flavor": { "enabled": true, "cooldown_ticks": 20, "kill_chance_percent": 25 } },
              "balance": { "global_damage_multiplier": 1.0, "disable_vanilla_armor_reduction": false, "armor_ac_divisor": 4, "toughness_ac_divisor": 4, "player_attack_bonus": 5 },
              "dry_run": { "enabled": false },
              "modifier_providers": { "enabled": true },
              "advantage_sources": { "jump_attack": true }
            }
            """;

    /** Bounds of {@code balance.armor_ac_divisor} and {@code toughness_ac_divisor}. */
    public static final int MAX_AC_DIVISOR = 100;

    /** {@code balance.player_attack_bonus} lies within ± this. */
    public static final int MAX_PLAYER_ATTACK_BONUS = 20;

    private RulesLoader() {}

    /** Loads the rules file, creating it with defaults when absent. Never throws. */
    public static Rules load(Path file) {
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, DEFAULT_FILE);
                Critfall.LOG.info("Wrote default rules config to {}", file);
                return Rules.DEFAULTS;
            }
            String text = Files.readString(file);
            JsonObject json = JsonParser.parseString(text).getAsJsonObject();
            if (RulesMigration.migrate(json)) {
                saveMigrated(file, json);
            }
            return parse(json, Critfall.LOG::warn);
        } catch (IOException | JsonParseException | IllegalStateException e) {
            Critfall.LOG.error("Could not read {} — using default rules: {}", file, e.toString());
            return Rules.DEFAULTS;
        }
    }

    /** Rewrites a file {@link RulesMigration} just moved, so the move happens once. The rules apply either way. */
    private static void saveMigrated(Path file, JsonObject json) {
        try {
            Files.writeString(file, RulesFileFormat.write(json));
            Critfall.LOG.info(RulesMigration.MESSAGE, file);
        } catch (IOException e) {
            Critfall.LOG.warn("Could not save {} after moving it to 0.2.18's armor rule: {}", file, e.toString());
        }
    }

    public static Rules parse(JsonObject json, Consumer<String> warn) {
        LenientJson j = new LenientJson(json, "rules.json", warn);
        j.checkFormatVersion(Rules.FORMAT_VERSION);
        LenientJson advantage = j.object("advantage_sources");
        Rules.AdvantageSources advantageSources = new Rules.AdvantageSources(advantage.getBool("jump_attack", true));
        for (String planned :
                List.of("attack_from_behind", "target_blinded", "sneak_attack", "low_attack_cooldown_disadvantage")) {
            advantage.reserved(planned, "this advantage source lands in a later milestone");
        }

        LenientJson attackRolls = j.object("attack_rolls");
        Rules.AttackRolls attack = new Rules.AttackRolls(
                attackRolls.getBool("enabled", true),
                attackRolls.getBool("players", true),
                attackRolls.getBool("mobs", true),
                attackRolls.getBool("projectiles", true),
                attackRolls.getBool("spells", true),
                attackRolls.getBool("misses_alert_target", true),
                attackRolls.getBool("far_attacks_alert_target", true));

        boolean damageDice = j.object("damage_dice").getBool("enabled", true);

        LenientJson crits = j.object("crits");
        Rules.Crits critRules = new Rules.Crits(
                crits.getBool("enabled", true),
                parseEnum(crits, "rule", Rules.CritRule.class, Rules.CritRule.MAX_DICE, warn),
                crits.getBool("nat20_always_hits", true),
                crits.object("apply_effect").getBool("enabled", true),
                crits.object("knockback").getBool("enabled", true));

        LenientJson fumbles = j.object("fumbles");
        LenientJson confirmation = fumbles.object("confirmation_roll");
        LenientJson durability = fumbles.object("durability_break");
        String modeText = durability.getString("mode", "set_to_1");
        Rules.DurabilityMode durabilityMode = parseDurabilityMode(modeText, warn);
        int defaultPercent = shorthandPercent(modeText).orElse(25);
        LenientJson hitNearestAlly = fumbles.object("hit_nearest_ally");
        LenientJson selfDamage = fumbles.object("self_damage");
        LenientJson stumble = fumbles.object("stumble");
        Rules.Fumbles fumbleRules = new Rules.Fumbles(
                fumbles.getBool("enabled", true),
                fumbles.getBool("nat1_always_misses", true),
                confirmation.getBool("enabled", true),
                intInRange(confirmation, "dc", 10, 2, 20, warn),
                intInRange(fumbles, "cooldown_ticks", 200, 0, Integer.MAX_VALUE, warn),
                durability.getBool("enabled", false),
                durabilityMode,
                intInRange(durability, "percent", defaultPercent, 1, 100, warn),
                new Rules.HitNearestAlly(
                        hitNearestAlly.getBool("enabled", true),
                        intInRange(hitNearestAlly, "radius", 4, 1, 64, warn),
                        hitNearestAlly.getBool("can_hit_players", true),
                        hitNearestAlly.getBool("respect_pvp_rules", true)),
                new Rules.SelfDamage(
                        selfDamage.getBool("enabled", false),
                        parseDice(selfDamage, "dice", Rules.SelfDamage.DEFAULTS.dice(), warn)),
                fumbles.object("drop_weapon").getBool("enabled", false),
                new Rules.Stumble(
                        stumble.getBool("enabled", false),
                        intInRange(stumble, "slowness_ticks", 40, 1, Integer.MAX_VALUE, warn)),
                parseEnum(fumbles, "applies_to", Rules.AppliesTo.class, Rules.AppliesTo.PLAYERS_AND_MOBS, warn));

        LenientJson saves = j.object("spells").object("saves");
        Rules.Spells spellRules = new Rules.Spells(new Rules.SpellSaves(
                saves.getBool("enabled", true),
                intInRange(saves, "default_dc", 13, 1, 30, warn),
                parseEnum(saves, "on_success", Rules.SaveOutcome.class, Rules.SaveOutcome.HALF, warn)));

        LenientJson fallbacks = j.object("fallbacks");
        Rules.Fallbacks fallbackRules = new Rules.Fallbacks(
                parseEnum(fallbacks, "unknown_entity", Rules.FallbackMode.class, Rules.FallbackMode.DERIVE, warn),
                parseEnum(fallbacks, "unknown_weapon", Rules.FallbackMode.class, Rules.FallbackMode.DERIVE, warn),
                parseEnum(fallbacks, "unknown_spell", Rules.FallbackMode.class, Rules.FallbackMode.DERIVE, warn));

        LenientJson feedback = j.object("feedback");
        feedback.reserved("sounds", "now a client-side setting in config/critfall/client.json");
        feedback.reserved("particles", "now a client-side setting in config/critfall/client.json");
        Rules.FeedbackVisibility visibility = parseEnum(
                feedback, "roll_visibility", Rules.FeedbackVisibility.class, Rules.FeedbackVisibility.EVERYONE, warn);
        LenientJson flavor = feedback.object("flavor");
        Rules.Feedback.Flavor flavorRules = new Rules.Feedback.Flavor(
                flavor.getBool("enabled", true),
                intInRange(flavor, "cooldown_ticks", 20, 0, Integer.MAX_VALUE, warn),
                intInRange(flavor, "kill_chance_percent", Rules.Feedback.Flavor.DEFAULT_KILL_CHANCE, 0, 100, warn));
        Rules.Feedback feedbackRules = new Rules.Feedback(visibility, flavorRules);

        LenientJson balance = j.object("balance");
        double multiplier = balance.getDouble("global_damage_multiplier", 1.0);
        // isFinite guards the 1e999-style overflow-to-Infinity (and NaN, which passes "<= 0"
        // because NaN comparisons are false) — either would poison every rolled hit's damage.
        if (!Double.isFinite(multiplier) || multiplier <= 0) {
            warn.accept("rules.json: 'global_damage_multiplier' must be a positive finite number, using 1.0");
            multiplier = 1.0;
        }
        boolean bypassArmor = balance.getBool("disable_vanilla_armor_reduction", false);
        Rules.Balance balanceRules = new Rules.Balance(
                multiplier,
                bypassArmor,
                intInRange(
                        balance, "armor_ac_divisor", Rules.Balance.DEFAULT_ARMOR_AC_DIVISOR, 1, MAX_AC_DIVISOR, warn),
                intInRange(
                        balance,
                        "toughness_ac_divisor",
                        Rules.Balance.DEFAULT_TOUGHNESS_AC_DIVISOR,
                        1,
                        MAX_AC_DIVISOR,
                        warn),
                intInRange(
                        balance,
                        "player_attack_bonus",
                        Rules.Balance.DEFAULT_PLAYER_ATTACK_BONUS,
                        -MAX_PLAYER_ATTACK_BONUS,
                        MAX_PLAYER_ATTACK_BONUS,
                        warn));

        Rules.DryRun dryRun = new Rules.DryRun(j.object("dry_run").getBool("enabled", false));
        Rules.ModifierProviders modifierProviders =
                new Rules.ModifierProviders(j.object("modifier_providers").getBool("enabled", true));

        j.finish();
        return new Rules(
                attack,
                damageDice,
                critRules,
                fumbleRules,
                spellRules,
                fallbackRules,
                feedbackRules,
                balanceRules,
                dryRun,
                modifierProviders,
                advantageSources);
    }

    /**
     * Accepts {@code "set_to_1"}, {@code "percent_loss"}, and the shorthand
     * {@code "percent_loss:25"}; an explicit {@code percent} key overrides the shorthand suffix.
     */
    private static Rules.DurabilityMode parseDurabilityMode(String text, Consumer<String> warn) {
        return switch (text.startsWith("percent_loss:") ? "percent_loss" : text) {
            case "set_to_1" -> Rules.DurabilityMode.SET_TO_1;
            case "percent_loss" -> Rules.DurabilityMode.PERCENT_LOSS;
            default -> {
                warn.accept("rules.json: unknown durability mode \"" + text + "\", using set_to_1");
                yield Rules.DurabilityMode.SET_TO_1;
            }
        };
    }

    private static OptionalInt shorthandPercent(String modeText) {
        if (!modeText.startsWith("percent_loss:")) {
            return OptionalInt.empty();
        }
        try {
            return OptionalInt.of(Integer.parseInt(modeText.substring("percent_loss:".length())));
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }

    private static DiceExpression parseDice(LenientJson json, String key, DiceExpression def, Consumer<String> warn) {
        return json.optionalString(key)
                .map(text -> {
                    try {
                        return DiceExpression.parse(text);
                    } catch (DiceParseException e) {
                        warn.accept("rules.json: bad dice \"" + text + "\" for '" + key + "' (" + e.getMessage()
                                + "), using " + def);
                        return def;
                    }
                })
                .orElse(def);
    }

    private static <E extends Enum<E>> E parseEnum(
            LenientJson json, String key, Class<E> type, E def, Consumer<String> warn) {
        String text = json.getString(key, def.name().toLowerCase(Locale.ROOT));
        try {
            return Enum.valueOf(type, text.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            warn.accept("rules.json: unknown value \"" + text + "\" for '" + key + "', using "
                    + def.name().toLowerCase(Locale.ROOT));
            return def;
        }
    }

    private static int intInRange(LenientJson json, String key, int def, int min, int max, Consumer<String> warn) {
        int value = json.getInt(key, def);
        if (value < min || value > max) {
            warn.accept("rules.json: '" + key + "' must be between " + min + " and " + max + ", using " + def);
            return def;
        }
        return value;
    }
}
