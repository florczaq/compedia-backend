package org.compedia.scienceArticles.services;

/** The external DOI services couldn't be reached or answered with an error; the DOI may still exist. */
public class DoiLookupUnavailableException extends RuntimeException {
    public DoiLookupUnavailableException(String message) {
        super(message);
    }
}
