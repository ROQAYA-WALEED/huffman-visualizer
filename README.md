# Huffman Coding Visualizer

A Java data structures and algorithms project: **file compression with Huffman coding**, with interactive
visualizations that show every step of the algorithm.

Based on the original *file-compression-system* project (Huffman encoder with a Swing GUI). The core was rewritten
to fix its bugs, and the GUI was rebuilt around three learning views.

![Animated Huffman tree](docs/screenshots/tree-animation.png)

## Features

| Tab | What you see |
|---|---|
| **① Frequency Analyzer** | Animated bar chart of how often each symbol appears, stat cards that count up to their value (entropy, average code length, space saved), a **before / after bar with the saving in big numbers**, and a comparison of the bits needed by the original, a fixed-length code, Huffman, and the entropy limit. |
| **② Huffman Tree** | The tree is built **step by step** with animation: the two smallest nodes glow, slide under their new parent, and the forest re-sorts. Curved branches with **0 / 1 written on them**. The sidebar explains each step and shows the **priority queue** live. Play / pause / step / back, speed and zoom controls. When the tree is complete, click a leaf: a bit **travels down the path** from the root and its code appears. **Decode ▶** shows decompression: the bits of your text walk down the tree one by one until they reach a letter, which is written out, then they jump back to the root. **Export ▾** saves the tree as a PNG image or a **PDF report** (summary, charts, tree, code table) for presentations. |
| **③ Encoding Table** | Every symbol with its count, share, original bits, Huffman code and bits saved (sortable). Below it, your text written as tiles (character + code), the full bit stream, and a check that decoding gives back the original. |
| **④ Compress Files** | Compress and decompress **any file** (drag and drop supported) with a real progress bar and Cancel. Every compression is verified automatically, and you see what the `.huf` file is made of. |
| **⑤ Step by Step** | Like a debugger for the algorithm. Pick **Huffman**, **RLE** or **LZW** and press Play (or use ← / → / Space). The middle shows the data structures at this step (input, frequency table, min-heap drawn as a tree, linked list of runs, LZW dictionary, output), with a caption saying **what this step does** and its cost. Underneath: the **explanation**, **how it works**, a **time complexity** chart with the algorithm's Big-O highlighted, space complexity and the data structures used. On the right: the **code**, with the line that runs now highlighted, and the **variables** with their current values. A line on top compares the size of your text with all three methods. |

Also:
- A **welcome screen** explains the idea of Huffman coding in a few lines, with **Try an example** (loads *abracadabra* and plays the tree).
- **Explain it to me**: a guided tour that dims the window and explains each part with bubbles, step by step (arrow keys / Esc work too).
- Smooth motion everywhere: tabs cross-fade, numbers count up, cards and tree nodes react when the mouse passes over them.
- Type any text, or pick an example (including **Arabic** and emoji, which used to crash the old version).
- **Analyze any file…** shows the frequencies and tree of a file's bytes (images, PDFs, programs…).
- Clicking a symbol in any view highlights it in all views.
- Light and dark themes (FlatLaf).
- Command line mode for scripts and testing.

| | |
|---|---|
| ![Welcome screen](docs/screenshots/welcome.png) | ![Decode animation](docs/screenshots/decode-animation.png) |
| ![Guided tour](docs/screenshots/tour.png) | ![PDF report](docs/screenshots/pdf-report.png) |
| ![Frequency analyzer](docs/screenshots/frequency-analyzer.png) | ![Code path](docs/screenshots/tree-code-path.png) |
| ![Encoding table](docs/screenshots/encoding-table.png) | ![Compress files](docs/screenshots/compress-files.png) |
| ![Arabic text](docs/screenshots/arabic-tree.png) | ![Light mode](docs/screenshots/light-mode.png) |
| ![Step by step: Huffman](docs/screenshots/step-huffman.png) | ![Step by step: LZW](docs/screenshots/step-lzw.png) |
| ![Step by step: RLE](docs/screenshots/step-rle.png) | ![Step by step, light mode](docs/screenshots/step-huffman-light.png) |

### The two extra compression methods

| Method | Idea | Data structure | Time |
|---|---|---|---|
| **RLE** (Run-Length Encoding) | `aaaabb` → `4a 2b`: one symbol + how many times it repeats. Great for long repeats, bad for normal text. | Our `SinglyLinkedList` holds the runs (`addLast` is O(1) thanks to the tail pointer). | O(n) |
| **LZW** (Lempel–Ziv–Welch, used in GIF) | Starts with every single symbol in a dictionary and learns longer pieces while reading; a repeated piece is written as one code. | `HashMap<String, Integer>` dictionary (look-up O(1) on average); the decoder uses an `ArrayList`. | O(n) |
| **Huffman** | Short codes for frequent symbols. | `TreeMap` frequency table, our `MinPriorityQueue`, binary tree. | O(n log n) |

## Running it

You need **Java 17 or newer**.

- **Easiest:** double-click `huffman-visualizer.jar`, or run `java -jar huffman-visualizer.jar`
  (also `run.bat` on Windows, `./run.sh` on macOS/Linux).
