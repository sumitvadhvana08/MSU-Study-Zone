package com.msustudyzone.service;

import com.msustudyzone.dto.BranchRequest;
import com.msustudyzone.dto.BranchResponse;
import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.exception.ResourceNotFoundException;
import com.msustudyzone.model.Branch;
import com.msustudyzone.repository.BranchRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business service implementation for academic branches.
 */
@Service
public class BranchServiceImpl implements BranchService {

    private static final Logger log = LoggerFactory.getLogger(BranchServiceImpl.class);

    private final BranchRepository branchRepository;

    public BranchServiceImpl(BranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    @Override
    public List<BranchResponse> getAllBranches() {
        return branchRepository.findAll()
                .stream()
                .map(BranchResponse::fromBranch)
                .toList();
    }

    @Override
    public BranchResponse getBranchById(Long id) {
        return branchRepository.findById(id)
                .map(BranchResponse::fromBranch)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found with id: " + id));
    }

    @Override
    @Transactional
    public BranchResponse createBranch(BranchRequest request) {
        if (branchRepository.existsByName(request.name())) {
            throw new BadRequestException("A branch with the name '" + request.name() + "' already exists");
        }

        Branch branch = new Branch();
        branch.setName(request.name().trim());
        branch.setDescription(request.description());

        Branch saved = branchRepository.save(branch);
        log.info("Created new branch with id: {} and name: '{}'", saved.getId(), saved.getName());
        return BranchResponse.fromBranch(saved);
    }

    @Override
    @Transactional
    public BranchResponse updateBranch(Long id, BranchRequest request) {
        Branch branch = branchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found with id: " + id));

        if (branchRepository.existsByNameAndIdNot(request.name(), id)) {
            throw new BadRequestException("Another branch with the name '" + request.name() + "' already exists");
        }

        branch.setName(request.name().trim());
        branch.setDescription(request.description());

        branchRepository.update(branch);
        log.info("Updated branch with id: {}", id);
        return BranchResponse.fromBranch(branch);
    }

    @Override
    @Transactional
    public void deleteBranch(Long id) {
        if (branchRepository.findById(id).isEmpty()) {
            throw new ResourceNotFoundException("Branch not found with id: " + id);
        }
        branchRepository.deleteById(id);
        log.info("Deleted branch with id: {}", id);
    }
}
