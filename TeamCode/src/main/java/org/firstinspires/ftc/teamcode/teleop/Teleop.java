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

/**
 * Gamepad 1 (driver): sticks drive, hold A for dpad driving, hold B to reverse driving,
 *   right trigger = front intake on/off, hold left trigger = front intake backward.
 * Gamepad 2 (shooter): left/right bumper = flywheel set point -/+ 50 RPM, A = flywheel on/off,
 *   dpad left/right = turn turret by hand, X/Y = auto-aim at blue/red, dpad up = turret is centered now,
 *   hold right/left trigger = middle (back) intake servo in/out, hold dpad down = feed balls into the turret,
 *   left/right stick click = shoot one/three (placeholder).
 */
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
    private static final double RPM_STEP = 50;
    private boolean isAutoAiming = true; // dpad left/right turns this off, X or Y turns it back on
    private boolean isIntakeOn = false;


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
        limelight.update();
        pickAlliance();
        showStatus();
    }

    @Override
    public void start() {
        // forget buttons pressed during Init, so the intake or flywheel doesn't start by itself
        gamepad1.resetEdgeDetection();
        gamepad2.resetEdgeDetection();
    }

    @Override
    public void loop() {
        limelight.update();

        // gamepad 1
        drive();
        runFrontIntake();

        // gamepad 2
        runFlywheel();
        runTurret();
        runFeed();

        showStatus();
    }

    private void drive() {
        modifier = (gamepad1.b) ? -0.8 : 1.0;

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
    }

    /** One press of the right trigger turns the intake on, the next turns it off. The left trigger reverses it while held. */
    private void runFrontIntake() {
        if (gamepad1.rightTriggerWasPressed()) {
            isIntakeOn = !isIntakeOn;
        }
        if (gamepad1.left_trigger_pressed) {
            intake.setFront(-1);
        } else {
            intake.setFront(isIntakeOn ? 1 : 0);
        }
    }

    private void runFlywheel() {
        if (gamepad2.leftBumperWasPressed()) {
            flywheel.adjustTargetRPM(-RPM_STEP);
        }
        if (gamepad2.rightBumperWasPressed()) {
            flywheel.adjustTargetRPM(RPM_STEP);
        }
        if (gamepad2.aWasPressed()) {
            flywheel.setShooterOn(!flywheel.isShooterOn());
        }
        flywheel.update();
    }

    /** The turret aims by itself until dpad left/right is used, then stays where it's put until X or Y is pressed. */
    private void runTurret() {
        pickAlliance();
        if (gamepad2.dpad_left) {
            isAutoAiming = false;
            turret.turnByHand(-1);
        } else if (gamepad2.dpad_right) {
            isAutoAiming = false;
            turret.turnByHand(1);
        } else if (isAutoAiming && targetTags != null) {
            turret.aim(limelight.getGroupTx(targetTags));
        } else {
            turret.turnByHand(0);
        }
        if (gamepad2.dpad_up) {
            turret.resetAngleAtCenter(); // the angle is a guess that drifts: press while the turret points straight ahead
        }
    }

    /** X = aim at blue, Y = aim at red. Overrides the color from auton and turns auto-aim back on. Works during Init too. */
    private void pickAlliance() {
        if (gamepad2.x) {
            targetTags = CONFIG.BLUE_TAG_GROUPS;
        } else if (gamepad2.y) {
            targetTags = CONFIG.RED_TAG_GROUPS;
        }
        if (gamepad2.x || gamepad2.y) isAutoAiming = true;
    }

    private void runFeed() {
        if (gamepad2.left_trigger_pressed) {
            intake.setBack(-1);
            intake.startIntakeTurretReverse();
        } else if (gamepad2.right_trigger_pressed) {
            intake.setBack(1);
            intake.startIntakeTurret();
        } else if (gamepad2.dpad_up) {
            intake.startIntakeTurret();
        }else if(gamepad2.dpad_down) {
            intake.startIntakeTurretReverse();
        } else if(gamepad2.b){
            intake.setBack(1);
        } else if (gamepad2.x){
            intake.setBack(-1);
        } else {
            intake.stopIntakeTurret();
            intake.setBack(0);
        }


        //Shooting logic (the buttons are placeholders)
        if (gamepad2.leftStickButtonWasPressed()) {
            shootingLogic.shootIndividual();
        } else if (gamepad2.rightStickButtonWasPressed()) {
            shootingLogic.shootThree();
        }
        shootingLogic.update();
    }

    private void showStatus() {
        Telemetry screen = super.telemetry; // this class has its own telemetry field, which is never set
        screen.addData("RPM set point", "%.0f", flywheel.getTargetRPM());
        screen.addData("RPM actual (encoder)", "%.0f", flywheel.getCurrentRPM());
        screen.addData("Flywheel", flywheel.isShooterOn() ? "ON" : "off");
        screen.addData("Intake", isIntakeOn ? "ON" : "off");

        String aim = targetTags == null ? "NOTHING: gamepad 2 X for blue, Y for red"
                : targetTags == CONFIG.BLUE_TAG_GROUPS ? "BLUE" : "RED";
        screen.addData("Turret aims at", isAutoAiming ? aim : "manual (dpad). X for blue, Y for red");
        if (targetTags != null) {
            double tagDegrees = limelight.getGroupTx(targetTags);
            screen.addData("Tags", Double.isNaN(tagDegrees) ? "NOT SEEN" : String.format("seen, %.1f deg off", tagDegrees));
        }
        screen.addData("Turret", "power %.2f, guessed angle %.0f%s",
                turret.getPower(), turret.getTurretAngle(), turret.isAtLimit() ? " AT LIMIT" : "");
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
