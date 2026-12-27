package com.msustudyzone.service;

import com.msustudyzone.dto.BranchRequest;
import com.msustudyzone.dto.BranchResponse;

import java.util.List;

/**
 * Service managing academic branches and departments.
 */
public interface BranchService {

    List<BranchResponse> getAllBranches();

    BranchResponse getBranchById(Long id);

    BranchResponse createBranch(BranchRequest request);

    BranchResponse updateBranch(Long id, BranchRequest request);

    void deleteBranch(Long id);
}
