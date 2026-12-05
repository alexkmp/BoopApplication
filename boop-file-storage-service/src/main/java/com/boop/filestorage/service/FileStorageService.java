package com.boop.filestorage.service;

import com.boop.exception.BoopNotFoundException;
import com.boop.filestorage.persistence.entity.StoredFile;
import com.boop.filestorage.persistence.repository.StoredFileRepository;
import io.awspring.cloud.s3.ObjectMetadata;
import io.awspring.cloud.s3.S3Resource;
import io.awspring.cloud.s3.S3Template;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.MediaType;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileStorageService {

    private static final Logger logger = LoggerFactory.getLogger(FileStorageService.class);

    private final StoredFileRepository storedFileRepository;
    private final S3Template s3Template;

    @Value("${file-storage.s3.bucket}")
    private String bucket;

    public Mono<StoredFile> upload(FilePart file, Long userId, String documentName,
                                   String description, String documentType) {
        return DataBufferUtils.join(file.content())
                .publishOn(Schedulers.boundedElastic())
                .map(dataBuffer -> {
                    byte[] content = toByteArray(dataBuffer);
                    return store(content, file, userId, documentName, description, documentType);
                });
    }

    @Transactional(readOnly = true)
    public List<StoredFile> getUserFiles(Long userId) {
        return storedFileRepository.findAllByUserIdOrderByCreationDateDesc(userId);
    }

    @Transactional(readOnly = true)
    public StoredFile getFileMetadata(Long id) {
        return storedFileRepository.findById(id)
                .orElseThrow(() -> new BoopNotFoundException("File with id " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public DownloadedFile download(Long id) {
        StoredFile storedFile = getFileMetadata(id);
        S3Resource resource = s3Template.download(bucket, storedFile.getS3Key());
        try (InputStream inputStream = resource.getInputStream()) {
            byte[] content = inputStream.readAllBytes();
            return new DownloadedFile(storedFile, content);
        } catch (Exception e) {
            logger.error("Failed to download file {} from S3", storedFile.getS3Key(), e);
            throw new IllegalStateException("Failed to download file with id " + id, e);
        }
    }

    @Transactional
    public StoredFile updateMetadata(Long id, String documentName, String description, String documentType) {
        StoredFile storedFile = getFileMetadata(id);
        Optional.ofNullable(documentName).ifPresent(storedFile::setDocumentName);
        Optional.ofNullable(description).ifPresent(storedFile::setDescription);
        Optional.ofNullable(documentType).ifPresent(storedFile::setDocumentType);
        return storedFileRepository.save(storedFile);
    }

    @Transactional
    public boolean delete(Long id) {
        StoredFile storedFile = getFileMetadata(id);
        s3Template.deleteObject(bucket, storedFile.getS3Key());
        storedFileRepository.delete(storedFile);
        logger.info("Deleted file id={}, s3Key={}", id, storedFile.getS3Key());
        return true;
    }

    private StoredFile store(byte[] content, FilePart file, Long userId, String documentName,
                             String description, String documentType) {
        String mimeType = Optional.ofNullable(file.headers().getContentType())
                .map(MediaType::toString)
                .orElse(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        String s3Key = userId + "/" + UUID.randomUUID() + "-" + file.filename();

        ensureBucketExists();
        s3Template.upload(bucket, s3Key, new ByteArrayInputStream(content),
                ObjectMetadata.builder()
                        .contentType(mimeType)
                        .contentLength((long) content.length)
                        .build());

        StoredFile storedFile = new StoredFile();
        storedFile.setDocumentName(documentName);
        storedFile.setDescription(description);
        storedFile.setDocumentType(documentType);
        storedFile.setUserId(userId);
        storedFile.setMimeType(mimeType);
        storedFile.setFileSize((long) content.length);
        storedFile.setS3Key(s3Key);
        StoredFile saved = storedFileRepository.save(storedFile);

        logger.info("Uploaded file id={}, userId={}, documentName={}, size={}, s3Key={}",
                saved.getId(), userId, documentName, content.length, s3Key);
        return saved;
    }

    private void ensureBucketExists() {
        if (!s3Template.bucketExists(bucket)) {
            s3Template.createBucket(bucket);
            logger.info("Created S3 bucket {}", bucket);
        }
    }

    private byte[] toByteArray(DataBuffer dataBuffer) {
        byte[] bytes = new byte[dataBuffer.readableByteCount()];
        dataBuffer.read(bytes);
        DataBufferUtils.release(dataBuffer);
        return bytes;
    }

    public record DownloadedFile(StoredFile metadata, byte[] content) {
    }
}
