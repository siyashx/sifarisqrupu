package com.codesupreme.sifarisqrupu.social;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Getter @Setter
@Table(name="social_space",uniqueConstraints=@UniqueConstraint(columnNames="space_key"),indexes={@Index(name="social_inbox_a",columnList="userA,updatedAt,id"),@Index(name="social_inbox_b",columnList="userB,updatedAt,id")})
public class SocialSpace {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="space_key",nullable=false,length=100) private String spaceKey;
    @Column(nullable=false,length=12) private String kind;
    private Long userA;
    private Long userB;
    private Long orderId;
    private Long courierId;
    @Column(nullable=false) private long sequence;
    @Column(nullable=false) private long updatedAt;
}
