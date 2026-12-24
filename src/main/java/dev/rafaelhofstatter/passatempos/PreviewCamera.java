package dev.rafaelhofstatter.passatempos;

final class PreviewCamera {
    private float yaw = 26;
    float pitch = 21, zoom = 1;
    boolean running = true;
    private long started = System.nanoTime();

    float angle() {
        return running ? yaw + ((System.nanoTime()-started) / 100_000_000f) % 360 : yaw;
    }

    void toggle() {
        yaw = angle();
        started = System.nanoTime();
        running = !running;
    }

    void drag(double dx, double dy) {
        if (running) toggle();
        yaw += (float)dx * .6f;
        pitch = Math.clamp(pitch + (float)dy * .5f, -80, 85);
    }

    void scroll(double amount) {
        if (running) toggle();
        zoom = Math.clamp(zoom * (float)Math.pow(1.14, amount), .5f, 3f);
    }

    void reset() {
        yaw = 26;
        pitch = 21;
        zoom = 1;
        started = System.nanoTime();
    }
}
