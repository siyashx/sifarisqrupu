package com.codesupreme.sifarisqrupu.social;
import java.util.*;import org.springframework.data.jpa.repository.JpaRepository;
public interface SocialReadRepository extends JpaRepository<SocialRead,String> {Optional<SocialRead> findBySpaceIdAndUserId(Long space,Long user);}
