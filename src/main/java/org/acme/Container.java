package org.acme;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A bean with a no-arg constructor + setters AND a {@code @JsonCreator} constructor whose
 * parameter is a polymorphic ({@code @JsonTypeInfo}) type.
 *
 * <p>The reflection-free deserializer generator routes this class through its constructor path and
 * fails to generate a build-time deserializer for the polymorphic parameter, producing a null
 * bytecode handle that crashes {@code newInstance(...)} during augmentation. A bean whose only
 * constructor is the {@code @JsonCreator}, or one whose creator parameter is a plain type, does not
 * trigger it — both a no-arg constructor and a polymorphic creator parameter must be present.
 */
public class Container {

    private Animal animal;

    public Container() {
    }

    @JsonCreator
    public Container(@JsonProperty(value = "animal", required = true) Animal animal) {
        this.animal = animal;
    }

    public Animal getAnimal() {
        return animal;
    }

    public void setAnimal(Animal animal) {
        this.animal = animal;
    }
}
