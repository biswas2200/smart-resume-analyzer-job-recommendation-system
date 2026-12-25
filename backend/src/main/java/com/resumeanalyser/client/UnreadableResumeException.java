package com.resumeanalyser.client;

/**
 * Thrown when the ML service could not get a resume out of the uploaded file (its {@code 422}):
 * the file is damaged or password-protected, or has almost no text, as a scan does. The message
 * is written for the user and says what to do about it.
 */
public class UnreadableResumeException extends MlServiceException {

    public UnreadableResumeException(String message, Throwable cause) {
        super(message, false, cause);
    }
}
