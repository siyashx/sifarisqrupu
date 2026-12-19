package com.codesupreme.sifarisqrupu.social;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface SocialSpaceRepository extends JpaRepository<SocialSpace,Long> {
    Optional<SocialSpace> findBySpaceKey(String key);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select s from SocialSpace s where s.id=:id")
    Optional<SocialSpace> lock(@Param("id") Long id);
    @Query("select s from SocialSpace s where (s.userA=:actor or s.userB=:actor) and (s.kind<>'DIRECT' or s.sequence>0) and (s.updatedAt<:time or (s.updatedAt=:time and s.id<:id)) order by s.updatedAt desc,s.id desc")
    List<SocialSpace> inbox(@Param("actor") Long actor,@Param("time") long time,@Param("id") long id,org.springframework.data.domain.Pageable page);
    @Query("select u from User u where u.id<>:actor and (:after=0 or lower(coalesce(u.name,''))>lower(:afterName) or (lower(coalesce(u.name,''))=lower(:afterName) and u.id>:after)) and (u.isDisable is null or u.isDisable=false) and (:pattern='%' or u.name like :pattern escape '!') and not exists (select b.id from SocialBlock b where (b.ownerId=:actor and b.targetId=u.id) or (b.ownerId=u.id and b.targetId=:actor)) order by lower(coalesce(u.name,'')),u.id")
    List<com.codesupreme.sifarisqrupu.model.user.User> socialPeople(@Param("actor") Long actor,@Param("after") Long after,@Param("afterName") String afterName,@Param("pattern") String pattern,org.springframework.data.domain.Pageable page);
}
