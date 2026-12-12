package com.metalbenders.control.commands.autonomous;

import com.arcrobotics.ftclib.command.ConditionalCommand;
import com.arcrobotics.ftclib.command.InstantCommand;
import com.arcrobotics.ftclib.command.ParallelCommandGroup;
import com.arcrobotics.ftclib.command.ParallelRaceGroup;
import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.arcrobotics.ftclib.command.WaitCommand;
import com.arcrobotics.ftclib.command.WaitUntilCommand;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;
import com.metalbenders.control.commands.RaceSafeSequentialCommandGroup;
import com.metalbenders.control.commands.flowertool.SetFlowerToolState;
import com.metalbenders.control.commands.intake.RunIntake;
import com.metalbenders.control.commands.intake.StopIntake;
import com.metalbenders.control.commands.turret.ManualTurretUpdate;
import static com.metalbenders.constants.Constants.MILLIS_TO_WAIT_FOR_TURRET_TO_ZERO;
import com.pedropathing.math.Pose;

import static com.metalbenders.constants.Constants.AllianceColor;
import static com.metalbenders.constants.Constants.AllianceColor.isRed;
import static com.metalbenders.constants.Constants.AutoChallengeType;
import static com.metalbenders.constants.Constants.FLOWER_COLLECTION_MAX_SPEED;
import static com.metalbenders.constants.Constants.FLOWER_COLLECT_OSCILLATION_HEADING_VARIATION;
import static com.metalbenders.constants.Constants.FLOWER_DISTANCE_TO_BACKUP_WHEN_COLLECTING;
import static com.metalbenders.constants.Constants.FlowerToolState.DOWN;
import static com.metalbenders.constants.Constants.FlowerToolState.UP;
import static com.metalbenders.constants.Constants.IntakeState.INTAKE;
import static com.metalbenders.constants.Constants.MILLIS_TO_WAIT_FOR_FLOWER_INTAKE;
import static com.metalbenders.constants.Constants.MILLIS_TO_WAIT_FOR_FLOWER_TRAVEL;
import static com.metalbenders.constants.Constants.MILLIS_TO_WAIT_FOR_OSCILLATION_ON_FLOWER;
import static com.metalbenders.constants.FieldLocation.HIVE_SIDE_FLOWER;
import static com.metalbenders.constants.FieldLocation.PARK_SIDE_FLOWER;
import static com.metalbenders.constants.FieldLocation.PRE_HIVE_SIDE_FLOWER;
import static com.metalbenders.constants.FieldLocation.getWaypointLocation;

public class CollectAndShootHiveSideFlower extends SequentialCommandGroup {

    public CollectAndShootHiveSideFlower(
            RobotContainer robot,
            AllianceColor allianceColor,
            Constants.WaypointSeriesType waypointSeriesType,
            AutoChallengeType autoChallengeType) {
        addCommands(
                // The turret turns to 0 while the robot drives to the flower
                new ParallelCommandGroup(
                        new ManualTurretUpdate(robot, 0, false)
                                .withTimeout(MILLIS_TO_WAIT_FOR_TURRET_TO_ZERO),
                        new SequentialCommandGroup(
                                new DriveToTargetFieldSide(
                                        robot,
                                        getFlowerFieldSide(autoChallengeType, allianceColor),
                                        allianceColor,
                                        waypointSeriesType),
                                new ConditionalCommand(
                                        new DriveToPosition(robot, PRE_HIVE_SIDE_FLOWER.getPose(allianceColor)),
                                        new InstantCommand(),
                                        () -> autoChallengeType == AutoChallengeType.HIVE_SIDE_FLOWER))),
                new ParallelCommandGroup(
                    new ManualTurretUpdate(robot, -170, false),
                    new SetFlowerToolState(robot, DOWN),
                    new RunIntake(robot, INTAKE)),
                collectFromFLower(robot, autoChallengeType, allianceColor),
                new StopIntake(robot),
                new ConditionalCommand(
                        new SequentialCommandGroup(
                                new AutoShoot(robot),
                                new DriveToPosition(
                                        robot,
                                        getFlowerBackupPose(autoChallengeType, allianceColor)),
                                new DriveToPosition(
                                        robot,
                                        getWaypointLocation(
                                                getFlowerFieldSide(autoChallengeType, allianceColor), waypointSeriesType)
                                                .getPose(allianceColor))
                                        .passThrough(Constants.getWaypointPassThroughTolerance(waypointSeriesType))
                        ),
                        new SequentialCommandGroup(
                                new DriveToPosition(
                                        robot,
                                        getFlowerBackupPose(autoChallengeType, allianceColor)),
                                new DriveToTargetFieldSide(
                                        robot,
                                        FieldSide.getCurrentFieldSide(robot.getDrive().getCurrentPose()).getOppositeSide(),
                                        allianceColor,
                                        waypointSeriesType),
                                new DriveToLaunchAndShoot(robot, allianceColor, waypointSeriesType)
                        ),
                        () -> robot.getLimelight().isHiveDetected()),
                new SetFlowerToolState(robot, UP));
    }

