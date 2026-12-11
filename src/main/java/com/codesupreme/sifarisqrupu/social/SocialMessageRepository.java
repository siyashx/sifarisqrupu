package com.codesupreme.sifarisqrupu.social;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface SocialMessageRepository extends JpaRepository<SocialMessage,Long> {
    Optional<SocialMessage> findBySpaceIdAndSenderIdAndClientId(Long space,Long sender,String clientId);
    List<SocialMessage> findBySpaceIdAndIdLessThanOrderByIdDesc(Long space,Long before,Pageable page);
    List<SocialMessage> findBySpaceIdAndIdGreaterThanOrderByIdAsc(Long space,Long after,Pageable page);
    Optional<SocialMessage> findFirstBySpaceIdOrderByIdDesc(Long space);
    long countBySpaceIdAndSequenceGreaterThanAndSenderIdNot(Long space,long sequence,Long sender);
    long countBySenderIdAndCreatedAtGreaterThan(Long sender,long time);
}
