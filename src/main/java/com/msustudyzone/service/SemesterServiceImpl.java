package com.msustudyzone.service;

import com.msustudyzone.dto.SemesterRequest;
import com.msustudyzone.dto.SemesterResponse;
import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.exception.ResourceNotFoundException;
import com.msustudyzone.model.Semester;
import com.msustudyzone.repository.BranchRepository;
import com.msustudyzone.repository.SemesterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business service implementation for academic semesters.
 */
@Service
public class SemesterServiceImpl implements SemesterService {

    private static final Logger log = LoggerFactory.getLogger(SemesterServiceImpl.class);

    private final SemesterRepository semesterRepository;
    private final BranchRepository branchRepository;

    public SemesterServiceImpl(SemesterRepository semesterRepository, BranchRepository branchRepository) {
        this.semesterRepository = semesterRepository;
        this.branchRepository = branchRepository;
    }

    @Override
    public List<SemesterResponse> getSemestersByBranchId(Long branchId) {
        if (branchId == null) {
            throw new BadRequestException("Branch ID is required to fetch semesters");
        }
        return semesterRepository.findByBranchId(branchId)
                .stream()
                .map(SemesterResponse::fromSemester)
                .toList();
    }

    @Override
    public SemesterResponse getSemesterById(Long id) {
        return semesterRepository.findById(id)
                .map(SemesterResponse::fromSemester)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found with id: " + id));
    }

    @Override
    @Transactional
    public SemesterResponse createSemester(SemesterRequest request) {
        if (branchRepository.findById(request.branchId()).isEmpty()) {
            throw new ResourceNotFoundException("Branch not found with id: " + request.branchId());
        }

        if (semesterRepository.existsByBranchIdAndSemesterNumber(request.branchId(), request.semesterNumber())) {
            throw new BadRequestException("Semester " + request.semesterNumber() + " already exists for this branch");
        }

        Semester semester = new Semester();
        semester.setSemesterNumber(request.semesterNumber());
        semester.setBranchId(request.branchId());

        Semester saved = semesterRepository.save(semester);
        log.info("Created semester {} for branch id: {}", saved.getSemesterNumber(), saved.getBranchId());
        return SemesterResponse.fromSemester(saved);
    }

    @Override
    @Transactional
    public SemesterResponse updateSemester(Long id, SemesterRequest request) {
        Semester existing = semesterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found with id: " + id));

        if (branchRepository.findById(request.branchId()).isEmpty()) {
            throw new ResourceNotFoundException("Branch not found with id: " + request.branchId());
        }

        if (semesterRepository.existsByBranchIdAndSemesterNumberAndIdNot(request.branchId(), request.semesterNumber(), id)) {
            throw new BadRequestException("Semester " + request.semesterNumber() + " already exists for this branch");
        }

        existing.setSemesterNumber(request.semesterNumber());
        existing.setBranchId(request.branchId());

        semesterRepository.update(existing);
        log.info("Updated semester id: {} to semester {} for branch id: {}", id, request.semesterNumber(), request.branchId());
        return getSemesterById(id);
    }

    @Override
    @Transactional
    public void deleteSemester(Long id) {
        if (semesterRepository.findById(id).isEmpty()) {
            throw new ResourceNotFoundException("Semester not found with id: " + id);
        }
        semesterRepository.deleteById(id);
        log.info("Deleted semester with id: {}", id);
    }
}
