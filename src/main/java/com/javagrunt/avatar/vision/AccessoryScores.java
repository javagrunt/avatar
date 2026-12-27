package com.javagrunt.avatar.vision;

/** Detector confidence that each accessory is worn, from 0 (absent) to 1 (certain). */
public record AccessoryScores(double glasses) {

    public static final AccessoryScores NONE = new AccessoryScores(0);
}
