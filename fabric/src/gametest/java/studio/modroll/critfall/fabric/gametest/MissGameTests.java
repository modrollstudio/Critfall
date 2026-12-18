package studio.modroll.critfall.fabric.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import studio.modroll.critfall.gametest.MissScenarios;

/** Fabric registration shim: delegates to the shared {@link MissScenarios} bodies. */
public class MissGameTests implements FabricGameTest {

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void aMissedSwingTurnsTheTargetOnThePlayer(GameTestHelper helper) {
        MissScenarios.aMissedSwingTurnsTheTargetOnThePlayer(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void aMissedWolfTurnsOnItsAttacker(GameTestHelper helper) {
        MissScenarios.aMissedWolfTurnsOnItsAttacker(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void aFumbleAlsoTurnsTheTarget(GameTestHelper helper) {
        MissScenarios.aFumbleAlsoTurnsTheTarget(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void aDrivenMissTurnsTheTarget(GameTestHelper helper) {
        MissScenarios.aDrivenMissTurnsTheTarget(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void aMissThatAngersNobodyLeavesTheTargetCalm(GameTestHelper helper) {
        MissScenarios.aMissThatAngersNobodyLeavesTheTargetCalm(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void missesAlertTargetOffLeavesTheTargetUnaware(GameTestHelper helper) {
        MissScenarios.missesAlertTargetOffLeavesTheTargetUnaware(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void aMobKeepsChasingAnAttackerWhoStepsBackOutOfItsFollowRange(GameTestHelper helper) {
        MissScenarios.aMobKeepsChasingAnAttackerWhoStepsBackOutOfItsFollowRange(helper);
    }
}
