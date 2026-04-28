package com.demo.boardservice.service;

import com.demo.boardservice.client.MemberClient;
import com.demo.boardservice.dto.*;
import com.demo.boardservice.entity.Board;
import com.demo.boardservice.entity.BoardStatus;
import com.demo.boardservice.entity.RoleType;
import com.demo.boardservice.repository.BoardRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class BoardService {

    private final BoardRepository boardRepository;
    private final MemberClient memberClient;

    public BoardService(BoardRepository boardRepository, MemberClient memberClient) {
        this.boardRepository = boardRepository;
        this.memberClient = memberClient;
    }

    // 게시글 생성: Board 기본정보 + member-service의 Member 정보 >> return 종합정보
    public BoardResponse createBoard(BoardCreateRequest request, Long userId) {
        Board board = new Board(request.title(), request.content(), userId);
        Board saved = boardRepository.save(board);

        return toBoardResponse(saved);
    }

    // 게시글 조회: Board 기본정보 + member-service의 Member 정보 >> return 종합정보
    public BoardResponse getBoard(Long id) {
        Board board = boardRepository.findByIdAndNotDeleted(id, BoardStatus.DELETED)
                .orElseThrow(() -> new IllegalArgumentException("게시글이 없습니다."));

        return toBoardResponse(board);
    }

    // 게시글 리스트 조회 + 페이징
    public PageResponse<BoardResponse> getBoards(
                                             int page,
                                             int size,
                                             String keyword,
                                             String sortBy,
                                             String direction) {
        Sort sort = createSort(sortBy, direction);
        PageRequest pageable = PageRequest.of(page, size, sort);

        Page<Board> result;

        log.debug("Get boards requested: page={}, size={}, keyword={}, sortBy={}, direction={}",
                page, size, keyword, sortBy, direction);

        if (keyword == null || keyword.isBlank()) {
            result = boardRepository.findAllNotDeleted(BoardStatus.DELETED, pageable);
        } else {
            result = boardRepository.searchNotDeleted(
                    BoardStatus.DELETED,
                    keyword,
                    pageable
            );
        }

        List<BoardResponse> content = toBoardResponses(result.getContent());

        return new PageResponse<>(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast()
        );
    }


    // 작성자 검색
    public PageResponse<BoardResponse> getBoardsByWriter(
            Long writerId,
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        Sort sort = createSort(sortBy, direction);
        PageRequest pageable = PageRequest.of(page, size, sort);

        Page<Board> result = boardRepository.findByWriterIdAndNotDeleted(writerId, BoardStatus.DELETED, pageable);

        List<BoardResponse> content = toBoardResponses(result.getContent());

        return new PageResponse<>(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast()
        );

    }

    // 내 작성글 검색
    public PageResponse<BoardResponse> getMyBoards(
            Long userId,
            int page,
            int size,
            String sortBy,
            String direction
    ) {
        Sort sort = createSort(sortBy, direction);
        PageRequest pageable = PageRequest.of(page, size, sort);

        Page<Board> result = boardRepository.findByWriterIdAndNotDeleted(userId, BoardStatus.DELETED, pageable);

        List<BoardResponse> content = toBoardResponses(result.getContent());

        return new PageResponse<>(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast()
        );
    }


    // 게시글 수정
    public BoardResponse updateBoard(Long id, BoardUpdateRequest request, Long userId) {
        Board board = boardRepository.findByIdAndNotDeleted(id, BoardStatus.DELETED)
                .orElseThrow(() -> new IllegalArgumentException("게시글이 없습니다."));

        if (!board.getWriterId().equals(userId)) {
            throw new IllegalArgumentException("본인 글만 수정할 수 있습니다.");
        }

        board.update(request.title(), request.content());
        Board updated = boardRepository.save(board);

        return toBoardResponse(updated);

    }

    // 게시글 삭제
    @Transactional
    public void deleteBoard(Long id, Long userId, String role) {
        Board board = boardRepository.findByIdAndNotDeleted(id, BoardStatus.DELETED)
                .orElseThrow(() -> new IllegalArgumentException("게시글이 없습니다."));

        boolean isOwner = board.getWriterId().equals(userId);
        boolean isAdmin = RoleType.from(role).isAdmin();

        if (!isOwner && !isAdmin) {
            throw new IllegalArgumentException("삭제 권한이 없습니다.");
        }

        board.softDelete();
        log.info("Board soft deleted: boardId={}, writerId={}, deletedBy={}", board.getId(), board.getWriterId(), userId);
    }

    // 게시글 응답 DTO 조립 + 단건
    private BoardResponse toBoardResponse(Board board){

        MemberClientResponse member = memberClient.getMember(board.getWriterId());

        return new BoardResponse(
                board.getId(),
                board.getTitle(),
                board.getContent(),
                board.getWriterId(),
                member.name(),
                board.getCreatedAt(),
                board.getUpdatedAt()
        );
    }
    
    // 게시글 목록 응답 DTO 조립 + member-service batch 조회
    private List<BoardResponse> toBoardResponses(List<Board> boards) {
        if (boards.isEmpty()) {
            return List.of();
        }

        List<Long> writerIds = boards.stream()
                .map(Board::getWriterId)
                .distinct()
                .toList();

        Map<Long, MemberClientResponse> memberMap = new HashMap<>();
        memberClient.getMembers(writerIds)
                .forEach(member -> memberMap.put(member.id(), member));

        return boards.stream()
                .map(board -> toBoardResponse(board, memberMap))
                .toList();
    }

    // 게시글 응답 DTO
    private BoardResponse toBoardResponse(Board board, Map<Long, MemberClientResponse> memberMap) {
        MemberClientResponse member = memberMap.get(board.getWriterId());
        if (member == null) {
            log.warn("Writer info not found while building board response: boardId={}, writerId={}",
                    board.getId(),
                    board.getWriterId());
        }

        return new BoardResponse(
                board.getId(),
                board.getTitle(),
                board.getContent(),
                board.getWriterId(),
                member == null ? "알 수 없는 작성자" : member.name(),
                board.getCreatedAt(),
                board.getUpdatedAt()
        );
    }

    // 정렬 조건
    private Sort createSort(String sortBy, String direction) {
        String safeSortBy = switch (sortBy) {
            case "title" -> "title";
            case "createdAt" -> "createdAt";
            case "updatedAt" -> "updatedAt";
            default -> "id";
        };

        Sort.Direction sortDirection =
                "asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC;

        return Sort.by(sortDirection, safeSortBy);
    }
}
