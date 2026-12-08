package com.boop.service.marketplace;

import io.micrometer.core.instrument.binder.grpc.ObservationGrpcClientInterceptor;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ComponentScan("com.boop.*")
@EnableCaching
@EnableScheduling
@EnableKafka
public class BoopServiceMarketplaceApplication {

    // Required at startup: KeycloakApiService (boop-core) declares @GrpcClient(interceptors = ObservationGrpcClientInterceptor.class),
    // and net.devh resolves the interceptor bean when creating the channel, even if the service never calls gRPC.
    @Bean
    public ObservationGrpcClientInterceptor interceptor(ObservationRegistry observationRegistry) {
        return new ObservationGrpcClientInterceptor(observationRegistry);
    }

    public static void main(String[] args)
    {
        SpringApplication.run(BoopServiceMarketplaceApplication.class, args);
    }
}
