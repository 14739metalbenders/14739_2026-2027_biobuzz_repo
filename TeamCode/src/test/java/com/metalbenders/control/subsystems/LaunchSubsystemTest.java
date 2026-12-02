package com.metalbenders.control.subsystems;

import com.metalbenders.constants.Constants;
import com.metalbenders.constants.VelocityLookupTable;
import org.junit.After;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LaunchSubsystemTest {
    private final double originalOverride = LaunchSubsystem.theVelocity;
    private final double originalTolerance = LaunchSubsystem.READY_VELOCITY_TOLERANCE;

    @After
    public void restoreConfiguration() {
        LaunchSubsystem.theVelocity = originalOverride;
        LaunchSubsystem.READY_VELOCITY_TOLERANCE = originalTolerance;
    }

    @Test
    public void acceptsBothToleranceBoundariesInLookupTableUnits() {
        double target = VelocityLookupTable.getTargetVelocity(40);

        assertEquals(50, LaunchSubsystem.READY_VELOCITY_TOLERANCE, 0);
        assertTrue(LaunchSubsystem.isVelocityWithinTolerance(target - 50, target, 50));
        assertTrue(LaunchSubsystem.isVelocityWithinTolerance(target, target, 50));
        assertTrue(LaunchSubsystem.isVelocityWithinTolerance(target + 50, target, 50));
        assertFalse(LaunchSubsystem.isVelocityWithinTolerance(target - 50.001, target, 50));
        assertFalse(LaunchSubsystem.isVelocityWithinTolerance(target + 50.001, target, 50));
    }

    @Test
    public void readinessUsesTheSameSetpointAsSetVelocityIncludingOverride() {
        SubsystemTestHardware hardware = new SubsystemTestHardware();
        LaunchSubsystem launcher = new LaunchSubsystem(
                hardware.hardwareMap, hardware.telemetry, Constants.OpModeType.TELEOP);
        LaunchSubsystem.theVelocity = 0;
        launcher.updateLauncherVelocity(40 / Constants.CONVERT_METERS_TO_INCHES);
        double target = VelocityLookupTable.getTargetVelocity(40);
        hardware.actualVelocity = target;
        launcher.periodic();
        assertEquals(target, launcher.getTargetVelocity(), 1e-8);
        assertEquals(target, hardware.commandedVelocity, 1e-8);
        assertTrue(launcher.isAtTargetVelocity());

        LaunchSubsystem.theVelocity = target + 200;
        launcher.periodic();
        assertEquals(target + 200, hardware.commandedVelocity, 1e-8);
        assertEquals(hardware.commandedVelocity, launcher.getTargetVelocity(), 0);
        assertFalse(launcher.isAtTargetVelocity());
        hardware.actualVelocity = hardware.commandedVelocity;
        assertTrue(launcher.isAtTargetVelocity());

        LaunchSubsystem.theVelocity = -1;
        launcher.periodic();
        assertEquals(target, hardware.commandedVelocity, 1e-8);
    }

    @Test
    public void configurableToleranceAppliesWithoutConversionOrGateFiltering() {
        SubsystemTestHardware hardware = new SubsystemTestHardware();
        LaunchSubsystem launcher = new LaunchSubsystem(
                hardware.hardwareMap, hardware.telemetry, Constants.OpModeType.TELEOP);
        LaunchSubsystem.theVelocity = 1200;
        hardware.actualVelocity = 1275;
        LaunchSubsystem.READY_VELOCITY_TOLERANCE = 50;
        assertFalse(launcher.isAtTargetVelocity());
        LaunchSubsystem.READY_VELOCITY_TOLERANCE = 75;
        for (Constants.LaunchGateState state : Constants.LaunchGateState.values()) {
            launcher.setLaunchGateState(state);
            assertTrue(launcher.isAtTargetVelocity());
        }
    }

    @Test
    public void stoppedTargetsAndInvalidValuesAreNotReady() {
        assertFalse(LaunchSubsystem.isVelocityWithinTolerance(0, 0, 50));
        assertFalse(LaunchSubsystem.isVelocityWithinTolerance(-100, -100, 50));
        assertFalse(LaunchSubsystem.isVelocityWithinTolerance(1200, 1200, -1));
        assertTrue(LaunchSubsystem.isVelocityWithinTolerance(1200, 1200, 0));
        for (double invalid : new double[]{Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertFalse(LaunchSubsystem.isVelocityWithinTolerance(invalid, 1200, 50));
            assertFalse(LaunchSubsystem.isVelocityWithinTolerance(1200, invalid, 50));
            assertFalse(LaunchSubsystem.isVelocityWithinTolerance(1200, 1200, invalid));
        }
    }
}
