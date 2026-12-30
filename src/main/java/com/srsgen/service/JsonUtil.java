package com.srsgen.service;

public final class JsonUtil {
    private JsonUtil() { }

    /** Strips markdown fences / chatter around the JSON object the model returned. */
    public static String extract(String raw) {
        if (raw == null) return "{}";
        int a = raw.indexOf('{'), b = raw.lastIndexOf('}');
        return (a >= 0 && b > a) ? raw.substring(a, b + 1) : raw;
    }
}
