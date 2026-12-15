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
        _http = new HttpClient { BaseAddress = new Uri(baseUrl ?? Environment.GetEnvironmentVariable("EVOLVE_API_URL") ?? "http://localhost:8000/api/v1/") };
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

    // --- Calendario (T18 / RF-33) ---

    public Task<CalendarListDto> GetCalendarEventsAsync(
        DateOnly? from = null, DateOnly? to = null, int? empleadoId = null, string? cliente = null,
        CancellationToken ct = default)
    {
        var qs = new List<string>();
        if (from is not null) qs.Add($"from={from:yyyy-MM-dd}");
        if (to is not null) qs.Add($"to={to:yyyy-MM-dd}");
        if (empleadoId is not null) qs.Add($"empleado_id={empleadoId}");
        if (!string.IsNullOrWhiteSpace(cliente)) qs.Add($"cliente={Uri.EscapeDataString(cliente)}");
        var path = qs.Count == 0 ? "admin/calendar" : $"admin/calendar?{string.Join('&', qs)}";
        return GetAsync<CalendarListDto>(path, ct);
    }

    public Task<SlotCheckDto> CheckCalendarSlotAsync(int empleadoId, DateTime inicio, DateTime fin, CancellationToken ct = default)
    {
        var path = $"admin/calendar/check?empleado_id={empleadoId}" +
                   $"&inicio={Uri.EscapeDataString(inicio.ToString("yyyy-MM-ddTHH:mm:ss"))}" +
                   $"&fin={Uri.EscapeDataString(fin.ToString("yyyy-MM-ddTHH:mm:ss"))}";
        return GetAsync<SlotCheckDto>(path, ct);
    }

    public Task<CalendarEventDto> CreateCalendarEventAsync(CalendarEventRequest body, CancellationToken ct = default) =>
        SendAsync<CalendarEventDto>(HttpMethod.Post, "admin/calendar/events", body, ct);

    public Task<CalendarEventDto> UpdateCalendarEventAsync(int eventId, CalendarEventUpdateRequest body, CancellationToken ct = default) =>
        SendAsync<CalendarEventDto>(HttpMethod.Patch, $"admin/calendar/events/{eventId}", body, ct);

    public Task CancelCalendarEventAsync(int eventId, CancellationToken ct = default) =>
        SendAsync(HttpMethod.Delete, $"admin/calendar/events/{eventId}", null, ct);

    // --- Equipo (T19 / RF-35) ---

    public Task<EmployeeListItemDto> CreateEmployeeAsync(EmployeeCreateRequest body, CancellationToken ct = default) =>
        SendAsync<EmployeeListItemDto>(HttpMethod.Post, "admin/employees", body, ct);

    public Task<EmployeeListItemDto> UpdateEmployeeAsync(int employeeId, EmployeeUpdateRequest body, CancellationToken ct = default) =>
        SendAsync<EmployeeListItemDto>(HttpMethod.Patch, $"admin/employees/{employeeId}", body, ct);

    public Task SetEmployeeAvailabilityAsync(int employeeId, string disponibilidad, DateOnly? ausenteHasta = null,
        CancellationToken ct = default) =>
        SendAsync(HttpMethod.Patch, $"admin/employees/{employeeId}/availability",
            new { disponibilidad, ausente_hasta = ausenteHasta }, ct);

    public Task RemoveEmployeeAsync(int employeeId, CancellationToken ct = default) =>
        SendAsync(HttpMethod.Delete, $"admin/employees/{employeeId}", null, ct);

    // --- Cuentas (T19 / RF-36) ---

    public Task<PagedResult<AdminUserDto>> GetUsersAsync(
        string? rol = null, bool? activo = null, string? q = null, int page = 1, int limit = 50,
        CancellationToken ct = default)
    {
        var qs = new List<string> { $"page={page}", $"limit={limit}" };
        if (!string.IsNullOrWhiteSpace(rol)) qs.Add($"rol={Uri.EscapeDataString(rol)}");
        if (activo is not null) qs.Add($"activo={(activo.Value ? "true" : "false")}");
        if (!string.IsNullOrWhiteSpace(q)) qs.Add($"q={Uri.EscapeDataString(q)}");
        return GetAsync<PagedResult<AdminUserDto>>($"admin/users?{string.Join('&', qs)}", ct);
    }

    public Task<AdminUserDto> CreateUserAsync(UserCreateRequest body, CancellationToken ct = default) =>
        SendAsync<AdminUserDto>(HttpMethod.Post, "admin/users", body, ct);

    public Task<AdminUserDto> UpdateUserAsync(int userId, UserUpdateRequest body, CancellationToken ct = default) =>
        SendAsync<AdminUserDto>(HttpMethod.Patch, $"admin/users/{userId}", body, ct);

    public Task SetUserStatusAsync(int userId, bool activo, CancellationToken ct = default) =>
        SendAsync(HttpMethod.Patch, $"admin/users/{userId}/status", new { activo }, ct);

    public Task<PasswordResetDto> ResetUserPasswordAsync(int userId, CancellationToken ct = default) =>
        SendAsync<PasswordResetDto>(HttpMethod.Post, $"admin/users/{userId}/reset-password", null, ct);

    public Task DeleteUserAsync(int userId, CancellationToken ct = default) =>
        SendAsync(HttpMethod.Delete, $"admin/users/{userId}", null, ct);

    // --- Almacén (T20 / RF-37) ---

    public Task<WarehouseSummaryDto> GetWarehouseSummaryAsync(CancellationToken ct = default) =>
        GetAsync<WarehouseSummaryDto>("admin/warehouse/summary", ct);

    public Task<PagedResult<PartDto>> GetPartsAsync(
        string? stock = null, int? categoriaId = null, string? q = null, int page = 1, int limit = 50,
        CancellationToken ct = default)
    {
        var qs = new List<string> { $"page={page}", $"limit={limit}" };
        if (!string.IsNullOrWhiteSpace(stock)) qs.Add($"stock={Uri.EscapeDataString(stock)}");
        if (categoriaId is not null) qs.Add($"categoria_id={categoriaId}");
        if (!string.IsNullOrWhiteSpace(q)) qs.Add($"q={Uri.EscapeDataString(q)}");
        return GetAsync<PagedResult<PartDto>>($"admin/parts?{string.Join('&', qs)}", ct);
    }

    public Task<PartDto> CreatePartAsync(PartCreateRequest body, CancellationToken ct = default) =>
        SendAsync<PartDto>(HttpMethod.Post, "admin/parts", body, ct);

    public Task<PartDto> UpdatePartAsync(int partId, PartUpdateRequest body, CancellationToken ct = default) =>
        SendAsync<PartDto>(HttpMethod.Patch, $"admin/parts/{partId}", body, ct);

    public Task<StockAdjustResultDto> AdjustPartStockAsync(int partId, int cantidad, string motivo, CancellationToken ct = default) =>
        SendAsync<StockAdjustResultDto>(HttpMethod.Patch, $"admin/parts/{partId}/stock",
            new { cantidad, motivo }, ct);

    public Task<PagedResult<StockMovementDto>> GetPartMovementsAsync(int partId, int page = 1, int limit = 50,
        CancellationToken ct = default) =>
        GetAsync<PagedResult<StockMovementDto>>($"admin/parts/{partId}/movements?page={page}&limit={limit}", ct);

    public Task RetirePartAsync(int partId, CancellationToken ct = default) =>
        SendAsync(HttpMethod.Delete, $"admin/parts/{partId}", null, ct);

    public Task<PagedResult<SupplierDto>> GetSuppliersAsync(CancellationToken ct = default) =>
        GetAsync<PagedResult<SupplierDto>>("admin/suppliers", ct);

    public Task<SupplierDto> CreateSupplierAsync(SupplierCreateRequest body, CancellationToken ct = default) =>
        SendAsync<SupplierDto>(HttpMethod.Post, "admin/suppliers", body, ct);

    public Task<PagedResult<PurchaseOrderDto>> GetPurchaseOrdersAsync(string? estado = null, CancellationToken ct = default)
    {
        var path = string.IsNullOrWhiteSpace(estado)
            ? "admin/purchase-orders"
            : $"admin/purchase-orders?estado={Uri.EscapeDataString(estado)}";
        return GetAsync<PagedResult<PurchaseOrderDto>>(path, ct);
    }

    public Task<PurchaseOrderDto> CreatePurchaseOrderAsync(PurchaseOrderCreateRequest body, CancellationToken ct = default) =>
        SendAsync<PurchaseOrderDto>(HttpMethod.Post, "admin/purchase-orders", body, ct);

    public Task<PurchaseOrderDto> UpdatePurchaseOrderAsync(int purchaseId, PurchaseOrderUpdateRequest body,
        CancellationToken ct = default) =>
        SendAsync<PurchaseOrderDto>(HttpMethod.Patch, $"admin/purchase-orders/{purchaseId}", body, ct);

    public Task<ReceivePurchaseResultDto> ReceivePurchaseOrderAsync(int purchaseId,
        IEnumerable<ReceiveLineRequest>? lineas = null, CancellationToken ct = default) =>
        SendAsync<ReceivePurchaseResultDto>(HttpMethod.Post, $"admin/purchase-orders/{purchaseId}/receive",
            new { lineas }, ct);

    public Task CancelPurchaseOrderAsync(int purchaseId, CancellationToken ct = default) =>
        SendAsync(HttpMethod.Delete, $"admin/purchase-orders/{purchaseId}", null, ct);

    // --- Informes (T21 / RF-38) ---

    public Task<ReportStatsDto> GetReportStatsAsync(int months = 6, CancellationToken ct = default) =>
        GetAsync<ReportStatsDto>($"admin/reports/stats?months={months}", ct);

    public Task<PagedResult<ReportListItemDto>> GetReportsAsync(CancellationToken ct = default) =>
        GetAsync<PagedResult<ReportListItemDto>>("admin/reports", ct);

    public Task<ReportListItemDto> CreateReportAsync(ReportCreateRequest body, CancellationToken ct = default) =>
        SendAsync<ReportListItemDto>(HttpMethod.Post, "admin/reports", body, ct);

    public async Task<(byte[] Content, string? FileName)> DownloadReportAsync(int reportId, CancellationToken ct = default)
    {
        using var request = new HttpRequestMessage(HttpMethod.Get, $"admin/reports/{reportId}/download");
        if (!string.IsNullOrWhiteSpace(AccessToken))
            request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", AccessToken);
        using var response = await _http.SendAsync(request, ct);
        var body = await response.Content.ReadAsByteArrayAsync(ct);
        if (!response.IsSuccessStatusCode)
        {
            var text = System.Text.Encoding.UTF8.GetString(body);
            throw ParseError(text, response.StatusCode);
        }
        string? fileName = null;
        if (response.Content.Headers.ContentDisposition?.FileName is string fn)
            fileName = fn.Trim('"');
        return (body, fileName);
    }

    public Task DeleteReportAsync(int reportId, CancellationToken ct = default) =>
        SendAsync(HttpMethod.Delete, $"admin/reports/{reportId}", null, ct);

    // --- Configuración (T21 / RF-39) ---

    public Task<GeneralSettingsDto> GetGeneralSettingsAsync(CancellationToken ct = default) =>
        GetAsync<GeneralSettingsDto>("admin/settings/general", ct);

    public Task<GeneralSettingsDto> SaveGeneralSettingsAsync(GeneralSettingsDto body, CancellationToken ct = default) =>
        SendAsync<GeneralSettingsDto>(HttpMethod.Put, "admin/settings/general", body, ct);

    public Task<BusinessSettingsDto> GetBusinessSettingsAsync(CancellationToken ct = default) =>
        GetAsync<BusinessSettingsDto>("admin/settings/business", ct);

    public Task<BusinessSettingsDto> SaveBusinessSettingsAsync(BusinessSettingsDto body, CancellationToken ct = default) =>
        SendAsync<BusinessSettingsDto>(HttpMethod.Put, "admin/settings/business", body, ct);

    public Task<AutomaticNoticesDto> GetAutomaticNoticesAsync(CancellationToken ct = default) =>
        GetAsync<AutomaticNoticesDto>("admin/settings/notifications", ct);

    public Task<AutomaticNoticesDto> SaveAutomaticNoticesAsync(AutomaticNoticesDto body, CancellationToken ct = default) =>
        SendAsync<AutomaticNoticesDto>(HttpMethod.Put, "admin/settings/notifications", body, ct);

    public Task<AiSettingsDto> GetAiSettingsAsync(CancellationToken ct = default) =>
        GetAsync<AiSettingsDto>("admin/settings/ai", ct);

    public Task<AiSettingsDto> SaveAiSettingsAsync(AiSettingsDto body, CancellationToken ct = default) =>
        SendAsync<AiSettingsDto>(HttpMethod.Put, "admin/settings/ai", body, ct);

    public Task<PermissionsMatrixDto> GetPermissionsMatrixAsync(CancellationToken ct = default) =>
        GetAsync<PermissionsMatrixDto>("admin/settings/permissions", ct);

    public Task<PermissionsMatrixDto> SavePermissionsMatrixAsync(PermissionsSaveRequest body, CancellationToken ct = default) =>
        SendAsync<PermissionsMatrixDto>(HttpMethod.Put, "admin/settings/permissions", body, ct);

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
    [JsonPropertyName("usuario_id")] public int UsuarioId { get; set; }
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("email")] public string? Email { get; set; }
    [JsonPropertyName("rol")] public string? Rol { get; set; }
    [JsonPropertyName("puesto_id")] public int PuestoId { get; set; }
    [JsonPropertyName("puesto")] public string? Puesto { get; set; }
    [JsonPropertyName("especialidad")] public string? Especialidad { get; set; }
    [JsonPropertyName("disponibilidad")] public string? Disponibilidad { get; set; }
    [JsonPropertyName("ausente_hasta")] public DateOnly? AusenteHasta { get; set; }
    [JsonPropertyName("capacidad_semanal")] public int CapacidadSemanal { get; set; }
    [JsonPropertyName("fecha_alta")] public DateOnly? FechaAlta { get; set; }
    [JsonPropertyName("pedidos_activos")] public int PedidosActivos { get; set; }
    [JsonPropertyName("carga_pct")] public int CargaPct { get; set; }
}

