package com.boop.bff.specialist.config;

import io.micrometer.context.ContextExecutorService;
import io.micrometer.context.ContextSnapshotFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class ConcurrencyConfig {

    /**
     * Default snapshot factory: restores all registered ThreadLocal accessors
     * (tracing, MDC) in worker threads. Non-deprecated replacement for
     * ContextSnapshot.captureAll() in context-propagation 1.2+.
     */
    private static final ContextSnapshotFactory SNAPSHOT_FACTORY = ContextSnapshotFactory.builder().build();

    /**
     * Virtual-thread executor for concurrent outgoing calls. Wrapping with
     * ContextExecutorService captures ThreadLocal context (tracing, MDC) at
     * submit time and restores it in the worker thread, so traceIds in logs
     * and tracing spans stay connected across the parallel calls.
     */
    @Bean(destroyMethod = "shutdown")
    ExecutorService bffCallExecutor() {
        return ContextExecutorService.wrap(Executors.newVirtualThreadPerTaskExecutor(), SNAPSHOT_FACTORY);
    }
}
