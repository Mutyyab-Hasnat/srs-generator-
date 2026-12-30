package com.srsgen.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Singleton: reads config.properties (working dir); environment variables override it. */
public final class Config {
    private static final Config INSTANCE = new Config();
    private final Properties props = new Properties();

    private Config() {
        File f = new File("config.properties");
        if (f.exists()) {
            try (InputStream in = new FileInputStream(f)) {
                props.load(in);
            } catch (IOException ignored) { }
        }
    }

    public static Config get() { return INSTANCE; }

    public String value(String key, String def) {
        String env = System.getenv(key);
        if (env != null && !env.isBlank()) return env.trim();
        String v = props.getProperty(key);
        return (v == null || v.isBlank()) ? def : v.trim();
    }
}
