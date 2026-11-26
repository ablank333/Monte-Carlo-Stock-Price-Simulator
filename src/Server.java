import java.util.Locale;

import io.javalin.Javalin;

public class Server {
    public static void main(String[] args) {

        // creates and starts a web server listening on port 8080
      String portEnv = System.getenv("PORT");
      int port = (portEnv != null) ? Integer.parseInt(portEnv) : 8080;

      Javalin app = Javalin.create(config ->
      {config.staticFiles.add("/public");}).start(port);

        app.get("/simulate", ctx -> {
          String ticker = ctx.queryParam("ticker");

          if (ticker == null || ticker.isBlank()){
            ctx.status(400);
            ctx.json(new ErrorResponse("Please enter a stock ticker."));
            return;
          }
          try {
            HistoricalDataLoader loader = new HistoricalDataLoader(ticker);
            double[] prices = loader.fetchClosingPrices();

            double initialPrice = prices[prices.length - 1];
            double expectedReturn = loader.getAnnualizedReturn(prices);
            double volatility = loader.getAnnualizedVolatility(prices);

            Stock stock = new Stock(initialPrice, expectedReturn, volatility);
            Simulator simulator = new Simulator(stock, 252);
            double[] results = simulator.runSimulations(10000);
            Statistics stats = new Statistics(results, initialPrice);

            SimulationResponse response = new SimulationResponse();
            response.ticker = ticker.strip().toUpperCase(Locale.ROOT);
            response.initialPrice = initialPrice;
            response.expectedReturn = expectedReturn;
            response.volatility = volatility;
            response.meanPrice = stats.getMean();
            response.medianPrice = stats.getMedian();
            response.fifthPercentile = stats.getPercentile(0.05);
            response.ninetyFifthPercentile = stats.getPercentile(0.95);
            response.probabilityOfGain = stats.getProbabilityOfGain();
            response.valueAtRisk = stats.getValueAtRisk();
            response.allResults = results;

            ctx.json(response);
          } catch (HistoricalDataLoader.DataException e) {
            ctx.status(e.status).json(new ErrorResponse(e.getMessage()));
          } catch (IllegalArgumentException e) {
            ctx.status(400).json(new ErrorResponse("Please enter a valid ticker, such as AAPL or BRK-B."));
          } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            ctx.status(503).json(new ErrorResponse("The request was interrupted. Please try again."));
          } catch (Exception e) {
            e.printStackTrace();
            ctx.status(500).json(new ErrorResponse("The simulation could not be completed."));
          }
        });
    }
}
