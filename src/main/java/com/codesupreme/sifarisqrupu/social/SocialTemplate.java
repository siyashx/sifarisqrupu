package com.codesupreme.sifarisqrupu.social;
import jakarta.persistence.*;import lombok.Getter;import lombok.Setter;
@Entity @Getter @Setter @Table(name="social_template")
public class SocialTemplate {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=120) private String title;
    private boolean active=true;
}
