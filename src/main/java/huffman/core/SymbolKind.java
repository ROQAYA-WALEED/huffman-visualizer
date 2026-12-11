package huffman.core;

/** What a symbol number means. */
public enum SymbolKind {
    /** Symbols are Unicode characters (code points), used for typed text. */
    TEXT,
    /** Symbols are raw bytes 0..255, used for files of any type. */
    BYTES
}