public sealed class ServiceListItemDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("precio_base")] public string? PrecioBase { get; set; }
    [JsonPropertyName("activo")] public bool Activo { get; set; }
}

public sealed class CalendarListDto
{
    [JsonPropertyName("desde")] public DateOnly Desde { get; set; }
    [JsonPropertyName("hasta")] public DateOnly Hasta { get; set; }
    [JsonPropertyName("trabajos_planificados")] public int TrabajosPlanificados { get; set; }
    [JsonPropertyName("data")] public List<CalendarEventDto> Data { get; set; } = [];
}

public sealed class CalendarEventDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("tipo")] public string Tipo { get; set; } = "";
    [JsonPropertyName("titulo")] public string Titulo { get; set; } = "";
    [JsonPropertyName("descripcion")] public string? Descripcion { get; set; }
    [JsonPropertyName("pedido_id")] public int? PedidoId { get; set; }
    [JsonPropertyName("pedido")] public string? Pedido { get; set; }
    [JsonPropertyName("empleado_id")] public int? EmpleadoId { get; set; }
    [JsonPropertyName("empleado")] public string? Empleado { get; set; }
    [JsonPropertyName("vehiculo")] public string? Vehiculo { get; set; }
    [JsonPropertyName("cliente")] public string? Cliente { get; set; }
    [JsonPropertyName("inicio")] public DateTime Inicio { get; set; }
    [JsonPropertyName("fin")] public DateTime Fin { get; set; }
    [JsonPropertyName("estado")] public string Estado { get; set; } = "";
}

