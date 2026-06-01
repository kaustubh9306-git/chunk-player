package com.videochunk;

import com.videochunk.ChunkManager.VideoChunk;
import java.util.LinkedList;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.Condition;

/**
 * BufferManager — Queue-based buffer for video chunk streaming.
 *
 * Implements a bounded FIFO buffer using a LinkedList-backed Queue.
 * Thread-safe with ReentrantLock and condition variables.
 *
 * DAA Concepts:
 *   - Queue (FIFO): Chunks are enqueued at the tail and dequeued from the head.
 *   - All queue operations are O(1).
 *
 * Buffering Logic:
 *   - When buffer size drops to LOW_THRESHOLD, the system enters BUFFERING state.
 *   - When buffer size reaches RESUME_THRESHOLD, playback resumes.
 *
 * Time Complexity:  O(1) for enqueue, dequeue, peek, size.
 * Space Complexity: O(k) where k = maximum buffer capacity.
 */
public class BufferManager {

    public static final int DEFAULT_MAX_CAPACITY = 10;
    public static final int DEFAULT_LOW_THRESHOLD = 2;
    public static final int DEFAULT_RESUME_THRESHOLD = 4;

    // ── Internal Queue (LinkedList-backed FIFO) ──────────────────────
    private final LinkedList<VideoChunk> buffer = new LinkedList<>();

    // ── Configuration ────────────────────────────────────────────────
    private final int maxCapacity;
    private final int lowThreshold;
    private final int resumeThreshold;

    // ── Thread Safety ────────────────────────────────────────────────
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition notFull = lock.newCondition();

    // ── Statistics (volatile for cross-thread visibility) ────────────
    private volatile int totalEnqueued = 0;
    private volatile int totalDequeued = 0;
    private volatile int bufferingEvents = 0;
    private volatile boolean isBuffering = false;

    // ── Listener for UI updates ──────────────────────────────────────
    public interface BufferListener {
        void onBufferChanged(int bufferSize, int totalEnqueued, int totalDequeued,
                             boolean isBuffering, int bufferingEvents);
    }

    private volatile BufferListener listener;

    public BufferManager() {
        this(DEFAULT_MAX_CAPACITY, DEFAULT_LOW_THRESHOLD, DEFAULT_RESUME_THRESHOLD);
    }

    public BufferManager(int maxCapacity, int lowThreshold, int resumeThreshold) {
        this.maxCapacity = maxCapacity;
        this.lowThreshold = lowThreshold;
        this.resumeThreshold = resumeThreshold;
    }

    public void setBufferListener(BufferListener listener) {
        this.listener = listener;
    }

    /**
     * Enqueues a chunk into the buffer (FIFO tail).
     * Blocks if the buffer is full (bounded buffer pattern).
     * Time Complexity: O(1) amortized.
     */
    public void enqueue(VideoChunk chunk) throws InterruptedException {
        lock.lock();
        try {
            while (buffer.size() >= maxCapacity) {
                notFull.await();
            }

            buffer.addLast(chunk);
            chunk.setStatus(VideoChunk.Status.DOWNLOADED);
            totalEnqueued++;

            // Check if we've recovered from a buffering state
            if (isBuffering && buffer.size() >= resumeThreshold) {
                isBuffering = false;
            }

            notifyListener();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Dequeues the next chunk from the buffer (FIFO head).
     * Returns null if the buffer is empty (non-blocking).
     * Time Complexity: O(1).
     */
    public VideoChunk dequeue() {
        lock.lock();
        try {
            if (buffer.isEmpty()) {
                return null;
            }

            VideoChunk chunk = buffer.removeFirst();
            chunk.setStatus(VideoChunk.Status.PLAYING);
            totalDequeued++;

            // Check for low-buffer condition
            if (buffer.size() <= lowThreshold && !isBuffering) {
                isBuffering = true;
                bufferingEvents++;
            }

            notFull.signalAll();
            notifyListener();
            return chunk;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Peeks at the head of the buffer without removing it.
     */
    public VideoChunk peek() {
        lock.lock();
        try {
            return buffer.peekFirst();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Returns the current buffer size.
     */
    public int size() {
        lock.lock();
        try {
            return buffer.size();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Checks if the buffer is empty.
     */
    public boolean isEmpty() {
        lock.lock();
        try {
            return buffer.isEmpty();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Clears the buffer and resets all counters.
     */
    public void clear() {
        lock.lock();
        try {
            buffer.clear();
            totalEnqueued = 0;
            totalDequeued = 0;
            bufferingEvents = 0;
            isBuffering = false;
            notifyListener();
        } finally {
            lock.unlock();
        }
    }

    private void notifyListener() {
        BufferListener l = listener;
        if (l != null) {
            l.onBufferChanged(buffer.size(), totalEnqueued, totalDequeued,
                    isBuffering, bufferingEvents);
        }
    }

    // ── Getters ──────────────────────────────────────────────────────
    public int getMaxCapacity() { return maxCapacity; }
    public int getLowThreshold() { return lowThreshold; }
    public int getResumeThreshold() { return resumeThreshold; }
    public int getTotalEnqueued() { return totalEnqueued; }
    public int getTotalDequeued() { return totalDequeued; }
    public int getBufferingEvents() { return bufferingEvents; }
    public boolean isBuffering() { return isBuffering; }

    public void setBuffering(boolean buffering) {
        this.isBuffering = buffering;
    }
}
