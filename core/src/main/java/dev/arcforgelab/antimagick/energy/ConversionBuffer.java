package dev.arcforgelab.antimagick.energy;

/** Shared fixed-point ledger for every energy API. Simulations never spend tick budgets. */
public final class ConversionBuffer {
    public static final long PRECISION = 1_000_000;
    public static final long CAPACITY = 2_000_000 * PRECISION;
    public static final long RATE = 100_000 * PRECISION;
    private long amount;
    private long tick = Long.MIN_VALUE;
    private long received;
    private long extracted;

    private void at(long gameTime) {
        if (tick != gameTime) { tick = gameTime; received = 0; extracted = 0; }
    }
    public long amount() { return amount; }
    public void restore(long value) { amount = Math.clamp(value, 0, CAPACITY); }
    public long receive(long value, boolean simulate, long gameTime) {
        at(gameTime);
        long accepted = Math.max(0, Math.min(value, Math.min(CAPACITY - amount, RATE - received)));
        if (!simulate) { amount += accepted; received += accepted; }
        return accepted;
    }
    public long extract(long value, boolean simulate, long gameTime) {
        at(gameTime);
        long result = Math.max(0, Math.min(value, Math.min(amount, RATE - extracted)));
        if (!simulate) { amount -= result; extracted += result; }
        return result;
    }
    /** Return an unaccepted part of a transfer reserved before calling another mod. */
    public void refund(long value) {
        long result = Math.max(0, Math.min(value, extracted));
        amount = Math.min(CAPACITY, amount + result);
        extracted -= result;
    }
}
