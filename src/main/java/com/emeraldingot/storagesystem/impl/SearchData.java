package com.emeraldingot.storagesystem.impl;

import com.google.gson.JsonObject;

// details = também procura em encantamentos, lore e poção
public record SearchData(String query, boolean material, boolean itemName, boolean details) {
    public SearchData(String query, boolean material, boolean itemName) {
        this(query, material, itemName, false);
    }

    public static SearchData fromJson(JsonObject jsonObject) {
        return new SearchData(
                jsonObject.get("query").getAsString(),
                jsonObject.get("material").getAsInt() == 1,
                jsonObject.get("item_name").getAsInt() == 1,
                jsonObject.has("details") && jsonObject.get("details").getAsInt() == 1
        );
    }
}
