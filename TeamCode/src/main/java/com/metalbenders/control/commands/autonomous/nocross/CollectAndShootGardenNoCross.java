package com.metalbenders.control.commands.autonomous.nocross;

import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;
import com.metalbenders.control.commands.autonomous.DriveToPosition;
import com.metalbenders.control.commands.intake.RunIntake;
import com.metalbenders.control.commands.intake.StopIntake;
import com.metalbenders.control.commands.turret.ManualTurretUpdate;

import static com.metalbenders.constants.Constants.IntakeState.INTAKE;
import static com.metalbenders.constants.Constants.MILLIS_TO_WAIT_FOR_TURRET_TO_ZERO;
import static com.metalbenders.constants.Constants.MILLIS_TO_WAIT_FOR_GARDEN_INTAKE;
import static com.metalbenders.constants.Constants.MILLIS_TO_WAIT_FOR_GARDEN_TRAVEL;
import static com.metalbenders.constants.FieldLocation.GARDEN_END;
import static com.metalbenders.constants.FieldLocation.GARDEN_START;

/** Collects a garden/partner preload on the robot's current side without ever crossing the field. */
public class CollectAndShootGardenNoCross extends SequentialCommandGroup {

    public CollectAndShootGardenNoCross(
            RobotContainer robot,
            Constants.AllianceColor allianceColor,
            FieldSide fieldSide) {
        addCommands(
                new ManualTurretUpdate(robot, 0, false)
                        .withTimeout(MILLIS_TO_WAIT_FOR_TURRET_TO_ZERO),
                new DriveToPosition(robot, GARDEN_START.getPose(allianceColor))
                        .withTimeout(MILLIS_TO_WAIT_FOR_GARDEN_TRAVEL),
                new RunIntake(robot, INTAKE),
                new DriveToPosition(robot, GARDEN_END.getPose(allianceColor))
                        .withTimeout(MILLIS_TO_WAIT_FOR_GARDEN_INTAKE),
                new StopIntake(robot),
                new ShootNoCross(robot, allianceColor, fieldSide));
    }
}
