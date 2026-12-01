package com.metalbenders.samples;


import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.TouchSensor;

//@Disabled
@TeleOp(name = "IR Sensor Test", group = "Sensors")

public class IrSensorTest extends LinearOpMode {

    private TouchSensor touchSensor2;
    private TouchSensor touchSensor3;
    private TouchSensor touchSensor4;

    public void runOpMode() {

        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        telemetry.addData("Status", "Ready");
        telemetry.update();

        touchSensor2 = hardwareMap.get(TouchSensor.class, "stage2");
        touchSensor3 = hardwareMap.get(TouchSensor.class, "stage3");
        touchSensor4 = hardwareMap.get(TouchSensor.class, "stage4");

        waitForStart();

        while (opModeIsActive()) {

            if ( touchSensor2.isPressed() ){
                telemetry.addData("Stage 2", "Present");
            } else {
                telemetry.addData("Stage 2", "Not Present");
            }

            if ( touchSensor3.isPressed() ){
                telemetry.addData("Stage 3", "Present");
            } else {
                telemetry.addData("Stage 3", "Not Present");
            }

            if ( touchSensor4.isPressed() ){
                telemetry.addData("Stage 4", "Present");
            } else {
                telemetry.addData("Stage 4", "Not Present");
            }



            telemetry.update();

        }

    }



}
