# Phase 1 review: data structures and core algorithm

Project: file-compression-system (Java, Swing). 16 source files, about 1,460 lines.
Method: read every class, compiled it with JDK 21, and ran round-trip tests (compress a file, decompress it, compare bytes).

## Headline result

**File compression is broken for about half of all inputs.** In 30 random short text files, 14 came back different from the original after compress then decompress. Files made of a single repeated character (e.g. `aaaa`) always fail. Compressing a second file in the same app session can corrupt it too.

## Critical bugs (wrong output or crash)

| # | Where | Problem | Evidence |
|---|-------|---------|----------|
| 1 | `HuffCompression.decomp` / `convertbyteInBit` | The last byte loses its leading zeros. If the final group of bits was `0010`, it is written as the number 2 and read back as `10`, so the tail decodes wrongly. The file format does not store how many bits are padding. | 14 of 30 random texts failed the round trip |
| 2 | `HuffCompression` | `huffmap` and `sb` are `static` and never cleared, so codes from the previous file leak into the next one. | Running 200 files in one JVM: 193 failed |
| 3 | `HuffCompression.getHuffCodes` | A file with only one distinct byte (`aaaa`, `a`) gets an empty code table; the output decompresses to an empty file. | `aaaa` → 0 bytes |
| 4 | `HuffCompression.compress` | Errors are swallowed by `printStackTrace()`, and the GUI still says "saved successfully". | — |
| 5 | `HuffCompression.compress` | `inStream.available()` + one `read()` is not guaranteed to read the whole file. | Java API contract |
| 6 | `Message.buildFrequencyTable` | Array of size 256 indexed by `char`. Any character above 255 (Arabic, accented letters, emoji, curly quotes) crashes. | `مرحبا` → ArrayIndexOutOfBoundsException 1605 |
| 7 | `Message.convertBinary` | Returns an empty string for values 128–255, and **loops forever** for values above 255. | `convertBinary(200)` → `''`; `convertBinary(300)` hangs |
| 8 | `EncoderGUI.OrgCode` | The "Original Code" table calls `convertBinary(i)` (the row number) instead of the character, so every binary shown is wrong. | Code reading |
| 9 | `SinglyLinkedList.removeLast` | NullPointerException when the list has one element. `removeFirst` also leaves `tail` pointing at a removed node. `getHeadData` on an empty list throws NPE. | Test |
| 10 | `MinPriorityQueue.poll` | Empty queue throws a raw `IndexOutOfBoundsException`; an empty file goes through this path. | Test |

## Data structure quality issues (works, but not clean)

- **`MinPriorityQueue`**: `list.remove(list.get(size))` removes by object search (O(n)) instead of by index (O(1)), which makes the heap O(n) per poll instead of O(log n). `isLess` uses `<=`, and `ByteNode.compareTo` has no tie-break, so the tree shape is not deterministic. No `peek`.
- **`SinglyLinkedList` / `QueueLL`**: raw types (`LLNode` without `<T>`), unchecked casts.
- **`CharLinkedList`**: lookup is O(k) per character; the encoder calls it once per character of the text, so encoding is O(n·k). Fine for teaching, but worth showing a map alternative or noting the cost.
- **Two separate Huffman implementations**: `Node` + `HuffmanTree` + `HuffmanEncoder` (text "bits" view) and `ByteNode` + `HuffCompression` (real file compression). They duplicate the same algorithm and can disagree.
- **`HuffCompression` uses `java.util.HashMap` / `ArrayList`** instead of the project's own structures, which matters if the course grades on your own DS.
- **Decoding** builds a String of '0'/'1' characters (16 bits of memory per bit) and searches the code map with growing substrings. Walking the Huffman tree bit by bit is the textbook method and much faster.
- **`Message.getChars`** uses `List.contains` in a loop (O(n·k)), and `calcFrequencyOfChar` rescans the whole text for each character.
- **File format** uses Java object serialization (`ObjectOutputStream`). It is fragile and unsafe to open untrusted files with.
- **Size stats**: `HuffmanEncoder.getSizeOfSequence` adds a header estimate; fine, but undocumented. Reading text with `readLine` drops `\r` and the final newline, so the "bits" view counts a slightly different text than the real file.

## GUI issues found along the way (for phase 2)

- Closing the progress-bar window **exits the whole app** (`EXIT_ON_CLOSE`).
- The progress bar is fake (fixed 2.5 s animation), not real progress; compression runs on the UI thread and freezes the window for big files.
- Decompress output path uses `"\\"`, so it only works on Windows, and breaks for files without an extension.
- Choosing a non-`.txt` file leaves `msg` null, so "Show Size" crashes with NPE.
- Fixed-size window (`setResizable(false)`), 15 buttons with JOptionPane pop-ups for each statistic.
- `FileReader` uses the platform charset, so UTF-8 text can be misread on Windows.

## What the tests confirmed works

- `hello world`, `ab`, empty file, 5 KB random binary (fresh JVM) round-trip correctly.
- `HuffmanTree` single-character case is handled (dummy node), unlike `HuffCompression`.
- `QueueLL` level-order traversal works.
