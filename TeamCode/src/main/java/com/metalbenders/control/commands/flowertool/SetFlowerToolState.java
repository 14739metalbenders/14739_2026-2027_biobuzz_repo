package com.metalbenders.control.commands.flowertool;

import com.arcrobotics.ftclib.command.InstantCommand;
import com.arcrobotics.ftclib.command.ParallelDeadlineGroup;
import com.arcrobotics.ftclib.command.WaitCommand;
import com.metalbenders.constants.Constants;
import com.metalbenders.control.subsystems.FlowerToolSubsystem;
import com.metalbenders.control.RobotContainer;

import static com.metalbenders.constants.Constants.FLOWER_TOOL_POSITION_DELAY_MILLIS;

public class SetFlowerToolState extends ParallelDeadlineGroup {

    private final FlowerToolSubsystem flowerToolSubsystem;

    public SetFlowerToolState(RobotContainer robot, Constants.FlowerToolState flowerToolState) {
        super (
                new WaitCommand(FLOWER_TOOL_POSITION_DELAY_MILLIS),
                new InstantCommand(
                        () -> robot.getFlowerTool().setFlowerToolState(flowerToolState),
                        robot.getFlowerTool()));
        this.flowerToolSubsystem = robot.getFlowerTool();
    }

    @Override
    public void end(boolean interrupted) {
        super.end(interrupted);
        if (interrupted) {
            //Sub-commands were canceled mid-sequence, so put the hardware in a safe state directly
            flowerToolSubsystem.setFlowerToolState(Constants.FlowerToolState.UP);
        }
    }
}
