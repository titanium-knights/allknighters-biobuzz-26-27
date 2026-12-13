package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.controllers.Controller;
import com.pedropathing.follower.Follower;
import com.pedropathing.localization.Localizer;
import com.pedropathing.math.Matrix;
import com.pedropathing.math.Vector2D;
import com.pedropathing.revhub.drivetrains.Mecanum;
import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.pedropathing.revhub.localizers.PinpointConfig;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.HardwareMap;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.teamcode.utilities.CONFIG;

public class Constants {

    public static MecanumConfig drivetrainConfig = new MecanumConfig(c -> {
        c.frontLeftName.set(CONFIG.FRONT_LEFT);
        c.frontRightName.set(CONFIG.FRONT_RIGHT);
        c.backLeftName.set(CONFIG.BACK_LEFT);
        c.backRightName.set(CONFIG.BACK_RIGHT);
        c.frontLeftDirection.set(CONFIG.FL_DIRECTION);
        c.frontRightDirection.set(CONFIG.FR_DIRECTION);
        c.backLeftDirection.set(CONFIG.BL_DIRECTION);
        c.backRightDirection.set(CONFIG.BR_DIRECTION);
    });

    // From the Pinpoint Tuner. Re-run it if the pods are moved.
    public static PinpointConfig pinpointConfig = new PinpointConfig(c -> {
        c.name.set(CONFIG.PINPOINT);
        c.podType.set(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
        c.xPodOffset.set(-3.089297737662248);
        c.yPodOffset.set(-7.128120482437255); // Pinpoint Tuner value, measured with yPodDirection FORWARD
        c.xPodDirection.set(GoBildaPinpointDriver.EncoderDirection.FORWARD);
        c.yPodDirection.set(GoBildaPinpointDriver.EncoderDirection.FORWARD); // 2026-11-30 Push Left Check: REVERSED read y=-25.4 for a 24in push left; Pedro wants +y = left
        c.globalDistanceUnit.set(DistanceUnit.INCH);
        c.offsetUnits.set(DistanceUnit.INCH);
    });

    // From the Foresight Tuner (2026-11-30, rerun after the y pod fix). Re-run it if weight, wheels or motors change.
    public static ForesightConfig foresightConfig = new ForesightConfig(c -> {
        Controller primaryTranslationalForward = Controller.proportional(0.3663345371064414);
        Controller secondaryTranslationalForward = Controller.proportional(0.13535082282171867);
        Controller primaryTranslationalLateral = Controller.proportional(0.3982470012281489);
        Controller secondaryTranslationalLateral = Controller.proportional(0.14714162559794355);

        c.forwardTranslational.set(Controller.piecewise(secondaryTranslationalForward).put(2.5, primaryTranslationalForward));
        c.strafeTranslational.set(Controller.piecewise(secondaryTranslationalLateral).put(2.5, primaryTranslationalLateral));

        c.coast.set(Controller.proportionalFeedforward(0.021222456828302483));
        c.brake.set(Controller.proportionalFeedforward(0.01803908830405711));

        // Tuner said 171.9, then 33.9: its 1.2 s spin fit is too fragile; 171.9 made the robot jitter in place.
        // Hand-tuned: raise if it drifts off heading, lower if it wobbles.
        c.headingFeedback.set(Controller.proportional(2.0));
        c.headingBrakeCoefficients.set(Vector2D.cartesian(0.06680845919334852, 0.007309454656536531));

        c.linearBrakeCoefficients.set(Matrix.diag(0.0587759764071426, 0.008843881473152864));
        c.quadraticBrakeCoefficients.set(Matrix.diag(0.001889313880032775, 0.002929435443707966));

        c.maxAchievableForwardVelocity.set(52.422000793145706);
        c.maxAchievableStrafeVelocity.set(41.11315322234395);
        c.naturalForwardDeceleration.set(47.30391154468786);
        c.naturalStrafeDeceleration.set(77.072396904188);
    });

    /** The position tracker everything should use. The Pinpoint's own heading is wrong while driving, see HubHeadingLocalizer. */
    public static Localizer createLocalizer(HardwareMap h) {
        return new HubHeadingLocalizer(h, pinpointConfig);
    }

    public static Follower create(HardwareMap h) {
        Mecanum drivetrain = new Mecanum(h, drivetrainConfig);
        Localizer localizer = createLocalizer(h);
        Foresight foresight = new Foresight(foresightConfig);
        return new Follower(localizer, drivetrain, foresight);
    }
}
