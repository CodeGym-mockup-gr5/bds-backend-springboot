package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichSearchRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GiaoDichService {

    static final int DEFAULT_PAGE_SIZE = 20;
    static final Sort SAP_XEP_MAC_DINH = Sort.by(Sort.Direction.DESC, "ngayGd")
            .and(Sort.by(Sort.Direction.DESC, "id"));

    private final GiaoDichRepository giaoDichRepository;
    private final GiaoDichMapper giaoDichMapper;

    public PageResponse<GiaoDichListItemResponse> searchGiaoDich(GiaoDichSearchRequest request) {
        int page = request.page() == null ? 0 : request.page();
        int size = request.size() == null ? DEFAULT_PAGE_SIZE : request.size();
        return PageResponse.of(giaoDichRepository
                .findAll(GiaoDichSpecifications.timTheoTuKhoa(request.tuKhoa()),
                        PageRequest.of(page, size, SAP_XEP_MAC_DINH))
                .map(giaoDichMapper::toListItemResponse));
    }
}
