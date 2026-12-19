package com.codesupreme.sifarisqrupu.social;

import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/** Small shared avatar cache; original images never pass through to the phone. */
@Service
public class SocialAvatarService {
    private static final int MAX_SOURCE=5*1024*1024;
    private static final long TTL=86_400_000L;
    private record Cached(byte[] bytes,long expires) {}
    @FunctionalInterface interface Source {byte[] get(String url)throws IOException;}
    private final Source source;
    private final Map<String,Cached> cache=new LinkedHashMap<>(32,.75f,true);
    private final Map<String,Future<byte[]>> pending=new HashMap<>();
    private final ThreadPoolExecutor workers=new ThreadPoolExecutor(2,2,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(16),task->{var t=new Thread(task,"social-avatar");t.setDaemon(true);return t;},new ThreadPoolExecutor.AbortPolicy());
    public SocialAvatarService(){this(SocialAvatarService::download);}
    SocialAvatarService(Source source){this.source=source;}
    static boolean supported(String url){
        try{var u=URI.create(url);return url.length()<=2000&&"https".equals(u.getScheme())&&"i.ibb.co".equals(u.getHost())&&u.getPort()==-1&&u.getUserInfo()==null;}catch(RuntimeException e){return false;}
    }
    static String path(Long id,String url){return supported(url)?"/api/v5/social/people/"+id+"/avatar?v="+Integer.toUnsignedString(url.hashCode()):"";}
    public byte[] jpeg(String url){
        if(!supported(url))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        synchronized(cache){var hit=cache.get(url);if(hit!=null&&hit.expires()>System.currentTimeMillis())return hit.bytes();}
        Future<byte[]> future;
        synchronized(pending){
            future=pending.get(url);
            if(future==null){
                var task=new FutureTask<byte[]>(()->{
                    try{
                        byte[] bytes=thumbnail(source.get(url));
                        synchronized(cache){cache.put(url,new Cached(bytes,System.currentTimeMillis()+TTL));while(cache.size()>256)cache.remove(cache.keySet().iterator().next());}
                        return bytes;
                    }finally{synchronized(pending){pending.remove(url);}}
                });
                pending.put(url,task);future=task;
                try{workers.execute(task);}catch(RejectedExecutionException e){pending.remove(url);throw unavailable();}
            }
        }
        try{return future.get(8,TimeUnit.SECONDS);}
        catch(InterruptedException e){Thread.currentThread().interrupt();throw unavailable();}
        catch(ExecutionException|TimeoutException e){throw unavailable();}
    }
    private static ResponseStatusException unavailable(){return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Şəkil müvəqqəti yüklənmir.");}
    private static byte[] download(String url)throws IOException{
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
        var c=(HttpURLConnection)URI.create(url).toURL().openConnection();
        c.setConnectTimeout(2000);c.setReadTimeout(2000);c.setInstanceFollowRedirects(false);
        c.setRequestProperty("Accept","image/*");
        try{
            if(c.getResponseCode()!=200||c.getContentLengthLong()>MAX_SOURCE)throw new IOException("Image unavailable");
            try(var input=c.getInputStream();var output=new ByteArrayOutputStream()){
                byte[] buffer=new byte[8192];int n;
                while(true){
                    long remaining=TimeUnit.NANOSECONDS.toMillis(deadline-System.nanoTime());
                    if(remaining<=0)throw new SocketTimeoutException();
                    c.setReadTimeout((int)Math.min(2000,remaining));
                    n=input.read(buffer);if(n<0)break;
                    if(output.size()+n>MAX_SOURCE)throw new IOException("Image too large");
                    output.write(buffer,0,n);
                }
                return output.toByteArray();
            }
        }finally{c.disconnect();}
    }
    static byte[] thumbnail(byte[] bytes)throws IOException{
        if(bytes.length>MAX_SOURCE)throw new IOException("Image too large");
        try(var input=ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))){
            var readers=ImageIO.getImageReaders(input);if(!readers.hasNext())throw new IOException("Unsupported image");
            var reader=readers.next();BufferedImage decoded;
            try{
                reader.setInput(input,true,true);int w=reader.getWidth(0),h=reader.getHeight(0);
                if(w<=0||h<=0||w>16000||h>16000||(long)w*h>64_000_000)throw new IOException("Image dimensions too large");
                var parameters=reader.getDefaultReadParam();int sample=Math.max(1,Math.max(w,h)/256);
                parameters.setSourceSubsampling(sample,sample,0,0);decoded=reader.read(0,parameters);
            }finally{reader.dispose();}
            double scale=Math.min(1,128.0/Math.max(decoded.getWidth(),decoded.getHeight()));
            var small=new BufferedImage(Math.max(1,(int)Math.round(decoded.getWidth()*scale)),Math.max(1,(int)Math.round(decoded.getHeight()*scale)),BufferedImage.TYPE_INT_RGB);
            var graphics=small.createGraphics();
            try{graphics.setColor(Color.WHITE);graphics.fillRect(0,0,small.getWidth(),small.getHeight());graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);graphics.drawImage(decoded,0,0,small.getWidth(),small.getHeight(),null);}finally{graphics.dispose();decoded.flush();}
            try(var output=new ByteArrayOutputStream()){
                if(!ImageIO.write(small,"jpeg",output)||output.size()>65536)throw new IOException("Thumbnail unavailable");
                return output.toByteArray();
            }finally{small.flush();}
        }
    }
    @PreDestroy public void close(){workers.shutdownNow();synchronized(cache){cache.clear();}}
}
