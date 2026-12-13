package org.firstinspires.ftc.teamcode.teleop;

import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes.FiducialResult;
import com.qualcomm.hardware.limelightvision.LLStatus;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.utilities.CONFIG;

import java.util.List;

@TeleOp(name = "Limelight Test")
public class LimelightTest extends OpMode {
    private final ElapsedTime statusTimer = new ElapsedTime();
    private Limelight3A limelight;
    private LLStatus status;

    @Override
    public void init() {
        telemetry.setMsTransmissionInterval(100);
        limelight = hardwareMap.tryGet(Limelight3A.class, CONFIG.LIMELIGHT);
        if (limelight != null) {
            limelight.start();
        }
    }

    @Override
    public void init_loop() {
        loop();
    }

    @Override
    public void loop() {
        if (limelight == null) {
            telemetry.addData("Camera", "missing limelight", CONFIG.LIMELIGHT);
            return;
        }

        // isValid() is also false when no data arrives at all, so show which one it is
        telemetry.addData("Camera", limelight.isConnected() ? "Connected, sending data" : "NO DATA from the camera");
        LLResult result = limelight.getLatestResult();
        if (status == null || statusTimer.seconds() >= 1.0) {
            status = limelight.getStatus();
            statusTimer.reset();
        }
        if (status != null) {
            telemetry.addData("Pipeline", "%d (%s)", status.getPipelineIndex(), status.getPipelineType());
        }
        if (result == null) {
            telemetry.addData("Target", "Waiting for a result");
            return;
        }
        if (!result.isValid()) {
            telemetry.addData("Target", "None detected");
            return;
        }

        telemetry.addData("Target", "Detected");
        telemetry.addData("TX (horizontal)", "%.2f deg", result.getTx());
        telemetry.addData("TY (vertical)", "%.2f deg", result.getTy());
        telemetry.addData("Target area", "%.2f%%", result.getTa());

        List<FiducialResult> tags = result.getFiducialResults();
        telemetry.addData("AprilTags", tags.size());
        for (FiducialResult tag : tags) {
            int id = tag.getFiducialId();
            telemetry.addData("Tag " + id, "%s, %.1f deg", allianceOf(id), tag.getTargetXDegrees());
        }
    }

    private static String allianceOf(int id) {
        if (isInGroups(id, CONFIG.RED_TAG_GROUPS)) return "RED";
        if (isInGroups(id, CONFIG.BLUE_TAG_GROUPS)) return "BLUE";
        return "not a HIVE tag";
    }

    private static boolean isInGroups(int id, int[] groupFirstIds) {
        for (int firstId : groupFirstIds) {
            if (id >= firstId && id < firstId + CONFIG.TAGS_PER_GROUP) return true;
        }
        return false;
    }

    @Override
    public void stop() {
        if (limelight != null) {
            limelight.stop();
        }
    }
}
