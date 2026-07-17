package com.campushub.notes.controller;

import com.campushub.common.ApiResponse;
import com.campushub.common.PageResponse;
import com.campushub.notes.dto.CreateNoteRequest;
import com.campushub.notes.dto.NoteDownloadResponse;
import com.campushub.notes.dto.NoteResponse;
import com.campushub.notes.dto.NoteUploadResponse;
import com.campushub.notes.dto.RateNoteRequest;
import com.campushub.notes.dto.UpdateNoteRequest;
import com.campushub.notes.service.NoteService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Notes repository endpoints.
 */
@Validated
@RestController
@RequestMapping("/api/v1/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @Operation(summary = "List notes", description = "Lists active note metadata with optional course, search, and file-type filters.")
    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<NoteResponse>>> list(
            @RequestParam(required = false) @Min(1) Long courseId,
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) @Size(max = 150) String fileType,
            @RequestParam(defaultValue = "" + NoteService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + NoteService.DEFAULT_SIZE) @Min(1) @Max(NoteService.MAX_SIZE) int size
    ) {
        return ResponseEntity.ok(ApiResponse.success("Notes retrieved successfully",
                PageResponse.from(noteService.list(courseId, search, fileType, page, size))));
    }

    @Operation(summary = "Get note", description = "Returns active note metadata.")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<NoteResponse>> get(@PathVariable @Min(1) Long id) {
        return ResponseEntity.ok(ApiResponse.success("Note retrieved successfully", noteService.get(id)));
    }

    @Operation(summary = "Create note", description = "Creates note metadata for a verified authenticated user.")
    @PostMapping
    public ResponseEntity<ApiResponse<NoteResponse>> create(
            @Valid @RequestBody CreateNoteRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Note created successfully", noteService.create(request, principal.getUsername())));
    }

    @Operation(summary = "Upload note file", description = "Validates and stores a PDF, PNG, or JPEG note upload for a verified authenticated user.")
    @PostMapping(path = "/upload", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<NoteUploadResponse>> upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Note file uploaded successfully", noteService.upload(file, principal.getUsername())));
    }

    @Operation(summary = "Update note", description = "Updates note metadata for the uploader, moderator, or admin.")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<NoteResponse>> update(
            @PathVariable @Min(1) Long id,
            @Valid @RequestBody UpdateNoteRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("Note updated successfully", noteService.update(id, request, principal.getUsername())));
    }

    @Operation(summary = "Remove note", description = "Soft-removes a note.")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> remove(
            @PathVariable @Min(1) Long id,
            @AuthenticationPrincipal UserDetails principal
    ) {
        noteService.remove(id, principal.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Note removed successfully"));
    }

    @Operation(summary = "Rate note", description = "Creates or updates the current verified user's note rating.")
    @PostMapping("/{id}/ratings")
    public ResponseEntity<ApiResponse<NoteResponse>> rate(
            @PathVariable @Min(1) Long id,
            @Valid @RequestBody RateNoteRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("Note rating saved successfully", noteService.rate(id, request, principal.getUsername())));
    }

    @Operation(summary = "Update note rating", description = "Updates the current verified user's note rating.")
    @PutMapping("/{id}/ratings")
    public ResponseEntity<ApiResponse<NoteResponse>> updateRating(
            @PathVariable @Min(1) Long id,
            @Valid @RequestBody RateNoteRequest request,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return rate(id, request, principal);
    }

    @Operation(summary = "Record note download", description = "Records a verified user's download and returns the file URL.")
    @PostMapping("/{id}/downloads")
    public ResponseEntity<ApiResponse<NoteDownloadResponse>> download(
            @PathVariable @Min(1) Long id,
            @AuthenticationPrincipal UserDetails principal
    ) {
        return ResponseEntity.ok(ApiResponse.success("Note download recorded successfully", noteService.download(id, principal.getUsername())));
    }
}
