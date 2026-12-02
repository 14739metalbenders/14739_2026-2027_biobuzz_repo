package com.metalbenders.control.commands.drive;

import com.arcrobotics.ftclib.command.CommandBase;
import com.metalbenders.control.subsystems.DriveSubsystem;
import com.metalbenders.control.RobotContainer;

import java.util.function.DoubleSupplier;

public class Drive extends CommandBase {

    private final DriveSubsystem driveSubsystem;
    private final DoubleSupplier forwardSupplier;
    private final DoubleSupplier strafeSupplier;
    private final DoubleSupplier headingSupplier;

    public Drive(RobotContainer robot,
                 DoubleSupplier forwardSupplier,
                 DoubleSupplier strafeSupplier,
                 DoubleSupplier headingSupplier) {
        this.driveSubsystem = robot.getDrive();
        this.forwardSupplier = forwardSupplier;
        this.strafeSupplier = strafeSupplier;
        this.headingSupplier = headingSupplier;
        addRequirements(driveSubsystem);
    }

    @Override
    public void execute() {
        driveSubsystem.drive(
                forwardSupplier.getAsDouble(),
                strafeSupplier.getAsDouble(),
                headingSupplier.getAsDouble()
        );
    }
}