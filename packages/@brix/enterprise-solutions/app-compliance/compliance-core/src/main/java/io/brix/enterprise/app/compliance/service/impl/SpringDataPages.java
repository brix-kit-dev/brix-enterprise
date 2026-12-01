/*
 * Copyright (c) 2024-2026 Brix Platform. All rights reserved.
 *
 * Licensed under commercial license.
 */
package io.brix.enterprise.app.compliance.service.impl;

import io.runtime.sdk.page.Page;
import io.runtime.sdk.page.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

/**
 * Turns the platform's page request into Spring Data's and Spring Data's page back into the platform's: the service
 * interfaces of compliance-api speak the L2A paging types (root BRX-RS-MANIFEST-006, standard-link plan queue item 24,
 * 24e), the repositories Spring Data's (DATA-024).
 *
 * @author Brix Architecture Team
 * @since 3.2.0
 */
final class SpringDataPages {

    private SpringDataPages() {
    }

    /**
     * Spring Data's request for the same page: Spring Data counts pages from 0, the platform from 1.
     *
     * @param request the platform's request
     * @return the same page, size and order for a repository
     */
    static Pageable pageable(PageRequest request) {
        List<Sort.Order> orders = request.sort().stream()
                .map(criterion -> criterion.descending() ? Sort.Order.desc(criterion.property())
                        : Sort.Order.asc(criterion.property()))
                .toList();
        return org.springframework.data.domain.PageRequest.of(request.page() - 1, request.size(), Sort.by(orders));
    }

    /**
     * The platform's page of a repository's result.
     *
     * @param request the platform's request the result answers
     * @param result the repository's page, its items already mapped
     * @param <T> item type
     * @return the page with the result's items and total
     */
    static <T> Page<T> page(PageRequest request, org.springframework.data.domain.Page<T> result) {
        return Page.of(request, result.getContent(), result.getTotalElements());
    }
}