- **IntelliJ IDEA / Eclipse / NetBeans:** open the folder as a Maven project (`pom.xml`), then run `huffman.gui.App`.
- **Maven:** `mvn package` builds `target/huffman-visualizer.jar` and runs all unit tests. `mvn test` runs only the tests.

Command line:

```
java -jar huffman-visualizer.jar compress   notes.txt            # -> notes.txt.huf
java -jar huffman-visualizer.jar decompress notes.txt.huf        # -> notes.txt (original name is stored in the file)
java -jar huffman-visualizer.jar compress   photo.png out.huf    # choose the output name
```

## Project structure

```
src/main/java/huffman/
├── ds/                      Our own data structures
│   ├── MinPriorityQueue     Binary min-heap (array based): add / poll O(log n), peek O(1)
│   ├── SinglyLinkedList     Head + tail pointers: addFirst / addLast / removeFirst O(1)
│   └── LinkedQueue          FIFO queue built on SinglyLinkedList (used for level-order traversal)
├── core/                    The algorithm (no GUI code)
│   ├── FrequencyTable       Step 1: count each symbol (characters for text, bytes for files)
│   ├── HuffmanNode          Leaf (symbol + count) or internal node (sum of its children)
│   ├── HuffmanTree          Steps 2–4: build the tree with the min-heap, record every merge, assign codes
│   ├── TextCodec            Text <-> "0101…" strings, decoding by walking the tree
│   ├── BitOutputStream / BitInputStream   Write and read single bits
│   ├── HuffmanFileCompressor             Compress / decompress real files (.huf format)
│   ├── RunLengthEncoding    RLE: runs kept in our SinglyLinkedList
│   ├── LzwCompression       LZW: HashMap dictionary that learns repeated pieces
│   └── Symbols              Readable labels (␣ for space, \n, 0x1F, …) and binary strings
├── trace/                   Runs each algorithm and records every step (what happens, cost, code line, variables)
│   ├── Tracer / TraceStep / AlgorithmInfo
│   └── HuffmanTracer, RleTracer, LzwTracer
├── gui/                     Swing + FlatLaf user interface (one class per view)
│   ├── TreeCanvas           Tree drawing, build animation, travelling bits and decode animation
│   ├── StepByStepPanel      Tab ⑤: TraceView (picture), CodeView (highlighted code), BigOChart
│   ├── WelcomeDialog / TourOverlay   Welcome screen and guided tour
│   └── Exporter             PNG export and a small PDF writer for the report
└── cli/CommandLine          Command line mode
src/test/java/huffman/       JUnit 5 tests
```

### How the algorithm works (and where to find it)

1. **Count** how often each symbol appears → `FrequencyTable`.
2. Put one **leaf** per symbol into a **min-priority queue** → `HuffmanTree.build()` with `MinPriorityQueue`.
3. **Repeat** until one node is left: take out the two smallest, join them under a new parent whose frequency is their
   sum, put the parent back. Ties are broken by creation order, so the same input always gives the same tree.
4. The last node is the **root**. Walk from the root to each leaf: left = `0`, right = `1`. The path is the
   symbol's **code** → `HuffmanTree.assignCodes()`.
5. **Encode**: replace each symbol by its code. **Decode**: start at the root, go left on 0 and right on 1, and output
   the symbol when you reach a leaf → `TextCodec.decode()` and `HuffmanFileCompressor.decompress()`.

A text with *n* different symbols always needs *n − 1* merges, and the tree has *2n − 1* nodes. The average code length
is always between the entropy *H* and *H + 1*.

### The `.huf` file format

```
4 bytes   magic number "HUF2"
UTF       original file name
8 bytes   original size
4 bytes   CRC-32 checksum of the original data
2 bytes   number of different bytes N
N × 9     byte value + its count (the frequency table)
rest      the codes, 8 bits per byte (last byte padded with zeros)
```

The decompressor rebuilds the same tree from the table and stops after "original size" symbols, so the padding is never
decoded. The checksum detects damaged files.

## What was fixed from the original project

The full review is in [docs/phase1-review.md](docs/phase1-review.md). The most important fixes:

| Problem in the original | Now |
|---|---|
| About **half of all files decompressed wrongly**: leading zeros of the last byte were lost. | The file stores the original size; decoding stops at the right symbol. |
| The code table was `static`, so compressing a second file in the same session could corrupt it. | No shared state. |
| A file with one repeated byte (`aaaa`) decompressed to an empty file. | Single-symbol files get the code `0`. |
| Any character above 255 (Arabic, accents, emoji) crashed the app. `convertBinary` hung forever. | Text is handled as Unicode code points. |
| `SinglyLinkedList.removeLast` crashed on a one-element list; `poll` on an empty heap threw a raw index error. | Fixed and covered by tests. |
| Heap `poll` was O(n) (`list.remove(object)`). | O(log n) (`remove(index)` of the last element). |
| Two separate Huffman implementations. | One implementation used by the GUI, the files and the CLI. |
| Errors were printed and ignored, and the GUI still said "saved successfully". | Clear error messages; half-written output files are deleted. |
| The fake progress bar window closed the whole app; big files froze the window; Windows-only paths. | Real progress in the background, Cancel button, works on every OS. |
| Java object serialization for the file format. | A simple documented binary format with a checksum. |

