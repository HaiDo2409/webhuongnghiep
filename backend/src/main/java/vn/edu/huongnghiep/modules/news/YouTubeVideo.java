package vn.edu.huongnghiep.modules.news;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/** Parse known YouTube URL shapes, never arbitrary embed HTML or hosts. */
public final class YouTubeVideo {
    private YouTubeVideo() {}
    public static String id(String value) {
        if(value==null || value.isBlank() || value.length()>2000)return null;
        try {
            URI u=URI.create(value.strip());
            if(!"https".equalsIgnoreCase(u.getScheme()) || u.getUserInfo()!=null || u.getPort()!=-1)return null;
            String host=u.getHost()==null?"":u.getHost().toLowerCase(java.util.Locale.ROOT);
            String path=u.getPath(), id=null;
            if(Set.of("youtu.be","www.youtu.be").contains(host)) id=path.substring(1);
            else if(Set.of("youtube.com","www.youtube.com","m.youtube.com","youtube-nocookie.com","www.youtube-nocookie.com").contains(host)) {
                if(path.equals("/watch") && !host.contains("nocookie") && u.getRawQuery()!=null) {
                    for(String part:u.getRawQuery().split("&")) {
                        var pair=part.split("=",2);
                        if(pair[0].equals("v") && pair.length==2) { if(id!=null)return null; id=URLDecoder.decode(pair[1],StandardCharsets.UTF_8); }
                    }
                } else if(path.startsWith("/embed/")) id=path.substring(7);
                else if(path.startsWith("/shorts/") && !host.contains("nocookie")) id=path.substring(8);
            }
            return id!=null && id.matches("[A-Za-z0-9_-]{11}")?id:null;
        } catch(IllegalArgumentException | IndexOutOfBoundsException e) { return null; }
    }
}
