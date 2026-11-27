package com.pastebin.domain;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.GenerationType;
import lombok.Data;

@Entity
@Table (name = "paste")
@Data
public class Paste {
    @Id 
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column (name = "paste_id", nullable = false, unique = true)
    String pasteId;

    @Column (name = "content", nullable = true, length = 2048)
    String content;

    @Column (name = "language", nullable = true, length = 100)
    String language;

    @Enumerated (EnumType.STRING)
    @Column (name = "visibility", nullable = false)
    Visibility visibility;

    @Column (name = "owner_user_id", nullable = true)
    UUID ownerUserId;
    
    @Column (name = "blob_key", nullable = true)
    String blobKey;

    @Column (name = "password_hash", nullable = true)
    String passwordHash;

    @Column (name = "burn_after_reading", nullable = false)
    boolean burnAfterReading;

    @Column (name = "view_count", nullable = false)
    Long viewCount;

    @CreationTimestamp
    @Column (name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column (name = "expires_at", nullable = true)
    Instant expiresAt;

    @Column (name = "size_bytes", nullable = false)
    Long sizeBytes;

    @Column (name = "deleted", nullable = false)
    boolean deleted;
}
