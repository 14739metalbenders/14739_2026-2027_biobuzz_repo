package com.metalbenders.control.commands.autonomous;

import com.arcrobotics.ftclib.command.ConditionalCommand;
import com.arcrobotics.ftclib.command.InstantCommand;
import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldLocation;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;
import com.pedropathing.math.Pose;

import java.util.function.Supplier;

public class DriveToTargetFieldSide extends ConditionalCommand {

    public DriveToTargetFieldSide(
            RobotContainer robot,
            FieldSide targetFieldSide,
            Constants.AllianceColor allianceColor,
            Constants.WaypointSeriesType waypointSeriesType) {
        this(robot,
                () -> FieldSide.getCurrentFieldSide(robot.getDrive().getCurrentPose()),
                () -> targetFieldSide,
                allianceColor,
                waypointSeriesType);
    }


    public DriveToTargetFieldSide(
            RobotContainer robot,
            Supplier<FieldSide> targetFieldSideSupplier,
            Constants.AllianceColor allianceColor,
            Constants.WaypointSeriesType waypointSeriesType) {
        this(robot,
                () -> FieldSide.getCurrentFieldSide(robot.getDrive().getCurrentPose()),
                targetFieldSideSupplier,
                allianceColor,
                waypointSeriesType);
    }

    public DriveToTargetFieldSide(
            RobotContainer robot,
            Supplier<FieldSide> currentFieldSideSupplier,
            Supplier<FieldSide> targetFieldSideSupplier,
            Constants.AllianceColor allianceColor,
            Constants.WaypointSeriesType waypointSeriesType) {
        this(robot, currentFieldSideSupplier, targetFieldSideSupplier, allianceColor, waypointSeriesType, new Pose[1]);
    }

    // The crossing leg keeps the first waypoint's heading so the robot never rotates beside or under the hive frame.
    private DriveToTargetFieldSide(
            RobotContainer robot,
            Supplier<FieldSide> currentFieldSideSupplier,
            Supplier<FieldSide> targetFieldSideSupplier,
            Constants.AllianceColor allianceColor,
            Constants.WaypointSeriesType waypointSeriesType,
            Pose[] firstWaypoint) {
        super (
                new SequentialCommandGroup(
                        new DriveToPosition(
                                robot,
                                () -> {
                                    firstWaypoint[0] = FieldLocation.getWaypointLocation(
                                            currentFieldSideSupplier.get(), waypointSeriesType).getPose(allianceColor);
                                    return firstWaypoint[0];
                                })
                                .passThrough(Constants.getWaypointPassThroughTolerance(waypointSeriesType)),
                        new DriveToPosition(
                                robot,
                                () -> FieldLocation.getWaypointLocation(
                                        targetFieldSideSupplier.get(), waypointSeriesType).getPose(allianceColor)
                                        .withHeading(firstWaypoint[0].heading()))
                                .passThrough(Constants.getWaypointPassThroughTolerance(waypointSeriesType))),
                new InstantCommand(),
                () -> FieldSide.getCurrentFieldSide(robot.getDrive().getCurrentPose()) != targetFieldSideSupplier.get());
    }
}
