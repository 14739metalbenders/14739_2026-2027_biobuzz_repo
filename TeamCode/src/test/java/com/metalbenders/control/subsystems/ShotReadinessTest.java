package com.metalbenders.control.subsystems;

import com.metalbenders.control.RobotContainer;
import com.metalbenders.util.TurretController;
import org.junit.After;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ShotReadinessTest {
    private final double originalDeadband = TurretController.AIM_DEADBAND;

    @After
    public void restoreDeadband() {
        TurretController.AIM_DEADBAND = originalDeadband;
    }

    @Test
    public void requiresTargetVelocityAlignmentAndIntakeStagesTogether() {
        TurretController.AIM_DEADBAND = 2;
        for (boolean targetVisible : new boolean[]{false, true}) {
            for (boolean atVelocity : new boolean[]{false, true}) {
                for (boolean intakeFull : new boolean[]{false, true}) {
                    if (targetVisible && atVelocity && intakeFull) {
                        assertTrue(RobotContainer.isShotReady(targetVisible, atVelocity, 0, intakeFull));
                    } else {
                        assertFalse(RobotContainer.isShotReady(targetVisible, atVelocity, 0, intakeFull));
                    }
                    assertFalse(RobotContainer.isShotReady(targetVisible, atVelocity, 3, intakeFull));
                    assertFalse(RobotContainer.isShotReady(targetVisible, atVelocity, -3, intakeFull));
                }
            }
        }
    }

    @Test
    public void notReadyWhenIntakeStagesNotAllTriggered() {
        TurretController.AIM_DEADBAND = 2;
        assertFalse(RobotContainer.isShotReady(true, true, 0, false));
    }

    @Test
    public void usesTheExistingStrictConfigurableDeadbandInBothDirections() {
        TurretController.AIM_DEADBAND = 2;
        assertTrue(RobotContainer.isShotReady(true, true, 1.999, true));
        assertTrue(RobotContainer.isShotReady(true, true, -1.999, true));
        assertFalse(RobotContainer.isShotReady(true, true, 2, true));
        assertFalse(RobotContainer.isShotReady(true, true, -2, true));
        assertFalse(RobotContainer.isShotReady(true, true, 2.001, true));
        assertFalse(RobotContainer.isShotReady(true, true, -2.001, true));
        TurretController.AIM_DEADBAND = 3;
        assertTrue(RobotContainer.isShotReady(true, true, 2.5, true));
        assertTrue(RobotContainer.isShotReady(true, true, -2.5, true));
    }

    @Test
    public void invalidAimInputsNeverIndicateReadiness() {
        for (double invalid : new double[]{Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertFalse(RobotContainer.isShotReady(true, true, invalid, true));
            TurretController.AIM_DEADBAND = invalid;
            assertFalse(RobotContainer.isShotReady(true, true, 0, true));
        }
        TurretController.AIM_DEADBAND = 0;
        assertFalse(RobotContainer.isShotReady(true, true, 0, true));
        TurretController.AIM_DEADBAND = -1;
        assertFalse(RobotContainer.isShotReady(true, true, 0, true));
    }
}
