# Monte Carlo Stock Price Simulator

A Java web app for exploring the range of possible one-year stock prices using historical closing prices and Monte Carlo simulation.

[Open the live simulator](https://monte-carlo-stock-price-simulator.onrender.com/)

## What you can do today

1. Enter a ticker such as **AAPL**, **MSFT**, or **BRK-B**.
2. Run 10,000 simulated price paths, each covering 252 trading days.
3. Explore the histogram of ending prices. It highlights the middle 90% of outcomes and marks the starting price and median. Hover over a bar to see its price range, outcome count, and share of simulations.
4. Review the mean, median, 5th and 95th percentiles, probability of gain, and 95% Value at Risk.

## How the model works

The app uses up to 100 recent daily closes to estimate annualized mean log return and volatility. The latest available close is the starting price. The simulator uses Geometric Brownian Motion to generate paths and summarizes their ending prices.

The results depend on the historical window and model assumptions. The model uses constant drift and volatility over the simulated period.

## Run locally

Install JDK 17 or later and Maven, then run these commands from the repository root.

```sh
mvn package
java -jar target/monte-carlo-simulator-1.0.jar
```

Open [localhost:8080](http://localhost:8080) and try **AAPL**.

The primary source is Yahoo Finance's unofficial historical chart endpoint, which requires no API key and may throttle or change. To enable the optional Alpha Vantage fallback, set the `ALPHA_VANTAGE_API_KEY` environment variable. The fallback is subject to the provider's free-tier limits.

The backend uses Java, Javalin, Gson, and Jackson. The frontend uses HTML, CSS, JavaScript, and Chart.js. The repository includes a Dockerfile for deployment.

## Roadmap

- **Model checks.** Verify that the simulation applies historical log-return drift consistently and that the price history handles stock splits.
- **Custom scenarios and a fan chart.** Add starting investment, time horizon, monthly contributions, and a target value. Plot percentile bands over time and report the median ending value, downside outcome, and chance of reaching the target.
- **Side-by-side comparisons and portfolios.** Compare tickers or allocations over the same horizon. Model holdings together using returns aligned by trading date.
- **Stress tests and historical validation.** Try market shocks and alternative assumptions. Compare historical simulations against realized outcomes using only data available at the start of each test.
- **Reusable scenarios and data.** Save scenarios in the browser, export results to CSV, and support historical-price CSV uploads.

The roadmap prioritizes changes that can run on the existing Java backend and free hosting.
