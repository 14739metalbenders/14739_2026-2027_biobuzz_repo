package com.metalbenders.control.commands.launcher;

import com.arcrobotics.ftclib.command.CommandBase;
import com.metalbenders.control.subsystems.LaunchSubsystem;
import com.metalbenders.control.subsystems.LimelightSubsystem;
import com.metalbenders.control.RobotContainer;

public class UpdateLauncher extends CommandBase {

    private final LaunchSubsystem launcherSubsystem;
    private final LimelightSubsystem limelightSubsystem;

    public UpdateLauncher(RobotContainer robot) {
        this.launcherSubsystem = robot.getLaunch();
        this.limelightSubsystem = robot.getLimelight();
        addRequirements(launcherSubsystem);
    }

    @Override
    public void execute() {
        launcherSubsystem.updateLauncherVelocity(
                limelightSubsystem.getTargetDistance());
    }
}
