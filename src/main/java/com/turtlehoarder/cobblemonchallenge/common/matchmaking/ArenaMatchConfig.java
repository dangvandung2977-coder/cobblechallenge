/*
 * Decompiled with CFR 0.152.
 */
package com.turtlehoarder.cobblemonchallenge.common.matchmaking;

public class ArenaMatchConfig {
    private boolean enabled = true;
    private int countdownSeconds = 5;
    private ArenaPosition positionOne;
    private ArenaPosition positionTwo;
    private boolean lockPlayers = true;
    private String thirdPersonOnCommand = "camera %player% set minecraft:third_person_back";
    private String thirdPersonOffCommand = "camera %player% clear";

    public static ArenaMatchConfig defaultConfig() {
        return new ArenaMatchConfig();
    }

    public boolean isConfigured() {
        return this.positionOne != null && this.positionTwo != null && this.positionOne.isValid() && this.positionTwo.isValid();
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public int getCountdownSeconds() {
        return this.countdownSeconds;
    }

    public ArenaPosition getPositionOne() {
        return this.positionOne;
    }

    public ArenaPosition getPositionTwo() {
        return this.positionTwo;
    }

    public void setPositionOne(ArenaPosition positionOne) {
        this.positionOne = positionOne;
    }

    public void setPositionTwo(ArenaPosition positionTwo) {
        this.positionTwo = positionTwo;
    }

    public boolean shouldLockPlayers() {
        return this.lockPlayers;
    }

    public String getThirdPersonOnCommand() {
        return this.thirdPersonOnCommand;
    }

    public String getThirdPersonOffCommand() {
        return this.thirdPersonOffCommand;
    }

    public static class ArenaPosition {
        private String dimension;
        private double x;
        private double y;
        private double z;
        private float yaw;
        private float pitch;

        public ArenaPosition() {
        }

        public ArenaPosition(String dimension, double x, double y, double z, float yaw, float pitch) {
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
        }

        public boolean isValid() {
            return this.dimension != null && !this.dimension.isBlank();
        }

        public String getDimension() {
            return this.dimension;
        }

        public double getX() {
            return this.x;
        }

        public double getY() {
            return this.y;
        }

        public double getZ() {
            return this.z;
        }

        public float getYaw() {
            return this.yaw;
        }

        public float getPitch() {
            return this.pitch;
        }
    }
}

