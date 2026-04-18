package com.example.supervisionlivraisons.api;

import com.example.supervisionlivraisons.utils.SessionManager;

import org.jetbrains.annotations.NotNull;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import java.io.IOException;

public class AuthInterceptor implements Interceptor {
    private final SessionManager sessionManager;
    public AuthInterceptor(SessionManager sm) { this.sessionManager = sm; }

    @NotNull @Override
    public Response intercept(@NotNull Chain chain) throws IOException {
        String token = sessionManager.getToken();
        Request.Builder builder = chain.request().newBuilder();
        if (token != null)
            builder.addHeader("Authorization", "Bearer " + token);
        return chain.proceed(builder.build());
    }
}
