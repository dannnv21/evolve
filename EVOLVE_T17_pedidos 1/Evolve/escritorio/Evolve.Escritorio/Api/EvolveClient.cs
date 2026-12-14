using System.Net;
using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using System.Text.Json.Serialization;

namespace Evolve.Escritorio.Api;

public sealed class EvolveClient : IDisposable
{
    private readonly HttpClient _http;
    private static readonly JsonSerializerOptions JsonOptions = new()
    {
        PropertyNameCaseInsensitive = true,
        DefaultIgnoreCondition = JsonIgnoreCondition.WhenWritingNull
    };

    public string? AccessToken { get; private set; }
    public string? RefreshToken { get; private set; }

    public EvolveClient(string? baseUrl = null)
    {
        _http = new HttpClient { BaseAddress = new Uri(baseUrl ?? "http://localhost:5000/api/v1/") };
        _http.Timeout = TimeSpan.FromSeconds(30);
    }

    public async Task<LoginResponse> LoginAsync(string email, string password, CancellationToken ct = default)
    {
        using var response = await _http.PostAsync("auth/login",
            new StringContent(JsonSerializer.Serialize(new { email, password }), Encoding.UTF8, "application/json"), ct);
        var body = await response.Content.ReadAsStringAsync(ct);
        if (!response.IsSuccessStatusCode) throw ParseError(body, response.StatusCode);
        var login = JsonSerializer.Deserialize<LoginResponse>(body, JsonOptions)
            ?? throw new InvalidOperationException("Respuesta de login vacía.");
        AccessToken = login.AccessToken;
        RefreshToken = login.RefreshToken;
        return login;
    }

    public async Task LogoutAsync(CancellationToken ct = default)
    {
        if (string.IsNullOrWhiteSpace(AccessToken) || string.IsNullOrWhiteSpace(RefreshToken)) return;
        using var request = new HttpRequestMessage(HttpMethod.Post, "auth/logout");
        request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", AccessToken);
        request.Content = new StringContent(JsonSerializer.Serialize(new { refresh_token = RefreshToken }),
            Encoding.UTF8, "application/json");
        using var response = await _http.SendAsync(request, ct);
        if (!response.IsSuccessStatusCode)
        {
            var body = await response.Content.ReadAsStringAsync(ct);
            throw ParseError(body, response.StatusCode);
        }
        AccessToken = null;
        RefreshToken = null;
    }

    public async Task<Dictionary<string, PermissionFlags>> GetMyPermissionsAsync(CancellationToken ct = default)
    {
        var payload = await GetAsync<PermissionsResponse>("admin/me/permissions", ct);
        return payload.Permissions;
    }

    public Task<JsonDocument> GetJsonAsync(string relativePath, CancellationToken ct = default) =>
        GetDocumentAsync(relativePath, ct);

    // --- Pedidos (T17 / RF-28..32, RF-34) ---

    public Task<PagedResult<AdminOrderListItemDto>> GetOrdersAsync(
        string? estado = null, string? cliente = null, int page = 1, int limit = 50, CancellationToken ct = default)
    {
        var qs = new List<string> { $"page={page}", $"limit={limit}" };
        if (!string.IsNullOrWhiteSpace(estado) && estado != "todas") qs.Add($"estado={Uri.EscapeDataString(estado)}");
        if (!string.IsNullOrWhiteSpace(cliente)) qs.Add($"cliente={Uri.EscapeDataString(cliente)}");
        return GetAsync<PagedResult<AdminOrderListItemDto>>($"admin/orders?{string.Join('&', qs)}", ct);
    }

    public Task<AdminOrderDetailDto> GetOrderAsync(int orderId, CancellationToken ct = default) =>
        GetAsync<AdminOrderDetailDto>($"admin/orders/{orderId}", ct);

    public Task AcceptOrderAsync(int orderId, CancellationToken ct = default) =>
        SendAsync(HttpMethod.Post, $"admin/orders/{orderId}/accept", null, ct);

    public Task RejectOrderAsync(int orderId, string motivo, CancellationToken ct = default) =>
        SendAsync(HttpMethod.Post, $"admin/orders/{orderId}/reject", new { motivo }, ct);

    public Task ChangeOrderStatusAsync(int orderId, string estado, int? progreso = null, string? nota = null,
        bool visibleCliente = true, CancellationToken ct = default) =>
        SendAsync(HttpMethod.Patch, $"admin/orders/{orderId}/status",
            new { estado, progreso, nota, visible_cliente = visibleCliente }, ct);

    public Task AssignOrderAsync(int orderId, int empleadoId, CancellationToken ct = default) =>
        SendAsync(HttpMethod.Put, $"admin/orders/{orderId}/assignee", new { empleado_id = empleadoId }, ct);

    public Task<QuoteDto> SaveQuoteAsync(int orderId, IEnumerable<QuoteLineRequest> lineas, CancellationToken ct = default) =>
        SendAsync<QuoteDto>(HttpMethod.Put, $"admin/orders/{orderId}/quote", new { lineas }, ct);

    public Task SendQuoteAsync(int orderId, CancellationToken ct = default) =>
        SendAsync(HttpMethod.Post, $"admin/orders/{orderId}/quote/send", null, ct);

