package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.LookupEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

// Shared queries for all lookup repositories.
@NoRepositoryBean
public interface LookupRepository<T extends LookupEntity> extends JpaRepository<T, Long> {

    Optional<T> findByName(String name);

    boolean existsByName(String name);

    boolean existsByNameIgnoreCase(String name);

    // used when renaming: is the name taken by some OTHER row?
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    Page<T> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
