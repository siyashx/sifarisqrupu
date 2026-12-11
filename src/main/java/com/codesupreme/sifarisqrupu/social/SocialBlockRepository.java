package com.codesupreme.sifarisqrupu.social;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SocialBlockRepository extends JpaRepository<SocialBlock,String> {boolean existsByOwnerIdAndTargetId(Long owner,Long target);}
