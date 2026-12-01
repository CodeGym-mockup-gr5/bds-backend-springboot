package com.codegym.bds_backend.giaodich;

import com.codegym.bds_backend.common.response.PageResponse;
import com.codegym.bds_backend.common.util.LikeEscaper;
import com.codegym.bds_backend.giaodich.dto.GiaoDichListItemResponse;
import com.codegym.bds_backend.giaodich.dto.GiaoDichSearchRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GiaoDichService {

    static final int DEFAULT_PAGE_SIZE = 10;
    static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "ngayGd")
            .and(Sort.by(Sort.Direction.DESC, "id"));

    private final GiaoDichRepository giaoDichRepository;
    private final GiaoDichMapper giaoDichMapper;

    public PageResponse<GiaoDichListItemResponse> searchGiaoDich(GiaoDichSearchRequest request) {
        int page = request.page() == null ? 0 : request.page();
        int size = request.size() == null ? DEFAULT_PAGE_SIZE : request.size();
        String pattern = StringUtils.hasText(request.tuKhoa())
                ? LikeEscaper.containsPattern(request.tuKhoa())
                : null;
        return PageResponse.of(giaoDichRepository
                .searchList(pattern, PageRequest.of(page, size, DEFAULT_SORT))
                .map(giaoDichMapper::toListItemResponse));
    }
}
