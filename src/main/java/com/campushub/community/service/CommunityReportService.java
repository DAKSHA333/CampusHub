package com.campushub.community.service;

import com.campushub.community.dto.CommunityReportRequest;
import com.campushub.community.dto.CommunityReportResponse;
import com.campushub.community.entity.AnonymousSession;
import com.campushub.community.entity.CommunityCommentStatus;
import com.campushub.community.entity.CommunityContentStatus;
import com.campushub.community.entity.CommunityReport;
import com.campushub.community.entity.CommunityReportStatus;
import com.campushub.community.entity.CommunityReportTargetType;
import com.campushub.community.mapper.CommunityMapper;
import com.campushub.community.repository.CommunityCommentRepository;
import com.campushub.community.repository.CommunityPostRepository;
import com.campushub.community.repository.CommunityReportRepository;
import com.campushub.community.session.CommunityPrincipal;
import com.campushub.community.session.CommunitySessionService;
import com.campushub.exception.ConflictException;
import com.campushub.exception.ResourceNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommunityReportService {

    private final CommunityReportRepository reportRepository;
    private final CommunityPostRepository postRepository;
    private final CommunityCommentRepository commentRepository;
    private final CommunitySessionService sessionService;
    private final CommunityMapper mapper;

    public CommunityReportService(
            CommunityReportRepository reportRepository,
            CommunityPostRepository postRepository,
            CommunityCommentRepository commentRepository,
            CommunitySessionService sessionService,
            CommunityMapper mapper
    ) {
        this.reportRepository = reportRepository;
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.sessionService = sessionService;
        this.mapper = mapper;
    }

    @Transactional
    public CommunityReportResponse createReport(CommunityReportRequest request, CommunityPrincipal principal) {
        AnonymousSession session = sessionService.requireSession(principal);
        verifyTarget(request);
        if (reportRepository.existsByReporterSessionAndTargetTypeAndTargetPublicIdAndStatus(
                session, request.targetType(), request.targetPublicId(), CommunityReportStatus.OPEN)) {
            throw new ConflictException("COMMUNITY_REPORT_DUPLICATE");
        }
        try {
            CommunityReport report = new CommunityReport();
            report.setReporterSession(session);
            report.setTargetType(request.targetType());
            report.setTargetPublicId(request.targetPublicId());
            report.setReason(request.reason());
            report.setDetails(request.details() == null || request.details().isBlank() ? null : request.details().trim());
            return mapper.toReportResponse(reportRepository.saveAndFlush(report));
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("COMMUNITY_REPORT_DUPLICATE");
        }
    }

    private void verifyTarget(CommunityReportRequest request) {
        if (request.targetType() == CommunityReportTargetType.POST) {
            if (!postRepository.existsByPublicIdAndStatus(request.targetPublicId(), CommunityContentStatus.ACTIVE)) {
                throw new ResourceNotFoundException("COMMUNITY_POST_NOT_FOUND");
            }
            return;
        }
        if (!commentRepository.existsByPublicIdAndStatus(request.targetPublicId(), CommunityCommentStatus.ACTIVE)) {
            throw new ResourceNotFoundException("COMMUNITY_COMMENT_NOT_FOUND");
        }
    }
}
