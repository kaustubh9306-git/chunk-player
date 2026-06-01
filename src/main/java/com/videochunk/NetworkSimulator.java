package com.videochunk;

import java.util.Random;

/**
 * NetworkSimulator — Simulates variable network conditions for chunk downloading.
 *
 * Three speed tiers are provided, each with a randomized delay range to mimic
 * real-world network jitter. The speed can be changed at any time (even mid-stream),
 * and the next download will use the new speed tier immediately.
 *
 * Time Complexity: O(1) for all operations.
 * Space Complexity: O(1).
 */
public class NetworkSimulator {

    /**
     * Enumeration of available network speed tiers.
     */
    public enum Speed {
        SLOW("Slow (1.5–2.5s)", 1500, 2500),
        MEDIUM("Medium (0.5–1.0s)", 500, 1000),
        FAST("Fast (0.1–0.3s)", 100, 300);

        private final String displayName;
        private final int minDelayMs;
        private final int maxDelayMs;

        Speed(String displayName, int minDelayMs, int maxDelayMs) {
            this.displayName = displayName;
            this.minDelayMs = minDelayMs;
            this.maxDelayMs = maxDelayMs;
        }

        public String getDisplayName() { return displayName; }
        public int getMinDelayMs() { return minDelayMs; }
        public int getMaxDelayMs() { return maxDelayMs; }

        @Override
        public String toString() { return displayName; }
    }

    private volatile Speed currentSpeed = Speed.MEDIUM;
    private final Random random = new Random();

    // Listener interface for speed change notifications
    public interface SpeedChangeListener {
        void onSpeedChanged(Speed newSpeed);
    }

    private SpeedChangeListener listener;

    public NetworkSimulator() {}

    public Speed getSpeed() {
        return currentSpeed;
    }

    public void setSpeed(Speed speed) {
        this.currentSpeed = speed;
        if (listener != null) {
            listener.onSpeedChanged(speed);
        }
    }

    public void setSpeedChangeListener(SpeedChangeListener listener) {
        this.listener = listener;
    }

    /**
     * Simulates the network delay for downloading a single chunk.
     *
     * @throws InterruptedException if the thread is interrupted during sleep
     */
    public void simulateNetworkDelay() throws InterruptedException {
        Speed speed = currentSpeed;
        int delay = speed.getMinDelayMs() +
                random.nextInt(speed.getMaxDelayMs() - speed.getMinDelayMs() + 1);
        Thread.sleep(delay);
    }

    public int getAverageDelayMs() {
        Speed speed = currentSpeed;
        return (speed.getMinDelayMs() + speed.getMaxDelayMs()) / 2;
    }
}
