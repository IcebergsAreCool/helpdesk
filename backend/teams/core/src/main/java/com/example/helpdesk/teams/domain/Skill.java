package com.example.helpdesk.teams.domain;

import com.example.helpdesk.kernel.InvalidValue;
import java.util.Locale;
import java.util.Objects;

/** What a team knows about, such as "network". A ticket's category asks for the skill of the same name. */
public record Skill(String name) {

    public Skill {
        Objects.requireNonNull(name, "name");
        name = name.strip().toLowerCase(Locale.ROOT);
        if (!name.matches("[a-z][a-z0-9-]{1,39}")) {
            throw new InvalidValue("skill.format", "A skill is a short name of lower-case letters, digits, and dashes.");
        }
    }

    public static Skill forCategory(String category) {
        return new Skill(category);
    }
}
