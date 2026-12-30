package texmenu;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CompletableFuture;

/** Network-handler identity survives dimension changes but changes on server reconnect. */
final class WelcomeSession {
    private static Object connection;
    private static boolean shown;
    private static final ZoneId MOSCOW=ZoneId.of("Europe/Moscow");
    private static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("HH:mm");
    static void observe(Object active){
        if(connection!=active){connection=active;shown=false;}
    }
    static Greeting open(Object active,String name,int city){
        observe(active);
        if(active==null||shown)return null;
        shown=true;
        return new Greeting(name,city,WeatherService.request(city));
    }
    static final class Greeting {
        private final String name;
        private final int city;
        private final CompletableFuture<WeatherService.Weather> weather;
        // Start the five-second hold with the first visible frame, not with
        // the keypress or network request. Resizing doesn't reset the clock.
        private long firstFrame=Long.MIN_VALUE;
        Greeting(String name,int city,CompletableFuture<WeatherService.Weather> weather){
            this.name=name;this.city=city;this.weather=weather;
        }
        void beginFrame(){
            if(firstFrame==Long.MIN_VALUE)firstFrame=System.nanoTime();
        }
        long elapsed(){
            return firstFrame==Long.MIN_VALUE?0L:System.nanoTime()-firstFrame;
        }
        String name(){return name;}
        int city(){return city;}
        String clock(){return LocalTime.now(MOSCOW).format(CLOCK);}
        String time(){return clock()+" МСК";}
        WeatherService.Weather forecast(){return weather.getNow(new WeatherService.Weather("Загрузка…",""));}
        String cityName(){return city==0?"":WeatherService.CITIES[city].name();}
    }
    private WelcomeSession(){}
}
