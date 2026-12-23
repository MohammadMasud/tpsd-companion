package com.tpsd.labs.ch09;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Properties;

/**
 * Configuration management in miniature.
 *
 * <p>Defaults live in {@code app.properties}, which is version-controlled with the code.
 * Each environment overrides them with environment variables. The same build artifact then
 * runs in dev, test and production, and nothing environment-specific is hard-coded
 * (Chapter 2, best practice #12: "Never hard-code the deployment infrastructure").
 *
 * <p>Lookup order for key {@code tasks.max-title-length}: environment variable
 * {@code TASKS_MAX_TITLE_LENGTH}, then {@code app.properties}.
 */
public final class AppConfig {

    private final Properties defaults;
    private final Map<String, String> environment;

    AppConfig(Properties defaults, Map<String, String> environment) {
        this.defaults = defaults;
        this.environment = environment;
    }

    /** Production entry point: real environment variables plus the bundled defaults. */
    public static AppConfig fromEnvironment() {
        return load(System.getenv());
    }

    public static AppConfig load(Map<String, String> environment) {
        Properties defaults = new Properties();
        try (InputStream in = AppConfig.class.getResourceAsStream("/app.properties")) {
            if (in == null) {
                throw new IllegalStateException("app.properties not found on the classpath");
            }
            defaults.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new AppConfig(defaults, environment);
    }

    public int maxTitleLength() {
        return intValue("tasks.max-title-length");
    }

    public int maxDescriptionLength() {
        return intValue("tasks.max-description-length");
    }

    public int maxYearsAhead() {
        return intValue("tasks.max-years-ahead");
    }

    public boolean allowPastDueDates() {
        return Boolean.parseBoolean(value("tasks.allow-past-due-dates"));
    }

    /** A logical name, never an IP address or physical host name (best practice #12). */
    public String databaseUrl() {
        return value("tasks.database-url");
    }

    String value(String key) {
        String fromEnv = environment.get(toEnvName(key));
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv.strip();
        }
        String fromFile = defaults.getProperty(key);
        if (fromFile == null) {
            throw new IllegalStateException("Missing configuration: " + key);
        }
        return fromFile.strip();
    }

    private int intValue(String key) {
        String raw = value(key);
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Configuration " + key + " must be a number but was '" + raw + "'", e);
        }
    }

    static String toEnvName(String key) {
        return key.toUpperCase(java.util.Locale.ROOT).replace('.', '_').replace('-', '_');
    }
}
