package com.codesupreme.sifarisqrupu.social;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Getter @Setter
@Table(name="social_message",indexes={@Index(name="idx_social_message_space_id",columnList="space_id,id"),@Index(name="idx_social_message_sender_time",columnList="senderId,createdAt")},uniqueConstraints={@UniqueConstraint(columnNames={"space_id","senderId","clientId"}),@UniqueConstraint(columnNames={"space_id","sequence"})})
public class SocialMessage {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="space_id",nullable=false) private Long spaceId;
    @Column(nullable=false) private Long senderId;
    @Column(nullable=false) private boolean adminSender;
    @Column(nullable=false,length=64) private String clientId;
    @Column(nullable=false) private long sequence;
    @Column(length=2000) private String text;
    @Column(length=2000) private String imageUrl;
    private Long replyToId;
    private Long eventId;
    @Column(nullable=false) private long createdAt;
    private Long editedAt;
    @Column(nullable=false) private boolean deleted;
}
