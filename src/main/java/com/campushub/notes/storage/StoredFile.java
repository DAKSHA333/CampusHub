package com.campushub.notes.storage;

/**
 * Result of storing a file.
 */
public record StoredFile(String fileUrl, String storageKey) {
}
