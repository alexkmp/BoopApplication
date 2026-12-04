package com.boop.filestorage.api;

import com.boop.exception.BoopNotFoundException;
import com.boop.filestorage.dto.FileMetadataResponse;
import com.boop.filestorage.dto.FileMetadataUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@Tag(name = "File Storage", description = "Managing user file storage API")
@RequestMapping("/api/file-storage/files")
public interface FileStorageOperations {

    @Operation(
            summary = "Upload file",
            description = "Upload file to S3 storage and save its metadata",
            tags = {"file", "upload"}
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "${api.responseCodes.ok.description}"),
            @ApiResponse(responseCode = "400", description = "${api.responseCodes.badRequest.description}")
    })
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseBody
    Mono<FileMetadataResponse> upload(
            @RequestPart("file") FilePart file,
            @RequestPart("userId") String userId,
            @RequestPart("documentName") String documentName,
            @RequestPart(value = "description", required = false) String description,
            @RequestPart("documentType") String documentType);

    @Operation(
            summary = "Get user files",
            description = "Get metadata of all files uploaded by the user",
            tags = {"file", "getAll"}
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "${api.responseCodes.ok.description}")
    })
    @GetMapping("/user/{userId}")
    @ResponseBody
    Mono<List<FileMetadataResponse>> getUserFiles(@PathVariable Long userId);

    @Operation(
            summary = "Get file metadata",
            description = "Get file metadata by file id",
            tags = {"file", "get by id"}
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "${api.responseCodes.ok.description}"),
            @ApiResponse(responseCode = "404", description = "${api.responseCodes.notFound.description}")
    })
    @GetMapping("{id}")
    @ResponseBody
    Mono<FileMetadataResponse> getById(@PathVariable Long id) throws BoopNotFoundException;

    @Operation(
            summary = "Download file",
            description = "Download file content by file id",
            tags = {"file", "download"}
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "${api.responseCodes.ok.description}"),
            @ApiResponse(responseCode = "404", description = "${api.responseCodes.notFound.description}")
    })
    @GetMapping("{id}/download")
    @ResponseBody
    Mono<ResponseEntity<byte[]>> download(@PathVariable Long id) throws BoopNotFoundException;

    @Operation(
            summary = "Update file metadata",
            description = "Update file metadata (document name, description, document type)",
            tags = {"file", "update"}
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "${api.responseCodes.ok.description}"),
            @ApiResponse(responseCode = "404", description = "${api.responseCodes.notFound.description}")
    })
    @PutMapping("{id}")
    @ResponseBody
    Mono<FileMetadataResponse> updateMetadata(@PathVariable Long id, @RequestBody FileMetadataUpdateRequest fileMetadataUpdateRequest) throws BoopNotFoundException;

    @Operation(
            summary = "Delete file",
            description = "Delete file from S3 storage and its metadata",
            tags = {"file", "delete"}
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "${api.responseCodes.ok.description}"),
            @ApiResponse(responseCode = "404", description = "${api.responseCodes.notFound.description}")
    })
    @DeleteMapping("{id}")
    @ResponseBody
    Mono<Boolean> delete(@PathVariable Long id);
}
