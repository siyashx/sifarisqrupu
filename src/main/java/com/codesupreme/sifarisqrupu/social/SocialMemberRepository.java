package com.codesupreme.sifarisqrupu.social;
import java.util.*;import org.springframework.data.jpa.repository.*;import org.springframework.data.repository.query.Param;
public interface SocialMemberRepository extends JpaRepository<SocialMember,String> {
    long countByEventId(Long id);
    boolean existsByEventIdAndUserId(Long event,Long user);
    List<SocialMember> findByEventIdOrderByJoinedAtAsc(Long id);
    List<SocialMember> findByUserIdAndEventIdIn(Long user,Collection<Long> ids);
    @Query("select m.eventId,count(m) from SocialMember m where m.eventId in :ids group by m.eventId") List<Object[]> counts(@Param("ids")Collection<Long> ids);
}
