package com.sam.auth.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

@RestControllerAdvice
public class GlobalException {

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ProblemDetail handleUserAlreadyExists(
            UserAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);

        problem.setTitle("User Already Exists");
        problem.setDetail(ex.getMessage());
        problem.setInstance(URI.create(request.getRequestURI()));

        // Custom fields
        problem.setProperty("errorCode", ex.getErrorCode());
        problem.setProperty("timestamp", System.currentTimeMillis());

        // Optional: documentation link
        //problem.setType(URI.create("https://api.swasthvault.com/errors/user-exists"));

        return problem;
    }
    @ExceptionHandler(UserNotAvailableException.class)
    public ProblemDetail handleUserDoesNotExists(
            UserNotAvailableException userNotAvailableException,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);

        problem.setTitle("User Does Not Exists");
        problem.setDetail(userNotAvailableException.getMessage());
        problem.setInstance(URI.create(request.getRequestURI()));

        // Custom fields
        problem.setProperty("errorCode", userNotAvailableException.getErrorCode());
        problem.setProperty("timestamp", System.currentTimeMillis());

        // Optional: documentation link
        //problem.setType(URI.create("https://api.swasthvault.com/errors/user-notExists"));

        return problem;
    }
@ExceptionHandler(InvalidRegisterDataException.class)
public ProblemDetail invalidRegisterDetails(InvalidRegisterDataException invalidRegisterDataException,
                                            HttpServletRequest request){
       ProblemDetail problemDetail=ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
       problemDetail.setTitle("Invalid Register Details");
       problemDetail.setDetail(invalidRegisterDataException.getMessage());
       problemDetail.setInstance(URI.create(request.getRequestURI()));

       problemDetail.setProperty("errorCode",invalidRegisterDataException.getErrorCode());
       problemDetail.setProperty("timestamp",System.currentTimeMillis());

       return problemDetail;
}

    @ExceptionHandler(InvalidTokenException.class)
    public ProblemDetail invalidToken(InvalidTokenException invalidTokenException,
                                                HttpServletRequest request){
        ProblemDetail problemDetail=ProblemDetail.forStatus(HttpStatus.UNAUTHORIZED);
        problemDetail.setTitle("Invalid token Details");
        problemDetail.setDetail(invalidTokenException.getMessage());
        problemDetail.setInstance(URI.create(request.getRequestURI()));

        problemDetail.setProperty("errorCode",invalidTokenException.getErrorCode());
        problemDetail.setProperty("timestamp",System.currentTimeMillis());

        return problemDetail;
    }

    @ExceptionHandler(InvalidCredentialException.class)
    public ProblemDetail invalidCredential(InvalidCredentialException invalidCredentialException,
                                      HttpServletRequest request){
        ProblemDetail problemDetail=ProblemDetail.forStatus(HttpStatus.UNAUTHORIZED);
        problemDetail.setTitle("Invalid credentials Details");
        problemDetail.setDetail(invalidCredentialException.getMessage());
        problemDetail.setInstance(URI.create(request.getRequestURI()));

        problemDetail.setProperty("errorCode",invalidCredentialException.getErrorCode());
        problemDetail.setProperty("timestamp",System.currentTimeMillis());

        return problemDetail;
    }

    @ExceptionHandler(InternalServerErrorException.class)
    public ProblemDetail internalServerError(InternalServerErrorException internalServerErrorException,
                                           HttpServletRequest request){
        ProblemDetail problemDetail=ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        problemDetail.setTitle("Internal server error Details");
        problemDetail.setDetail(internalServerErrorException.getMessage());
        problemDetail.setInstance(URI.create(request.getRequestURI()));

        problemDetail.setProperty("errorCode",internalServerErrorException.getErrorCode());
        problemDetail.setProperty("timestamp",System.currentTimeMillis());

        return problemDetail;
    }

    @ExceptionHandler(BadRequestException.class)
    public ProblemDetail badRequest(BadRequestException badRequestException,
                                             HttpServletRequest request){
        ProblemDetail problemDetail=ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problemDetail.setTitle("Bad Request Details");
        problemDetail.setDetail(badRequestException.getMessage());
        problemDetail.setInstance(URI.create(request.getRequestURI()));

        problemDetail.setProperty("errorCode",badRequestException.getErrorCode());
        problemDetail.setProperty("timestamp",System.currentTimeMillis());

        return problemDetail;
    }

    @ExceptionHandler(ForbiddenException.class)
    public ProblemDetail forbiddenException(BadRequestException forbidden,
                                     HttpServletRequest request){
        ProblemDetail problemDetail=ProblemDetail.forStatus(HttpStatus.FORBIDDEN);
        problemDetail.setTitle("Forbidden Details");
        problemDetail.setDetail(forbidden.getMessage());
        problemDetail.setInstance(URI.create(request.getRequestURI()));

        problemDetail.setProperty("errorCode",forbidden.getErrorCode());
        problemDetail.setProperty("timestamp",System.currentTimeMillis());

        return problemDetail;
    }

    @ExceptionHandler(DatabaseException.class)
    public ProblemDetail handleDatabaseException(
            DatabaseException ex,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);

        problem.setTitle("Database Error");
        problem.setDetail(ex.getMessage());
        problem.setInstance(URI.create(request.getRequestURI()));

        problem.setProperty("errorCode", ex.getErrorCode());
        problem.setProperty("timestamp", System.currentTimeMillis());

        return problem;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGenericException(
            Exception ex,
            HttpServletRequest request
    ) {
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);

        problem.setTitle("Internal Server Error");
        problem.setDetail("Something went wrong");
        problem.setInstance(URI.create(request.getRequestURI()));

        problem.setProperty("errorCode", "INTERNAL_ERROR");

        return problem;
    }
    @ExceptionHandler(AuthKeyException.class)
    public ProblemDetail getAuthKeyException(Exception ex){
        ProblemDetail problemDetail=ProblemDetail.forStatus(HttpStatus.FORBIDDEN);
        problemDetail.setTitle("Auth Key not found");
        problemDetail.setProperty("errorCode","FORBIDDEN");
        return problemDetail;
    }
}