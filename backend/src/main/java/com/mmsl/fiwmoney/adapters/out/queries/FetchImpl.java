package com.mmsl.fiwmoney.adapters.out.queries;

import java.math.BigDecimal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.mmsl.fiwmoney.adapters.in.security.JwtUtil;
import com.mmsl.fiwmoney.application.exception.APIUnavailableException;
import com.mmsl.fiwmoney.application.exception.StockApiAccessException;
import com.mmsl.fiwmoney.domain.ports.Fetch;
import com.mmsl.fiwmoney.dto.StockResultMin;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;

@Component
public class FetchImpl implements Fetch {

    private static final Logger log = LoggerFactory.getLogger(FetchImpl.class);
   
    @Value("${stock.api.url}")
    private String stockSearchUrl; 

    @Value("${stock.api.bearer-token:${STOCK_API_BEARER_TOKEN:}}")
    private String stockApiBearerToken;

    private final JwtUtil jwtUtil;
    private final boolean issueLocalToken;
    private final RestTemplate restTemplate = new RestTemplate();

    public FetchImpl(JwtUtil jwtUtil, @Value("${stock.api.issue-local-token:false}") boolean issueLocalToken) {
        this.jwtUtil = jwtUtil;
        this.issueLocalToken = issueLocalToken;
    }

    @Override
    @CircuitBreaker(name = "searchStockApi", fallbackMethod = "getStockPriceFallback")
    public BigDecimal getStockPrice(String code) {
        log.info("Attempting to call stock API for {}", code);

        String url = stockSearchUrl + code;
        HttpHeaders headers = new HttpHeaders();
        if (StringUtils.hasText(stockApiBearerToken)) {
            headers.setBearerAuth(stockApiBearerToken.trim());
        } else if (issueLocalToken) {
            headers.setBearerAuth(jwtUtil.generateStockApiToken());
        }

        try {
            StockResultMin response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(headers), StockResultMin.class).getBody();
                                            
            return response == null ? BigDecimal.valueOf(-1) : response.getPrice();
        } catch (HttpClientErrorException.NotFound e) {
            return BigDecimal.valueOf(-1);
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new StockApiAccessException(401, "upstream authentication failed");
        } catch (HttpClientErrorException.Forbidden e) {
            throw new StockApiAccessException(403, "upstream access was denied");
        }
    }

    public BigDecimal getStockPriceFallback(String code, StockApiAccessException exception) {
        log.warn("Stock API request for {} failed: {}", code, exception.getMessage());
        throw exception;
    }

    public BigDecimal getStockPriceFallback(String code, CallNotPermittedException exception) {
        log.warn("Stock API circuit breaker is open for {}", code);
        throw new APIUnavailableException();
    }

    public BigDecimal getStockPriceFallback(String code, Throwable throwable) {
        log.warn("Stock API request for {} failed ({})", code, throwable.getClass().getSimpleName());
        throw new APIUnavailableException();
    }
}
