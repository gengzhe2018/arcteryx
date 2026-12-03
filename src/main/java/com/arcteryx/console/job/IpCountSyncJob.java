package com.arcteryx.console.job;

import com.arcteryx.console.service.IpPoolService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class IpCountSyncJob {
    private final IpPoolService service;

    public IpCountSyncJob(IpPoolService service) {
        this.service = service;
    }

    @Scheduled(fixedDelay = 300_000)
    public void syncUseCounts() {
        service.syncUseCounts();
    }
}
