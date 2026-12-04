
package com.metalbenders.constants;

import com.pedropathing.math.Pose;

import static com.metalbenders.constants.AutoFieldBoundary.AUDIENCE_SIDE_FIELD_BOUNDARY;
import static com.metalbenders.constants.Constants.AllianceColor.isRed;

public enum FieldSide {
    SCORING,
    AUDIENCE;

    private static FieldSide getParkFieldSide(Constants.AllianceColor allianceColor) {
        return getStartingHiveCellFieldSide(allianceColor).getOppositeSide();
    }

    private static FieldSide getHiveSideFlowerFieldSide(Constants.AllianceColor allianceColor) {
        return getStartingHiveCellFieldSide(allianceColor).getOppositeSide();
    }

    private static FieldSide getParkSideFlowerFieldSide(Constants.AllianceColor allianceColor) {
        return getStartingHiveCellFieldSide(allianceColor);
    }

    public static FieldSide getRobotStartingFieldSide(
            Constants.AllianceColor allianceColor, boolean startingOnActiveSide) {
        return startingOnActiveSide
                ? getStartingHiveCellFieldSide(allianceColor)
                : getStartingHiveCellFieldSide(allianceColor).getOppositeSide();
    }

    public static FieldSide getStartingHiveCellFieldSide(Constants.AllianceColor allianceColor) {
        return isRed(allianceColor) ? AUDIENCE : SCORING;
    }

    public static FieldSide getChallengeFieldSide(Constants.AllianceColor allianceColor, Constants.AutoChallengeType autoChallengeType) {
        switch (autoChallengeType) {
            case GARDEN:
                return getStartingHiveCellFieldSide(allianceColor);
            case PARTNER_PRELOAD:
                return getStartingHiveCellFieldSide(allianceColor).getOppositeSide();
            case PARK_SIDE_FLOWER:
                return getParkSideFlowerFieldSide(allianceColor);
            case HIVE_SIDE_FLOWER:
                return getHiveSideFlowerFieldSide(allianceColor);
            case PARK:
                return getParkFieldSide(allianceColor);
        }
        return null;
    }

    public static FieldSide getCurrentFieldSide(Pose currentPose) {
        return AUDIENCE_SIDE_FIELD_BOUNDARY.isPoseWithinBoundary(currentPose)
                ? AUDIENCE
                : SCORING;
    }

    public FieldSide getOppositeSide() {
        return this == SCORING ? AUDIENCE : SCORING;
    }
}