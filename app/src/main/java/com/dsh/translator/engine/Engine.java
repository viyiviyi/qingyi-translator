package com.dsh.translator.engine;

public abstract class Engine {
    public final String id;
    public final String name;

    protected Engine(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public abstract Result translate(String text, String target) throws Exception;

    public static class Result {
        public String text;
        public String source;
    }

    public static class EngineException extends Exception {
        public EngineException(String message) {
            super(message);
        }
    }
}
