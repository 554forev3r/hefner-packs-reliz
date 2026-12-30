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
        return new Greeting(name,city,System.nanoTime(),WeatherService.request(city));
    }
    record Greeting(String name,int city,long started,CompletableFuture<WeatherService.Weather> weather){
        float fade(){
            double seconds=(System.nanoTime()-started)/1_000_000_000.0;
            return (float)Math.max(0,Math.min(1,(5-seconds)/.65));
        }
        boolean visible(){return fade()>0;}
        String time(){return LocalTime.now(MOSCOW).format(CLOCK)+" МСК";}
        WeatherService.Weather forecast(){return weather.getNow(new WeatherService.Weather("Загрузка…",""));}
        String cityName(){return city==0?"":WeatherService.CITIES[city].name();}
    }
    private WelcomeSession(){}
}
