package com.codesupreme.sifarisqrupu.social;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface SocialSpaceRepository extends JpaRepository<SocialSpace,Long> {
    Optional<SocialSpace> findBySpaceKey(String key);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from SocialSpace s where s.id=:id")
    Optional<SocialSpace> lock(@Param("id") Long id);
    List<SocialSpace> findByUserAOrUserBOrderByUpdatedAtDesc(Long a,Long b,org.springframework.data.domain.Pageable page);
}
