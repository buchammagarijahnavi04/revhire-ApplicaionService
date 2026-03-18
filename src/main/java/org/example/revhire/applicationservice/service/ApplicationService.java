package org.example.revhire.applicationservice.service;

import org.example.revhire.applicationservice.client.JobServiceClient;
import org.example.revhire.applicationservice.client.NotificationServiceClient;
import org.example.revhire.applicationservice.enums.ApplicationStatus;
import org.example.revhire.applicationservice.exception.BadRequestException;
import org.example.revhire.applicationservice.exception.ResourceNotFoundException;
import org.example.revhire.applicationservice.model.Application;
import org.example.revhire.applicationservice.repository.ApplicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final JobServiceClient jobServiceClient;
    private final NotificationServiceClient notificationServiceClient;

    @Transactional
    public Application apply(Long jobId, Long seekerId, String seekerName, String seekerEmail,
                              String jobTitle, Long employerId, String coverLetter, String resumeUrl) {
        if (applicationRepository.existsByJobIdAndSeekerId(jobId, seekerId)) {
            throw new BadRequestException("You have already applied for this job");
        }

        Application application = Application.builder()
            .jobId(jobId)
            .seekerId(seekerId)
            .seekerName(seekerName)
            .seekerEmail(seekerEmail)
            .jobTitle(jobTitle)
            .employerId(employerId)
            .coverLetter(coverLetter)
            .resumeUrl(resumeUrl)
            .status(ApplicationStatus.APPLIED)
            .build();

        application = applicationRepository.save(application);

        // Increment job applicant count via Feign
        try {
            jobServiceClient.incrementApplicantCount(jobId);
        } catch (Exception e) {
            log.warn("Failed to increment applicant count for job {}: {}", jobId, e.getMessage());
        }

        // Notify employer via Notification Service
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("type", "NEW_APPLICATION");
            payload.put("recipientId", employerId);
            payload.put("message", seekerName + " applied for '" + jobTitle + "'");
            payload.put("jobId", jobId);
            payload.put("applicationId", application.getId());
            notificationServiceClient.sendNotification(payload);
        } catch (Exception e) {
            log.warn("Failed to send notification: {}", e.getMessage());
        }

        return application;
    }

    public List<Application> getSeekerApplications(Long seekerId) {
        return applicationRepository.findBySeekerIdOrderByAppliedAtDesc(seekerId);
    }

    public List<Application> getJobApplications(Long jobId, Long employerId) {
        return applicationRepository.findByJobIdOrderByAppliedAtDesc(jobId);
    }

    public List<Application> getJobApplicationsByStatus(Long jobId, ApplicationStatus status) {
        return applicationRepository.findByJobIdAndStatus(jobId, status);
    }

    public Application getApplicationById(Long applicationId) {
        return applicationRepository.findById(applicationId)
            .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
    }

    public List<Application> getEmployerApplications(Long employerId) {
        return applicationRepository.findByEmployerIdOrderByAppliedAtDesc(employerId);
    }

    @Transactional
    public Application updateApplicationStatus(Long applicationId, Long employerId, ApplicationStatus status, String note) {
        Application application = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        if (!application.getEmployerId().equals(employerId)) {
            throw new BadRequestException("Unauthorized to update this application");
        }

        application.setStatus(status);
        if (note != null) application.setEmployerNote(note);
        application = applicationRepository.save(application);

        // Notify seeker
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("type", "APPLICATION_STATUS_UPDATE");
            payload.put("recipientId", application.getSeekerId());
            payload.put("recipientEmail", application.getSeekerEmail());
            payload.put("message", "Your application for '" + application.getJobTitle() + "' has been " + status.name().toLowerCase().replace("_", " "));
            payload.put("applicationId", applicationId);
            payload.put("status", status.name());
            notificationServiceClient.sendNotification(payload);
        } catch (Exception e) {
            log.warn("Failed to send status update notification: {}", e.getMessage());
        }

        return application;
    }

    @Transactional
    public void bulkUpdateStatus(Long jobId, Long employerId, List<Long> applicationIds, ApplicationStatus status) {
        applicationIds.forEach(id -> {
            applicationRepository.findById(id).ifPresent(app -> {
                if (app.getEmployerId().equals(employerId)) {
                    app.setStatus(status);
                    applicationRepository.save(app);
                }
            });
        });
    }

    @Transactional
    public void bulkUpdateStatusByIds(Long employerId, List<Long> applicationIds, ApplicationStatus status) {
        applicationIds.forEach(id -> {
            applicationRepository.findById(id).ifPresent(app -> {
                if (app.getEmployerId().equals(employerId)) {
                    app.setStatus(status);
                    applicationRepository.save(app);
                }
            });
        });
    }

    @Transactional
    public void withdraw(Long applicationId, Long seekerId, String reason) {
        Application application = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        if (!application.getSeekerId().equals(seekerId)) {
            throw new BadRequestException("Unauthorized");
        }

        if (application.getStatus() == ApplicationStatus.HIRED) {
            throw new BadRequestException("Cannot withdraw from an accepted offer");
        }

        application.setStatus(ApplicationStatus.WITHDRAWN);
        application.setWithdrawalReason(reason);
        applicationRepository.save(application);
    }

    public Map<String, Object> getSeekerStats(Long seekerId) {
        long total = applicationRepository.countBySeekerId(seekerId);
        long active = applicationRepository.countBySeekerIdAndStatus(seekerId, ApplicationStatus.APPLIED) +
                      applicationRepository.countBySeekerIdAndStatus(seekerId, ApplicationStatus.UNDER_REVIEW) +
                      applicationRepository.countBySeekerIdAndStatus(seekerId, ApplicationStatus.SHORTLISTED);
        long rejected = applicationRepository.countBySeekerIdAndStatus(seekerId, ApplicationStatus.REJECTED);
        long hired = applicationRepository.countBySeekerIdAndStatus(seekerId, ApplicationStatus.HIRED);

        return Map.of("total", total, "active", active, "rejected", rejected, "hired", hired);
    }

    public List<Application> searchApplications(String query) {
        if (query == null || query.isBlank()) {
            return applicationRepository.findAll();
        }
        String lowered = query.toLowerCase();
        return applicationRepository.findAll().stream()
            .filter(app ->
                (app.getSeekerName() != null && app.getSeekerName().toLowerCase().contains(lowered)) ||
                (app.getJobTitle() != null && app.getJobTitle().toLowerCase().contains(lowered)) ||
                (app.getSeekerEmail() != null && app.getSeekerEmail().toLowerCase().contains(lowered))
            )
            .toList();
    }

    public List<Map<String, Object>> getStatusHistory(Long applicationId) {
        Application app = getApplicationById(applicationId);
        List<Map<String, Object>> history = new ArrayList<>();
        history.add(Map.of(
            "id", 1L,
            "status", app.getStatus().name(),
            "createdAt", app.getUpdatedAt() != null ? app.getUpdatedAt().toString() : app.getAppliedAt().toString()
        ));
        return history;
    }

    public long getTotalCount() {
        return applicationRepository.count();
    }

    public long getTodayCount() {
        return applicationRepository.countByAppliedAtAfter(LocalDateTime.now().with(LocalTime.MIN));
    }
}
