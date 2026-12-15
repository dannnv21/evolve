package com.evolve.movil.datos.api;

import com.evolve.movil.datos.api.modelo.Gestion;

import java.util.Map;

import retrofit2.http.PUT;

import com.evolve.movil.datos.api.modelo.DiaDisponible;
import com.evolve.movil.datos.api.modelo.Franjas;
import com.evolve.movil.datos.api.modelo.Lista;
import com.evolve.movil.datos.api.modelo.ListaNotificaciones;
import com.evolve.movil.datos.api.modelo.Pagina;
import com.evolve.movil.datos.api.modelo.Pedido;
import com.evolve.movil.datos.api.modelo.PedidoCreado;
import com.evolve.movil.datos.api.modelo.PedidoEnviado;
import com.evolve.movil.datos.api.modelo.PeticionBorrador;
import com.evolve.movil.datos.api.modelo.PeticionEnvio;
import com.evolve.movil.datos.api.modelo.PeticionPedido;
import com.evolve.movil.datos.api.modelo.PeticionVehiculo;
import com.evolve.movil.datos.api.modelo.Referencia;
import com.evolve.movil.datos.api.modelo.PeticionEmail;
import com.evolve.movil.datos.api.modelo.PeticionLogin;
import com.evolve.movil.datos.api.modelo.PeticionLogout;
import com.evolve.movil.datos.api.modelo.PeticionNuevaContrasena;
import com.evolve.movil.datos.api.modelo.PeticionRefresh;
import com.evolve.movil.datos.api.modelo.PeticionRegistro;
import com.evolve.movil.datos.api.modelo.RespuestaLogin;
import com.evolve.movil.datos.api.modelo.RespuestaTokens;
import com.evolve.movil.datos.api.modelo.Servicio;
import com.evolve.movil.datos.api.modelo.TipoModificacion;
import com.evolve.movil.datos.api.modelo.Usuario;
import com.evolve.movil.datos.api.modelo.Vehiculo;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

/** Endpoints de /api/v1 que usa la app. Cada tarea añade los suyos (plan, sección 3). */
public interface EvolveApi {

    String PATH_REFRESH = "auth/refresh";

    // --- Acceso (T6: RF-01, RF-02, RF-03) ---

    @POST("auth/register")
    Call<Usuario> register(@Body PeticionRegistro body);

    @POST("auth/login")
    Call<RespuestaLogin> login(@Body PeticionLogin body);

    @POST(PATH_REFRESH)
    Call<RespuestaTokens> refresh(@Body PeticionRefresh body);

    @POST("auth/forgot-password")
    Call<Void> forgotPassword(@Body PeticionEmail body);

    @POST("auth/reset-password")
    Call<Void> resetPassword(@Body PeticionNuevaContrasena body);

    @POST("auth/logout")
    Call<Void> logout(@Body PeticionLogout body);

    @GET("auth/me")
    Call<Usuario> me();

    // --- Catálogo ---

    @GET("services")
    Call<Pagina<Servicio>> listServices();

    // --- Inicio (T7: RF-05) ---

    /** Pedidos del cliente, del más nuevo al más antiguo. Con limit=1 da el último y el total. */
    @GET("orders")
    Call<Pagina<Pedido>> listOrders(@Query("limit") int limit);

    /** Vehículo con sus fotos (URL firmadas). */
    @GET("vehicles/{id}")
    Call<Vehiculo> getVehicle(@Path("id") int vehicleId);

    // --- Nuevo pedido, pasos 1 y 2 (T8: RF-06, RF-07) ---

    @GET("vehicles")
    Call<Pagina<Vehiculo>> listVehicles();

    @POST("vehicles")
    Call<Vehiculo> createVehicle(@Body PeticionVehiculo body);

    @Multipart
    @POST("vehicles/{id}/photos")
    Call<Vehiculo.Foto> uploadVehiclePhoto(@Path("id") int vehicleId, @Part("angulo") RequestBody angle,
                                           @Part MultipartBody.Part file);

    @DELETE("vehicles/{id}/photos/{photoId}")
    Call<Void> deleteVehiclePhoto(@Path("id") int vehicleId, @Path("photoId") int photoId);

    /** Crea el pedido en estado borrador. */
    @POST("orders")
    Call<PedidoCreado> createOrder(@Body PeticionPedido body);

