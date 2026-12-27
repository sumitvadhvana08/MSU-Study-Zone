package com.msustudyzone.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Service managing physical filesystem storage of PDF documents.
 */
public interface StorageService {

    String store(MultipartFile file);

    Resource loadAsResource(String storedFilePath);

    void delete(String storedFilePath);
}
