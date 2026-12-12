package com.lux.provisioner;

/** Small helpers that write form HTML for the wizard. */
public final class Ui {
    private Ui() {}

    public static String h(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String input(String name, String value, boolean area, String ph) {
        if (area) return "<textarea name=\"" + h(name) + "\" rows=\"3\" placeholder=\"" + h(ph) + "\">" + h(value) + "</textarea>";
        return "<input name=\"" + h(name) + "\" value=\"" + h(value) + "\" placeholder=\"" + h(ph) + "\">";
    }

    /** One labelled input plus (if translatable) ES/FR boxes that show only when that language is ticked. */
    public static String field(String key, String label, String hint, boolean tr, boolean area) {
        StringBuilder b = new StringBuilder("<div class=\"fld\"><label>").append(h(label)).append("</label>");
        b.append(input(key, Defaults.get(key), area, hint));
        if (tr) {
            for (String[] l : Catalog.LANGS) {
                b.append("<div class=\"tr lang-").append(l[0]).append("\" hidden><span>").append(l[0].toUpperCase()).append("</span>")
                 .append(input(key + "." + l[0], Defaults.get(key + "." + l[0]), area, l[1])).append("</div>");
            }
        }
        return b.append("</div>").toString();
    }

    public static String field(Catalog.Field f) { return field(f.key, f.label, f.hint, f.tr, f.area); }

    public static String fields(java.util.List<Catalog.Field> list) {
        StringBuilder b = new StringBuilder("<div class=\"g\">");
        for (Catalog.Field f : list) b.append(field(f));
        return b.append("</div>").toString();
    }

    public static String group(Catalog.Group g) {
        StringBuilder b = new StringBuilder("<div class=\"g\">");
        for (int i = 1; i <= g.max; i++) {
            b.append("<div class=\"rowset\"><h4>").append(h(g.title)).append(' ').append(i).append("</h4>");
            for (Catalog.Sub s : g.subs) b.append(field(g.prefix + i + "." + s.name, s.label, "", s.tr, s.area));
            b.append("</div>");
        }
        return b.append("</div>").toString();
    }
}
