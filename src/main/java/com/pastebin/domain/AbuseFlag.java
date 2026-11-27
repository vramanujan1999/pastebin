package com.pastebin.domain;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;

@Entity 
@Table (name = "abuse_flag")
@Data 
public class AbuseFlag {
    @Id 
    @GeneratedValue (strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne (fetch = FetchType.LAZY)
    @JoinColumn (name = "paste_id", nullable = false, foreignKey = @ForeignKey (name = "fk_abuse_flag_paste"))
    Paste paste;

    @Column (name = "reporter_user_id", nullable = false)
    UUID reporterUserId;

    @Column (name = "reason", nullable = false)
    String reason;

    @CreationTimestamp 
    @Column (name = "created_at", nullable = false, updatable = false)
    Instant createdAt;


}

