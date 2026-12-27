package com.msustudyzone.repository;

import com.msustudyzone.model.SyllabusUnit;

import java.util.List;
import java.util.Optional;

/**
 * Data access interface for SyllabusUnits.
 */
public interface SyllabusUnitRepository {

    Optional<SyllabusUnit> findById(Long id);

    List<SyllabusUnit> findBySubjectId(Long subjectId);

    boolean existsBySubjectIdAndUnitNumber(Long subjectId, Integer unitNumber);

    boolean existsBySubjectIdAndUnitNumberAndIdNot(Long subjectId, Integer unitNumber, Long id);

    SyllabusUnit save(SyllabusUnit unit);

    void update(SyllabusUnit unit);

    void deleteById(Long id);

    long countUnits();
}
