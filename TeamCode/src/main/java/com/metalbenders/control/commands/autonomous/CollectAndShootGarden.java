package com.metalbenders.control.commands.autonomous;

import com.arcrobotics.ftclib.command.ParallelCommandGroup;
import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.commands.intake.RunIntake;
import com.metalbenders.control.commands.intake.StopIntake;
import com.metalbenders.control.RobotContainer;
import com.metalbenders.control.commands.turret.ManualTurretUpdate;
import static com.metalbenders.constants.Constants.MILLIS_TO_WAIT_FOR_TURRET_TO_ZERO;
import com.pedropathing.math.Pose;

import static com.metalbenders.constants.Constants.IntakeState.INTAKE;
import static com.metalbenders.constants.Constants.MILLIS_TO_WAIT_FOR_GARDEN_INTAKE;
import static com.metalbenders.constants.Constants.MILLIS_TO_WAIT_FOR_GARDEN_TRAVEL;
import static com.metalbenders.constants.FieldLocation.GARDEN_END;
import static com.metalbenders.constants.FieldLocation.GARDEN_START;
import static com.metalbenders.constants.FieldLocation.PARTNER_PRELOAD_END;
import static com.metalbenders.constants.FieldLocation.PARTNER_PRELOAD_START;
import static com.metalbenders.constants.FieldLocation.PRE_PARTNER_PRELOAD_START;

public class CollectAndShootGarden extends SequentialCommandGroup {

    public CollectAndShootGarden(
            RobotContainer robot,
            Constants.AllianceColor allianceColor,
            Constants.WaypointSeriesType waypointSeriesType,
            Constants.AutoChallengeType autoChallengeType) {
        SequentialCommandGroup approach = new SequentialCommandGroup(
                new DriveToTargetFieldSide(
                        robot,
                        () -> FieldSide.getChallengeFieldSide(allianceColor, autoChallengeType),
                        allianceColor,
                        waypointSeriesType));
        if (autoChallengeType == Constants.AutoChallengeType.PARTNER_PRELOAD) {
            // Approach from inside the field so the robot does not sweep the flower on the wall
            approach.addCommands(new DriveToPosition(robot, PRE_PARTNER_PRELOAD_START.getPose(allianceColor))
                    .passThrough().withTimeout(MILLIS_TO_WAIT_FOR_GARDEN_TRAVEL));
        }
        approach.addCommands(
                new DriveToPosition(robot, getIntakeStartPose(autoChallengeType, allianceColor))
                        .withTimeout(MILLIS_TO_WAIT_FOR_GARDEN_TRAVEL));
        // The turret turns to 0 while the robot drives to the garden
        addCommands(
                new ParallelCommandGroup(
                        new ManualTurretUpdate(robot, 0, false)
                                .withTimeout(MILLIS_TO_WAIT_FOR_TURRET_TO_ZERO),
                        approach),
                new RunIntake(robot, INTAKE),
                new DriveToPosition(robot, getIntakeEndPose(autoChallengeType, allianceColor))
                        .withTimeout(MILLIS_TO_WAIT_FOR_GARDEN_INTAKE),
                new StopIntake(robot));
        if (autoChallengeType == Constants.AutoChallengeType.PARTNER_PRELOAD) {
            // Back out from the wall before leaving
            addCommands(new DriveToPosition(robot, PRE_PARTNER_PRELOAD_START.getPose(allianceColor))
                    .passThrough().withTimeout(MILLIS_TO_WAIT_FOR_GARDEN_TRAVEL));
        }
        addCommands(
                new DriveToLaunchAndShoot(
                        robot,
                        allianceColor,
                        waypointSeriesType));
    }

    private Pose getIntakeStartPose(
            Constants.AutoChallengeType autoChallengeType, Constants.AllianceColor allianceColor) {
        if (autoChallengeType == Constants.AutoChallengeType.PARTNER_PRELOAD) {
            return PARTNER_PRELOAD_START.getPose(allianceColor);
        }
        return GARDEN_START.getPose(allianceColor);
    }

    private Pose getIntakeEndPose(
            Constants.AutoChallengeType autoChallengeType, Constants.AllianceColor allianceColor) {
        if (autoChallengeType == Constants.AutoChallengeType.PARTNER_PRELOAD) {
            return PARTNER_PRELOAD_END.getPose(allianceColor);
        }
        return GARDEN_END.getPose(allianceColor);
    }
}
