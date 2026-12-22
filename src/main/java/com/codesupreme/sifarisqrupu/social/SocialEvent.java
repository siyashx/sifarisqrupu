package com.codesupreme.sifarisqrupu.social;
import jakarta.persistence.*;import lombok.Getter;import lombok.Setter;
@Entity @Getter @Setter @Table(name="social_event",indexes=@Index(name="idx_social_event_status_end",columnList="status,endsAt,id"))
public class SocialEvent {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private Long ownerId;
    @Column(nullable=false,length=120) private String title;
    @Column(length=240) private String place;
    private Double latitude;
    private Double longitude;
    private long startsAt;private long endsAt;
    @Column(nullable=false,length=12) private String status;
    private Long sharedMessageId;
    private Integer maxParticipants;
    private Long testViewerId;
}
