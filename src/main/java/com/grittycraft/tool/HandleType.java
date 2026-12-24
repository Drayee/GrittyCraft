package com.grittycraft.tool;

/**
 * The kind of handle part. Each kind has its own item; the material is stored on the stack via
 * {@link ModularToolData#HANDLE_MATERIAL}.
 */
public enum HandleType {
    /** The plain branch handle (item {@code grittycraft:branch}). */
    BRANCH("branch"),
    /** The soft handle (item {@code grittycraft:soft_branch}). */
    SOFT("soft");

    private final String id;

    HandleType(String id) {
        this.id = id;
    }

    public String id() {
        return this.id;
    }
}
