package com.boop.bff.specialist;

import io.micrometer.core.instrument.binder.grpc.ObservationGrpcClientInterceptor;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.web.client.RestClient;

@SpringBootApplication
@ComponentScan("com.boop.*")
public class BoopBffSpecialistApplication {

    @Bean
    public ObservationGrpcClientInterceptor interceptor(ObservationRegistry observationRegistry) {
        return new ObservationGrpcClientInterceptor(observationRegistry);
    }

    @Bean
    public RestClient specialistClient(RestClient.Builder builder) {
        return builder.baseUrl("http://boop-pet-specialists").build();
    }

    public static void main(String[] args)
    {
        SpringApplication.run(BoopBffSpecialistApplication.class, args);
    }
}
