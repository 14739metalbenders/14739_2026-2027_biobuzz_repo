package com.metalbenders.constants;

import com.metalbenders.constants.Constants.AllianceColor;
import com.pedropathing.math.Pose;

public enum FieldLocation {
    //AUDIENCE_SIDE specific locations
    AUDIENCE_SIDE_START_POSE(
            new Pose(57.75, 7, Math.toRadians(90)), Symmetry.MIRROR_X),
    AUDIENCE_SIDE_LAUNCH(
            new Pose(60, 15, Math.toRadians(90)), Symmetry.MIRROR_X),
    AUDIENCE_SIDE_OUTER_WAYPOINT(
            new Pose(36, 42, Math.toRadians(270)), Symmetry.MIRROR_X),
    AUDIENCE_SIDE_INNER_WAYPOINT(
            new Pose(60, 30, Math.toRadians(270)), Symmetry.MIRROR_X),
    AUDIENCE_SIDE_HIVE_CELL(
            new Pose(57.75, 57, Math.toRadians(270)), Symmetry.MIRROR_X),
    ACTIVE_SIDE_PARK(
            new Pose(10, 92, Math.toRadians(0)), Symmetry.ROTATE_180),
    INACTIVE_SIDE_PARK(
            new Pose(10, 123, Math.toRadians(0)), Symmetry.ROTATE_180),
    //Teleop fallback when no auto pose is available: field center, heading 0 (red) / 180 (blue)
    TELEOP_DEFAULT(
            new Pose(72, 72, Math.toRadians(0)), Symmetry.NONE),
    //SCORE_SIDE specific locations
    SCORE_SIDE_START_POSE(
            new Pose(57.75, 137, Math.toRadians(270)), Symmetry.MIRROR_X),
    SCORE_SIDE_LAUNCH(
            new Pose(60, 129, Math.toRadians(270)), Symmetry.MIRROR_X),
    SCORE_SIDE_OUTER_WAYPOINT(
            new Pose(36, 102, Math.toRadians(90)), Symmetry.MIRROR_X),
    SCORE_SIDE_INNER_WAYPOINT(
            new Pose(60, 120, Math.toRadians(90)), Symmetry.MIRROR_X),
    SCORE_SIDE_HIVE_CELL(
            new Pose(57.75, 87, Math.toRadians(90)), Symmetry.MIRROR_X),
    //Flower Locations
    PRE_HIVE_SIDE_FLOWER(
            new Pose(47, 110, Math.toRadians(90)), Symmetry.ROTATE_180),
    HIVE_SIDE_FLOWER(
            new Pose(47, 130, Math.toRadians(90)), Symmetry.ROTATE_180),
    PARK_SIDE_FLOWER(
            new Pose(12, 47, Math.toRadians(180)), Symmetry.ROTATE_180),
    //Garden Locations
    GARDEN_START(
            new Pose(22, 7, Math.toRadians(180)), Symmetry.ROTATE_180),
    GARDEN_END(
            new Pose(7.0, 7, Math.toRadians(180)), Symmetry.ROTATE_180),
    PRE_PARTNER_PRELOAD_START(
            new Pose(27, 120, Math.toRadians(180)), Symmetry.ROTATE_180),
    PARTNER_PRELOAD_START(
            new Pose(27, 137, Math.toRadians(180)), Symmetry.ROTATE_180),
    PARTNER_PRELOAD_END(
            new Pose(7.0, 137, Math.toRadians(180)), Symmetry.ROTATE_180);

    private final Pose redPose;
    private final Pose bluePose;

    FieldLocation(Pose redPose, Symmetry symmetry) {
        this.redPose = redPose;
        this.bluePose = symmetry.apply(redPose);
    }

    public static FieldLocation getLaunchLocation(FieldSide fieldSide) {
        return selectByFieldSide(fieldSide, SCORE_SIDE_LAUNCH, AUDIENCE_SIDE_LAUNCH);
    }

    public static FieldLocation getWaypointLocation(FieldSide fieldSide, Constants.WaypointSeriesType waypointSeriesType) {
        return Constants.WaypointSeriesType.INNER == waypointSeriesType
                ? getInnerWaypointLocation(fieldSide) : getOuterWaypointLocation(fieldSide);
    }

    public static FieldLocation getOuterWaypointLocation(FieldSide fieldSide) {
        return selectByFieldSide(fieldSide, SCORE_SIDE_OUTER_WAYPOINT, AUDIENCE_SIDE_OUTER_WAYPOINT);
    }

    public static FieldLocation getInnerWaypointLocation(FieldSide fieldSide) {
        return selectByFieldSide(fieldSide, SCORE_SIDE_INNER_WAYPOINT, AUDIENCE_SIDE_INNER_WAYPOINT);
    }

    public static FieldLocation getParkLocation(boolean parkOnActiveSide) {
        return parkOnActiveSide ? ACTIVE_SIDE_PARK : INACTIVE_SIDE_PARK;
    }

    public static FieldLocation getStartLocation(FieldSide fieldSide) {
        return selectByFieldSide(fieldSide, SCORE_SIDE_START_POSE, AUDIENCE_SIDE_START_POSE);
    }

    public static FieldLocation getHiveCellLocation(FieldSide fieldSide) {
        return selectByFieldSide(fieldSide, SCORE_SIDE_HIVE_CELL, AUDIENCE_SIDE_HIVE_CELL);
    }

    private static FieldLocation selectByFieldSide(
            FieldSide fieldSide, FieldLocation scoreSide, FieldLocation audienceSide) {
        return fieldSide == FieldSide.SCORING ? scoreSide : audienceSide;
    }

    public Pose getPose(AllianceColor alliance) {
        return Constants.AllianceColor.isRed(alliance) ? redPose : bluePose;
    }

    private enum Symmetry {
        MIRROR_X,
        ROTATE_180,
        NONE;

        private Pose apply(Pose pose) {
            if (this == NONE) {
                return pose;
            }
            double heading = this == MIRROR_X ? Math.PI - pose.heading() : pose.heading() + Math.PI;
            double fullTurn = 2 * Math.PI;
            heading = ((heading % fullTurn) + fullTurn) % fullTurn;
            return new Pose(144 - pose.x(), this == MIRROR_X ? pose.y() : 144 - pose.y(), heading);
        }
    }
}