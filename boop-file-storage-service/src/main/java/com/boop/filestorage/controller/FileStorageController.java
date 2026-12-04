package com.boop.filestorage.controller;

import com.boop.exception.BoopNotFoundException;
import com.boop.filestorage.api.FileStorageOperations;
import com.boop.filestorage.dto.FileMetadataResponse;
import com.boop.filestorage.dto.FileMetadataUpdateRequest;
import com.boop.filestorage.persistence.entity.StoredFile;
import com.boop.filestorage.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class FileStorageController implements FileStorageOperations {

    private final FileStorageService fileStorageService;

    @Override
    public Mono<FileMetadataResponse> upload(FilePart file, String userId, String documentName,
                                             String description, String documentType) {
        return fileStorageService.upload(file, Long.parseLong(userId), documentName, description, documentType)
                .map(FileStorageController::toResponse);
    }

    @Override
    public Mono<List<FileMetadataResponse>> getUserFiles(Long userId) {
        return Mono.fromCallable(() -> fileStorageService.getUserFiles(userId))
                .map(files -> files.stream().map(FileStorageController::toResponse).toList());
    }

    @Override
    public Mono<FileMetadataResponse> getById(Long id) throws BoopNotFoundException {
        return Mono.fromCallable(() -> toResponse(fileStorageService.getFileMetadata(id)));
    }

    @Override
    public Mono<ResponseEntity<byte[]>> download(Long id) throws BoopNotFoundException {
        return Mono.fromCallable(() -> {
            FileStorageService.DownloadedFile downloadedFile = fileStorageService.download(id);
            String encodedName = URLEncoder.encode(downloadedFile.metadata().getDocumentName(), StandardCharsets.UTF_8)
                    .replace("+", "%20");
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(
                            downloadedFile.metadata().getMimeType() != null
                                    ? downloadedFile.metadata().getMimeType()
                                    : MediaType.APPLICATION_OCTET_STREAM_VALUE))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedName)
                    .body(downloadedFile.content());
        });
    }

    @Override
    public Mono<FileMetadataResponse> updateMetadata(Long id, FileMetadataUpdateRequest fileMetadataUpdateRequest) throws BoopNotFoundException {
        return Mono.fromCallable(() -> toResponse(fileStorageService.updateMetadata(
                id,
                fileMetadataUpdateRequest.documentName(),
                fileMetadataUpdateRequest.description(),
                fileMetadataUpdateRequest.documentType())));
    }

    @Override
    public Mono<Boolean> delete(Long id) {
        return Mono.fromCallable(() -> fileStorageService.delete(id));
    }

    private static FileMetadataResponse toResponse(StoredFile storedFile) {
        return new FileMetadataResponse(
                storedFile.getId(),
                storedFile.getDocumentName(),
                storedFile.getDescription(),
                storedFile.getDocumentType(),
                storedFile.getUserId(),
                storedFile.getCreationDate(),
                storedFile.getMimeType(),
                storedFile.getFileSize());
    }
}
