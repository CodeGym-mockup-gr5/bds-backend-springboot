package com.codegym.bds_backend.bieumau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codegym.bds_backend.bieumau.dto.BieuMauRequest;
import com.codegym.bds_backend.bieumau.dto.BieuMauResponse;
import com.codegym.bds_backend.common.exception.BadRequestException;
import com.codegym.bds_backend.common.exception.NotFoundException;
import com.codegym.bds_backend.common.response.PageResponse;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class BieuMauServiceTest {
    private static final String URL_CU = "https://res.cloudinary.com/demo/raw/upload/bieu-mau/hop-dong-1a2b3c4d.docx";
    private static final String URL_MOI = "https://res.cloudinary.com/demo/raw/upload/bieu-mau/bao-gia-5e6f7a8b.pdf";

    @Mock
    private BieuMauRepository bieuMauRepository;

    @Mock
    private BieuMauTepService bieuMauTepService;

    @InjectMocks
    private BieuMauService bieuMauService;

    private BieuMau bieuMau;
    private MockMultipartFile tep;

    @BeforeEach
    void setUp() {
        bieuMau = new BieuMau();
        bieuMau.setId(7L);
        bieuMau.setMaBm("HS007");
        bieuMau.setTenBieuMau("Hợp đồng môi giới");
        bieuMau.setNoiDung("Mẫu hợp đồng");
        bieuMau.setDuongDanTep(URL_CU);

        tep = new MockMultipartFile("tep", "Báo giá.pdf", "application/pdf", new byte[] {1, 2, 3});
    }

    @Test
    void findBieuMau_sapXepMoiNhatTruocVaMacDinh20Dong() {
        when(bieuMauRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(bieuMau)));

        PageResponse<BieuMauResponse> ketQua = bieuMauService.findBieuMau(0, 20);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(bieuMauRepository).findAll(captor.capture());
        assertEquals(20, captor.getValue().getPageSize());
        assertEquals(Sort.Direction.DESC, captor.getValue().getSort().getOrderFor("id").getDirection());
        assertEquals(1, ketQua.content().size());
        assertEquals("hop-dong.docx", ketQua.content().get(0).tenTep());
        assertEquals("DOCX", ketQua.content().get(0).loaiTep());
    }

    @Test
    void findBieuMau_kichThuocKhongHopLeThiDungMacDinh() {
        when(bieuMauRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        bieuMauService.findBieuMau(-3, 500);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(bieuMauRepository).findAll(captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(20, captor.getValue().getPageSize());
    }

    @Test
    void findBieuMauById_khongTonTaiThiNemNotFound() {
        when(bieuMauRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> bieuMauService.findBieuMauById(99L));
    }

    @Test
    void createBieuMau_luuVaSinhMaHS() {
        when(bieuMauTepService.uploadTep(tep)).thenReturn(URL_MOI);
        when(bieuMauRepository.saveAndFlush(any(BieuMau.class))).thenAnswer(inv -> {
            BieuMau luu = inv.getArgument(0);
            luu.setId(1L);
            return luu;
        });

        BieuMauResponse ketQua = bieuMauService.createBieuMau(new BieuMauRequest("  Báo giá  ", "   ", tep));

        assertEquals("HS001", ketQua.maBm());
        assertEquals("Báo giá", ketQua.tenBieuMau());
        assertNull(ketQua.noiDung());
        assertEquals(URL_MOI, ketQua.duongDanTep());
        assertEquals("PDF", ketQua.loaiTep());
    }

    @Test
    void createBieuMau_thieuTepThiKhongLuu() {
        when(bieuMauTepService.uploadTep(null))
                .thenThrow(new BadRequestException("Chưa nhập đủ thông tin cần thiết"));

        BadRequestException loi = assertThrows(BadRequestException.class,
                () -> bieuMauService.createBieuMau(new BieuMauRequest("Báo giá", null, null)));

        assertEquals("Chưa nhập đủ thông tin cần thiết", loi.getMessage());
        verify(bieuMauRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateBieuMau_khongGuiTepThiGiuTepCuVaMaKhongDoi() {
        when(bieuMauRepository.findById(7L)).thenReturn(Optional.of(bieuMau));

        BieuMauRequest request = new BieuMauRequest("Hợp đồng mới", "Nội dung mới", null);

        BieuMauResponse ketQua = bieuMauService.updateBieuMau(7L, request);

        assertEquals("HS007", ketQua.maBm());
        assertEquals("Hợp đồng mới", ketQua.tenBieuMau());
        assertEquals(URL_CU, ketQua.duongDanTep());
        verify(bieuMauTepService, never()).uploadTep(any());
    }

    @Test
    void updateBieuMau_guiTepMoiThiThayDuongDan() {
        when(bieuMauRepository.findById(7L)).thenReturn(Optional.of(bieuMau));
        when(bieuMauTepService.coTep(tep)).thenReturn(true);
        when(bieuMauTepService.uploadTep(tep)).thenReturn(URL_MOI);

        BieuMauResponse ketQua = bieuMauService.updateBieuMau(7L, new BieuMauRequest("Báo giá", null, tep));

        assertEquals(URL_MOI, ketQua.duongDanTep());
    }

    @Test
    void updateBieuMau_khongTonTaiThiNemNotFound() {
        when(bieuMauRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> bieuMauService.updateBieuMau(99L, new BieuMauRequest("Báo giá", null, null)));
    }

    @Test
    void deleteBieuMau_xoaMem() {
        when(bieuMauRepository.findById(7L)).thenReturn(Optional.of(bieuMau));

        bieuMauService.deleteBieuMau(7L);

        verify(bieuMauRepository).delete(bieuMau);
    }

    @Test
    void deleteBieuMau_khongTonTaiThiBaoDungThongDiep() {
        when(bieuMauRepository.findById(99L)).thenReturn(Optional.empty());

        NotFoundException loi = assertThrows(NotFoundException.class, () -> bieuMauService.deleteBieuMau(99L));

        assertEquals("Không tồn tại dữ liệu để xóa", loi.getMessage());
    }
}
