package com.codegym.bds_backend.nhanvien.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DuTuoiLaoDongValidatorTest {

    private static final ZoneId MUI_GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private static DuTuoiLaoDongValidator validatorAt(LocalDate homNay) {
        Clock clock = Clock.fixed(homNay.atStartOfDay(MUI_GIO_VN).toInstant(), MUI_GIO_VN);
        return new DuTuoiLaoDongValidator(clock);
    }

    private static ConstraintValidatorContext mockContext() {
        ConstraintValidatorContext context = mock(ConstraintValidatorContext.class);
        ConstraintViolationBuilder builder = mock(ConstraintViolationBuilder.class);
        lenient().when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(builder);
        return context;
    }

    @Test
    void isValid_null_traVeTrue() {
        DuTuoiLaoDongValidator validator = validatorAt(LocalDate.of(2026, 11, 19));
        assertTrue(validator.isValid(null, mockContext()));
    }

    @Test
    void isValid_dungSinhNhat18TuoiHomNay_traVeTrue() {
        DuTuoiLaoDongValidator validator = validatorAt(LocalDate.of(2026, 11, 19));
        assertTrue(validator.isValid(LocalDate.of(2008, 11, 19), mockContext()));
    }

    @Test
    void isValid_hon18Tuoi_traVeTrue() {
        DuTuoiLaoDongValidator validator = validatorAt(LocalDate.of(2026, 11, 19));
        assertTrue(validator.isValid(LocalDate.of(2008, 11, 18), mockContext()));
        assertTrue(validator.isValid(LocalDate.of(1990, 1, 1), mockContext()));
    }

    @Test
    void isValid_thieuMotNgayDu18Tuoi_traVeFalseVoiThongBaoChuaDuTuoi() {
        DuTuoiLaoDongValidator validator = validatorAt(LocalDate.of(2026, 11, 19));
        ConstraintValidatorContext context = mockContext();

        assertFalse(validator.isValid(LocalDate.of(2008, 11, 20), context));

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(captor.capture());
        assertEquals("Nhân viên chưa đủ tuổi lao động (tối thiểu 18 tuổi)", captor.getValue());
    }

    @Test
    void isValid_ngaySinhLaHomNay_traVeFalseVoiThongBaoChuaDuTuoi() {
        DuTuoiLaoDongValidator validator = validatorAt(LocalDate.of(2026, 11, 19));
        ConstraintValidatorContext context = mockContext();

        assertFalse(validator.isValid(LocalDate.of(2026, 11, 19), context));

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(captor.capture());
        assertEquals("Nhân viên chưa đủ tuổi lao động (tối thiểu 18 tuổi)", captor.getValue());
    }

    @Test
    void isValid_ngaySinhTuongLai_traVeFalseVoiThongBaoTuongLai() {
        DuTuoiLaoDongValidator validator = validatorAt(LocalDate.of(2026, 11, 19));
        ConstraintValidatorContext context = mockContext();

        assertFalse(validator.isValid(LocalDate.of(2026, 11, 20), context));

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate(captor.capture());
        assertEquals("Ngày sinh không được ở tương lai", captor.getValue());
    }

    @Test
    void isValid_namNhuan29Thang2_kiemTraDungMocChuaDuVaDu18Tuoi() {
        LocalDate sinhNamNhuan = LocalDate.of(2008, 2, 29);

        assertFalse(validatorAt(LocalDate.of(2026, 2, 28)).isValid(sinhNamNhuan, mockContext()));
        assertTrue(validatorAt(LocalDate.of(2026, 3, 1)).isValid(sinhNamNhuan, mockContext()));
    }
}
