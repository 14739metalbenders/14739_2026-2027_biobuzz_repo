package com.metalbenders.control.commands.autonomous;

import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.arcrobotics.ftclib.command.WaitCommand;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldLocation;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;

import static com.metalbenders.constants.Constants.MIN_MILLIS_TO_WAIT_BEFORE_SHOOTING_PRELOAD;

public class ShootPreload extends SequentialCommandGroup {

    public ShootPreload(
            RobotContainer robot,
            Constants.AllianceColor allianceColor,
            Constants.WaypointSeriesType waypointSeriesType,
            boolean startingOnInactiveSide) {
        //drive to launch location on current field side
        new DriveToPosition(
                robot,
                () -> FieldLocation.getLaunchLocation(
                        FieldSide.getCurrentFieldSide(robot.getDrive().getCurrentPose())).getPose(allianceColor));
        //wait for the hive to switch
        if (startingOnInactiveSide) {
            addCommands(new WaitForHiveSwitch(robot, () -> FieldSide.getCurrentFieldSide(robot.getDrive().getCurrentPose())));
        } else {
            addCommands(new WaitCommand(MIN_MILLIS_TO_WAIT_BEFORE_SHOOTING_PRELOAD));
        }
        //drive to the launch location and shoot
        if (!startingOnInactiveSide) {
            addCommands(new AutoShoot(robot, true));
        } else {
            addCommands(
                    new DriveToLaunchAndShoot(
                            robot,
                            allianceColor,
                            waypointSeriesType));
        }
    }
}
