package com.boop.filestorage.config;

import io.awspring.cloud.s3.DiskBufferingS3OutputStreamProvider;
import io.awspring.cloud.s3.Jackson2JsonS3ObjectConverter;
import io.awspring.cloud.s3.S3OutputStreamProvider;
import io.awspring.cloud.s3.S3Template;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;
import java.net.URLConnection;

/**
 * S3Template is wired manually because the released Spring Cloud AWS
 * autoconfiguration (3.4.0) is not compatible with Spring Boot 4 yet.
 * The client targets an S3-compatible endpoint (floci) with path-style access.
 */
@Configuration
public class S3Config {

    @Value("${spring.cloud.aws.s3.endpoint:http://localhost:4566}")
    private String endpoint;

    @Value("${spring.cloud.aws.region.static:us-east-1}")
    private String region;

    @Value("${spring.cloud.aws.credentials.access-key:local}")
    private String accessKey;

    @Value("${spring.cloud.aws.credentials.secret-key:local}")
    private String secretKey;

    @Bean
    public S3Client s3Client() {
        return S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey, secretKey)))
                .forcePathStyle(true)
                .build();
    }

    @Bean
    public S3Presigner s3Presigner() {
        return S3Presigner.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey, secretKey)))
                .build();
    }

    @Bean
    public S3OutputStreamProvider s3OutputStreamProvider(S3Client s3Client) {
        return new DiskBufferingS3OutputStreamProvider(s3Client,
                location -> URLConnection.guessContentTypeFromName(location));
    }

    @Bean
    public S3Template s3Template(S3Client s3Client, S3OutputStreamProvider s3OutputStreamProvider) {
        return new S3Template(s3Client, s3OutputStreamProvider,
                new Jackson2JsonS3ObjectConverter(new ObjectMapper()), s3Presigner());
    }
}
