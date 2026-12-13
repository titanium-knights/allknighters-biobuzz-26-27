package org.firstinspires.ftc.teamcode.teleop;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.auton.BaseAuton;
import org.firstinspires.ftc.teamcode.utilities.CONFIG;
import org.firstinspires.ftc.teamcode.utilities.Flywheel;
import org.firstinspires.ftc.teamcode.utilities.Intake;
import org.firstinspires.ftc.teamcode.utilities.Limelight;
import org.firstinspires.ftc.teamcode.utilities.OurColorSensor;
import org.firstinspires.ftc.teamcode.utilities.ShootingLogic;
import org.firstinspires.ftc.teamcode.utilities.SubsystemManager;
import org.firstinspires.ftc.teamcode.utilities.Turret;

//Wifi Password: FTCTitaniumA15887!

@TeleOp(name = "TeleOp")
public class Teleop extends OpMode {
    private SubsystemManager subsystemManager;
    private Telemetry telemetry;
    private double modifier;
    private Intake intake;
    private ShootingLogic shootingLogic;
    private Flywheel flywheel;
    private Limelight limelight;
    private Turret turret;
    private int[] targetTags; // the alliance's HIVE tags to aim at; starts as the last auton's alliance, null if none was run
    private boolean lastLeftBumper;
    private boolean lastRightBumper;
    private boolean lastFlapButton;
    private boolean pollenFlapSelected;
    private static final double FULL_TURN_DEGREES = 90; // any angle past turn()'s deadband turns at full turret speed


    @Override
    public void init() {
        //archived: DNE subsystemManager = new SubsystemManager(hardwareMap, telemetry);

        subsystemManager = new SubsystemManager(hardwareMap, telemetry);
        modifier = 1.0;
        intake = subsystemManager.intake;
        shootingLogic = subsystemManager.shootingLogic;
        limelight = subsystemManager.limeLight;
        flywheel = shootingLogic.flywheel;
        turret = new Turret(hardwareMap, CONFIG.POLLEN_FLYWHEEL, CONFIG.POLLEN_AIM_SERVO);
        targetTags = BaseAuton.lastAllianceTags;
    }

    @Override
    public void init_loop() {
        pickAlliance();
    }

    /** Overrides the color from auton: X = blue, Y = red. Works during Init and while driving, and is remembered until the other is pressed. */
    private void pickAlliance() {
        if (gamepad1.x) {
            targetTags = CONFIG.BLUE_TAG_GROUPS;
        } else if (gamepad1.y) {
            targetTags = CONFIG.RED_TAG_GROUPS;
        }
        // super: this class has its own telemetry field, which is never set
        super.telemetry.addData("Turret aims at", targetTags == null ? "NOTHING: press X for blue, Y for red"
                : targetTags == CONFIG.BLUE_TAG_GROUPS ? "BLUE" : "RED");
    }

    @Override
    public void loop() {
        modifier = (gamepad1.b) ? -0.8 : 1.0;

        //update limelight & turret
        limelight.update();

        // chassis
        if (!gamepad1.a) {
            subsystemManager.drive.move(
                    gamepad1.left_stick_x * modifier,
                    -gamepad1.left_stick_y * modifier, // negated bc y value is opposite on the stick
                    gamepad1.right_stick_x);
        } else {
            double xDpadDir = 0;
            if (gamepad1.dpad_left) { xDpadDir--; }
            if (gamepad1.dpad_right) { xDpadDir++; }
            xDpadDir *= modifier;

            double yDpadDir = 0;
            if (gamepad1.dpad_up) { yDpadDir++; }
            if (gamepad1.dpad_down) { yDpadDir--; }
            yDpadDir *= modifier;

            subsystemManager.drive.move(
                    xDpadDir, yDpadDir, gamepad1.right_stick_x * 0.8
            );
        }

        if (!flywheel.isShooterOn() && gamepad1.right_bumper ){
            flywheel.setShooterOn(true);
        } else if (flywheel.isShooterOn() && gamepad1.left_bumper){
            flywheel.setShooterOn(false);
        }

        // The turret always aims by itself, and stays still if it can't see the tags.
        // dpad left/right turns it by hand, up to its maxAngle from where it was at Init (while A is held, the dpad drives).
        pickAlliance();
        if (!gamepad1.a && gamepad1.dpad_left) {
            turret.turn(-FULL_TURN_DEGREES);
        } else if (!gamepad1.a && gamepad1.dpad_right) {
            turret.turn(FULL_TURN_DEGREES);
        } else if (targetTags != null) {
            turret.aim(limelight.getGroupTx(targetTags));
        } else {
            turret.turn(0); // stop
        }

        // magazine servos and intake

        if (gamepad1.right_trigger > 0.5) {
            intake.run();
        } else if (gamepad1.left_trigger > 0.5) {
            intake.outtake();
        } else {
            intake.stopIntake();
        }

        if (gamepad1.dpad_down){
            intake.intakeToTurret.setPower(-1);
        } else {
            intake.intakeToTurret.setPower(0);
        }

        //Shooting logic (the buttons are placeholders)
        if (gamepad1.aWasPressed()){
            shootingLogic.shootIndividual();
        } else if (gamepad1.bWasPressed()){
            shootingLogic.shootThree();
        }
        flywheel.update();
        shootingLogic.update();
    }

    @Override
    public void stop() {
        if (subsystemManager != null) {
            subsystemManager.drive.stop();
            subsystemManager.intake.stopIntake();
            flywheel.setShooterOn(false);
            turret.stop();
        }
    }
}
