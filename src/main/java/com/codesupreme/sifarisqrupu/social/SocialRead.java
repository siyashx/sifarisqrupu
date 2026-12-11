package com.codesupreme.sifarisqrupu.social;
import jakarta.persistence.*;import lombok.Getter;import lombok.Setter;
@Entity @Getter @Setter @Table(name="social_read",uniqueConstraints=@UniqueConstraint(columnNames={"spaceId","userId"}))
public class SocialRead {
    @Id @Column(length=80) private String id;
    @Column(nullable=false) private Long spaceId;
    @Column(nullable=false) private Long userId;
    private long sequence;
}
