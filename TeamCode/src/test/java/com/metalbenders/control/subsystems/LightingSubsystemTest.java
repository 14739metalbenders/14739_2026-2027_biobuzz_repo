package com.metalbenders.control.subsystems;

import com.metalbenders.constants.Constants;
import org.junit.Test;

import static com.metalbenders.constants.Constants.IndicatorAnimationEnum.BLINK;
import static com.metalbenders.constants.Constants.IndicatorAnimationEnum.SOLID;
import static com.metalbenders.constants.Constants.IndicatorLedEnum.BLACK;
import static com.metalbenders.constants.Constants.IndicatorLedEnum.GREEN;
import static org.junit.Assert.assertEquals;

public class LightingSubsystemTest {
    @Test
    public void showsWhiteOutsideShootRangeEvenWhenReady() {
        SubsystemTestHardware hardware = new SubsystemTestHardware();
        LightingSubsystem lighting = new LightingSubsystem(hardware.servo, hardware.telemetry,
                Constants.AllianceColor.RED, new SubsystemTestHardware.AnimationTimer());

        lighting.updateShotReadiness(true, true, false);
        assertEquals(Constants.IndicatorLedEnum.WHITE.getLedValue(), hardware.servoPosition, 0);
        lighting.updateShotReadiness(true, true, true);
        assertEquals(GREEN.getLedValue(), hardware.servoPosition, 0);
    }

    @Test
    public void restoresEachAllianceColorWhenReadinessIsLostOrAShotCompletes() {
        for (Constants.AllianceColor alliance : Constants.AllianceColor.values()) {
            SubsystemTestHardware hardware = new SubsystemTestHardware();
            LightingSubsystem lighting = new LightingSubsystem(hardware.servo, hardware.telemetry,
                    alliance, new SubsystemTestHardware.AnimationTimer());
            double alliancePosition = Constants.IndicatorLedEnum.valueOf(alliance.name()).getLedValue();
            assertEquals(alliancePosition, hardware.servoPosition, 0);

            lighting.updateShotReadiness(true);
            assertEquals(GREEN.getLedValue(), hardware.servoPosition, 0);
            lighting.updateShotReadiness(false);
            assertEquals(alliancePosition, hardware.servoPosition, 0);

            for (int shot = 0; shot < 3; shot++) {
                lighting.updateShotReadiness(true);
                assertEquals(GREEN.getLedValue(), hardware.servoPosition, 0);
                lighting.onShotCompleted();
                assertEquals(alliancePosition, hardware.servoPosition, 0);
                lighting.updateShotReadiness(true);
                assertEquals(GREEN.getLedValue(), hardware.servoPosition, 0);
            }
        }
    }

    @Test
    public void readinessAndShotsPreserveBlinkPhaseAndHealthAnimation() {
        for (Constants.AllianceColor alliance : Constants.AllianceColor.values()) {
            SubsystemTestHardware hardware = new SubsystemTestHardware();
            SubsystemTestHardware.AnimationTimer timer = new SubsystemTestHardware.AnimationTimer();
            LightingSubsystem lighting = new LightingSubsystem(hardware.servo, hardware.telemetry,
                    alliance, timer);
            double alliancePosition = Constants.IndicatorLedEnum.valueOf(alliance.name()).getLedValue();
            lighting.setCurrentAnimation(BLINK);
            int resetCount = timer.resetCount;
            timer.elapsedSeconds = 1.999;
            lighting.updateShotReadiness(true);
            assertEquals(GREEN.getLedValue(), hardware.servoPosition, 0);

            timer.elapsedSeconds = 2;
            lighting.periodic();
            assertEquals(BLACK.getLedValue(), hardware.servoPosition, 0);
            lighting.updateShotReadiness(false);
            assertEquals(BLACK.getLedValue(), hardware.servoPosition, 0);
            lighting.onShotCompleted();
            lighting.updateShotReadiness(true);
            lighting.setCurrentAnimation(BLINK);
            assertEquals(BLACK.getLedValue(), hardware.servoPosition, 0);
            assertEquals(resetCount, timer.resetCount);

            timer.elapsedSeconds = 4;
            lighting.periodic();
            assertEquals(GREEN.getLedValue(), hardware.servoPosition, 0);
            lighting.onShotCompleted();
            assertEquals(alliancePosition, hardware.servoPosition, 0);
            assertEquals(resetCount, timer.resetCount);

            lighting.setCurrentAnimation(SOLID);
            timer.elapsedSeconds = 2;
            lighting.updateShotReadiness(true);
            assertEquals(GREEN.getLedValue(), hardware.servoPosition, 0);
            lighting.updateShotReadiness(false);
            assertEquals(alliancePosition, hardware.servoPosition, 0);
        }
    }
}
