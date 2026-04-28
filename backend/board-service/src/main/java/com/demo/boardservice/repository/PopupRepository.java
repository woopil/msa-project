package com.demo.boardservice.repository;

import com.demo.boardservice.entity.Popup;
import com.demo.boardservice.entity.PopupAudience;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface PopupRepository extends JpaRepository<Popup, Long> {

    List<Popup> findAllByOrderByUpdatedAtDesc();

    @Query("""
            select p
            from Popup p
            where p.active = true
              and (p.displayFrom is null or p.displayFrom <= :now)
              and (p.displayUntil is null or p.displayUntil >= :now)
              and (
                    p.audience is null
                    or p.audience = com.demo.boardservice.entity.PopupAudience.ALL
                    or p.audience = :audience
              )
            order by p.updatedAt desc
            """)
    List<Popup> findDisplayablePopups(
            @Param("now") LocalDateTime now,
            @Param("audience") PopupAudience audience
    );
}
