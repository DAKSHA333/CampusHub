package com.campushub.service;

import java.util.List;
import java.util.Optional;

/**
 * Shared service-layer contract for CampusHub modules.
 * Concrete services will implement business workflows on top of this foundation.
 *
 * @param <T> aggregate or DTO type handled by the service
 * @param <ID> identifier type
 */
public interface BaseService<T, ID> {

    /**
     * Finds a record by identifier.
     *
     * @param id record identifier
     * @return matching value if present
     */
    Optional<T> findById(ID id);

    /**
     * Returns all records known to the service.
     *
     * @return list of values
     */
    List<T> findAll();

    /**
     * Persists a new or updated value.
     *
     * @param value value to persist
     * @return persisted value
     */
    T save(T value);

    /**
     * Removes a record by identifier.
     *
     * @param id record identifier
     */
    void deleteById(ID id);
}