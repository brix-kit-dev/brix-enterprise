/*
 * Copyright (c) 2024-2026 Brix Platform. All rights reserved.
 *
 * Licensed under commercial license.
 */
package io.brix.enterprise.app.compliance.controller;

import io.runtime.sdk.page.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ResponseStatusException;

/**
 * The page a list request asks for, the platform's way (standard-link plan D61, queue item 24, 24e): {@code page} from 1,
 * {@code size} up to {@value PageRequest#MAX_SIZE} ({@value PageRequest#DEFAULT_SIZE} when absent), and {@code sort},
 * each {@code <property>} or {@code <property>,asc|desc}, as often as needed.
 *
 * @author Brix Architecture Team
 * @since 3.2.0
 */
final class PageRequests {

    private PageRequests() {
    }

    /**
     * Reads the request from the query parameters, as they came: Spring's conversion would split a single
     * {@code sort=name,desc} at its comma.
     *
     * @param parameters the request's query parameters
     * @return the page asked for
     * @throws ResponseStatusException 400 for a page below 1, a size outside 1 to {@value PageRequest#MAX_SIZE}, a
     *     number that is not one, or a malformed sort
     */
    static PageRequest of(MultiValueMap<String, String> parameters) {
        try {
            return PageRequest.of(number(parameters.getFirst("page")), number(parameters.getFirst("size")),
                    parameters.get("sort"));
        } catch (IllegalArgumentException refused) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, refused.getMessage(), refused);
        }
    }

    private static Integer number(String value) {
        return value == null ? null : Integer.valueOf(value.trim());
    }
}
