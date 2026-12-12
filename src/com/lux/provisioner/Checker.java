package com.lux.provisioner;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Problems to show before download. Lines start with ERROR: (blocks download) or WARN:. */
public final class Checker {
    private Checker() {}

    private static String v(Map<String, String> p, String k) { return PropertiesBuilder.val(p, k); }

    public static List<String> check(Map<String, String> p) {
        List<String> out = new ArrayList<>();
        if (v(p, "client.agentName").isEmpty()) out.add("ERROR: Agent name is required.");
        if (v(p, "client.businessName").isEmpty()) out.add("ERROR: Business name is required.");
        String url = v(p, "client.baseUrl");
        if (!url.matches(
                "https://[A-Za-z0-9.-]+"
                + "(?::[0-9]{2,5})?"
                + "(?:/[^\\s<>]*)?")) {
            out.add(
                    "ERROR: Website address must be a plain HTTPS URL.");
        }
        if (!PropertiesBuilder.installDir(p).matches("/[A-Za-z0-9_./-]+")) out.add("ERROR: Install folder has unsupported characters.");
        if (!PropertiesBuilder.port(p).matches("\\d{2,5}")) out.add("ERROR: Port must be a number.");
        String videoNfsServer =
                v(p, "srv.video.nfsServer");
        String videoNfsExport =
                v(p, "srv.video.nfsExport");
        String videoClientAddress =
                v(p, "srv.video.clientAddress");

        if (videoNfsServer.isEmpty()) {
            out.add("ERROR: Video NFS server is required.");
        } else if (!videoNfsServer.matches(
                "[A-Za-z0-9.-]+")) {
            out.add(
                    "ERROR: Video NFS server contains "
                    + "unsupported characters.");
        }

        if (videoNfsExport.isEmpty()) {
            out.add("ERROR: Video NFS export is required.");
        } else if (!videoNfsExport.matches(
                "/[A-Za-z0-9_./-]+")) {
            out.add(
                    "ERROR: Video NFS export must be an "
                    + "absolute path.");
        }

        if (videoClientAddress.isEmpty()) {
            out.add(
                    "ERROR: Application server IPv4 address "
                    + "is required for source-restricted "
                    + "NFS authorization.");
        } else if (!videoClientAddress.matches(
                "(?:[0-9]{1,3}\\.){3}[0-9]{1,3}")) {
            out.add(
                    "ERROR: Application server IPv4 address "
                    + "is invalid.");
        }

        String ds = v(p, "client.datasourceName");
        if (!ds.isEmpty() && !ds.matches("java:/[A-Za-z0-9_./-]+")) out.add("ERROR: Datasource name must look like java:/jdbc/NameDS.");

        if (!ScriptBuilder.appUser(p).matches("[a-z][a-z0-9_]{1,40}")) out.add("ERROR: Agent name must start with a letter and be short enough to make a database user name.");
        if (!"on".equals(p.get("region.dc")) && !"on".equals(p.get("region.md")) && !"on".equals(p.get("region.va")))
            out.add("WARN: No service region is ticked in step 1, so all three (DC, Maryland, Virginia) will be used.");
        String email = v(p, "client.email");
        if (email.isEmpty() || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) out.add("WARN: Email is blank or not a valid address.");
        if (v(p, "client.phone").isEmpty()) out.add("WARN: Phone is blank.");
        if (v(p, "client.mapsApiKey").isEmpty()) out.add("WARN: Google Maps key is blank; maps and the valuation tool will not work.");
        else out.add(
                "WARN: Make sure the Maps key allows https://"
                + PropertiesBuilder.host(p)
                + "/* (keys are locked to specific domains).");
        String ga = v(p, "client.analyticsId");
        if (ga.isEmpty() || ga.contains("XXXX")) out.add("WARN: Analytics ID is blank or still a placeholder.");
        if (v(p, "client.agentLicense").contains("XXXX")) out.add("WARN: License number is still a placeholder.");


        // Licence state versus address state
        Matcher am = Pattern.compile(",\\s*([A-Z]{2})\\s+\\d{5}").matcher(v(p, "client.address"));
        Matcher lm = Pattern.compile("^\\s*([A-Z]{2})\\b").matcher(v(p, "client.agentLicense"));
        String addrState = am.find() ? am.group(1) : "";
        if (!addrState.isEmpty() && lm.find() && !lm.group(1).equals(addrState))
            out.add("WARN: License starts with " + lm.group(1) + " but the address is in " + addrState + ".");

        // Image folders
        String logo = v(p, "client.logoPath"), photo = v(p, "client.agentPhoto");
        if (!logo.isEmpty() && !photo.isEmpty() && !folder(logo).equals(folder(photo)))
            out.add("WARN: Logo and agent photo are in different folders (" + folder(logo) + " vs " + folder(photo) + "). Check both files exist.");

        // Communities menu mentions another state
        if (!addrState.isEmpty()) {
            List<String> other = new ArrayList<>();
            for (String k : Defaults.navKeys()) {
                String val = PropertiesBuilder.valOr(p, k);
                Matcher sm = Pattern.compile(",\\s*([A-Z]{2})$").matcher(val);
                if (k.startsWith("client.nav.") && sm.find() && !sm.group(1).equals(addrState) && !sm.group(1).equals("DC")) other.add(val);
            }
            if (!other.isEmpty()) out.add("WARN: Navigation lists places outside " + addrState + ": " + String.join("; ", other) + ". Edit them in step 6.");
        }

        // Missing translations
        List<String> langs = PropertiesBuilder.extraLangs(p);
        List<String> missing = new ArrayList<>();
        for (String lang : langs) {
            for (Catalog.Field f : all()) if (f.tr && f.warnTr && !PropertiesBuilder.valOr(p, f.key).isEmpty() && PropertiesBuilder.valOr(p, f.key + "." + lang).isEmpty()) missing.add(f.key + "." + lang);
            for (Catalog.Group g : new Catalog.Group[]{Catalog.BIO, Catalog.MARKETS}) {
                for (int i = 1; i <= g.max; i++) {
                    String base = g.prefix + i + ".text";
                    if (!v(p, base).isEmpty() && v(p, base + "." + lang).isEmpty()) missing.add(base + "." + lang);
                }
            }
            for (String k : Defaults.navKeys()) if (!PropertiesBuilder.valOr(p, k).isEmpty() && PropertiesBuilder.valOr(p, k + "." + lang).isEmpty()) missing.add(k + "." + lang);
        }
        if (!missing.isEmpty()) {
            int shown = Math.min(8, missing.size());
            out.add("WARN: " + missing.size() + " translation(s) missing, for example: " + String.join(", ", missing.subList(0, shown)) + (missing.size() > shown ? " ..." : ""));
        }
        return out;
    }

    private static String folder(String path) { int i = path.lastIndexOf('/'); return i > 0 ? path.substring(0, i) : "/"; }

    private static List<Catalog.Field> all() {
        List<Catalog.Field> l = new ArrayList<>();
        l.addAll(Catalog.BUSINESS); l.addAll(Catalog.AGENT); l.addAll(Catalog.SEO);
        l.addAll(Catalog.HOME_HERO); l.addAll(Catalog.HOME_LINKS); l.addAll(Catalog.CTA);
        return l;
    }

    public static boolean hasErrors(List<String> list) {
        for (String s : list) if (s.startsWith("ERROR:")) return true;
        return false;
    }
}
