package com.codesupreme.sifarisqrupu.model.user;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Table
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String oneSignal;
    private String userType;
    private String name;
    @Column(length=2000) private String profileImageUrl;
    private String phoneNumber;
    private List<Long> notificationHistory;
    private Boolean isMutedNotifications;
    @com.fasterxml.jackson.annotation.JsonProperty(access=com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    private String password;
    private Integer orderCount;
    private List<String> location;
    private String locationUrl;
    private List<String> identifyPhoto;
    private String courierStatus;
    private List<Long> pinnedGroups;
    private String activeDeviceId;
    private String phoneId;
    private Boolean isSub;
    private Integer appVersion;
    @Column(name = "expiry_date")
    private Date expiryDate;
    private Boolean isVerifyPhone;
    private String hasActiveApp;
    private String createdDate;
    private String disableWriteExpiryDate;
    private Boolean isWriteDisable;
    private String disableExpiryDate;
    @JsonProperty("isDisable")
    private Boolean isDisable;

    //mototaksi

    private Boolean isSubMotoTaksi;
    private String motoTaksiExpiryDate;

    private String motoImage;
    private String motoName;
    private String motoVolume;
    private List<String> currentLocation;
    private Boolean online;
    private Boolean currentlyDelivering;

    private String gender;
    private Integer weight;
}
