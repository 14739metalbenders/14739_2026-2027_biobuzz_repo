package com.metalbenders.opmodes;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.arcrobotics.ftclib.command.CommandOpMode;
import com.arcrobotics.ftclib.gamepad.GamepadEx;
import com.metalbenders.constants.Constants;
import com.metalbenders.constants.Constants.AllianceColor;
import com.metalbenders.constants.FieldLocation;
import com.metalbenders.constants.FieldSide;
import com.metalbenders.control.RobotContainer;
import com.metalbenders.util.AutonomousStorage;
import com.metalbenders.util.ConfigFileUtil;
import com.pedropathing.math.Pose;
import com.qualcomm.hardware.lynx.LynxModule;

import java.util.List;

import static com.metalbenders.constants.Constants.OpModeType.AUTO;

public abstract class Base extends CommandOpMode {

    protected GamepadEx driverGamepad;
    protected RobotContainer robot;
    protected AllianceColor allianceColor;
    protected double autoSpeedMultiplier = Constants.DEFAULT_AUTO_SPEED_MULTIPLIER;
    private List<LynxModule> allHubs;

    @Override
    public void initialize() {
        allHubs = hardwareMap.getAll(LynxModule.class);
        for (LynxModule hub : allHubs) {
            hub.setBulkCachingMode(LynxModule.BulkCachingMode.MANUAL);
        }

        // Initialize the gamepad and telemetry
        driverGamepad = new GamepadEx(gamepad1);
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        // Initialize configurations
        initializeConfigurations();

        // Initialize subsystems
        robot = new RobotContainer(hardwareMap, telemetry, getOpModeType(), allianceColor,
                getStartingPose(), getStartingActiveHiveCellFieldSide(), autoSpeedMultiplier);
        robot.initialize();
    }

    @Override
    public void waitForStart() {
        super.waitForStart();
        if (getOpModeType() == Constants.OpModeType.TELEOP && !isStopRequested()) {
            // Runs once, after start is pressed; auto data was loaded in initialize() and is now stale.
            AutonomousStorage.clear();
        }
    }

    @Override
    public void run() {
        for (LynxModule hub : allHubs) {
            hub.clearBulkCache();
        }
        long startTime = System.currentTimeMillis();
        super.run();
        robot.checkHealth();
        updateTelemetry(startTime);
    }

    private void updateTelemetry(long startTime) {
        telemetry.addLine(this.getClass().getSimpleName());
        telemetry.addLine("--------------------------------");
        updateRuntime();
        telemetry.addData("Main Loop Time", "%d ms", System.currentTimeMillis() - startTime);
        telemetry.addData("Alliance Color", allianceColor);
        if (getOpModeType() == Constants.OpModeType.AUTO) {
            Auto auto = (Auto) this;
            telemetry.addData("Starting On Active Side", auto.startingOnActiveSide);
            telemetry.addData("Park On Active Side", auto.parkOnActiveSide);
            telemetry.addData("Auto Strategy", auto.autoStrategy);
            telemetry.addData("Waypoint Series Type", auto.waypointSeriesType);
            telemetry.addData("Auto Speed Multiplier", autoSpeedMultiplier);
            telemetry.addData("Active Hive Cell Field Side", auto.getStartingActiveHiveCellFieldSide());
        }
        telemetry.addLine();
        telemetry.update();
    }

    public void updateRuntime() {
        // Update the runtime telemetry in MM:SS format
        double totalSeconds = getRuntime();
        telemetry.addData(
                "Runtime",
                "%02.0f:%02.0f",
                totalSeconds / 60,
                totalSeconds % 60);
    }

    @Override
    public void reset() {
        if (getOpModeType() == AUTO) {
            // Store the active hive side for use in teleop
            AutonomousStorage.saveActiveHiveSide(
                    robot.getLimelight().getActiveHiveCellFieldSide(), allianceColor);
        }
        robot.teardown();
        super.reset();
    }

    public Constants.OpModeType getOpModeType() {
        if (this instanceof Auto) {
            return Constants.OpModeType.AUTO;
        }
        return Constants.OpModeType.TELEOP;
    }

    public Pose getStartingPose() {
        if (getOpModeType() == Constants.OpModeType.AUTO) {
            Auto auto = (Auto) this;
            return FieldLocation.getStartLocation(
                            FieldSide.getRobotStartingFieldSide(allianceColor, auto.startingOnActiveSide))
                    .getPose(allianceColor);
        }
        return FieldLocation.TELEOP_DEFAULT.getPose(allianceColor);
    }

    private void initializeConfigurations() {
        ConfigFileUtil.ConfigFile configFile = ConfigFileUtil.readConfigFile(telemetry);
        allianceColor = configFile.getAllianceColor();
        autoSpeedMultiplier = configFile.getAutoSpeedMultiplier();
        if (getOpModeType() == Constants.OpModeType.AUTO) {
            Auto auto = (Auto) this;
            auto.startingOnActiveSide = configFile.isStartingOnActiveSide();
            auto.parkOnActiveSide = configFile.isParkOnActiveSide();
            auto.autoStrategy = configFile.getAutoStrategy();
            auto.waypointSeriesType = configFile.getWaypointSeriesType();
        }
    }

    public FieldSide getStartingActiveHiveCellFieldSide() {
        if (getOpModeType() == Constants.OpModeType.TELEOP) {
            return AutonomousStorage.getActiveHiveSideFor(allianceColor);
        }
        return FieldSide.getStartingHiveCellFieldSide(allianceColor);
    }
}
