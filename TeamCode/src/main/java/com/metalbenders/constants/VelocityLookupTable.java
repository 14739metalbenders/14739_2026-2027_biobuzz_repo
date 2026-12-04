package com.metalbenders.constants;

import java.util.Map;
import java.util.TreeMap;

public class VelocityLookupTable {

    // Map Horizontal Distance -> Motor Encoder Velocity
    private static final TreeMap<Double, Double> velocityTable = new TreeMap<>();
    private static final double MIN_SPEED = 1125.0;
    public static final double AUTONOMOUS = 1065.0;

    static {
        velocityTable.put(30.0, MIN_SPEED);
        velocityTable.put(34.0, 1125.0);
        velocityTable.put(36.0, 1065.0);
        velocityTable.put(38.0, 1085.0);
        velocityTable.put(40.0, 1085.0);
        velocityTable.put(42.0, 1085.0);
        velocityTable.put(60.0, 1185.0);
        velocityTable.put(64.0, 1205.0);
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
