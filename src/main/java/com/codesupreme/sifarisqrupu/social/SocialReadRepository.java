package com.codesupreme.sifarisqrupu.social;
import java.util.*;import org.springframework.data.jpa.repository.JpaRepository;
public interface SocialReadRepository extends JpaRepository<SocialRead,String> {List<SocialRead> findBySpaceIdIn(Collection<Long> ids);Optional<SocialRead> findBySpaceIdAndUserId(Long space,Long user);}
