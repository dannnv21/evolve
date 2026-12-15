using System.Globalization;
using Evolve.Escritorio.Api;
using Evolve.Escritorio.Tema;

namespace Evolve.Escritorio.Vistas.Calendario;

/// <summary>Calendario de citas del taller (RF-33, LC-03): lista semanal, alta/movimiento y pedidos fuera de plazo.</summary>
public sealed class CalendarioControl : UserControl
{
    private readonly EvolveClient _api;
    private readonly bool _puedeEditar;
    private DateOnly _semanaInicio;
    private int? _filtroEmpleado;

    private readonly Label _rango = new()
    {
        AutoSize = true, Font = Fuentes.Semibold(12), ForeColor = Colores.Texto
    };
    private readonly ComboBox _empleados = new()
    {
        DropDownStyle = ComboBoxStyle.DropDownList, Width = 240, Height = 32
    };
    private readonly TextBox _buscar = new()
    {
        PlaceholderText = "Cliente o matrícula…", Width = 200, Height = 32
    };
    private readonly Button _prev = new() { Text = "‹ Semana", Width = 100, Height = 32, FlatStyle = FlatStyle.Flat };
    private readonly Button _next = new() { Text = "Semana ›", Width = 100, Height = 32, FlatStyle = FlatStyle.Flat };
    private readonly Button _hoy = new() { Text = "Hoy", Width = 70, Height = 32, FlatStyle = FlatStyle.Flat };
    private readonly Button _nuevo = new() { Text = "Nueva cita", Width = 120, Height = 32, FlatStyle = FlatStyle.Flat };
    private readonly Button _refrescar = new() { Text = "Actualizar", Width = 100, Height = 32, FlatStyle = FlatStyle.Flat };
    private readonly DataGridView _grid = new()
    {
        Dock = DockStyle.Fill, BackgroundColor = Colores.Superficie, BorderStyle = BorderStyle.None,
        RowHeadersVisible = false, AllowUserToAddRows = false, AllowUserToDeleteRows = false,
        ReadOnly = true, SelectionMode = DataGridViewSelectionMode.FullRowSelect,
        AutoSizeColumnsMode = DataGridViewAutoSizeColumnsMode.Fill, MultiSelect = false
    };
    private readonly DataGridView _fueraPlazo = new()
    {
        Dock = DockStyle.Fill, BackgroundColor = Colores.Superficie, BorderStyle = BorderStyle.None,
        RowHeadersVisible = false, AllowUserToAddRows = false, AllowUserToDeleteRows = false,
        ReadOnly = true, SelectionMode = DataGridViewSelectionMode.FullRowSelect,
        AutoSizeColumnsMode = DataGridViewAutoSizeColumnsMode.Fill, MultiSelect = false
    };
    private readonly Label _status = new()
    {
        Dock = DockStyle.Bottom, Height = 28, ForeColor = Colores.TextoSecundario,
        TextAlign = ContentAlignment.MiddleLeft
    };
    private readonly Label _kpi = new()
    {
        AutoSize = true, ForeColor = Colores.TextoSecundario, Font = Fuentes.Regular(9)
    };

    private List<EmployeeListItemDto> _listaEmpleados = [];
    private List<CalendarEventDto> _eventos = [];