public sealed class SlotCheckDto
{
    [JsonPropertyName("libre")] public bool Libre { get; set; }
    [JsonPropertyName("conflictos")] public List<SlotConflictDto> Conflictos { get; set; } = [];
}

public sealed class SlotConflictDto
{
    [JsonPropertyName("cita_id")] public int CitaId { get; set; }
    [JsonPropertyName("titulo")] public string? Titulo { get; set; }
    [JsonPropertyName("inicio")] public string? Inicio { get; set; }
    [JsonPropertyName("fin")] public string? Fin { get; set; }
}

public sealed class CalendarEventRequest
{
    [JsonPropertyName("tipo")] public string Tipo { get; set; } = "trabajo";
    [JsonPropertyName("pedido_id")] public int? PedidoId { get; set; }
    [JsonPropertyName("empleado_id")] public int? EmpleadoId { get; set; }
    [JsonPropertyName("titulo")] public string Titulo { get; set; } = "";
    [JsonPropertyName("descripcion")] public string? Descripcion { get; set; }
    [JsonPropertyName("inicio")] public DateTime Inicio { get; set; }
    [JsonPropertyName("fin")] public DateTime Fin { get; set; }
}

public sealed class CalendarEventUpdateRequest
{
    [JsonPropertyName("tipo")] public string? Tipo { get; set; }
    [JsonPropertyName("empleado_id")] public int? EmpleadoId { get; set; }
    [JsonPropertyName("titulo")] public string? Titulo { get; set; }
    [JsonPropertyName("descripcion")] public string? Descripcion { get; set; }
    [JsonPropertyName("inicio")] public DateTime? Inicio { get; set; }
    [JsonPropertyName("fin")] public DateTime? Fin { get; set; }
    [JsonPropertyName("estado")] public string? Estado { get; set; }
}

