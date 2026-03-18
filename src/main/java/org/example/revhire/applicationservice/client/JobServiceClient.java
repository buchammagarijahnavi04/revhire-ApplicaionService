package org.example.revhire.applicationservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@FeignClient(name = "job-service", fallback = JobServiceClientFallback.class)
public interface JobServiceClient {

    @PostMapping("/api/jobs/{jobId}/increment-applicant")
    void incrementApplicantCount(@PathVariable("jobId") Long jobId);
}
