package org.example.revhire.applicationservice.controller;

import org.example.revhire.applicationservice.enums.ApplicationStatus;
import org.example.revhire.applicationservice.model.Application;
import org.example.revhire.applicationservice.service.ApplicationService;
import org.example.revhire.applicationservice.dto.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
@Tag(name = "Applications", description = "Job application management APIs")
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping
    @Operation(summary = "Apply for a job (one-click apply)")
    public ResponseEntity<Application> apply(
        @RequestHeader("X-User-Id") Long seekerId,
        @RequestHeader("X-User-Email") String seekerEmail,
        @RequestBody Map<String, Object> body
    ) {
        Application application = applicationService.apply(
            Long.parseLong(body.get("jobId").toString()),
            seekerId,
            (String) body.get("seekerName"),
            seekerEmail,
            (String) body.get("jobTitle"),
            Long.parseLong(body.get("employerId").toString()),
            (String) body.get("coverLetter"),
            (String) body.get("resumeUrl")
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(application);
    }

    @GetMapping("/my")
    @Operation(summary = "Get all applications by current seeker")
    public ResponseEntity<ApiResponse<List<Application>>> getMyApplications(
        @RequestHeader("X-User-Id") Long seekerId
    ) {
        return ResponseEntity.ok(ApiResponse.success("Success", applicationService.getSeekerApplications(seekerId)));
    }

    @GetMapping("/seeker/{id}")
    @Operation(summary = "Alias for getMyApplications for frontend compatibility")
    public ResponseEntity<ApiResponse<List<Application>>> getApplicationsBySeeker(@PathVariable("id") Long id) {
        return ResponseEntity.ok(ApiResponse.success("Success", applicationService.getSeekerApplications(id)));
    }

    @GetMapping("/active/seeker/{id}")
    @Operation(summary = "Get active/open applications for seeker")
    public ResponseEntity<ApiResponse<List<Application>>> getActiveApplications(@PathVariable("id") Long id) {
        List<Application> active = applicationService.getSeekerApplications(id).stream()
            .filter(a -> a.getStatus() != ApplicationStatus.WITHDRAWN && a.getStatus() != ApplicationStatus.REJECTED)
            .toList();
        return ResponseEntity.ok(ApiResponse.success("Success", active));
    }

    @GetMapping("/job/{jobId}")
    @Operation(summary = "Get all applicants for a job (Employer)")
    public ResponseEntity<ApiResponse<List<Application>>> getJobApplications(
        @PathVariable("jobId") Long jobId,
        @RequestHeader("X-User-Id") Long employerId
    ) {
        return ResponseEntity.ok(ApiResponse.success("Success", applicationService.getJobApplications(jobId, employerId)));
    }

    @GetMapping("/job/{jobId}/status/{status}")
    @Operation(summary = "Get all applicants for a job by status")
    public ResponseEntity<ApiResponse<List<Application>>> getJobApplicationsByStatus(
        @PathVariable("jobId") Long jobId,
        @PathVariable("status") ApplicationStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.success("Success", applicationService.getJobApplicationsByStatus(jobId, status)));
    }

    @GetMapping("/count")
    @Operation(summary = "Get total application count")
    public ResponseEntity<ApiResponse<Long>> getTotalCount() {
        return ResponseEntity.ok(ApiResponse.success("Success", applicationService.getTotalCount()));
    }

    @GetMapping("/count/today")
    @Operation(summary = "Get today's application count")
    public ResponseEntity<ApiResponse<Long>> getTodayCount() {
        return ResponseEntity.ok(ApiResponse.success("Success", applicationService.getTodayCount()));
    }

    @GetMapping("/withdrawal-reasons")
    @Operation(summary = "Get list of withdrawal reasons")
    public ResponseEntity<ApiResponse<List<Map<String, String>>>> getWithdrawalReasons() {
        return ResponseEntity.ok(ApiResponse.success("Success", List.of(
            Map.of("id", "1", "reason", "Found another job"),
            Map.of("id", "2", "reason", "Salary not as expected"),
            Map.of("id", "3", "reason", "Changed my mind"),
            Map.of("id", "4", "reason", "Relocation issues")
        )));
    }

    @PatchMapping("/{applicationId}/status")
    @Operation(summary = "Update application status (shortlist/reject/hire)")
    public ResponseEntity<ApiResponse<Application>> updateStatus(
        @PathVariable("applicationId") Long applicationId,
        @RequestHeader("X-User-Id") Long employerId,
        @RequestBody Map<String, String> body
    ) {
        ApplicationStatus status = ApplicationStatus.valueOf(body.get("status"));
        String note = (String) body.get("note");
        return ResponseEntity.ok(ApiResponse.success("Status updated", applicationService.updateApplicationStatus(applicationId, employerId, status, note)));
    }

    @DeleteMapping("/{applicationId}")
    @Operation(summary = "Withdraw application")
    public ResponseEntity<ApiResponse<Void>> withdrawApplication(
        @PathVariable("applicationId") Long applicationId,
        @RequestHeader("X-User-Id") Long seekerId,
        @RequestBody(required = false) Map<String, String> body
    ) {
        String reason = body != null ? body.getOrDefault("reason", "Withdrawn by user") : "Withdrawn by user";
        applicationService.withdraw(applicationId, seekerId, reason);
        return ResponseEntity.ok(ApiResponse.success("Application withdrawn", null));
    }

    @PostMapping("/bulk-status")
    @Operation(summary = "Bulk update status by application ids")
    public ResponseEntity<ApiResponse<Void>> bulkUpdateStatus(
        @RequestHeader("X-User-Id") Long employerId,
        @RequestBody Map<String, Object> payload
    ) {
        @SuppressWarnings("unchecked")
        List<Integer> ids = (List<Integer>) payload.get("applicationIds");
        ApplicationStatus status = ApplicationStatus.valueOf(String.valueOf(payload.get("status")));
        List<Long> applicationIds = ids.stream().map(Long::valueOf).toList();
        applicationService.bulkUpdateStatusByIds(employerId, applicationIds, status);
        return ResponseEntity.ok(ApiResponse.success("Bulk status updated", null));
    }

    @GetMapping("/{applicationId}/full")
    @Operation(summary = "Get application full details")
    public ResponseEntity<ApiResponse<Application>> getFullDetails(@PathVariable("applicationId") Long applicationId) {
        return ResponseEntity.ok(ApiResponse.success("Success", applicationService.getApplicationById(applicationId)));
    }

    @GetMapping("/{applicationId}/history")
    @Operation(summary = "Get application status history")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getStatusHistory(@PathVariable("applicationId") Long applicationId) {
        return ResponseEntity.ok(ApiResponse.success("Success", applicationService.getStatusHistory(applicationId)));
    }

    @GetMapping("/{applicationId}/notes")
    @Operation(summary = "Get application notes")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getNotes(@PathVariable("applicationId") Long applicationId) {
        return ResponseEntity.ok(ApiResponse.success("Success", List.of()));
    }

    @PostMapping("/{applicationId}/notes")
    @Operation(summary = "Add application note")
    public ResponseEntity<ApiResponse<Void>> addNote(@PathVariable("applicationId") Long applicationId, @RequestBody(required = false) String note) {
        return ResponseEntity.ok(ApiResponse.success("Note saved", null));
    }

    @DeleteMapping("/notes/{noteId}")
    @Operation(summary = "Delete application note")
    public ResponseEntity<ApiResponse<Void>> deleteNote(@PathVariable("noteId") Long noteId) {
        return ResponseEntity.ok(ApiResponse.success("Note deleted", null));
    }

    @GetMapping("/search")
    @Operation(summary = "Search applications")
    public ResponseEntity<ApiResponse<List<Application>>> searchApplications(@RequestParam(name = "query", required = false) String query) {
        return ResponseEntity.ok(ApiResponse.success("Success", applicationService.searchApplications(query)));
    }

    @GetMapping("/my/stats")
    @Operation(summary = "Get seeker application statistics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSeekerStats(
        @RequestHeader("X-User-Id") Long seekerId
    ) {
        return ResponseEntity.ok(ApiResponse.success("Success", applicationService.getSeekerStats(seekerId)));
    }
}

