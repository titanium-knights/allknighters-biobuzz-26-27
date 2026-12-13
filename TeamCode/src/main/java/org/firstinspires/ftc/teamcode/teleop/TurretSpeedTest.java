package org.firstinspires.ftc.teamcode.teleop;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.utilities.CONFIG;
import org.firstinspires.ftc.teamcode.utilities.Limelight;

/**
 * Measures how fast the turret turns at each power, by watching a HIVE tag move in the camera.
 * Keep the robot still with the turret centered and pointing at the tags. It nudges right, then back left.
 */
@TeleOp(name = "Turret Speed Test", group = "test")
public class TurretSpeedTest extends LinearOpMode {
    private static final double[] POWERS = {0.06, 0.1, 0.15, 0.2, 0.3, 0.4, 0.6, 0.8, 1.0};
    private static final double TARGET_DEGREES = 10; // how far each nudge should go, so the tag stays in view
    private static final double MIN_SECONDS = 0.08;
    private static final double MAX_SECONDS = 0.4;
    private static final double SETTLE_SECONDS = 0.5; // let the turret stop and the camera catch up
    private static final double MOVED_DEGREES = 1.0;

    private Limelight limelight;
    private CRServo servo;
    private int tagId;
    private double reactionSeconds;

    @Override
    public void runOpMode() {
        limelight = new Limelight(hardwareMap, telemetry);
        servo = hardwareMap.get(CRServo.class, "turretServo");
        telemetry.setAutoClear(false);
        telemetry.addLine("Center the turret, point it at the HIVE tags, then press Play");
        telemetry.update();
        waitForStart();

        try {
            measureAll();
        } finally {
            servo.setPower(0);
            limelight.stop();
        }
        while (opModeIsActive()) sleep(50); // keep the results on screen
    }

    private void measureAll() {
        tagId = findCenterTag();
        if (tagId < 0) {
            show("NO TAGS SEEN. Point the camera at the HIVE and run this again.");
            return;
        }
        show("Using tag " + tagId + ". Power: degrees per second one way / the other way (reaction time)");

        double degreesPerSecondAtFull = 300; // first guess; updated from each measurement
        for (double power : POWERS) {
            double seconds = Math.max(MIN_SECONDS, Math.min(MAX_SECONDS, TARGET_DEGREES / (degreesPerSecondAtFull * power)));
            double there = nudge(power, seconds);
            double back = nudge(-power, seconds);
            if (!opModeIsActive()) return;
            if (Double.isNaN(there) || Double.isNaN(back)) {
                show("Lost the tag at power " + power + ". Stopped.");
                return;
            }
            show(String.format("%.2f:  %.0f / %.0f  (%.2f s)", power, there, back, reactionSeconds));
            double average = (Math.abs(there) + Math.abs(back)) / 2;
            degreesPerSecondAtFull = Math.max(degreesPerSecondAtFull, average / power);
        }
        show("DONE");
    }

    /** Turns at this power for this long. Returns the change in tx per second of power, or NaN if the tag was lost. */
    private double nudge(double power, double seconds) {
        double startTx = settledTx();
        reactionSeconds = Double.NaN;
        ElapsedTime timer = new ElapsedTime();
        servo.setPower(power);
        while (opModeIsActive() && timer.seconds() < SETTLE_SECONDS) {
            if (timer.seconds() >= seconds) servo.setPower(0);
            limelight.update();
            double tx = limelight.getTagTx(tagId);
            if (Double.isNaN(reactionSeconds) && Math.abs(tx - startTx) > MOVED_DEGREES) reactionSeconds = timer.seconds();
        }
        servo.setPower(0);
        return (settledTx() - startTx) / seconds;
    }

    /** Waits for the turret to stop, then averages a few readings. */
    private double settledTx() {
        ElapsedTime timer = new ElapsedTime();
        double sum = 0;
        int count = 0;
        while (opModeIsActive() && timer.seconds() < SETTLE_SECONDS) {
            limelight.update();
            double tx = limelight.getTagTx(tagId);
            if (timer.seconds() > SETTLE_SECONDS / 2 && !Double.isNaN(tx)) {
                sum += tx;
                count++;
            }
        }
        return count == 0 ? Double.NaN : sum / count;
    }

    private int findCenterTag() {
        ElapsedTime timer = new ElapsedTime();
        while (opModeIsActive() && timer.seconds() < 3) {
            limelight.update();
            int best = -1;
            double bestTx = Double.MAX_VALUE;
            int lastId = CONFIG.BLUE_TAG_GROUPS[1] + CONFIG.TAGS_PER_GROUP - 1;
            for (int id = CONFIG.RED_TAG_GROUPS[0]; id <= lastId; id++) {
                double tx = Math.abs(limelight.getTagTx(id));
                if (tx < bestTx) { // false when NaN
                    best = id;
                    bestTx = tx;
                }
            }
            if (best >= 0) return best;
        }
        return -1;
    }

    private void show(String line) {
        telemetry.addLine(line);
        telemetry.update();
    }
}
