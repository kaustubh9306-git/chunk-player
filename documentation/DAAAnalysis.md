# DAA Concepts Analysis — Video Chunk Streaming System

## 1. Introduction

This document provides a detailed analysis of the Design and Analysis of Algorithms (DAA) concepts used in the Video Chunk Streaming System. The system simulates how modern streaming platforms like YouTube and Netflix deliver video content in chunks, using fundamental data structures and algorithms.

---

## 2. Data Structures Used

### 2.1 Queue (FIFO Buffer)

**File:** `BufferManager.java`

**Implementation:** `java.util.LinkedList<VideoChunk>` used as a FIFO queue.

**Purpose:** The buffer acts as a producer-consumer queue:
- **Producer:** The DownloadManager enqueues chunks after downloading
- **Consumer:** The VideoPlayer dequeues chunks for playback

**Operations:**

| Operation | Method | Time Complexity | Space |
|-----------|--------|-----------------|-------|
| Enqueue   | `addLast()` | O(1) amortized | O(1) |
| Dequeue   | `removeFirst()` | O(1) | O(1) |
| Peek      | `peekFirst()` | O(1) | O(1) |
| Size      | `size()` | O(1) | O(1) |
| isEmpty   | `isEmpty()` | O(1) | O(1) |

**Space Complexity:** O(k) where k = maximum buffer capacity (default: 10 chunks)

**Real-World Analogy:** The buffer is like a conveyor belt in a factory — items are added at one end and removed from the other, ensuring smooth flow even when production and consumption rates differ.

**Thread Safety:** Protected by `java.util.concurrent.locks.ReentrantLock` with condition variables for blocking when full and signaling when not empty.

---

### 2.2 Priority Queue (Min-Heap)

**File:** `Scheduler.java`

**Implementation:** `java.util.PriorityQueue<VideoChunk>` — a binary min-heap.

**Purpose:** Prioritizes chunks for downloading based on their sequence number. The chunk with the **lowest** sequence number (next needed for playback) has the **highest** priority.

**Operations:**

| Operation | Method | Time Complexity | Space |
|-----------|--------|-----------------|-------|
| Insert    | `offer()` | O(log n) | O(1) |
| Extract-Min | `poll()` | O(log n) | O(1) |
| Peek-Min  | `peek()` | O(1) | O(1) |
| Build heap | constructor | O(n) | O(n) |

**Space Complexity:** O(n) where n = total number of pending chunks

**Why Priority Queue over Simple Queue?**
A simple queue would suffice if chunks were always added in order. However, the priority queue enables:
- Resilience against out-of-order chunk insertion
- Future extensibility (e.g., quality-based prioritization)
- Demonstrating the min-heap data structure as a DAA concept

---

## 3. Algorithms

### 3.1 Greedy Algorithm — Chunk Scheduling

**File:** `Scheduler.java`, method `getNextChunk()`

**Strategy:** At each scheduling step, select the chunk with the **smallest sequence number** that is still in PENDING status.

#### Formal Analysis

**Greedy Choice Property:**

Let chunk `i` be the next chunk needed for playback, and let `j > i` be any other pending chunk. Downloading chunk `i` before chunk `j` is always at least as good as any other ordering because:

1. Chunk `j` cannot be played until chunk `i` has been played (sequential playback)
2. Downloading chunk `i` first reduces the probability of buffer underrun at position `i`
3. No future decision can make downloading chunk `j` first a better choice

**Optimal Substructure:**

After downloading chunk `i`, the remaining subproblem is to schedule chunks `{i+1, i+2, ..., n}`. This subproblem has identical structure — the greedy choice of downloading `i+1` next is still optimal. By induction, the greedy strategy produces an optimal schedule for all `n` chunks.

**Proof of Optimality:**

*Claim:* The greedy schedule minimizes the number of buffering events.

*Proof by Exchange Argument:*
Suppose an optimal schedule `S*` downloads some chunk `j` before chunk `i` where `i < j`. We can create schedule `S'` by swapping `i` and `j`. Since chunk `i` is needed before chunk `j`, having it earlier cannot increase buffering events, and may decrease them. Therefore `S'` is at least as good as `S*`. Repeating this argument, we can transform any optimal schedule into the greedy schedule without increasing buffering events.

**Time Complexity:**
- Per scheduling decision: O(log n) — heap extraction
- Total for n chunks: O(n log n)

---

### 3.2 Binary Search — Chunk Lookup

**File:** `ChunkManager.java`, method `findChunkBySequence()`

**Precondition:** Chunks are stored in a list sorted by sequence number (guaranteed by construction in `splitVideo()`).

