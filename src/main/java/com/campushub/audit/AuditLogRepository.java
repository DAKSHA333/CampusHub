package com.campushub.audit;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence access for audit logs.
 */
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    /**
     * Counts audit entries for a target.
     *
     * @param targetType target type
     * @param targetId target identifier
     * @return audit count
     */
    long countByTargetTypeAndTargetId(String targetType, Long targetId);
}
