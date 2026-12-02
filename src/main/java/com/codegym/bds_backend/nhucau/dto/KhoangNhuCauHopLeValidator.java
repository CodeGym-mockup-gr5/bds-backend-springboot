package com.codegym.bds_backend.nhucau.dto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class KhoangNhuCauHopLeValidator implements ConstraintValidator<KhoangNhuCauHopLe, NhuCauRequest> {
    private static final String MSG_DIEN_TICH = "Diện tích tối đa phải lớn hơn hoặc bằng diện tích tối thiểu";
    private static final String MSG_GIA = "Giá tối đa phải lớn hơn hoặc bằng giá tối thiểu";

    @Override
    public boolean isValid(NhuCauRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true;
        }
        boolean hopLe = true;
        context.disableDefaultConstraintViolation();
        if (request.dienTichMin() != null && request.dienTichMax() != null
                && request.dienTichMax().compareTo(request.dienTichMin()) < 0) {
            themLoi(context, "dienTichMax", MSG_DIEN_TICH);
            hopLe = false;
        }
        if (request.giaMin() != null && request.giaMax() != null && request.giaMax() < request.giaMin()) {
            themLoi(context, "giaMax", MSG_GIA);
            hopLe = false;
        }
        return hopLe;
    }

    private static void themLoi(ConstraintValidatorContext context, String field, String message) {
        context.buildConstraintViolationWithTemplate(message).addPropertyNode(field).addConstraintViolation();
    }
}
