package com.javagrunt.avatar.audio;

import java.util.ArrayList;
import java.util.List;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Line;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.TargetDataLine;

/** A selectable input. The id is the mixer name, which survives restarts better than an index. */
public record MicrophoneDevice(String id, String label) {

    public static final MicrophoneDevice SYSTEM_DEFAULT = new MicrophoneDevice("", "System default");
    public static final MicrophoneDevice NONE = new MicrophoneDevice("none", "None (mic off)");

    /** Lists inputs. This queries the OS, so call it off the JavaFX Application Thread. */
    public static List<MicrophoneDevice> list() {
        List<MicrophoneDevice> devices = new ArrayList<>(List.of(SYSTEM_DEFAULT, NONE));
        for (Mixer.Info info : AudioSystem.getMixerInfo()) {
            if (AudioSystem.getMixer(info).isLineSupported(new Line.Info(TargetDataLine.class))) {
                devices.add(new MicrophoneDevice(info.getName(), info.getName()));
            }
        }
        return devices.stream().distinct().toList();
    }

    @Override
    public String toString() {
        return label;
    }
}
