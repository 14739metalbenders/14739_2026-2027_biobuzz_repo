package com.metalbenders.util;

import com.acmerobotics.dashboard.config.Config;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.Range;

@Config
public class EncoderTurretController {

    private final DcMotorEx turretMotor;
    private final ElapsedTime loopTimer = new ElapsedTime();

    // Hardware & PID Constants (Tuned for goBILDA 117 RPM + 47T:88T)
    private final double TICKS_PER_DEGREE;
    public static double kP = 0.003;
    public static double kI = 0.00000;
    public static double kD = 0.0001;
    public static double kF = 0.0;

    public static double MAX_POWER = 1.0;
    public static int DEADBAND_TICKS = 5; // ~0.67// degrees tolerance

    // Motion profiling parameters
    public static double SMOOTHING_FACTOR = 0.90; // Controls how much smoothing is applied (0.0 to 1.0)

    // Offset & Soft Limits (in raw encoder ticks)
    private final int zeroOffsetTicks;
    private final int minRawTicks;
    private final int maxRawTicks;

    // State variables
    private double targetRawTicks;
    private double lastError = 0;
    private double integralSum = 0;
    private double lastTimestamp = -1;
    private double currentPower = 0;
    // Single hardware read per loop, refreshed in update()
    private int cachedRawTicks;

    /**
     * @param turretMotor     The turret DcMotorEx
     * @param ticksPerDegree  7.4119 for goBILDA 117 RPM + 47T:88T
     * @param zeroOffsetTicks The raw encoder tick reading when the turret is at 0 degrees
     * @param minAngleDeg     Minimum safe angle relative to 0 degrees (e.g., -90.0)
     * @param maxAngleDeg     Maximum safe angle relative to 0 degrees (e.g., 90.0)
     */
    public EncoderTurretController(
            DcMotorEx turretMotor,
            double ticksPerDegree,
            int zeroOffsetTicks,
            double minAngleDeg,
            double maxAngleDeg) {

        this.turretMotor = turretMotor;
        this.TICKS_PER_DEGREE = ticksPerDegree;
        this.zeroOffsetTicks = zeroOffsetTicks;

        // Calculate soft limits in raw encoder ticks relative to zeroOffsetTicks
        this.minRawTicks = (int) Math.round(zeroOffsetTicks + (minAngleDeg * ticksPerDegree));
        this.maxRawTicks = (int) Math.round(zeroOffsetTicks + (maxAngleDeg * ticksPerDegree));

        // Do NOT reset encoders; hold current position initially
        this.turretMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        this.turretMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        this.cachedRawTicks = this.turretMotor.getCurrentPosition();
        this.targetRawTicks = Range.clip(cachedRawTicks, minRawTicks, maxRawTicks);

        loopTimer.reset();
    }

    /**
     * Call ONLY when a fresh, valid Limelight frame arrives.
     */
    public void updateTargetFromLimelight(double txDegrees, double frameTimestampMs) {
        if (frameTimestampMs == lastTimestamp) {
            return;
        }
        lastTimestamp = frameTimestampMs;

        double desiredRawTicks = cachedRawTicks +  (txDegrees * TICKS_PER_DEGREE);

        targetRawTicks = Range.clip(desiredRawTicks, minRawTicks, maxRawTicks);
    }

    /**
     * Set a target angle relative to your 0-degree offset (e.g., 0.0 centers the turret).
     */
    public void setTargetAngle(double angleDegrees) {
        double desiredRawTicks = zeroOffsetTicks + (angleDegrees * TICKS_PER_DEGREE);
        targetRawTicks = Range.clip(desiredRawTicks, minRawTicks, maxRawTicks);
    }

    /**
     * Call EVERY loop cycle to drive smoothly to targetRawTicks.
     */
    public void update() {
        double dt = loopTimer.seconds();
        loopTimer.reset();

        cachedRawTicks = turretMotor.getCurrentPosition();
        double error = targetRawTicks - cachedRawTicks;

        if (Math.abs(error) <= DEADBAND_TICKS) {
            turretMotor.setPower(0);
            integralSum = 0;
            lastError = error;
            currentPower = 0;
            return;
        }

        // PID control
        double pTerm = error * kP;

        integralSum += error * dt;
        double iTerm = integralSum * kI;

        double derivative = (dt > 0) ? (error - lastError) / dt : 0;
        double dTerm = derivative * kD;

        double fTerm = Math.signum(error) * kF;

        // Calculate base PID output
        double pidOutput = pTerm + iTerm + dTerm + fTerm;

        // Apply simple smoothing to make movement less jerky but maintain responsiveness
        double profiledPower = currentPower + (pidOutput - currentPower) * SMOOTHING_FACTOR;

        double outputPower = Range.clip(profiledPower, -MAX_POWER, MAX_POWER);
        turretMotor.setPower(outputPower);

        lastError = error;
        currentPower = outputPower;
    }

    /**
     * Returns the current turret angle relative to zeroOffsetTicks.
     */
    public double getCurrentAngleDegrees() {
        return (cachedRawTicks - zeroOffsetTicks) / TICKS_PER_DEGREE;
    }

    public boolean isAtTarget() {
        return Math.abs(targetRawTicks - cachedRawTicks) <= DEADBAND_TICKS;
    }
}
