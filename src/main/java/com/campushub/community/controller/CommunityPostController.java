package com.campushub.community.controller;

import com.campushub.common.ApiResponse;
import com.campushub.common.PageResponse;
import com.campushub.community.dto.CommunityCommentRequest;
import com.campushub.community.dto.CommunityCommentResponse;
import com.campushub.community.dto.CommunityPostCreateRequest;
import com.campushub.community.dto.CommunityPostResponse;
import com.campushub.community.dto.CommunityPostUpdateRequest;
import com.campushub.community.dto.CommunityVoteRequest;
import com.campushub.community.entity.CommunityPostType;
import com.campushub.community.service.CommunityPostService;
import com.campushub.community.session.CommunityPrincipal;
import com.campushub.features.FeatureFlagService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/community")
public class CommunityPostController {

    private final CommunityPostService postService;
    private final FeatureFlagService featureFlagService;

    public CommunityPostController(CommunityPostService postService, FeatureFlagService featureFlagService) {
        this.postService = postService;
        this.featureFlagService = featureFlagService;
    }

    @Operation(summary = "Create Community post", description = "Requires X-Community-Session. Creates a discussion, question, or poll post.")
    @PostMapping("/posts")
    public ResponseEntity<ApiResponse<CommunityPostResponse>> createPost(
            @Valid @RequestBody CommunityPostCreateRequest request,
            @AuthenticationPrincipal CommunityPrincipal principal
    ) {
        featureFlagService.requireCommunity();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Community post created successfully", postService.createPost(request, principal)));
    }

    @Operation(summary = "List Community feed", description = "Public feed with optional X-Community-Session for ownership and poll-vote state.")
    @GetMapping("/posts")
    public ResponseEntity<ApiResponse<PageResponse<CommunityPostResponse>>> feed(
            @RequestParam(required = false) CommunityPostType type,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "" + CommunityPostService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + CommunityPostService.DEFAULT_SIZE) @Min(1) @Max(CommunityPostService.MAX_SIZE) int size,
            @AuthenticationPrincipal CommunityPrincipal principal
    ) {
        featureFlagService.requireCommunity();
        return ResponseEntity.ok(ApiResponse.success("Community feed retrieved successfully",
                PageResponse.from(postService.feed(type, sort, page, size, principal))));
    }

    @Operation(summary = "Get Community post", description = "Public post detail with optional X-Community-Session for ownership and poll-vote state.")
    @GetMapping("/posts/{postId}")
    public ResponseEntity<ApiResponse<CommunityPostResponse>> getPost(
            @PathVariable UUID postId,
            @AuthenticationPrincipal CommunityPrincipal principal
    ) {
        featureFlagService.requireCommunity();
        return ResponseEntity.ok(ApiResponse.success("Community post retrieved successfully", postService.getPost(postId, principal)));
    }

    @PatchMapping("/posts/{postId}")
    public ResponseEntity<ApiResponse<CommunityPostResponse>> updatePost(
            @PathVariable UUID postId,
            @Valid @RequestBody CommunityPostUpdateRequest request,
            @AuthenticationPrincipal CommunityPrincipal principal
    ) {
        featureFlagService.requireCommunity();
        return ResponseEntity.ok(ApiResponse.success("Community post updated successfully", postService.updatePost(postId, request, principal)));
    }

    @DeleteMapping("/posts/{postId}")
    public ResponseEntity<ApiResponse<Void>> deletePost(@PathVariable UUID postId, @AuthenticationPrincipal CommunityPrincipal principal) {
        featureFlagService.requireCommunity();
        postService.deletePost(postId, principal);
        return ResponseEntity.ok(ApiResponse.success("Community post deleted successfully"));
    }

    @PostMapping("/posts/{postId}/comments")
    public ResponseEntity<ApiResponse<CommunityCommentResponse>> createComment(
            @PathVariable UUID postId,
            @Valid @RequestBody CommunityCommentRequest request,
            @AuthenticationPrincipal CommunityPrincipal principal
    ) {
        featureFlagService.requireCommunity();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Community comment created successfully", postService.createComment(postId, request, principal)));
    }

    @GetMapping("/posts/{postId}/comments")
    public ResponseEntity<ApiResponse<PageResponse<CommunityCommentResponse>>> comments(
            @PathVariable UUID postId,
            @RequestParam(defaultValue = "" + CommunityPostService.DEFAULT_PAGE) @Min(0) int page,
            @RequestParam(defaultValue = "" + CommunityPostService.DEFAULT_SIZE) @Min(1) @Max(CommunityPostService.MAX_SIZE) int size,
            @AuthenticationPrincipal CommunityPrincipal principal
    ) {
        featureFlagService.requireCommunity();
        return ResponseEntity.ok(ApiResponse.success("Community comments retrieved successfully",
                PageResponse.from(postService.comments(postId, page, size, principal))));
    }

    @PatchMapping("/comments/{commentId}")
    public ResponseEntity<ApiResponse<CommunityCommentResponse>> updateComment(
            @PathVariable UUID commentId,
            @Valid @RequestBody CommunityCommentRequest request,
            @AuthenticationPrincipal CommunityPrincipal principal
    ) {
        featureFlagService.requireCommunity();
        return ResponseEntity.ok(ApiResponse.success("Community comment updated successfully", postService.updateComment(commentId, request, principal)));
    }

    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<ApiResponse<Void>> deleteComment(@PathVariable UUID commentId, @AuthenticationPrincipal CommunityPrincipal principal) {
        featureFlagService.requireCommunity();
        postService.deleteComment(commentId, principal);
        return ResponseEntity.ok(ApiResponse.success("Community comment deleted successfully"));
    }

    @PostMapping("/posts/{postId}/votes")
    public ResponseEntity<ApiResponse<CommunityPostResponse>> vote(
            @PathVariable UUID postId,
            @Valid @RequestBody CommunityVoteRequest request,
            @AuthenticationPrincipal CommunityPrincipal principal
    ) {
        featureFlagService.requireCommunity();
        return ResponseEntity.ok(ApiResponse.success("Community poll vote recorded successfully", postService.vote(postId, request, principal)));
    }
}
