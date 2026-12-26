# Threat Detection App — Sprint 2 (Multi-threaded)

**University Abdelhamid Mehri – Constantine 2** · Faculty of NTIC
**Module:** Concurrency Programming — Sprint 2 · **Year:** 2026-2027

## Goal

A Java Swing app that checks **URLs** and **messages** (one input or a **CSV file**) and gives each a risk level:
🟢 **Low** (0–2) · 🟠 **Medium** (3–5) · 🔴 **High** (6+) · ⚪ **Not Verified** (can't be checked — never "safe").

**Sprint 2:** items are checked **at the same time** in a thread pool, with a **progress bar per row**, a **non-blocking Cancel**, and an optional **AI check (Gemini)**.

## Architecture

```
src/
├── Main.java
├── ui/AppWindow.java      window, thread pool, progress bars, Cancel
└── backend/
    ├── Item.java · Result.java
    ├── CsvReader.java     CSV → Items
    ├── Detector.java      rules → score → Result
    └── AiDetector.java    Gemini second opinion
```

## How to use

1. Run `Main.java`.
2. Type a URL / message → **Check Input**, or **Browse CSV** → **Scan CSV File**.
3. Choose **Threads** (pool size) and **Delay ms** (simulated work, for testing).
4. **Cancel** stops the scan at once. Hover a cell to read its full text.

CSV format: `id,input_type,content` — `input_type` is `URL` or `MESSAGE`.

## Detection rules (cumulative score)

|URL rule|Pts|Message rule|Pts|
|-|-|-|-|
|Contains `@`|+6|Asks for password / code / card|+6|
|IP address|+6|Link to an IP address|+6|
|No real domain (`https://qwqrewrewe`)|+6|Prize / money lure|+4|
|Misleading subdomains|+6|Urgency words|+3|
|Brand in a fake domain|+6|Account threat|+3|
|Uses `http://`|+3|Account / review notification|+3|
|Link shortener|+3|Contains a link|+2|

A URL without `http(s)://` or a hostname, or an empty message → **Not Verified**.

## AI check (Gemini)

* Key: `GEMINI_API_KEY` environment variable, or a `gemini_api_key.txt` file next to the app.
* Rules run first; the AI can only **raise** the risk, never lower it. Its answer is shown first in Details.
* No key or error → the rules result is kept with a note.
* Use **2–4 threads** with AI to avoid Gemini's rate limit (HTTP 429).

## Concurrency

|Requirement|Solution|
|-|-|
|Thread pool|`Executors.newFixedThreadPool(N)`, one task per item|
|Shared resources|`AtomicInteger`, `ConcurrentHashMap`, `ConcurrentLinkedQueue` → `history.log`|
|Swing safety|screen updates only via `SwingUtilities.invokeLater`|
|Progress per item|`JProgressBar` in each row|
|Non-blocking cancel|stop flag + `shutdownNow()`|



