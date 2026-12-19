package com.codesupreme.sifarisqrupu.social;
import jakarta.persistence.*;import lombok.Getter;import lombok.Setter;
@Entity @Getter @Setter @Table(name="social_event_read",uniqueConstraints=@UniqueConstraint(columnNames={"eventId","userId"}))
public class SocialEventRead {
 @Id @Column(length=80) private String id;
 @Column(nullable=false) private Long eventId;
 @Column(nullable=false) private Long userId;
}
