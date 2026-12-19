package com.mmsl.fiwmoney.application.exception;

import com.mmsl.fiwmoney.domain.exception.AbstractException;

public class StockApiAccessException extends AbstractException {

    public StockApiAccessException(int upstreamStatus, String reason) {
        super("Stock API access failed", 502,
                "search-stock-api returned HTTP " + upstreamStatus + ": " + reason);
    }
}
