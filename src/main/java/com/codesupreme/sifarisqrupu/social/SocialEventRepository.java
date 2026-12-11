package com.codesupreme.sifarisqrupu.social;
import java.util.*;import jakarta.persistence.LockModeType;import org.springframework.data.domain.Pageable;import org.springframework.data.jpa.repository.*;import org.springframework.data.repository.query.Param;
public interface SocialEventRepository extends JpaRepository<SocialEvent,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select e from SocialEvent e where e.id=:id") Optional<SocialEvent> lock(@Param("id")Long id);
    List<SocialEvent> findByStatusAndEndsAtGreaterThanAndIdLessThanOrderByIdDesc(String status,long now,Long before,Pageable page);
    List<SocialEvent> findByIdLessThanOrderByIdDesc(Long before,Pageable page);
}
