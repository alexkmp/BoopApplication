package com.boop.filestorage.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "stored_file")
@Getter @Setter
public class StoredFile extends BaseEntity {

    @Column(name = "document_name", nullable = false)
    String documentName;

    @Column(name = "description")
    String description;

    @Column(name = "document_type", nullable = false)
    String documentType;

    @Column(name = "user_id", nullable = false)
    Long userId;

    @Column(name = "mime_type")
    String mimeType;

    @Column(name = "file_size", nullable = false)
    Long fileSize;

    @Column(name = "s3_key", nullable = false, updatable = false)
    String s3Key;
}
