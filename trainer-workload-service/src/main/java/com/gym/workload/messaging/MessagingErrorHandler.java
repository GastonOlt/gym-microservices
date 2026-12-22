package com.gym.workload.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.ErrorHandler;

@Component
public class MessagingErrorHandler implements ErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(MessagingErrorHandler.class);

    @Override
    public void handleError(Throwable failure) {
        log.error("Message processing failed, it returns to the broker for redelivery: cause={}",
                NestedExceptionUtils.getMostSpecificCause(failure).toString());
        log.debug("Message processing failure detail", failure);
    }
}
