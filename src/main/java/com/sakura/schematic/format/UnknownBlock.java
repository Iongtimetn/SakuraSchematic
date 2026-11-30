package com.sakura.schematic.format;

/** Describes a palette entry that could not be resolved in the current modpack. */
public record UnknownBlock(String originalState, int count) {
    public UnknownBlock {
        if (originalState == null || originalState.isBlank()) throw new IllegalArgumentException("originalState");
        if (count < 1) throw new IllegalArgumentException("count");
    }
}
