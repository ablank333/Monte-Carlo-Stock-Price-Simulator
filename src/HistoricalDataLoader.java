import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

public class HistoricalDataLoader {

    private static final int TRADING_DAYS_PER_YEAR = 252;

    private static final int HISTORY_LENGTH = 100;
    private static final String API_KEY = System.getenv("ALPHA_VANTAGE_API_KEY");
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    private final String ticker;

    public HistoricalDataLoader(String ticker) {
        this.ticker = ticker.strip().toUpperCase(Locale.ROOT);
        if (!this.ticker.matches("[A-Z0-9^][A-Z0-9.=_^-]{0,23}")) {
            throw new IllegalArgumentException("Please enter a valid ticker, such as AAPL or BRK-B.");
        }
    }

    public double[] fetchClosingPrices() throws InterruptedException {
        boolean tickerNotFound = false;
        String symbol = encode(ticker.replaceFirst("^([A-Z]+)\\.([AB])$", "$1-$2"));
        try {
            HttpResponse<String> response = fetch("https://query1.finance.yahoo.com/v8/finance/chart/"
                    + symbol + "?range=6mo&interval=1d");
            tickerNotFound = response.statusCode() == 404;
            if (response.statusCode() == 200) {
                JsonObject chart = JsonParser.parseString(response.body()).getAsJsonObject()
                        .getAsJsonObject("chart");
                JsonArray closes = chart.getAsJsonArray("result").get(0).getAsJsonObject()
                        .getAsJsonObject("indicators").getAsJsonArray("quote").get(0)
                        .getAsJsonObject().getAsJsonArray("close");
                double[] prices = closes.asList().stream().filter(value -> !value.isJsonNull())
                        .mapToDouble(JsonElement::getAsDouble).toArray();
                return recentPrices(prices);
            }
        } catch (IOException | JsonParseException | IllegalStateException
                 | IndexOutOfBoundsException | NullPointerException | IllegalArgumentException e) {
            // Try the configured fallback if the primary feed is unavailable.
        }

        if (API_KEY != null && !API_KEY.isBlank()) {
            try {
                HttpResponse<String> response = fetch("https://www.alphavantage.co/query?function=TIME_SERIES_DAILY"
                        + "&outputsize=compact&symbol=" + encode(ticker) + "&apikey=" + encode(API_KEY));
                if (response.statusCode() == 200) {
                    JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
                    JsonObject series = root.getAsJsonObject("Time Series (Daily)");
                    if (series != null) {
                        double[] prices = series.keySet().stream().sorted()
                                .mapToDouble(date -> series.getAsJsonObject(date).get("4. close").getAsDouble())
                                .toArray();
                        return recentPrices(prices);
                    }
                }
            } catch (IOException | JsonParseException | IllegalStateException
                     | NullPointerException | IllegalArgumentException e) {
                // Return a user-facing error without exposing provider details or credentials.
            }
        }

        if (tickerNotFound) {
            throw new DataException(404, "No daily price history found for " + ticker + ". Check the ticker and try again.");
        }
        throw new DataException(503, "Historical price data is temporarily unavailable. Please try again shortly.");
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static HttpResponse<String> fetch(String url) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("User-Agent", "Mozilla/5.0")
                .build();
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static double[] recentPrices(double[] prices) {
        if (prices.length < 3 || java.util.Arrays.stream(prices).anyMatch(price -> !Double.isFinite(price) || price <= 0)) {
            throw new IllegalArgumentException("Insufficient valid closing prices.");
        }
        return java.util.Arrays.copyOfRange(prices, Math.max(0, prices.length - HISTORY_LENGTH), prices.length);
    }

    public static class DataException extends RuntimeException {
        public final int status;

        public DataException(int status, String message) {
            super(message);
            this.status = status;
        }
    }

    // converts daily closing prices into daily log returns
    public double[] calculateLogReturns(double[] prices){
        double[] returns = new double[prices.length - 1];

        for (int i = 1; i < prices.length;i++){
            returns[i-1] = Math.log(prices[i] / prices[i-1]);
        }
        return returns;
    }

    // average of daily log returns
    private double getMeanReturn(double[] returns){
        double sum = 0;
        for (double r : returns){
            sum += r;
        }
        return sum / returns.length;
    }

    // standard deviation of daily log returns
    private double getStdDevReturn(double[] returns) {
        double mean = getMeanReturn(returns);
        double sumSquaredDiffs = 0;

        for (double r : returns) {
            sumSquaredDiffs += Math.pow(r - mean, 2);
        }

        double variance = sumSquaredDiffs / returns.length;
        return Math.sqrt(variance);
    }

    // annualized expected return - calculated from historical prices
    public double getAnnualizedReturn(double[] prices){
        double[] returns = calculateLogReturns(prices);
        double dailyMu = getMeanReturn(returns);
        return dailyMu * TRADING_DAYS_PER_YEAR;
    }

    // annualized volatility - calculated from historical prices
    public double getAnnualizedVolatility(double[] prices){
        double[] returns = calculateLogReturns(prices);
        double dailySigma = getStdDevReturn(returns);
        return dailySigma * Math.sqrt(TRADING_DAYS_PER_YEAR);
    }

}
