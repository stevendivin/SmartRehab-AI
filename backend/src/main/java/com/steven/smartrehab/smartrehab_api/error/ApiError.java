package com.steven.smartrehab.smartrehab_api.error;

public record ApiError(int status, String code, String message) {
}