package com.tpsd.labs.ch11.decorator;

/** The component interface for the DECORATOR pattern. */
public interface Notifier {

    void send(String recipient, String message);
}
