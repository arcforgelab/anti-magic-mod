package dev.arcforgelab.antimagick.api;

import java.util.List;

/** Declarative inventory of the vanilla objects and properties represented by a category. */
public record CategoryContents(List<String> items, List<String> entities, List<String> properties, List<SuppressionAction> actions) {
    public CategoryContents {
        items = List.copyOf(items);
        entities = List.copyOf(entities);
        properties = List.copyOf(properties);
        actions = List.copyOf(actions);
    }

    public static CategoryContents empty() { return new CategoryContents(List.of(), List.of(), List.of(), List.of()); }
}
