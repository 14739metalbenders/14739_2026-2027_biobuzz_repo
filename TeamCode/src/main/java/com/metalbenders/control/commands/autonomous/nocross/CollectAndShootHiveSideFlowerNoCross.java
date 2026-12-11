package com.metalbenders.control.commands.autonomous.nocross;

import com.arcrobotics.ftclib.command.ParallelCommandGroup;
import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;
import com.metalbenders.control.commands.autonomous.CollectAndShootParkSideFlower;
import com.metalbenders.control.commands.flowertool.SetFlowerToolState;
import com.metalbenders.control.commands.intake.RunIntake;
import com.metalbenders.control.commands.intake.StopIntake;
import com.metalbenders.control.commands.turret.ManualTurretUpdate;

import static com.metalbenders.constants.Constants.FlowerToolState.DOWN;
import static com.metalbenders.constants.Constants.FlowerToolState.UP;
import static com.metalbenders.constants.Constants.IntakeState.INTAKE;

/** Collects a flower on the robot's current side without ever crossing the field. */
public class CollectAndShootHiveSideFlowerNoCross extends SequentialCommandGroup {

    public CollectAndShootHiveSideFlowerNoCross(
            RobotContainer robot,
            Constants.AllianceColor allianceColor,
            Constants.AutoChallengeType autoChallengeType,
            FieldSide fieldSide) {
        super(
                new ParallelCommandGroup(
                    new ManualTurretUpdate(robot, -170, false),
                    new SetFlowerToolState(robot, DOWN),
                    new RunIntake(robot, INTAKE)
                ),
                CollectAndShootParkSideFlower.collectFromFLower(robot, autoChallengeType, allianceColor),
                new StopIntake(robot),
                    new ParallelCommandGroup(
                            new ShootNoCross(robot, allianceColor, fieldSide),
                            new SetFlowerToolState(robot, UP)));
    }
}
