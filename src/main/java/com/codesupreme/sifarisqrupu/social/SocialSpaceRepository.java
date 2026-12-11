package com.codesupreme.sifarisqrupu.social;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface SocialSpaceRepository extends JpaRepository<SocialSpace,Long> {
    Optional<SocialSpace> findBySpaceKey(String key);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from SocialSpace s where s.id=:id")
    Optional<SocialSpace> lock(@Param("id") Long id);
    @Query("select s from SocialSpace s where (s.userA=:actor or s.userB=:actor) and (s.updatedAt<:time or (s.updatedAt=:time and s.id<:id)) order by s.updatedAt desc,s.id desc")
    List<SocialSpace> inbox(@Param("actor") Long actor,@Param("time") long time,@Param("id") long id,org.springframework.data.domain.Pageable page);
}
