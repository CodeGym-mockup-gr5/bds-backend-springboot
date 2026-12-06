package com.codegym.bds_backend.nhanvien;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codegym.bds_backend.common.enums.GioiTinh;
import com.codegym.bds_backend.nhanvien.dto.CreateNhanVienRequest;
import com.codegym.bds_backend.nhanvien.dto.UpdateNhanVienProfileRequest;
import com.codegym.bds_backend.nhanvien.dto.UpdateNhanVienRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class NhanVienAgeValidationTest {

    private static final ZoneId MUI_GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDownValidator() {
        validatorFactory.close();
    }

    @Test
    void createRequest_dung18TuoiHomNay_hopLe() {
        LocalDate ngaySinh = LocalDate.now(MUI_GIO_VN).minusYears(18);
        CreateNhanVienRequest req = new CreateNhanVienRequest(
                "Nguyễn Văn A",
                ngaySinh,
                GioiTinh.NAM,
                "123 Đường Láng, Hà Nội",
                "0912345678",
                "a.nv@example.com",
                ChucVu.NHAN_VIEN,
                false,
                "a.nv");

        Set<ConstraintViolation<CreateNhanVienRequest>> violations = validator.validate(req);
        assertTrue(violations.isEmpty());
    }

    @Test
    void createRequest_thieuMotNgayDu18Tuoi_baoLoiNgaySinh() {
        LocalDate ngaySinh = LocalDate.now(MUI_GIO_VN).minusYears(18).plusDays(1);
        CreateNhanVienRequest req = new CreateNhanVienRequest(
                "Nguyễn Văn A",
                ngaySinh,
                GioiTinh.NAM,
                "123 Đường Láng, Hà Nội",
                "0912345678",
                "a.nv@example.com",
                ChucVu.NHAN_VIEN,
                false,
                "a.nv");

        Set<ConstraintViolation<CreateNhanVienRequest>> violations = validator.validate(req);
        assertEquals(1, violations.size());
        ConstraintViolation<CreateNhanVienRequest> v = violations.iterator().next();
        assertEquals("ngaySinh", v.getPropertyPath().toString());
        assertEquals("Nhân viên chưa đủ tuổi lao động (tối thiểu 18 tuổi)", v.getMessage());
    }

    @Test
    void updateRequest_ngaySinhTuongLai_baoLoiTuongLai() {
        LocalDate ngaySinh = LocalDate.now(MUI_GIO_VN).plusDays(1);
        UpdateNhanVienRequest req = new UpdateNhanVienRequest(
                "Nguyễn Văn A",
                ngaySinh,
                GioiTinh.NAM,
                "123 Đường Láng, Hà Nội",
                "0912345678",
                "a.nv@example.com",
                ChucVu.NHAN_VIEN,
                false);

        Set<ConstraintViolation<UpdateNhanVienRequest>> violations = validator.validate(req);
        assertEquals(1, violations.size());
        ConstraintViolation<UpdateNhanVienRequest> v = violations.iterator().next();
        assertEquals("ngaySinh", v.getPropertyPath().toString());
        assertEquals("Ngày sinh không được ở tương lai", v.getMessage());
    }

    @Test
    void updateProfileRequest_chuaDu18TuoiVaDung18Tuoi_kiemTraDung() {
        LocalDate homNay = LocalDate.now(MUI_GIO_VN);

        UpdateNhanVienProfileRequest duTuoi = new UpdateNhanVienProfileRequest(
                "Nguyễn Văn A",
                homNay.minusYears(18),
                GioiTinh.NAM,
                "123 Đường Láng, Hà Nội");
        assertTrue(validator.validate(duTuoi).isEmpty());

        UpdateNhanVienProfileRequest chuaDuTuoi = new UpdateNhanVienProfileRequest(
                "Nguyễn Văn A",
                homNay.minusYears(18).plusDays(1),
                GioiTinh.NAM,
                "123 Đường Láng, Hà Nội");
        Set<ConstraintViolation<UpdateNhanVienProfileRequest>> violations = validator.validate(chuaDuTuoi);
        assertEquals(1, violations.size());
        ConstraintViolation<UpdateNhanVienProfileRequest> v = violations.iterator().next();
        assertEquals("ngaySinh", v.getPropertyPath().toString());
        assertEquals("Nhân viên chưa đủ tuổi lao động (tối thiểu 18 tuổi)", v.getMessage());
    }
}
