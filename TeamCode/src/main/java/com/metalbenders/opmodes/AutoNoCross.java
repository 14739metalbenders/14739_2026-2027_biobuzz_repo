package com.metalbenders.opmodes;

import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.commands.RaceSafeSequentialCommandGroup;
import com.metalbenders.control.commands.autonomous.nocross.CollectAndShootHiveSideFlowerNoCross;
import com.metalbenders.control.commands.autonomous.nocross.CollectAndShootParkSideFlowerNoCross;
import com.metalbenders.control.commands.autonomous.nocross.CollectAndShootGardenNoCross;
import com.metalbenders.control.commands.autonomous.nocross.ShootNoCross;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import static com.metalbenders.constants.Constants.AutoChallengeType.PARK;

/**
 * Autonomous that stays on its starting field side. Challenges located on the other side are skipped,
 * and the only field crossing is the optional park override.
 */
@Autonomous(name = "AutoNoCross", group = "Auto", preselectTeleOp = "Teleop")
public class AutoNoCross extends Auto {

    @Override
    protected SequentialCommandGroup buildAutoCommands() {
        FieldSide startSide = FieldSide.getRobotStartingFieldSide(allianceColor, startingOnActiveSide);
        SequentialCommandGroup commands = new RaceSafeSequentialCommandGroup();
        // No-cross parks at the park location matching the starting side, regardless of config.
        parkOnActiveSide = startingOnActiveSide;
        for (Constants.AutoChallengeType challenge : autoStrategy) {
            switch (challenge) {
                case PRELOAD:
                    commands.addCommands(new ShootNoCross(robot, allianceColor, startSide, false));
                    break;
                case GARDEN:
                case PARTNER_PRELOAD:
                    if (isOnStartSide(challenge, startSide)) {
                        commands.addCommands(
                                new CollectAndShootGardenNoCross(robot, allianceColor, challenge, startSide));
                    }
                    break;
                case PARK_SIDE_FLOWER:
                    if (isOnStartSide(challenge, startSide)) {
                        commands.addCommands(
                                new CollectAndShootParkSideFlowerNoCross(robot, allianceColor, challenge, startSide));
                    }
                    break;
                case HIVE_SIDE_FLOWER:
                    if (isOnStartSide(challenge, startSide)) {
                        commands.addCommands(
                                new CollectAndShootHiveSideFlowerNoCross(robot, allianceColor, challenge, startSide));
                    }
                    break;
            }
        }
        return autoStrategy.contains(PARK) ? addParkOverride(commands) : commands;
    }

    private boolean isOnStartSide(Constants.AutoChallengeType challenge, FieldSide startSide) {
        return FieldSide.getChallengeFieldSide(allianceColor, challenge) == startSide;
    }
}
