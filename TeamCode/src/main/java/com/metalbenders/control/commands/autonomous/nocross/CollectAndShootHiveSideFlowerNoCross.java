package com.metalbenders.control.commands.autonomous.nocross;

import com.arcrobotics.ftclib.command.ParallelCommandGroup;
import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;
import com.metalbenders.control.commands.autonomous.CollectAndShootHiveSideFlower;
import com.metalbenders.control.commands.autonomous.CollectAndShootParkSideFlower;
import com.metalbenders.control.commands.autonomous.DriveToPosition;
import com.metalbenders.control.commands.flowertool.SetFlowerToolState;
import com.metalbenders.control.commands.intake.RunIntake;
import com.metalbenders.control.commands.intake.StopIntake;
import com.metalbenders.control.commands.turret.ManualTurretUpdate;

import static com.metalbenders.constants.Constants.FlowerToolState.DOWN;
import static com.metalbenders.constants.Constants.FlowerToolState.UP;
import static com.metalbenders.constants.Constants.IntakeState.INTAKE;
import static com.metalbenders.constants.Constants.MILLIS_TO_WAIT_FOR_TURRET_TO_ZERO;
import static com.metalbenders.constants.FieldLocation.PRE_HIVE_SIDE_FLOWER;
import static com.metalbenders.control.commands.autonomous.CollectAndShootHiveSideFlower.getFlowerBackupPose;

/** Collects a flower on the robot's current side without ever crossing the field. */
public class CollectAndShootHiveSideFlowerNoCross extends SequentialCommandGroup {

    public CollectAndShootHiveSideFlowerNoCross(
            RobotContainer robot,
            Constants.AllianceColor allianceColor,
            Constants.AutoChallengeType autoChallengeType,
            FieldSide fieldSide) {
        addCommands(
                new DriveToPosition(robot, PRE_HIVE_SIDE_FLOWER.getPose(allianceColor)),
                new ParallelCommandGroup(
                        new ManualTurretUpdate(robot, -170, false),
                        new SetFlowerToolState(robot, DOWN),
                        new RunIntake(robot, INTAKE)
                ),
                CollectAndShootHiveSideFlower.collectFromFLower(robot, autoChallengeType, allianceColor),
                new StopIntake(robot),
                new ShootNoCross(robot, allianceColor, fieldSide, false),
                new DriveToPosition(
                        robot,
                        getFlowerBackupPose(autoChallengeType, allianceColor)),
                new SetFlowerToolState(robot, UP),
                new ManualTurretUpdate(robot, 0, false)
                        .withTimeout(MILLIS_TO_WAIT_FOR_TURRET_TO_ZERO)
        );
    }
}
