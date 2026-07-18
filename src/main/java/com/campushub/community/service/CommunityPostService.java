package com.campushub.community.service;

import com.campushub.community.dto.CommunityCommentRequest;
import com.campushub.community.dto.CommunityCommentResponse;
import com.campushub.community.dto.CommunityPostCreateRequest;
import com.campushub.community.dto.CommunityPostResponse;
import com.campushub.community.dto.CommunityPostUpdateRequest;
import com.campushub.community.dto.CommunityVoteRequest;
import com.campushub.community.entity.AnonymousSession;
import com.campushub.community.entity.CommunityComment;
import com.campushub.community.entity.CommunityCommentStatus;
import com.campushub.community.entity.CommunityContentStatus;
import com.campushub.community.entity.CommunityPollOption;
import com.campushub.community.entity.CommunityPollVote;
import com.campushub.community.entity.CommunityPost;
import com.campushub.community.entity.CommunityPostType;
import com.campushub.community.mapper.CommunityMapper;
import com.campushub.community.repository.CommunityCommentRepository;
import com.campushub.community.repository.CommunityPollOptionRepository;
import com.campushub.community.repository.CommunityPollVoteRepository;
import com.campushub.community.repository.CommunityPostRepository;
import com.campushub.community.session.CommunityPrincipal;
import com.campushub.community.session.CommunitySessionService;
import com.campushub.exception.BusinessException;
import com.campushub.exception.ConflictException;
import com.campushub.exception.ForbiddenException;
import com.campushub.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class CommunityPostService {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 50;

    private final CommunityPostRepository postRepository;
    private final CommunityCommentRepository commentRepository;
    private final CommunityPollOptionRepository optionRepository;
    private final CommunityPollVoteRepository voteRepository;
    private final CommunitySessionService sessionService;
    private final CommunityMapper mapper;

    public CommunityPostService(
            CommunityPostRepository postRepository,
            CommunityCommentRepository commentRepository,
            CommunityPollOptionRepository optionRepository,
            CommunityPollVoteRepository voteRepository,
            CommunitySessionService sessionService,
            CommunityMapper mapper
    ) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.optionRepository = optionRepository;
        this.voteRepository = voteRepository;
        this.sessionService = sessionService;
        this.mapper = mapper;
    }

    @Transactional
    public CommunityPostResponse createPost(CommunityPostCreateRequest request, CommunityPrincipal principal) {
        AnonymousSession session = sessionService.requireSession(principal);
        sessionService.validateUsable(session);
        validatePost(request);

        CommunityPost post = new CommunityPost();
        post.setAnonymousSession(session);
        post.setType(request.type());
        post.setTitle(trim(request.title()));
        post.setBody(trim(request.body()));
        post.setStatus(CommunityContentStatus.ACTIVE);
        CommunityPost saved = postRepository.saveAndFlush(post);

        if (request.type() == CommunityPostType.POLL) {
            List<String> options = normalizeOptions(request.pollOptions());
            for (int index = 0; index < options.size(); index++) {
                CommunityPollOption option = new CommunityPollOption();
                option.setPost(saved);
                option.setText(options.get(index));
                option.setDisplayOrder(index);
                optionRepository.save(option);
            }
        }

        return mapper.toPostResponse(saved, principal, optionRepository.findByPostOrderByDisplayOrderAsc(saved), null, true);
    }

    @Transactional(readOnly = true)
    public Page<CommunityPostResponse> feed(CommunityPostType type, String sort, int page, int size, CommunityPrincipal principal) {
        Pageable pageable = PageRequest.of(page, Math.min(size, MAX_SIZE), sortFor(sort));
        Page<CommunityPost> posts = type == null
                ? postRepository.findByStatus(CommunityContentStatus.ACTIVE, pageable)
                : postRepository.findByStatusAndType(CommunityContentStatus.ACTIVE, type, pageable);
        return posts.map(post -> mapper.toPostResponse(post, principal, pollOptions(post), currentVote(post, principal), false));
    }

    @Transactional(readOnly = true)
    public CommunityPostResponse getPost(UUID publicId, CommunityPrincipal principal) {
        CommunityPost post = activePost(publicId);
        return mapper.toPostResponse(post, principal, pollOptions(post), currentVote(post, principal), true);
    }

    @Transactional
    public CommunityPostResponse updatePost(UUID publicId, CommunityPostUpdateRequest request, CommunityPrincipal principal) {
        AnonymousSession session = sessionService.requireSession(principal);
        CommunityPost post = activePost(publicId);
        ensureOwner(post, session);
        post.setTitle(trim(request.title()));
        post.setBody(trim(request.body()));
        return mapper.toPostResponse(postRepository.save(post), principal, pollOptions(post), currentVote(post, principal), true);
    }

    @Transactional
    public void deletePost(UUID publicId, CommunityPrincipal principal) {
        AnonymousSession session = sessionService.requireSession(principal);
        CommunityPost post = activePost(publicId);
        ensureOwner(post, session);
        post.setStatus(CommunityContentStatus.DELETED);
        post.setDeletedAt(Instant.now());
    }

    @Transactional
    public CommunityCommentResponse createComment(UUID postPublicId, CommunityCommentRequest request, CommunityPrincipal principal) {
        AnonymousSession session = sessionService.requireSession(principal);
        CommunityPost post = activePost(postPublicId);
        CommunityComment parent = null;
        if (request.parentCommentId() != null) {
            parent = commentRepository.findByPublicId(request.parentCommentId())
                    .orElseThrow(() -> new ResourceNotFoundException("COMMUNITY_COMMENT_NOT_FOUND"));
            if (!parent.getPost().getId().equals(post.getId()) || parent.getStatus() != CommunityCommentStatus.ACTIVE) {
                throw new BusinessException("COMMUNITY_COMMENT_NOT_FOUND");
            }
            if (parent.getParentComment() != null) {
                throw new BusinessException("COMMUNITY_COMMENT_NESTING_INVALID");
            }
        }

        CommunityComment comment = new CommunityComment();
        comment.setPost(post);
        comment.setAnonymousSession(session);
        comment.setParentComment(parent);
        comment.setBody(trim(request.body()));
        comment.setStatus(CommunityCommentStatus.ACTIVE);
        post.setCommentCount(post.getCommentCount() + 1);
        return mapper.toCommentResponse(commentRepository.saveAndFlush(comment), principal);
    }

    @Transactional(readOnly = true)
    public Page<CommunityCommentResponse> comments(UUID postPublicId, int page, int size, CommunityPrincipal principal) {
        CommunityPost post = activePost(postPublicId);
        Pageable pageable = PageRequest.of(page, Math.min(size, MAX_SIZE), Sort.by("createdAt").ascending().and(Sort.by("id").ascending()));
        return commentRepository.findByPostAndStatus(post, CommunityCommentStatus.ACTIVE, pageable)
                .map(comment -> mapper.toCommentResponse(comment, principal));
    }

    @Transactional
    public CommunityCommentResponse updateComment(UUID publicId, CommunityCommentRequest request, CommunityPrincipal principal) {
        AnonymousSession session = sessionService.requireSession(principal);
        CommunityComment comment = activeComment(publicId);
        ensureOwner(comment, session);
        comment.setBody(trim(request.body()));
        return mapper.toCommentResponse(commentRepository.save(comment), principal);
    }

    @Transactional
    public void deleteComment(UUID publicId, CommunityPrincipal principal) {
        AnonymousSession session = sessionService.requireSession(principal);
        CommunityComment comment = activeComment(publicId);
        ensureOwner(comment, session);
        comment.setStatus(CommunityCommentStatus.DELETED);
        comment.setDeletedAt(Instant.now());
        CommunityPost post = comment.getPost();
        post.setCommentCount(Math.max(0, post.getCommentCount() - 1));
    }

    @Transactional
    public CommunityPostResponse vote(UUID postPublicId, CommunityVoteRequest request, CommunityPrincipal principal) {
        AnonymousSession session = sessionService.requireSession(principal);
        CommunityPost post = activePost(postPublicId);
        if (post.getType() != CommunityPostType.POLL) {
            throw new BusinessException("COMMUNITY_POLL_INVALID");
        }
        CommunityPollOption option = optionRepository.findByPublicId(request.optionPublicId())
                .orElseThrow(() -> new ResourceNotFoundException("COMMUNITY_POLL_INVALID"));
        if (!option.getPost().getId().equals(post.getId())) {
            throw new BusinessException("COMMUNITY_POLL_INVALID");
        }
        if (voteRepository.existsByPostAndAnonymousSession(post, session)) {
            throw new ConflictException("COMMUNITY_ALREADY_VOTED");
        }
        try {
            CommunityPollVote vote = new CommunityPollVote();
            vote.setPost(post);
            vote.setPollOption(option);
            vote.setAnonymousSession(session);
            voteRepository.saveAndFlush(vote);
            option.setVoteCount(option.getVoteCount() + 1);
            post.setVoteCount(post.getVoteCount() + 1);
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("COMMUNITY_ALREADY_VOTED");
        }
        return mapper.toPostResponse(post, principal, pollOptions(post), currentVote(post, principal), true);
    }

    private CommunityPost activePost(UUID publicId) {
        return postRepository.findByPublicIdAndStatus(publicId, CommunityContentStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("COMMUNITY_POST_NOT_FOUND"));
    }

    private CommunityComment activeComment(UUID publicId) {
        CommunityComment comment = commentRepository.findByPublicId(publicId)
                .orElseThrow(() -> new ResourceNotFoundException("COMMUNITY_COMMENT_NOT_FOUND"));
        if (comment.getStatus() != CommunityCommentStatus.ACTIVE) {
            throw new ResourceNotFoundException("COMMUNITY_COMMENT_NOT_FOUND");
        }
        return comment;
    }

    private void ensureOwner(CommunityPost post, AnonymousSession session) {
        if (!post.getAnonymousSession().getId().equals(session.getId())) {
            throw new ForbiddenException("COMMUNITY_NOT_OWNER");
        }
    }

    private void ensureOwner(CommunityComment comment, AnonymousSession session) {
        if (!comment.getAnonymousSession().getId().equals(session.getId())) {
            throw new ForbiddenException("COMMUNITY_NOT_OWNER");
        }
    }

    private List<CommunityPollOption> pollOptions(CommunityPost post) {
        return post.getType() == CommunityPostType.POLL ? optionRepository.findByPostOrderByDisplayOrderAsc(post) : List.of();
    }

    private CommunityPollVote currentVote(CommunityPost post, CommunityPrincipal principal) {
        if (principal == null || post.getType() != CommunityPostType.POLL) {
            return null;
        }
        AnonymousSession session = sessionService.requireSession(principal);
        return voteRepository.findByPostAndAnonymousSession(post, session).orElse(null);
    }

    private Sort sortFor(String sort) {
        if ("oldest".equalsIgnoreCase(sort)) {
            return Sort.by("createdAt").ascending().and(Sort.by("id").ascending());
        }
        if ("mostCommented".equalsIgnoreCase(sort)) {
            return Sort.by("commentCount").descending().and(Sort.by("createdAt").descending()).and(Sort.by("id").descending());
        }
        return Sort.by("createdAt").descending().and(Sort.by("id").descending());
    }

    private void validatePost(CommunityPostCreateRequest request) {
        if (request.type() == CommunityPostType.POLL) {
            normalizeOptions(request.pollOptions());
        } else if (request.pollOptions() != null && !request.pollOptions().isEmpty()) {
            throw new BusinessException("COMMUNITY_POLL_INVALID");
        }
    }

    private List<String> normalizeOptions(List<String> values) {
        if (values == null || values.size() < 2 || values.size() > 6) {
            throw new BusinessException("COMMUNITY_POLL_INVALID");
        }
        Set<String> normalized = new HashSet<>();
        List<String> options = values.stream().map(this::trim).toList();
        for (String option : options) {
            if (!normalized.add(option.toLowerCase(Locale.ROOT))) {
                throw new BusinessException("COMMUNITY_POLL_INVALID");
            }
        }
        return options;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
