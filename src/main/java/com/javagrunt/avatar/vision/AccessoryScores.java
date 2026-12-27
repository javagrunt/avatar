package com.javagrunt.avatar.vision;

/** Detector confidence for each accessory, from 0 (absent) to 1 (certain). */
public record AccessoryScores(double glasses, double hat, double headphones) {

    public static final AccessoryScores NONE = new AccessoryScores(0, 0, 0);
}
