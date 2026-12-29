package apptive.attendence.exception;

import apptive.attendence.entity.Schedule;
import apptive.attendence.exception.dto.ErrorResult;
import apptive.attendence.exception.dto.ErrorType;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ExceptionsHandler {
    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResult handleException(UserNotFoundException ex){
        return new ErrorResult(
                ErrorType.USER_NOT_FOUND,
                404,
                "존재하지 않는 사용자입니다"
        );
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResult handleException(ScheduleNotFoundException ex) {
        return new ErrorResult(
                ErrorType.SCHEDULE_NOT_FOUND,
                404,
                "일정을 찾을 수 없습니다"
        );
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResult handleException(PenaltyNotFoundException ex){
        return new ErrorResult(
                ErrorType.PENALTY_NOT_FOUND,
                404,
                "벌점 부여 목록을 찾을 수 없습니다"
        );
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResult handleException(PenaltyRuleNotFoundException ex) {
        return new ErrorResult(
                ErrorType.PENALTY_RULE_NOT_FOUND,
                404,
                "벌점 부여 규정을 찾을 수 없습니다"
        );
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ErrorResult handleException(AttendenceNotFoundException ex) {
        return new ErrorResult(
                ErrorType.ATTENDENCE_NOT_FOUND,
                404,
                "출석 데이터가 존재하지 않습니다"
        );
    }

    @ExceptionHandler
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResult handleException(DuplicateEmailException ex) {
        return new ErrorResult(
                ErrorType.DUPLICATE_EMAIL,
                409,
                "이미 가입된 이메일입니다"
        );
    }
}
