package com.metalbenders.control.commands.launcher;

import com.arcrobotics.ftclib.command.InstantCommand;
import com.arcrobotics.ftclib.command.ParallelDeadlineGroup;
import com.arcrobotics.ftclib.command.WaitCommand;
import com.metalbenders.constants.Constants;
import com.metalbenders.control.RobotContainer;

import static com.metalbenders.constants.Constants.LAUNCH_GATE_POSITION_DELAY_MILLI;

public class SetLaunchGateState extends ParallelDeadlineGroup {

    public SetLaunchGateState(RobotContainer robot, Constants.LaunchGateState launchGateState) {
        super (
                new WaitCommand(LAUNCH_GATE_POSITION_DELAY_MILLI),
                new InstantCommand(
                        () -> robot.getLaunch().setLaunchGateState(launchGateState),
                        robot.getLaunch()));
    }
}
