package org.example.revhire.applicationservice.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class JobServiceClientFallback implements JobServiceClient {

    @Override
    public void incrementApplicantCount(Long jobId) {
        log.warn("Job service unavailable. Could not increment applicant count for job: {}", jobId);
    }
}
