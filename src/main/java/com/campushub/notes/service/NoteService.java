package com.campushub.notes.service;

import com.campushub.auth.entity.Role;
import com.campushub.course.entity.Course;
import com.campushub.course.repository.CourseRepository;
import com.campushub.exception.BusinessException;
import com.campushub.exception.ForbiddenException;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.features.FeatureFlagService;
import com.campushub.notes.NoteFileTypes;
import com.campushub.notes.dto.CreateNoteRequest;
import com.campushub.notes.dto.NoteDownloadResponse;
import com.campushub.notes.dto.NoteResponse;
import com.campushub.notes.dto.NoteUploadResponse;
import com.campushub.notes.dto.RateNoteRequest;
import com.campushub.notes.dto.UpdateNoteRequest;
import com.campushub.notes.entity.Note;
import com.campushub.notes.entity.NoteDownload;
import com.campushub.notes.entity.NoteRating;
import com.campushub.notes.entity.NoteStatus;
import com.campushub.notes.mapper.NoteMapper;
import com.campushub.notes.repository.NoteDownloadRepository;
import com.campushub.notes.repository.NoteRatingRepository;
import com.campushub.notes.repository.NoteRepository;
import com.campushub.notes.storage.FileStorageService;
import com.campushub.notes.storage.NoteUploadValidator;
import com.campushub.notes.storage.StoredFile;
import com.campushub.notes.storage.ValidatedUpload;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import com.campushub.user.service.VerifiedAccountGuard;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Notes repository command and query workflows.
 */
@Service
public class NoteService {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 12;
    public static final int MAX_SIZE = 50;

    private final NoteRepository noteRepository;
    private final NoteRatingRepository noteRatingRepository;
    private final NoteDownloadRepository noteDownloadRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final VerifiedAccountGuard verifiedAccountGuard;
    private final FeatureFlagService featureFlagService;
    private final NoteMapper noteMapper;
    private final NoteUploadValidator noteUploadValidator;
    private final FileStorageService fileStorageService;

