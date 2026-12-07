package com.metalbenders.control.commands.turret;

import com.arcrobotics.ftclib.command.CommandBase;
import com.metalbenders.control.subsystems.DriveSubsystem;
import com.metalbenders.control.subsystems.LaunchSubsystem;
import com.metalbenders.control.subsystems.LimelightSubsystem;
import com.metalbenders.control.subsystems.TurretSubsystem;
import com.metalbenders.control.RobotContainer;

public class AutoUpdateTurret extends CommandBase {

    private final TurretSubsystem turretSubsystem;
    private final LimelightSubsystem limelightSubsystem;
    private final DriveSubsystem driveSubsystem;
    private final LaunchSubsystem launchSubsystem;

    public AutoUpdateTurret(RobotContainer robot) {
        this.turretSubsystem = robot.getTurret();
        this.limelightSubsystem = robot.getLimelight();
        this.driveSubsystem = robot.getDrive();
        this.launchSubsystem = robot.getLaunch();
        addRequirements(turretSubsystem);
    }

    @Override
    public void execute() {
        turretSubsystem.updateTurretPosition(
                driveSubsystem.getCurrentTwist(),
                limelightSubsystem.getAimError(),
                limelightSubsystem.getLastTimestamp(),
                launchSubsystem.getLauncherRPM(),
                limelightSubsystem.getTargetDistance(),
                limelightSubsystem.isHiveDetected());
    }
}
