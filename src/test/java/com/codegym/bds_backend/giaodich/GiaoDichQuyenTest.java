package com.codegym.bds_backend.giaodich;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GiaoDichQuyenTest {

    private static final Long NV_A = 1L;
    private static final Long NV_B = 2L;

    @Test
    void adminShouldEditEveryStatusButNeverDeleteSuccessfulTransaction() {
        for (TinhTrangGiaoDich tinhTrang : TinhTrangGiaoDich.values()) {
            assertThat(GiaoDichQuyen.coTheSua(true, null, NV_B, tinhTrang)).isTrue();
        }
        assertThat(GiaoDichQuyen.coTheXoa(true, null, NV_B, TinhTrangGiaoDich.DANG_XU_LY)).isTrue();
        assertThat(GiaoDichQuyen.coTheXoa(true, null, NV_B, TinhTrangGiaoDich.THAT_BAI)).isTrue();
        assertThat(GiaoDichQuyen.coTheXoa(true, null, NV_B, TinhTrangGiaoDich.THANH_CONG)).isFalse();
    }

    @Test
    void staffShouldEditAndDeleteOnlyOwnTransactionInProgress() {
        assertThat(GiaoDichQuyen.coTheSua(false, NV_A, NV_A, TinhTrangGiaoDich.DANG_XU_LY)).isTrue();
        assertThat(GiaoDichQuyen.coTheXoa(false, NV_A, NV_A, TinhTrangGiaoDich.DANG_XU_LY)).isTrue();

        assertThat(GiaoDichQuyen.coTheSua(false, NV_A, NV_B, TinhTrangGiaoDich.DANG_XU_LY)).isFalse();
        assertThat(GiaoDichQuyen.coTheXoa(false, NV_A, NV_B, TinhTrangGiaoDich.DANG_XU_LY)).isFalse();

        assertThat(GiaoDichQuyen.coTheSua(false, NV_A, NV_A, TinhTrangGiaoDich.THAT_BAI)).isFalse();
        assertThat(GiaoDichQuyen.coTheXoa(false, NV_A, NV_A, TinhTrangGiaoDich.THANH_CONG)).isFalse();
    }

    @Test
    void staffWithoutStaffRecordOrDeletedOwnerShouldNotEditOrDelete() {
        assertThat(GiaoDichQuyen.coTheSua(false, null, null, TinhTrangGiaoDich.DANG_XU_LY)).isFalse();
        assertThat(GiaoDichQuyen.coTheXoa(false, NV_A, null, TinhTrangGiaoDich.DANG_XU_LY)).isFalse();
    }
}
