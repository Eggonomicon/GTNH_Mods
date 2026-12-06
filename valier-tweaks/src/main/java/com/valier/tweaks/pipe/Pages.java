package com.valier.tweaks.pipe;

/**
 * 2.5.0: filter lists in pages of {@link FilterList#PAGE} (the menus' 18 ghost slots), three of them: 54 entries a list
 * (pipe faces and loot spawners alike). What the menus share: the page turned by an arrow or the mouse wheel, and the
 * "Page 2/3" label.
 */
public final class Pages {

    /** Pages a list has. */
    public static final int COUNT = FilterList.MAX / FilterList.PAGE;

    private Pages() {}

    /** The page after turning by {@code by} (no wrapping round). */
    public static int turn(int page, int pages, int by) {
        return Math.max(0, Math.min(pages - 1, page + by));
    }

    /** The page after a mouse wheel step: up ({@code wheel} 1) shows the page before, down (-1) the next. */
    public static int wheel(int page, int pages, int wheel) {
        return turn(page, pages, wheel > 0 ? -1 : wheel < 0 ? 1 : 0);
    }

    /** "Page 2/3": the page shown (from 1) and how many. */
    public static String label(int page, int pages) {
        return "Page " + (page + 1) + "/" + pages;
    }

    /** The first entry a page shows. */
    public static int first(int page) {
        return page * FilterList.PAGE;
    }
}
