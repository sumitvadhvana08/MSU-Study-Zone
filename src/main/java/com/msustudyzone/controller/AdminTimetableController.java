package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.TimetableRequest;
import com.msustudyzone.dto.TimetableResponse;
import com.msustudyzone.model.DayOfWeek;
import com.msustudyzone.service.TimetableService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Administrative endpoints for managing lecture timetable schedules.
 */
@RestController
@RequestMapping("/api/admin/timetable")
public class AdminTimetableController {

    private final TimetableService timetableService;

    public AdminTimetableController(TimetableService timetableService) {
        this.timetableService = timetableService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<TimetableResponse>>> getTimetable(
            @RequestParam Long branchId,
            @RequestParam Long semesterId,
            @RequestParam(required = false) DayOfWeek dayOfWeek) {
        List<TimetableResponse> list = timetableService.getTimetable(branchId, semesterId, dayOfWeek);
        return ResponseEntity.ok(ApiResponse.success(list));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TimetableResponse>> getEntryById(@PathVariable Long id) {
        TimetableResponse entry = timetableService.getEntryById(id);
        return ResponseEntity.ok(ApiResponse.success(entry));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TimetableResponse>> createEntry(
            @Valid @RequestBody TimetableRequest request) {
        TimetableResponse created = timetableService.createEntry(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Timetable entry created successfully", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TimetableResponse>> updateEntry(
            @PathVariable Long id,
            @Valid @RequestBody TimetableRequest request) {
        TimetableResponse updated = timetableService.updateEntry(id, request);
        return ResponseEntity.ok(ApiResponse.success("Timetable entry updated successfully", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteEntry(@PathVariable Long id) {
        timetableService.deleteEntry(id);
        return ResponseEntity.ok(ApiResponse.success("Timetable entry deleted successfully"));
    }
}
