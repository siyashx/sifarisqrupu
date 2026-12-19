package com.codesupreme.sifarisqrupu.social;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class SocialAvatarServiceTest {
    byte[] source()throws IOException{
        var image=new BufferedImage(1600,1200,BufferedImage.TYPE_INT_RGB);
        try(var out=new ByteArrayOutputStream()){ImageIO.write(image,"png",out);image.flush();return out.toByteArray();}
    }
    @Test void avatarIsSmallAspectCorrectAndDownloadedOnlyOnce()throws Exception{
        byte[] source=source();var downloads=new AtomicInteger();
        var avatars=new SocialAvatarService(url->{downloads.incrementAndGet();return source;});
        try{
            byte[] first=avatars.jpeg("https://i.ibb.co/test/profile.jpg");
            var image=ImageIO.read(new ByteArrayInputStream(first));
            assertEquals(128,image.getWidth());assertEquals(96,image.getHeight());assertTrue(first.length<16000);
            assertArrayEquals(first,avatars.jpeg("https://i.ibb.co/test/profile.jpg"));assertEquals(1,downloads.get());
        }finally{avatars.close();}
    }
    @Test void unsupportedSourcesAreRejectedWithoutNetworkAccess(){
        var downloads=new AtomicInteger();var avatars=new SocialAvatarService(url->{downloads.incrementAndGet();return new byte[0];});
        try{
            for(String url:new String[]{"http://i.ibb.co/a.jpg","https://localhost/a.jpg","https://i.ibb.co.evil/a.jpg","https://name@i.ibb.co/a.jpg","https://i.ibb.co:444/a.jpg"})
                assertThrows(ResponseStatusException.class,()->avatars.jpeg(url));
            assertEquals(0,downloads.get());assertEquals("",SocialAvatarService.path(2L,"https://localhost/a.jpg"));
        }finally{avatars.close();}
    }
    @Test void invalidAndOversizedImageDataIsRejected(){
        assertThrows(IOException.class,()->SocialAvatarService.thumbnail(new byte[]{1,2,3}));
        assertThrows(IOException.class,()->SocialAvatarService.thumbnail(new byte[5*1024*1024+1]));
    }
}
