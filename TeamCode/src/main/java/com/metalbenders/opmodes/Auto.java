package com.metalbenders.opmodes;

import com.arcrobotics.ftclib.command.CommandScheduler;
import com.arcrobotics.ftclib.command.InstantCommand;
import com.arcrobotics.ftclib.command.ParallelCommandGroup;
import com.arcrobotics.ftclib.command.ParallelRaceGroup;
import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.arcrobotics.ftclib.command.WaitCommand;
import com.metalbenders.constants.Constants;
import com.metalbenders.control.commands.RaceSafeSequentialCommandGroup;
import com.metalbenders.control.commands.autonomous.CollectAndShootHiveSideFlower;
import com.metalbenders.control.commands.flowertool.SetFlowerToolState;
import com.metalbenders.control.commands.launcher.SetLaunchGateState;
import com.metalbenders.control.commands.autonomous.AutoPark;
import com.metalbenders.control.commands.autonomous.CollectAndShootParkSideFlower;
import com.metalbenders.control.commands.autonomous.CollectAndShootGarden;
import com.metalbenders.control.commands.autonomous.ShootPreload;
import com.metalbenders.control.commands.intake.StopIntake;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import java.util.List;

import static com.metalbenders.constants.Constants.AUTO_PARK_OVERRIDE_DELAY_MILLIS;
import static com.metalbenders.constants.Constants.AutoChallengeType.PARK;
import static com.metalbenders.constants.Constants.FlowerToolState.UP;
import static com.metalbenders.constants.Constants.LaunchGateState.CLOSED;

@Autonomous(name = "Auto", group = "Auto", preselectTeleOp = "Teleop")
public class Auto extends Base {

    protected List<Constants.AutoChallengeType> autoStrategy;
    protected Constants.WaypointSeriesType waypointSeriesType;
    private SequentialCommandGroup autoCommands;
    protected boolean startingOnActiveSide;
    protected boolean parkOnActiveSide = true;
    private boolean strategyScheduled = false;

    @Override
    public void initialize() {
        super.initialize();
        autoCommands = buildAutoCommands();
    }

    protected SequentialCommandGroup buildAutoCommands() {
        SequentialCommandGroup commands = new RaceSafeSequentialCommandGroup();
        for (Constants.AutoChallengeType autoChallengeType : autoStrategy) {
            switch (autoChallengeType) {
                case PRELOAD:
                    addPreload(commands);
                    break;
                case GARDEN:
                case PARTNER_PRELOAD:
                    addGarden(commands, autoChallengeType);
                    break;
                case PARK_SIDE_FLOWER:
                case HIVE_SIDE_FLOWER:
                    addFlower(commands, autoChallengeType);
                    break;
            }
        }
        return autoStrategy.contains(PARK) ? addParkOverride(commands) : commands;
    }

    @Override
    public void run() {
        if (!strategyScheduled) {
            CommandScheduler.getInstance().schedule(autoCommands);
            strategyScheduled = true;
        }
        super.run();
    }

    private void addPreload(SequentialCommandGroup commands) {
        commands.addCommands(
                new ShootPreload(
                        robot,
                        allianceColor,
                        waypointSeriesType,
                        !startingOnActiveSide));
    }

    private void addGarden(SequentialCommandGroup commands, Constants.AutoChallengeType autoChallengeType) {
        commands.addCommands(
                new CollectAndShootGarden(
                        robot,
                        allianceColor,
                        waypointSeriesType,
                        autoChallengeType));
    }

    private void addFlower(SequentialCommandGroup commands, Constants.AutoChallengeType autoChallengeType) {
        if (autoChallengeType == Constants.AutoChallengeType.PARK_SIDE_FLOWER) {
            commands.addCommands(
                    new CollectAndShootParkSideFlower(
                            robot,
                            allianceColor,
                            waypointSeriesType,
                            autoChallengeType));
        } else {
            commands.addCommands(
                    new CollectAndShootHiveSideFlower(
                            robot,
                            allianceColor,
                            waypointSeriesType,
                            autoChallengeType));
        }
    }

    protected SequentialCommandGroup addParkOverride(SequentialCommandGroup commands) {
        return new SequentialCommandGroup(
                new ParallelRaceGroup(
                        commands,
                        new WaitCommand(AUTO_PARK_OVERRIDE_DELAY_MILLIS)
                ),
                new ParallelCommandGroup(
                        new InstantCommand(() -> robot.getDrive().stop()),
                        new StopIntake(robot),
                        new SetLaunchGateState(robot, CLOSED),
                        new SetFlowerToolState(robot, UP)
                ),
                new AutoPark(robot, allianceColor, waypointSeriesType, parkOnActiveSide));
    }
}