    public static SequentialCommandGroup collectFromFLower(
            RobotContainer robot,
            AutoChallengeType autoChallengeType,
            AllianceColor allianceColor) {
        Pose flowerPose = getFlowerPose(autoChallengeType, allianceColor);
        return new SequentialCommandGroup(
                new DriveToPosition(robot, flowerPose, FLOWER_COLLECTION_MAX_SPEED)
                        .withTimeout(MILLIS_TO_WAIT_FOR_FLOWER_TRAVEL),
                new WaitCommand(MILLIS_TO_WAIT_FOR_FLOWER_INTAKE),
                oscillateOnFlower(flowerPose, robot),
                new WaitCommand(MILLIS_TO_WAIT_FOR_FLOWER_INTAKE));
    }

    private static Pose getFlowerPose(AutoChallengeType autoChallengeType, AllianceColor allianceColor) {
        if (autoChallengeType == AutoChallengeType.PARK_SIDE_FLOWER) {
            return PARK_SIDE_FLOWER.getPose(allianceColor);
        } else {
            return HIVE_SIDE_FLOWER.getPose(allianceColor);
        }
    }

    private static FieldSide getFlowerFieldSide(AutoChallengeType autoChallengeType, AllianceColor allianceColor) {
        return FieldSide.getChallengeFieldSide(allianceColor, autoChallengeType);
    }

    private static ParallelRaceGroup oscillateOnFlower(Pose flowerPose, RobotContainer robot) {
        ParallelRaceGroup oscillationGroup = new ParallelRaceGroup();
        if (robot.getHuskyLens() != null) {
            oscillationGroup.addCommands(
                    new WaitUntilCommand(
                            () -> robot.getHuskyLens().getBlocksOfType(Constants.ArtifactType.POLLEN).length == 0));
        }
        oscillationGroup.addCommands(
                new RaceSafeSequentialCommandGroup(
                        new DriveToPosition(
                                robot,
                                flowerPose.withHeading(flowerPose.heading() + FLOWER_COLLECT_OSCILLATION_HEADING_VARIATION))
                                .withTimeout(MILLIS_TO_WAIT_FOR_OSCILLATION_ON_FLOWER),
                        new DriveToPosition(
                                robot,
                                flowerPose.withHeading(flowerPose.heading() - FLOWER_COLLECT_OSCILLATION_HEADING_VARIATION))
                                .withTimeout(MILLIS_TO_WAIT_FOR_OSCILLATION_ON_FLOWER),
                        new DriveToPosition(
                                robot,
                                flowerPose.withHeading(flowerPose.heading() + FLOWER_COLLECT_OSCILLATION_HEADING_VARIATION))
                                .withTimeout(MILLIS_TO_WAIT_FOR_OSCILLATION_ON_FLOWER),
                        new DriveToPosition(
                                robot,
                                flowerPose.withHeading(flowerPose.heading() - FLOWER_COLLECT_OSCILLATION_HEADING_VARIATION))
                                .withTimeout(MILLIS_TO_WAIT_FOR_OSCILLATION_ON_FLOWER)));
        return oscillationGroup;
    }
    public static Pose getFlowerBackupPose(
            AutoChallengeType autoChallengeType, AllianceColor allianceColor) {
        Pose flowerPose = getFlowerPose(autoChallengeType, allianceColor);
        if (autoChallengeType == AutoChallengeType.PARK_SIDE_FLOWER) {
            if (isRed(allianceColor)) {
                return flowerPose.withX(flowerPose.x() + FLOWER_DISTANCE_TO_BACKUP_WHEN_COLLECTING);
            }
            return flowerPose.withX(flowerPose.x() - FLOWER_DISTANCE_TO_BACKUP_WHEN_COLLECTING);
        } else {
            if (isRed(allianceColor)) {
                return flowerPose.withY(flowerPose.y() - FLOWER_DISTANCE_TO_BACKUP_WHEN_COLLECTING);
            }
            return flowerPose.withY(flowerPose.y() + FLOWER_DISTANCE_TO_BACKUP_WHEN_COLLECTING);
        }
    }
}
