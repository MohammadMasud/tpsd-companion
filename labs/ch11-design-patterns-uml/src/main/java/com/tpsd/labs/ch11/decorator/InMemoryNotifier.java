package com.tpsd.labs.ch11.decorator;

import java.util.ArrayList;
import java.util.List;

/** A concrete component. A real one would send e-mail or Slack; this one records messages for tests. */
public final class InMemoryNotifier implements Notifier {

    private final List<String> sent = new ArrayList<>();

    @Override
    public void send(String recipient, String message) {
        sent.add(recipient + ": " + message);
    }

    public List<String> sent() {
        return List.copyOf(sent);
    }
}
