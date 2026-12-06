/*
 * Copyright (c) 2024-2026 Brix Platform. All rights reserved.
 *
 * Licensed under commercial license.
 */
package io.brix.enterprise.app.intake.core.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.boot.spi.MetadataImplementor;
import org.hibernate.mapping.Column;
import org.junit.jupiter.api.Test;

/**
 * The intake entities' long texts write no column type of their own: the database's dialect gives it (standard-link
 * queue item 26, 26e, D209; RFC-016). Until 26e they wrote {@code columnDefinition = "TEXT"}, which Hibernate hands
 * every database verbatim; now they carry {@code length = Integer.MAX_VALUE}, which PostgreSQL must still map to
 * {@code text}. No migration of this module creates the tables these two entities map: V100 creates
 * {@code biz_intake_task} and {@code biz_intake_task_item}, while V101 alters {@code intake_task} and
 * {@code intake_checklist_item} (the plan's backlog; intake is not in the host).
 *
 * <p>No database: Hibernate builds the module's mapping for PostgreSQL 15 without connecting.</p>
 */
class PortableColumnMappingTest {

    private static final List<Class<?>> ENTITIES = List.of(IntakeTask.class, IntakeChecklistItem.class);

    @Test
    void postgreSqlGetsTheTypesFromTheDialect() {
        Map<String, String> expected = new TreeMap<>(Map.of(
            "IntakeTask.description", "text",
            "IntakeTask.instructions", "text",
            "IntakeTask.reviewerNotes", "text",
            "IntakeChecklistItem.description", "text",
            "IntakeChecklistItem.reviewComment", "text",
            "IntakeChecklistItem.rejectionReason", "text",
            "IntakeChecklistItem.helpText", "text",
            "IntakeChecklistItem.validationRules", "text"));

        assertThat(postgreSqlTypes(expected)).isEqualTo(expected);
    }

    /** The column type Hibernate derives on PostgreSQL 15 for each {@code Entity.property} named in the keys. */
    private static Map<String, String> postgreSqlTypes(Map<String, String> properties) {
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
            .applySetting("hibernate.boot.allow_jdbc_metadata_access", "false")
            .applySetting("jakarta.persistence.database-product-name", "PostgreSQL")
            .applySetting("jakarta.persistence.database-major-version", "15")
            .build();
        try {
            MetadataSources sources = new MetadataSources(registry);
            ENTITIES.forEach(sources::addAnnotatedClass);
            MetadataImplementor metadata = (MetadataImplementor) sources.buildMetadata();
            Map<String, String> types = new TreeMap<>();
            for (Class<?> entity : ENTITIES) {
                metadata.getEntityBinding(entity.getName()).getProperties().forEach(property -> {
                    String name = entity.getSimpleName() + "." + property.getName();
                    if (properties.containsKey(name)) {
                        Column column = (Column) property.getValue().getSelectables().get(0);
                        types.put(name, column.getSqlType(metadata));
                    }
                });
            }
            return types;
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
