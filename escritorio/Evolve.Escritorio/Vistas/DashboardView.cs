using System.Globalization;
using System.Text.Json;
using Evolve.Escritorio.Api;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas;

/// <summary>Dashboard de taller: consume los datos agregados de la API, sin duplicar reglas de negocio.</summary>
public sealed class DashboardView : UserControl
{
    private readonly EvolveClient _api;
    private readonly Dictionary<string, PermissionFlags> _permissions;
    private readonly FlowLayoutPanel _layout = new()
    {
        Dock = DockStyle.Fill, AutoScroll = true, WrapContents = false,
        FlowDirection = FlowDirection.TopDown, BackColor = Colores.Fondo,
        Padding = new Padding(0, 0, 16, 24)
    };
    private readonly Label _status = new()
    {
        AutoSize = true, ForeColor = Colores.TextoSecundario,
        Font = Fuentes.Regular(9), Margin = new Padding(0, 0, 0, 16)
    };
    private readonly FlowLayoutPanel _cards = new()
    {
        AutoSize = true, WrapContents = true, FlowDirection = FlowDirection.LeftToRight,
        BackColor = Colores.Fondo, Margin = new Padding(0, 0, 0, 24)
    };
    private readonly FlowLayoutPanel _columns = new()
    {
        AutoSize = true, WrapContents = true, FlowDirection = FlowDirection.LeftToRight,
        BackColor = Colores.Fondo
    };

    public DashboardView(EvolveClient api, Dictionary<string, PermissionFlags> permissions)
    {
        _api = api;
        _permissions = permissions;
        BackColor = Colores.Fondo;
        _layout.Controls.Add(_status);
        _layout.Controls.Add(_cards);
        _layout.Controls.Add(_columns);
        Controls.Add(_layout);
        Load += async (_, _) => await CargarAsync();
    }

    public async Task CargarAsync()
    {
        _cards.Controls.Clear();
        _columns.Controls.Clear();
        _status.Text = "Actualizando información…";
        var errors = new List<string>();

        if (CanView("pedidos"))
        {
            try
            {
                using var summary = await _api.GetJsonAsync("admin/dashboard/summary");
                PintarResumen(summary.RootElement);
            }
            catch (Exception ex) { errors.Add($"Resumen: {ex.Message}"); }
        }
        else
        {
            _cards.Controls.Add(CreateCard("Resumen", "Sin permiso para consultar pedidos"));
        }

        if (CanView("calendario"))
        {
            try
            {
                using var agenda = await _api.GetJsonAsync($"admin/dashboard/agenda?date={DateTime.Today:yyyy-MM-dd}");
                PintarAgenda(agenda.RootElement);
            }
            catch (Exception ex) { errors.Add($"Agenda: {ex.Message}"); }
        }
        if (CanView("equipo"))
        {
            try
            {
                using var team = await _api.GetJsonAsync("admin/dashboard/team-load");
                PintarEquipo(team.RootElement);
            }
            catch (Exception ex) { errors.Add($"Equipo: {ex.Message}"); }
        }

        _status.Text = errors.Count == 0
            ? $"Resumen del taller · {DateTime.Today.ToString("dddd, d 'de' MMMM 'de' yyyy", new CultureInfo("es-ES"))}"
            : "Algunos datos no se han podido cargar: " + string.Join(" · ", errors);
        if (_columns.Controls.Count == 0 && !CanView("calendario") && !CanView("equipo"))
            _columns.Controls.Add(CreateCard("Agenda y equipo", "No tienes permisos para consultar estos apartados."));
    }

    private bool CanView(string module) => _permissions.TryGetValue(module, out var flags) && flags.PuedeVer;

    private void PintarResumen(JsonElement root)
    {
        AddMetric("Pedidos activos", Value(root, "pedidos_activos", "valor"),
            $"{Value(root, "pedidos_activos", "nuevos_desde_ayer")} nuevos desde ayer");
        AddMetric("En taller", Value(root, "en_taller", "valor"),
            $"{Value(root, "en_taller", "en_proceso")} en proceso · {Value(root, "en_taller", "pendientes")} pendientes");
        AddMetric("Esperando piezas", Value(root, "esperando_piezas", "valor"),
            $"{Value(root, "esperando_piezas", "alertas")} alertas de stock bajo");
        AddMetric("Entregas de hoy", Value(root, "entregas_hoy", "valor"), "Vehículos previstos para entregar");
        var days = Value(root, "completados_mes", "dias_medios");
        AddMetric("Completados este mes", Value(root, "completados_mes", "valor"),
            days == "—" ? "Sin datos de duración" : $"Media de entrega: {days} días");
    }

