package com.msustudyzone.service;

import com.msustudyzone.dto.TimetableRequest;
import com.msustudyzone.dto.TimetableResponse;
import com.msustudyzone.model.DayOfWeek;

import java.util.List;

/**
 * Service managing lecture schedules and student timetable lookups.
 */
public interface TimetableService {

    TimetableResponse createEntry(TimetableRequest request);

    TimetableResponse updateEntry(Long id, TimetableRequest request);

    void deleteEntry(Long id);

    TimetableResponse getEntryById(Long id);

    List<TimetableResponse> getTimetable(Long branchId, Long semesterId, DayOfWeek dayOfWeek);

    List<TimetableResponse> getStudentTimetable(DayOfWeek dayOfWeek);
}
