package com.boop.filestorage.dto;

public record FileMetadataUpdateRequest(
        String documentName,
        String description,
        String documentType
) {
}
