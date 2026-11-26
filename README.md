# Monte Carlo Stock Price Simulator

A full-stack Java web app that simulates a stock's future price using real historical market data and Monte Carlo methods.

Link: https://monte-carlo-stock-price-simulator.onrender.com/

Type in a ticker, and the app:
1. Pulls real historical daily closing prices from Yahoo Finance, with Alpha Vantage as an optional fallback
2. Calculates the stock's annualized expected return (μ) and volatility (σ) from that data, using log returns
3. Runs 10,000 simulations of the stock's price one year forward using Geometric Brownian Motion (GBM)
4. Returns key statistics — mean, median, 5th/95th percentile, probability of gain, and 95% Value at Risk
5. Displays the results and a histogram of all 10,000 simulated outcomes in the browser

## Tech Stack

- **Backend:** Java, Javalin 6.3.0 (web framework), Gson 2.11.0 (JSON parsing), Jackson-databind 2.17.2 (required by Javalin's ctx.json())
- **Frontend:** Plain HTML/CSS/JavaScript, Chart.js (via CDN)
- **Data sources** — Yahoo Finance historical chart data and optional Alpha Vantage daily prices

## How It Works

The core math is Geometric Brownian Motion:

$$S(t+dt) = S(t) \cdot \exp\left[\left(\mu - \frac{1}{2}\sigma^2\right)dt + \sigma\sqrt{dt} \cdot Z\right]$$

where $Z$ is a random draw from a standard normal distribution, $\mu$ is the annualized expected return, and $\sigma$ is the annualized volatility. The app estimates $\mu$ and $\sigma$ from real historical log returns (not simple returns, since log returns are additive across time and match GBM's assumptions), then runs 10,000 independent one-year paths forward to build a distribution of possible future prices.

## Running Locally

Install JDK 17 or later and Maven. From the repository directory, run

```sh
mvn package
java -jar target/monte-carlo-simulator-1.0.jar
```

Open http://localhost:8080 and try a ticker such as AAPL.

Yahoo Finance provides up to 100 recent daily closes without an API key through its chart endpoint. The endpoint is unofficial and may throttle or change. Set `ALPHA_VANTAGE_API_KEY` to enable fallback to Alpha Vantage's compact daily endpoint. That fallback is subject to the provider's free-tier limits.
