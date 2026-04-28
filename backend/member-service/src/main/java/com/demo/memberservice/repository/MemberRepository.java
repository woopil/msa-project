package com.demo.memberservice.repository;

import com.demo.memberservice.entity.Member;
import com.demo.memberservice.entity.MemberStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;


public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findByLoginId(String loginId);

    @Query("""
            select m
            from Member m
            where m.id = :id
              and (m.status is null or m.status <> :excludedStatus)
            """)
    Optional<Member> findByIdAndNotDeleted(
            @Param("id") Long id,
            @Param("excludedStatus") MemberStatus excludedStatus
    );

    @Query("""
            select m
            from Member m
            left join m.profile p
            where (
                    (:status = :activeStatus and (m.status is null or m.status = :activeStatus))
                    or (:status <> :activeStatus and m.status = :status)
              )
              and (
                    :keyword is null
                    or :keyword = ''
                    or lower(m.loginId) like lower(concat('%', :keyword, '%'))
                    or lower(p.name) like lower(concat('%', :keyword, '%'))
                    or lower(p.email) like lower(concat('%', :keyword, '%'))
              )
            order by m.id desc
            """)
    List<Member> searchManagedMembers(
            @Param("status") MemberStatus status,
            @Param("activeStatus") MemberStatus activeStatus,
            @Param("keyword") String keyword
    );

    @Query("""
            select m
            from Member m
            where m.id = :id
              and m.status = :status
            """)
    Optional<Member> findByIdAndStatus(@Param("id") Long id, @Param("status") MemberStatus status);
}
