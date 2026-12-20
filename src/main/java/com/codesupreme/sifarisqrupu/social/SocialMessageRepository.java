package com.codesupreme.sifarisqrupu.social;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface SocialMessageRepository extends JpaRepository<SocialMessage,Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<SocialMessage> findBySpaceIdAndSenderIdAndClientId(Long space,Long sender,String clientId);
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_READ)
    @Query("select m from SocialMessage m where m.id=:id")
    Optional<SocialMessage> lockForOrderNotification(@Param("id") Long id);
    List<SocialMessage> findBySpaceIdAndIdLessThanOrderByIdDesc(Long space,Long before,Pageable page);
    List<SocialMessage> findBySpaceIdAndIdGreaterThanOrderByIdAsc(Long space,Long after,Pageable page);
    Optional<SocialMessage> findFirstBySpaceIdOrderByIdDesc(Long space);
    long countBySpaceIdAndSequenceGreaterThanAndSenderIdNot(Long space,long sequence,Long sender);
    @Query("select m from SocialMessage m where m.id in (select max(x.id) from SocialMessage x where x.spaceId in :ids group by x.spaceId)")
    List<SocialMessage> latest(@Param("ids") Collection<Long> ids);
    @Query("select m.spaceId,count(m) from SocialMessage m where m.spaceId in :ids and m.senderId<>:actor and m.deleted=false and m.sequence>coalesce((select r.sequence from SocialRead r where r.spaceId=m.spaceId and r.userId=:actor),0) group by m.spaceId")
    List<Object[]> unreadCounts(@Param("ids") Collection<Long> ids,@Param("actor") Long actor);
    long countBySenderIdAndCreatedAtGreaterThan(Long sender,long time);
    long countBySpaceIdAndSequenceGreaterThanAndSenderIdNotAndDeletedFalse(Long space,long sequence,Long sender);
}