public sealed class EmployeeCreateRequest
{
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("apellidos")] public string Apellidos { get; set; } = "";
    [JsonPropertyName("email")] public string Email { get; set; } = "";
    [JsonPropertyName("dni")] public string? Dni { get; set; }
    [JsonPropertyName("telefono")] public string? Telefono { get; set; }
    [JsonPropertyName("rol")] public string Rol { get; set; } = "empleado";
    [JsonPropertyName("puesto_id")] public int PuestoId { get; set; }
    [JsonPropertyName("especialidad")] public string? Especialidad { get; set; }
    [JsonPropertyName("capacidad_semanal")] public int CapacidadSemanal { get; set; } = 5;
    [JsonPropertyName("fecha_alta")] public DateOnly FechaAlta { get; set; }
    [JsonPropertyName("password_temporal")] public string PasswordTemporal { get; set; } = "";
}

public sealed class EmployeeUpdateRequest
{
    [JsonPropertyName("puesto_id")] public int? PuestoId { get; set; }
    [JsonPropertyName("especialidad")] public string? Especialidad { get; set; }
    [JsonPropertyName("capacidad_semanal")] public int? CapacidadSemanal { get; set; }
    [JsonPropertyName("rol")] public string? Rol { get; set; }
}

public sealed class AdminUserDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("rol")] public string Rol { get; set; } = "";
    [JsonPropertyName("nombre_usuario")] public string? NombreUsuario { get; set; }
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("apellidos")] public string Apellidos { get; set; } = "";
    [JsonPropertyName("email")] public string Email { get; set; } = "";
    [JsonPropertyName("telefono")] public string? Telefono { get; set; }
    [JsonPropertyName("dni")] public string? Dni { get; set; }
    [JsonPropertyName("activo")] public bool Activo { get; set; }
    [JsonPropertyName("ultimo_acceso")] public DateTime? UltimoAcceso { get; set; }
    [JsonPropertyName("creado_en")] public DateTime? CreadoEn { get; set; }
}

