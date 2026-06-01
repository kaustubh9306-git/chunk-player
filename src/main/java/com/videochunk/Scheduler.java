package com.videochunk;

import com.videochunk.ChunkManager.VideoChunk;

import java.util.*;

/**
 * Scheduler — Chunk download scheduler using Priority Queue and Greedy Algorithm.
 *
 * DAA Concepts:
 *
 *   1. Priority Queue (Min-Heap):
 *      Chunks are stored in a PriorityQueue ordered by sequence number (ascending).
 *      The chunk with the lowest sequence number has the highest priority, ensuring
 *      sequential playback order is maintained.
 *
 *   2. Greedy Algorithm:
 *      The scheduling strategy is greedy — at each step, we select the chunk with
 *      the smallest sequence number that is still PENDING. This locally optimal
 *      choice (download next needed chunk first) leads to a globally optimal
 *      solution (minimum buffering events).
 *
 *      Greedy Choice Property:
 *        If chunk i is the next chunk needed for playback, downloading chunk i
 *        before any chunk j > i is always at least as good, because chunk j
 *        cannot be played before chunk i.
 *
 *      Optimal Substructure:
 *        After downloading chunk i, the subproblem of scheduling chunks
 *        {i+1, i+2, ..., n} has the same structure, and the greedy choice
 *        applies recursively.
 *
 * Time Complexity:
 *   - addChunks(): O(n log n) for n chunks (n insertions into a heap)
 *   - getNextChunk(): O(log n) for heap extraction
 *   - hasNext(): O(1)
 *
 * Space Complexity: O(n) for storing pending chunks.
 */
public class Scheduler {

    /**
     * Min-Heap Priority Queue — chunks ordered by sequence number (ascending).
     * The natural ordering of VideoChunk (compareTo) sorts by sequence number.
     */
    private final PriorityQueue<VideoChunk> priorityQueue = new PriorityQueue<>();

    /**
     * Set of sequence numbers already scheduled or completed, to prevent duplicates.
     */
    private final Set<Integer> scheduledSet = new HashSet<>();

    /**
     * Adds all PENDING chunks from the chunk list to the priority queue.
     * Duplicates are prevented using the scheduledSet.
     *
     * Time Complexity: O(n log n) — n insertions into a min-heap.
     *
     * @param chunks list of all video chunks
     */
    public void addChunks(List<VideoChunk> chunks) {
        for (VideoChunk chunk : chunks) {
            if (chunk.getStatus() == VideoChunk.Status.PENDING &&
                    !scheduledSet.contains(chunk.getSequenceNumber())) {

                priorityQueue.offer(chunk);
                scheduledSet.add(chunk.getSequenceNumber());
            }
        }
    }

    /**
     * Greedy selection — returns the next chunk to download.
     *
     * The greedy choice: always pick the chunk with the smallest sequence
     * number from the priority queue. This ensures that chunks are downloaded
     * in playback order, minimizing the probability of buffer underrun.
     *
     * Time Complexity: O(log n) — heap extraction.
     *
     * @return the next VideoChunk to download, or null if queue is empty
     */
    public VideoChunk getNextChunk() {
        // Skip chunks that may have been downloaded by other means
        while (!priorityQueue.isEmpty()) {
            VideoChunk next = priorityQueue.peek();
            if (next.getStatus() == VideoChunk.Status.PENDING) {
                return priorityQueue.poll();
            }
            // Chunk already handled — remove and try next
            priorityQueue.poll();
        }
        return null;
    }

    /**
     * Checks whether there are more chunks to schedule.
     *
     * Time Complexity: O(1).
     */
    public boolean hasNext() {
        // Clean up non-pending chunks at the head
        while (!priorityQueue.isEmpty() &&
                priorityQueue.peek().getStatus() != VideoChunk.Status.PENDING) {
            priorityQueue.poll();
        }
        return !priorityQueue.isEmpty();
    }

    /**
     * Returns the number of chunks remaining in the schedule.
     */
    public int remainingCount() {
        return priorityQueue.size();
    }

    /**
     * Resets the scheduler, clearing all scheduled chunks.
     */
    public void reset() {
        priorityQueue.clear();
        scheduledSet.clear();
    }

    /**
     * Returns a description of the greedy algorithm for the statistics panel.
     */
    public static String getAlgorithmDescription() {
        return """
                Greedy Chunk Scheduler
                ──────────────────────
                Strategy: Always download the next sequential chunk first.
                
                Greedy Choice Property:
                  Chunk i must be played before chunk j (where j > i).
                  Therefore, downloading chunk i first is always optimal.
                
                Time: O(log n) per scheduling decision (heap extraction).
                Space: O(n) for the priority queue.
                """;
    }
}
