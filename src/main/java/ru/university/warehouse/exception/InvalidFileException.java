package ru.university.warehouse.exception;

import org.springframework.http.HttpStatus;

public class InvalidFileException extends ApiException{

    public InvalidFileException(String message){
        super(HttpStatus.BAD_REQUEST, message);
    }
}
