package com.codesupreme.sifarisqrupu.social;
import jakarta.persistence.*;import lombok.Getter;import lombok.Setter;
@Entity @Getter @Setter @Table(name="social_block",uniqueConstraints=@UniqueConstraint(columnNames={"ownerId","targetId"}))
public class SocialBlock {
    @Id @Column(length=80) private String id;
    @Column(nullable=false) private Long ownerId;
    @Column(nullable=false) private Long targetId;
}
