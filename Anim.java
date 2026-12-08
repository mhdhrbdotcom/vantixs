package dev.vantix.util;

public final class Anim {
    private Anim() { }

    /** Wygladzone dojscie do wartosci docelowej, niezalezne od liczby klatek. */
    public static float approach(float cur, float target, float speed, float dt) {
        float k = 1.0f - (float) Math.exp(-speed * dt);
        float v = cur + (target - cur) * k;
        return Math.abs(target - v) < 0.002f ? target : v;
    }

    public static float easeOut(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return 1.0f - (1.0f - t) * (1.0f - t) * (1.0f - t);
    }

    /** Zegar klatek: zwraca dt w sekundach od poprzedniego wywolania. */
    public static final class Clock {
        private long last = System.nanoTime();

        public float tick() {
            long now = System.nanoTime();
            float dt = (now - last) / 1_000_000_000.0f;
            last = now;
            return Math.max(0.0f, Math.min(0.1f, dt));
        }
    }
}
