package dev.runeweave.core;

public record Vec(double x, double y, double z) {
    public Vec add(Vec o) { return new Vec(x + o.x, y + o.y, z + o.z); }
    public Vec sub(Vec o) { return new Vec(x - o.x, y - o.y, z - o.z); }
    public Vec scale(double k) { return new Vec(x * k, y * k, z * k); }
    public double dot(Vec o) { return x * o.x + y * o.y + z * o.z; }
    public Vec cross(Vec o) { return new Vec(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x); }
    public double length() { return Math.sqrt(dot(this)); }
    public Vec normalize() {
        double len = length();
        return len < 1.0e-9 ? new Vec(0, 0, 0) : scale(1 / len);
    }
}
