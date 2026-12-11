package com.metalbenders.control.commands.autonomous;

import com.arcrobotics.ftclib.command.ConditionalCommand;
import com.arcrobotics.ftclib.command.InstantCommand;
import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldLocation;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;
import com.pedropathing.math.Pose;

import static com.metalbenders.constants.AutoFieldBoundary.UNDER_HIVE_FIELD_BOUNDARY;

public class AutoPark extends SequentialCommandGroup {

    public AutoPark(
            RobotContainer robot,
            Constants.AllianceColor allianceColor,
            Constants.WaypointSeriesType waypointSeriesType,
            boolean parkOnActiveSide) {
        Pose parkLocation = FieldLocation.getParkLocation(parkOnActiveSide).getPose(allianceColor);
        addCommands (
                new ConditionalCommand(
                        new DriveToPosition(
                                robot,
                                () -> FieldLocation.getWaypointLocation(
                                        FieldSide.getChallengeFieldSide(allianceColor, Constants.AutoChallengeType.PARK), waypointSeriesType).getPose(allianceColor))
                                .passThrough(Constants.getWaypointPassThroughTolerance(waypointSeriesType)),
                        new InstantCommand(),
                        () -> UNDER_HIVE_FIELD_BOUNDARY.isPoseWithinBoundary(robot.getDrive().getCurrentPose())),
                new DriveToTargetFieldSide(
                        robot,
                        () -> FieldSide.getChallengeFieldSide(allianceColor, Constants.AutoChallengeType.PARK),
                        allianceColor,
                        waypointSeriesType),
                new DriveToPosition(robot, getPreParkPose(parkLocation, allianceColor)).passThrough().tangentHeading(),
                new DriveToPosition(robot, parkLocation));
    }

    private Pose getPreParkPose(Pose parkPose, Constants.AllianceColor allianceColor) {
        double xOffset = allianceColor == Constants.AllianceColor.RED ? 18 : -18;
        return parkPose.withX(parkPose.x() + xOffset);
    }
}
