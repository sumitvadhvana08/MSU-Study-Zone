package com.msustudyzone.service;

import com.msustudyzone.dto.OverallProgressResponse;
import com.msustudyzone.dto.SubjectProgressResponse;
import com.msustudyzone.dto.SyllabusUnitRequest;
import com.msustudyzone.dto.SyllabusUnitResponse;
import com.msustudyzone.dto.UnitProgressResponse;
import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.exception.ForbiddenException;
import com.msustudyzone.exception.ResourceNotFoundException;
import com.msustudyzone.model.Role;
import com.msustudyzone.model.Subject;
import com.msustudyzone.model.SyllabusUnit;
import com.msustudyzone.model.User;
import com.msustudyzone.repository.StudentProgressRepository;
import com.msustudyzone.repository.SubjectRepository;
import com.msustudyzone.repository.SyllabusUnitRepository;
import com.msustudyzone.repository.UserRepository;
import com.msustudyzone.security.CustomUserDetails;
import com.msustudyzone.security.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Business service implementation for syllabus units and student progress tracker.
 */
@Service
public class SyllabusServiceImpl implements SyllabusService {

    private static final Logger log = LoggerFactory.getLogger(SyllabusServiceImpl.class);

    private final SyllabusUnitRepository syllabusUnitRepository;
    private final SubjectRepository subjectRepository;
    private final StudentProgressRepository studentProgressRepository;
    private final UserRepository userRepository;

    public SyllabusServiceImpl(SyllabusUnitRepository syllabusUnitRepository,
                               SubjectRepository subjectRepository,
                               StudentProgressRepository studentProgressRepository,
                               UserRepository userRepository) {
        this.syllabusUnitRepository = syllabusUnitRepository;
        this.subjectRepository = subjectRepository;
        this.studentProgressRepository = studentProgressRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public SyllabusUnitResponse createUnit(SyllabusUnitRequest request) {
        if (subjectRepository.findById(request.subjectId()).isEmpty()) {
            throw new ResourceNotFoundException("Subject not found with id: " + request.subjectId());
        }

        if (syllabusUnitRepository.existsBySubjectIdAndUnitNumber(request.subjectId(), request.unitNumber())) {
            throw new BadRequestException("Unit number " + request.unitNumber() + " already exists for this subject");
        }

        SyllabusUnit unit = new SyllabusUnit();
        unit.setSubjectId(request.subjectId());
        unit.setUnitNumber(request.unitNumber());
        unit.setUnitTitle(request.unitTitle().trim());

        SyllabusUnit saved = syllabusUnitRepository.save(unit);
        log.info("Created syllabus unit {} ('{}') for subject id: {}", saved.getUnitNumber(), saved.getUnitTitle(), saved.getSubjectId());
        return SyllabusUnitResponse.fromSyllabusUnit(saved);
    }

    @Override
    @Transactional
    public SyllabusUnitResponse updateUnit(Long id, SyllabusUnitRequest request) {
        SyllabusUnit existing = syllabusUnitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Syllabus unit not found with id: " + id));

        if (subjectRepository.findById(request.subjectId()).isEmpty()) {
            throw new ResourceNotFoundException("Subject not found with id: " + request.subjectId());
        }

        if (syllabusUnitRepository.existsBySubjectIdAndUnitNumberAndIdNot(request.subjectId(), request.unitNumber(), id)) {
            throw new BadRequestException("Unit number " + request.unitNumber() + " already exists for this subject");
        }

        existing.setSubjectId(request.subjectId());
        existing.setUnitNumber(request.unitNumber());
        existing.setUnitTitle(request.unitTitle().trim());

        syllabusUnitRepository.update(existing);
        log.info("Updated syllabus unit id: {}", id);
        return getUnitById(id);
    }

    @Override
    @Transactional
    public void deleteUnit(Long id) {
        if (syllabusUnitRepository.findById(id).isEmpty()) {
            throw new ResourceNotFoundException("Syllabus unit not found with id: " + id);
        }
        syllabusUnitRepository.deleteById(id);
        log.info("Deleted syllabus unit id: {}", id);
    }

    @Override
    public List<SyllabusUnitResponse> getUnitsBySubjectId(Long subjectId) {
        if (subjectRepository.findById(subjectId).isEmpty()) {
            throw new ResourceNotFoundException("Subject not found with id: " + subjectId);
        }
        return syllabusUnitRepository.findBySubjectId(subjectId)
                .stream()
                .map(SyllabusUnitResponse::fromSyllabusUnit)
                .toList();
    }

    @Override
    public SyllabusUnitResponse getUnitById(Long id) {
        return syllabusUnitRepository.findById(id)
                .map(SyllabusUnitResponse::fromSyllabusUnit)
                .orElseThrow(() -> new ResourceNotFoundException("Syllabus unit not found with id: " + id));
    }

    @Override
    public OverallProgressResponse getStudentOverallProgress(Long studentId) {
        SecurityUtils.validateOwnershipOrAdmin(studentId);

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));

