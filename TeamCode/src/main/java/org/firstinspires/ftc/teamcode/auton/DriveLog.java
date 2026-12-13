package org.firstinspires.ftc.teamcode.auton;

import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.math.Velocity;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.RobotLog;

import org.firstinspires.ftc.robotcore.internal.system.AppUtil;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;

/**
 * Records what auton measured and commanded every loop, for finding out why it drives badly.
 * Each run overwrites the last. Get it with: adb pull /sdcard/FIRST/auton-log.csv
 */
class DriveLog {
    private static final File FILE = new File(AppUtil.FIRST_FOLDER, "auton-log.csv");
    private static final String HEADER =
            "seconds,step,mode,x,y,headingDeg,velX,velY,turnDegPerSec,forward,strafe,turn,fl,fr,bl,br,volts\n";

    private final VoltageSensor battery;
    private final ElapsedTime timer = new ElapsedTime();
    private final StringBuilder rows = new StringBuilder(HEADER);
    private boolean isFirstSave = true;

    DriveLog(HardwareMap hardwareMap) {
        battery = hardwareMap.voltageSensor.iterator().next();
    }

    /** Call right after follower.update(). Only touches memory, so it doesn't slow the loop with file writes. */
    void record(String step, Follower follower) {
        Pose pose = follower.pose();
        Velocity velocity = follower.velocity();
        Map<String, Object> drive = follower.drivetrain.debug();
        rows.append(String.format(Locale.US, "%.4f,%s,%s,%.3f,%.3f,%.2f,%.2f,%.2f,%.1f",
                timer.seconds(), step, follower.mode(), pose.x(), pose.y(), Math.toDegrees(pose.heading()),
                velocity.vx, velocity.vy, Math.toDegrees(velocity.omega)));
        for (String key : new String[] {"forward", "strafe", "turn", "leftFrontWheelPower", "rightFrontWheelPower",
                "leftBackWheelPower", "rightBackWheelPower"}) {
            rows.append(',').append(drive.get(key));
        }
        rows.append(',').append(battery.getVoltage()).append('\n');
    }

    /** Writes the recorded rows to the file. A failure is logged and never stops the auton. */
    void save() {
        try (FileWriter writer = new FileWriter(FILE, !isFirstSave)) {
            writer.write(rows.toString());
            isFirstSave = false;
            rows.setLength(0);
        } catch (IOException e) {
            RobotLog.ee("DriveLog", e, "could not write " + FILE);
        }
    }
}
