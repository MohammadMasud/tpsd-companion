package com.tpsd.labs.ch11.decorator;

import java.util.regex.Pattern;

/** DECORATOR: masks e-mail addresses in the message before passing it on (keep PII out of chat tools). */
public final class RedactingNotifier implements Notifier {

    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");

    private final Notifier inner;

    public RedactingNotifier(Notifier inner) {
        this.inner = inner;
    }

    @Override
    public void send(String recipient, String message) {
        inner.send(recipient, EMAIL.matcher(message).replaceAll("[redacted]"));
    }
}
