package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.Complaint;
import com.slopandfries.backend.model.ComplaintStatus;
import com.slopandfries.backend.model.ComplaintType;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    Page<Complaint> findByReporterId(Long reporterId, Pageable pageable);

    Page<Complaint> findByStatusIn(Collection<ComplaintStatus> statuses, Pageable pageable);

    // a user can only touch their own complaints
    Optional<Complaint> findByIdAndReporterId(Long id, Long reporterId);

    // the same user already waits for a decision about the same content
    boolean existsByReporterIdAndTypeAndTargetIdAndStatus(
            Long reporterId, ComplaintType type, Long targetId, ComplaintStatus status);
}
