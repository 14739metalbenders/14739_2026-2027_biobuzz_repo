package com.metalbenders.control.subsystems;

import com.arcrobotics.ftclib.command.SubsystemBase;
import com.metalbenders.constants.Constants;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.TouchSensor;
import org.firstinspires.ftc.robotcore.external.Telemetry;

import static com.metalbenders.constants.Constants.IntakeState.INTAKE;
import static com.metalbenders.constants.Constants.IntakeState.SHOOT;
import static com.metalbenders.constants.Constants.IntakeState.STOP;

public class IntakeSubsystem extends SubsystemBase {

    private final DcMotorEx intakeMotor;
    private final DcMotorEx intakeMotor2;
    private final Telemetry telemetry;
    private final TouchSensor stage2;
    private final TouchSensor stage3;
    private final TouchSensor stage4;
    private Constants.IntakeState intakeState = STOP;
    private int stage2TriggeredCount = 0;
    private int stage3TriggeredCount = 0;
    private int stage4TriggeredCount = 0;
    private final int[] stage2RunCount = {0};
    private final int[] stage3RunCount = {0};
    private final int[] stage4RunCount = {0};
    private static final int STAGE_TRIGGERED_COUNT_THRESHOLD = 3;

    public IntakeSubsystem(HardwareMap hardwareMap, Telemetry telemetry) {
        this.telemetry = telemetry;
        this.intakeMotor = hardwareMap.get(DcMotorEx.class, "intakeMotor");
        this.intakeMotor2 = hardwareMap.get(DcMotorEx.class, "intakeMotor2");
        this.intakeMotor.setZeroPowerBehavior(DcMotorEx.ZeroPowerBehavior.BRAKE);
        this.intakeMotor.setMode(DcMotorEx.RunMode.RUN_USING_ENCODER);
        this.intakeMotor2.setZeroPowerBehavior(DcMotorEx.ZeroPowerBehavior.BRAKE);
        this.intakeMotor2.setMode(DcMotorEx.RunMode.RUN_USING_ENCODER);

        this.stage2 = hardwareMap.get(TouchSensor.class, "stage2");
        this.stage3 = hardwareMap.get(TouchSensor.class, "stage3");
        this.stage4 = hardwareMap.get(TouchSensor.class, "stage4");
    }

    public void setIntakeState(Constants.IntakeState intakeState) {
        if (this.intakeState != intakeState) {
            this.intakeState = intakeState;
            intakeMotor.setVelocity(this.intakeState.getTargetVelocity());
            if (intakeState == SHOOT) {
                intakeMotor2.setVelocity(this.intakeState.getTargetVelocity() + 1350);
            } else if (intakeState == INTAKE ){
                intakeMotor2.setVelocity(this.intakeState.getTargetVelocity() - 500);
            } else {
                intakeMotor2.setVelocity(this.intakeState.getTargetVelocity());
            }
        }
    }

    @Override
    public void periodic() {
        stage2TriggeredCount = updateStageTriggeredCount(stage2, stage2TriggeredCount, stage2RunCount);
        stage3TriggeredCount = updateStageTriggeredCount(stage3, stage3TriggeredCount, stage3RunCount);
        stage4TriggeredCount = updateStageTriggeredCount(stage4, stage4TriggeredCount, stage4RunCount);
        telemetry.addLine(this.getClass().getSimpleName());
        telemetry.addLine("--------------------------------");
        telemetry.addData("Intake State", intakeState);
        telemetry.addData("Intake Velocity", intakeMotor.getVelocity());
        telemetry.addData("All Stages Triggered", allStagesTriggered());
        telemetry.addLine();
    }

    // Count runs from 0 (cleared) to THRESHOLD (triggered). Consecutive pressed reads
    // raise it; consecutive not-pressed reads lower it. Any opposite read resets the run.
    private int updateStageTriggeredCount(TouchSensor stage, int stageTriggeredCount, int[] runCount) {
        boolean pressed = stage.isPressed();
        boolean triggered = stageTriggeredCount >= STAGE_TRIGGERED_COUNT_THRESHOLD;
        if (pressed != triggered) {
            runCount[0]++;
            if (runCount[0] >= STAGE_TRIGGERED_COUNT_THRESHOLD) {
                runCount[0] = 0;
                return pressed ? STAGE_TRIGGERED_COUNT_THRESHOLD : 0;
            }
        } else {
            runCount[0] = 0;
        }
        return stageTriggeredCount;
    }

    public boolean allStagesTriggered() {
        return stage2TriggeredCount >= STAGE_TRIGGERED_COUNT_THRESHOLD &&
                stage3TriggeredCount >= STAGE_TRIGGERED_COUNT_THRESHOLD &&
                stage4TriggeredCount >= STAGE_TRIGGERED_COUNT_THRESHOLD;
    }

    public void teardown() {
        setIntakeState(STOP);
    }
}
