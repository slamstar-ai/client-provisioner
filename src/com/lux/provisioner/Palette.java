package com.lux.provisioner;

import java.util.LinkedHashMap;
import java.util.Map;

/** Colour palettes. Each one fills the 8 branding keys in client.properties. */
public final class Palette {
    public final String id, label, primaryColor, primaryColorDark, primaryColorRgb,
            backgroundColor, backgroundCard, textColor, textMuted, fontFamily;

    private Palette(String id, String label, String p, String pd, String rgb, String bg, String card,
                    String text, String muted, String font) {
        this.id = id; this.label = label; this.primaryColor = p; this.primaryColorDark = pd;
        this.primaryColorRgb = rgb; this.backgroundColor = bg; this.backgroundCard = card;
        this.textColor = text; this.textMuted = muted; this.fontFamily = font;
    }

    public static final Map<String, Palette> ALL = new LinkedHashMap<>();
    private static void add(Palette p) { ALL.put(p.id, p); }

    static {
        add(new Palette("forest-green", "Forest Green (Snell)", "#3D5A4C", "#2C4438", "61,90,76", "#F7F5F0", "#FFFFFF", "#1C2B22", "#5C7268", "Playfair Display, Georgia, serif"));
        add(new Palette("potomac-navy", "Potomac Navy", "#1B3A5C", "#12294A", "27,58,92", "#F4F6F8", "#FFFFFF", "#1A2332", "#6B7C8D", "Mulish, sans-serif"));
        add(new Palette("georgetown-sage", "Georgetown Sage", "#4A6741", "#364D30", "74,103,65", "#F5F7F3", "#FFFFFF", "#22301F", "#6F7C6B", "Mulish, sans-serif"));
        add(new Palette("capitol-slate", "Capitol Slate", "#475569", "#334155", "71,85,105", "#F1F5F9", "#FFFFFF", "#0F172A", "#64748B", "Mulish, sans-serif"));
        add(new Palette("dupont-gold", "Dupont Gold", "#92702A", "#6E5320", "146,112,42", "#FAF7EF", "#FFFFFF", "#2B2414", "#7A6E55", "Mulish, sans-serif"));
        add(new Palette("chevy-chase-blush", "Chevy Chase Blush", "#C2657A", "#9E4A5E", "194,101,122", "#FDF2F4", "#FFFFFF", "#3A1F26", "#8A6A72", "Mulish, sans-serif"));
        add(new Palette("noir-gold", "Noir Gold (dark)", "#C9A84C", "#A88A36", "201,168,76", "#080808", "#141414", "#F2EEE3", "#A89F86", "Cormorant Garamond, Georgia, serif"));
        add(new Palette("editorial-gold", "Editorial Gold (dark)", "#C9A84C", "#B8922F", "201,168,76", "#0D0D0D", "#0F0F0F", "#F0F0F0", "#C8C2B4", "Georgia, 'Times New Roman', serif"));
    }

    /** JSON for the browser: {"id":{"client.primaryColor":"#..", ...}, ...} */
    private static final String[] EXTRA_KEYS = {
        "client.navBackground", "client.navText", "client.footerBackground",
        "client.heroFrom", "client.heroTo", "client.onPrimary", "client.headingFont",
        "client.ctaBackground", "client.ctaButtonText", "client.footerBrand", "client.photoBorder" };

    private static final Map<String, Map<String, String>> EXTRAS = new LinkedHashMap<>();

    private static String extra(String id, String key) {
        Map<String, String> m = EXTRAS.get(id);
        String v = m == null ? null : m.get(key);
        return v == null ? "" : v;
    }

    static {
        add(new Palette("executive-gold", "Executive Black & Gold", "#c9a84c", "#b8922f", "201,168,76", "#f5f5f5", "#ffffff", "#333333", "#677580", "Mulish, Arial, sans-serif"));
        Map<String, String> m = new LinkedHashMap<>();
        m.put("client.navBackground", "#080808");
        m.put("client.navText", "#c8c2b4");
        m.put("client.footerBackground", "#0a0a0a");
        m.put("client.heroFrom", "#0d0d0d");
        m.put("client.heroTo", "#12100a");
        m.put("client.onPrimary", "#0d0d0d");
        m.put("client.headingFont", "Playfair Display, Georgia, serif");
        m.put("client.ctaBackground", "#c9a84c");
        m.put("client.ctaButtonText", "#0d0d0d");
        m.put("client.footerBrand", "#c9a84c");
        m.put("client.photoBorder", "none");
        EXTRAS.put("executive-gold", m);
    }

    public static String json() {
        StringBuilder b = new StringBuilder("{");
        boolean first = true;
        for (Palette p : ALL.values()) {
            if (!first) b.append(',');
            first = false;
            b.append('"').append(p.id).append("\":{");
            b.append(j("client.primaryColor", p.primaryColor)).append(',');
            b.append(j("client.primaryColorDark", p.primaryColorDark)).append(',');
            b.append(j("client.primaryColorRgb", p.primaryColorRgb)).append(',');
            b.append(j("client.backgroundColor", p.backgroundColor)).append(',');
            b.append(j("client.backgroundCard", p.backgroundCard)).append(',');
            b.append(j("client.textColor", p.textColor)).append(',');
            b.append(j("client.textMuted", p.textMuted)).append(',');
            b.append(j("client.fontFamily", p.fontFamily));
            for (String xk : EXTRA_KEYS) b.append(',').append(j(xk, extra(p.id, xk)));
            b.append('}');
        }
        return b.append('}').toString();
    }
    private static String j(String k, String v) { return '"' + k + "\":\"" + v.replace("\"", "\\\"") + '"'; }
}
