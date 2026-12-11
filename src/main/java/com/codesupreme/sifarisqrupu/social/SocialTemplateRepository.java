package com.codesupreme.sifarisqrupu.social;
import java.util.*;import org.springframework.data.jpa.repository.JpaRepository;
public interface SocialTemplateRepository extends JpaRepository<SocialTemplate,Long> {List<SocialTemplate> findByActiveTrueOrderByIdAsc();}
