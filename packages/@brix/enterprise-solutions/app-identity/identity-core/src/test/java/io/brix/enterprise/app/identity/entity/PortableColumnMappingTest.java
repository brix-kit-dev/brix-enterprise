/*
 * Copyright (c) 2024-2026 Brix Platform. All rights reserved.
 *
 * Licensed under commercial license.
 */
package io.brix.enterprise.app.identity.entity;

import static org.assertj.core.api.Assertions.assertThat;

import io.brix.enterprise.app.identity.entity.converter.TokenEncryptionConverter;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.boot.spi.MetadataImplementor;
import org.hibernate.mapping.Column;
import org.hibernate.resource.beans.container.spi.BeanContainer;
import org.hibernate.resource.beans.container.spi.ContainedBean;
import org.hibernate.resource.beans.spi.BeanInstanceProducer;
import org.junit.jupiter.api.Test;

/**
 * The identity entities' JSON documents and long texts write no column type of their own: the database's dialect gives
 * it (standard-link queue item 26, 26e, D209; RFC-016). Until 26e they wrote {@code columnDefinition = "jsonb"} and
 * {@code "TEXT"}, which Hibernate hands every database verbatim; now the JSON documents carry only the JSON type code
 * and the long texts {@code length = Integer.MAX_VALUE}, the encrypted tokens included. On PostgreSQL that must still
 * give the types V100 creates.
 *
 * <p>No database: Hibernate builds the module's mapping for PostgreSQL 15 without connecting.</p>
 */
class PortableColumnMappingTest {

    private static final List<Class<?>> ENTITIES =
        List.of(UserProfile.class, PatientProfile.class, EmployeeProfile.class, SocialConnection.class);

    @Test
    void postgreSqlGetsTheTypesFromTheDialect() {
        Map<String, String> expected = new TreeMap<>(Map.of(
            "UserProfile.extJson1", "jsonb",
            "PatientProfile.allergies", "text",
            "PatientProfile.medicalNotes", "text",
            "PatientProfile.extJson1", "jsonb",
            "EmployeeProfile.extJson1", "jsonb",
            "SocialConnection.accessToken", "text",
            "SocialConnection.refreshToken", "text",
            "SocialConnection.idToken", "text",
            "SocialConnection.rawData", "jsonb",
            "SocialConnection.extJson1", "jsonb"));

        assertThat(postgreSqlTypes(expected)).isEqualTo(expected);
    }

    /** The column type Hibernate derives on PostgreSQL 15 for each {@code Entity.property} named in the keys. */
    private static Map<String, String> postgreSqlTypes(Map<String, String> properties) {
        StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
            .applySetting("hibernate.boot.allow_jdbc_metadata_access", "false")
            .applySetting("jakarta.persistence.database-product-name", "PostgreSQL")
            .applySetting("jakarta.persistence.database-major-version", "15")
            .applySetting("hibernate.resource.beans.container", new ConverterContainer())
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

    /**
     * Hibernate takes an attribute converter from the bean container; the host's container injects the
     * {@code ConfigStoreCapability} of {@link TokenEncryptionConverter}. Building the mapping converts no value, so this
     * container gives it none.
     */
    private static final class ConverterContainer implements BeanContainer {

        @Override
        public <B> ContainedBean<B> getBean(Class<B> beanType, LifecycleOptions options, BeanInstanceProducer fallback) {
            B instance = beanType == TokenEncryptionConverter.class
                ? beanType.cast(new TokenEncryptionConverter(null))
                : fallback.produceBeanInstance(beanType);
            return new ContainedBean<>() {
                @Override
                public Class<B> getBeanClass() {
                    return beanType;
                }

                @Override
                public B getBeanInstance() {
                    return instance;
                }
            };
        }

        @Override
        public <B> ContainedBean<B> getBean(
            String name, Class<B> beanType, LifecycleOptions options, BeanInstanceProducer fallback) {
            return getBean(beanType, options, fallback);
        }

        @Override
        public void stop() {
        }
    }
}