public sealed class UserCreateRequest
{
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("apellidos")] public string Apellidos { get; set; } = "";
    [JsonPropertyName("email")] public string Email { get; set; } = "";
    [JsonPropertyName("dni")] public string? Dni { get; set; }
    [JsonPropertyName("telefono")] public string? Telefono { get; set; }
    [JsonPropertyName("nombre_usuario")] public string? NombreUsuario { get; set; }
    [JsonPropertyName("rol")] public string Rol { get; set; } = "cliente";
    [JsonPropertyName("activo")] public bool Activo { get; set; } = true;
    [JsonPropertyName("password_temporal")] public string PasswordTemporal { get; set; } = "";
}

public sealed class UserUpdateRequest
{
    [JsonPropertyName("nombre")] public string? Nombre { get; set; }
    [JsonPropertyName("apellidos")] public string? Apellidos { get; set; }
    [JsonPropertyName("email")] public string? Email { get; set; }
    [JsonPropertyName("dni")] public string? Dni { get; set; }
    [JsonPropertyName("telefono")] public string? Telefono { get; set; }
    [JsonPropertyName("nombre_usuario")] public string? NombreUsuario { get; set; }
    [JsonPropertyName("rol")] public string? Rol { get; set; }
}

public sealed class PasswordResetDto
{
    [JsonPropertyName("password_temporal")] public string PasswordTemporal { get; set; } = "";
    [JsonPropertyName("debe_cambiarla")] public bool DebeCambiarla { get; set; }
}

