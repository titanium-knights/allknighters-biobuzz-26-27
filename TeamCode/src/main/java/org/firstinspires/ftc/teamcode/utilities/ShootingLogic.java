package org.firstinspires.ftc.teamcode.utilities;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.utilities.unused.MagazineBelt;
import org.firstinspires.ftc.teamcode.utilities.unused.OuttakeHood;

public class ShootingLogic {
    private final DcMotorEx shootMotor;
    private final Intake intake;
    public Flywheel flywheel;
    private final Telemetry tele;
    private final ElapsedTime timer = new ElapsedTime();
    int shotBallCount = 0;
    boolean isShooting = false;
    boolean typeIndividual = true;
    boolean servoRunning = false;
    boolean recharging = false;
    int servoPower = -1; //placeholder, describes the power of the servo
    int shootTime = -1; //placeholder, describes the amount of time the servo should run to shoot a ball
    public ShootingLogic(HardwareMap hMap, Telemetry tele, Intake intake){
        shootMotor = hMap.get(DcMotorEx.class, "shootMotor");
        flywheel = new Flywheel(shootMotor, tele);
        this.tele = tele;
        this.intake = intake;
    }
    public void shootIndividual(){
        shotBallCount = 0;
        isShooting = true;
        typeIndividual = true;
    }
    public void shootThree(){
        shotBallCount = 0;
        isShooting = true;
        typeIndividual = false;
    }

    public void update(){
        if (isShooting){
            int targetBalls = (typeIndividual)? 1:3;
            if (targetBalls == shotBallCount){
                isShooting = false;
            }
            if (recharging){
                updateCoolDown();
            }else if (!servoRunning && isShooting){
                engageServo();
            }else if (servoRunning){
                updateServo();
            }
        }
    }
    public void engageServo(){
        timer.reset();
        servoRunning = true;
        flywheel.setShooterOn(true);
        intake.startIntakeTurret();
    }
    public void updateServo(){
        if (timer.seconds()>=shootTime ){
            servoRunning = false;
            flywheel.setShooterOn(false);
            shotBallCount++;
            startCoolDown();
            intake.stopIntakeTurret();
        }
    }
    public void startCoolDown(){
        recharging = true;
    }
    public void updateCoolDown(){
        if (Math.abs(flywheel.getCurrentRPM() - 1700) < 75){
            recharging = false;
        }
    }
}
