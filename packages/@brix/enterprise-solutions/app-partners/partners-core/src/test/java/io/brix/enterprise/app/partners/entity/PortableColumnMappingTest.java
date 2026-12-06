/*
 * Copyright (c) 2024-2026 Brix Platform. All rights reserved.
 *
 * Licensed under commercial license.
 */
package io.brix.enterprise.app.partners.entity;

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
 * The partner entity's long texts and JSON document write no column type of their own: the database's dialect gives it
 * (standard-link queue item 26, 26e, D209; RFC-016). Until 26e they wrote {@code columnDefinition = "TEXT"} and
 * {@code "jsonb"}, which Hibernate hands every database verbatim; now the long texts carry
 * {@code length = Integer.MAX_VALUE} and the JSON document only the JSON type code. On PostgreSQL that must still give
 * the types V100 to V102 create.
 *
 * <p>No database: Hibernate builds the module's mapping for PostgreSQL 15 without connecting.</p>
 */
class PortableColumnMappingTest {

    private static final List<Class<?>> ENTITIES = List.of(Partner.class);

    @Test
    void postgreSqlGetsTheTypesFromTheDialect() {
        Map<String, String> expected = new TreeMap<>(Map.of(
            "Partner.address", "text",
            "Partner.description", "text",
            "Partner.qualifications", "jsonb"));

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
