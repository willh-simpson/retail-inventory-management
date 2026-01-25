package com.retail.inventory.catalog_service.util;

import lombok.NoArgsConstructor;

import java.util.Locale;

@NoArgsConstructor
public final class SlugUtils {

    public static String slugify(String input) {
        return input
                .toLowerCase(Locale.ROOT)
                .trim()
                .replaceAll("[^a-z0-9\\s-]", "") // removes special characters
                .replaceAll("\\s+", "-") // convert space -> hyphen
                .replaceAll("-+", "-"); // collapse hyphens
    }
}
