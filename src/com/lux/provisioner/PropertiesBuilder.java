package com.lux.provisioner;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns the submitted form (a flat map keyed by property name) into client.properties and the setup script. */
public final class PropertiesBuilder {
    private PropertiesBuilder() {}

    /** Escape for a .properties file: backslash, newline, and anything non-ASCII as \\uXXXX. */
    static String esc(String s) {
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) {
            if (ch == '\\') b.append("\\\\");
            else if (ch == '\n') b.append("\\n");
            else if (ch == '\r') { /* skip */ }
            else if (ch > 126) b.append(String.format("\\u%04x", (int) ch));
            else b.append(ch);
        }
        return b.toString();
    }

    static String val(Map<String, String> p, String k) { String v = p.get(k); return v == null ? "" : v.trim(); }

    /**
     * Returns a plain HTTPS URL.
     *
     * Some rich-text clients may submit a URL as a complete HTML
     * anchor. Extract the href value before validation or output.
     * Other invalid HTML remains unchanged so Checker can reject it.
     */
    static String normalizeBaseUrl(String raw) {

        String value =
            raw == null
                ? ""
                : raw.trim();

        /*
         * A plain URL needs no transformation.
         */
        if (!value.regionMatches(
                true,
                0,
                "<a",
                0,
                2)) {

            return value;
        }

        /*
         * Some rich-text clients submit a pasted URL as:
         *
         * <a href="https://example.com" ...>
         *     https://example.com
         * </a>
         *
         * Extract only the href value.
         */
        String lower =
            value.toLowerCase(
                java.util.Locale.ROOT
            );

        int href =
            lower.indexOf(
                "href="
            );

        if (href < 0) {
            return value;
        }

        int quotePos =
            href + 5;

        while (quotePos < value.length()
                && Character.isWhitespace(
                    value.charAt(quotePos)
                )) {

            quotePos++;
        }

        if (quotePos >= value.length()) {
            return value;
        }

        char quote =
            value.charAt(quotePos);

        if (quote != '"'
                && quote != '\'') {

            return value;
        }

        int urlStart =
            quotePos + 1;

        int urlEnd =
            value.indexOf(
                quote,
                urlStart
            );

        if (urlEnd <= urlStart) {
            return value;
        }

        String url =
            value.substring(
                urlStart,
                urlEnd
            ).trim();

        if (!url.toLowerCase(
                java.util.Locale.ROOT
            ).startsWith("https://")) {

            return value;
        }

        return url;
    }

    /** Form value, or the built-in default when the form did not send the key at all. */
    static String valOr(Map<String, String> p, String k) { return p.containsKey(k) ? val(p, k) : Defaults.get(k); }

    static List<String> extraLangs(Map<String, String> p) {
        List<String> out = new ArrayList<>();
        for (String[] l : Catalog.LANGS) if ("on".equals(p.get("lang." + l[0]))) out.add(l[0]);
        return out;
    }

    private static void kv(StringBuilder b, String k, String v) { b.append(k).append('=').append(esc(v)).append('\n'); }

    private static void section(StringBuilder b, String title) { b.append("\n# \u2500\u2500 ").append(title).append(" \u2500\u2500\n"); }

    /** Writes key=value, then key.es / key.fr for ticked languages when a translation was given. */
    private static void emit(StringBuilder b, Map<String, String> p, String key, boolean tr) {
        kv(b, key, valOr(p, key));
        if (!tr) return;
        for (String lang : extraLangs(p)) {
            String v = valOr(p, key + "." + lang);
            if (!v.isEmpty()) kv(b, key + "." + lang, v);
        }
    }

    private static void emitList(StringBuilder b, Map<String, String> p, String title, List<Catalog.Field> fields) {
        section(b, title);
        for (Catalog.Field f : fields) emit(b, p, f.key, f.tr);
    }

    /** Rows with a non-empty first sub-field are packed into 1..N so there are no gaps. */
    private static void emitGroup(StringBuilder b, Map<String, String> p, Catalog.Group g) {
        section(b, g.section);
        List<Integer> used = new ArrayList<>();
        for (int i = 1; i <= g.max; i++) if (!val(p, g.prefix + i + "." + g.subs.get(0).name).isEmpty()) used.add(i);
        kv(b, g.countKey(), String.valueOf(used.size()));
        int n = 0;
        for (int src : used) {
            n++;
            for (Catalog.Sub s : g.subs) {
                String from = g.prefix + src + "." + s.name, to = g.prefix + n + "." + s.name;
                String v = val(p, from);
                if (g == Catalog.OFFICES && s.name.equals("mapsUrl") && v.isEmpty()) v = mapsUrl(p, src);
                kv(b, to, v);
                if (s.tr) for (String lang : extraLangs(p)) {
                    String t = val(p, from + "." + lang);
                    if (!t.isEmpty()) kv(b, to + "." + lang, t);
                }
            }
        }
    }

    private static String mapsUrl(Map<String, String> p, int i) {
        String a =
                val(p, "client.office." + i + ".street")
                + " "
                + val(p, "client.office." + i + ".cityStateZip");

        return "https://"
                + "www.google.com/maps/dir/?api=1&destination="
                + URLEncoder.encode(
                        a.trim(),
                        StandardCharsets.UTF_8);
    }

    public static String slug(Map<String, String> p) {
        String x = val(p, "client.agentName").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "");
        return x.isEmpty() ? "client" : x;
    }

    static String defaultDatasource(Map<String, String> p) {
        String s = slug(p);
        return "java:/jdbc/" + Character.toUpperCase(s.charAt(0)) + s.substring(1) + "DS";
    }

