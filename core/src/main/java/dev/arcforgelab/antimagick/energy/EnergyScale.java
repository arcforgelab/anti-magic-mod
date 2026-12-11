package dev.arcforgelab.antimagick.energy;

/** A native unit's value in micro-FE; receipts round down, expenses round up. */
public record EnergyScale(double microFePerUnit) {
    public static final EnergyScale FE = new EnergyScale(ConversionBuffer.PRECISION);
    public EnergyScale {
        if (!Double.isFinite(microFePerUnit) || microFePerUnit <= 0) throw new IllegalArgumentException("Invalid energy ratio");
    }
    public long credit(double nativeAmount) {
        return finiteFloor(nativeAmount * microFePerUnit);
    }
    public long debit(double nativeAmount) {
        double result = nativeAmount * microFePerUnit;
        if (!Double.isFinite(result) || result <= 0) return 0;
        return (long) Math.min(Long.MAX_VALUE, Math.ceil(result));
    }
    public double units(long microFe) { return Math.max(0, microFe) / microFePerUnit; }
    public long wholeUnits(long microFe) { return finiteFloor(units(microFe)); }
    private static long finiteFloor(double value) {
        return Double.isFinite(value) && value > 0 ? (long) Math.min(Long.MAX_VALUE, Math.floor(value)) : 0;
    }
}
