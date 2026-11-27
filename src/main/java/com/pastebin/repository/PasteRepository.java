package com.pastebin.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.pastebin.domain.Paste;

public interface PasteRepository extends JpaRepository<Paste, UUID> {
    Paste findByPasteId(String pasteId);
}
