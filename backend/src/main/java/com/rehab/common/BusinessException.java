package com.rehab.common;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private final int code;

    public BusinessException(String message) {
        this(ResultCode.ERROR.getCode(), message);
    }

    public BusinessException(ResultCode code) {
        this(code.getCode(), code.getMessage());
    }

    public BusinessException(ResultCode code, String message) {
        this(code.getCode(), message);
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}
