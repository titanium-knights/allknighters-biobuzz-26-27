package org.firstinspires.ftc.teamcode.utilities;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;

/** One turret: an independent flywheel plus an aim servo. */
public class Turret {
    private static final double CENTER_POS = 0.5;
    private static final double AIM_GAIN = 0.005; // servo units per degree of tx; tune on robot
    private static final double SHOOT_POWER = 1.0; // placeholder, tune on robot
    private static final double offset = -1; //placeholder
    private static final double turretTurnSpeed = -1; //placeholder (should be pos)

    private final DcMotor flywheel;
    private final CRServo aimServo;
    private double aimPos = CENTER_POS;

    public Turret(HardwareMap hmap, String flywheelName, String aimServoName) {
        flywheel = hmap.get(DcMotor.class, flywheelName);
        aimServo = hmap.get(CRServo.class, aimServoName);
        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);

    }

    public void spinUp() {
        flywheel.setPower(SHOOT_POWER);
    }

    public void stop() {
        flywheel.setPower(0);
    }

    /** Nudges the servo toward the target. tx is degrees from the Limelight; NaN (no target) is ignored. */
    public void aim(double tx) {
        if (Double.isNaN(tx)) return;
        if (Math.abs(tx)<=1){
            return;
        }
        if (tx<0){
            aimServo.setPower(-turretTurnSpeed);
        } else if (tx>0){
            aimServo.setPower(turretTurnSpeed);
        }

    }
}
