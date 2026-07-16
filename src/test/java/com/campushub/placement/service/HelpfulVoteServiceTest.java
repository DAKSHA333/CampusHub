package com.campushub.placement.service;

import com.campushub.auth.entity.Role;
import com.campushub.exception.ResourceNotFoundException;
import com.campushub.placement.entity.HelpfulVote;
import com.campushub.placement.entity.PlacementEntry;
import com.campushub.placement.repository.HelpfulVoteRepository;
import com.campushub.placement.repository.PlacementEntryRepository;
import com.campushub.user.entity.User;
import com.campushub.user.repository.UserRepository;
import com.campushub.user.service.VerifiedAccountGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HelpfulVoteServiceTest {

    @Mock
    private HelpfulVoteRepository helpfulVoteRepository;

    @Mock
    private PlacementEntryRepository placementEntryRepository;

    @Mock
    private UserRepository userRepository;

    private HelpfulVoteService helpfulVoteService;

    @BeforeEach
    void setUp() {
        helpfulVoteService = new HelpfulVoteService(helpfulVoteRepository, placementEntryRepository, userRepository, new VerifiedAccountGuard());
    }

    @Test
    void addVoteShouldCreateVoteAndRefreshCount() {
        User user = user();
        PlacementEntry entry = entry();
        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(user));
        when(placementEntryRepository.findById(100L)).thenReturn(Optional.of(entry));
        when(helpfulVoteRepository.existsByUser_IdAndPlacementEntry_Id(user.getId(), entry.getId()))
                .thenReturn(false)
                .thenReturn(true);
        when(helpfulVoteRepository.countByPlacementEntry_Id(entry.getId())).thenReturn(1L);

        var response = helpfulVoteService.addVote(100L, "student@example.com");

        assertThat(response.entryId()).isEqualTo(100L);
        assertThat(response.helpfulCount()).isEqualTo(1);
        assertThat(response.votedByCurrentUser()).isTrue();
        assertThat(entry.getHelpfulCount()).isEqualTo(1);
        verify(helpfulVoteRepository).saveAndFlush(argThat(vote ->
                vote.getUser().getId().equals(user.getId())
                        && vote.getPlacementEntry().getId().equals(entry.getId())));
        verify(placementEntryRepository).save(entry);
    }

    @Test
    void addVoteShouldTreatDuplicateAsIdempotentSuccess() {
        User user = user();
        PlacementEntry entry = entry();
        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(user));
        when(placementEntryRepository.findById(100L)).thenReturn(Optional.of(entry));
        when(helpfulVoteRepository.existsByUser_IdAndPlacementEntry_Id(user.getId(), entry.getId()))
                .thenReturn(false)
                .thenReturn(true);
        when(helpfulVoteRepository.saveAndFlush(any(HelpfulVote.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));
        when(placementEntryRepository.existsById(entry.getId())).thenReturn(true);
        when(helpfulVoteRepository.countByPlacementEntry_Id(entry.getId())).thenReturn(1L);

        var response = helpfulVoteService.addVote(100L, "student@example.com");

        assertThat(response.helpfulCount()).isEqualTo(1);
        assertThat(response.votedByCurrentUser()).isTrue();
    }

    @Test
    void removeVoteShouldBeIdempotentAndRefreshCount() {
        User user = user();
        PlacementEntry entry = entry();
        HelpfulVote vote = new HelpfulVote();
        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(user));
        when(placementEntryRepository.findById(100L)).thenReturn(Optional.of(entry));
        when(helpfulVoteRepository.findByUser_IdAndPlacementEntry_Id(user.getId(), entry.getId()))
                .thenReturn(Optional.of(vote))
                .thenReturn(Optional.empty());
        when(helpfulVoteRepository.existsByUser_IdAndPlacementEntry_Id(user.getId(), entry.getId())).thenReturn(false);
        when(helpfulVoteRepository.countByPlacementEntry_Id(entry.getId())).thenReturn(0L);

        var response = helpfulVoteService.removeVote(100L, "student@example.com");
        assertThat(response.helpfulCount()).isZero();
        assertThat(response.votedByCurrentUser()).isFalse();
        verify(helpfulVoteRepository).delete(vote);

        helpfulVoteService.removeVote(100L, "student@example.com");
        verify(helpfulVoteRepository, org.mockito.Mockito.times(2)).flush();
    }

    @Test
    void getVoteStateShouldSupportAnonymousAndAuthenticatedRequests() {
        User user = user();
        PlacementEntry entry = entry();
        when(placementEntryRepository.findById(100L)).thenReturn(Optional.of(entry));
        when(helpfulVoteRepository.countByPlacementEntry_Id(entry.getId())).thenReturn(2L);

        assertThat(helpfulVoteService.getVoteState(100L).votedByCurrentUser()).isFalse();

        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(user));
        when(helpfulVoteRepository.existsByUser_IdAndPlacementEntry_Id(user.getId(), entry.getId())).thenReturn(true);
        var response = helpfulVoteService.getVoteState(100L, "student@example.com");

        assertThat(response.helpfulCount()).isEqualTo(2);
        assertThat(response.votedByCurrentUser()).isTrue();
    }

    @Test
    void operationsShouldReturn404ForMissingEntryOrUser() {
        when(userRepository.findByEmailIgnoreCase("missing@example.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> helpfulVoteService.addVote(100L, "missing@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Authenticated user not found");

        when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(user()));
        when(placementEntryRepository.findById(404L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> helpfulVoteService.addVote(404L, "student@example.com"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Placement entry not found");
    }

    private User user() {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", 1L);
        user.setFullName("Test Student");
        user.setEmail("student@example.com");
        user.setPassword("encoded");
        user.setRole(Role.STUDENT);
        user.setEnabled(true);
        user.setVerified(true);
        return user;
    }

    private PlacementEntry entry() {
        PlacementEntry entry = new PlacementEntry();
        ReflectionTestUtils.setField(entry, "id", 100L);
        entry.setHelpfulCount(0);
        return entry;
    }
}
