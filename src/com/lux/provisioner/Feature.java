package com.lux.provisioner;

import java.util.LinkedHashMap;
import java.util.Map;

/** Feature switches. LIVE ones are always written to client.properties; PLANNED ones only when ticked. */
public final class Feature {
    public final String key, label, note;

    private Feature(String key, String label, String note) {
        this.key = key;
        this.label = label;
        this.note = note;
    }

    public static final Map<String, Feature> LIVE = new LinkedHashMap<>();
    public static final Map<String, Feature> PLANNED = new LinkedHashMap<>();

    private static void live(String k, String l, String n) {
        LIVE.put(k, new Feature(k, l, n));
    }

    private static void planned(String k, String l, String n) {
        PLANNED.put(k, new Feature(k, l, n));
    }

    static {
        live("crm",
             "CRM / Lead Pipeline",
             "Lead capture and pipeline tracking");

        live("blog",
             "Blog / Content Studio",
             "Blog pages and editor");

        live("newsletter",
             "Email Newsletter",
             "Newsletter sign-up page");

        live("admin",
             "Admin Dashboard",
             "Needs admin credentials set");

        live("search",
             "Property Search Bar",
             "Needs a listings source");

        live("communities",
             "Community Pages",
             "Needs content per community");

        live("agentHomepage",
             "Agent Homepage",
             "Personalized agent homepage with bio, photo, contact information and property search");

        live("featuredListings",
             "Featured Listings",
             "Display selected properties on the agent homepage");

        // "languages" is not a checkbox:
        // it is switched on automatically when Spanish or French is ticked.

        planned("videoHero",
                "Hero Video",
                "Needs hero MP4 + poster image");

        planned("marketReports",
                "Market Reports",
                "Needs MLS data feed");

        planned("listingAlerts",
                "Listing Alerts",
                "Needs IDX saved-search support");

        live("mortgageCalc",
             "Mortgage Calculator",
             "Built-in mortgage payment calculator");

        planned("openHouse",
                "Open House Calendar",
                "Needs a calendar feed");

        planned("liveChat",
                "Live Chat",
                "Needs Tidio/Intercom account");
    }
}
