package com.campushub.repository;

import com.campushub.audit.BaseEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.UUID;

/**
 * Shared base repository contract for all JPA-backed CampusHub entities.
 * Feature repositories will extend this interface to inherit common persistence behavior.
 *
 * @param <T> entity type
 */
@NoRepositoryBean
public interface BaseRepository<T extends BaseEntity> extends JpaRepository<T, UUID> {
}