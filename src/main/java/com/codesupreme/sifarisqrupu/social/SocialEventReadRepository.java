package com.codesupreme.sifarisqrupu.social;
import java.util.*;import org.springframework.data.jpa.repository.JpaRepository;
public interface SocialEventReadRepository extends JpaRepository<SocialEventRead,String> {
 boolean existsByEventIdAndUserId(Long event,Long user);
 List<SocialEventRead> findByUserIdAndEventIdIn(Long user,Collection<Long> events);
}
