package com.codesupreme.sifarisqrupu.social;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
@Entity @Getter @Setter @Table(name="social_preference")
public class SocialPreference {
    @Id private Long userId;
    private boolean photoPromptHandled;
    private boolean globalMuted=true;
    @Column(nullable=false,columnDefinition="boolean default false")
    private boolean privateMuted;
    @Column(nullable=false,columnDefinition="boolean default false")
    private boolean eventsMuted;
    private long globalReadSequence;
}
