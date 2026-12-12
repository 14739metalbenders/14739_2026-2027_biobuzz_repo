package com.metalbenders.control.commands.autonomous;

import com.arcrobotics.ftclib.command.ParallelRaceGroup;
import com.arcrobotics.ftclib.command.WaitCommand;
import com.arcrobotics.ftclib.command.WaitUntilCommand;
import com.metalbenders.constants.Constants;
import com.metalbenders.control.RobotContainer;

public class CheckForHiveTransition extends ParallelRaceGroup {

    public CheckForHiveTransition(RobotContainer robot, long timeToWaitForTransitionStateMillis) {
        super(
                new WaitCommand(timeToWaitForTransitionStateMillis),
                new WaitUntilCommand(() -> {
                    Constants.HiveState hiveState = robot.getLimelight().getHiveState();
                    return robot.getLimelight().isHiveDetected() && hiveState != null && hiveState.isTransitioning();
                })
        );
    }
}
