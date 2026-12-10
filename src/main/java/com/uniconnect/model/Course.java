package com.uniconnect.model;

import com.uniconnect.interfaces.Identifiable;
import com.uniconnect.util.Constants;
import com.uniconnect.util.Validator;
import java.util.Locale;
import java.util.Objects;

/**
 * A course offered by a department.
 */
// OOP[Classes and objects]: a plain class modelling one real-world thing, created with new
public class Course implements Identifiable {

    private long id;
    private String code;
    private String title;
    private int creditHours;

    /**
     * Creates a course.
     *
     * @param id          id, 0 when not saved yet
     * @param code        course code such as CSE201
     * @param title       course title
     * @param creditHours credit hours (1 to 6)
     */
    public Course(long id, String code, String title, int creditHours) {
        this.id = id;
        setCode(code);
        setTitle(title);
        setCreditHours(creditHours);
    }

    @Override
    public long getId() {
        return id;
    }

    /**
     * Sets the id after saving.
     *
     * @param id the new id
     */
    public void setId(long id) {
        this.id = id;
    }

    /**
     * Returns the course code.
     *
     * @return the code
     */
    public String getCode() {
        return code;
    }

    /**
     * Sets the code (upper-cased).
     *
     * @param code the new code
     */
    public final void setCode(String code) {
        this.code = Validator.requireText("code", code, 20).toUpperCase(Locale.ROOT);
    }

    /**
     * Returns the title.
     *
     * @return the title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Sets the title.
     *
     * @param title the new title
     */
    public final void setTitle(String title) {
        this.title = Validator.requireText("title", title, Constants.MAX_NAME_LENGTH);
    }

    /**
     * Returns the credit hours.
     *
     * @return credit hours
     */
    public int getCreditHours() {
        return creditHours;
    }

    /**
     * Sets the credit hours.
     *
     * @param creditHours value from 1 to 6
     */
    public final void setCreditHours(int creditHours) {
        this.creditHours = Validator.range("creditHours", creditHours, 1, 6);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Course other && code.equals(other.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code);
    }

    @Override
    public String toString() {
        return code + " " + title + " (" + creditHours + " cr)";
    }
}
