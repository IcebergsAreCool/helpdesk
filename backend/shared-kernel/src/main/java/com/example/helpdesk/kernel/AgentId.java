package com.example.helpdesk.kernel;

/** A support agent, who works on tickets. The same value as the agent's user ID. */
public record AgentId(String value) {

    public AgentId {
        Ids.check(value, "agent ID");
    }

    @Override
    public String toString() {
        return value;
    }
}