**Algorithm:**
```
function findChunkBySequence(target):
    low = 0
    high = chunks.size() - 1
    
    while low <= high:
        mid = low + (high - low) / 2
        
        if chunks[mid].sequenceNumber == target:
            return chunks[mid]
        else if chunks[mid].sequenceNumber < target:
            low = mid + 1
        else:
            high = mid - 1
    
    return null  // Not found
```

| Metric | Value |
|--------|-------|
| Best Case | O(1) — target at midpoint |
| Average Case | O(log n) |
| Worst Case | O(log n) |
| Space | O(1) — iterative implementation |

---

### 3.3 Linear Search — Offset Lookup

**File:** `ChunkManager.java`, method `findChunkByOffset()`

**Purpose:** Fallback search when only the byte offset is known (not the sequence number).

| Metric | Value |
|--------|-------|
| Best Case | O(1) — target at position 0 |
| Average Case | O(n/2) = O(n) |
| Worst Case | O(n) — target at last position |
| Space | O(1) |

---

## 4. Multithreading Analysis

### Producer-Consumer Pattern

The system implements a classic producer-consumer pattern:

```
Producer Thread (DownloadManager)    Consumer Thread (VideoPlayer/UI)
         │                                      │
         ▼                                      ▼
   ┌──────────┐     ReentrantLock      ┌──────────────┐
   │ Download  │────────────────────►  │   Playback   │
   │  chunk    │   enqueue(chunk)  ▲   │    tick()     │
   │  ...      │                   │   │   dequeue()   │
   │  sleep()  │   ◄───────────────┘   │              │
   └──────────┘    notFull.signal()    └──────────────┘
```

**Synchronization:** `ReentrantLock` with two `Condition` variables:
- `notEmpty` — download thread signals when a chunk is enqueued
- `notFull` — playback thread signals when a chunk is dequeued

This ensures:
- No data races on the shared buffer
- No busy waiting (threads sleep on conditions)
- Bounded buffer prevents memory overflow

---

## 5. Complexity Summary

| Component | Operation | Time Complexity | Space Complexity |
|-----------|-----------|-----------------|------------------|
| **BufferManager** | enqueue/dequeue | O(1) | O(k) |
| **Scheduler** | addChunks (n chunks) | O(n log n) | O(n) |
| **Scheduler** | getNextChunk | O(log n) | O(1) |
| **ChunkManager** | splitVideo | O(n) | O(n) |
| **ChunkManager** | findBySequence | O(log n) | O(1) |
| **ChunkManager** | findByOffset | O(n) | O(1) |
| **DownloadManager** | full download cycle | O(n log n) | O(1) |
| **VideoPlayer** | full playback | O(n) | O(1) |
| **Overall System** | end-to-end | O(n log n) | O(n + k) |

Where:
- `n` = total number of chunks
- `k` = maximum buffer capacity

---

## 6. Comparison with Alternative Approaches

### Download Scheduling

| Approach | Strategy | Buffering Events | Time |
|----------|----------|------------------|------|
| **Greedy (Ours)** | Next sequential chunk | Minimal | O(n log n) |
| Random | Random pending chunk | High | O(n) |
| Round-Robin | Cycle through qualities | Medium | O(n) |
| Dynamic Programming | Optimize with lookahead | Minimal | O(n²) or more |

The greedy approach achieves optimal buffering behavior with efficient O(n log n) time, making it the best choice for real-time streaming where scheduling decisions must be made quickly.

### Buffer Data Structure

| Structure | Enqueue | Dequeue | Random Access |
|-----------|---------|---------|---------------|
| **LinkedList Queue (Ours)** | O(1) | O(1) | O(n) |
| Array-based circular buffer | O(1) | O(1) | O(1) |
| Priority Queue | O(log n) | O(log n) | O(n) |

The LinkedList-backed queue is ideal because only FIFO access is needed — no random access into the buffer is required.

---

## 7. Conclusion

The Video Chunk Streaming System successfully demonstrates how DAA concepts power real-world systems:

1. **Queues** manage the flow of data between producer (downloader) and consumer (player)
2. **Priority Queues** efficiently organize work to be done
3. **Greedy Algorithms** make locally optimal decisions that lead to globally optimal outcomes
4. **Binary Search** enables fast lookup in sorted datasets
5. **Multithreading** with proper synchronization handles concurrent operations safely

These same concepts are used at scale by platforms like YouTube (chunk-based DASH/HLS streaming), Netflix (adaptive bitrate streaming), and Spotify (audio chunk buffering).
