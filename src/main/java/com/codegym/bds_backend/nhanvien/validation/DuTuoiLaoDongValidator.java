package com.codegym.bds_backend.nhanvien.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

public class DuTuoiLaoDongValidator implements ConstraintValidator<DuTuoiLaoDong, LocalDate> {

    static final ZoneId MUI_GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");
    static final String MSG_TUONG_LAI = "Ngày sinh không được ở tương lai";
    static final String MSG_CHUA_DU_TUOI = "Nhân viên chưa đủ tuổi lao động (tối thiểu 18 tuổi)";

    private final Clock clock;
    private int minAge = 18;

    public DuTuoiLaoDongValidator() {
        this(Clock.system(MUI_GIO_VN));
    }

    DuTuoiLaoDongValidator(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void initialize(DuTuoiLaoDong annotation) {
        this.minAge = annotation.minAge();
    }

    @Override
    public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }

        LocalDate homNay = LocalDate.now(clock);
        if (value.isAfter(homNay)) {
            return fail(context, MSG_TUONG_LAI);
        }

        LocalDate hanChot = homNay.minusYears(minAge);
        if (value.isAfter(hanChot)) {
            return fail(context, MSG_CHUA_DU_TUOI);
        }

        return true;
    }

    private static boolean fail(ConstraintValidatorContext context, String message) {
        if (context != null) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
        }
        return false;
    }
}
