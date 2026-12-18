package studio.modroll.critfall.neoforge.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import studio.modroll.critfall.Critfall;
import studio.modroll.critfall.gametest.MissScenarios;

/** NeoForge registration shim: delegates to the shared {@link MissScenarios} bodies. */
@GameTestHolder(Critfall.MOD_ID)
@PrefixGameTestTemplate(false)
public class MissGameTests {

    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE)
    public void aMissedSwingTurnsTheTargetOnThePlayer(GameTestHelper helper) {
        MissScenarios.aMissedSwingTurnsTheTargetOnThePlayer(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aMissedWolfTurnsOnItsAttacker(GameTestHelper helper) {
        MissScenarios.aMissedWolfTurnsOnItsAttacker(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aFumbleAlsoTurnsTheTarget(GameTestHelper helper) {
        MissScenarios.aFumbleAlsoTurnsTheTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aDrivenMissTurnsTheTarget(GameTestHelper helper) {
        MissScenarios.aDrivenMissTurnsTheTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aMissThatAngersNobodyLeavesTheTargetCalm(GameTestHelper helper) {
        MissScenarios.aMissThatAngersNobodyLeavesTheTargetCalm(helper);
    }

    @GameTest(template = TEMPLATE)
    public void missesAlertTargetOffLeavesTheTargetUnaware(GameTestHelper helper) {
        MissScenarios.missesAlertTargetOffLeavesTheTargetUnaware(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aMobKeepsChasingAnAttackerWhoStepsBackOutOfItsFollowRange(GameTestHelper helper) {
        MissScenarios.aMobKeepsChasingAnAttackerWhoStepsBackOutOfItsFollowRange(helper);
    }
}
