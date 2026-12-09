package com.metalbenders.control.commands.turret;

import com.arcrobotics.ftclib.command.CommandBase;
import com.metalbenders.control.RobotContainer;

import static com.metalbenders.util.TurretController.AIM_DEADBAND;

public class ManualTurretUpdate extends CommandBase {

    private final RobotContainer robot;
    private final double targetAngle;

    public ManualTurretUpdate(RobotContainer robot, double targetAngle) {
        this.robot = robot;
        this.targetAngle = targetAngle;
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
        return Math.abs(targetAngle - robot.getTurret().getTurretAngleFromMotor()) < AIM_DEADBAND
                || robot.getLimelight().isHiveDetected();
    }
}
