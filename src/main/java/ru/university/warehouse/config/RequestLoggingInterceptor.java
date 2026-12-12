package ru.university.warehouse.config;

import java.security.Principal;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import ru.university.warehouse.mapper.HttpMethodColors;
import ru.university.warehouse.model.ANSIColor;

@Slf4j
@Component
public class RequestLoggingInterceptor implements HandlerInterceptor {
    private static final String START = RequestLoggingInterceptor.class.getName() + ".start";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (request.getAttribute(START) == null) {
            request.setAttribute(START, System.nanoTime());
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Long start = (Long) request.getAttribute(START);
        if (start != null) {
            Principal principal = request.getUserPrincipal();
            log.info("{} {} {} — {} ({} мс)", principal == null ? "anonymous" : principal.getName(),
                    HttpMethodColors.getMethodColor(request.getMethod()) + request.getMethod() + ANSIColor.RESET.getCode(),
                    request.getRequestURI(), response.getStatus(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
        }
    }
}