    public Task<PagedResult<EmployeeListItemDto>> GetEmployeesAsync(string? disponibilidad = null, CancellationToken ct = default)
    {
        var path = string.IsNullOrWhiteSpace(disponibilidad)
            ? "admin/employees"
            : $"admin/employees?disponibilidad={Uri.EscapeDataString(disponibilidad)}";
        return GetAsync<PagedResult<EmployeeListItemDto>>(path, ct);
    }

    public Task<PagedResult<ServiceListItemDto>> GetServicesAsync(bool? activo = true, CancellationToken ct = default)
    {
        var path = activo is null ? "admin/services" : $"admin/services?activo={(activo.Value ? "true" : "false")}";
        return GetAsync<PagedResult<ServiceListItemDto>>(path, ct);
    }

    private async Task<T> GetAsync<T>(string path, CancellationToken ct)
    {
        using var doc = await GetDocumentAsync(path, ct);
        return doc.RootElement.Deserialize<T>(JsonOptions)
            ?? throw new InvalidOperationException($"Respuesta vacía de {path}.");
    }

    private async Task<JsonDocument> GetDocumentAsync(string path, CancellationToken ct)
    {
        using var request = new HttpRequestMessage(HttpMethod.Get, path);
        if (!string.IsNullOrWhiteSpace(AccessToken))
            request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", AccessToken);
        using var response = await _http.SendAsync(request, ct);
        var body = await response.Content.ReadAsStringAsync(ct);
        if (!response.IsSuccessStatusCode) throw ParseError(body, response.StatusCode);
        return JsonDocument.Parse(body);
    }

    private async Task SendAsync(HttpMethod method, string path, object? payload, CancellationToken ct)
    {
        using var request = new HttpRequestMessage(method, path);
        request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", AccessToken);
        if (payload is not null)
            request.Content = new StringContent(JsonSerializer.Serialize(payload, JsonOptions), Encoding.UTF8, "application/json");
        using var response = await _http.SendAsync(request, ct);
        var body = await response.Content.ReadAsStringAsync(ct);
        if (!response.IsSuccessStatusCode) throw ParseError(body, response.StatusCode);
    }

    private async Task<T> SendAsync<T>(HttpMethod method, string path, object? payload, CancellationToken ct)
    {
        using var request = new HttpRequestMessage(method, path);
        request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", AccessToken);
        if (payload is not null)
            request.Content = new StringContent(JsonSerializer.Serialize(payload, JsonOptions), Encoding.UTF8, "application/json");
        using var response = await _http.SendAsync(request, ct);
        var body = await response.Content.ReadAsStringAsync(ct);
        if (!response.IsSuccessStatusCode) throw ParseError(body, response.StatusCode);
        return JsonSerializer.Deserialize<T>(body, JsonOptions)
            ?? throw new InvalidOperationException($"Respuesta vacía de {path}.");
    }

    private static ApiException ParseError(string body, HttpStatusCode status)
    {
        try
        {
            using var doc = JsonDocument.Parse(body);
            var error = doc.RootElement.GetProperty("error");
            return new ApiException(error.GetProperty("message").GetString() ?? "Error de API",
                error.TryGetProperty("code", out var code) ? code.GetString() : null, (int)status);
        }
        catch { return new ApiException("No se pudo completar la petición.", null, (int)status); }
    }

    public void Dispose() => _http.Dispose();
}

public sealed class LoginResponse
{
    [JsonPropertyName("access_token")] public string AccessToken { get; set; } = "";
    [JsonPropertyName("refresh_token")] public string RefreshToken { get; set; } = "";
    [JsonPropertyName("usuario")] public UserDto Usuario { get; set; } = new();
}

public sealed class UserDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("rol")] public string Rol { get; set; } = "";
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("apellidos")] public string Apellidos { get; set; } = "";
    [JsonPropertyName("email")] public string Email { get; set; } = "";
}

public sealed class PermissionsResponse
{
    [JsonPropertyName("rol")] public string Rol { get; set; } = "";
    [JsonPropertyName("permisos")] public Dictionary<string, PermissionFlags> Permissions { get; set; } = new();
}

public sealed class PermissionFlags
{
    [JsonPropertyName("puede_ver")] public bool PuedeVer { get; set; }
    [JsonPropertyName("puede_editar")] public bool PuedeEditar { get; set; }
}

public sealed class PagedResult<T>
{
    [JsonPropertyName("data")] public List<T> Data { get; set; } = [];
    [JsonPropertyName("total")] public int Total { get; set; }
    [JsonPropertyName("page")] public int Page { get; set; }
}

