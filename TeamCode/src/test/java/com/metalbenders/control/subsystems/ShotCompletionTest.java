package com.metalbenders.control.subsystems;

import com.arcrobotics.ftclib.command.Command;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;
import com.metalbenders.control.commands.autonomous.AutoShoot;
import com.metalbenders.control.commands.shoot.StopShooting;
import com.pedropathing.math.Pose;
import org.junit.Test;

import static com.metalbenders.constants.Constants.IndicatorLedEnum.BLUE;
import static com.metalbenders.constants.Constants.IndicatorLedEnum.GREEN;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ShotCompletionTest {
    @Test
    public void bothShotCommandsRestoreColorOnCompletionAndInterruption() throws InterruptedException {
        for (boolean interrupted : new boolean[]{false, true}) {
            verifyShotReset(false, interrupted);
            verifyShotReset(true, interrupted);
        }
    }

    private void verifyShotReset(boolean autonomous, boolean interrupted) throws InterruptedException {
        SubsystemTestHardware hardware = new SubsystemTestHardware();
        IntakeSubsystem intake = new IntakeSubsystem(hardware.hardwareMap, hardware.telemetry);
        LaunchSubsystem launch = new LaunchSubsystem(
                hardware.hardwareMap, hardware.telemetry, Constants.OpModeType.TELEOP);
        LightingSubsystem lighting = new LightingSubsystem(hardware.servo, hardware.telemetry,
                Constants.AllianceColor.BLUE, new SubsystemTestHardware.AnimationTimer());
        RobotContainer robot = new RobotContainer(null, hardware.telemetry, Constants.OpModeType.TELEOP,
                Constants.AllianceColor.BLUE, new Pose(0, 0, 0), FieldSide.AUDIENCE) {
            @Override
            public IntakeSubsystem getIntake() {
                return intake;
            }

            @Override
            public LaunchSubsystem getLaunch() {
                return launch;
            }

            @Override
            public LightingSubsystem getLighting() {
                return lighting;
            }
        };
        Command command = autonomous ? new AutoShoot(robot, false) : new StopShooting(robot);
        assertFalse(command.getRequirements().contains(lighting));
        command.initialize();
        if (!interrupted) {
            long deadline = System.nanoTime() + 5_000_000_000L;
            while (!command.isFinished()) {
                assertTrue("Shooting sequence did not finish", System.nanoTime() < deadline);
                command.execute();
                Thread.sleep(5);
            }
        }
        lighting.updateShotReadiness(true);
        assertEquals(GREEN.getLedValue(), hardware.servoPosition, 0);
        command.end(interrupted);
        assertEquals(BLUE.getLedValue(), hardware.servoPosition, 0);
        lighting.updateShotReadiness(true);
        assertEquals(GREEN.getLedValue(), hardware.servoPosition, 0);
    }
}
