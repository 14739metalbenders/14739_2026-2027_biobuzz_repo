package com.metalbenders.control.subsystems;

import com.arcrobotics.ftclib.command.SubsystemBase;
import com.metalbenders.constants.Constants;
import com.metalbenders.hardware.StudicaLidar;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.HardwareMap;
import org.firstinspires.ftc.robotcore.external.Telemetry;

import java.util.Arrays;

public class LidarSubsystem extends SubsystemBase {

    private final StudicaLidar studicaLidar;
    private final Telemetry telemetry;
    private Constants.LidarState state;
    private boolean obstacleDetected = false;
    private final DriveSubsystem driveSubsystem;

    public LidarSubsystem(HardwareMap hardwareMap, DriveSubsystem driveSubsystem, Telemetry telemetry) {
        this.studicaLidar = new StudicaLidar();
        this.driveSubsystem = driveSubsystem;
        this.telemetry = telemetry;
        studicaLidar.init(hardwareMap);
        studicaLidar.start();
        setState();
    }

    private void checkObstacleDetection() {
        double distance = studicaLidar.getDistanceAt(180, true);
        obstacleDetected =  distance < 254 && !isObstacleWall(distance, driveSubsystem.getCurrentPose());
    }

    @Override
    public void periodic() {
        checkObstacleDetection();
        setState();
        telemetry.addLine(this.getClass().getSimpleName());
        telemetry.addLine("--------------------------------");
        telemetry.addData("Lidar State", state);
        telemetry.addData("Obstacle Detected", obstacleDetected);
        telemetry.addLine();
    }

    public void teardown() {
        studicaLidar.stop();
    }

    public void setState() {
        if (!studicaLidar.isConnected()) {
            state = Constants.LidarState.FAILED;
        } else {
            state = Constants.LidarState.CONNECTED;
        }
    }

    public boolean isHealthy() {
        return state == Constants.LidarState.CONNECTED;
    }

    public boolean isObstacleDetected() {
        return obstacleDetected;
    }

    public boolean isObstacleWall(double distanceMm, Pose pose) {
        final double LIDAR_OFFSET = 7.0, FIELD = 144.0, TOL = 5.0;
        double h = pose.heading();
        double d = distanceMm / 25.4;
        double total = LIDAR_OFFSET + d; // center to hit, along the backward ray
        double ox = pose.x() - total * Math.cos(h);
        double oy = pose.y() - total * Math.sin(h);
        return ox < TOL || ox > FIELD - TOL || oy < TOL || oy > FIELD - TOL;
    }
}