    public NoteService(
            NoteRepository noteRepository,
            NoteRatingRepository noteRatingRepository,
            NoteDownloadRepository noteDownloadRepository,
            CourseRepository courseRepository,
            UserRepository userRepository,
            VerifiedAccountGuard verifiedAccountGuard,
            FeatureFlagService featureFlagService,
            NoteMapper noteMapper,
            NoteUploadValidator noteUploadValidator,
            FileStorageService fileStorageService
    ) {
        this.noteRepository = noteRepository;
        this.noteRatingRepository = noteRatingRepository;
        this.noteDownloadRepository = noteDownloadRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.verifiedAccountGuard = verifiedAccountGuard;
        this.featureFlagService = featureFlagService;
        this.noteMapper = noteMapper;
        this.noteUploadValidator = noteUploadValidator;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public Page<NoteResponse> list(Long courseId, String search, String fileType, int page, int size) {
        featureFlagService.requireNotes();
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id")));
        return noteRepository.searchVisible(NoteStatus.ACTIVE, courseId, normalize(fileType), normalize(search), pageable)
                .map(noteMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public NoteResponse get(Long id) {
        featureFlagService.requireNotes();
        return noteMapper.toResponse(noteRepository.findByIdAndStatus(id, NoteStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Note not found")));
    }

    @Transactional
    public NoteResponse create(CreateNoteRequest request, String email) {
        featureFlagService.requireNotes();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        validateFileType(request.fileType());

        Note note = new Note();
        apply(note, request.title(), request.description(), course, request.fileUrl(),
                request.originalFileName(), request.fileType(), request.fileSizeBytes());
        note.setUploader(user);
        note.setStatus(NoteStatus.ACTIVE);
        return noteMapper.toResponse(noteRepository.save(note));
    }

    @Transactional
    public NoteUploadResponse upload(MultipartFile file, String email) {
        featureFlagService.requireNotes();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        ValidatedUpload upload = noteUploadValidator.validate(file);
        StoredFile storedFile = fileStorageService.store(upload);
        return new NoteUploadResponse(
                storedFile.fileUrl(),
                storedFile.storageKey(),
                upload.originalFileName(),
                upload.contentType(),
                upload.sizeBytes()
        );
    }

    @Transactional
    public NoteResponse update(Long id, UpdateNoteRequest request, String email) {
        featureFlagService.requireNotes();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        Note note = noteRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Note not found"));
        ensureCanModify(note, user);
        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        validateFileType(request.fileType());
        apply(note, request.title(), request.description(), course, request.fileUrl(),
                request.originalFileName(), request.fileType(), request.fileSizeBytes());
        note.setStatus(NoteStatus.ACTIVE);
        return noteMapper.toResponse(noteRepository.save(note));
    }

    @Transactional
    public void remove(Long id, String email) {
        featureFlagService.requireNotes();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        Note note = noteRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Note not found"));
        ensureCanModify(note, user);
        note.setStatus(NoteStatus.REMOVED);
    }

    @Transactional
    public NoteResponse rate(Long id, RateNoteRequest request, String email) {
        featureFlagService.requireNotes();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        Note note = noteRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Note not found"));
        if (note.getStatus() != NoteStatus.ACTIVE) {
            throw new ResourceNotFoundException("Note not found");
        }
        NoteRating rating = noteRatingRepository.findByNoteIdAndUserId(note.getId(), user.getId()).orElseGet(NoteRating::new);
        rating.setNote(note);
        rating.setUser(user);
        rating.setRating(request.rating());
        noteRatingRepository.saveAndFlush(rating);
        note.setRatingCount(noteRatingRepository.countByNoteId(note.getId()));
        BigDecimal average = BigDecimal.valueOf(noteRatingRepository.averageRating(note.getId())).setScale(2, RoundingMode.HALF_UP);
        note.setAverageRating(average);
        return noteMapper.toResponse(note);
    }

    @Transactional
    public NoteDownloadResponse download(Long id, String email) {
        featureFlagService.requireNotes();
        User user = currentUser(email);
        verifiedAccountGuard.requireVerified(user);
        Note note = noteRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Note not found"));
        if (note.getStatus() != NoteStatus.ACTIVE) {
            throw new ResourceNotFoundException("Note not found");
        }
        NoteDownload download = new NoteDownload();
        download.setNote(note);
        download.setUser(user);
        noteDownloadRepository.save(download);
        note.setDownloadCount(note.getDownloadCount() + 1);
        return new NoteDownloadResponse(note.getId(), note.getFileUrl(), note.getDownloadCount());
    }

    private void apply(Note note, String title, String description, Course course, String fileUrl,
                       String originalFileName, String fileType, Long fileSizeBytes) {
        note.setTitle(trim(title));
        note.setDescription(normalize(description));
        note.setCourse(course);
        note.setFileUrl(trim(fileUrl));
        note.setOriginalFileName(trim(originalFileName));
        note.setFileType(trim(fileType));
        note.setFileSizeBytes(fileSizeBytes);
    }

    private void ensureCanModify(Note note, User user) {
        if (note.getUploader().getId().equals(user.getId()) || user.getRole() == Role.ADMIN || user.getRole() == Role.MODERATOR) {
            return;
        }
        throw new ForbiddenException("Only the uploader, moderator, or admin may modify this note");
    }

    private void validateFileType(String fileType) {
        if (!NoteFileTypes.ALLOWED.contains(trim(fileType))) {
            throw new BusinessException("Unsupported note file type");
        }
    }

    private User currentUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private String normalize(String value) {
        String trimmed = value == null ? null : value.trim();
        return trimmed == null || trimmed.isBlank() ? null : trimmed;
    }

    private String trim(String value) {
        return value.trim();
    }
}
