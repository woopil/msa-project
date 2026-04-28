package com.demo.boardservice.controller;

import com.demo.boardservice.dto.PopupRequest;
import com.demo.boardservice.dto.PopupResponse;
import com.demo.boardservice.entity.RoleType;
import com.demo.boardservice.service.PopupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/popups")
public class PopupController {

    private final PopupService popupService;

    public PopupController(PopupService popupService) {
        this.popupService = popupService;
    }

    @GetMapping("/active")
    public List<PopupResponse> getActivePopups(@RequestParam(defaultValue = "ALL") String audience) {
        return popupService.getActivePopups(audience);
    }

    @GetMapping("/admin")
    public List<PopupResponse> getManagedPopups(@RequestHeader("X-User-Role") String role) {
        validatePopupManager(role);
        return popupService.getManagedPopups();
    }

    @PostMapping("/admin")
    public PopupResponse createPopup(
            @RequestHeader("X-User-Role") String role,
            @RequestHeader(value = "X-Login-Id", required = false) String loginId,
            @Valid @RequestBody PopupRequest request
    ) {
        validatePopupManager(role);
        return popupService.createPopup(request, loginId);
    }

    @PutMapping("/admin/{id}")
    public PopupResponse updatePopup(
            @RequestHeader("X-User-Role") String role,
            @PathVariable Long id,
            @Valid @RequestBody PopupRequest request
    ) {
        validatePopupManager(role);
        return popupService.updatePopup(id, request);
    }

    @DeleteMapping("/admin/{id}")
    public String deletePopup(
            @RequestHeader("X-User-Role") String role,
            @PathVariable Long id
    ) {
        validatePopupManager(role);
        popupService.deletePopup(id);
        return "삭제 완료";
    }

    private void validatePopupManager(String role) {
        if (!RoleType.from(role).canManagePopups()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "관리자 또는 담당자 권한이 필요합니다.");
        }
    }
}
