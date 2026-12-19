package com.example.smart_learning;

import com.example.smart_learning.common.error.GlobalExceptionHandler;
import com.example.smart_learning.course.dto.CourseRequest;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class RequestValidationTest {

    private final GlobalExceptionHandler errors = new GlobalExceptionHandler();

    @Test
    void handlesClientErrorsWithoutExposingSql() {
        var conflict = errors.handleConflict(new DataIntegrityViolationException("internal sql details"));
        assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
        assertFalse(conflict.getBody().message().contains("internal sql details"));
        assertEquals(413, errors.handleLargeFile(new MaxUploadSizeExceededException(1)).getStatusCode().value());
        var missing = new MissingServletRequestParameterException("page", "int");
        assertEquals(HttpStatus.BAD_REQUEST, errors.handleUnexpected(missing, new MockHttpServletRequest()).getStatusCode());
    }

    @Test
    void rejectsInvalidCourseFieldsBeforeSaving() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var bad = new CourseRequest("test", null, "Java", "基础", null, null,
                    new BigDecimal("1.001"), null, "INVALID", List.of(-1L));
            assertEquals(3, factory.getValidator().validate(bad).size());
        }
    }
}
