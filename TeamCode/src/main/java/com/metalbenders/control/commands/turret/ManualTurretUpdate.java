package com.metalbenders.control.commands.turret;

import com.arcrobotics.ftclib.command.CommandBase;
import com.metalbenders.control.RobotContainer;

public class ManualTurretUpdate extends CommandBase {

    private final RobotContainer robot;
    private final double targetAngle;
    public static double AIM_DEADBAND = 2.0;
    private boolean stopOnHive = false;

    public ManualTurretUpdate(RobotContainer robot, double targetAngle) {
        this.robot = robot;
        this.targetAngle = targetAngle;
        addRequirements(robot.getTurret());
    }

    public ManualTurretUpdate(RobotContainer robot, double targetAngle, boolean stopOnHIve) {
        this.robot = robot;
        this.targetAngle = targetAngle;
        this.stopOnHive = stopOnHIve;
        addRequirements(robot.getTurret());
    }

    @Override
    public void initialize() {
        robot.getTurret().setManualControl(true);
        robot.getTurret().setTargetAngle(targetAngle);
    }

    @Override
    public void execute() {
        robot.getTurret().driveToTarget();
    }

    @Override
    public void end(boolean interrupted) {
        robot.getTurret().stopTurret();
        robot.getTurret().setManualControl(false);
    }

    @Override
    public boolean isFinished() {
        return (Math.abs(targetAngle - robot.getTurret().getTurretAngleFromMotor()) < AIM_DEADBAND)
                || (stopOnHive && robot.getLimelight().isHiveDetected());
    }
}
