package com.msustudyzone.repository;

import com.msustudyzone.model.Branch;

import java.util.List;
import java.util.Optional;

/**
 * Data access interface for Branches.
 */
public interface BranchRepository {

    Optional<Branch> findById(Long id);

    Optional<Branch> findByName(String name);

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    List<Branch> findAll();

    Branch save(Branch branch);

    void update(Branch branch);

    void deleteById(Long id);

    long countBranches();
}
