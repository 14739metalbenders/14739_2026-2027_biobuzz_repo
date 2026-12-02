package com.metalbenders.control.subsystems;

import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.TouchSensor;
import com.qualcomm.robotcore.util.ElapsedTime;
import org.firstinspires.ftc.robotcore.external.Telemetry;

import java.lang.reflect.Proxy;

final class SubsystemTestHardware {
    double actualVelocity;
    double commandedVelocity;
    double servoPosition;

    final Servo servo = (Servo) Proxy.newProxyInstance(
            Servo.class.getClassLoader(), new Class<?>[]{Servo.class}, (proxy, method, args) -> {
                if (method.getName().equals("setPosition")) {
                    servoPosition = (double) args[0];
                    return null;
                }
                if (method.getName().equals("getPosition")) {
                    return servoPosition;
                }
                throw new UnsupportedOperationException(method.getName());
            });

    final DcMotorEx motor = (DcMotorEx) Proxy.newProxyInstance(
            DcMotorEx.class.getClassLoader(), new Class<?>[]{DcMotorEx.class}, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "setMode":
                    case "setPIDFCoefficients":
                    case "setZeroPowerBehavior":
                        return null;
                    case "setVelocity":
                        commandedVelocity = (double) args[0];
                        return null;
                    case "getVelocity":
                        return actualVelocity;
                    default:
                        throw new UnsupportedOperationException(method.getName());
                }
            });

    final TouchSensor touchSensor = (TouchSensor) Proxy.newProxyInstance(
            TouchSensor.class.getClassLoader(), new Class<?>[]{TouchSensor.class}, (proxy, method, args) -> {
                if (method.getName().equals("isPressed")) {
                    return false;
                }
                throw new UnsupportedOperationException(method.getName());
            });

    final Telemetry telemetry = (Telemetry) Proxy.newProxyInstance(
            Telemetry.class.getClassLoader(), new Class<?>[]{Telemetry.class}, (proxy, method, args) -> {
                if (method.getName().equals("addLine") || method.getName().equals("addData")) {
                    return null;
                }
                throw new UnsupportedOperationException(method.getName());
            });

    final HardwareMap hardwareMap = new HardwareMap(null, null) {
        @Override
        public <T> T get(Class<? extends T> deviceType, String deviceName) {
            if (deviceType == DcMotorEx.class && (deviceName.equals("launcher")
                    || deviceName.equals("intakeMotor") || deviceName.equals("intakeMotor2"))) {
                return deviceType.cast(SubsystemTestHardware.this.motor);
            }
            if (deviceType == Servo.class && deviceName.equals("launchServo")) {
                return deviceType.cast(SubsystemTestHardware.this.servo);
            }
            if (deviceType == TouchSensor.class && deviceName.startsWith("stage")) {
                return deviceType.cast(SubsystemTestHardware.this.touchSensor);
            }
            throw new IllegalArgumentException("Unexpected device: " + deviceName);
        }
    };

    static final class AnimationTimer extends ElapsedTime {
        double elapsedSeconds;
        int resetCount;

        @Override
        public double seconds() {
            return elapsedSeconds;
        }

        @Override
        public void reset() {
            elapsedSeconds = 0;
            resetCount++;
        }
    }
}
