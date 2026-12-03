package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.batdongsan.Huong;
import com.codegym.bds_backend.batdongsan.TinhTrangBds;
import com.codegym.bds_backend.common.enums.LoaiBds;
import com.codegym.bds_backend.common.enums.ViTri;
import com.codegym.bds_backend.giaodich.dto.BatDongSanGiaoDichResponse;
import com.codegym.bds_backend.giaodich.dto.BatDongSanTomTatResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichDetailResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.KhachHangTomTatResponse;
import com.codegym.bds_backend.giaodich.dto.NhanVienTomTatResponse;
import java.util.function.Function;
import org.springframework.stereotype.Component;

@Component
public class GiaoDichMapper {

    public GiaoDichListItemResponse toListItemResponse(GiaoDichListRow row, boolean coTheXoa) {
        return new GiaoDichListItemResponse(
                row.getId(),
                row.getMaGd(),
                row.getMoTa(),
                nhanVien(row),
                khachHang(row.getBenMuaId(), row.getMaKhMua(), row.getTenBenMua()),
                khachHang(row.getBenBanId(), row.getMaKhBan(), row.getTenBenBan()),
                row.getBatDongSanId() == null ? null
                        : new BatDongSanTomTatResponse(row.getBatDongSanId(), row.getMaBds()),
                row.getSoTien(),
                row.getNgayGd(),
                row.getTyLeHoaHong(),
                toEnum(row.getTinhTrang(), TinhTrangGiaoDich::valueOf),
                coTheXoa);
    }

    public GiaoDichDetailResponse toDetailResponse(GiaoDichDetailRow row, boolean coTheSua, boolean coTheXoa) {
        return new GiaoDichDetailResponse(
                row.getId(),
                row.getMaGd(),
                row.getMoTa(),
                nhanVien(row),
                khachHang(row.getBenMuaId(), row.getMaKhMua(), row.getTenBenMua()),
                khachHang(row.getBenBanId(), row.getMaKhBan(), row.getTenBenBan()),
                row.getSoTien(),
                row.getNgayGd(),
                row.getTyLeHoaHong(),
                toEnum(row.getTinhTrang(), TinhTrangGiaoDich::valueOf),
                row.getBatDongSanId() == null ? null
                        : new BatDongSanGiaoDichResponse(
                                row.getBatDongSanId(),
                                row.getMaBds(),
                                toEnum(row.getLoaiBds(), LoaiBds::valueOf),
                                row.getDiaChi(),
                                toEnum(row.getViTri(), ViTri::valueOf),
                                toEnum(row.getHuong(), Huong::valueOf),
                                row.getDienTich(),
                                row.getGhiChu(),
                                toEnum(row.getTinhTrangBds(), TinhTrangBds::valueOf)),
                coTheSua,
                coTheXoa);
    }

    private static NhanVienTomTatResponse nhanVien(GiaoDichListRow row) {
        return row.getNhanVienId() == null ? null
                : new NhanVienTomTatResponse(row.getNhanVienId(), row.getMaNv(), row.getTenNhanVien());
    }

    private static KhachHangTomTatResponse khachHang(Long id, String maKh, String hoTen) {
        return id == null ? null : new KhachHangTomTatResponse(id, maKh, hoTen);
    }

    private static <E> E toEnum(String value, Function<String, E> valueOf) {
        return value == null ? null : valueOf.apply(value);
    }
}
