package com.metalbenders.constants;

import com.qualcomm.robotcore.hardware.PIDFCoefficients;

public class Constants {

    public static final double CONVERT_METERS_TO_INCHES = 39.3701;
    /*LAUNCHER CONSTANTS*/
    public static final long LAUNCH_GATE_POSITION_DELAY_MILLI = 125;
    public static final PIDFCoefficients LAUNCHER_VELOCITY_PID = new PIDFCoefficients(115, 0, 0, 15);
    public static final long TIME_TO_WAIT_TO_SHOOT_BEFORE_KICK = 800;
    /** Upper bound on waiting for the launcher to reach speed before shooting anyway. */
    public static final long MAX_MILLIS_TO_WAIT_FOR_LAUNCHER_VELOCITY = 1000;
    /*HUSKY LENS CONSTANTS*/
    public static final int POLLEN_BLOCK_ID = 1;
    public static final int BLUE_NECTAR_BLOCK_ID = 2;
    public static final int RED_NECTAR_BLOCK_ID = 3;
    /*AUTO CONSTANTS*/
    public static final long MIN_MILLIS_TO_WAIT_BEFORE_SHOOTING_PRELOAD = 500;
    public static final long MAX_MILLIS_TO_WAIT_FOR_HIVE_SWITCH = 5000;
    public static final long MILLIS_TO_WAIT_FOR_AFTER_HIVE_SWITCH = 1000;
    public static final long MILLIS_TO_WAIT_FOR_GARDEN_TRAVEL = 2000;
    /** Steering waypoints count as reached this close, so the robot keeps moving through them. */
    public static final double WAYPOINT_PASS_THROUGH_TOLERANCE_INCHES = 6.0;
    /** Outer waypoints sit about 4.3 in. from the hive frame, so they allow little corner cutting. */
    public static final double OUTER_WAYPOINT_PASS_THROUGH_TOLERANCE_INCHES = 2.0;

    /** Fraction of a tangent-heading leg spent facing the direction of travel before turning to the target heading. */
    public static final double TANGENT_HEADING_FRACTION = 0.7;

    public static double getWaypointPassThroughTolerance(WaypointSeriesType waypointSeriesType) {
        return waypointSeriesType == WaypointSeriesType.OUTER
                ? OUTER_WAYPOINT_PASS_THROUGH_TOLERANCE_INCHES
                : WAYPOINT_PASS_THROUGH_TOLERANCE_INCHES;
    }
    public static final long MILLIS_TO_WAIT_FOR_GARDEN_INTAKE = 1200;
    public static final long MILLIS_TO_WAIT_FOR_TURRET_TO_ZERO = 400;
    public static final long MILLIS_TO_WAIT_FOR_FLOWER_INTAKE = 500;
    public static final long MILLIS_TO_WAIT_FOR_FLOWER_TRAVEL = 2000;
    public static final long FLOWER_TOOL_POSITION_DELAY_MILLIS = 200;
    public static final double FLOWER_COLLECTION_MAX_SPEED = 1.0;
    public static final double FLOWER_DISTANCE_TO_BACKUP_WHEN_COLLECTING = 9.0;
    public static final double FLOWER_COLLECT_OSCILLATION_HEADING_VARIATION = Math.toRadians(8.0);
    public static final long MILLIS_TO_WAIT_FOR_OSCILLATION_ON_FLOWER = 200;
    public static final double DEFAULT_AUTO_SPEED_MULTIPLIER = 0.85;
    public static final double MIN_AUTO_SPEED_MULTIPLIER = 0.1;
    public static final double MAX_AUTO_SPEED_MULTIPLIER = 1.0;
    public static final double AUTO_SPEED_MULTIPLIER_STEP = 0.05;
    public static final long AUTO_PARK_OVERRIDE_DELAY_MILLIS = 25000;
    public static final long MAX_TIME_TO_COMPARE_TAG_DETECTIONS = 500;
    public static final double MIN_HEIGHT_DIFFERENCE_TO_DETECT_TRANSITION = 0.000254; //0.5 inches in meters
    public static final double MIN_ACTIVE_HIVE_CELL_HEIGHT = 1.2; //meters

    public enum OpModeType {
        AUTO,
        TELEOP
    }

    public enum AllianceColor {
        RED,
        BLUE;

        public static boolean isRed(Constants.AllianceColor allianceColor) {
            return allianceColor == Constants.AllianceColor.RED;
        }

        public static boolean isBlue(Constants.AllianceColor allianceColor) {
            return allianceColor == Constants.AllianceColor.BLUE;
        }
    }

    public enum ArtifactType {
        POLLEN,
        NECTAR
    }

    public enum IntakeState {
        SHOOT(1400),
        INTAKE(2700),
        REVERSE(-2400),
        STOP(0);

        private final double targetVelocity;

        IntakeState(double targetVelocity) {
            this.targetVelocity = targetVelocity;
        }

        public double getTargetVelocity() {
            return targetVelocity;
        }
    }

    public enum LaunchGateState {
        OPEN(0.5),
        CLOSED(0.85),
        KICK(0.12);

        private final double position;

        LaunchGateState(double position) {
            this.position = position;
        }

        public double getPosition() {
            return position;
        }
    }

    public enum FlowerToolState {
        UP(0.75, 0.30),
        DOWN(0.26, 0.78);

        private final double rightPosition;
        private final double leftPosition;

        FlowerToolState(double rightPosition, double leftPosition) {
            this.rightPosition = rightPosition;
            this.leftPosition = leftPosition;
        }

        public double getRightPosition() {
            return rightPosition;
        }

        public double getLeftPosition() {
            return leftPosition;
        }
    }

    public enum HuskyLensState {
        READY,
        FAILED
    }

    public enum LidarState {
        CONNECTED,
        FAILED
    }

    public enum LimelightState {
        READY,
        FAILED
    }

    public enum IndicatorLedEnum {
        BLACK(0.0),
        RED(0.280),
        ORANGE(0.326),
        YELLOW(0.360),
        GREEN(0.503),
        BLUE(0.625),
        PURPLE(0.725),
        WHITE(1.0);

        private final double value;

        IndicatorLedEnum(double value) {
            this.value = value;
        }

        public double getLedValue() {
            return value;
        }
    }

    public enum IndicatorAnimationEnum {
        BLINK,
        SOLID
    }

    public enum AutoChallengeType {
        PRELOAD,
        GARDEN,
        PARTNER_PRELOAD,
        PARK_SIDE_FLOWER,
        HIVE_SIDE_FLOWER,
        PARK
    }

    public enum WaypointSeriesType {
        OUTER,
        INNER
    }

    public enum HiveState {
        TRANSITION_TO_AUDIENCE(FieldSide.AUDIENCE, true, false),
        TRANSITION_TO_SCORING(FieldSide.SCORING, true, false),
        ACTIVE_AUDIENCE(FieldSide.AUDIENCE, false, true),
        ACTIVE_SCORING(FieldSide.SCORING, false, true);

        private final boolean transitioning;
        private final boolean active;
        private final FieldSide fieldSide;

        HiveState(FieldSide fieldSide, boolean transitioning, boolean active) {
            this.fieldSide = fieldSide;
            this.transitioning = transitioning;
            this.active = active;
        }

        public FieldSide getFieldSide() {
            return fieldSide;
        }

        public boolean isTransitioning() {
            return transitioning;
        }

        public boolean isActive() {
            return active;
        }
    }
}
