package com.metalbenders.util;

import com.metalbenders.constants.Constants.AllianceColor;
import com.metalbenders.constants.FieldSide;

public class AutonomousStorage {
    /** Active hive side at the end of the last auto, or null if no auto has run. */
    public static FieldSide endActiveHiveSide = null;
    /** Alliance the {@link #endActiveHiveSide} was recorded for. */
    public static AllianceColor endAllianceColor = null;

    public static void saveActiveHiveSide(FieldSide fieldSide, AllianceColor allianceColor) {
        endActiveHiveSide = fieldSide;
        endAllianceColor = allianceColor;
    }

    /** Discards saved auto data so a later teleop doesn't reuse stale values. */
    public static void clear() {
        endActiveHiveSide = null;
        endAllianceColor = null;
    }

    /**
     * @return the active hive side saved by the last auto if it was for the given alliance,
     * otherwise the alliance's starting active hive side.
     */
    public static FieldSide getActiveHiveSideFor(AllianceColor allianceColor) {
        return endActiveHiveSide != null && endAllianceColor == allianceColor
                ? endActiveHiveSide
                : FieldSide.getStartingHiveCellFieldSide(allianceColor);
    }
}