    public CalendarioControl(EvolveClient api, bool puedeEditar)
    {
        _api = api;
        _puedeEditar = puedeEditar;
        _semanaInicio = LunesDe(DateOnly.FromDateTime(DateTime.Today));
        Dock = DockStyle.Fill;
        BackColor = Colores.Fondo;

        EstilizarBoton(_prev);
        EstilizarBoton(_next);
        EstilizarBoton(_hoy);
        EstilizarBoton(_refrescar);
        _nuevo.FlatStyle = FlatStyle.Flat;
        _nuevo.FlatAppearance.BorderSize = 0;
        _nuevo.BackColor = Colores.Acento;
        _nuevo.ForeColor = Color.White;
        _nuevo.Enabled = _puedeEditar;

        var toolbar = new FlowLayoutPanel
        {
            Dock = DockStyle.Top, Height = 48, FlowDirection = FlowDirection.LeftToRight,
            WrapContents = false, Padding = new Padding(0, 4, 0, 4)
        };
        foreach (var c in new Control[] { _prev, _hoy, _next, _rango, _empleados, _buscar, _nuevo, _refrescar })
        {
            c.Margin = new Padding(0, 0, 8, 0);
            toolbar.Controls.Add(c);
        }

        ConfigurarGridEventos();
        ConfigurarGridFueraPlazo();

        var split = new SplitContainer
        {
            Dock = DockStyle.Fill, Orientation = Orientation.Horizontal,
            BackColor = Colores.Fondo, SplitterDistance = 420, Panel1MinSize = 200, Panel2MinSize = 120
        };
        var panelEventos = new Panel { Dock = DockStyle.Fill, Padding = new Padding(0, 8, 0, 0) };
        var tituloEventos = new Label
        {
            Text = "Citas de la semana", Dock = DockStyle.Top, Height = 28,
            Font = Fuentes.Semibold(11), ForeColor = Colores.Texto
        };
        panelEventos.Controls.Add(_grid);
        panelEventos.Controls.Add(tituloEventos);
        panelEventos.Controls.Add(_kpi);
        _kpi.Dock = DockStyle.Top;
        _kpi.Height = 22;

        var panelFuera = new Panel { Dock = DockStyle.Fill, Padding = new Padding(0, 8, 0, 0) };
        var tituloFuera = new Label
        {
            Text = "Pedidos fuera de plazo (entrega estimada superada)",
            Dock = DockStyle.Top, Height = 28, Font = Fuentes.Semibold(11), ForeColor = Colores.Peligro
        };
        panelFuera.Controls.Add(_fueraPlazo);
        panelFuera.Controls.Add(tituloFuera);

        split.Panel1.Controls.Add(panelEventos);
        split.Panel2.Controls.Add(panelFuera);

        Controls.Add(split);
        Controls.Add(_status);
        Controls.Add(toolbar);

        _prev.Click += async (_, _) => { _semanaInicio = _semanaInicio.AddDays(-7); await CargarAsync(); };
        _next.Click += async (_, _) => { _semanaInicio = _semanaInicio.AddDays(7); await CargarAsync(); };
        _hoy.Click += async (_, _) => { _semanaInicio = LunesDe(DateOnly.FromDateTime(DateTime.Today)); await CargarAsync(); };
        _refrescar.Click += async (_, _) => await CargarAsync();
        _nuevo.Click += async (_, _) => await AbrirEventoAsync(null);
        _empleados.SelectedIndexChanged += async (_, _) =>
        {
            _filtroEmpleado = _empleados.SelectedIndex <= 0 ? null : _listaEmpleados[_empleados.SelectedIndex - 1].Id;
            await CargarAsync();
        };
        _buscar.KeyDown += async (_, e) =>
        {
            if (e.KeyCode == Keys.Enter) { e.SuppressKeyPress = true; await CargarAsync(); }
        };
        _grid.CellDoubleClick += async (_, e) =>
        {
            if (e.RowIndex < 0) return;
            if (_grid.Rows[e.RowIndex].Tag is CalendarEventDto ev)
                await AbrirEventoAsync(ev);
        };
        _grid.KeyDown += async (_, e) =>
        {
            if (e.KeyCode == Keys.Delete && _puedeEditar && _grid.CurrentRow?.Tag is CalendarEventDto ev)
                await CancelarEventoAsync(ev);
        };

        var ctx = new ContextMenuStrip();
        ctx.Items.Add("Editar / mover", null, async (_, _) =>
        {
            if (_grid.CurrentRow?.Tag is CalendarEventDto ev) await AbrirEventoAsync(ev);
        });
        if (_puedeEditar)
        {
            ctx.Items.Add("Cancelar cita", null, async (_, _) =>
            {
                if (_grid.CurrentRow?.Tag is CalendarEventDto ev) await CancelarEventoAsync(ev);
            });
        }
        _grid.ContextMenuStrip = ctx;

        Load += async (_, _) =>
        {
            await CargarEmpleadosAsync();
            await CargarAsync();
        };
    }

    private static void EstilizarBoton(Button b)
    {
        b.FlatStyle = FlatStyle.Flat;
        b.FlatAppearance.BorderSize = 0;
        b.BackColor = Colores.SuperficieElevada;
        b.ForeColor = Colores.Texto;
    }

