package com.team.campuslib.controller.preview;

/**
 * Frontend-only preview row for the Books catalogue.
 *
 * This class is intentionally isolated from the JPA Book entity so the
 * Books preview does not create backend coupling. It will be replaced by
 * the approved service-backed data contract during integration.
 */
public record BookPreviewRow(
        long id,
        String title,
        String author,
        String isbn,
        String category,
        int availableCopies
) {}