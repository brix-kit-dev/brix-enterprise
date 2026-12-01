/*
 * Copyright (c) 2024-2026 Brix Platform. All rights reserved.
 *
 * Licensed under commercial license.
 */
package io.brix.enterprise.app.compliance.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.runtime.sdk.page.PageRequest;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.server.ResponseStatusException;

/**
 * The list endpoints read the page the platform's way (standard-link plan D61, queue item 24, 24e): page from 1, size up
 * to 100, each sort as it came, and answer 400 when the request is malformed.
 */
class PageRequestsTest {

    @Test
    @DisplayName("Without paging parameters the request is the first page of 20, unsorted")
    void defaults() {
        assertThat(PageRequests.of(new LinkedMultiValueMap<>())).isEqualTo(new PageRequest(1, 20, List.of()));
    }

    @Test
    @DisplayName("Page, size and each sort criterion are read as they came: a single sort keeps its direction")
    void readsTheParametersAsTheyCame() {
        MultiValueMap<String, String> parameters = new LinkedMultiValueMap<>();
        parameters.add("page", "3");
        parameters.add("size", " 50 ");
        parameters.add("sort", "severity,desc");
        parameters.add("sort", "word");

        assertThat(PageRequests.of(parameters)).isEqualTo(new PageRequest(3, 50, List.of(
            new PageRequest.Sort("severity", true), new PageRequest.Sort("word", false))));
    }

    @Test
    @DisplayName("A page below 1, a size over 100, a page that is no number or a malformed sort answer 400")
    void malformedRequestsAnswerBadRequest() {
        for (List<String> parameter : List.of(List.of("page", "0"), List.of("size", "101"), List.of("page", "two"),
                List.of("sort", "word,sideways"))) {
            MultiValueMap<String, String> parameters = new LinkedMultiValueMap<>();
            parameters.add(parameter.get(0), parameter.get(1));

            assertThatThrownBy(() -> PageRequests.of(parameters), parameter.toString())
                .isInstanceOfSatisfying(ResponseStatusException.class,
                    refused -> assertThat(refused.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
        }
    }
}
