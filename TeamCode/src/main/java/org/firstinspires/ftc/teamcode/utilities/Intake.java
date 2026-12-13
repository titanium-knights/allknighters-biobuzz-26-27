package org.firstinspires.ftc.teamcode.utilities;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.HardwareMap;

public class Intake {
    public DcMotor frontIntakeMotor;
    public CRServo backIntakeServo;
    public CRServo intakeToTurret;

    double power = -1.0; // full power, negative pulls balls in
    public Intake(HardwareMap hmap){
        frontIntakeMotor = hmap.get(DcMotor.class, "FrontIntakeMotor");
        frontIntakeMotor.setDirection(DcMotor.Direction.REVERSE); // it pushed balls out when told to pull them in
        backIntakeServo = hmap.get(CRServo.class, "BackIntakeServo");
        intakeToTurret = hmap.get(CRServo.class, "TurretIntake");
    }

    public void stopIntake(){ // sets power to 0 - everything stops
        frontIntakeMotor.setPower(0);
        backIntakeServo.setPower(0);
    }

    public void startIntakeTurret(){
        intakeToTurret.setPower(power);
    }
    public void startIntakeTurretReverse(){intakeToTurret.setPower(-power);}

    public void stopIntakeTurret(){
        intakeToTurret.setPower(0);
    }

    public void startOuttakeTurret(){
        intakeToTurret.setPower(-power);
    }

    /** Front intake only: 1 = in, -1 = out, 0 = stop. */
    public void setFront(int direction) {
        frontIntakeMotor.setPower(power * direction);
    }

    /** The servo between the front intake and the turret only: 1 = in, -1 = out, 0 = stop. */
    public void setBack(int direction) {
        backIntakeServo.setPower(-1 * power * direction);
    }

    public void run() {
        frontIntakeMotor.setPower(power);
        backIntakeServo.setPower(power);
    }

    public void outtake() {
        frontIntakeMotor.setPower(-power);
        backIntakeServo.setPower(-power);
    }
}