    private void AddMetric(string title, string value, string detail) =>
        _cards.Controls.Add(CreateCard(title, value, detail, 245));

    private void PintarAgenda(JsonElement root)
    {
        var panel = CreateSection("Agenda de hoy", 470);
        if (root.TryGetProperty("data", out var rows) && rows.ValueKind == JsonValueKind.Array && rows.GetArrayLength() > 0)
        {
            foreach (var row in rows.EnumerateArray())
            {
                var time = Text(row, "inicio");
                var end = Text(row, "fin");
                var title = Text(row, "titulo");
                var employee = Text(row, "empleado");
                var order = Text(row, "pedido");
                AddLine(panel, $"{time} – {end}   {title}", string.Join(" · ", new[] { employee, order }.Where(x => x != "—")));
            }
        }
        else AddLine(panel, "No hay citas programadas para hoy.", "");
        _columns.Controls.Add(panel);
    }

    private void PintarEquipo(JsonElement root)
    {
        var panel = CreateSection("Carga del equipo", 430);
        if (root.TryGetProperty("data", out var rows) && rows.ValueKind == JsonValueKind.Array && rows.GetArrayLength() > 0)
        {
            foreach (var row in rows.EnumerateArray())
            {
                var name = Text(row, "empleado");
                var role = Text(row, "puesto");
                var active = Text(row, "pedidos_activos");
                var load = Text(row, "carga_pct");
                AddLine(panel, name, $"{role} · {active} pedidos activos · {load}% de carga");
            }
        }
        else AddLine(panel, "No hay empleados disponibles.", "");
        _columns.Controls.Add(panel);
    }

    private static Panel CreateCard(string title, string value, string detail = "", int width = 300)
    {
        var card = new Panel { Width = width, Height = 126, BackColor = Colores.Superficie, Margin = new Padding(0, 0, 14, 14), Padding = new Padding(18) };
        card.Controls.Add(new Label { Text = title, AutoSize = true, ForeColor = Colores.TextoSecundario, Font = Fuentes.Regular(9), Left = 18, Top = 15 });
        card.Controls.Add(new Label { Text = value, AutoSize = true, ForeColor = Colores.Texto, Font = Fuentes.Semibold(25), Left = 18, Top = 39 });
        card.Controls.Add(new Label { Text = detail, AutoSize = true, ForeColor = Colores.TextoSecundario, Font = Fuentes.Regular(8), Left = 18, Top = 88 });
        return card;
    }

    private static Panel CreateSection(string title, int width)
    {
        var panel = new Panel { Width = width, AutoSize = true, MinimumSize = new Size(width, 120), BackColor = Colores.Superficie, Padding = new Padding(18), Margin = new Padding(0, 0, 16, 16) };
        panel.Controls.Add(new Label { Text = title, AutoSize = true, ForeColor = Colores.Texto, Font = Fuentes.Semibold(13), Left = 18, Top = 16 });
        return panel;
    }

    private static void AddLine(Panel panel, string title, string detail)
    {
        var top = panel.Controls.Cast<Control>().Where(c => c is Label).Select(c => c.Bottom).DefaultIfEmpty(48).Max() + 12;
        panel.Controls.Add(new Label { Text = title, AutoSize = true, ForeColor = Colores.Texto, Font = Fuentes.Semibold(9), Left = 18, Top = top });
        if (!string.IsNullOrWhiteSpace(detail))
            panel.Controls.Add(new Label { Text = detail, AutoSize = true, ForeColor = Colores.TextoSecundario, Font = Fuentes.Regular(8), Left = 18, Top = top + 22 });
        panel.Height = Math.Max(panel.Height, top + (string.IsNullOrWhiteSpace(detail) ? 42 : 62));
    }

    private static string Value(JsonElement root, string group, string property) =>
        root.TryGetProperty(group, out var section) && section.TryGetProperty(property, out var value)
            ? value.ValueKind == JsonValueKind.Null ? "—" : value.ToString() : "—";

    private static string Text(JsonElement root, string property) =>
        root.TryGetProperty(property, out var value) && value.ValueKind != JsonValueKind.Null
            ? value.ToString() : "—";
}
