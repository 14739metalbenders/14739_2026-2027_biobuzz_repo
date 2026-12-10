package com.metalbenders.constants;

import java.util.Map;
import java.util.TreeMap;

public class VelocityLookupTable {

    // Map Horizontal Distance -> Motor Encoder Velocity
    private static final TreeMap<Double, Double> velocityTable = new TreeMap<>();
    private static final double MIN_SPEED = 1110.0;
    public static final double AUTONOMOUS = 1005.0;

    static {
        velocityTable.put(54.0, MIN_SPEED);
        velocityTable.put(56.0, 1060.0);
        velocityTable.put(58.0, 1080.0);
        velocityTable.put(62.0, 1080.0);
        velocityTable.put(66.0, 1100.0);
        velocityTable.put(75.0, 1170.0);
        velocityTable.put(83.0, 1150.0);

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
