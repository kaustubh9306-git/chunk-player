# 🎬 Video Chunk Streaming System

A JavaFX desktop application that demonstrates how modern video streaming platforms (YouTube, Netflix) deliver video content in chunks instead of downloading the entire file before playback.

---

## 📋 Table of Contents

- [Overview](#overview)
- [Features](#features)
- [DAA Concepts](#daa-concepts)
- [Prerequisites](#prerequisites)
- [Build & Run](#build--run)
- [How to Use](#how-to-use)
- [Project Structure](#project-structure)
- [Architecture](#architecture)
- [License](#license)

---

## Overview

This application simulates a video streaming service where a video file is divided into small chunks. When the user clicks **Play**, only the first few chunks are loaded into a buffer, playback starts immediately, and the remaining chunks are downloaded in the background — just like real streaming platforms.

The system visualizes:
- **Chunk splitting** — how a video file is divided
- **Buffer management** — a FIFO queue filling and draining
- **Greedy scheduling** — always downloading the next needed chunk first
- **Network conditions** — how speed affects buffering
- **Real-time statistics** — buffer size, download progress, buffering events

---

## Features

| Feature | Description |
|---------|-------------|
| **Video Chunking** | Splits any video file into 512 KB chunks |
| **Buffer Queue** | FIFO queue with configurable capacity (10 chunks) |
| **Greedy Scheduler** | Priority queue that always picks the next sequential chunk |
| **Network Simulator** | Slow / Medium / Fast speed tiers with random jitter |
| **Buffering Detection** | Auto-pauses when buffer is low, resumes when refilled |
| **Live Visualization** | Color-coded chunk grid and buffer slot animation |
| **Statistics Dashboard** | Real-time counters for all streaming metrics |
| **Multithreaded** | Background download thread with thread-safe buffer |

---

## DAA Concepts

| Concept | Usage | Complexity |
|---------|-------|------------|
| **Queue (LinkedList)** | Buffer management — FIFO chunk storage | O(1) enqueue/dequeue |
| **Priority Queue (Min-Heap)** | Chunk scheduling — orders by sequence number | O(log n) insert/extract |
| **Greedy Algorithm** | Always downloads the next required chunk first | O(n log n) total |
| **Binary Search** | Locates a chunk by sequence number in sorted list | O(log n) |
| **Linear Search** | Fallback search by byte offset | O(n) |

---

## Prerequisites

- **JDK 17** or higher ([Download](https://adoptium.net/))
- **Apache Maven 3.8+** ([Download](https://maven.apache.org/download.cgi))

Verify installation:
```bash
java --version    # Should show 17+
mvn --version     # Should show 3.8+
```

---

## Build & Run

### Option 1: Maven (Recommended)

```bash
# Navigate to the project directory
cd daaproject

# Compile the project
mvn compile

# Run the application
mvn javafx:run
```

### Option 2: Command Line (Manual JavaFX)

If you have the JavaFX SDK downloaded separately:

```bash
# Compile
javac --module-path /path/to/javafx-sdk/lib --add-modules javafx.controls,javafx.media -d out src/main/java/com/videochunk/*.java

# Run
java --module-path /path/to/javafx-sdk/lib --add-modules javafx.controls,javafx.media -cp out com.videochunk.Main
```

---

## How to Use

1. **Launch** the application using `mvn javafx:run`
2. **Select Video** — Click 📂 to choose any video file (.mp4, .mkv, .avi, etc.)
3. **Choose Network Speed** — Select Slow, Medium, or Fast
4. **Click Play** — Watch chunks being downloaded and buffered in real-time
5. **Observe Buffering** — Switch to "Slow" network to trigger buffering events
6. **Monitor Statistics** — Track buffer size, downloads, playback progress
7. **Experiment** — Change network speed during playback to see live effects

---

## Project Structure

```
daaproject/
├── pom.xml                            # Maven build configuration
├── README.md                          # This file
├── src/
│   └── main/
│       ├── java/com/videochunk/
│       │   ├── Main.java              # Application entry point
│       │   ├── GUI.java               # JavaFX user interface
│       │   ├── VideoPlayer.java       # Playback controller
│       │   ├── ChunkManager.java      # Video splitting & chunk metadata
│       │   ├── BufferManager.java     # Queue-based buffer (FIFO)
│       │   ├── DownloadManager.java   # Background download thread
│       │   ├── NetworkSimulator.java  # Network speed simulation
│       │   └── Scheduler.java         # Greedy chunk scheduler
│       └── resources/
│           └── style.css              # Dark theme stylesheet
├── videos/                            # Place video files here
├── chunks/                            # Auto-created at runtime
└── documentation/
    └── DAAAnalysis.md                 # Detailed algorithm analysis
```

---

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│                    GUI (JavaFX)                         │
│  ┌───────────────────────────────────────────────────┐  │
│  │  VideoPlayer ←── BufferManager ←── DownloadManager│  │
│  │       ↑              (Queue)           ↓          │  │
│  │       │                          Scheduler        │  │
│  │       │                     (Priority Queue +     │  │
│  │       │                      Greedy Algorithm)    │  │
│  │       │                            ↓              │  │
│  │       └──── NetworkSimulator ──────┘              │  │
│  └───────────────────────────────────────────────────┘  │
│                    ChunkManager                         │
│              (Binary Search + Splitting)                │
└─────────────────────────────────────────────────────────┘
```

**Threading Model:**
- **JavaFX UI Thread** — All UI updates
- **Download Thread** — Background chunk downloading (daemon thread)
- **Thread-safe Buffer** — `ReentrantLock`-protected queue

---

## License

This project is created for educational purposes as part of a Design and Analysis of Algorithms (DAA) course project.
