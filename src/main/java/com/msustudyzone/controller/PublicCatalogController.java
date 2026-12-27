package com.msustudyzone.controller;

import com.msustudyzone.dto.ApiResponse;
import com.msustudyzone.dto.BranchResponse;
import com.msustudyzone.dto.SemesterResponse;
import com.msustudyzone.dto.SubjectResponse;
import com.msustudyzone.service.BranchService;
import com.msustudyzone.service.SemesterService;
import com.msustudyzone.service.SubjectService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public catalog endpoints allowing students to dynamically select branches,
 * semesters, and subjects during registration and browsing.
 */
@RestController
@RequestMapping("/api/public")
public class PublicCatalogController {

    private final BranchService branchService;
    private final SemesterService semesterService;
    private final SubjectService subjectService;

    public PublicCatalogController(BranchService branchService,
                                   SemesterService semesterService,
                                   SubjectService subjectService) {
        this.branchService = branchService;
        this.semesterService = semesterService;
        this.subjectService = subjectService;
    }

    /**
     * Lists all academic branches for public selection.
     */
    @GetMapping("/branches")
    public ResponseEntity<ApiResponse<List<BranchResponse>>> getBranches() {
        return ResponseEntity.ok(ApiResponse.success(branchService.getAllBranches()));
    }

    /**
     * Lists all semesters belonging to a specific branch.
     */
    @GetMapping("/branches/{branchId}/semesters")
    public ResponseEntity<ApiResponse<List<SemesterResponse>>> getSemestersByBranch(
            @PathVariable Long branchId) {
        return ResponseEntity.ok(ApiResponse.success(semesterService.getSemestersByBranchId(branchId)));
    }

    /**
     * Lists subjects mapped to a branch and semester.
     */
    @GetMapping("/subjects")
    public ResponseEntity<ApiResponse<List<SubjectResponse>>> getSubjects(
            @RequestParam Long branchId,
            @RequestParam Long semesterId) {
        return ResponseEntity.ok(ApiResponse.success(subjectService.getSubjectsByBranchAndSemester(branchId, semesterId)));
    }
}
