/*
 * Copyright 2026 Brix Platform Authors
 *
 * PROPRIETARY AND CONFIDENTIAL
 *
 * This software is proprietary to Brix Platform and is protected by
 * copyright laws and international treaty provisions. Unauthorized
 * reproduction or distribution of this software, or any portion of it,
 * may result in severe civil and criminal penalties.
 *
 * Commercial use requires a valid Brix Enterprise license.
 * See LICENSE-ENTERPRISE for terms and conditions.
 */
package io.brix.enterprise.host.standalone;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.BindContext;
import org.springframework.boot.context.properties.bind.BindHandler;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.bind.PropertySourcesPlaceholdersResolver;
import org.springframework.boot.context.properties.source.ConfigurationPropertyName;
import org.springframework.boot.context.properties.source.ConfigurationPropertySource;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.context.properties.source.ConfigurationPropertyState;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.annotation.MergedAnnotation;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.core.type.classreading.SimpleMetadataReaderFactory;
import org.springframework.util.ClassUtils;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.PatternLayout;
import ch.qos.logback.classic.spi.LoggingEvent;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Something in this host reads each setting that it writes down, and each variable that its compose files give it
 * (convergence list point 45w-3, D366). One that nothing reads looks as if it did something: whoever changes it changes
 * nothing and is not told.
 */
class HostSettingsTest {

    private static final Path COMPOSE = Path.of("docker-compose.yml");
    private static final Path COMPOSE_DEV_SMTP = Path.of("docker-compose.dev-smtp.yml");
    private static final String A_VARIABLE = "\\$\\{(\\w+)";
    private static final String A_REQUIRED_VARIABLE = "\\$\\{(\\w+):\\?";

    /** The settings that a class takes in an {@code @Value}, with that class: its annotations do not tell of them. */
    private static final Map<String, String> TAKEN_BY_VALUE = Map.of(
        "brix.identity.first-owner-invitee-setup.setup-base-url",
        "io/brix/platform/identity/config/PlatformIdentityAutoConfiguration.class");

    private static final List<PropertySource<?>> SETTINGS = load(new ClassPathResource("application.yml"));

    private static final Set<ConfigurationPropertyName> READ = new HashSet<>();
    private static final Set<ConfigurationPropertyName> READ_WITH_ALL_BELOW = new HashSet<>();

    @BeforeAll
    static void collectWhatIsRead() throws IOException {
        // Spring Boot's modules say in their metadata what they read.
        ClassLoader classes = HostSettingsTest.class.getClassLoader();
        for (URL metadata : Collections.list(classes.getResources("META-INF/spring-configuration-metadata.json"))) {
            if (metadata.getPath().contains("/spring-boot")) {
                for (JsonNode property : JsonMapper.shared().readTree(metadata.openStream()).path("properties")) {
                    boolean map = property.path("type").asString("").startsWith("java.util.Map");
                    (map ? READ_WITH_ALL_BELOW : READ).add(name(property.path("name").asString()));
                }
            }
        }
        // Not all of this product's modules do, so their classes are asked.
        for (String root : List.of("io/brix", "io/runtime", "io/infra")) {
            String all = "classpath*:" + root + "/**/*.class";
            for (Resource file : new PathMatchingResourcePatternResolver().getResources(all)) {
                collectWhatIsReadBy(new SimpleMetadataReaderFactory().getMetadataReader(file).getAnnotationMetadata());
            }
        }
        for (Map.Entry<String, String> taken : TAKEN_BY_VALUE.entrySet()) {
            String code = new ClassPathResource(taken.getValue()).getContentAsString(StandardCharsets.ISO_8859_1);
            assertThat(code.contains("${" + taken.getKey())).as(taken.toString()).isTrue();
            READ.add(name(taken.getKey()));
        }
    }

    @Test
    void everySettingOfTheHostIsRead() {
        assertThat(SETTINGS.stream().flatMap(HostSettingsTest::names)
            .filter(setting -> !isRead(name(setting))).sorted())
            .as("settings of application.yml that nothing reads").isEmpty();
    }

    /** A page shows the trace of a call that failed, and an operator looks for it in the log. */
    @Test
    void aLineOfTheLogBeginsWithTheTraceItBelongsTo() {
        PatternLayout layout = new PatternLayout();
        layout.setContext(new LoggerContext());
        layout.setPattern(SETTINGS.stream().map(settings -> settings.getProperty("logging.pattern.correlation"))
            .filter(Objects::nonNull).map(String::valueOf).findFirst().orElse("") + "%m");
        layout.start();
        LoggingEvent line = new LoggingEvent();
        line.setMessage("event=identity.login.failed");
        line.setMDCPropertyMap(Map.of("traceId", "4bf92f3577b34da6a3ce929d0e0e4736"));

        assertThat(layout.doLayout(line)).isEqualTo("[4bf92f3577b34da6a3ce929d0e0e4736] event=identity.login.failed");
    }

    @Test
    void everyVariableThatComposeGivesTheHostIsRead() {
        Set<String> askedFor = variablesThatTheSettingsAskFor(givenToTheHostBy(COMPOSE));

        assertThat(Stream.of(COMPOSE, COMPOSE_DEV_SMTP).flatMap(file -> givenToTheHostBy(file).stream()).distinct()
            .filter(variable -> !askedFor.contains(variable) && !isASettingsOwnName(variable)).sorted())
            .as("variables that the compose files give the host and nothing reads").isEmpty();
    }

