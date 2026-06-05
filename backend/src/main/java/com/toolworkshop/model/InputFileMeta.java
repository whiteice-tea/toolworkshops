package com.toolworkshop.model;

public class InputFileMeta {
    private String originalFilename;
    private String sanitizedFilename;
    private String storedFilename;
    private String extension;
    private String path;
    private String relativePath;
    private long sizeBytes;
    private int orderIndex;
    private String contentType;

    public InputFileMeta() {
    }

    public InputFileMeta(String originalFilename, String storedFilename, String extension,
                         long sizeBytes, String contentType) {
        this.originalFilename = originalFilename;
        this.storedFilename = storedFilename;
        this.extension = extension;
        this.sizeBytes = sizeBytes;
        this.contentType = contentType;
    }

    public InputFileMeta(String originalFilename, String extension, String path,
                         long sizeBytes, int orderIndex) {
        this.originalFilename = originalFilename;
        this.extension = extension;
        this.path = path;
        this.sizeBytes = sizeBytes;
        this.orderIndex = orderIndex;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }

    public String getSanitizedFilename() {
        return sanitizedFilename;
    }

    public void setSanitizedFilename(String sanitizedFilename) {
        this.sanitizedFilename = sanitizedFilename;
    }

    public String getStoredFilename() {
        return storedFilename;
    }

    public void setStoredFilename(String storedFilename) {
        this.storedFilename = storedFilename;
    }

    public String getExtension() {
        return extension;
    }

    public void setExtension(String extension) {
        this.extension = extension;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getRelativePath() {
        return relativePath;
    }

    public void setRelativePath(String relativePath) {
        this.relativePath = relativePath;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }
}
