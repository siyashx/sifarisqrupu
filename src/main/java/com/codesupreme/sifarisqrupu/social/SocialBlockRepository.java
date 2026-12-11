package com.codesupreme.sifarisqrupu.social;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface SocialBlockRepository extends JpaRepository<SocialBlock,String> {
    boolean existsByOwnerIdAndTargetId(Long owner,Long target);
    @Query("select b from SocialBlock b where (b.ownerId=:actor and b.targetId in :peers) or (b.targetId=:actor and b.ownerId in :peers)")
    List<SocialBlock> related(@Param("actor") Long actor,@Param("peers") Collection<Long> peers);
}