    // --- Nuevo pedido, pasos 3 y 4 y envío (T9: RF-08 a RF-10) ---

    @GET("modification-types")
    Call<Lista<TipoModificacion>> listModificationTypes();

    @PATCH("orders/{id}")
    Call<Object> updateOrder(@Path("id") int orderId, @Body PeticionBorrador body);

    @Multipart
    @POST("orders/{id}/references")
    Call<Referencia> addReference(@Path("id") int orderId, @Part("tipo_modificacion") RequestBody type,
                                  @Part MultipartBody.Part file);

    @DELETE("orders/{id}/references/{referenceId}")
    Call<Void> deleteReference(@Path("id") int orderId, @Path("referenceId") int referenceId);

    @GET("availability")
    Call<Lista<DiaDisponible>> availableDays(@Query("from") String from, @Query("to") String to);

    @GET("availability/slots")
    Call<Franjas> availableSlots(@Query("date") String date);

    @POST("orders/{id}/submit")
    Call<PedidoEnviado> submitOrder(@Path("id") int orderId, @Body PeticionEnvio body);

    // --- Notificaciones (T7: RF-18) ---

    @GET("notifications")
    Call<ListaNotificaciones> listNotifications();

    @PATCH("notifications/{id}/read")
    Call<Void> markNotificationRead(@Path("id") long notificationId);

    @POST("notifications/read-all")
    Call<Void> markAllNotificationsRead();

    // --- Reservas, detalle, presupuesto, pago, valoración (T11, T12) ---

    @GET("orders")
    Call<Pagina<Pedido>> listAllOrders(@Query("limit") int limit, @Query("estado") String state);

    @GET("orders/{id}")
    Call<Gestion.PedidoDetalle> getOrder(@Path("id") int orderId);

    @GET("orders/{id}/timeline")
    Call<Lista<Gestion.Historial>> timeline(@Path("id") int orderId);

    @GET("orders/{id}/quote")
    Call<Gestion.Presupuesto> quote(@Path("id") int orderId);

    @POST("orders/{id}/quote/accept")
    Call<Object> acceptQuote(@Path("id") int orderId);

    @POST("orders/{id}/quote/reject")
    Call<Object> rejectQuote(@Path("id") int orderId, @Body Map<String, Object> body);

    @POST("orders/{id}/cancel")
    Call<Object> cancelOrder(@Path("id") int orderId, @Body Map<String, Object> body);

    @POST("orders/{id}/reopen")
    Call<Object> reopenOrder(@Path("id") int orderId);

    @GET("orders/{id}/payment")
    Call<Gestion.EstadoPago> payment(@Path("id") int orderId);

    @POST("orders/{id}/payment")
    Call<Object> pay(@Path("id") int orderId, @Body Map<String, Object> body);

    @GET("orders/{id}/rating")
    Call<Gestion.Valoracion> rating(@Path("id") int orderId);

    @POST("orders/{id}/rating")
    Call<Object> rate(@Path("id") int orderId, @Body Map<String, Object> body);

    // --- Estudio IA (T10) ---

    @GET("orders/{id}/designs")
    Call<Gestion.ListaVersiones> designs(@Path("id") int orderId);

    @GET("designs/{id}")
    Call<Gestion.Version> design(@Path("id") int versionId);

    @POST("orders/{id}/designs")
    Call<Gestion.Trabajo> requestDesign(@Path("id") int orderId, @Body Map<String, Object> body);

    @GET("ai/jobs/{id}")
    Call<Gestion.Trabajo> job(@Path("id") int jobId);

    @POST("orders/{id}/designs/restore")
    Call<Object> restoreDesign(@Path("id") int orderId, @Body Map<String, Object> body);

    // --- Perfil y taller (T13) ---

    @GET("me/profile")
    Call<Gestion.Perfil> profile();

    @PATCH("me/profile")
    Call<Object> updateProfile(@Body Map<String, Object> body);

    @Multipart
    @POST("me/avatar")
    Call<Object> uploadAvatar(@Part MultipartBody.Part file);

    @PUT("me/password")
    Call<Object> changePassword(@Body Map<String, Object> body);

    @GET("workshop")
    Call<Gestion.Taller> workshop();
}
