package com.metalbenders.constants;

import java.util.Map;
import java.util.TreeMap;

public class VelocityLookupTable {

    // Map Horizontal Distance -> Motor Encoder Velocity
    private static final TreeMap<Double, Double> velocityTable = new TreeMap<>();
    private static final double MIN_SPEED = 1110.0;

    static {
        velocityTable.put(54.0, MIN_SPEED);
        velocityTable.put(31.0, 1080.0);
        velocityTable.put(33.0, 1080.0);
        velocityTable.put(35.0, 1045.0);
        velocityTable.put(37.0, 1050.0);
        velocityTable.put(39.0, 1060.0);
        velocityTable.put(41.0, 1080.0);
        velocityTable.put(43.0, 1080.0);
        velocityTable.put(48.0, 1080.0);
        velocityTable.put(51.0, 1080.0);
        velocityTable.put(64.0, 1110.0);
        velocityTable.put(70.0, 1140.0);

    }

    /**
     * Calculates launch velocity for a 72mm flywheel.
     *
     * @param targetDistanceInches Horizontal distance to target
     * @return Launch motor velocity in tick per second
     */
    public static double getTargetVelocity(double targetDistanceInches) {
        Map.Entry<Double, Double> lower = velocityTable.floorEntry(targetDistanceInches);
        Map.Entry<Double, Double> upper = velocityTable.ceilingEntry(targetDistanceInches);

        if (lower == null && upper == null) {
            return MIN_SPEED;
        } else if (lower == null)  {
            return upper.getValue();
        } else if (upper == null || lower.getKey().equals(upper.getKey())) {
            return lower.getValue();
        }

        double ratio = (targetDistanceInches - lower.getKey()) / (upper.getKey() - lower.getKey());
        return lower.getValue() + ratio * (upper.getValue() - lower.getValue());
    }
}