public sealed class WarehouseSummaryDto
{
    [JsonPropertyName("referencias")] public int Referencias { get; set; }
    [JsonPropertyName("stock_bajo")] public int StockBajo { get; set; }
    [JsonPropertyName("stock_critico")] public int StockCritico { get; set; }
    [JsonPropertyName("pedidos_en_camino")] public int PedidosEnCamino { get; set; }
}

public sealed class PartDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("referencia")] public string Referencia { get; set; } = "";
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("descripcion")] public string? Descripcion { get; set; }
    [JsonPropertyName("marca")] public string? Marca { get; set; }
    [JsonPropertyName("categoria_id")] public int CategoriaId { get; set; }
    [JsonPropertyName("categoria")] public string? Categoria { get; set; }
    [JsonPropertyName("proveedor_id")] public int? ProveedorId { get; set; }
    [JsonPropertyName("proveedor")] public string? Proveedor { get; set; }
    [JsonPropertyName("precio_venta")] public string? PrecioVenta { get; set; }
    [JsonPropertyName("coste")] public string? Coste { get; set; }
    [JsonPropertyName("stock")] public int Stock { get; set; }
    [JsonPropertyName("stock_minimo")] public int StockMinimo { get; set; }
    [JsonPropertyName("ubicacion")] public string? Ubicacion { get; set; }
    [JsonPropertyName("estado_stock")] public string? EstadoStock { get; set; }
    [JsonPropertyName("activo")] public bool Activo { get; set; }
}

public sealed class PartCreateRequest
{
    [JsonPropertyName("referencia")] public string Referencia { get; set; } = "";
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("descripcion")] public string? Descripcion { get; set; }
    [JsonPropertyName("marca")] public string? Marca { get; set; }
    [JsonPropertyName("categoria_id")] public int CategoriaId { get; set; }
    [JsonPropertyName("proveedor_id")] public int? ProveedorId { get; set; }
    [JsonPropertyName("precio_venta")] public decimal PrecioVenta { get; set; }
    [JsonPropertyName("coste")] public decimal? Coste { get; set; }
    [JsonPropertyName("stock")] public int Stock { get; set; }
    [JsonPropertyName("stock_minimo")] public int StockMinimo { get; set; }
    [JsonPropertyName("ubicacion")] public string? Ubicacion { get; set; }
}

public sealed class PartUpdateRequest
{
    [JsonPropertyName("nombre")] public string? Nombre { get; set; }
    [JsonPropertyName("descripcion")] public string? Descripcion { get; set; }
    [JsonPropertyName("marca")] public string? Marca { get; set; }
    [JsonPropertyName("categoria_id")] public int? CategoriaId { get; set; }
    [JsonPropertyName("proveedor_id")] public int? ProveedorId { get; set; }
    [JsonPropertyName("precio_venta")] public decimal? PrecioVenta { get; set; }
    [JsonPropertyName("coste")] public decimal? Coste { get; set; }
    [JsonPropertyName("stock_minimo")] public int? StockMinimo { get; set; }
    [JsonPropertyName("ubicacion")] public string? Ubicacion { get; set; }
}

public sealed class StockAdjustResultDto
{
    [JsonPropertyName("pieza_id")] public int PiezaId { get; set; }
    [JsonPropertyName("stock")] public int Stock { get; set; }
    [JsonPropertyName("movimiento_id")] public int? MovimientoId { get; set; }
}

public sealed class StockMovementDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("tipo")] public string Tipo { get; set; } = "";
    [JsonPropertyName("cantidad")] public int Cantidad { get; set; }
    [JsonPropertyName("stock_resultante")] public int StockResultante { get; set; }
    [JsonPropertyName("pedido_id")] public int? PedidoId { get; set; }
    [JsonPropertyName("compra_id")] public int? CompraId { get; set; }
    [JsonPropertyName("motivo")] public string? Motivo { get; set; }
    [JsonPropertyName("usuario")] public string? Usuario { get; set; }
    [JsonPropertyName("creado_en")] public DateTime? CreadoEn { get; set; }
}

public sealed class SupplierDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("cif")] public string? Cif { get; set; }
    [JsonPropertyName("email")] public string? Email { get; set; }
    [JsonPropertyName("telefono")] public string? Telefono { get; set; }
    [JsonPropertyName("web")] public string? Web { get; set; }
}

