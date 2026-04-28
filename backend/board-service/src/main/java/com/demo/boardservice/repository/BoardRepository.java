package com.demo.boardservice.repository;

import com.demo.boardservice.entity.Board;
import com.demo.boardservice.entity.BoardStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BoardRepository extends JpaRepository<Board, Long> {

    @Query("""
            select b
            from Board b
            where b.id = :id
              and (b.status is null or b.status <> :excludedStatus)
            """)
    Optional<Board> findByIdAndNotDeleted(
            @Param("id") Long id,
            @Param("excludedStatus") BoardStatus excludedStatus
    );

    @Query("""
            select b
            from Board b
            where b.status is null or b.status <> :excludedStatus
            """)
    Page<Board> findAllNotDeleted(@Param("excludedStatus") BoardStatus excludedStatus, Pageable pageable);

    // 작성자 검색
    @Query("""
            select b
            from Board b
            where b.writerId = :writerId
              and (b.status is null or b.status <> :excludedStatus)
            """)
    Page<Board> findByWriterIdAndNotDeleted(
            @Param("writerId") Long writerId,
            @Param("excludedStatus") BoardStatus excludedStatus,
            Pageable pageable
    );

    // 제목 or 내용 검색
    @Query("""
            select b
            from Board b
            where (b.status is null or b.status <> :excludedStatus)
              and (
                    lower(b.title) like lower(concat('%', :keyword, '%'))
                    or lower(b.content) like lower(concat('%', :keyword, '%'))
              )
            """)
    Page<Board> searchNotDeleted(
            @Param("excludedStatus") BoardStatus excludedStatus,
            @Param("keyword") String keyword,
            Pageable pageable
    );

}
