package com.eauction.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.eauction.exception.AuctionFileStorageException;
import com.eauction.exception.InvalidAuctionFileException;
import com.eauction.exception.ResourceNotFoundException;

@Service
public class AuctionFileStorageService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final String FILE_URL_PREFIX = "/api/auction-files/";
    private static final String STORED_FILE_PATTERN =
            "^[0-9a-fA-F-]{36}\\.(jpg|jpeg|png|gif|pdf|doc|docx)$";

    private final Path uploadDirectory;

    public AuctionFileStorageService(@Value("${app.auction.upload-dir:uploads}") String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    public StoredAuctionFiles store(MultipartFile image, MultipartFile document) {
        PreparedFile preparedImage = prepare(image, true);
        PreparedFile preparedDocument = prepare(document, false);
        List<Path> createdFiles = new ArrayList<>();
        try {
            Files.createDirectories(uploadDirectory);
            String imageUrl = write(preparedImage, createdFiles);
            String documentUrl = write(preparedDocument, createdFiles);
            return new StoredAuctionFiles(imageUrl, documentUrl);
        } catch (IOException exception) {
            for (Path createdFile : createdFiles) {
                try {
                    Files.deleteIfExists(createdFile);
                } catch (IOException cleanupException) {
                    exception.addSuppressed(cleanupException);
                }
            }
            throw new AuctionFileStorageException("Uploaded auction files could not be stored", exception);
        }
    }

    public Resource load(String filename) {
        if (filename == null || !filename.matches(STORED_FILE_PATTERN)) {
            throw new ResourceNotFoundException("Auction file not found");
        }
        Path file = uploadDirectory.resolve(filename).normalize();
        if (!file.startsWith(uploadDirectory) || !Files.isRegularFile(file)) {
            throw new ResourceNotFoundException("Auction file not found");
        }
        return new FileSystemResource(file);
    }

    public String contentType(String filename) {
        String extension = extensionOf(filename);
        return switch (extension) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "pdf" -> "application/pdf";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            default -> "application/octet-stream";
        };
    }

    public boolean isImage(String filename) {
        String extension = extensionOf(filename);
        return List.of("jpg", "jpeg", "png", "gif").contains(extension);
    }

    public void delete(StoredAuctionFiles files) {
        if (files == null) {
            return;
        }
        delete(files.imageUrl());
        delete(files.documentUrl());
    }

    private PreparedFile prepare(MultipartFile file, boolean image) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new InvalidAuctionFileException("Each auction file must be 10 MB or smaller");
        }
        String extension = extensionOf(file.getOriginalFilename());
        List<String> allowedExtensions = image
                ? List.of("jpg", "jpeg", "png", "gif")
                : List.of("pdf", "doc", "docx");
        if (!allowedExtensions.contains(extension)) {
            throw new InvalidAuctionFileException(image
                    ? "Auction images must be JPG, PNG, or GIF files"
                    : "Auction documents must be PDF, DOC, or DOCX files");
        }

        try {
            byte[] content = file.getBytes();
            if (!hasValidContent(content, extension)) {
                throw new InvalidAuctionFileException("The uploaded file content does not match its file type");
            }
            return new PreparedFile(extension, content);
        } catch (IOException exception) {
            throw new AuctionFileStorageException("Uploaded auction file could not be read", exception);
        }
    }

    private boolean hasValidContent(byte[] content, String extension) throws IOException {
        return switch (extension) {
            case "jpg", "jpeg" -> content.length >= 3
                    && (content[0] & 0xff) == 0xff && (content[1] & 0xff) == 0xd8 && (content[2] & 0xff) == 0xff
                    && hasSafeImageDimensions(content);
            case "png" -> content.length >= 8
                    && (content[0] & 0xff) == 0x89 && content[1] == 'P' && content[2] == 'N' && content[3] == 'G'
                    && hasSafeImageDimensions(content);
            case "gif" -> content.length >= 6
                    && new String(content, 0, 3, java.nio.charset.StandardCharsets.US_ASCII).equals("GIF")
                    && hasSafeImageDimensions(content);
            case "pdf" -> content.length >= 5
                    && new String(content, 0, 5, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-");
            case "doc" -> content.length >= 8
                    && (content[0] & 0xff) == 0xd0 && (content[1] & 0xff) == 0xcf
                    && (content[2] & 0xff) == 0x11 && (content[3] & 0xff) == 0xe0;
            case "docx" -> content.length >= 4
                    && content[0] == 'P' && content[1] == 'K' && content[2] == 3 && content[3] == 4;
            default -> false;
        };
    }

    private boolean hasSafeImageDimensions(byte[] content) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(content))) {
            if (input == null) {
                return false;
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                return false;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                return width > 0 && height > 0 && (long) width * height <= 20_000_000L;
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            return false;
        }
    }

    private String write(PreparedFile preparedFile, List<Path> createdFiles) throws IOException {
        if (preparedFile == null) {
            return null;
        }
        String filename = UUID.randomUUID() + "." + preparedFile.extension();
        Path target = uploadDirectory.resolve(filename).normalize();
        if (!target.startsWith(uploadDirectory)) {
            throw new IOException("Invalid upload destination");
        }
        Files.write(target, preparedFile.content(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        createdFiles.add(target);
        return FILE_URL_PREFIX + filename;
    }

    private void delete(String fileUrl) {
        if (fileUrl == null || !fileUrl.startsWith(FILE_URL_PREFIX)) {
            return;
        }
        String filename = fileUrl.substring(FILE_URL_PREFIX.length());
        if (!filename.matches(STORED_FILE_PATTERN)) {
            throw new InvalidAuctionFileException("Invalid stored auction file URL");
        }
        try {
            Files.deleteIfExists(uploadDirectory.resolve(filename).normalize());
        } catch (IOException exception) {
            throw new AuctionFileStorageException("Uploaded auction file could not be removed", exception);
        }
    }

    private String extensionOf(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public record StoredAuctionFiles(String imageUrl, String documentUrl) {
    }

    private record PreparedFile(String extension, byte[] content) {
    }
}
