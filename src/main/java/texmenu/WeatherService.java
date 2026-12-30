package texmenu;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

/** Fetches city-level weather only; never sends a player name or Minecraft server address. */
final class WeatherService {
    record City(String name, double latitude, double longitude) {}
    static final City[] CITIES = {
        new City("Выключено", 0, 0), new City("Кишинёв", 47.01, 28.86),
        new City("Москва", 55.75, 37.62), new City("Минск", 53.90, 27.56),
        new City("Киев", 50.45, 30.52), new City("Санкт-Петербург", 59.93, 30.31),
        new City("Алматы", 43.24, 76.89), new City("Бухарест", 44.43, 26.10)
    };
    record Weather(String temperature, String conditions) {}
    private static final Pattern CURRENT=Pattern.compile("\"current\"\\s*:\\s*\\{([^}]*)}");
    private static final Pattern TEMP=Pattern.compile("\"temperature_2m\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");
    private static final Pattern CODE=Pattern.compile("\"weather_code\"\\s*:\\s*(\\d+)");
    private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    static CompletableFuture<Weather> request(int index) {
        if (index == 0) return CompletableFuture.completedFuture(new Weather("Погода выключена", ""));
        City city=CITIES[index];
        String url=String.format(Locale.ROOT,"https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m,weather_code&forecast_days=1",city.latitude(),city.longitude());
        HttpRequest request=HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(4)).GET().build();
        return HTTP.sendAsync(request,HttpResponse.BodyHandlers.ofString())
            .thenApply(response -> response.statusCode()==200 ? parse(response.body()) : unavailable())
            .exceptionally(error -> unavailable())
            .completeOnTimeout(unavailable(), 4, java.util.concurrent.TimeUnit.SECONDS);
    }
    static Weather unavailable(){return new Weather("Нет данных", "");}
    static Weather parse(String json) {
        var current=CURRENT.matcher(json);
        if(!current.find())return unavailable();
        var t=TEMP.matcher(current.group(1));var c=CODE.matcher(current.group(1));
        if(!t.find()||!c.find())return unavailable();
        try {
            long temp=Math.round(Double.parseDouble(t.group(1)));
            return new Weather((temp>0?"+":"")+temp+" °C", description(Integer.parseInt(c.group(1))));
        } catch (NumberFormatException e) {return unavailable();}
    }
    static String description(int code) {
        return switch(code) {
            case 0 -> "Ясно";
            case 1,2 -> "Малооблачно";
            case 3 -> "Пасмурно";
            case 45,48 -> "Туман";
            case 51,53,55,56,57 -> "Морось";
            case 61,63,65,66,67,80,81,82 -> "Дождь";
            case 71,73,75,77,85,86 -> "Снег";
            case 95,96,99 -> "Гроза";
            default -> "Нет описания";
        };
    }
    private WeatherService(){}
}
