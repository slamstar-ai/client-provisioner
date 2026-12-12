package com.lux.provisioner;

import java.util.Arrays;
import java.util.List;

/** Every field the wizard collects. One place to add or rename a key. */
public final class Catalog {
    private Catalog() {}

    public static final class Field {
        public final String key, label, hint;
        public final boolean tr, area, warnTr;
        Field(String key, String label, String hint, boolean tr, boolean area, boolean warnTr) {
            this.key = key; this.label = label; this.hint = hint; this.tr = tr; this.area = area; this.warnTr = warnTr;
        }
    }

    /** One sub-field of a repeating row (hours, offices, bio paragraphs, markets). */
    public static final class Sub {
        public final String name, label;
        public final boolean tr, area;
        Sub(String name, String label, boolean tr, boolean area) { this.name = name; this.label = label; this.tr = tr; this.area = area; }
    }

    public static final class Group {
        public final String prefix, title, section;
        public final int max;
        public final List<Sub> subs;
        Group(String prefix, String title, String section, int max, Sub... subs) {
            this.prefix = prefix; this.title = title; this.section = section; this.max = max; this.subs = Arrays.asList(subs);
        }
        public String countKey() { return prefix + "count"; }
    }

    private static Field f(String k, String l, String h) { return new Field(k, l, h, false, false, false); }
    private static Field t(String k, String l, String h) { return new Field(k, l, h, true, false, true); }
    private static Field tArea(String k, String l, String h) { return new Field(k, l, h, true, true, true); }
    private static Field optArea(String k, String l, String h) { return new Field(k, l, h, true, true, false); }
    private static Field optT(String k, String l, String h) { return new Field(k, l, h, true, false, false); }

    public static final List<Field> BUSINESS = Arrays.asList(
        f("client.businessName", "Business name *", "Snell Group"),
        t("client.tagline", "Tagline", "Upscale Real Estate in the DC Metro Area"),
        f("client.logoPath", "Logo path", "/assets/images/logo.png"),
        f("client.faviconPath", "Favicon path", "/assets/images/favicon.ico"),
        f("client.baseUrl",
  "Website address (HTTPS URL) *",
  ""),
        f("client.contextRoot",
  "Application context root",
  "Leave blank to derive it from the agent name, for example pamelarealtor"));

    public static final List<Field> AGENT = Arrays.asList(
        f("client.agentName", "Agent name *", "Jennifer Snell"),
        f("client.agentTitle", "Agent title", "REALTOR\u00AE"),
        f("client.agentPhoto", "Agent photo path", "/assets/images/agent.jpg"),
        f("client.agentLicense", "License number", "MD LIC #..."),
        t("client.agentRole", "Agent role", "Luxury Real Estate Advisor"),
        f("client.brokerageName", "Brokerage", ""),
        optArea("client.agentBio", "Short agent bio", "Used where a one-paragraph bio is needed"),
        f("client.serviceAreas", "Service areas", "Washington DC and Maryland"));

    public static final List<Field> CONTACT = Arrays.asList(
        f("client.phone", "Phone", "(301) 555-0100"),
        f("client.email", "Email", "info@example.com"),
        f("client.address", "Full address", "2434 West Potomac Dr, Potomac Hills, MD 20854"));

    public static final List<Field> SOCIAL = Arrays.asList(
        f("client.instagram", "Instagram URL", ""),
        f("client.facebook", "Facebook URL", ""),
        f("client.linkedin", "LinkedIn URL", ""),
        f("client.youtube", "YouTube URL", ""),
        f("client.zillow", "Zillow URL", ""),
        f("client.realtorCom", "Realtor.com URL", ""));

    public static final List<Field> APIS = Arrays.asList(
        f("client.mapsApiKey", "Google Maps API key", "Each client needs a key that allows their own domain"),
        f("client.analyticsId", "Analytics ID", "G-XXXXXXXXXX"));

    /**
     * Shared listing-video NFS infrastructure.
     * Credentials remain external. The generated setup script verifies
     * the configured NFS contract but the provisioner web application
     * does not contact or modify the NFS server.
     */
    public static final List<Field> VIDEO_STORAGE = Arrays.asList(
        f("srv.video.nfsServer",
          "Video NFS server",
          "10.0.0.47"),
        f("srv.video.nfsExport",
          "Video NFS export",
          "/home/snell-media/videos"),
        f("srv.video.clientAddress",
          "Application server IPv4 address",
          "Specific IPv4 address authorized by the NFS server"));

    public static final String EMAIL_ENABLED_KEY = "srv.email.enabled";

