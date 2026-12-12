package com.metalbenders.control.commands.autonomous;

import com.arcrobotics.ftclib.command.ConditionalCommand;
import com.arcrobotics.ftclib.command.InstantCommand;
import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldLocation;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;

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
        super (
                new SequentialCommandGroup(
                        new DriveToPosition(
                                robot,
                                () -> FieldLocation.getWaypointLocation(
                                        currentFieldSideSupplier.get(), waypointSeriesType).getPose(allianceColor)),
                        new DriveToPosition(
                                robot,
                                () -> FieldLocation.getWaypointLocation(
                                        targetFieldSideSupplier.get(), waypointSeriesType).getPose(allianceColor))),
                new InstantCommand(),
                () -> FieldSide.getCurrentFieldSide(robot.getDrive().getCurrentPose()) != targetFieldSideSupplier.get());
    }
}
