package com.resumeanalyser.job.dto;

import com.resumeanalyser.job.JobIngestionScheduler;

/**
 * @param run the task running now or the last to finish (null if none since start-up)
 */
public record JobsStatusDto(
        JobIngestionScheduler.Run run,
        long companiesActive,
        long companiesPending,
        long companiesUnsupported,
        long openJobs
) {}
