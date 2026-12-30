package com.readyboard.backend.controllers;

import com.readyboard.backend.models.Change;
import com.readyboard.backend.repositories.ChangeRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.EntityExistsException;

import java.sql.SQLException;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/changes")
public class ChangeController {

    private final ChangeRepository changeRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public ChangeController(ChangeRepository changeRepository) {
        this.changeRepository = changeRepository;
    }

    @DeleteMapping("/{id}")
    public void deleteChange(@PathVariable String id) {
        changeRepository.deleteById(id);
    }

    @GetMapping
    public List<Change> getAllChanges() {
        return changeRepository.findAll();
    }

    @GetMapping("/{id}")
    public Change getChangeById(@PathVariable String id) {
        return changeRepository.findById(id).orElse(null);
    }

    //Prevents duplicate changes from being inserted via POST function:
    @PostMapping
    @Transactional
    public Change createChange(@RequestBody Change change) {

        String id = normalizeId(change.getId());
        change.setId(id);

        if (changeRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Change " + id + " already exists."
            );
        }

        try {
            entityManager.persist(change);
            entityManager.flush();
        } catch (RuntimeException exception) {
            if (isDuplicateKey(exception)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Change " + id + " already exists.",
                        exception
                );
            }

            throw exception;
        }

        return change;
    }

    //Change full replacement. Confirms record being edited exists and preserves original createdAt timestamp.

    @PutMapping("/{id}")
    @Transactional
    public Change updateChange(
            @PathVariable String id,
            @RequestBody Change change) {

        String normalizedId = normalizeId(id);

        if (change.getId() != null
                && !normalizedId.equals(normalizeId(change.getId()))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Change ID cannot be modified."
            );
        }

        Change existing = changeRepository.findById(normalizedId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Change not found."
                ));

        existing.setTitle(change.getTitle());
        existing.setDescription(change.getDescription());
        existing.setOwner(change.getOwner());
        existing.setAssignmentGroup(change.getAssignmentGroup());
        existing.setReadinessStatus(change.getReadinessStatus());
        existing.setRisk(change.getRisk());
        existing.setRiskScore(change.getRiskScore());

        return changeRepository.save(existing);
    }

    //Normalization helper logic:
    private String normalizeId(String id) {
        if (id == null || id.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Change ID is required."
            );
        }

        String normalized = id.strip().toUpperCase(Locale.ROOT);

        if (normalized.length() > 20) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Change ID cannot exceed 20 characters."
            );
        }

        return normalized;
    }

    //Duplicate detection helper logic:
    private boolean isDuplicateKey(Throwable exception) {
        for (Throwable cause = exception;
             cause != null;
             cause = cause.getCause()) {

            if (cause instanceof EntityExistsException) {
                return true;
            }

            if (cause instanceof SQLException sqlException
                    && sqlException.getErrorCode() == 1062) {
                return true;
            }
        }

        return false;
    }
}