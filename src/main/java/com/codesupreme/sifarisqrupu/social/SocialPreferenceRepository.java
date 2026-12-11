package com.codesupreme.sifarisqrupu.social;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SocialPreferenceRepository extends JpaRepository<SocialPreference,Long> {
 @org.springframework.data.jpa.repository.Query("select p.userId from SocialPreference p, User u where p.userId=u.id and p.globalMuted=false and (u.isDisable is null or u.isDisable=false)")
 java.util.List<Long> findGlobalRecipientIds();
}
