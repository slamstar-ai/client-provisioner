package com.lux.provisioner;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Built-in default labels, loaded in file order from /defaults.properties on the classpath. */
public final class Defaults {
    private static final Map<String, String> MAP = new LinkedHashMap<>();

    static {
        try (InputStream in = Defaults.class.getResourceAsStream("/defaults.properties")) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                String line;
                while ((line = r.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#") || line.indexOf('=') < 0) continue;
                    Properties one = new Properties();
                    one.load(new StringReader(line));
                    for (String k : one.stringPropertyNames()) MAP.put(k, one.getProperty(k));
                }
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private Defaults() {}

    public static String get(String key) { String v = MAP.get(key); return v == null ? "" : v; }

    /** Base (English) navigation keys, in file order. */
    public static List<String> navKeys() {
        List<String> out = new ArrayList<>();
        for (String k : MAP.keySet()) {
            if (k.startsWith("client.nav.") && !k.endsWith(".es") && !k.endsWith(".fr")) out.add(k);
        }
        return out;
    }
}
