package ru.itmo;

public abstract class NoAccessConstructor {
    private NoAccessConstructor() {
    }

    public abstract void doSomething();
}