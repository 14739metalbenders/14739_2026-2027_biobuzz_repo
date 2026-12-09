package com.metalbenders.control.commands.autonomous;

import com.arcrobotics.ftclib.command.ParallelDeadlineGroup;
import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.arcrobotics.ftclib.command.WaitCommand;
import com.metalbenders.constants.Constants;
import com.metalbenders.control.commands.launcher.SetLaunchGateState;
import com.metalbenders.control.commands.intake.RunIntake;
import com.metalbenders.control.commands.intake.StopIntake;
import com.metalbenders.control.commands.turret.ManualTurretUpdate;
import com.metalbenders.control.subsystems.IntakeSubsystem;
import com.metalbenders.control.subsystems.LaunchSubsystem;
import com.metalbenders.control.subsystems.LightingSubsystem;
import com.metalbenders.control.RobotContainer;

import static com.metalbenders.constants.Constants.IntakeState.SHOOT;
import static com.metalbenders.constants.Constants.LaunchGateState.CLOSED;
import static com.metalbenders.constants.Constants.LaunchGateState.KICK;
import static com.metalbenders.constants.Constants.LaunchGateState.OPEN;
import static com.metalbenders.constants.Constants.TIME_TO_WAIT_TO_SHOOT_BEFORE_KICK;

public class AutoShoot extends SequentialCommandGroup {

    private final IntakeSubsystem intakeSubsystem;
    private final LaunchSubsystem launchSubsystem;
    private final LightingSubsystem lightingSubsystem;
    private boolean shouldZeroTurretHeading = true;

    public AutoShoot(RobotContainer robot, boolean shouldZeroTurretHeading) {
        this.intakeSubsystem = robot.getIntake();
        this.launchSubsystem = robot.getLaunch();
        this.lightingSubsystem = robot.getLighting();
        this.shouldZeroTurretHeading = shouldZeroTurretHeading;
        addShootCommands(robot);
    }

    private void addShootCommands(RobotContainer robot) {
        if (shouldZeroTurretHeading) {
            addCommands(new ManualTurretUpdate(robot, 0));
        }
        addCommands(
                new WaitCommand(500),
                new ParallelDeadlineGroup(
                        new WaitCommand(TIME_TO_WAIT_TO_SHOOT_BEFORE_KICK),
                        new SetLaunchGateState(robot, OPEN),
                        new RunIntake(robot, SHOOT)
                ),
                new StopIntake(robot),
                new SetLaunchGateState(robot, KICK),
                new SetLaunchGateState(robot, CLOSED)
        );
    }

    @Override
    public void end(boolean interrupted) {
        super.end(interrupted);
        if (interrupted) {
            //Sub-commands were canceled mid-sequence, so put the hardware in a safe state directly
            intakeSubsystem.setIntakeState(Constants.IntakeState.STOP);
            launchSubsystem.setLaunchGateState(CLOSED);
        }
        lightingSubsystem.onShotCompleted();
    }
}
