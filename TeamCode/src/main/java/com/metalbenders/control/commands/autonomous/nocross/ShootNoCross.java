package com.metalbenders.control.commands.autonomous.nocross;

import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.arcrobotics.ftclib.command.WaitCommand;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldLocation;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;
import com.metalbenders.control.commands.autonomous.AutoShoot;
import com.metalbenders.control.commands.autonomous.DriveToPosition;
import com.metalbenders.control.commands.turret.ManualTurretUpdate;

/** Drives to the launch location on the given side, waits for the hive to be active there, and shoots. */
public class ShootNoCross extends SequentialCommandGroup {

    public ShootNoCross(
            RobotContainer robot,
            Constants.AllianceColor allianceColor,
            FieldSide fieldSide,
            boolean shouldZeroTurretHeading) {
        super(
                new DriveToPosition(robot, FieldLocation.getLaunchLocation(fieldSide).getPose(allianceColor)),
                new WaitForHiveActiveOnSide(robot, fieldSide),
                new ManualTurretUpdate(robot, 0),
                new WaitCommand(500),
                new AutoShoot(robot, shouldZeroTurretHeading));
    }


}