public sealed class SupplierCreateRequest
{
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("cif")] public string? Cif { get; set; }
    [JsonPropertyName("email")] public string? Email { get; set; }
    [JsonPropertyName("telefono")] public string? Telefono { get; set; }
    [JsonPropertyName("web")] public string? Web { get; set; }
}

public sealed class PurchaseOrderDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("codigo")] public string? Codigo { get; set; }
    [JsonPropertyName("proveedor_id")] public int ProveedorId { get; set; }
    [JsonPropertyName("proveedor")] public string? Proveedor { get; set; }
    [JsonPropertyName("estado")] public string Estado { get; set; } = "";
    [JsonPropertyName("fecha_pedido")] public DateOnly? FechaPedido { get; set; }
    [JsonPropertyName("entrega_prevista")] public DateOnly? EntregaPrevista { get; set; }
    [JsonPropertyName("recibido_en")] public DateTime? RecibidoEn { get; set; }
    [JsonPropertyName("notas")] public string? Notas { get; set; }
    [JsonPropertyName("lineas")] public List<PurchaseLineDto> Lineas { get; set; } = [];
}

public sealed class PurchaseLineDto
{
    [JsonPropertyName("pieza_id")] public int PiezaId { get; set; }
    [JsonPropertyName("pieza")] public string? Pieza { get; set; }
    [JsonPropertyName("nombre")] public string? Nombre { get; set; }
    [JsonPropertyName("cantidad")] public int Cantidad { get; set; }
    [JsonPropertyName("coste_unitario")] public string? CosteUnitario { get; set; }
    [JsonPropertyName("cantidad_recibida")] public int CantidadRecibida { get; set; }
}

public sealed class PurchaseOrderCreateRequest
{
    [JsonPropertyName("proveedor_id")] public int ProveedorId { get; set; }
    [JsonPropertyName("entrega_prevista")] public DateOnly? EntregaPrevista { get; set; }
    [JsonPropertyName("estado")] public string Estado { get; set; } = "pedido";
    [JsonPropertyName("notas")] public string? Notas { get; set; }
    [JsonPropertyName("lineas")] public List<PurchaseLineRequest> Lineas { get; set; } = [];
}

public sealed class PurchaseLineRequest
{
    [JsonPropertyName("pieza_id")] public int PiezaId { get; set; }
    [JsonPropertyName("cantidad")] public int Cantidad { get; set; }
    [JsonPropertyName("coste_unitario")] public decimal CosteUnitario { get; set; }
}

public sealed class PurchaseOrderUpdateRequest
{
    [JsonPropertyName("estado")] public string? Estado { get; set; }
    [JsonPropertyName("entrega_prevista")] public DateOnly? EntregaPrevista { get; set; }
    [JsonPropertyName("notas")] public string? Notas { get; set; }
}

public sealed class ReceiveLineRequest
{
    [JsonPropertyName("pieza_id")] public int PiezaId { get; set; }
    [JsonPropertyName("cantidad_recibida")] public int CantidadRecibida { get; set; }
}

public sealed class ReceivePurchaseResultDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("estado")] public string Estado { get; set; } = "";
    [JsonPropertyName("stock_actualizado")] public List<StockUpdateItemDto> StockActualizado { get; set; } = [];
}

public sealed class StockUpdateItemDto
{
    [JsonPropertyName("pieza_id")] public int PiezaId { get; set; }
    [JsonPropertyName("stock")] public int Stock { get; set; }
}

public sealed class ReportStatsDto
{
    [JsonPropertyName("pedidos_completados")] public List<MonthValueDto> PedidosCompletados { get; set; } = [];
    [JsonPropertyName("tiempo_medio_dias")] public double? TiempoMedioDias { get; set; }
    [JsonPropertyName("satisfaccion")] public SatisfactionDto? Satisfaccion { get; set; }
    [JsonPropertyName("facturacion_estimada")] public string? FacturacionEstimada { get; set; }
    [JsonPropertyName("ticket_medio")] public string? TicketMedio { get; set; }
}

public sealed class MonthValueDto
{
    [JsonPropertyName("mes")] public string Mes { get; set; } = "";
    [JsonPropertyName("valor")] public int Valor { get; set; }
}

public sealed class SatisfactionDto
{
    [JsonPropertyName("media")] public double? Media { get; set; }
    [JsonPropertyName("valoraciones")] public int Valoraciones { get; set; }
}

