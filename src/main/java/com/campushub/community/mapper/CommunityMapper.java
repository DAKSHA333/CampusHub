package com.campushub.community.mapper;

import com.campushub.community.dto.CommunityCommentResponse;
import com.campushub.community.dto.CommunityPollOptionResponse;
import com.campushub.community.dto.CommunityPostResponse;
import com.campushub.community.dto.CommunityReportResponse;
import com.campushub.community.entity.CommunityComment;
import com.campushub.community.entity.CommunityCommentStatus;
import com.campushub.community.entity.CommunityPollOption;
import com.campushub.community.entity.CommunityPollVote;
import com.campushub.community.entity.CommunityPost;
import com.campushub.community.entity.CommunityReport;
import com.campushub.community.session.CommunityPrincipal;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
public class CommunityMapper {

    public CommunityPostResponse toPostResponse(
            CommunityPost post,
            CommunityPrincipal currentSession,
            List<CommunityPollOption> options,
            CommunityPollVote currentVote,
            boolean includeBody
    ) {
        boolean owned = currentSession != null && post.getAnonymousSession().getId().equals(currentSession.sessionId());
        List<CommunityPollOptionResponse> pollOptions = pollOptions(options, currentVote);
        return new CommunityPostResponse(
                post.getPublicId(),
                post.getType(),
                post.getTitle(),
                includeBody ? post.getBody() : null,
                preview(post.getBody()),
                post.getAnonymousSession().getPublicId(),
                post.getAnonymousSession().getDisplayName(),
                post.getCommentCount(),
                post.getVoteCount(),
                post.getCreatedAt(),
                post.getUpdatedAt(),
                owned,
                pollOptions
        );
    }

    public CommunityCommentResponse toCommentResponse(CommunityComment comment, CommunityPrincipal currentSession) {
        boolean deleted = comment.getStatus() == CommunityCommentStatus.DELETED;
        boolean owned = currentSession != null && comment.getAnonymousSession().getId().equals(currentSession.sessionId());
        return new CommunityCommentResponse(
                comment.getPublicId(),
                comment.getParentComment() == null ? null : comment.getParentComment().getPublicId(),
                deleted ? "[deleted]" : comment.getBody(),
                comment.getAnonymousSession().getPublicId(),
                comment.getAnonymousSession().getDisplayName(),
                comment.getCreatedAt(),
                comment.getUpdatedAt(),
                owned,
                deleted
        );
    }

    public CommunityReportResponse toReportResponse(CommunityReport report) {
        return new CommunityReportResponse(
                report.getPublicId(),
                report.getTargetType(),
                report.getTargetPublicId(),
                report.getReason(),
                report.getStatus(),
                report.getCreatedAt()
        );
    }

    private List<CommunityPollOptionResponse> pollOptions(List<CommunityPollOption> options, CommunityPollVote currentVote) {
        if (options == null || options.isEmpty()) {
            return List.of();
        }
        int total = options.stream().mapToInt(CommunityPollOption::getVoteCount).sum();
        Set<UUID> selected = currentVote == null ? Set.of() : Set.of(currentVote.getPollOption().getPublicId());
        return options.stream()
                .map(option -> new CommunityPollOptionResponse(
                        option.getPublicId(),
                        option.getText(),
                        option.getDisplayOrder(),
                        option.getVoteCount(),
                        total == 0 ? 0 : Math.round(option.getVoteCount() * 100.0f / total),
                        selected.contains(option.getPublicId())
                ))
                .toList();
    }

    private String preview(String body) {
        if (body == null) {
            return "";
        }
        String normalized = body.replaceAll("\\s+", " ").trim();
        return normalized.length() <= 220 ? normalized : normalized.substring(0, 217) + "...";
    }
}
