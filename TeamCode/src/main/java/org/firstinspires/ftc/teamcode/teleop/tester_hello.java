package org.firstinspires.ftc.teamcode.teleop;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.utilities.Flywheel;
import org.firstinspires.ftc.teamcode.utilities.ShootingLogic;
import org.firstinspires.ftc.teamcode.utilities.SubsystemManager;

//Wifi Password: FTCTitaniumA15887!

@TeleOp(name = "RPM TESTER")

public class tester_hello extends OpMode{
    private Flywheel flywheel;
    private ShootingLogic shootingLogic;
    private int rpm;
    private boolean  initialRPMActive = true;

    double modifier = 1.0;

    @Override
    public void init() {
        shootingLogic = new ShootingLogic(hardwareMap, telemetry);
        flywheel = shootingLogic.flywheel;
        rpm = 2600; //1700
        telemetry.addData("Drive", "Ready");
        telemetry.update();
        flywheel.setShooterOn(true);
    }

    @Override
    public void loop() {


        if (gamepad1.left_trigger_pressed){
            rpm -= 25;
        } else if (gamepad1.right_trigger_pressed){
            rpm += 25;
        }
        flywheel.setTargetRPM(rpm);
        flywheel.update();
        telemetry.addData("currentspeed", flywheel.getCurrentRPM());
        telemetry.addData("targetspeed", flywheel.getTargetRPM());
        telemetry.update();

    }

    @Override
    public void stop() {
    }
}
