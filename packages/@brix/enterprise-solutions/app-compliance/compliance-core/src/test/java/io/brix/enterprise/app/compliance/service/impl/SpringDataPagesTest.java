/*
 * Copyright (c) 2024-2026 Brix Platform. All rights reserved.
 *
 * Licensed under commercial license.
 */
package io.brix.enterprise.app.compliance.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import io.runtime.sdk.page.Page;
import io.runtime.sdk.page.PageRequest;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * The compliance services take the platform's page request and answer the platform's page (standard-link plan queue item
 * 24, 24e): the converter keeps the page, its size and order, and the result's items and total.
 */
class SpringDataPagesTest {

    @Test
    @DisplayName("The platform's page 2 is Spring Data's page 1, with the same size and order")
    void pageableKeepsPageSizeAndOrder() {
        PageRequest request = PageRequest.of(2, 10, List.of("severity,desc", "word"));

        Pageable pageable = SpringDataPages.pageable(request);

        assertThat(pageable.getPageNumber()).isEqualTo(1);
        assertThat(pageable.getPageSize()).isEqualTo(10);
        assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Order.desc("severity"), Sort.Order.asc("word")));
    }

    @Test
    @DisplayName("Without page, size or sort the request is the first page of 20, unsorted")
    void defaultsAreTheFirstPageOfTwenty() {
        Pageable pageable = SpringDataPages.pageable(PageRequest.of(null, null, null));

        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(PageRequest.DEFAULT_SIZE);
        assertThat(pageable.getSort().isUnsorted()).isTrue();
    }

    @Test
    @DisplayName("The platform's page carries the result's items and total and the request's page and size")
    void pageCarriesItemsAndTotal() {
        PageRequest request = PageRequest.of(3, 2, List.of());
        PageImpl<String> result = new PageImpl<>(List.of("a", "b"), SpringDataPages.pageable(request), 7);

        Page<String> page = SpringDataPages.page(request, result);

        assertThat(page).isEqualTo(new Page<>(List.of("a", "b"), 3, 2, 7));
    }
}
