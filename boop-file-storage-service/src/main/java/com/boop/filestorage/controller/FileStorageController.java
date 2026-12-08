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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class FileStorageController implements FileStorageOperations {

    private final FileStorageService fileStorageService;

    @Override
    public FileMetadataResponse upload(MultipartFile file, String userId, String documentName,
                                       String description, String documentType) {
        return toResponse(fileStorageService.upload(file, Long.parseLong(userId), documentName, description, documentType));
    }

    @Override
    public List<FileMetadataResponse> getUserFiles(Long userId) {
        return fileStorageService.getUserFiles(userId).stream().map(FileStorageController::toResponse).toList();
    }

    @Override
    public FileMetadataResponse getById(Long id) throws BoopNotFoundException {
        return toResponse(fileStorageService.getFileMetadata(id));
    }

    @Override
    public ResponseEntity<byte[]> download(Long id) throws BoopNotFoundException {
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
    }

    @Override
    public FileMetadataResponse updateMetadata(Long id, FileMetadataUpdateRequest fileMetadataUpdateRequest) throws BoopNotFoundException {
        return toResponse(fileStorageService.updateMetadata(
                id,
                fileMetadataUpdateRequest.documentName(),
                fileMetadataUpdateRequest.description(),
                fileMetadataUpdateRequest.documentType()));
    }

    @Override
    public Boolean delete(Long id) {
        return fileStorageService.delete(id);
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
