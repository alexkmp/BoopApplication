package com.boop.filestorage.dto;

import java.time.LocalDateTime;

public record FileMetadataResponse(
        Long id,
        String documentName,
        String description,
        String documentType,
        Long userId,
        LocalDateTime creationDate,
        String mimeType,
        Long fileSize
) {
}
