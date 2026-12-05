package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.kernel.Actor;

public interface StartClock {
    void start(StartClockCommand command, Actor actor);
}
