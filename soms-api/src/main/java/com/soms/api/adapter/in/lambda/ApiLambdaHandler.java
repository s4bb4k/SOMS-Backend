package com.soms.api.adapter.in.lambda;

import com.amazonaws.serverless.proxy.spring.SpringBootLambdaContainerHandler;
import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestStreamHandler;
import com.soms.api.SomsApiApplication;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class ApiLambdaHandler implements RequestStreamHandler{

    private static final SpringBootLambdaContainerHandler<?, ?> handler;

    static {
        try {
            handler = SpringBootLambdaContainerHandler
                    .getHttpApiV2ProxyHandler(SomsApiApplication.class);

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Could not initialize SOMS API",
                    exception
            );
        }
    }

    @Override
    public void handleRequest(InputStream inputStream, OutputStream outputStream, Context context) throws IOException {

        handler.proxyStream(
                inputStream,
                outputStream,
                context
        );

    }

}
