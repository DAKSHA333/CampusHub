package com.campushub.notes.storage;

/**
 * Stores a validated note file and returns a public or application-routable URL.
 */
public interface FileStorageService {

    StoredFile store(ValidatedUpload upload);
}
