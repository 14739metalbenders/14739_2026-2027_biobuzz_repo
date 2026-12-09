package com.metalbenders.control.commands.autonomous;

import com.arcrobotics.ftclib.command.ConditionalCommand;
import com.arcrobotics.ftclib.command.InstantCommand;
import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldLocation;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;

public class DriveToLaunchAndShoot extends SequentialCommandGroup {

    public DriveToLaunchAndShoot(
            RobotContainer robot,
            Constants.AllianceColor allianceColor,
            Constants.WaypointSeriesType waypointSeriesType) {
        addCommands(
                //drive to launch location on current field side (to ensure visibility of the hive)
                new DriveToPosition(
                        robot,
                        () -> FieldLocation
                                .getLaunchLocation(FieldSide.getCurrentFieldSide(robot.getDrive().getCurrentPose()))
                                .getPose(allianceColor)),

                //check if the hive is transitioning
//                new CheckForHiveTransition(robot, timeToWaitForHiveSwitchMillis),

                //check if hive is visible, if not drive to the opposite field side and then drive to the launch location
                new ConditionalCommand(
                        new InstantCommand(),
                        new SequentialCommandGroup(
                                new DriveToTargetFieldSide(
                                        robot,
                                        () -> FieldSide.getCurrentFieldSide(robot.getDrive().getCurrentPose()).getOppositeSide(),
                                        allianceColor,
                                        waypointSeriesType),
                                new DriveToPosition(
                                        robot,
                                        () -> FieldLocation
                                                .getLaunchLocation(FieldSide.getCurrentFieldSide(robot.getDrive().getCurrentPose()))
                                                .getPose(allianceColor))),
                        () -> {
                            if (!robot.getLimelight().isHiveDetected()) {
                                return false;
                            }
                            Constants.HiveState hiveState = robot.getLimelight().getHiveState();
                            //should return true regardless of whether it is transitioning to or already active on the current field side
                            return hiveState.getFieldSide() == FieldSide.getCurrentFieldSide(robot.getDrive().getCurrentPose());
                        }),

                //wait for the hive to switch to the active field side if it is not already on that side
//                new ConditionalCommand(
//                        new InstantCommand(),
//                        new WaitForHiveSwitch(robot, () -> robot.getLimelight().getHiveState().getFieldSide()),
//                        () -> robot.getLimelight().getHiveState().isActive()
//                ),

                //shoot
                new AutoShoot(robot, true));
    }
}