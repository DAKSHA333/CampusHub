package com.campushub.mapper;

/**
 * Contract for mapping between domain entities and DTOs.
 * Concrete module mappers will implement this interface or a richer variant later.
 *
 * @param <D> DTO type
 * @param <E> entity type
 */
public interface BaseMapper<D, E> {

    /**
     * Converts an entity into a DTO.
     *
     * @param entity source entity
     * @return mapped DTO
     */
    D toDto(E entity);

    /**
     * Converts a DTO into an entity.
     *
     * @param dto source DTO
     * @return mapped entity
     */
    E toEntity(D dto);
}