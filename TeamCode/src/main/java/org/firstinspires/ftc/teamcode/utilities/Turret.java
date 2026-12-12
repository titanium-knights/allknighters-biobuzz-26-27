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
    // Placeholder, tune on robot. Must stay positive or the maxAngle limit stops working;
    // if the turret turns away from the target, reverse aimServo instead.
    private static final double turretTurnSpeed = 0.2;
    private final DcMotor flywheel;
    private final CRServo aimServo;
    private double aimPos = CENTER_POS;
    private double angleSpeed = 60.0;
    private double maxAngle = 80.0;
    private double turretAngle = 0.0;
    private double lastPower = 0.0;
    private long lastTime = System.nanoTime();


    public Turret(HardwareMap hmap, String flywheelName, String aimServoName) {
        flywheel = hmap.get(DcMotor.class, flywheelName);
        aimServo = hmap.get(CRServo.class, "turretServo");// turretServo

        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        aimServo.setPower(0);
    }

    public void spinUp() {
        flywheel.setPower(SHOOT_POWER);
    }

    public void stop() {
        updateTurretAngle();
        aimServo.setPower(0);
        flywheel.setPower(0);
        lastPower = 0.0;
    }
    private void updateTurretAngle() {
        long currentTime = System.nanoTime();

        double deltaTime = (currentTime - lastTime) / 1e9;

        if (lastPower > 0) {
            turretAngle += angleSpeed * deltaTime;
        } else if (lastPower < 0) {
            turretAngle -= angleSpeed * deltaTime;
        }

        lastTime = currentTime;
    }


    /** Nudges the servo toward the target. tx is degrees from the Limelight; NaN (no target) is ignored. */
    public void aim(double tx) {
        updateTurretAngle();
        double power = 0.0;

        if (Double.isFinite(tx)) {
            if (Math.abs(tx) <= 1) {
                power = 0.0;
            } else if (tx < 0 && turretAngle > -maxAngle) {
                power = -turretTurnSpeed;

            } else if (tx > 0 && turretAngle < maxAngle) {
                power = turretTurnSpeed;
            }
        }
        aimServo.setPower(power);
        lastPower = power;
    }

    public double getTurretAngle() { return turretAngle; }

    public void resetAngleAtCenter() {
        aimServo.setPower(0);
        turretAngle = 0.0;
        lastPower = 0.0;
        lastTime = System.nanoTime();
    }
}
