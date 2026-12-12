package com.metalbenders.control.commands.autonomous.nocross;

import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldLocation;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;
import com.metalbenders.control.commands.autonomous.AutoShoot;
import com.metalbenders.control.commands.autonomous.DriveToPosition;

/** Drives to the launch location on the given side, waits for the hive to be active there, and shoots. */
public class ShootNoCross extends SequentialCommandGroup {

    private boolean driveToLaunch = true;

    public ShootNoCross(
            RobotContainer robot,
            Constants.AllianceColor allianceColor,
            FieldSide fieldSide,
            boolean driveToLaunch) {
        this.driveToLaunch = driveToLaunch;
        populateCommands(robot, allianceColor, fieldSide);
    }

    public ShootNoCross(
            RobotContainer robot,
            Constants.AllianceColor allianceColor,
            FieldSide fieldSide) {
        populateCommands(robot, allianceColor, fieldSide);
    }

    private void populateCommands(
            RobotContainer robot,
            Constants.AllianceColor allianceColor,
            FieldSide fieldSide) {
        if(driveToLaunch) {
            addCommands(new DriveToPosition(robot, FieldLocation.getLaunchLocation(fieldSide).getPose(allianceColor)));
        }
        addCommands(
                new WaitForHiveActiveOnSide(robot, fieldSide),
                new AutoShoot(robot)
        );
    }
}
