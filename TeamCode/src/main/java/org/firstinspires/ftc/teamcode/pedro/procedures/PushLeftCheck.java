package org.firstinspires.ftc.teamcode.pedro.procedures;

import com.pedropathing.localization.Localizer;
import com.pedropathing.math.Pose;
import com.pedropathing.tuning.autotune.Procedure;
import com.pedropathing.tuning.autotune.TuningOpMode;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.util.ElapsedTime;

import java.util.function.Function;

/** Shows the localizer's pose on the tuning page, for checking pod directions without a Driver Station. */
public class PushLeftCheck extends Procedure {
    static final double PUSH_SECONDS = 8.0;
    private final Function<HardwareMap, Localizer> localizerFunction;

    public PushLeftCheck(Function<HardwareMap, Localizer> localizerFunction) {
        super("Push Left Check", "Push the robot straight left by one tile; shows whether odometry reads it as +y.");
        this.localizerFunction = localizerFunction;
    }

    @Override
    public void run() throws InterruptedException {
        Pose pose = runOpMode(new TuningOpMode<Pose>("Push Left",
                "After you confirm, you have " + PUSH_SECONDS + " seconds: push the robot straight LEFT about 24 inches without turning it, then let go.", true) {
            @Override
            protected Pose runTuningOpMode() throws InterruptedException {
                Localizer localizer = localizerFunction.apply(hardwareMap);
                waitForStart();
                localizer.setPose(Pose.zero());
                ElapsedTime timer = new ElapsedTime();
                while (timer.seconds() < PUSH_SECONDS && !isStopRequested()) {
                    localizer.update();
                }
                return localizer.pose();
            }
        });
        result("x (should be near 0)", pose.x());
        result("y (should be near +24)", pose.y());
        result("heading (should be near 0)", pose.heading());
    }
}