public sealed class AdminOrderListItemDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("codigo")] public string Codigo { get; set; } = "";
    [JsonPropertyName("estado")] public string Estado { get; set; } = "";
    [JsonPropertyName("progreso")] public int Progreso { get; set; }
    [JsonPropertyName("cliente")] public NamedRefDto? Cliente { get; set; }
    [JsonPropertyName("vehiculo")] public VehicleRefDto? Vehiculo { get; set; }
    [JsonPropertyName("servicio")] public string? Servicio { get; set; }
    [JsonPropertyName("responsable")] public AssigneeRefDto? Responsable { get; set; }
    [JsonPropertyName("fecha_preferida")] public DateOnly? FechaPreferida { get; set; }
    [JsonPropertyName("entrega_estimada")] public DateTime? EntregaEstimada { get; set; }
    [JsonPropertyName("presupuesto")] public QuoteSummaryDto? Presupuesto { get; set; }
    [JsonPropertyName("creado_en")] public DateTime? CreadoEn { get; set; }
}

public sealed class AdminOrderDetailDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("codigo")] public string Codigo { get; set; } = "";
    [JsonPropertyName("estado")] public string Estado { get; set; } = "";
    [JsonPropertyName("progreso")] public int Progreso { get; set; }
    [JsonPropertyName("cliente")] public CustomerDetailDto? Cliente { get; set; }
    [JsonPropertyName("vehiculo")] public VehicleRefDto? Vehiculo { get; set; }
    [JsonPropertyName("modificaciones")] public List<ModificationDto> Modificaciones { get; set; } = [];
    [JsonPropertyName("descripcion_cliente")] public string? DescripcionCliente { get; set; }
    [JsonPropertyName("fecha_preferida")] public DateOnly? FechaPreferida { get; set; }
    [JsonPropertyName("fecha_entrada")] public DateTime? FechaEntrada { get; set; }
    [JsonPropertyName("entrega_estimada")] public DateTime? EntregaEstimada { get; set; }
    [JsonPropertyName("responsable")] public AssigneeRefDto? Responsable { get; set; }
    [JsonPropertyName("presupuesto")] public QuoteSummaryDto? Presupuesto { get; set; }
    [JsonPropertyName("presupuestos")] public List<QuoteDto> Presupuestos { get; set; } = [];
    [JsonPropertyName("motivo_rechazo_taller")] public string? MotivoRechazoTaller { get; set; }
}

public sealed class NamedRefDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
}

public sealed class CustomerDetailDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("email")] public string? Email { get; set; }
    [JsonPropertyName("telefono")] public string? Telefono { get; set; }
}

public sealed class VehicleRefDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("marca")] public string Marca { get; set; } = "";
    [JsonPropertyName("modelo")] public string Modelo { get; set; } = "";
    [JsonPropertyName("variante")] public string? Variante { get; set; }
    [JsonPropertyName("anio")] public int? Anio { get; set; }
    [JsonPropertyName("matricula")] public string Matricula { get; set; } = "";
}

public sealed class AssigneeRefDto
{
    [JsonPropertyName("empleado_id")] public int EmpleadoId { get; set; }
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
}

public sealed class ModificationDto
{
    [JsonPropertyName("tipo")] public string Tipo { get; set; } = "";
    [JsonPropertyName("nombre")] public string? Nombre { get; set; }
    [JsonPropertyName("detalle")] public string? Detalle { get; set; }
}

public sealed class QuoteSummaryDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("numero")] public int Numero { get; set; }
    [JsonPropertyName("estado")] public string Estado { get; set; } = "";
    [JsonPropertyName("total")] public string? Total { get; set; }
}

public sealed class QuoteDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("numero")] public int Numero { get; set; }
    [JsonPropertyName("estado")] public string Estado { get; set; } = "";
    [JsonPropertyName("base_imponible")] public string? BaseImponible { get; set; }
    [JsonPropertyName("iva_pct")] public string? IvaPct { get; set; }
    [JsonPropertyName("total")] public string? Total { get; set; }
    [JsonPropertyName("lineas")] public List<QuoteLineDto> Lineas { get; set; } = [];
}

public sealed class QuoteLineDto
{
    [JsonPropertyName("tipo")] public string Tipo { get; set; } = "";
    [JsonPropertyName("descripcion")] public string? Descripcion { get; set; }
    [JsonPropertyName("cantidad")] public string? Cantidad { get; set; }
    [JsonPropertyName("precio_unitario")] public string? PrecioUnitario { get; set; }
    [JsonPropertyName("importe")] public string? Importe { get; set; }
}

public sealed class QuoteLineRequest
{
    [JsonPropertyName("tipo")] public string Tipo { get; set; } = "otro";
    [JsonPropertyName("servicio_id")] public int? ServicioId { get; set; }
    [JsonPropertyName("pieza_id")] public int? PiezaId { get; set; }
    [JsonPropertyName("descripcion")] public string? Descripcion { get; set; }
    [JsonPropertyName("cantidad")] public decimal Cantidad { get; set; } = 1;
    [JsonPropertyName("precio_unitario")] public decimal? PrecioUnitario { get; set; }
}

public sealed class EmployeeListItemDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("puesto")] public string? Puesto { get; set; }
    [JsonPropertyName("disponibilidad")] public string? Disponibilidad { get; set; }
    [JsonPropertyName("pedidos_activos")] public int PedidosActivos { get; set; }
}

public sealed class ServiceListItemDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("precio_base")] public string? PrecioBase { get; set; }
    [JsonPropertyName("activo")] public bool Activo { get; set; }
}
