package com.uniconnect.interfaces;

/**
 * Anything that has a numeric database identity.
 */
// OOP[Interfaces]: small interface implemented by many unrelated classes
public interface Identifiable {

    /**
     * Returns the id. Zero means the object has not been saved yet.
     *
     * @return the id
     */
    long getId();
}
