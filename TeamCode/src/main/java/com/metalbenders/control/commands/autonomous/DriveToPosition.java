package com.metalbenders.control.commands.autonomous;

import com.arcrobotics.ftclib.command.CommandBase;
import com.metalbenders.control.subsystems.DriveSubsystem;
import com.metalbenders.control.RobotContainer;

import com.pedropathing.math.Pose;

import java.util.function.Supplier;

public class DriveToPosition extends CommandBase {

    private final DriveSubsystem driveSubsystem;
    private final Pose pose;
    private final Supplier<Pose> poseSupplier;
    private final Double maxSpeed;

    public DriveToPosition(RobotContainer robot, Pose pose) {
        this(robot, pose, null);
    }

    public DriveToPosition(RobotContainer robot, Pose pose, Double maxSpeed) {
        this.driveSubsystem = robot.getDrive();
        this.pose = pose;
        this.poseSupplier = null;
        this.maxSpeed = maxSpeed;
//        addRequirements(driveSubsystem);
    }

    public DriveToPosition(RobotContainer robot, Supplier<Pose> poseSupplier) {
        this(robot, poseSupplier, null);
    }

    public DriveToPosition(RobotContainer robot, Supplier<Pose> poseSupplier, Double maxSpeed) {
        this.driveSubsystem = robot.getDrive();
        this.pose = null;
        this.poseSupplier = poseSupplier;
        this.maxSpeed = maxSpeed;
//        addRequirements(driveSubsystem);
    }

    @Override
    public void initialize() {
        Pose targetPose = (poseSupplier != null) ? poseSupplier.get() : pose;
        driveSubsystem.driveToPosition(targetPose, maxSpeed);
    }

    @Override
    public boolean isFinished() {
        return !driveSubsystem.isBusy();
    }

    @Override
    public void end(boolean interrupted) {
        if (interrupted) {
            driveSubsystem.stop();
        }
    }
}