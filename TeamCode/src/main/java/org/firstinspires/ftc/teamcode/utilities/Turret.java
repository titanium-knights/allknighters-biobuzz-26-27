package org.firstinspires.ftc.teamcode.utilities;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;

/** One turret: an independent flywheel plus an aim servo. */
public class Turret {
    private static final double CENTER_POS = 0.5;
    private static final double AIM_GAIN = 0.005; // servo units per degree of tx; tune on robot
    private static final double SHOOT_POWER = 1.0; // placeholder, tune on robot
    private static final double offset = -1; //placeholder
    // Placeholder, tune on robot. Must stay positive or the maxAngle limit stops working;
    // if the turret turns away from the target, change aimServo's direction instead.
    private static final double turretTurnSpeed = 0.4; // if you change this, scale angleSpeed and SLOW_DOWN_DEGREES with it
    // Slows down near the target so it doesn't swing past it before the camera catches up. Tune on robot:
    // still wobbles = raise SLOW_DOWN_DEGREES; stops before reaching the target = raise MIN_TURN_SPEED.
    private static final double SLOW_DOWN_DEGREES = 30;
    // Must really move the turret: the angle is guessed from time, so if it stalls the guess runs off to maxAngle.
    private static final double MIN_TURN_SPEED = 0.13;
    private static final double AIM_TOLERANCE_DEGREES = 3;
    // Tags lost this far off center most likely left the side of the picture, so keep turning after them for a while.
    private static final double LOST_AT_EDGE_DEGREES = 15;
    private static final double CHASE_SECONDS = 1.5;
    private final DcMotor flywheel;
    private final CRServo aimServo;
    private double aimPos = CENTER_POS;
    private double angleSpeed = 120.0; // degrees per second at turretTurnSpeed; a guess, measure on robot
    private double maxAngle = 80.0;
    private double turretAngle = 0.0;
    private double lastPower = 0.0;
    private long lastTime = System.nanoTime();
    private double lastSeenDegrees = 0.0;
    private long lastSeenTime = 0;


    public Turret(HardwareMap hmap, String flywheelName, String aimServoName) {
        flywheel = hmap.get(DcMotor.class, flywheelName);
        aimServo = hmap.get(CRServo.class, "turretServo");// turretServo

        flywheel.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
        aimServo.setDirection(DcMotorSimple.Direction.REVERSE); // so positive power turns the way dpad right should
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

        turretAngle += angleSpeed * (lastPower / turretTurnSpeed) * deltaTime; // angleSpeed is the speed at turretTurnSpeed

        lastTime = currentTime;
    }


    /**
     * Nudges the servo toward the target. tx is degrees from the Limelight, NaN if there is no target.
     * Negated because tx goes up when the turret turns the same way as dpad right, checked on the robot 2026-12-12.
     * Check again if the camera's orientation setting or aimServo's direction changes.
     */
    public void aim(double tx) {
        if (Double.isFinite(tx)) {
            lastSeenDegrees = -tx;
            lastSeenTime = System.nanoTime();
            turn(-tx);
            return;
        }
        boolean leftThePicture = Math.abs(lastSeenDegrees) > LOST_AT_EDGE_DEGREES
                && (System.nanoTime() - lastSeenTime) / 1e9 < CHASE_SECONDS;
        turn(leftThePicture ? lastSeenDegrees : 0);
    }

    /** Turns toward the sign of degrees (positive = dpad right) until maxAngle. Slows down near 0; stops within AIM_TOLERANCE_DEGREES of it, or if NaN. */
    public void turn(double degrees) {
        updateTurretAngle();
        double power = 0.0;

        if (Double.isFinite(degrees)) {
            double speed = Math.max(MIN_TURN_SPEED,
                    turretTurnSpeed * Math.min(1.0, Math.abs(degrees) / SLOW_DOWN_DEGREES));
            if (Math.abs(degrees) <= AIM_TOLERANCE_DEGREES) {
                power = 0.0;
            } else if (degrees < 0 && turretAngle > -maxAngle) {
                power = -speed;
            } else if (degrees > 0 && turretAngle < maxAngle) {
                power = speed;
            }
        }
        aimServo.setPower(power);
        lastPower = power;
    }

    /**
     * Turns by hand at turretTurnSpeed: 1 = dpad right, -1 = dpad left, 0 = stop.
     * Ignores maxAngle, because the angle is only a guess and could block the driver. The driver must watch the wires.
     */
    public void turnByHand(int direction) {
        updateTurretAngle();
        lastPower = direction * turretTurnSpeed;
        aimServo.setPower(lastPower);
    }

    public double getTurretAngle() { return turretAngle; }

    public boolean isAtLimit() { return Math.abs(turretAngle) >= maxAngle; }

    public double getPower() { return lastPower; }

    public void resetAngleAtCenter() {
        aimServo.setPower(0);
        turretAngle = 0.0;
        lastPower = 0.0;
        lastTime = System.nanoTime();
    }
}
