package com.videochunk;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * ChunkManager — Splits a video file into fixed-size chunks and manages chunk metadata.
 *
 * DAA Concepts:
 *   - Binary Search: O(log n) lookup of a chunk by sequence number.
 *   - Linear Search: O(n) lookup of a chunk by byte offset (fallback).
 *
 * Time Complexity:
 *   - splitVideo(): O(n) where n = file size / chunk size
 *   - findChunkBySequence(): O(log n) via binary search
 *   - findChunkByOffset(): O(n) via linear search
 *
 * Space Complexity: O(n) for storing chunk metadata.
 */
public class ChunkManager {

    /** Default chunk size: 512 KB */
    public static final int DEFAULT_CHUNK_SIZE = 512 * 1024;

    /**
     * Represents a single video chunk with metadata.
     */
    public static class VideoChunk implements Comparable<VideoChunk> {
        private final int sequenceNumber;
        private final long byteOffset;
        private final int size;
        private final String sourceFile;
        private volatile Status status;

        public enum Status {
            PENDING,      // Not yet downloaded
            DOWNLOADING,  // Currently being downloaded
            DOWNLOADED,   // In buffer, ready for playback
            PLAYING,      // Currently being played
            PLAYED        // Already played
        }

        public VideoChunk(int sequenceNumber, long byteOffset, int size, String sourceFile) {
            this.sequenceNumber = sequenceNumber;
            this.byteOffset = byteOffset;
            this.size = size;
            this.sourceFile = sourceFile;
            this.status = Status.PENDING;
        }

        public int getSequenceNumber() { return sequenceNumber; }
        public long getByteOffset() { return byteOffset; }
        public int getSize() { return size; }
        public String getSourceFile() { return sourceFile; }

        public Status getStatus() { return status; }
        public void setStatus(Status status) { this.status = status; }

        /**
         * Reads this chunk's bytes from the source video file.
         *
         * @return byte array containing the chunk data
         * @throws IOException if reading fails
         */
        public byte[] readData() throws IOException {
            try (RandomAccessFile raf = new RandomAccessFile(sourceFile, "r")) {
                raf.seek(byteOffset);
                byte[] data = new byte[size];
                int bytesRead = raf.read(data);
                if (bytesRead < size) {
                    // Last chunk may be smaller
                    byte[] trimmed = new byte[bytesRead];
                    System.arraycopy(data, 0, trimmed, 0, bytesRead);
                    return trimmed;
                }
                return data;
            }
        }

        /**
         * Natural ordering by sequence number — used by PriorityQueue in Scheduler.
         */
        @Override
        public int compareTo(VideoChunk other) {
            return Integer.compare(this.sequenceNumber, other.sequenceNumber);
        }

        @Override
        public String toString() {
            return String.format("Chunk[seq=%d, offset=%d, size=%d, status=%s]",
                    sequenceNumber, byteOffset, size, status);
        }
    }

    // ── Instance Fields ──────────────────────────────────────────────
    private final List<VideoChunk> chunks = new ArrayList<>();
    private final int chunkSize;
    private String videoFilePath;
    private long totalFileSize;

    /**
     * Creates a ChunkManager with the default chunk size (512 KB).
     */
    public ChunkManager() {
        this(DEFAULT_CHUNK_SIZE);
    }

    /**
     * Creates a ChunkManager with a custom chunk size.
     *
     * @param chunkSize size of each chunk in bytes
     */
    public ChunkManager(int chunkSize) {
        this.chunkSize = chunkSize;
    }

    /**
     * Splits the given video file into chunks.
     * Each chunk stores its sequence number, byte offset, and size.
     * No actual file I/O is performed here — chunks read data on demand.
     *
     * Time Complexity: O(n) where n = totalChunks
     *
     * @param videoFilePath path to the video file
     * @return the number of chunks created
     * @throws IOException if the file cannot be read
     */
    public int splitVideo(String videoFilePath) throws IOException {
        this.videoFilePath = videoFilePath;
        this.chunks.clear();

        File file = new File(videoFilePath);
        if (!file.exists() || !file.isFile()) {
            throw new FileNotFoundException("Video file not found: " + videoFilePath);
        }

        this.totalFileSize = file.length();
        int totalChunks = (int) Math.ceil((double) totalFileSize / chunkSize);

        for (int i = 0; i < totalChunks; i++) {
            long offset = (long) i * chunkSize;
            int currentChunkSize = (int) Math.min(chunkSize, totalFileSize - offset);
            chunks.add(new VideoChunk(i, offset, currentChunkSize, videoFilePath));
        }

        return totalChunks;
    }

    /**
     * Binary Search — Finds a chunk by its sequence number in O(log n).
     *
     * Since chunks are stored in sequence order, binary search is applicable.
     *
     * @param sequenceNumber the sequence number to search for
     * @return the VideoChunk, or null if not found
     */
    public VideoChunk findChunkBySequence(int sequenceNumber) {
        int low = 0;
        int high = chunks.size() - 1;

        while (low <= high) {
            int mid = low + (high - low) / 2;
            int midSeq = chunks.get(mid).getSequenceNumber();

            if (midSeq == sequenceNumber) {
                return chunks.get(mid);
            } else if (midSeq < sequenceNumber) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return null; // Not found
    }

    /**
     * Linear Search — Finds a chunk by byte offset in O(n).
     * Used as a fallback when sequence number is unknown.
     *
     * @param offset the byte offset to search for
     * @return the VideoChunk, or null if not found
     */
    public VideoChunk findChunkByOffset(long offset) {
        for (VideoChunk chunk : chunks) {
            if (chunk.getByteOffset() == offset) {
                return chunk;
            }
        }
        return null;
    }

    /**
     * Returns all chunks whose status matches the given filter.
     *
     * @param status the status to filter by
     * @return list of matching chunks
     */
    public List<VideoChunk> getChunksByStatus(VideoChunk.Status status) {
        List<VideoChunk> result = new ArrayList<>();
        for (VideoChunk chunk : chunks) {
            if (chunk.getStatus() == status) {
                result.add(chunk);
            }
        }
        return result;
    }

    /**
     * Resets all chunks to PENDING status (for replay).
     */
    public void resetAll() {
        for (VideoChunk chunk : chunks) {
            chunk.setStatus(VideoChunk.Status.PENDING);
        }
    }

    // ── Getters ──────────────────────────────────────────────────────

    public List<VideoChunk> getAllChunks() {
        return Collections.unmodifiableList(chunks);
    }

    public int getTotalChunks() {
        return chunks.size();
    }

    public int getChunkSize() {
        return chunkSize;
    }

    public long getTotalFileSize() {
        return totalFileSize;
    }

    public String getVideoFilePath() {
        return videoFilePath;
    }
}
