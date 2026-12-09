package com.metalbenders.control.subsystems;

import com.acmerobotics.dashboard.config.Config;
import com.arcrobotics.ftclib.command.SubsystemBase;
import com.metalbenders.constants.VelocityLookupTable;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;
import org.firstinspires.ftc.robotcore.external.Telemetry;

import static com.metalbenders.constants.Constants.CONVERT_METERS_TO_INCHES;
import static com.metalbenders.constants.Constants.LAUNCHER_VELOCITY_PID;
import static com.metalbenders.constants.Constants.LaunchGateState;
import static com.metalbenders.constants.Constants.LaunchGateState.CLOSED;
import static com.metalbenders.constants.Constants.OpModeType;
import static com.metalbenders.constants.VelocityLookupTable.AUTONOMOUS;
import static com.qualcomm.robotcore.hardware.DcMotor.RunMode.RUN_USING_ENCODER;

@Config
public class LaunchSubsystem extends SubsystemBase {

    private final Telemetry telemetry;
    private final DcMotorEx launcher;
    private final Servo launchGateServo;
//    private LaunchVelocity targetLaunchVelocity;
    private double targetLaunchVelocity;
    private LaunchGateState launchGateState;
    private Runnable autoUpdater;

    public static double theVelocity = 0;
    /** Tolerance in the native units returned by VelocityLookupTable.getTargetVelocity(). */
    public static double READY_VELOCITY_TOLERANCE = 50;

    public LaunchSubsystem(HardwareMap hardwareMap, Telemetry telemetry, OpModeType opModeType) {
        this.telemetry = telemetry;
        this.launchGateServo = hardwareMap.get(Servo.class, "launchServo");
        // Force a known startup position/state so first shot command can open the gate.
        this.launchGateState = CLOSED;
        this.launchGateServo.setPosition(CLOSED.getPosition());

        //launcher motor setup
        this.launcher = hardwareMap.get(DcMotorEx.class, "launcher");
        this.launcher.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        this.launcher.setMode(RUN_USING_ENCODER);
        this.launcher.setPIDFCoefficients(RUN_USING_ENCODER, new PIDFCoefficients(
                LAUNCHER_VELOCITY_PID.p, LAUNCHER_VELOCITY_PID.i, LAUNCHER_VELOCITY_PID.d, LAUNCHER_VELOCITY_PID.f));
//        if (opModeType == OpModeType.AUTO) {
//            targetLaunchVelocity = AUTONOMOUS;
//        } else {
            targetLaunchVelocity = VelocityLookupTable.getTargetVelocity(0.0);
//        }
    }

    public void setLaunchGateState(LaunchGateState launchGateState) {
        this.launchGateState = launchGateState;
        launchGateServo.setPosition(launchGateState.getPosition());
    }

    public void updateLauncherVelocity(double distance) {
        if (distance > 0) {
//            this.targetLaunchVelocity = getLaunchVelocityByDistance(distance * CONVERT_METERS_TO_INCHES);
            targetLaunchVelocity = VelocityLookupTable.getTargetVelocity(distance * CONVERT_METERS_TO_INCHES);
        }
    }

    public double getLauncherRPM() {
        // (Velocity from motor * 60 sec) / 1425.1 (PPR For goBilda 117 RPM Motor)
        return (launcher.getVelocity() * 60) / 28;
    }

    public double getTargetVelocity() {
        return theVelocity > 0 ? theVelocity : targetLaunchVelocity;
    }

    public boolean isAtTargetVelocity() {
        return isVelocityWithinTolerance(
                launcher.getVelocity(), getTargetVelocity(), READY_VELOCITY_TOLERANCE);
    }

    static boolean isVelocityWithinTolerance(double actual, double target, double tolerance) {
        return Double.isFinite(actual) && Double.isFinite(target) && Double.isFinite(tolerance)
                && target > 0 && tolerance >= 0 && Math.abs(actual - target) <= tolerance;
    }

    /** Sets work to run every loop from {@link #periodic()}, independent of command requirements. */
    public void setAutoUpdater(Runnable autoUpdater) {
        this.autoUpdater = autoUpdater;
    }

    @Override
    public void periodic() {
        if (autoUpdater != null) {
            autoUpdater.run();
        }
//        launcher.setVelocity(targetLaunchVelocity.getVelocity());

        launcher.setVelocity(getTargetVelocity());

        telemetry.addLine(this.getClass().getSimpleName());
        telemetry.addLine("--------------------------------");
//        telemetry.addData("Target Velocity",
//                targetLaunchVelocity.name() + " (" + targetLaunchVelocity.getVelocity() + " rpm)");
        telemetry.addData("Target Velocity", getTargetVelocity());
        telemetry.addData("Actual Velocity", launcher.getVelocity());
        telemetry.addData("Launcher At Target Velocity", isAtTargetVelocity());
        telemetry.addData("Launch Gate State", launchGateState);
        telemetry.addLine();
    }

    public void teardown() {
        setLaunchGateState(CLOSED);
    }
}