    /** Non-secret email delivery configuration. Credentials remain external. */
    public static final List<Field> EMAIL = Arrays.asList(
        f("srv.email.provider", "Email provider", "smtp"),
        f("srv.email.smtpHost", "SMTP host", "smtp.example.com"),
        f("srv.email.smtpPort", "SMTP port", "587"),
        f("srv.email.tlsMode", "TLS mode", "starttls"),
        f("srv.email.username", "SMTP username", "Non-secret account identifier"),
        f("srv.email.fromAddress", "From address", "website@example.com"));

    public static final List<Field> COLORS = Arrays.asList(
        f("client.primaryColor", "Primary color", ""),
        f("client.primaryColorDark", "Primary dark", ""),
        f("client.primaryColorRgb", "Primary RGB", "r,g,b"),
        f("client.backgroundColor", "Background", ""),
        f("client.backgroundCard", "Card background", ""),
        f("client.textColor", "Text color", ""),
        f("client.textMuted", "Muted text", ""),
        f("client.fontFamily", "Body/interface font family", ""),
        f("client.navBackground", "Nav bar background (optional)", "blank = use theme default"),
        f("client.navText", "Nav bar text (optional)", "blank = use theme default"),
        f("client.footerBackground", "Footer background (optional)", "blank = use theme default"),
        f("client.heroFrom", "Hero gradient start (optional)", "blank = use theme default"),
        f("client.heroTo", "Hero gradient end (optional)", "blank = use theme default"),
        f("client.onPrimary", "Text on primary buttons (optional)", "blank = white"),
        f("client.headingFont", "Display/heading font family", "blank = same as body/interface font"),
        f("client.ctaBackground", "Alerts band button color (optional)", "blank = white"),
        f("client.ctaButtonText", "Alerts band button text (optional)", "blank = primary color"),
        f("client.footerBrand", "Footer brand color (optional)", "blank = white"),
        f("client.photoBorder", "Photo frame (optional)", "blank = default frame, none = no frame"));

    public static final List<Field> SEO = Arrays.asList(
        t("client.metaDescription", "Meta description", "One or two sentences for search results"),
        optT("client.metaKeywords", "Meta keywords", "comma separated"));

    public static final List<Field> HOME_HERO = Arrays.asList(
        t("client.heroCtaPrimary", "Hero main button", ""),
        t("client.heroCtaSecondary", "Hero second button", ""));

    public static final List<Field> HOME_LINKS = Arrays.asList(
        t("client.linkListings", "Link: listings", ""),
        t("client.linkBuyer", "Link: buyer guide", ""),
        t("client.linkSeller", "Link: seller guide", ""));

    public static final List<Field> CTA = Arrays.asList(
        tArea("client.ctaText", "Closing text", ""),
        t("client.ctaLink", "Closing link text", "Use {agentName} for the agent's name"));

    public static final List<Field> LEGAL = Arrays.asList(
        optArea("client.legalDisclaimer", "Legal footer text (optional)", "Only if the client's brokerage requires one. Leave blank otherwise."));

    public static final List<Field> HERO_MEDIA = Arrays.asList(
        f("hero.mp4", "Hero video path (optional)", "/assets/images/hero.mp4"),
        f("hero.poster", "Hero poster image (optional)", "/assets/images/hero-poster.jpg"));

    public static final Group HOURS = new Group("client.hours.", "Office hours", "OFFICE HOURS", 5,
        new Sub("label", "Days", false, false), new Sub("time", "Time", false, false));
    public static final Group OFFICES = new Group("client.office.", "Office location", "OFFICE LOCATIONS", 3,
        new Sub("city", "City, State (display)", false, false), new Sub("street", "Street", false, false),
        new Sub("cityStateZip", "City, State ZIP", false, false), new Sub("mapsUrl", "Maps directions link (blank = auto)", false, false));
    public static final Group BIO = new Group("client.bio.", "Bio paragraph", "HOME PAGE: BIO", 5,
        new Sub("text", "Text (use {agentName} and {brokerageName})", true, true));
    public static final Group MARKETS = new Group("client.markets.", "Neighborhood line", "HOME PAGE: NEIGHBORHOOD LIST", 5,
        new Sub("text", "Text (&middot; separates names)", true, false));
    public static final Group MAPS = new Group("client.map.", "Explore-the-Area location", "HOME PAGE: EXPLORE THE AREA", 10,
        new Sub("region", "Region code", false, false),
        new Sub("query", "Google Maps query", false, false),
        new Sub("address", "Address or destination", false, false),
        new Sub("label", "Display label", false, false));

    /** Languages offered besides English. */
    public static final String[][] LANGS = { {"es", "Spanish"}, {"fr", "French"} };
}
