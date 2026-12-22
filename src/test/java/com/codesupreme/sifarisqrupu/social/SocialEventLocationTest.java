package com.codesupreme.sifarisqrupu.social;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

class SocialEventLocationTest {
    @Test void legacyRequestsRemainCompatible() throws Exception {
        var request=new ObjectMapper().readValue(
            "{\"title\":\"Moto görüş\",\"place\":\"Park\",\"startsAt\":1}",
            SocialEventService.Create.class);
        assertNull(request.latitude());assertNull(request.longitude());
        assertDoesNotThrow(()->SocialEventService.validateLocation(null,null));
    }
    @Test void coordinatePairSurvivesJsonAndPublicSummary() throws Exception {
        var request=new ObjectMapper().readValue(
            "{\"title\":\"Moto görüş\",\"latitude\":40.3756,\"longitude\":49.8328}",
            SocialEventService.Create.class);
        SocialEventService.validateLocation(request.latitude(),request.longitude());
        var event=new SocialEvent();event.setId(1L);event.setTitle(request.title());
        event.setLatitude(request.latitude());event.setLongitude(request.longitude());
        var summary=SocialEventService.summary(event,1);
        assertEquals(40.3756,summary.get("latitude"));assertEquals(49.8328,summary.get("longitude"));
    }
    @Test void invalidAndIncompleteCoordinatesAreRejected() {
        for(Double[] p:new Double[][]{{null,49.0},{40.0,null},{91.0,0.0},
            {0.0,-181.0},{Double.NaN,0.0},{0.0,Double.POSITIVE_INFINITY}}) {
            assertThrows(ResponseStatusException.class,
                ()->SocialEventService.validateLocation(p[0],p[1]));
        }
        assertDoesNotThrow(()->SocialEventService.validateLocation(0.0,0.0));
        assertDoesNotThrow(()->SocialEventService.validateLocation(-90.0,180.0));
    }
}
