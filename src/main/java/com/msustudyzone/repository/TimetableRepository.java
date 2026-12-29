package com.msustudyzone.repository;

import com.msustudyzone.model.DayOfWeek;
import com.msustudyzone.model.TimetableEntry;

import java.util.List;
import java.util.Optional;

/**
 * Data access interface for Timetable schedule entries.
 */
public interface TimetableRepository {

    Optional<TimetableEntry> findById(Long id);

    List<TimetableEntry> findByBranchAndSemester(Long branchId, Long semesterId, DayOfWeek dayOfWeek);

    List<TimetableEntry> findUpcomingByBranchAndSemester(Long branchId, Long semesterId, int limit);

    TimetableEntry save(TimetableEntry entry);

    void update(TimetableEntry entry);

    void deleteById(Long id);

    long countTimetableEntries();
}
