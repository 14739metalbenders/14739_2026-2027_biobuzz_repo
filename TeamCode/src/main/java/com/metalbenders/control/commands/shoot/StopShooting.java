package com.metalbenders.control.commands.shoot;

import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.metalbenders.control.commands.launcher.SetLaunchGateState;
import com.metalbenders.control.commands.intake.StopIntake;

import com.metalbenders.control.RobotContainer;
import com.metalbenders.control.subsystems.LightingSubsystem;

import static com.metalbenders.constants.Constants.LaunchGateState.CLOSED;
import static com.metalbenders.constants.Constants.LaunchGateState.KICK;

public class StopShooting extends SequentialCommandGroup {

    private final LightingSubsystem lightingSubsystem;

    public StopShooting(RobotContainer robot) {
        this.lightingSubsystem = robot.getLighting();
        addCommands(
                new StopIntake(robot),
                new SetLaunchGateState(robot, KICK),
                new SetLaunchGateState(robot, CLOSED)
        );
//        addRequirements(robot.getLaunch());
    }

    @Override
    public void end(boolean interrupted) {
        super.end(interrupted);
        lightingSubsystem.onShotCompleted();
    }
}
