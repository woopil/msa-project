package com.demo.boardservice.controller;


import com.demo.boardservice.dto.BoardCreateRequest;
import com.demo.boardservice.dto.BoardResponse;
import com.demo.boardservice.dto.BoardUpdateRequest;
import com.demo.boardservice.dto.PageResponse;
import com.demo.boardservice.service.BoardService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/boards")
public class BoardController {

    private final BoardService boardService;

    public BoardController(BoardService boardService) {
        this.boardService = boardService;
    }

    @GetMapping("/{id}")
    public BoardResponse getBoard(@PathVariable Long id) {
        return boardService.getBoard(id);
    }


    @PostMapping
    public BoardResponse createBoard(
            @Valid @RequestBody BoardCreateRequest request,
            @RequestHeader("X-User-Id") String userId
    ) {
        return boardService.createBoard(request, Long.parseLong(userId));
    }

    @GetMapping
    public PageResponse<BoardResponse> getBoards(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        return boardService.getBoards(page, size, keyword, sortBy, direction);
    }

    @GetMapping("/writer/{writerId}")
    public PageResponse<BoardResponse> getBoardsByWriter(
            @PathVariable Long writerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        log.debug("Get boards by writer requested: writerId={}", writerId);
        return boardService.getBoardsByWriter(writerId, page, size, sortBy, direction);
    }

    @GetMapping("/me")
    public PageResponse<BoardResponse> getMyBoards(
            @RequestHeader("X-User-Id") String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String direction
    ) {
        log.debug("Get my boards requested: userId={}", userId);
        return boardService.getMyBoards(Long.parseLong(userId), page, size, sortBy, direction);
    }

    @PutMapping("/{id}")
    public BoardResponse updateBoard(
            @PathVariable Long id,
            @Valid @RequestBody BoardUpdateRequest request,
            @RequestHeader("X-User-Id") String userId
    ) {
        return boardService.updateBoard(id, request, Long.parseLong(userId));
    }

    @DeleteMapping("/{id}")
    public String deleteBoard(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") String userId,
            @RequestHeader("X-User-Role") String role
    ) {
        boardService.deleteBoard(id, Long.parseLong(userId), role);
        return "삭제 완료";
    }
}