public sealed class ReportListItemDto
{
    [JsonPropertyName("id")] public int Id { get; set; }
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
    [JsonPropertyName("tipo")] public string Tipo { get; set; } = "";
    [JsonPropertyName("formato")] public string Formato { get; set; } = "";
    [JsonPropertyName("periodo_inicio")] public DateOnly? PeriodoInicio { get; set; }
    [JsonPropertyName("periodo_fin")] public DateOnly? PeriodoFin { get; set; }
    [JsonPropertyName("creado_en")] public DateTime? CreadoEn { get; set; }
    [JsonPropertyName("descarga")] public string? Descarga { get; set; }
    [JsonPropertyName("filas")] public int? Filas { get; set; }
}

public sealed class ReportCreateRequest
{
    [JsonPropertyName("tipo")] public string Tipo { get; set; } = "rendimiento";
    [JsonPropertyName("formato")] public string Formato { get; set; } = "csv";
    [JsonPropertyName("periodo_inicio")] public DateOnly PeriodoInicio { get; set; }
    [JsonPropertyName("periodo_fin")] public DateOnly PeriodoFin { get; set; }
    [JsonPropertyName("nombre")] public string Nombre { get; set; } = "";
}

public sealed class GeneralSettingsDto
{
    [JsonPropertyName("nombre")] public string? Nombre { get; set; }
    [JsonPropertyName("email")] public string? Email { get; set; }
    [JsonPropertyName("telefono")] public string? Telefono { get; set; }
    [JsonPropertyName("horario")] public string? Horario { get; set; }
    [JsonPropertyName("direccion")] public string? Direccion { get; set; }
}

public sealed class BusinessSettingsDto
{
    [JsonPropertyName("razon_social")] public string? RazonSocial { get; set; }
    [JsonPropertyName("nif")] public string? Nif { get; set; }
    [JsonPropertyName("capacidad_maxima")] public int? CapacidadMaxima { get; set; }
    [JsonPropertyName("plazo_medio_dias")] public int? PlazoMedioDias { get; set; }
    [JsonPropertyName("direccion_fiscal")] public string? DireccionFiscal { get; set; }
    [JsonPropertyName("ocupacion_actual")] public int? OcupacionActual { get; set; }
}

public sealed class AutomaticNoticesDto
{
    [JsonPropertyName("cambios_estado")] public bool CambiosEstado { get; set; }
    [JsonPropertyName("confirmacion_presupuestos")] public bool ConfirmacionPresupuestos { get; set; }
    [JsonPropertyName("alertas_almacen")] public bool AlertasAlmacen { get; set; }
    [JsonPropertyName("resumen_diario")] public bool ResumenDiario { get; set; }
}

public sealed class AiSettingsDto
{
    [JsonPropertyName("generaciones_diarias_por_cliente")] public int GeneracionesDiariasPorCliente { get; set; }
    [JsonPropertyName("fotogramas_360")] public int Fotogramas360 { get; set; }
    [JsonPropertyName("gasto_maximo_mensual_usd")] public double GastoMaximoMensualUsd { get; set; }
    [JsonPropertyName("modo_demo")] public bool ModoDemo { get; set; }
}

public sealed class PermissionsMatrixDto
{
    [JsonPropertyName("roles")] public List<RolePermissionsDto> Roles { get; set; } = [];
    [JsonPropertyName("nota")] public string? Nota { get; set; }
    [JsonPropertyName("actualizados")] public int? Actualizados { get; set; }
}

public sealed class RolePermissionsDto
{
    [JsonPropertyName("rol")] public string Rol { get; set; } = "";
    [JsonPropertyName("pedidos")] public string? Pedidos { get; set; }
    [JsonPropertyName("calendario")] public string? Calendario { get; set; }
    [JsonPropertyName("almacen")] public string? Almacen { get; set; }
    [JsonPropertyName("cuentas")] public string? Cuentas { get; set; }
    [JsonPropertyName("equipo")] public string? Equipo { get; set; }
    [JsonPropertyName("informes")] public string? Informes { get; set; }
    [JsonPropertyName("configuracion")] public string? Configuracion { get; set; }
}

public sealed class PermissionsSaveRequest
{
    [JsonPropertyName("roles")] public List<RolePermissionsDto> Roles { get; set; } = [];
}
