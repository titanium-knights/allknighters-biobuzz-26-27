package org.firstinspires.ftc.teamcode.auton;

import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.Constants;
import org.firstinspires.ftc.teamcode.utilities.CONFIG;
import org.firstinspires.ftc.teamcode.utilities.Flywheel;
import org.firstinspires.ftc.teamcode.utilities.Intake;
import org.firstinspires.ftc.teamcode.utilities.Limelight;
import org.firstinspires.ftc.teamcode.utilities.Turret;

/**
 * Shared auton: start, leave, [shoot from the corner], park. The eight OpModes in Autons only
 * choose the StartConfig and whether to shoot.
 */
public abstract class BaseAuton extends LinearOpMode {
    // Shooting is timed, not counted: it keeps feeding until the time is up.
    private static final double SHOOT_SECONDS = 8.0; // placeholder: time to empty the 4 pre-loaded pollen
    private static final long PINPOINT_CALIBRATION_MS = 1000; // keep the robot still during this
    private static final double SET_POSE_TIMEOUT_SECONDS = 1.0;
    private static final double SET_POSE_TOLERANCE_INCHES = 1.0;
    private static final double MAX_SPIN_UP_SECONDS = 3.0; // feed anyway after this, in case the flywheel never settles on its target

    /** HIVE tags of the last auton's alliance, so TeleOp knows which color to aim at. Null until an auton is run after the robot starts. */
    public static int[] lastAllianceTags;

    private final StartConfig config;
    private final boolean shouldShoot;

    // Only set when shouldShoot, so the park autons run without any shooter hardware.
    private Turret pollenTurret;
    private Limelight limelight;
    private Intake intake;
    private Flywheel flywheel;

    protected BaseAuton(StartConfig config, boolean shouldShoot) {
        this.config = config;
        this.shouldShoot = shouldShoot;
    }

    @Override
    public void runOpMode() {
        lastAllianceTags = config.alliance == Alliance.RED ? CONFIG.RED_TAG_GROUPS : CONFIG.BLUE_TAG_GROUPS;
        Follower follower = Constants.create(hardwareMap);
        Pose startPose = PoseFactory.degrees().of(config.start[0], config.start[1], config.startHeadingDeg);
        if (shouldShoot) initShooter();
        Parking nav = new Parking(this, follower);

        telemetry.addLine("Calibrating odometry, don't move the robot");
        telemetry.update();
        sleep(PINPOINT_CALIBRATION_MS);

        telemetry.addData("Auton", "%s, %s", config, shouldShoot ? "leave+shoot+park" : "leave+park");
        telemetry.addLine("Ready");
        telemetry.update();
        waitForStart();

        if (!setStartPose(follower, startPose)) {
            telemetry.addLine("ODOMETRY ERROR: not driving. Check the Pinpoint cable and the odometry pod cables, then restart the robot.");
            telemetry.update();
            while (opModeIsActive()) sleep(50); // keep the message on screen
            return;
        }

        try {
            boolean ok = nav.driveTo("Leave", config.leave, config.startHeadingDeg);
            if (ok && shouldShoot) {
                ok = nav.driveTo("Shoot spot", config.shoot, config.shootHeadingDeg);
                if (ok) shoot(follower);
            }
            if (ok) nav.park(config.alliance);
        } finally {
            if (shouldShoot) {
                stopShooter();
                limelight.stop();
            }
        }
    }

    /** Sets the pose after Start, since one set while the Pinpoint is calibrating can be lost. Returns false if it never takes. */
    private boolean setStartPose(Follower follower, Pose startPose) {
        ElapsedTime timer = new ElapsedTime();
        while (opModeIsActive() && timer.seconds() < SET_POSE_TIMEOUT_SECONDS) {
            follower.setPose(startPose);
            sleep(20); // give the Pinpoint time to apply it before reading it back
            follower.update();
            if (follower.pose().distance(startPose) < SET_POSE_TOLERANCE_INCHES) return true;
        }
        return false;
    }

    private void initShooter() {
        pollenTurret = new Turret(hardwareMap, CONFIG.POLLEN_FLYWHEEL, CONFIG.POLLEN_AIM_SERVO);
        limelight = new Limelight(hardwareMap, telemetry);
        intake = new Intake(hardwareMap);
        flywheel = new Flywheel(hardwareMap.get(DcMotorEx.class, CONFIG.POLLEN_FLYWHEEL), telemetry);
    }

    private void shoot(Follower follower) {
        follower.hold(PoseFactory.degrees().of(config.shoot[0], config.shoot[1], config.shootHeadingDeg));
        ElapsedTime timer = new ElapsedTime();
        flywheel.setShooterOn(true);
        while (opModeIsActive() && timer.seconds() < SHOOT_SECONDS) {
            follower.update();
            limelight.update();
            pollenTurret.aim(limelight.getGroupTx(lastAllianceTags));
            flywheel.update();
            if (flywheel.isAtSpeed() || timer.seconds() > MAX_SPIN_UP_SECONDS) {
                intake.run(); // the feed servo alone is too weak to lift the balls
                intake.startIntakeTurret();
            } else {
                stopFeeding();
            }
            telemetry.addData("Flywheel RPM", "%.0f / %.0f",
                    flywheel.getCurrentRPM(), flywheel.getTargetRPM());
            telemetry.addData("Shooting", "%.1f / %.1f s", timer.seconds(), SHOOT_SECONDS);
            telemetry.update();
        }
        stopShooter();
    }

    private void stopFeeding() {
        intake.stopIntake();
        intake.stopIntakeTurret();
    }

    private void stopShooter() {
        flywheel.setShooterOn(false);
        stopFeeding();
        pollenTurret.stop(); // also cuts power to the flywheel motor, which it shares with flywheel
    }
}