static String contextRoot(Map<String, String> p) {
    String root = val(p, "client.contextRoot");

    if ("/".equals(root)) {
        return "/";
    }

    if (root.isEmpty()) {
        root = slug(p);
    }

    root = root.trim();

    while (root.startsWith("/")) {
        root = root.substring(1);
    }

    root = root.replaceAll("[^A-Za-z0-9._-]+", "-");
    root = root.replaceAll("^-+|-+$", "");

    if (root.isEmpty()) {
        root = slug(p);
    }

    return "/" + root;
}

public static String properties(Map<String, String> p) {
    StringBuilder b = new StringBuilder();

    b.append("# Client configuration - ")
        .append(esc(val(p, "client.agentName")))
        .append('\n');

    b.append("# Generated ")
        .append(LocalDate.now())
        .append(" by the Client Provisioner. "
              + "Read at startup: rebuild/redeploy after editing.\n");

    section(b, "BUSINESS IDENTITY");

    for (Catalog.Field f : Catalog.BUSINESS) {
        if ("client.contextRoot".equals(f.key)) {
            kv(b, f.key, contextRoot(p));
        } else {
            emit(b, p, f.key, f.tr);
        }
    }

    emitList(b, p, "AGENT", Catalog.AGENT);

        emitList(b, p, "CONTACT", Catalog.CONTACT);
        section(b, "SERVICE REGIONS");
        List<String> regions = new ArrayList<>();
        for (String r : new String[]{"dc", "md", "va"}) if ("on".equals(p.get("region." + r))) regions.add(r);
        kv(b, "client.regions", regions.isEmpty() ? "dc,md,va" : String.join(",", regions));

        emitGroup(b, p, Catalog.HOURS);
        emitGroup(b, p, Catalog.OFFICES);
        emitList(b, p, "SOCIAL MEDIA", Catalog.SOCIAL);
        emitList(b, p, "GOOGLE APIs", Catalog.APIS);

        section(b, "EMAIL DELIVERY");
        kv(b, Catalog.EMAIL_ENABLED_KEY,
            String.valueOf("on".equals(p.get(Catalog.EMAIL_ENABLED_KEY))));
        for (Catalog.Field f : Catalog.EMAIL) {
            kv(b, f.key, val(p, f.key));
        }

        section(b, "BRANDING (palette: " + (val(p, "palette").isEmpty() ? "custom" : val(p, "palette")) + ")");
        for (Catalog.Field f : Catalog.COLORS) emit(b, p, f.key, false);

        emitList(b, p, "SEO", Catalog.SEO);

        section(b, "FEATURES");
        for (String k : Feature.LIVE.keySet()) kv(b, "feature." + k, String.valueOf("on".equals(p.get("feature." + k))));
        for (String k : Feature.PLANNED.keySet()) if ("on".equals(p.get("feature." + k))) kv(b, "feature." + k, "true");
        List<String> langs = extraLangs(p);
        kv(b, "feature.languages", String.valueOf(!langs.isEmpty()));

        section(b, "DATABASE");
        String ds = val(p, "client.datasourceName");
        kv(b, "client.datasourceName", ds.isEmpty() ? defaultDatasource(p) : ds);

        section(b, "LANGUAGES");
        kv(b, "client.languages", "en" + (langs.isEmpty() ? "" : "," + String.join(",", langs)));

        if (!val(p, "hero.mp4").isEmpty() || !val(p, "hero.poster").isEmpty()) {
            section(b, "HERO MEDIA");
            kv(b, "hero.mp4", val(p, "hero.mp4"));
            kv(b, "hero.poster", val(p, "hero.poster"));
        }

        section(b, "HOME PAGE: HERO");
        for (Catalog.Field f : Catalog.HOME_HERO) emit(b, p, f.key, true);
        section(b, "HOME PAGE: LINKS");
        for (Catalog.Field f : Catalog.HOME_LINKS) emit(b, p, f.key, true);
        emitGroup(b, p, Catalog.BIO);
        emitGroup(b, p, Catalog.MARKETS);
        emitGroup(b, p, Catalog.MAPS);
        section(b, "HOME PAGE: CLOSING CTA");
        for (Catalog.Field f : Catalog.CTA) emit(b, p, f.key, true);

        emitList(b, p, "LEGAL", Catalog.LEGAL);

        section(b, "NAVIGATION LABELS");
        for (String k : Defaults.navKeys()) emit(b, p, k, true);
        kv(
            b,
            "client.videoStorageRoot",
            "/mnt/" + slug(p) + "-media/videos"
        );

        return b.toString();
    }

    static String host(Map<String, String> p) {
        String u = val(p, "client.baseUrl").replaceFirst("^https?://", "");
        int i = u.indexOf('/');
        return i >= 0 ? u.substring(0, i) : u;
    }

    static String dbName(Map<String, String> p) { String v = val(p, "srv.dbName"); return v.isEmpty() ? slug(p) + "db" : v; }
    static String installDir(Map<String, String> p) { String v = val(p, "srv.installDir"); return v.isEmpty() ? "/home/ramon/" + slug(p) : v; }
    static String port(Map<String, String> p) { String v = val(p, "srv.port"); return v.isEmpty() ? "8080" : v; }

    /** Setup script. It is DOWNLOADED, never run by the app: read it, then run it yourself. */
    public static String script(Map<String, String> p) {
        String ds = val(p, "client.datasourceName");
        if (ds.isEmpty()) ds = defaultDatasource(p);
        return "#!/bin/bash\n"
            + "# New client setup: " + val(p, "client.agentName") + "  (" + LocalDate.now() + ")\n"
            + "# REVIEW BEFORE RUNNING. Adjust the variables at the top.\n"
            + "set -e\n"
            + "TEMPLATE_DIR=/home/ramon/snell          # source tree to copy\n"
            + "TEMPLATE_DB=snelldb                     # DB whose schema is cloned\n"
            + "DB_HOST=wonder2\n"
            + "DB_USER=postgres\n"
            + "JBOSS=/opt/eap8/jboss-eap-8.1\n"
            + "LEAK_PATTERN='snell|jennifer|555-0100|snell\\.com'   # words that belong to the TEMPLATE client\n\n"
            + "NEW_DIR=" + installDir(p) + "\n"
            + "NEW_DB=" + dbName(p) + "\n"
            + "DS_NAME=" + ds + "\n\n"
            + "[ -e \"$NEW_DIR\" ] && { echo \"$NEW_DIR already exists - stopping\"; exit 1; }\n"
            + "echo '1/4 Copying project (build output and backup folders are left out)'\n"
            + "mkdir -p \"$NEW_DIR\"\n"
            + "tar -C \"$TEMPLATE_DIR\" --exclude=./build --exclude='*.bak*' --exclude=./.git -cf - . | tar -C \"$NEW_DIR\" -xf -\n"
            + "cp client.properties \"$NEW_DIR/web/WEB-INF/client.properties\"\n"
            + "(cd \"$NEW_DIR\" && ./prepare-persistence.sh)\n"
            + "echo 'Scanning the copy for template-client details...'\n"
            + "if grep -rniE \"$LEAK_PATTERN\" \"$NEW_DIR/src\" \"$NEW_DIR/web\" --include=*.java --include=*.jsp --include=*.xml --include=*.js | cut -c1-160 | head -40 | grep .; then\n"
            + "  echo 'WARNING: the lines above still mention the template client. Fix them before going live.'\n"
            + "fi\n\n"
            + "echo '2/4 Creating empty database from template schema'\n"
            + "createdb -h $DB_HOST -U $DB_USER \"$NEW_DB\"\n"
            + "pg_dump -h $DB_HOST -U $DB_USER --schema-only \"$TEMPLATE_DB\" | psql -h $DB_HOST -U $DB_USER \"$NEW_DB\"\n\n"
            + "echo '3/4 Datasource (run in jboss-cli, fill in the DB password)'\n"
            + "cat <<CLI\n"
            + "data-source add --name=" + slug(p) + "DS --jndi-name=$DS_NAME --driver-name=postgresql \\\n"
            + "  --connection-url=jdbc:postgresql://$DB_HOST:5432/$NEW_DB --user-name=APP_USER --password=APP_PASSWORD\n"
            + "CLI\n\n"
            + "echo '4/4 Next: cd '$NEW_DIR' && ./build.sh, copy the WAR to '$JBOSS'/standalone/deployments and touch <war>.dodeploy'\n"
            + "echo 'Also check persistence-unit and datasource names still point at the template client.'\n"
            + "echo 'DNS: point " + host(p) + " at this server (port " + port(p) + " behind your proxy).'\n"
            + "echo 'Google Maps: add https://" + host(p) + "/* to the key referrer list, or use a new key.'\n";
    }
}
