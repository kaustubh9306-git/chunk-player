package com.videochunk;

import com.videochunk.ChunkManager.VideoChunk;

/**
 * DownloadManager — Background thread that downloads video chunks and enqueues them into the buffer.
 *
 * Uses the Scheduler (greedy algorithm) to decide which chunk to download next,
 * and the NetworkSimulator to throttle download speed. Downloaded chunks are
 * placed into the BufferManager's queue.
 *
 * Threading: Runs on a dedicated daemon thread.
 *
 * Time Complexity: O(n log n) total for downloading n chunks
 *   (each getNextChunk() call is O(log n)).
 */
public class DownloadManager {

    public enum State {
        IDLE, RUNNING, PAUSED, STOPPED
    }

    // ── Dependencies ─────────────────────────────────────────────────
    private final Scheduler scheduler;
    private final BufferManager bufferManager;
    private final NetworkSimulator networkSimulator;
    private final ChunkManager chunkManager;

    // ── Thread Management ────────────────────────────────────────────
    private Thread downloadThread;
    private volatile State state = State.IDLE;
    private final Object pauseLock = new Object();

    // ── Statistics ───────────────────────────────────────────────────
    private volatile int chunksDownloaded = 0;
    private volatile int currentChunkSeq = -1;
    private volatile double downloadProgress = 0.0;

    // ── Listener ─────────────────────────────────────────────────────
    public interface DownloadListener {
        void onDownloadUpdate(int chunksDownloaded, int currentChunkSeq,
                              double progress, State state);
    }

    private volatile DownloadListener listener;

    public DownloadManager(ChunkManager chunkManager, BufferManager bufferManager,
                           Scheduler scheduler, NetworkSimulator networkSimulator) {
        this.chunkManager = chunkManager;
        this.bufferManager = bufferManager;
        this.scheduler = scheduler;
        this.networkSimulator = networkSimulator;
    }

    public void setDownloadListener(DownloadListener listener) {
        this.listener = listener;
    }

    /**
     * Starts the background download thread.
     */
    public void start() {
        if (state == State.RUNNING) return;

        scheduler.reset();
        scheduler.addChunks(chunkManager.getAllChunks());

        state = State.RUNNING;
        notifyListener();

        downloadThread = new Thread(this::downloadLoop, "ChunkDownloader");
        downloadThread.setDaemon(true);
        downloadThread.start();
    }

    /**
     * Main download loop — runs on the background thread.
     */
    private void downloadLoop() {
        int downloaded = 0;
        int totalChunks = chunkManager.getTotalChunks();

        while (state == State.RUNNING && scheduler.hasNext()) {
            // Check for pause
            synchronized (pauseLock) {
                while (state == State.PAUSED) {
                    try {
                        pauseLock.wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }

            if (state == State.STOPPED) break;

            // Step 1: Greedy selection of next chunk — O(log n)
            VideoChunk chunk = scheduler.getNextChunk();
            if (chunk == null) break;

            chunk.setStatus(VideoChunk.Status.DOWNLOADING);
            currentChunkSeq = chunk.getSequenceNumber();
            notifyListener();

            try {
                // Step 2: Simulate network delay
                networkSimulator.simulateNetworkDelay();

                if (state == State.STOPPED) break;

                // Step 3: Enqueue into buffer
                bufferManager.enqueue(chunk);

                // Step 4: Update statistics
                downloaded++;
                chunksDownloaded = downloaded;
                downloadProgress = (double) downloaded / totalChunks;
                notifyListener();

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        // Download complete
        if (state != State.STOPPED) {
            state = State.IDLE;
            notifyListener();
        }
    }

    public void pause() {
        if (state == State.RUNNING) {
            state = State.PAUSED;
            notifyListener();
        }
    }

    public void resume() {
        if (state == State.PAUSED) {
            state = State.RUNNING;
            notifyListener();
            synchronized (pauseLock) {
                pauseLock.notifyAll();
            }
        }
    }

    public void stop() {
        state = State.STOPPED;
        notifyListener();
        synchronized (pauseLock) {
            pauseLock.notifyAll();
        }
        if (downloadThread != null) {
            downloadThread.interrupt();
        }
    }

    public void reset() {
        stop();
        scheduler.reset();
        chunksDownloaded = 0;
        currentChunkSeq = -1;
        downloadProgress = 0.0;
        state = State.IDLE;
        notifyListener();
    }

    private void notifyListener() {
        DownloadListener l = listener;
        if (l != null) {
            l.onDownloadUpdate(chunksDownloaded, currentChunkSeq, downloadProgress, state);
        }
    }

    // ── Getters ──────────────────────────────────────────────────────
    public State getState() { return state; }
    public int getChunksDownloaded() { return chunksDownloaded; }
    public int getCurrentChunkSeq() { return currentChunkSeq; }
    public double getDownloadProgress() { return downloadProgress; }
}
