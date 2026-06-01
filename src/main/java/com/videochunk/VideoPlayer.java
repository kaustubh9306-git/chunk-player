package com.videochunk;

import com.videochunk.ChunkManager.VideoChunk;
import javax.swing.Timer;

/**
 * VideoPlayer — Simulates video playback by consuming chunks from the buffer.
 *
 * Uses a Swing Timer to simulate playback ticks. Each tick represents
 * "playing" one chunk's worth of video data. Chunks are dequeued from the
 * BufferManager in FIFO order.
 *
 * Time Complexity:
 *   - Each playback tick: O(1) — dequeue from buffer.
 *   - Total playback: O(n) for n chunks.
 */
public class VideoPlayer {

    public enum State {
        STOPPED, PLAYING, PAUSED, BUFFERING, FINISHED
    }

    private static final int CHUNK_PLAYBACK_DURATION_MS = 500;

    // ── Dependencies ─────────────────────────────────────────────────
    private final BufferManager bufferManager;
    private final ChunkManager chunkManager;
    private final DownloadManager downloadManager;

    // ── Playback Timer ───────────────────────────────────────────────
    private Timer playbackTimer;
    private Timer bufferCheckTimer;

    // ── State ────────────────────────────────────────────────────────
    private volatile State state = State.STOPPED;
    private volatile int chunksPlayed = 0;
    private volatile double playbackProgress = 0.0;
    private volatile int currentPlayingChunk = -1;

    // ── Listener ─────────────────────────────────────────────────────
    public interface PlayerListener {
        void onPlayerUpdate(State state, int chunksPlayed, double progress,
                            int currentPlayingChunk);
    }

    private volatile PlayerListener listener;

    public VideoPlayer(ChunkManager chunkManager, BufferManager bufferManager,
                       DownloadManager downloadManager) {
        this.chunkManager = chunkManager;
        this.bufferManager = bufferManager;
        this.downloadManager = downloadManager;

        setupPlaybackTimer();
    }

    public void setPlayerListener(PlayerListener listener) {
        this.listener = listener;
    }

    private void setupPlaybackTimer() {
        playbackTimer = new Timer(CHUNK_PLAYBACK_DURATION_MS, e -> onPlaybackTick());
        playbackTimer.setRepeats(true);
    }

    /**
     * Called on each playback tick — dequeues and "plays" one chunk.
     */
    private void onPlaybackTick() {
        if (state != State.PLAYING) return;

        VideoChunk chunk = bufferManager.dequeue();

        if (chunk == null) {
            // Buffer empty
            if (chunksPlayed >= chunkManager.getTotalChunks()) {
                finish();
            } else if (downloadManager.getState() == DownloadManager.State.IDLE
                    && bufferManager.isEmpty()) {
                finish();
            } else {
                enterBufferingState();
            }
            return;
        }

        // "Play" the chunk
        chunk.setStatus(VideoChunk.Status.PLAYED);
        chunksPlayed++;
        currentPlayingChunk = chunk.getSequenceNumber();
        playbackProgress = (double) chunksPlayed / chunkManager.getTotalChunks();
        notifyListener();

        if (chunksPlayed >= chunkManager.getTotalChunks()) {
            finish();
        }
    }

    /**
     * Starts playback.
     */
    public void play() {
        if (state == State.FINISHED) {
            reset();
        }

        state = State.PLAYING;
        notifyListener();

        // Start downloading if not already running
        if (downloadManager.getState() == DownloadManager.State.IDLE ||
            downloadManager.getState() == DownloadManager.State.STOPPED) {
            downloadManager.start();
        } else if (downloadManager.getState() == DownloadManager.State.PAUSED) {
            downloadManager.resume();
        }

        // Wait briefly for initial buffer fill, then start playback
        Timer initialDelay = new Timer(800, e -> {
            if (bufferManager.size() > 0) {
                playbackTimer.start();
            } else {
                enterBufferingState();
            }
        });
        initialDelay.setRepeats(false);
        initialDelay.start();
    }

    public void pause() {
        if (state == State.PLAYING || state == State.BUFFERING) {
            playbackTimer.stop();
            if (bufferCheckTimer != null) bufferCheckTimer.stop();
            downloadManager.pause();
            state = State.PAUSED;
            notifyListener();
        }
    }

    public void stop() {
        playbackTimer.stop();
        if (bufferCheckTimer != null) bufferCheckTimer.stop();
        downloadManager.stop();
        state = State.STOPPED;
        notifyListener();
    }

    public void reset() {
        playbackTimer.stop();
        if (bufferCheckTimer != null) bufferCheckTimer.stop();
        downloadManager.reset();
        bufferManager.clear();
        chunkManager.resetAll();

        chunksPlayed = 0;
        playbackProgress = 0.0;
        currentPlayingChunk = -1;
        state = State.STOPPED;
        notifyListener();
    }

    private void enterBufferingState() {
        playbackTimer.stop();
        state = State.BUFFERING;
        notifyListener();

        // Poll for buffer recovery
        if (bufferCheckTimer != null) bufferCheckTimer.stop();
        bufferCheckTimer = new Timer(200, e -> {
            if (state != State.BUFFERING) {
                ((Timer) e.getSource()).stop();
                return;
            }

            if (bufferManager.size() >= bufferManager.getResumeThreshold()) {
                resumeFromBuffering();
                ((Timer) e.getSource()).stop();
            } else if (downloadManager.getState() == DownloadManager.State.IDLE
                    && bufferManager.isEmpty()
                    && chunksPlayed >= chunkManager.getTotalChunks()) {
                finish();
                ((Timer) e.getSource()).stop();
            } else if (downloadManager.getState() == DownloadManager.State.IDLE
                    && bufferManager.size() > 0) {
                resumeFromBuffering();
                ((Timer) e.getSource()).stop();
            }
        });
        bufferCheckTimer.setRepeats(true);
        bufferCheckTimer.start();
    }

    private void resumeFromBuffering() {
        state = State.PLAYING;
        bufferManager.setBuffering(false);
        notifyListener();
        playbackTimer.start();
    }

    private void finish() {
        playbackTimer.stop();
        if (bufferCheckTimer != null) bufferCheckTimer.stop();
        state = State.FINISHED;
        notifyListener();
    }

    private void notifyListener() {
        PlayerListener l = listener;
        if (l != null) {
            l.onPlayerUpdate(state, chunksPlayed, playbackProgress, currentPlayingChunk);
        }
    }

    // ── Getters ──────────────────────────────────────────────────────
    public State getState() { return state; }
    public int getChunksPlayed() { return chunksPlayed; }
    public double getPlaybackProgress() { return playbackProgress; }
    public int getCurrentPlayingChunk() { return currentPlayingChunk; }
}
