package org.firstinspires.ftc.teamcode.pedro;

import com.pedropathing.localization.Localizer;
import com.pedropathing.localization.MotionState;
import com.pedropathing.math.Pose;
import com.pedropathing.math.Velocity;
import com.pedropathing.revhub.localizers.PinpointConfig;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver.DeviceStatus;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.IMU;

import org.firstinspires.ftc.robotcore.external.matrices.VectorF;
import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.AngularVelocity;
import org.firstinspires.ftc.robotcore.external.navigation.Quaternion;
import org.firstinspires.ftc.teamcode.utilities.CONFIG;

/**
 * Tracks position from the two odometry pods (read through the Pinpoint) and the Control Hub's own IMU for heading.
 *
 * Why not the Pinpoint's heading: on 2026-12-13, while driving, it reported 4182 degrees of turning in 9 s when the
 * Control Hub measured 343. Auton fought those false turns and shook. Only the Pinpoint's raw pod counts are used here.
 *
 * Heading is measured as the turn since startup about the vertical axis, so it doesn't matter how the hub is mounted.
 */
public class HubHeadingLocalizer implements Localizer {
    private static final double TICKS_PER_INCH = 19.89436789 * 25.4; // goBILDA 4-bar pod
    private static final double MAX_STEP_SECONDS = 0.25; // a longer gap than this says nothing about current speed

    private final GoBildaPinpointDriver pinpoint;
    private final IMU imu;
    private final double xPodOffset; // inches the forward pod is left of the robot's center
    private final double yPodOffset; // inches the strafe pod is forward of the robot's center

    private Pose pose = Pose.zero();
    private MotionState motionState = MotionState.ofVelocity(pose, Velocity.zero());
    private Quaternion lastOrientation;
    private int lastXTicks, lastYTicks;
    private long lastNanos;

    /** Keep the robot still while this runs and for a second after. Takes the Pinpoint name, pod directions and offsets (inches) from config. */
    public HubHeadingLocalizer(HardwareMap map, PinpointConfig config) {
        pinpoint = map.get(GoBildaPinpointDriver.class, config.name.get());
        pinpoint.setEncoderDirections(config.xPodDirection.get(), config.yPodDirection.get());
        xPodOffset = config.xPodOffset.get();
        yPodOffset = config.yPodOffset.get();

        imu = map.get(IMU.class, CONFIG.IMU);
        // LOGO UP is required for the math below, even if the hub is really mounted another way.
        imu.initialize(new IMU.Parameters(new RevHubOrientationOnRobot(
                RevHubOrientationOnRobot.LogoFacingDirection.UP, RevHubOrientationOnRobot.UsbFacingDirection.FORWARD)));
        readSensorsAsStart();
    }

    @Override
    public void update() {
        pinpoint.update();
        long nanos = System.nanoTime();
        double seconds = (nanos - lastNanos) / 1e9;
        int xTicks = pinpoint.getEncoderX();
        int yTicks = pinpoint.getEncoderY();
        Quaternion orientation = imu.getRobotOrientationAsQuaternion();
        double turnRate = 0;
        double turn = 0;
        if (isValid(orientation)) {
            turnRate = verticalTurnRate(orientation, imu.getRobotAngularVelocity(AngleUnit.RADIANS));
            turn = turnBetween(lastOrientation, orientation);
            lastOrientation = orientation; // after a failed read, the next good one includes the missed turn
        }
        if (pinpoint.getDeviceStatus() == DeviceStatus.FAULT_BAD_READ) { // keep the old counts, the next good read catches up
            xTicks = lastXTicks;
            yTicks = lastYTicks;
        }

        // Turning also rolls the pods, because they aren't at the robot's center. Take that part out.
        double forward = (xTicks - lastXTicks) / TICKS_PER_INCH + xPodOffset * turn;
        double left = (yTicks - lastYTicks) / TICKS_PER_INCH - yPodOffset * turn;
        double middleHeading = pose.heading() + turn / 2;
        double dx = forward * Math.cos(middleHeading) - left * Math.sin(middleHeading);
        double dy = forward * Math.sin(middleHeading) + left * Math.cos(middleHeading);

        pose = new Pose(pose.x() + dx, pose.y() + dy, AngleUnit.normalizeRadians(pose.heading() + turn));
        boolean canMeasureSpeed = seconds > 0 && seconds < MAX_STEP_SECONDS;
        motionState = MotionState.ofVelocity(pose, canMeasureSpeed
                ? new Velocity(dx / seconds, dy / seconds, turnRate) : Velocity.zero());
        lastXTicks = xTicks;
        lastYTicks = yTicks;
        lastNanos = nanos;
    }

    /** Does nothing if the pods or the Control Hub's IMU aren't answering, so the caller can tell by checking pose(). */
    @Override
    public void setPose(Pose newPose) {
        readSensorsAsStart();
        if (!isWorking()) return;
        pose = newPose;
        motionState = MotionState.ofVelocity(newPose, Velocity.zero());
    }

    @Override
    public MotionState state() {
        return motionState;
    }

    @Override
    public void reset() {
        setPose(Pose.zero());
    }

    private boolean isWorking() {
        DeviceStatus status = pinpoint.getDeviceStatus();
        // a fault in the Pinpoint's own IMU doesn't matter, it isn't used
        boolean podsWork = status == DeviceStatus.READY || status == DeviceStatus.FAULT_IMU_RUNAWAY;
        return podsWork && isValid(lastOrientation);
    }

    private void readSensorsAsStart() {
        pinpoint.update();
        lastXTicks = pinpoint.getEncoderX();
        lastYTicks = pinpoint.getEncoderY();
        lastOrientation = imu.getRobotOrientationAsQuaternion();
        lastNanos = System.nanoTime();
    }

    /** The SDK returns an orientation without a time when it couldn't read the IMU. */
    private static boolean isValid(Quaternion q) {
        return q.acquisitionTime != 0;
    }

    /** Turn about the vertical axis from one orientation to another, in radians, counterclockwise positive. */
    static double turnBetween(Quaternion from, Quaternion to) {
        Quaternion change = to.multiply(from.inverse(), 0);
        return AngleUnit.normalizeRadians(2 * Math.atan2(change.z, change.w));
    }

    /** The part of the turning speed that is about the vertical axis, in radians per second, counterclockwise positive. */
    static double verticalTurnRate(Quaternion orientation, AngularVelocity v) {
        return orientation.applyToVector(new VectorF(v.xRotationRate, v.yRotationRate, v.zRotationRate)).get(2);
    }
}
