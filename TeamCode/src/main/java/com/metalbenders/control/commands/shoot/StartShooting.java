package com.metalbenders.control.commands.shoot;

import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.metalbenders.control.commands.launcher.SetLaunchGateState;
import com.metalbenders.control.commands.intake.RunIntake;

import com.metalbenders.control.RobotContainer;

import static com.metalbenders.constants.Constants.IntakeState.SHOOT;
import static com.metalbenders.constants.Constants.LaunchGateState.OPEN;

public class StartShooting extends SequentialCommandGroup {

    public StartShooting(RobotContainer robot) {
        addCommands(
                new SetLaunchGateState(robot, OPEN),
                new RunIntake(robot, SHOOT)
        );
        //Note: turretSubsystem is not used in this command, but it is added as a requirement so the turret doesn't
        // move while shooting
//        addRequirements(robot.getIntake(), robot.getLaunch(), robot.getTurret());
    }
}
