package com.msustudyzone.service;

import com.msustudyzone.dto.SubjectRequest;
import com.msustudyzone.dto.SubjectResponse;
import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.exception.ResourceNotFoundException;
import com.msustudyzone.model.Semester;
import com.msustudyzone.model.Subject;
import com.msustudyzone.repository.BranchRepository;
import com.msustudyzone.repository.SemesterRepository;
import com.msustudyzone.repository.SubjectRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * Business service implementation for academic subjects.
 */
@Service
public class SubjectServiceImpl implements SubjectService {

    private static final Logger log = LoggerFactory.getLogger(SubjectServiceImpl.class);

    private final SubjectRepository subjectRepository;
    private final BranchRepository branchRepository;
    private final SemesterRepository semesterRepository;

    public SubjectServiceImpl(SubjectRepository subjectRepository,
                              BranchRepository branchRepository,
                              SemesterRepository semesterRepository) {
        this.subjectRepository = subjectRepository;
        this.branchRepository = branchRepository;
        this.semesterRepository = semesterRepository;
    }

    @Override
    public List<SubjectResponse> getAllSubjects(Long branchId, Long semesterId, String search) {
        return subjectRepository.findAll(branchId, semesterId, search)
                .stream()
                .map(SubjectResponse::fromSubject)
                .toList();
    }

    @Override
    public List<SubjectResponse> getSubjectsByBranchAndSemester(Long branchId, Long semesterId) {
        if (branchId == null || semesterId == null) {
            throw new BadRequestException("Both branch ID and semester ID are required");
        }
        return subjectRepository.findByBranchIdAndSemesterId(branchId, semesterId)
                .stream()
                .map(SubjectResponse::fromSubject)
                .toList();
    }

    @Override
    public SubjectResponse getSubjectById(Long id) {
        return subjectRepository.findById(id)
                .map(SubjectResponse::fromSubject)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + id));
    }

    @Override
    @Transactional
    public SubjectResponse createSubject(SubjectRequest request) {
        validateBranchAndSemester(request.branchId(), request.semesterId());

        if (subjectRepository.existsByBranchIdAndSemesterIdAndCode(request.branchId(), request.semesterId(), request.code())) {
            throw new BadRequestException("A subject with code '" + request.code() + "' already exists in this semester");
        }

        Subject subject = new Subject();
        subject.setName(request.name().trim());
        subject.setCode(request.code().trim().toUpperCase());
        subject.setBranchId(request.branchId());
        subject.setSemesterId(request.semesterId());

        Subject saved = subjectRepository.save(subject);
        log.info("Created subject '{}' ({}) with id: {}", saved.getName(), saved.getCode(), saved.getId());
        return SubjectResponse.fromSubject(saved);
    }

    @Override
    @Transactional
    public SubjectResponse updateSubject(Long id, SubjectRequest request) {
        Subject existing = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found with id: " + id));

        validateBranchAndSemester(request.branchId(), request.semesterId());

        if (subjectRepository.existsByBranchIdAndSemesterIdAndCodeAndIdNot(request.branchId(), request.semesterId(), request.code(), id)) {
            throw new BadRequestException("Another subject with code '" + request.code() + "' already exists in this semester");
        }

        existing.setName(request.name().trim());
        existing.setCode(request.code().trim().toUpperCase());
        existing.setBranchId(request.branchId());
        existing.setSemesterId(request.semesterId());

        subjectRepository.update(existing);
        log.info("Updated subject id: {}", id);
        return getSubjectById(id);
    }

    @Override
    @Transactional
    public void deleteSubject(Long id) {
        if (subjectRepository.findById(id).isEmpty()) {
            throw new ResourceNotFoundException("Subject not found with id: " + id);
        }
        subjectRepository.deleteById(id);
        log.info("Deleted subject with id: {}", id);
    }

    private void validateBranchAndSemester(Long branchId, Long semesterId) {
        if (branchRepository.findById(branchId).isEmpty()) {
            throw new ResourceNotFoundException("Branch not found with id: " + branchId);
        }

        Semester semester = semesterRepository.findById(semesterId)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found with id: " + semesterId));

        if (!Objects.equals(semester.getBranchId(), branchId)) {
            throw new BadRequestException("Semester " + semester.getSemesterNumber() + " does not belong to the selected branch");
        }
    }
}
