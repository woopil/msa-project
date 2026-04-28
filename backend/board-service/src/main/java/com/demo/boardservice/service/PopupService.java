package com.demo.boardservice.service;

import com.demo.boardservice.dto.PopupRequest;
import com.demo.boardservice.dto.PopupResponse;
import com.demo.boardservice.entity.Popup;
import com.demo.boardservice.entity.PopupAudience;
import com.demo.boardservice.repository.PopupRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class PopupService {

    private final PopupRepository popupRepository;

    public PopupService(PopupRepository popupRepository) {
        this.popupRepository = popupRepository;
    }

    public List<PopupResponse> getActivePopups(String audience) {
        return popupRepository.findDisplayablePopups(LocalDateTime.now(), PopupAudience.from(audience)).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<PopupResponse> getManagedPopups() {
        return popupRepository.findAllByOrderByUpdatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public PopupResponse createPopup(PopupRequest request, String createdByLoginId) {
        validateDisplayPeriod(request);
        Popup popup = new Popup(
                request.title().trim(),
                request.content().trim(),
                request.active(),
                PopupAudience.from(request.audience()),
                normalizeLoginId(createdByLoginId),
                request.displayFrom(),
                request.displayUntil()
        );
        return toResponse(popupRepository.save(popup));
    }

    @Transactional
    public PopupResponse updatePopup(Long id, PopupRequest request) {
        validateDisplayPeriod(request);
        Popup popup = popupRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("팝업이 없습니다."));

        popup.update(
                request.title().trim(),
                request.content().trim(),
                request.active(),
                PopupAudience.from(request.audience()),
                request.displayFrom(),
                request.displayUntil()
        );

        return toResponse(popup);
    }

    @Transactional
    public void deletePopup(Long id) {
        if (!popupRepository.existsById(id)) {
            throw new IllegalArgumentException("팝업이 없습니다.");
        }
        popupRepository.deleteById(id);
    }

    private void validateDisplayPeriod(PopupRequest request) {
        if (request.displayFrom() != null
                && request.displayUntil() != null
                && request.displayFrom().isAfter(request.displayUntil())) {
            throw new IllegalArgumentException("노출 시작 시간은 종료 시간보다 늦을 수 없습니다.");
        }
    }

    private String normalizeLoginId(String loginId) {
        return loginId == null || loginId.isBlank() ? null : loginId.trim();
    }

    private PopupResponse toResponse(Popup popup) {
        return new PopupResponse(
                popup.getId(),
                popup.getTitle(),
                popup.getContent(),
                popup.isActive(),
                popup.getAudience().name(),
                popup.getCreatedByLoginId(),
                popup.getDisplayFrom(),
                popup.getDisplayUntil(),
                popup.getCreatedAt(),
                popup.getUpdatedAt()
        );
    }
}
