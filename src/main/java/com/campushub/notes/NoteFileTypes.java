package com.campushub.notes;

import java.util.Set;

/**
 * Central allow-list for Release 1 note metadata.
 */
public final class NoteFileTypes {

    public static final Set<String> ALLOWED = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    private NoteFileTypes() {
    }
}
