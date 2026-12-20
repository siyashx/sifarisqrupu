package com.codesupreme.sifarisqrupu.social;
import java.util.*;import jakarta.persistence.LockModeType;import org.springframework.data.domain.Pageable;import org.springframework.data.jpa.repository.*;import org.springframework.data.repository.query.Param;
public interface SocialEventRepository extends JpaRepository<SocialEvent,Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select e from SocialEvent e where e.id=:id") Optional<SocialEvent> lock(@Param("id")Long id);
    List<SocialEvent> findByStatusAndEndsAtGreaterThanAndIdLessThanOrderByIdDesc(String status,long now,Long before,Pageable page);
    List<SocialEvent> findByIdLessThanOrderByIdDesc(Long before,Pageable page);
    @Query("select e from SocialEvent e where e.status='ACTIVE' and e.endsAt>:now and (e.testViewerId is null or e.testViewerId=:actor) and e.id<:before and ((:mine=true and e.ownerId=:actor) or (:mine=false and e.ownerId<>:actor)) order by e.id desc")
    List<SocialEvent> page(@Param("actor")Long actor,@Param("mine")boolean mine,@Param("before")long before,@Param("now")long now,Pageable page);
    @Query("select count(e) from SocialEvent e where e.status='ACTIVE' and e.endsAt>:now and (e.testViewerId is null or e.testViewerId=:actor) and e.ownerId<>:actor and not exists(select r.id from SocialEventRead r where r.eventId=e.id and r.userId=:actor)")
    long unread(@Param("actor")Long actor,@Param("now")long now);
}
