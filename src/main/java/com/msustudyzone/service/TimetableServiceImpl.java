package com.msustudyzone.service;

import com.msustudyzone.dto.TimetableRequest;
import com.msustudyzone.dto.TimetableResponse;
import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.exception.ResourceNotFoundException;
import com.msustudyzone.model.DayOfWeek;
import com.msustudyzone.model.Semester;
import com.msustudyzone.model.Subject;
import com.msustudyzone.model.TimetableEntry;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.BranchRepository;
import com.msustudyzone.repository.SemesterRepository;
import com.msustudyzone.repository.SubjectRepository;
import com.msustudyzone.repository.TimetableRepository;
import com.msustudyzone.repository.UserRepository;
import com.msustudyzone.security.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * Business service implementation for lecture timetable scheduling.
 */
@Service
public class TimetableServiceImpl implements TimetableService {

    private static final Logger log = LoggerFactory.getLogger(TimetableServiceImpl.class);

    private final TimetableRepository timetableRepository;
    private final BranchRepository branchRepository;
    private final SemesterRepository semesterRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;

    public TimetableServiceImpl(TimetableRepository timetableRepository,
                                BranchRepository branchRepository,
                                SemesterRepository semesterRepository,
                                SubjectRepository subjectRepository,
                                UserRepository userRepository) {
        this.timetableRepository = timetableRepository;
        this.branchRepository = branchRepository;
        this.semesterRepository = semesterRepository;
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public TimetableResponse createEntry(TimetableRequest request) {
        validateTimetableRequest(request);

        TimetableEntry entry = new TimetableEntry();
        mapRequestToEntity(request, entry);

        TimetableEntry saved = timetableRepository.save(entry);
        log.info("Created timetable entry id: {} for subject: {} on {}", saved.getId(), saved.getSubjectId(), saved.getDayOfWeek());
        return TimetableResponse.fromTimetable(saved);
    }

    @Override
    @Transactional
    public TimetableResponse updateEntry(Long id, TimetableRequest request) {
        TimetableEntry existing = timetableRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found with id: " + id));

        validateTimetableRequest(request);
        mapRequestToEntity(request, existing);

        timetableRepository.update(existing);
        log.info("Updated timetable entry id: {}", id);
        return getEntryById(id);
    }

    @Override
    @Transactional
    public void deleteEntry(Long id) {
        if (timetableRepository.findById(id).isEmpty()) {
            throw new ResourceNotFoundException("Timetable entry not found with id: " + id);
        }
        timetableRepository.deleteById(id);
        log.info("Deleted timetable entry id: {}", id);
    }

    @Override
    public TimetableResponse getEntryById(Long id) {
        return timetableRepository.findById(id)
                .map(TimetableResponse::fromTimetable)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable entry not found with id: " + id));
    }

    @Override
    public List<TimetableResponse> getTimetable(Long branchId, Long semesterId, DayOfWeek dayOfWeek) {
        if (branchId == null || semesterId == null) {
            throw new BadRequestException("Both branch ID and semester ID are required");
        }
        return timetableRepository.findByBranchAndSemester(branchId, semesterId, dayOfWeek)
                .stream()
                .map(TimetableResponse::fromTimetable)
                .toList();
    }

    @Override
    public List<TimetableResponse> getStudentTimetable(DayOfWeek dayOfWeek) {
        Long studentId = SecurityUtils.getCurrentUserId();
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));
        if (student.getBranchId() == null || student.getSemesterId() == null) {
            throw new BadRequestException("Your account is not assigned to a branch or semester. Please complete your profile first.");
        }
        return getTimetable(student.getBranchId(), student.getSemesterId(), dayOfWeek);
    }

    private void validateTimetableRequest(TimetableRequest request) {
        if (!request.startTime().isBefore(request.endTime())) {
            throw new BadRequestException("Lecture start time (" + request.startTime() + ") must be before end time (" + request.endTime() + ")");
        }

        if (branchRepository.findById(request.branchId()).isEmpty()) {
            throw new ResourceNotFoundException("Branch not found with id: " + request.branchId());
        }

        Semester semester = semesterRepository.findById(request.semesterId())
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found with id: " + request.semesterId()));

        if (!Objects.equals(semester.getBranchId(), request.branchId())) {
            throw new BadRequestException("Selected semester does not belong to the selected branch");
        }

        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + request.subjectId()));

        if (!Objects.equals(subject.getBranchId(), request.branchId()) || !Objects.equals(subject.getSemesterId(), request.semesterId())) {
            throw new BadRequestException("Selected subject does not belong to the specified branch and semester");
        }
    }

    private void mapRequestToEntity(TimetableRequest request, TimetableEntry entry) {
        entry.setBranchId(request.branchId());
        entry.setSemesterId(request.semesterId());
        entry.setSubjectId(request.subjectId());
        entry.setDayOfWeek(request.dayOfWeek());
        entry.setLectureDate(request.lectureDate());
        entry.setStartTime(request.startTime());
        entry.setEndTime(request.endTime());
        entry.setClassroom(request.classroom().trim());
        entry.setFacultyName(request.facultyName() != null ? request.facultyName().trim() : null);
    }
}