    @Test
    void composeGivesTheHostEachVariableOnce() {
        assertThat(givenToTheHostBy(COMPOSE)).doesNotHaveDuplicates();
    }

    @Test
    void theSampleHoldsTheVariablesThatComposeAsksFor() throws IOException {
        String compose = Files.readString(COMPOSE) + Files.readString(COMPOSE_DEV_SMTP);

        assertThat(found("(?m)^(\\w+)=", Files.readString(Path.of(".env.example"))))
            .isSubsetOf(found(A_VARIABLE, compose)).containsAll(found(A_REQUIRED_VARIABLE, compose));
    }

    /** A class reads what it binds, what its conditions ask for, and the access to the endpoint that it is. */
    private static void collectWhatIsReadBy(AnnotationMetadata type) {
        type.getAnnotations().stream(ConfigurationProperties.class).forEach(settings ->
            recordWhatItBinds(ClassUtils.resolveClassName(type.getClassName(), null), settings.getString("prefix")));
        Stream.concat(Stream.of(type), type.getAnnotatedMethods(ConditionalOnProperty.class.getName()).stream())
            .flatMap(conditional -> conditional.getAnnotations().stream(ConditionalOnProperty.class))
            .forEach(HostSettingsTest::recordWhatItAsksFor);
        type.getAnnotations().stream(Endpoint.class).forEach(endpoint ->
            READ.add(name("management.endpoint." + endpoint.getString("id") + ".access")));
    }

    private static void recordWhatItAsksFor(MergedAnnotation<ConditionalOnProperty> condition) {
        String prefix = condition.getString("prefix").isEmpty() ? "" : condition.getString("prefix") + ".";
        Stream.of("name", "value").flatMap(attribute -> Arrays.stream(condition.getStringArray(attribute)))
            .forEach(setting -> READ.add(name(prefix + setting)));
    }

    private static void recordWhatItBinds(Class<?> type, String prefix) {
        BindHandler recorder = new BindHandler() {
            @Override
            public Object onSuccess(ConfigurationPropertyName name, Bindable<?> to, BindContext from, Object result) {
                if (from.getConfigurationProperty() != null) {
                    READ.add(withoutIndex(from.getConfigurationProperty().getName()));
                }
                return result;
            }
        };
        for (PropertySource<?> document : SETTINGS) {
            new Binder(ConfigurationPropertySources.from(document),
                new PropertySourcesPlaceholdersResolver(List.of(document))).bind(prefix, Bindable.of(type), recorder);
        }
    }

    private static boolean isRead(ConfigurationPropertyName setting) {
        return READ.contains(withoutIndex(setting))
            || READ_WITH_ALL_BELOW.stream().anyMatch(map -> map.isAncestorOf(setting));
    }

    /** The variables in the values of application.yml, except in a value that one of the given variables replaces. */
    private static Set<String> variablesThatTheSettingsAskFor(List<String> given) {
        List<ConfigurationPropertySource> replacing = given.stream().map(HostSettingsTest::environmentOf).toList();
        return SETTINGS.stream().flatMap(document -> names(document)
                .filter(setting -> replacing.stream()
                    .allMatch(variable -> variable.getConfigurationProperty(name(setting)) == null))
                .flatMap(setting -> found(A_VARIABLE, document.getProperty(setting).toString()).stream()))
            .collect(Collectors.toSet());
    }

    /** Whether the variable is the environment's name of a setting that is read, as SERVER_PORT is of server.port. */
    private static boolean isASettingsOwnName(String variable) {
        ConfigurationPropertySource environment = environmentOf(variable);
        return READ.stream().anyMatch(setting -> environment.getConfigurationProperty(setting) != null)
            || READ_WITH_ALL_BELOW.stream()
                .anyMatch(map -> environment.containsDescendantOf(map) == ConfigurationPropertyState.PRESENT);
    }

    private static ConfigurationPropertySource environmentOf(String variable) {
        return ConfigurationPropertySource.from(new SystemEnvironmentPropertySource(
            StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, Map.of(variable, "given")));
    }

    /** The names under the host's environment, which a compose file writes as a list of NAME=value or as a map. */
    private static List<String> givenToTheHostBy(Path composeFile) {
        PropertySource<?> compose = load(new FileSystemResource(composeFile)).get(0);
        String environment = "services.host-shell.environment";
        return names(compose).filter(name -> name.startsWith(environment)).map(name -> name.endsWith("]")
            ? compose.getProperty(name).toString().split("=")[0] : name.substring(environment.length() + 1)).toList();
    }

    private static List<PropertySource<?>> load(Resource yaml) {
        try {
            return new YamlPropertySourceLoader().load(yaml.getDescription(), yaml);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Stream<String> names(PropertySource<?> source) {
        return Arrays.stream(((EnumerablePropertySource<?>) source).getPropertyNames());
    }

    private static ConfigurationPropertyName name(String setting) {
        return ConfigurationPropertyName.adapt(setting, '.');
    }

    private static ConfigurationPropertyName withoutIndex(ConfigurationPropertyName setting) {
        return setting.isLastElementIndexed() ? setting.getParent() : setting;
    }

    private static Set<String> found(String pattern, String text) {
        return Pattern.compile(pattern).matcher(text).results().map(match -> match.group(1))
            .collect(Collectors.toSet());
    }
}
