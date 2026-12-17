package com.salonease.payment.service;

import com.salonease.exception.BadRequestException;
import com.salonease.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
public class EvidenceStorageService {

    private static final long MAX_FILE_BYTES = 5L * 1024 * 1024; // 5 MB

    private final Path evidenceRoot;

    public EvidenceStorageService(@Value("${salonease.file-upload-location:./uploads}") String uploadRoot) {
        this.evidenceRoot = Paths.get(uploadRoot).resolve("payment-evidence").toAbsolutePath().normalize();
    }

    public String storePaymentEvidence(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new BadRequestException("INVALID_FILE_UPLOAD", "Evidence image must not exceed 5 MB");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("INVALID_FILE_UPLOAD", "Unable to read uploaded file");
        }

        String extension = detectImageExtension(bytes);
        if (extension == null) {
            throw new BadRequestException("INVALID_FILE_UPLOAD",
                    "Only valid PNG, JPEG, or WEBP payment screenshots are allowed");
        }

        String safeFilename = UUID.randomUUID() + "." + extension;
        try {
            Files.createDirectories(evidenceRoot);
            Path target = evidenceRoot.resolve(safeFilename).normalize();
            if (!target.startsWith(evidenceRoot)) {
                throw new BadRequestException("INVALID_FILE_UPLOAD", "Invalid file destination");
            }
            Files.write(target, bytes);
            return safeFilename;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store payment evidence safely", ex);
        }
    }

    public LoadedEvidence loadEvidence(String storedKey) {
        if (storedKey == null || storedKey.isBlank()) {
            throw new ResourceNotFoundException("EVIDENCE_NOT_FOUND", "No evidence uploaded for this payment attempt");
        }
        Path target = evidenceRoot.resolve(storedKey).normalize();
        if (!target.startsWith(evidenceRoot) || !Files.exists(target) || !Files.isRegularFile(target)) {
            throw new ResourceNotFoundException("EVIDENCE_NOT_FOUND", "Payment evidence file not found");
        }
        try {
            byte[] bytes = Files.readAllBytes(target);
            String ext = detectImageExtension(bytes);
            String contentType = switch (ext == null ? "" : ext) {
                case "png" -> "image/png";
                case "jpg" -> "image/jpeg";
                case "webp" -> "image/webp";
                default -> "application/octet-stream";
            };
            return new LoadedEvidence(bytes, contentType, target.getFileName().toString());
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to read stored evidence", ex);
        }
    }

    public record LoadedEvidence(byte[] bytes, String contentType, String filename) {
    }

    /**
     * Verifies actual file magic bytes rather than trusting client-supplied filename or MIME header.
     */
    private static String detectImageExtension(byte[] data) {
        if (data == null || data.length < 12) {
            return null;
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if ((data[0] & 0xFF) == 0x89 && data[1] == 0x50 && data[2] == 0x4E && data[3] == 0x47
                && data[4] == 0x0D && data[5] == 0x0A && data[6] == 0x1A && data[7] == 0x0A) {
            return "png";
        }
        // JPEG: FF D8 FF
        if ((data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        // WEBP: RIFF....WEBP
        if (data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                && data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P') {
            return "webp";
        }
        return null;
    }
}
