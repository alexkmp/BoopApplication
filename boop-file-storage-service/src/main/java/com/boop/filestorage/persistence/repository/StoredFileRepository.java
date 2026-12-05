package com.boop.filestorage.persistence.repository;

import com.boop.filestorage.persistence.entity.StoredFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StoredFileRepository extends JpaRepository<StoredFile, Long> {

    List<StoredFile> findAllByUserIdOrderByCreationDateDesc(Long userId);
}