    private void ConfigurarGridEventos()
    {
        _grid.EnableHeadersVisualStyles = false;
        _grid.ColumnHeadersDefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.SuperficieElevada, ForeColor = Colores.TextoSecundario,
            Font = Fuentes.Semibold(9), SelectionBackColor = Colores.SuperficieElevada
        };
        _grid.DefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.Superficie, ForeColor = Colores.Texto,
            SelectionBackColor = Colores.SuperficieElevada, SelectionForeColor = Colores.Acento,
            Font = Fuentes.Regular(9), Padding = new Padding(4)
        };
        _grid.GridColor = Colores.Borde;
        _grid.Columns.AddRange(
            new DataGridViewTextBoxColumn { Name = "Dia", HeaderText = "Día", FillWeight = 70 },
            new DataGridViewTextBoxColumn { Name = "Hora", HeaderText = "Horario", FillWeight = 90 },
            new DataGridViewTextBoxColumn { Name = "Tipo", HeaderText = "Tipo", FillWeight = 70 },
            new DataGridViewTextBoxColumn { Name = "Titulo", HeaderText = "Título", FillWeight = 140 },
            new DataGridViewTextBoxColumn { Name = "Empleado", HeaderText = "Empleado", FillWeight = 110 },
            new DataGridViewTextBoxColumn { Name = "Pedido", HeaderText = "Pedido", FillWeight = 70 },
            new DataGridViewTextBoxColumn { Name = "Cliente", HeaderText = "Cliente", FillWeight = 110 },
            new DataGridViewTextBoxColumn { Name = "Vehiculo", HeaderText = "Vehículo", FillWeight = 110 },
            new DataGridViewTextBoxColumn { Name = "Estado", HeaderText = "Estado", FillWeight = 70 }
        );
    }

    private void ConfigurarGridFueraPlazo()
    {
        _fueraPlazo.EnableHeadersVisualStyles = false;
        _fueraPlazo.ColumnHeadersDefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.SuperficieElevada, ForeColor = Colores.TextoSecundario,
            Font = Fuentes.Semibold(9), SelectionBackColor = Colores.SuperficieElevada
        };
        _fueraPlazo.DefaultCellStyle = new DataGridViewCellStyle
        {
            BackColor = Colores.Superficie, ForeColor = Colores.Texto,
            SelectionBackColor = Colores.SuperficieElevada, SelectionForeColor = Colores.Peligro,
            Font = Fuentes.Regular(9), Padding = new Padding(4)
        };
        _fueraPlazo.GridColor = Colores.Borde;
        _fueraPlazo.Columns.AddRange(
            new DataGridViewTextBoxColumn { Name = "Codigo", HeaderText = "Código", FillWeight = 80 },
            new DataGridViewTextBoxColumn { Name = "Cliente", HeaderText = "Cliente", FillWeight = 120 },
            new DataGridViewTextBoxColumn { Name = "Vehiculo", HeaderText = "Vehículo", FillWeight = 140 },
            new DataGridViewTextBoxColumn { Name = "Estado", HeaderText = "Estado", FillWeight = 90 },
            new DataGridViewTextBoxColumn { Name = "Entrega", HeaderText = "Entrega estimada", FillWeight = 120 },
            new DataGridViewTextBoxColumn { Name = "Retraso", HeaderText = "Retraso", FillWeight = 80 },
            new DataGridViewTextBoxColumn { Name = "Responsable", HeaderText = "Responsable", FillWeight = 110 }
        );
    }

    private static DateOnly LunesDe(DateOnly day)
    {
        var delta = ((int)day.DayOfWeek + 6) % 7; // Monday=0
        return day.AddDays(-delta);
    }

    private async Task CargarEmpleadosAsync()
    {
        try
        {
            var result = await _api.GetEmployeesAsync();
            _listaEmpleados = result.Data;
            _empleados.Items.Clear();
            _empleados.Items.Add("Todos los empleados");
            foreach (var e in _listaEmpleados)
                _empleados.Items.Add($"{e.Nombre} · {e.Puesto ?? "—"}");
            _empleados.SelectedIndex = 0;
        }
        catch
        {
            _empleados.Items.Clear();
            _empleados.Items.Add("Todos los empleados");
            _empleados.SelectedIndex = 0;
        }
    }

    private async Task CargarAsync()
    {
        var hasta = _semanaInicio.AddDays(6);
        var cult = new CultureInfo("es-ES");
        _rango.Text = $"{_semanaInicio.ToString("d MMM", cult)} – {hasta.ToString("d MMM yyyy", cult)}";
        _status.Text = "Cargando calendario…";
        _grid.Rows.Clear();
        _fueraPlazo.Rows.Clear();

        try
        {
            var cal = await _api.GetCalendarEventsAsync(_semanaInicio, hasta, _filtroEmpleado,
                string.IsNullOrWhiteSpace(_buscar.Text) ? null : _buscar.Text.Trim());
            _eventos = cal.Data;
            foreach (var ev in _eventos.OrderBy(e => e.Inicio))
            {
                var idx = _grid.Rows.Add(
                    ev.Inicio.ToString("ddd d/M", cult),
                    $"{ev.Inicio:HH:mm}–{ev.Fin:HH:mm}",
                    Capitalize(ev.Tipo),
                    ev.Titulo,
                    ev.Empleado ?? "—",
                    ev.Pedido ?? "—",
                    ev.Cliente ?? "—",
                    ev.Vehiculo ?? "—",
                    Capitalize(ev.Estado)
                );
                _grid.Rows[idx].Tag = ev;
            }
            _kpi.Text = $"{cal.TrabajosPlanificados} trabajos planificados · {_eventos.Count} citas en la semana";
        }
        catch (Exception ex)
        {
            _status.Text = $"Error al cargar citas: {ex.Message}";
            return;
        }

        try
        {
            // Pedidos activos con entrega estimada superada (no entregado / cancelado / rechazado).
            var activos = await _api.GetOrdersAsync(estado: null, limit: 100);
            var ahora = DateTime.Now;
            var fuera = activos.Data
                .Where(o => o.EntregaEstimada is DateTime fe
                            && fe < ahora
                            && o.Estado is not ("entregado" or "cancelado" or "rechazado" or "borrador"))
                .OrderBy(o => o.EntregaEstimada)
                .ToList();
            foreach (var o in fuera)
            {
                var retraso = ahora - o.EntregaEstimada!.Value;
                var retrasoTxt = retraso.TotalDays >= 1
                    ? $"{(int)retraso.TotalDays} d"
                    : $"{(int)retraso.TotalHours} h";
                var veh = o.Vehiculo is null ? "—"
                    : $"{o.Vehiculo.Marca} {o.Vehiculo.Modelo}";
                _fueraPlazo.Rows.Add(
                    o.Codigo,
                    o.Cliente?.Nombre ?? "—",
                    veh,
                    o.Estado,
                    o.EntregaEstimada.Value.ToString("dd/MM/yyyy HH:mm"),
                    retrasoTxt,
                    o.Responsable?.Nombre ?? "—"
                );
            }
            _status.Text = fuera.Count == 0
                ? $"Calendario actualizado · {_eventos.Count} citas · sin pedidos fuera de plazo"
                : $"Calendario actualizado · {_eventos.Count} citas · {fuera.Count} pedido(s) fuera de plazo";
        }
        catch (Exception ex)
        {
            _status.Text = $"Citas cargadas · no se pudo comprobar fuera de plazo: {ex.Message}";
        }
    }

    private async Task AbrirEventoAsync(CalendarEventDto? existente)
    {
        using var form = new EventoForm(_api, _puedeEditar, existente,
            inicioSugerido: DateTime.Today.AddHours(9),
            empleadoSugerido: _filtroEmpleado);
        if (form.ShowDialog(FindForm()) == DialogResult.OK)
            await CargarAsync();
    }

    private async Task CancelarEventoAsync(CalendarEventDto ev)
    {
        var ok = MessageBox.Show(
            $"¿Cancelar la cita «{ev.Titulo}» del {ev.Inicio:dd/MM HH:mm}?",
            "Cancelar cita", MessageBoxButtons.YesNo, MessageBoxIcon.Question);
        if (ok != DialogResult.Yes) return;
        try
        {
            await _api.CancelCalendarEventAsync(ev.Id);
            await CargarAsync();
        }
        catch (Exception ex)
        {
            MessageBox.Show(ex.Message, "Error", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    private static string Capitalize(string value) =>
        string.IsNullOrEmpty(value) ? value : char.ToUpper(value[0]) + value[1..].Replace('_', ' ');
}
