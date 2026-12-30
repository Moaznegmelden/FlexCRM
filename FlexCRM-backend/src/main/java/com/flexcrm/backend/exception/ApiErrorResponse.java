package com.flexcrm.backend.exception;

import java.util.List;

public class ApiErrorResponse {


    private int status;
    private String error;
    private String message;
    private List<String> details;

    public ApiErrorResponse() {
    }

    public ApiErrorResponse(
            int status,
            String error,
            String message,
            List<String> details
    ) {
        this.status = status;
        this.error = error;
        this.message = message;
        this.details = details;
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public List<String> getDetails() {
        return details;
    }


}
