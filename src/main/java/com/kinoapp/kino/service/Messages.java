package com.kinoapp.kino.service;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

// Looks messages up in messages*.properties in the language of the current request.
// A missing key is shown as the key itself, so a typo never turns into a crash.
@Component
public class Messages {

    private final MessageSource messageSource;

    public Messages(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public String get(String key, Object... args) {
        return messageSource.getMessage(key, args, key, LocaleContextHolder.getLocale());
    }

    // "Not Found" / "ვერ მოიძებნა" for a status; unknown statuses keep the English name
    public String status(HttpStatus status) {
        return messageSource.getMessage("status." + status.value(), null, status.getReasonPhrase(),
                LocaleContextHolder.getLocale());
    }
}
