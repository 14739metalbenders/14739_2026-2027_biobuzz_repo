package com.metalbenders.opmodes;

import com.arcrobotics.ftclib.command.InstantCommand;
import com.arcrobotics.ftclib.command.SequentialCommandGroup;
import com.metalbenders.constants.FieldLocation;
import com.arcrobotics.ftclib.command.button.Trigger;
import com.arcrobotics.ftclib.gamepad.GamepadKeys;
import com.metalbenders.control.commands.drive.Drive;
import com.metalbenders.control.commands.flowertool.SetFlowerToolState;
import com.metalbenders.control.commands.launcher.SetLaunchGateState;
import com.metalbenders.control.commands.shoot.StartShooting;
import com.metalbenders.control.commands.shoot.StopShooting;
import com.metalbenders.control.commands.intake.RunIntake;
import com.metalbenders.control.commands.intake.StopIntake;
import com.metalbenders.control.commands.turret.ManualTurretUpdate;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import static com.metalbenders.constants.Constants.FlowerToolState.DOWN;
import static com.metalbenders.constants.Constants.FlowerToolState.UP;
import static com.metalbenders.constants.Constants.IntakeState.INTAKE;
import static com.metalbenders.constants.Constants.IntakeState.REVERSE;
import static com.metalbenders.constants.Constants.LaunchGateState.CLOSED;

@TeleOp(name = "Teleop", group = "Teleop")
public class Teleop extends Base {

    @Override
    public void initialize() {
        super.initialize();

        //DRIVE
        robot.getDrive().setDefaultCommand(
                new Drive(
                        robot,
                        () -> driverGamepad.getLeftX(),
                        () -> driverGamepad.getLeftY(),
                        () -> -driverGamepad.getRightX()
                ));

        //REVERSE INTAKE
        driverGamepad.getGamepadButton(GamepadKeys.Button.LEFT_BUMPER)
                .whileActiveOnce(new RunIntake(robot, REVERSE))
                .whenInactive(new StopIntake(robot));

        driverGamepad.getGamepadButton(GamepadKeys.Button.RIGHT_BUMPER)
                .whileActiveOnce(new SetFlowerToolState(robot, DOWN))
                .whenInactive(new SetFlowerToolState(robot, UP));

        //INTAKE
        Trigger leftTrigger = new Trigger(() -> driverGamepad.getTrigger(GamepadKeys.Trigger.LEFT_TRIGGER) > 0.2);
        leftTrigger
                .whileActiveOnce(
                        new SequentialCommandGroup(
                                new SetLaunchGateState(robot, CLOSED),
                                new RunIntake(robot, INTAKE)))
                .whenInactive(new StopIntake(robot));

        //MANUAL TURRET ANGLE
        driverGamepad.getGamepadButton(GamepadKeys.Button.DPAD_LEFT)
                .whenPressed(new ManualTurretUpdate(robot, 70));
        driverGamepad.getGamepadButton(GamepadKeys.Button.DPAD_RIGHT)
                .whenPressed(new ManualTurretUpdate(robot, -70));
        driverGamepad.getGamepadButton(GamepadKeys.Button.DPAD_UP)
                .whenPressed(new ManualTurretUpdate(robot, 0));
        driverGamepad.getGamepadButton(GamepadKeys.Button.DPAD_DOWN)
                .whenPressed(new ManualTurretUpdate(robot, -170));

        //RESET HEADING: face the robot away from the driver (red 0, blue 180) and press Back
        driverGamepad.getGamepadButton(GamepadKeys.Button.BACK)
                .whenPressed(new InstantCommand(() -> robot.getDrive().resetHeading(
                        FieldLocation.TELEOP_DEFAULT.getPose(allianceColor).heading())));

        //SHOOT
        Trigger rightTrigger = new Trigger(() -> driverGamepad.getTrigger(GamepadKeys.Trigger.RIGHT_TRIGGER) > 0.2);
        rightTrigger
                .whileActiveOnce(new StartShooting(robot))
                .whenInactive(new StopShooting(robot));
    }
}
