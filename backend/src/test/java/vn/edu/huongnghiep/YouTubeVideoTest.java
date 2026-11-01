package vn.edu.huongnghiep;
import org.junit.jupiter.api.Test;
import vn.edu.huongnghiep.modules.news.YouTubeVideo;
import static org.assertj.core.api.Assertions.*;
class YouTubeVideoTest {
    @Test void acceptsSharedWatchShortsAndEmbedLinks() {
        for(String url:java.util.List.of("https://youtu.be/M7lc1UVf-VE?si=test","https://www.youtube.com/watch?v=M7lc1UVf-VE&t=20s","https://m.youtube.com/shorts/M7lc1UVf-VE","https://www.youtube-nocookie.com/embed/M7lc1UVf-VE"))
            assertThat(YouTubeVideo.id(url)).isEqualTo("M7lc1UVf-VE");
    }
    @Test void rejectsHtmlSpoofedHostsCredentialsPlaylistsAndMalformedIds() {
        for(String url:java.util.List.of("<iframe src='https://youtube.com/embed/M7lc1UVf-VE'></iframe>","https://youtube.com.evil.org/watch?v=M7lc1UVf-VE","https://youtube.com@evil.org/watch?v=M7lc1UVf-VE","https://user@youtube.com/watch?v=M7lc1UVf-VE","http://youtube.com/watch?v=M7lc1UVf-VE","https://youtube.com:8443/embed/M7lc1UVf-VE","https://youtube.com/playlist?list=test","https://youtube.com/@channel","https://youtu.be/short","https://youtube.com/watch?v=M7lc1UVf-VE&v=M7lc1UVf-VE","javascript:alert(1)","https://youtu.be/"))
            assertThat(YouTubeVideo.id(url)).as(url).isNull();
        assertThat(YouTubeVideo.id(null)).isNull();
    }
}
