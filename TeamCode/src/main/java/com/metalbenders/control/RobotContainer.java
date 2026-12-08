package com.metalbenders.control;

import com.metalbenders.constants.Constants;
import com.metalbenders.constants.Constants.AllianceColor;
import com.metalbenders.constants.Constants.OpModeType;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.commands.launcher.UpdateLauncher;
import com.metalbenders.control.commands.turret.AutoUpdateTurret;
import com.metalbenders.control.subsystems.DriveSubsystem;
import com.metalbenders.control.subsystems.FlowerToolSubsystem;
import com.metalbenders.control.subsystems.HuskyLensSubsystem;
import com.metalbenders.control.subsystems.IntakeSubsystem;
import com.metalbenders.control.subsystems.LaunchSubsystem;
import com.metalbenders.control.subsystems.LidarSubsystem;
import com.metalbenders.control.subsystems.LightingSubsystem;
import com.metalbenders.control.subsystems.LimelightSubsystem;
import com.metalbenders.control.subsystems.TurretSubsystem;
import com.metalbenders.util.TurretController;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.Telemetry;

/**
 * Container that owns every robot subsystem and manages their lifecycle
 * (initialization, health checks, teardown). Pass this to commands instead of
 * passing each individual subsystem.
 */
public class RobotContainer {
    /** Maximum limelight tag distance (inches) at which a shot is considered in range. */
    public static final double MAX_SHOOT_DISTANCE_INCHES = 85;

    private final HardwareMap hardwareMap;
    private final Telemetry telemetry;
    private final OpModeType opModeType;
    private final AllianceColor allianceColor;
    private final Pose startingPose;
    private final FieldSide startingActiveHiveCellFieldSide;

    private IntakeSubsystem intake;
    private LimelightSubsystem limelight;
    private TurretSubsystem turret;
    private DriveSubsystem drive;
    private LaunchSubsystem launch;
    private FlowerToolSubsystem flowerTool;
    private LightingSubsystem lighting;
    private LidarSubsystem lidar;
    private HuskyLensSubsystem huskyLens;

    private boolean initialized = false;

    public RobotContainer(HardwareMap hardwareMap, Telemetry telemetry, OpModeType opModeType,
                      AllianceColor allianceColor, Pose startingPose,
                      FieldSide startingActiveHiveCellFieldSide) {
        this.hardwareMap = hardwareMap;
        this.telemetry = telemetry;
        this.opModeType = opModeType;
        this.allianceColor = allianceColor;
        this.startingPose = startingPose;
        this.startingActiveHiveCellFieldSide = startingActiveHiveCellFieldSide;
    }

    /** Creates all subsystems. Safe to call only once until {@link #teardown()} is called. */
    public void initialize() {
        if (initialized) {
            return;
        }
        intake = new IntakeSubsystem(hardwareMap, telemetry);
        limelight = new LimelightSubsystem(
                hardwareMap, telemetry, allianceColor, startingActiveHiveCellFieldSide);
        turret = new TurretSubsystem(hardwareMap, telemetry);
        drive = new DriveSubsystem(hardwareMap, telemetry, startingPose,
                opModeType, limelight, turret);
        launch = new LaunchSubsystem(hardwareMap, telemetry, opModeType);
        flowerTool = new FlowerToolSubsystem(hardwareMap, telemetry);
        lighting = new LightingSubsystem(hardwareMap, telemetry, allianceColor);
        if (opModeType == OpModeType.AUTO) {
            lidar = new LidarSubsystem(hardwareMap, telemetry);
            huskyLens = new HuskyLensSubsystem(hardwareMap, telemetry, allianceColor);
        }
        turret.setDefaultCommand(new AutoUpdateTurret(this));
        launch.setDefaultCommand(new UpdateLauncher(this));

        initialized = true;
        checkHealth();
    }

    /**
     * Checks the health of the subsystems relevant to the current op mode and updates
     * the indicator lighting accordingly.
     *
     * @return true if all monitored subsystems are healthy
     */
    public void checkHealth() {
        boolean ok = limelight.isHealthy();
        if (ok && opModeType == OpModeType.AUTO) {
            if (lidar != null && !lidar.isHealthy()) {
                ok = false;
            } else if (huskyLens != null && !huskyLens.isHealthy()) {
                ok = false;
            }
        }
        lighting.setCurrentAnimation(ok
                ? Constants.IndicatorAnimationEnum.SOLID
                : Constants.IndicatorAnimationEnum.BLINK);
        boolean withinShootRange = isWithinShootRange(
                limelight.getTargetDistance() * Constants.CONVERT_METERS_TO_INCHES);
        boolean readyToShoot = isShotReady(
                limelight.isHiveDetected(),
                launch.isAtTargetVelocity(),
                limelight.getAimError(),
                intake.allStagesTriggered(),
                withinShootRange);
        lighting.updateShotReadiness(readyToShoot, intake.allStagesTriggered(), withinShootRange);
        telemetry.addData("Within Shoot Range", withinShootRange);
        telemetry.addData("Ready To Shoot", readyToShoot);
    }

    /** @return true if the tag distance (inches) is valid and under {@link #MAX_SHOOT_DISTANCE_INCHES}. */
    public static boolean isWithinShootRange(double tagDistanceInches) {
        return tagDistanceInches > 0 && tagDistanceInches < MAX_SHOOT_DISTANCE_INCHES;
    }

    public static boolean isShotReady(
            boolean hiveDetected, boolean launcherAtTarget, double aimError, boolean allIntakeStagesTriggered,
            boolean withinShootRange) {
        return withinShootRange
                && hiveDetected
                && launcherAtTarget
                && TurretController.isWithinAimDeadband(aimError);
//                && allIntakeStagesTriggered;
    }

    /** Tears down all subsystems that were created. */
    public void teardown() {
        if (!initialized) {
            return;
        }
        if (lidar != null) {
            lidar.teardown();
        }
        if (huskyLens != null) {
            huskyLens.teardown();
        }
        intake.teardown();
        limelight.teardown();
        turret.teardown();
        launch.teardown();
        drive.teardown();
        flowerTool.teardown();
        lighting.updateShotReadiness(false);
        initialized = false;
    }

    public IntakeSubsystem getIntake() {
        return intake;
    }

    public LimelightSubsystem getLimelight() {
        return limelight;
    }

    public TurretSubsystem getTurret() {
        return turret;
    }

    public DriveSubsystem getDrive() {
        return drive;
    }

    public LaunchSubsystem getLaunch() {
        return launch;
    }

    public FlowerToolSubsystem getFlowerTool() {
        return flowerTool;
    }

    public LightingSubsystem getLighting() {
        return lighting;
    }

    /** Only available in autonomous; null otherwise. */
    public LidarSubsystem getLidar() {
        return lidar;
    }

    /** Only available when enabled; null otherwise. */
    public HuskyLensSubsystem getHuskyLens() {
        return huskyLens;
    }
}
