package com.skillbridge.model;

import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.util.PasswordHasher;
import com.skillbridge.util.Validator;

/**
 * Abstract parent of every account type. It holds what all users share
 * (name, email, hashed password) and leaves role-specific behaviour to subclasses.
 */
public abstract class User extends BaseEntity {

    private String name;
    private String email;
    private String passwordHash;
    private String passwordSalt;

    /** No-argument constructor used by Jackson when loading users from the data file. */
    protected User() {
        super();
    }

    protected User(String name, String email, String rawPassword) throws ValidationException {
        this(); // constructor chaining inside the same class
        setName(name);
        setEmail(email);
        setPassword(rawPassword);
    }

    /** Each subclass says what kind of user it is (overridden in Student). */
    public abstract String getRole();

    /** A one-line description; subclasses override it to add their own details. */
    public String getSummary() {
        return name + " (" + getRole() + ")";
    }

    public boolean checkPassword(String rawPassword) {
        return PasswordHasher.verify(rawPassword, passwordSalt, passwordHash);
    }

    public final void setPassword(String rawPassword) throws ValidationException {
        Validator.requireStrongPassword(rawPassword);
        this.passwordSalt = PasswordHasher.generateSalt();
        this.passwordHash = PasswordHasher.hash(rawPassword, passwordSalt);
    }

    public String getName() {
        return name;
    }

    public final void setName(String name) throws ValidationException {
        this.name = Validator.requireText(name, "Name", 2, 60);
    }

    public String getEmail() {
        return email;
    }

    public final void setEmail(String email) throws ValidationException {
        this.email = Validator.requireEmail(email);
    }

    /** Two-letter initials for avatars, e.g. "Aarav Sharma" -> "AS". */
    public String getInitials() {
        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }

    @Override
    public String toString() {
        return getSummary();
    }
}
