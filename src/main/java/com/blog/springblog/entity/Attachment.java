package com.blog.springblog.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 첨부파일 엔티티
 * - PDF 파일, 이미지 등 게시글 첨부파일 관리
 * - 파일 업로드 시 원본 파일명과 저장 파일명을 분리하여 관리
 */
@Entity
@Table(name = "attachment")
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 게시글과 N:1 관계
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    /**
     * 원본 파일명 (사용자가 업로드한 파일명)
     */
    @Column(name = "original_name", nullable = false, length = 255)
    private String originalName;

    /**
     * 저장 파일명 (UUID 기반 고유 파일명)
     */
    @Column(name = "stored_name", nullable = false, length = 255)
    private String storedName;

    /**
     * 서버 파일 경로
     */
    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    /**
     * 파일 크기 (bytes)
     */
    @Column(name = "file_size", nullable = false)
    private Long fileSize;

    /**
     * MIME 타입 (application/pdf, image/png 등)
     */
    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // === Constructors ===
    public Attachment() {}

    public Attachment(Post post, String originalName, String storedName,
                      String filePath, Long fileSize, String contentType) {
        this.post = post;
        this.originalName = originalName;
        this.storedName = storedName;
        this.filePath = filePath;
        this.fileSize = fileSize;
        this.contentType = contentType;
    }

    // === Getters & Setters ===
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Post getPost() { return post; }
    public void setPost(Post post) { this.post = post; }

    public String getOriginalName() { return originalName; }
    public void setOriginalName(String originalName) { this.originalName = originalName; }

    public String getStoredName() { return storedName; }
    public void setStoredName(String storedName) { this.storedName = storedName; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    // === 편의 메서드 ===
    public boolean isPdf() {
        return "application/pdf".equals(this.contentType);
    }
}
