package com.metalbenders.control.commands.autonomous;

import com.arcrobotics.ftclib.command.CommandBase;
import com.metalbenders.constants.Constants;
import com.metalbenders.control.subsystems.DriveSubsystem;
import com.metalbenders.control.RobotContainer;

import com.pedropathing.math.Pose;

import java.util.function.Supplier;

public class DriveToPosition extends CommandBase {

    private final DriveSubsystem driveSubsystem;
    private final Pose pose;
    private final Supplier<Pose> poseSupplier;
    private final Double maxSpeed;
    private Double passThroughTolerance;
    private boolean tangentFirst;
    private Pose targetPose;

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

    /**
     * Finishes as soon as the robot is within the tolerance of the target instead of waiting to settle, so a
     * following drive command starts while the robot is still moving. Use for steering waypoints only.
     */
    public DriveToPosition passThrough() {
        return passThrough(Constants.WAYPOINT_PASS_THROUGH_TOLERANCE_INCHES);
    }

    public DriveToPosition passThrough(double toleranceInches) {
        this.passThroughTolerance = toleranceInches;
        return this;
    }

    /** Faces the direction of travel for most of the leg, then turns to the target pose's heading. */
    public DriveToPosition tangentHeading() {
        this.tangentFirst = true;
        return this;
    }

    @Override
    public void initialize() {
        targetPose = (poseSupplier != null) ? poseSupplier.get() : pose;
        driveSubsystem.driveToPosition(targetPose, maxSpeed, tangentFirst);
    }

    @Override
    public boolean isFinished() {
        if (passThroughTolerance != null && targetPose != null) {
            Pose current = driveSubsystem.getCurrentPose();
            if (Math.hypot(targetPose.x() - current.x(), targetPose.y() - current.y()) <= passThroughTolerance) {
                return true;
            }
        }
        return !driveSubsystem.isBusy();
    }

    @Override
    public void end(boolean interrupted) {
        if (interrupted) {
            driveSubsystem.stop();
        }
    }
}