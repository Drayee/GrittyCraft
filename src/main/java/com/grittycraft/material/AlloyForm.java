package com.grittycraft.material;

/**
 * The item forms every alloy is registered in: ingot, plate and powder.
 * Blocks (alloy blocks) are registered separately in AlloyCatalog.
 */
public enum AlloyForm {
    INGOT("ingot"),
    PLATE("plate"),
    NUGGET("nugget"),
    POWDER("powder");

    private final String key;

    AlloyForm(String key) {
        this.key = key;
    }

    public String key() {
        return this.key;
    }

    public String itemNameKey() {
        return "item.grittycraft.alloy_" + this.key;
    }
}
