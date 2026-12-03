package com.metalbenders.control.commands.intake;

import com.arcrobotics.ftclib.command.InstantCommand;
import com.metalbenders.constants.Constants;
import com.metalbenders.control.subsystems.IntakeSubsystem;
import com.metalbenders.control.RobotContainer;

public class StopIntake extends InstantCommand {
    private final IntakeSubsystem intakeSubsystem;

    public StopIntake(RobotContainer robot) {
        this.intakeSubsystem = robot.getIntake();
//        addRequirements(intakeSubsystem);
    }

    @Override
    public void initialize() {
        intakeSubsystem.setIntakeState(Constants.IntakeState.STOP);
    }
}
