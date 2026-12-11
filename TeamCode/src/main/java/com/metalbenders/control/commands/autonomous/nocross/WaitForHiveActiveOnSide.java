package com.metalbenders.control.commands.autonomous.nocross;

import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.arcrobotics.ftclib.command.WaitCommand;
import com.arcrobotics.ftclib.command.WaitUntilCommand;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;

import static com.metalbenders.constants.Constants.MILLIS_TO_WAIT_FOR_AFTER_HIVE_SWITCH;

/** Waits indefinitely until the hive is active on the given side; only an external timeout/race can end it. */
public class WaitForHiveActiveOnSide extends SequentialCommandGroup {

    public WaitForHiveActiveOnSide(RobotContainer robot, FieldSide fieldSide) {
        super(
                new WaitUntilCommand(() -> {
//                    Constants.HiveState hiveState = robot.getLimelight().getHiveState();
                    return robot.getLimelight().isHiveDetected();
//                            && hiveState != null
//                            && hiveState.isActive()
//                            && hiveState.getFieldSide() == fieldSide;
                }),
                new WaitCommand(MILLIS_TO_WAIT_FOR_AFTER_HIVE_SWITCH));
    }
}
