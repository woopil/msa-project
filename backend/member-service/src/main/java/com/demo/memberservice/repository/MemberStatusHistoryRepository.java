package com.demo.memberservice.repository;

import com.demo.memberservice.entity.MemberStatusHistory;
import com.demo.memberservice.entity.MemberStatusAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MemberStatusHistoryRepository extends JpaRepository<MemberStatusHistory, Long> {

    List<MemberStatusHistory> findByMemberIdOrderByCreatedAtDesc(Long memberId);

    @Query("""
            select h
            from MemberStatusHistory h
            join fetch h.member m
            where m.id in :memberIds
              and h.action = :action
            order by h.createdAt desc
            """)
    List<MemberStatusHistory> findByMemberIdsAndActionOrderByCreatedAtDesc(
            @Param("memberIds") List<Long> memberIds,
            @Param("action") MemberStatusAction action
    );
}
