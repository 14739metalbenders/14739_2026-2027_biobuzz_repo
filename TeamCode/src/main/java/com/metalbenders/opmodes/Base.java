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

import static com.metalbenders.constants.Constants.OpModeType.AUTO;

public abstract class Base extends CommandOpMode {

    protected GamepadEx driverGamepad;
    protected RobotContainer robot;
    protected AllianceColor allianceColor;

    @Override
    public void initialize() {
        // Initialize the gamepad and telemetry
        driverGamepad = new GamepadEx(gamepad1);
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        // Initialize configurations
        initializeConfigurations();

        // Initialize subsystems
        robot = new RobotContainer(hardwareMap, telemetry, getOpModeType(), allianceColor,
                getStartingPose(), getStartingActiveHiveCellFieldSide());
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
            telemetry.addData("Auto Strategy", auto.autoStrategy);
            telemetry.addData("Waypoint Series Type", auto.waypointSeriesType);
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
            //Store the end pose and alliance color for use in teleop
            AutonomousStorage.saveEndPose(robot.getDrive().getCurrentPose(), allianceColor);
            AutonomousStorage.saveActiveHiveSide(robot.getLimelight().getActiveHiveCellFieldSide());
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
        // Continue from where autonomous ended so field-centric heading stays correct.
        Pose autoEndPose = AutonomousStorage.getEndPoseFor(allianceColor);
        if (autoEndPose != null) {
            return autoEndPose;
        }
        // No auto for this alliance has run, so use the alliance's default teleop pose.
        return FieldLocation.TELEOP_DEFAULT.getPose(allianceColor);
    }

    private void initializeConfigurations() {
        ConfigFileUtil.ConfigFile configFile = ConfigFileUtil.readConfigFile(telemetry);
        allianceColor = configFile.getAllianceColor();
        if (getOpModeType() == Constants.OpModeType.AUTO) {
            Auto auto = (Auto) this;
            auto.startingOnActiveSide = configFile.isStartingOnActiveSide();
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
