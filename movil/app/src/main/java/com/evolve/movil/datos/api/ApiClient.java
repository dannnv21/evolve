package com.evolve.movil.datos.api;

import com.evolve.movil.datos.SesionRepository;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Construye el cliente Retrofit de la API con el {@link AuthInterceptor}. */
public final class ApiClient {

    private ApiClient() {
    }

    public static EvolveApi create(String baseUrl, SesionRepository session, Supplier<String> language) {
        HttpUrl url = HttpUrl.get(baseUrl);
        OkHttpClient base = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)   // fotos de hasta 10 MB
                .build();
        OkHttpClient client = base.newBuilder()
                .addInterceptor(new AuthInterceptor(session, language, url, base))
                .build();
        return new Retrofit.Builder()
                .baseUrl(url)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(EvolveApi.class);
    }
}