        if (student.getBranchId() == null || student.getSemesterId() == null) {
            return new OverallProgressResponse(0, 0, 0, 0.0, List.of());
        }

        List<Subject> enrolledSubjects = subjectRepository.findByBranchIdAndSemesterId(student.getBranchId(), student.getSemesterId());

        List<SubjectProgressResponse> subjectProgressList = new ArrayList<>();
        int totalUnitsEnrolled = 0;
        int totalUnitsCompleted = 0;

        for (Subject subject : enrolledSubjects) {
            List<UnitProgressResponse> units = studentProgressRepository.findUnitsWithProgressByStudentAndSubject(studentId, subject.getId());
            int subjectTotal = units.size();
            int subjectCompleted = (int) units.stream().filter(UnitProgressResponse::completed).count();

            double percentage = subjectTotal > 0 ? ((double) subjectCompleted / subjectTotal) * 100.0 : 0.0;
            percentage = Math.round(percentage * 10.0) / 10.0;

            subjectProgressList.add(new SubjectProgressResponse(
                    subject.getId(),
                    subject.getName(),
                    subject.getCode(),
                    subjectTotal,
                    subjectCompleted,
                    percentage,
                    units
            ));

            totalUnitsEnrolled += subjectTotal;
            totalUnitsCompleted += subjectCompleted;
        }

        double overallPercentage = totalUnitsEnrolled > 0
                ? ((double) totalUnitsCompleted / totalUnitsEnrolled) * 100.0
                : 0.0;
        overallPercentage = Math.round(overallPercentage * 10.0) / 10.0;

        return new OverallProgressResponse(
                enrolledSubjects.size(),
                totalUnitsEnrolled,
                totalUnitsCompleted,
                overallPercentage,
                subjectProgressList
        );
    }

    @Override
    public SubjectProgressResponse getStudentSubjectProgress(Long studentId, Long subjectId) {
        SecurityUtils.validateOwnershipOrAdmin(studentId);

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + studentId));

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + subjectId));

        // Enforce academic scope for students
        if (student.getRole() == Role.STUDENT) {
            if (!Objects.equals(student.getBranchId(), subject.getBranchId()) ||
                !Objects.equals(student.getSemesterId(), subject.getSemesterId())) {
                throw new ForbiddenException("Access denied: Subject does not belong to your enrolled branch and semester");
            }
        }

        List<UnitProgressResponse> units = studentProgressRepository.findUnitsWithProgressByStudentAndSubject(studentId, subjectId);
        int total = units.size();
        int completed = (int) units.stream().filter(UnitProgressResponse::completed).count();

        double percentage = total > 0 ? ((double) completed / total) * 100.0 : 0.0;
        percentage = Math.round(percentage * 10.0) / 10.0;

        return new SubjectProgressResponse(
                subject.getId(),
                subject.getName(),
                subject.getCode(),
                total,
                completed,
                percentage,
                units
        );
    }

    @Override
    @Transactional
    public UnitProgressResponse toggleUnitProgress(Long studentId, Long unitId, boolean completed) {
        SecurityUtils.validateOwnershipOrAdmin(studentId);

        SyllabusUnit unit = syllabusUnitRepository.findById(unitId)
                .orElseThrow(() -> new ResourceNotFoundException("Syllabus unit not found with id: " + unitId));

        CustomUserDetails currentUser = SecurityUtils.getRequiredCurrentUserDetails();
        if (currentUser.getRole() == Role.STUDENT) {
            Subject subject = subjectRepository.findById(unit.getSubjectId())
                    .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + unit.getSubjectId()));

            if (!Objects.equals(currentUser.getBranchId(), subject.getBranchId()) ||
                !Objects.equals(currentUser.getSemesterId(), subject.getSemesterId())) {
                throw new ForbiddenException("Access denied: You cannot track progress for subjects outside your enrolled branch/semester");
            }
        }

        studentProgressRepository.upsertProgress(studentId, unitId, completed);
        log.info("Student {} marked unit {} completion as {}", studentId, unitId, completed);

        return new UnitProgressResponse(
                unit.getId(),
                unit.getUnitNumber(),
                unit.getUnitTitle(),
                completed,
                completed ? LocalDateTime.now() : null
        );
    }
}
