package com.codegym.bds_backend.giaodich;

import java.util.Objects;

/**
 * Edit and delete rules agreed by the team (A1, A2, E2):
 * Admin may edit every transaction; a staff member may edit only their own while it is still in progress.
 * Nobody may delete a successful transaction; otherwise whoever may edit it may also delete it.
 */
final class GiaoDichQuyen {

    private GiaoDichQuyen() {
    }

    static boolean coTheSua(boolean laAdmin, Long nhanVienHienTaiId, Long nhanVienGiaoDichId,
            TinhTrangGiaoDich tinhTrang) {
        if (laAdmin) {
            return true;
        }
        return nhanVienHienTaiId != null
                && Objects.equals(nhanVienHienTaiId, nhanVienGiaoDichId)
                && tinhTrang == TinhTrangGiaoDich.DANG_XU_LY;
    }

    static boolean coTheXoa(boolean laAdmin, Long nhanVienHienTaiId, Long nhanVienGiaoDichId,
            TinhTrangGiaoDich tinhTrang) {
        return tinhTrang != TinhTrangGiaoDich.THANH_CONG
                && coTheSua(laAdmin, nhanVienHienTaiId, nhanVienGiaoDichId, tinhTrang);
    }
}
