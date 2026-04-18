package com.smartcampus.filter;

import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerRequestFilter;
import javax.ws.rs.container.ContainerResponseContext;
import javax.ws.rs.container.ContainerResponseFilter;
import javax.ws.rs.ext.Provider;
import java.io.IOException;
import java.util.logging.Logger;

@Provider
public class LoggingFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final Logger LOGGER = Logger.getLogger(LoggingFilter.class.getName());

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        String method = requestContext.getMethod().replaceAll("[\r\n]", "");
        String uri = requestContext.getUriInfo().getRequestUri().toString().replaceAll("[\r\n]", "");
        LOGGER.info("Incoming request: [" + method + "] " + uri);
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) throws IOException {
        String method = requestContext.getMethod().replaceAll("[\r\n]", "");
        String uri = requestContext.getUriInfo().getRequestUri().toString().replaceAll("[\r\n]", "");
        LOGGER.info("Outgoing response: Status " + responseContext.getStatus() + " for [" + method + "] " + uri);
    }
}