## Testing

**Unit tests (JUnit 5, `mvn test`): 83 tests, all passing.**

- `MinPriorityQueue`: empty queue, duplicates, heap property, and 100,000 random operations compared with Java's own `PriorityQueue`.
- `SinglyLinkedList` / `LinkedQueue`: empty list, one element, removing until empty, FIFO order.
- `HuffmanTree`: empty text, one symbol, the classic `abracadabra` (23 bits), Arabic, emoji, control characters;
  the codes are prefix-free, the cost is optimal (checked against an independent calculation), the average is within
  entropy + 1, the build is deterministic, a Fibonacci input gives the deepest possible tree.
- `HuffmanFileCompressor`: empty data, 1 byte, one repeated byte, every length from 1 to 64 (all padding cases),
  2,000 random short texts, all 256 byte values, random binary up to 300 KB, several files in one run, progress
  reporting, cancellation, missing input, wrong file type, truncated files and damaged files.
- `RunLengthEncoding` / `LzwCompression`: round trips on empty, one symbol, long runs (split at 255), Arabic, emoji,
  CRLF and 3,000 random texts; the tricky LZW case (`abababa`); a bad LZW code is rejected.
- Tracers: every step of every algorithm points at real code lines, the Huffman tracer gives exactly the same codes as
  `HuffmanTree`, and the RLE / LZW tracers give the same output as the real algorithms.

**End-to-end tests with real files** (compress, decompress, compare byte by byte): all 15 came back identical.

| File | Original | .huf | Saved |
|---|---:|---:|---:|
| English text | 4,778,175 | 2,389,138 | 50.0% |
| Arabic text (UTF-8) | 2,000,000 | 895,237 | 55.2% |
| Emoji text | 690,000 | 360,191 | 47.8% |
| Windows line endings | 110,000 | 45,118 | 59.0% |
| Numbers 1 to 2,000,000 | 14,888,896 | 6,469,578 | 56.5% |
| One repeated letter | 1,000,000 | 125,041 | 87.5% |
| Fibonacci frequencies (deepest tree) | 2,178,308 | 713,160 | 67.3% |
| Program (binary) | 142,312 | 108,251 | 23.9% |
| PNG image | 64,712 | 66,308 | −2.5% |
| JAR (zip) archive | 925,551 | 926,107 | −0.1% |
| Random bytes | 20,000,000 | 20,002,339 | −0.0% |
| All 256 byte values, evenly | 25,600 | 27,935 | −9.1% |
| 1 byte | 1 | 37 | (header) |
| Empty file | 0 | 29 | (header) |
| Large text, 270 MB, with only 64 MB of memory | 270,175,440 | 204,029,692 | 24.5% |

Already-compressed files (PNG, ZIP, random data) cannot shrink: their bytes are already evenly spread, so Huffman codes
are all about 8 bits long and the frequency table adds a little. That is expected, and the app explains it.

Speed: 20 MB compresses in about 0.6 s and decompresses in about 0.9 s.

Error cases checked: decompressing a file that is not a `.huf` file, a truncated file, a damaged file (checksum),
a missing input file, and output equal to input. Each gives a clear message and leaves no half-written file.

**New features test** (automated, no errors): the decode animation on empty, 1-letter, 1-symbol, Arabic and emoji
texts gives back exactly the start of the text; changing the text stops decoding; the PDF report and tree image export
for every sample (a 256-symbol file gives an 8-page report); the tour runs through all steps; fast tab switching.

**GUI stress test** (automated, no errors or exceptions): 300 fast edits in the text box, empty / one-letter /
whitespace-only / Arabic / emoji / control-character inputs on every tab, changing the text while the animation plays,
spamming Next and Back, playing to the end at top speed, switching the theme mid-animation, zoom limits, hundreds of
random clicks on every chart, 200,000 characters of text, a 256-symbol tree, and the smallest window size.

**Step by Step test** (automated, 30 checks, no errors): every step of Huffman, RLE and LZW on empty, one-letter,
long-run, Arabic, emoji, HTML-like and longer-than-40-character texts; jumping past the first and last step;
Play runs to the end and stops; changing the text while playing stops and restarts at step 1; theme switch;
a file analysis (the tab asks for typed text instead).

## Notes

- A sample report is in [docs/sample-report.pdf](docs/sample-report.pdf).

- The text box is meant for text up to a few hundred KB. For bigger files use **Analyze any file…** or the
  **Compress Files** tab, which stream the file and handle any size.
- FlatLaf (`lib/flatlaf-3.6.jar`, Apache 2.0 license) provides the modern look. It is already inside
  `huffman-visualizer.jar`.
