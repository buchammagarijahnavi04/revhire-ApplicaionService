package org.example.revhire.applicationservice.repository;

import org.example.revhire.applicationservice.enums.ApplicationStatus;
import org.example.revhire.applicationservice.model.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findBySeekerIdOrderByAppliedAtDesc(Long seekerId);
    List<Application> findByJobIdOrderByAppliedAtDesc(Long jobId);
    List<Application> findByEmployerIdOrderByAppliedAtDesc(Long employerId);
    Optional<Application> findByJobIdAndSeekerId(Long jobId, Long seekerId);
    boolean existsByJobIdAndSeekerId(Long jobId, Long seekerId);

    long countBySeekerId(Long seekerId);
    long countBySeekerIdAndStatus(Long seekerId, ApplicationStatus status);
    long countByEmployerId(Long employerId);

    @Query("SELECT a FROM Application a WHERE a.jobId = :jobId AND a.status = :status")
    List<Application> findByJobIdAndStatus(@Param("jobId") Long jobId, @Param("status") ApplicationStatus status);

    long countByAppliedAtAfter(LocalDateTime since);
}
