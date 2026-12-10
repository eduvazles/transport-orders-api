package com.transport.api.service;

import com.transport.api.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> PDF_EXTENSIONS = Set.of(".pdf");
    private static final Set<String> PDF_MIME_TYPES = Set.of("application/pdf");
    private static final Set<String> IMAGE_EXTENSIONS = Set.of(".png", ".jpg", ".jpeg");
    private static final Set<String> IMAGE_MIME_TYPES = Set.of("image/png", "image/jpeg", "image/jpg");

    private final Path uploadDir;

    public FileStorageService(@Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.uploadDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public String storePdf(UUID orderId, MultipartFile file) {
        return store(orderId, file, PDF_EXTENSIONS, PDF_MIME_TYPES, "document",
                "Solo archivos PDF (.pdf)");
    }

    public String storeImage(UUID orderId, MultipartFile file) {
        return store(orderId, file, IMAGE_EXTENSIONS, IMAGE_MIME_TYPES, "image",
                "Solo imagenes en formato .png o .jpg");
    }

    private String store(UUID orderId,
            MultipartFile file,
            Set<String> allowedExtensions,
            Set<String> allowedContentTypes,
            String prefix,
            String errorMessage) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Archivo vacio");
        }

        String originalName = file.getOriginalFilename();
        String cleanName = originalName == null ? "" : StringUtils.cleanPath(originalName);
        String lowerName = cleanName.toLowerCase();
        String contentType = file.getContentType();

        boolean validExt = allowedExtensions.stream().anyMatch(lowerName::endsWith);
        boolean validMime = contentType != null && allowedContentTypes.contains(contentType.toLowerCase());

        if (!validExt || !validMime) {
            throw new BusinessException(errorMessage);
        }

        String ext = lowerName.substring(lowerName.lastIndexOf('.'));
        String fileName = orderId + "_" + prefix + "_" + UUID.randomUUID() + ext;

        try {
            Files.createDirectories(uploadDir);
            Path target = uploadDir.resolve(fileName).normalize();
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return fileName;
        } catch (IOException ex) {
            throw new IllegalStateException("Error al guardar el archivo", ex);
        }
    }
}
