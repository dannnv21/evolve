package com.evolve.movil;

import android.app.Application;
import android.content.res.Configuration;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.evolve.movil.datos.AuthRepository;
import com.evolve.movil.datos.CatalogoRepository;
import com.evolve.movil.datos.NotificacionRepository;
import com.evolve.movil.datos.PedidoRepository;
import com.evolve.movil.datos.SesionRepository;
import com.evolve.movil.datos.VehiculoRepository;
import com.evolve.movil.datos.api.ApiClient;
import com.evolve.movil.datos.api.EvolveApi;
import com.evolve.movil.datos.sesion.AlmacenSesionPreferencias;
import com.evolve.movil.dominio.Idioma;
import com.evolve.movil.ui.auth.LoginActivity;

/** Crea una sola vez la sesión y el cliente de la API para toda la app. */
public class EvolveApp extends Application {

    private SesionRepository session;
    private EvolveApi api;
    private AuthRepository auth;
    private PedidoRepository orders;
    private NotificacionRepository notifications;
    private VehiculoRepository vehicles;
    private CatalogoRepository catalog;

    @Override
    public void onCreate() {
        super.onCreate();
        session = new SesionRepository(new AlmacenSesionPreferencias(this));
        api = ApiClient.create(BuildConfig.API_URL, session, this::currentLanguage);
        auth = new AuthRepository(api, session);
        orders = new PedidoRepository(api);
        notifications = new NotificacionRepository(api);
        vehicles = new VehiculoRepository(api);
        catalog = new CatalogoRepository(api);
        // RF-04 y LC-08: si el refresh token ya no vale, se vuelve al login desde cualquier pantalla.
        Handler mainThread = new Handler(Looper.getMainLooper());
        session.addListener(() -> mainThread.post(() ->
                startActivity(LoginActivity.intent(this, R.string.error_sesion_caducada))));
    }

    /** Idioma con el que se muestra la app: el elegido en la app o, si no hay, el del móvil. */
    private String currentLanguage() {
        LocaleListCompat chosen = AppCompatDelegate.getApplicationLocales();
        if (!chosen.isEmpty()) {
            return Idioma.code(chosen.get(0));
        }
        Configuration configuration = getResources().getConfiguration();
        return Idioma.code(configuration.getLocales().get(0));
    }

    public SesionRepository getSession() {
        return session;
    }

    public EvolveApi getApi() {
        return api;
    }

    public AuthRepository getAuth() {
        return auth;
    }

    public PedidoRepository getOrders() {
        return orders;
    }

    public NotificacionRepository getNotifications() {
        return notifications;
    }

    public VehiculoRepository getVehicles() {
        return vehicles;
    }

    public CatalogoRepository getCatalog() {
        return catalog;
    }
}
