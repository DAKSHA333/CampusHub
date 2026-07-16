package com.campushub.review.service;

import com.campushub.exception.ResourceNotFoundException;
import com.campushub.professor.repository.ProfessorRepository;
import com.campushub.review.entity.ReviewStatus;
import com.campushub.review.mapper.ReviewMapper;
import com.campushub.review.repository.ReviewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewQueryServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ProfessorRepository professorRepository;

    private ReviewQueryService reviewQueryService;

    @BeforeEach
    void setUp() {
        reviewQueryService = new ReviewQueryService(reviewRepository, professorRepository, new ReviewMapper());
    }

    @Test
    void findProfessorReviewsShouldUseNewestSortByDefaultAndNormalizeSemester() {
        when(professorRepository.existsById(10L)).thenReturn(true);
        when(reviewRepository.findVisibleReviewsByProfessor(
                eq(10L),
                eq(20L),
                eq("Fall 2026"),
                eq(ReviewStatus.APPROVED),
                any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of()));

        reviewQueryService.findProfessorReviews(10L, 20L, " Fall 2026 ", "newest", 0, 20);

        verify(reviewRepository).findVisibleReviewsByProfessor(
                eq(10L),
                eq(20L),
                eq("Fall 2026"),
                eq(ReviewStatus.APPROVED),
                eq(PageRequest.of(0, 20, Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")))));
    }

    @Test
    void findProfessorReviewsShouldReturn404WhenProfessorIsMissing() {
        when(professorRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> reviewQueryService.findProfessorReviews(99L, null, null, "newest", 0, 20))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Professor not found");
    }

    @Test
    void getProfessorRatingSummaryShouldRoundHalfUpAndUseNullForUnsupportedColumns() {
        when(professorRepository.existsById(10L)).thenReturn(true);
        when(reviewRepository.summarizeProfessorRatings(10L, ReviewStatus.APPROVED))
                .thenReturn(new ReviewRepository.ReviewRatingSummaryProjection() {
                    @Override
                    public long getTotalReviewCount() {
                        return 5;
                    }

                    @Override
                    public Double getAverageOverallRating() {
                        return 4.335;
                    }

                    @Override
                    public Double getAverageDifficulty() {
                        return 2.675;
                    }
                });

        var summary = reviewQueryService.getProfessorRatingSummary(10L);

        assertThat(summary.totalReviewCount()).isEqualTo(5);
        assertThat(summary.ratingsAvailable()).isTrue();
        assertThat(summary.averageOverallRating()).hasToString("4.34");
        assertThat(summary.averageDifficulty()).hasToString("2.68");
        assertThat(summary.averageTeachingQuality()).isNull();
        assertThat(summary.averageAttendanceStrictness()).isNull();
    }

    @Test
    void getProfessorRatingSummaryShouldReturnDefinedEmptySummary() {
        when(professorRepository.existsById(10L)).thenReturn(true);
        when(reviewRepository.summarizeProfessorRatings(10L, ReviewStatus.APPROVED))
                .thenReturn(new ReviewRepository.ReviewRatingSummaryProjection() {
                    @Override
                    public long getTotalReviewCount() {
                        return 0;
                    }

                    @Override
                    public Double getAverageOverallRating() {
                        return null;
                    }

                    @Override
                    public Double getAverageDifficulty() {
                        return null;
                    }
                });

        var summary = reviewQueryService.getProfessorRatingSummary(10L);

        assertThat(summary.totalReviewCount()).isZero();
        assertThat(summary.ratingsAvailable()).isFalse();
        assertThat(summary.averageOverallRating()).isNull();
        assertThat(summary.averageDifficulty()).isNull();
    }
}
