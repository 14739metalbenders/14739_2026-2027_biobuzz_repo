package com.metalbenders.util;

import com.metalbenders.constants.Constants.AllianceColor;
import com.metalbenders.constants.FieldSide;
import com.pedropathing.math.Pose;

public class AutonomousStorage {
    /** Pose at the end of the last auto, or null if no auto has run. */
    public static Pose endPose = null;
    /** Alliance the {@link #endPose} was recorded for. */
    public static AllianceColor endPoseAllianceColor = null;
    /** Active hive side at the end of the last auto, or null if no auto has run. */
    public static FieldSide endActiveHiveSide = null;

    public static void saveEndPose(Pose pose, AllianceColor allianceColor) {
        endPose = pose;
        endPoseAllianceColor = allianceColor;
    }

    public static void saveActiveHiveSide(FieldSide fieldSide) {
        endActiveHiveSide = fieldSide;
    }

    /** Discards saved auto data so a later teleop doesn't reuse stale values. */
    public static void clear() {
        endPose = null;
        endPoseAllianceColor = null;
        endActiveHiveSide = null;
    }

    /** @return the saved end pose only if it was recorded for the given alliance, otherwise null. */
    public static Pose getEndPoseFor(AllianceColor allianceColor) {
        return endPose != null && endPoseAllianceColor == allianceColor ? endPose : null;
    }

    /**
     * @return the active hive side saved by the last auto if it was for the given alliance,
     * otherwise the alliance's starting active hive side.
     */
    public static FieldSide getActiveHiveSideFor(AllianceColor allianceColor) {
        return endActiveHiveSide != null && endPoseAllianceColor == allianceColor
                ? endActiveHiveSide
                : FieldSide.getStartingHiveCellFieldSide(allianceColor);
    }
}
