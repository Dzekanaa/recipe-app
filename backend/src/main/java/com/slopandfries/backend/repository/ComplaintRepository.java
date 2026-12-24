package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.Complaint;
import com.slopandfries.backend.model.ComplaintStatus;
import com.slopandfries.backend.model.ComplaintType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    Page<Complaint> findByReporterId(Long reporterId, Pageable pageable);

    // admin list; an empty search matches everything
    @Query("select c from Complaint c where c.status in :statuses and (:search = ''"
            + " or lower(c.targetTitle) like lower(concat('%', :search, '%'))"
            + " or lower(c.reporter.username) like lower(concat('%', :search, '%')))")
    Page<Complaint> search(@Param("statuses") Collection<ComplaintStatus> statuses,
                           @Param("search") String search, Pageable pageable);

    // all reports of one piece of content with the given status
    List<Complaint> findByTypeAndTargetIdAndStatus(ComplaintType type, Long targetId, ComplaintStatus status);

    // a user can only touch their own complaints
    Optional<Complaint> findByIdAndReporterId(Long id, Long reporterId);

    // the same user already waits for a decision about the same content
    boolean existsByReporterIdAndTypeAndTargetIdAndStatus(
            Long reporterId, ComplaintType type, Long targetId, ComplaintStatus status);
}
