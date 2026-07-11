package dev.arcforgelab.antimagick.api;

@FunctionalInterface
public interface SuppressionRule {
    boolean suppresses(SuppressionContext context);
}
