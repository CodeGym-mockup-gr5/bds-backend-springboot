package com.codegym.bds_backend.nhanvien.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = DuTuoiLaoDongValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface DuTuoiLaoDong {
    int minAge() default 18;

    String message() default "Nhân viên chưa đủ tuổi lao động (tối thiểu 18 tuổi)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
