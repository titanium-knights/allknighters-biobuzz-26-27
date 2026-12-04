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

        telemetry.addData("Camera", "Connected");
        LLResult result = limelight.getLatestResult();
        if (status == null || statusTimer.seconds() >= 1.0) {
            status = limelight.getStatus();
            statusTimer.reset();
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
        if (!tags.isEmpty()) {
            telemetry.addData("AprilTags", "%d detected, first ID %d", tags.size(), tags.get(0).getFiducialId());
        }
    }

    @Override
    public void stop() {
        if (limelight != null) {
            limelight.stop();
        }
    }
}
